package com.dan.faquarium;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Transparenz-Pass fuer das Aquarium: rendert ein Mesh <b>nach</b> dem opaken
 * {@link Rasterizer}-Durchlauf mit Alpha-Blending gegen den bereits gefuellten Framebuffer.
 *
 * <p>Drei Abweichungen vom opaken Rasterizer, jede davon zwingend fuer korrektes Glas:</p>
 * <ol>
 *   <li><b>Kein Z-Write.</b> Der Z-Buffer wird nur <em>gelesen</em> (Objekte im Becken
 *       verdecken die Rueckwand korrekt), aber nicht beschrieben. Sonst wuerde die
 *       vordere Glasscheibe alles dahinter Liegende wegtesten.</li>
 *   <li><b>Kein Backface-Culling.</b> Bei einem Glaskasten sieht man die Rueckwaende von
 *       innen; deren Dreiecke sind aus Kamerasicht rueckseitig und wuerden verworfen.</li>
 *   <li><b>Sortierung back-to-front.</b> Alpha-Blending ist nicht kommutativ. Die Dreiecke
 *       werden vor dem Zeichnen nach ihrem View-Raum-Schwerpunkt sortiert (Kamera blickt
 *       entlang -Z, also zuerst die kleinsten z-Werte = am weitesten hinten).</li>
 * </ol>
 *
 * <p>Bewusst als eigene Klasse im Aquarium-Paket und nicht als Ueberladung in
 * {@code rayphong.Rasterizer}: der gemeinsam genutzte Rasterizer bleibt unveraendert und
 * damit fuer FThreeDViewer, RayPhongEditor und alle Phase-Demos risikofrei.</p>
 */
public final class FAlphaRasterizer {

    private FAlphaRasterizer() {
    }

    /** Ein Dreieck-Vertex mit allen interpolierbaren Attributen (analog Rasterizer.ClipVertex). */
    private static final class AlphaVertex {
        final Vec4 clip;
        final Vec3 worldPos;
        final Vec3 worldNormal;
        final Vec2 uv;

        AlphaVertex(Vec4 clip, Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
            this.clip = clip;
            this.worldPos = worldPos;
            this.worldNormal = worldNormal;
            this.uv = uv;
        }

        static AlphaVertex lerp(AlphaVertex a, AlphaVertex b, float t) {
            Vec4 c = new Vec4(
                    a.clip.x + (b.clip.x - a.clip.x) * t,
                    a.clip.y + (b.clip.y - a.clip.y) * t,
                    a.clip.z + (b.clip.z - a.clip.z) * t,
                    a.clip.w + (b.clip.w - a.clip.w) * t);
            return new AlphaVertex(c,
                    Vec3.lerp(a.worldPos, b.worldPos, t),
                    Vec3.lerp(a.worldNormal, b.worldNormal, t),
                    Vec2.lerp(a.uv, b.uv, t));
        }
    }

    /** Ein sortierbares Dreieck mit Tiefenschluessel fuer die Back-to-Front-Reihenfolge. */
    private static final class SortedTriangle {
        final AlphaVertex a, b, c;
        final float viewDepth;

        SortedTriangle(AlphaVertex a, AlphaVertex b, AlphaVertex c, float viewDepth) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.viewDepth = viewDepth;
        }
    }

    private static final Comparator<SortedTriangle> BACK_TO_FRONT = new Comparator<SortedTriangle>() {
        @Override
        public int compare(SortedTriangle o1, SortedTriangle o2) {
            // Kamera blickt entlang -Z: kleinere (negativere) z-Werte liegen weiter hinten.
            return Float.compare(o1.viewDepth, o2.viewDepth);
        }
    };

    /**
     * Rendert {@code mesh} transparent in {@code target}.
     *
     * @param zBuffer     Z-Buffer aus dem opaken Pass; wird nur gelesen, nie geschrieben
     * @param shader      liefert die Fragmentfarbe; ein Alpha-Anteil im zurueckgegebenen ARGB
     *                    wird mit {@code globalAlpha} multipliziert
     * @param globalAlpha Deckkraft des gesamten Meshes, 0 = unsichtbar, 1 = deckend
     */
    public static void render(Mesh mesh, Mat4 model, Mat4 view, Mat4 projection,
                               BufferedImage target, float[] zBuffer,
                               Rasterizer.FragmentShader shader, float globalAlpha) {

        if (globalAlpha <= 0.001f) {
            return;
        }
        float alpha = Math.min(1f, globalAlpha);

        int width = target.getWidth();
        int height = target.getHeight();

        int vCount = mesh.positions.length;
        Vec3[] worldPos = new Vec3[vCount];
        Vec3[] worldNormal = new Vec3[vCount];
        Vec3[] viewPos = new Vec3[vCount];
        Vec4[] clipPos = new Vec4[vCount];

        for (int i = 0; i < vCount; i++) {
            worldPos[i] = model.transform(mesh.positions[i], 1f).toVec3PerspectiveDivide();
            worldNormal[i] = model.transformDirection(mesh.normals[i]).normalize();
            viewPos[i] = view.transform(worldPos[i], 1f).toVec3PerspectiveDivide();
            clipPos[i] = projection.transform(viewPos[i], 1f);
        }
        Vec2[] uvs = mesh.uvs;

        int[] faces = mesh.faces;
        int triCount = faces.length / 3;
        List<SortedTriangle> queue = new ArrayList<SortedTriangle>(triCount + 4);

        for (int t = 0; t < triCount; t++) {
            int i0 = faces[t * 3];
            int i1 = faces[t * 3 + 1];
            int i2 = faces[t * 3 + 2];

            // KEIN Backface-Culling — siehe Klassendoku.

            AlphaVertex v0 = new AlphaVertex(clipPos[i0], worldPos[i0], worldNormal[i0], uvs[i0]);
            AlphaVertex v1 = new AlphaVertex(clipPos[i1], worldPos[i1], worldNormal[i1], uvs[i1]);
            AlphaVertex v2 = new AlphaVertex(clipPos[i2], worldPos[i2], worldNormal[i2], uvs[i2]);

            float depth = (viewPos[i0].z + viewPos[i1].z + viewPos[i2].z) / 3f;

            boolean in0 = isInsideNear(v0);
            boolean in1 = isInsideNear(v1);
            boolean in2 = isInsideNear(v2);

            if (in0 && in1 && in2) {
                queue.add(new SortedTriangle(v0, v1, v2, depth));
                continue;
            }
            if (!in0 && !in1 && !in2) {
                continue;
            }

            List<AlphaVertex> polygon = clipNearPlane(v0, v1, v2);
            for (int k = 0; k + 2 < polygon.size(); k++) {
                queue.add(new SortedTriangle(polygon.get(0), polygon.get(k + 1), polygon.get(k + 2), depth));
            }
        }

        SortedTriangle[] sorted = queue.toArray(new SortedTriangle[queue.size()]);
        Arrays.sort(sorted, BACK_TO_FRONT);

        for (int i = 0; i < sorted.length; i++) {
            blendTriangle(sorted[i].a, sorted[i].b, sorted[i].c,
                    width, height, target, zBuffer, shader, alpha);
        }
    }

    private static boolean isInsideNear(AlphaVertex v) {
        return v.clip.z + v.clip.w > 1e-6f;
    }

    private static float intersectNear(AlphaVertex a, AlphaVertex b) {
        float da = a.clip.z + a.clip.w;
        float db = b.clip.z + b.clip.w;
        return da / (da - db);
    }

    /** Sutherland-Hodgman gegen die Near-Plane, identisches Verfahren wie im opaken Rasterizer. */
    private static List<AlphaVertex> clipNearPlane(AlphaVertex v0, AlphaVertex v1, AlphaVertex v2) {
        List<AlphaVertex> input = new ArrayList<AlphaVertex>(3);
        input.add(v0);
        input.add(v1);
        input.add(v2);

        List<AlphaVertex> output = new ArrayList<AlphaVertex>(4);
        int n = input.size();
        for (int i = 0; i < n; i++) {
            AlphaVertex cur = input.get(i);
            AlphaVertex next = input.get((i + 1) % n);
            boolean curInside = isInsideNear(cur);
            boolean nextInside = isInsideNear(next);

            if (curInside) {
                output.add(cur);
                if (!nextInside) {
                    output.add(AlphaVertex.lerp(cur, next, intersectNear(cur, next)));
                }
            } else if (nextInside) {
                output.add(AlphaVertex.lerp(cur, next, intersectNear(cur, next)));
            }
        }
        return output;
    }

    private static void blendTriangle(AlphaVertex a, AlphaVertex b, AlphaVertex c,
                                       int width, int height,
                                       BufferedImage target, float[] zBuffer,
                                       Rasterizer.FragmentShader shader, float globalAlpha) {
        Vec4 c0 = a.clip;
        Vec4 c1 = b.clip;
        Vec4 c2 = c.clip;

        float invW0 = 1f / c0.w;
        float invW1 = 1f / c1.w;
        float invW2 = 1f / c2.w;

        Vec3 ndc0 = c0.toVec3PerspectiveDivide();
        Vec3 ndc1 = c1.toVec3PerspectiveDivide();
        Vec3 ndc2 = c2.toVec3PerspectiveDivide();

        float sx0 = (ndc0.x * 0.5f + 0.5f) * width;
        float sy0 = (1f - (ndc0.y * 0.5f + 0.5f)) * height;
        float sx1 = (ndc1.x * 0.5f + 0.5f) * width;
        float sy1 = (1f - (ndc1.y * 0.5f + 0.5f)) * height;
        float sx2 = (ndc2.x * 0.5f + 0.5f) * width;
        float sy2 = (1f - (ndc2.y * 0.5f + 0.5f)) * height;

        float area = edgeFunction(sx0, sy0, sx1, sy1, sx2, sy2);
        if (Math.abs(area) < 1e-6f) {
            return;
        }

        // Ohne Culling koennen Dreiecke negativ orientiert ankommen. Statt sie zu verwerfen,
        // wird das Vorzeichen der baryzentrischen Koordinaten mitgefuehrt — sonst waere
        // exakt die Haelfte des Glaskastens unsichtbar.
        float sign = area < 0f ? -1f : 1f;

        int minX = clamp((int) Math.floor(Math.min(sx0, Math.min(sx1, sx2))), 0, width);
        int maxX = clamp((int) Math.ceil(Math.max(sx0, Math.max(sx1, sx2))), 0, width);
        int minY = clamp((int) Math.floor(Math.min(sy0, Math.min(sy1, sy2))), 0, height);
        int maxY = clamp((int) Math.ceil(Math.max(sy0, Math.max(sy1, sy2))), 0, height);

        for (int py = minY; py < maxY; py++) {
            for (int px = minX; px < maxX; px++) {
                float sampleX = px + 0.5f;
                float sampleY = py + 0.5f;

                float w0 = edgeFunction(sx1, sy1, sx2, sy2, sampleX, sampleY) / area;
                float w1 = edgeFunction(sx2, sy2, sx0, sy0, sampleX, sampleY) / area;
                float w2 = edgeFunction(sx0, sy0, sx1, sy1, sampleX, sampleY) / area;

                if (w0 * sign < 0f || w1 * sign < 0f || w2 * sign < 0f) {
                    continue;
                }
                if (sign < 0f) {
                    w0 = -w0;
                    w1 = -w1;
                    w2 = -w2;
                }

                float depth = w0 * ndc0.z + w1 * ndc1.z + w2 * ndc2.z;

                int zIdx = py * width + px;
                if (depth >= zBuffer[zIdx]) {
                    continue; // etwas Opakes liegt davor
                }
                // Bewusst KEIN zBuffer[zIdx] = depth — transparente Flaechen verdecken nichts.

                float interpInvW = w0 * invW0 + w1 * invW1 + w2 * invW2;
                if (Math.abs(interpInvW) < 1e-9f) {
                    continue;
                }
                float pw0 = w0 * invW0 / interpInvW;
                float pw1 = w1 * invW1 / interpInvW;
                float pw2 = w2 * invW2 / interpInvW;

                Vec3 pWorld = a.worldPos.scale(pw0)
                        .add(b.worldPos.scale(pw1))
                        .add(c.worldPos.scale(pw2));

                Vec3 nWorld = a.worldNormal.scale(pw0)
                        .add(b.worldNormal.scale(pw1))
                        .add(c.worldNormal.scale(pw2))
                        .normalize();

                Vec2 uv = new Vec2(
                        a.uv.u * pw0 + b.uv.u * pw1 + c.uv.u * pw2,
                        a.uv.v * pw0 + b.uv.v * pw1 + c.uv.v * pw2);

                int src = shader.shade(pWorld, nWorld, uv);
                float srcAlpha = ((src >>> 24) & 0xFF) / 255f * globalAlpha;
                if (srcAlpha <= 0.002f) {
                    continue;
                }

                int dst = target.getRGB(px, py);
                target.setRGB(px, py, blend(src, dst, srcAlpha));
            }
        }
    }

    /** Standard "source over": {@code out = src*a + dst*(1-a)}, Ergebnis bleibt voll deckend. */
    private static int blend(int src, int dst, float a) {
        int sr = (src >> 16) & 0xFF;
        int sg = (src >> 8) & 0xFF;
        int sb = src & 0xFF;
        int dr = (dst >> 16) & 0xFF;
        int dg = (dst >> 8) & 0xFF;
        int db = dst & 0xFF;

        int r = (int) (sr * a + dr * (1f - a));
        int g = (int) (sg * a + dg * (1f - a));
        int b = (int) (sb * a + db * (1f - a));

        return 0xFF000000 | (clamp(r, 0, 255) << 16) | (clamp(g, 0, 255) << 8) | clamp(b, 0, 255);
    }

    private static float edgeFunction(float ax, float ay, float bx, float by, float cx, float cy) {
        return (cx - ax) * (by - ay) - (cy - ay) * (bx - ax);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
