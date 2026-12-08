package com.dan.fshoal;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Prozedurale Fisch-Geometrie f&uuml;r {@link FShoal} &mdash; ohne externe OBJ-Datei.
 *
 * <p>Aufbau (lokales Koordinatensystem, Nase zeigt nach <b>+Z</b>):</p>
 * <ul>
 *   <li><b>K&ouml;rper:</b> Rotationsk&ouml;rper um die Z-Achse mit Fischprofil
 *       {@code r(u) = sin(pi*u^0.62) * (1 - 0.62*u)}, lateral gestaucht (X schmaler als Y).</li>
 *   <li><b>Flossen:</b> d&uuml;nne, beidseitig gemalte Klingen (Prismen mit Rim), damit sie
 *       trotz Backface-Culling aus jeder Richtung sichtbar sind: Schwanzflosse (gegabelt),
 *       R&uuml;ckenflosse, Afterflosse und zwei Brustflossen.</li>
 *   <li><b>Schwanzschlag:</b> {@link #buildFrames} backt eine ganze Serie leicht
 *       unterschiedlich gebogener Meshes vor. Zur Laufzeit w&auml;hlt jeder Fisch nur noch
 *       einen Frame aus &mdash; kein Mesh-Neuaufbau pro Bild.</li>
 * </ul>
 *
 * <p>Normalen werden per Fl&auml;chen-Akkumulation gegl&auml;ttet; die Wickelreihenfolge ist so
 * gew&auml;hlt, dass alle Au&szlig;enfl&auml;chen nach au&szlig;en zeigen (Backface-Culling des
 * {@code Rasterizer} bleibt aktiv).</p>
 *
 * @author com.dan
 */
public final class FFishMesh {

    /** Standard-Aufl&ouml;sung des K&ouml;rpers (Ringe entlang der L&auml;ngsachse). */
    public static final int DEFAULT_STACKS = 9;

    /** Standard-Aufl&ouml;sung des K&ouml;rpers (Segmente um die L&auml;ngsachse). */
    public static final int DEFAULT_SLICES = 8;

    /** Maximaler K&ouml;rperradius im lokalen System. */
    private static final float BODY_RADIUS = 0.190f;

    /** Laterale Stauchung: X-Radius = {@code r * SQUASH_X}. */
    private static final float SQUASH_X = 0.62f;

    /** Vertikale Streckung: Y-Radius = {@code r * STRETCH_Y}. */
    private static final float STRETCH_Y = 1.20f;

    /** Halbe Dicke der Flossenklingen. */
    private static final float FIN_THICKNESS = 0.010f;

    /** Z-Wert, ab dem die Schwanzbiegung einsetzt. */
    private static final float BEND_START_Z = 0.18f;

    /** Z-Wert, an dem die Schwanzbiegung maximal ist. */
    private static final float BEND_END_Z = -0.78f;

    private FFishMesh() {
    }

    // =================================================================== API

    /** Fisch in Standardaufl&ouml;sung, ungebogen. */
    public static Mesh build() {
        return build(DEFAULT_STACKS, DEFAULT_SLICES, 0f);
    }

    /**
     * Baut einen Fisch.
     *
     * @param stacks Ringe entlang der L&auml;ngsachse (&ge; 3)
     * @param slices Segmente um die L&auml;ngsachse (&ge; 3)
     * @param bend   seitliche Auslenkung des Schwanzes in lokalen Einheiten
     *               (typisch -0.12 .. +0.12; 0 = gerade)
     */
    public static Mesh build(int stacks, int slices, float bend) {
        Builder b = new Builder();
        addBody(b, Math.max(3, stacks), Math.max(3, slices));
        addFins(b);
        b.bendTail(bend);
        return b.toMesh();
    }

    /**
     * Backt eine Schwanzschlag-Animation als Mesh-Serie vor. Frame {@code i} entspricht der
     * Phase {@code 2*pi*i/frames}, die Auslenkung folgt einer Sinuskurve.
     *
     * @param frames    Anzahl Phasen (&ge; 1); 8 reicht optisch v&ouml;llig
     * @param amplitude maximale seitliche Auslenkung des Schwanzendes
     */
    public static Mesh[] buildFrames(int stacks, int slices, int frames, float amplitude) {
        int n = Math.max(1, frames);
        Mesh[] result = new Mesh[n];
        for (int i = 0; i < n; i++) {
            float phase = (float) (2.0 * Math.PI * i / n);
            result[i] = build(stacks, slices, (float) Math.sin(phase) * amplitude);
        }
        return result;
    }

    // ================================================================ K&ouml;rper

    /** Fischprofil: Radius bei relativer L&auml;nge {@code u} (0 = Nase, 1 = Schwanzwurzel). */
    private static float profile(float u) {
        double s = Math.sin(Math.PI * Math.pow(u, 0.62));
        return (float) (s * (1.0 - 0.62 * u)) * BODY_RADIUS;
    }

    private static void addBody(Builder b, int stacks, int slices) {
        int base = b.vertexCount();

        for (int i = 0; i <= stacks; i++) {
            float u = (float) i / stacks;
            float r = profile(u);
            float rx = r * SQUASH_X;
            float ry = r * STRETCH_Y;
            float z = 0.5f - u;                       // Nase +0.5, Schwanzwurzel -0.5
            for (int j = 0; j < slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float x = (float) (rx * Math.cos(theta));
                float y = (float) (ry * Math.sin(theta));
                b.addVertex(x, y, z, u, (float) j / slices);
            }
        }

        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int j1 = (j + 1) % slices;
                int a = base + i * slices + j;
                int c = base + i * slices + j1;
                int d = base + (i + 1) * slices + j;
                int e = base + (i + 1) * slices + j1;
                // Wickelreihenfolge geprueft: Normalen zeigen radial nach aussen.
                b.addTriangle(a, d, e);
                b.addTriangle(a, e, c);
            }
        }
    }

    // ================================================================ Flossen

    private static void addFins(Builder b) {
        // Schwanzflosse, gegabelt: Wurzel -> oberer Lappen -> Kerbe -> unterer Lappen.
        // Fan-Triangulierung ab Index 0 bleibt fuer diese Form im Inneren der Kontur.
        addBlade(b, new float[][] {
                { -0.42f,  0.00f },
                { -0.74f,  0.23f },
                { -0.62f,  0.00f },
                { -0.74f, -0.23f }
        }, 0f, 0f, 0f, FIN_THICKNESS);

        // Rueckenflosse
        addBlade(b, new float[][] {
                {  0.12f,  0.11f },
                {  0.00f,  0.25f },
                { -0.28f,  0.10f }
        }, 0f, 0f, 0f, FIN_THICKNESS);

        // Afterflosse
        addBlade(b, new float[][] {
                { -0.12f, -0.10f },
                { -0.26f, -0.21f },
                { -0.36f, -0.09f }
        }, 0f, 0f, 0f, FIN_THICKNESS);

        // Brustflossen: in der ZY-Ebene gebaut, dann um Z gedreht, damit sie seitlich abstehen.
        float pect = (float) Math.toRadians(72);
        float[][] pectoral = {
                {  0.14f,  0.00f },
                { -0.02f,  0.17f },
                { -0.12f,  0.03f }
        };
        addBlade(b, pectoral,  pect, 0.055f, -0.02f, FIN_THICKNESS * 0.8f);
        addBlade(b, mirrorY(pectoral), -pect, -0.055f, -0.02f, FIN_THICKNESS * 0.8f);
    }

    private static float[][] mirrorY(float[][] poly) {
        float[][] out = new float[poly.length][2];
        for (int i = 0; i < poly.length; i++) {
            out[i][0] = poly[i][0];
            out[i][1] = -poly[i][1];
        }
        return out;
    }

    /**
     * F&uuml;gt eine d&uuml;nne Klinge (Prisma) hinzu.
     *
     * @param poly      Kontur als {@code {z, y}}-Paare in der ZY-Ebene
     * @param rotZ      Drehung um die Z-Achse (Radiant), f&uuml;r seitlich abstehende Flossen
     * @param offsetX   Verschiebung nach der Drehung
     * @param offsetY   Verschiebung nach der Drehung
     * @param thickness halbe Dicke
     */
    private static void addBlade(Builder b, float[][] poly, float rotZ,
                                 float offsetX, float offsetY, float thickness) {
        float[][] p = ensureCcw(poly);
        int n = p.length;
        int base = b.vertexCount();

        float cos = (float) Math.cos(rotZ);
        float sin = (float) Math.sin(rotZ);

        // Vorderseite (+X), danach Rueckseite (-X) mit identischer Indizierung.
        for (int side = 0; side < 2; side++) {
            float x = (side == 0) ? thickness : -thickness;
            for (int i = 0; i < n; i++) {
                float y = p[i][1];
                float z = p[i][0];
                float rx = x * cos - y * sin + offsetX;
                float ry = x * sin + y * cos + offsetY;
                b.addVertex(rx, ry, z, (z + 1f) * 0.5f, (y + 1f) * 0.5f);
            }
        }

        int f = base;          // Index der Vorderseite
        int back = base + n;   // Index der Rueckseite

        // Vorderseite: Fan, Normale +X (durch ensureCcw garantiert).
        for (int i = 1; i < n - 1; i++) {
            b.addTriangle(f, f + i, f + i + 1);
        }
        // Rueckseite: umgekehrte Wickelreihenfolge, Normale -X.
        for (int i = 1; i < n - 1; i++) {
            b.addTriangle(back, back + i + 1, back + i);
        }
        // Rand: (F_i, B_i, B_i+1), (F_i, B_i+1, F_i+1) -> Normale zeigt nach aussen.
        for (int i = 0; i < n; i++) {
            int i1 = (i + 1) % n;
            b.addTriangle(f + i, back + i, back + i1);
            b.addTriangle(f + i, back + i1, f + i1);
        }
    }

    /**
     * Sorgt daf&uuml;r, dass die Kontur so orientiert ist, dass die Fan-Triangulierung bei
     * {@code x = +thickness} Normalen in +X-Richtung erzeugt. Kriterium ist das Vorzeichen
     * der doppelten Fl&auml;che {@code sum(y_i*z_i+1 - y_i+1*z_i)}, das exakt der
     * X-Komponente des Kreuzprodukts der Fan-Dreiecke entspricht.
     */
    private static float[][] ensureCcw(float[][] poly) {
        double s = 0;
        int n = poly.length;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            s += (double) poly[i][1] * poly[j][0] - (double) poly[j][1] * poly[i][0];
        }
        if (s >= 0) {
            return poly;
        }
        float[][] out = new float[n][];
        for (int i = 0; i < n; i++) {
            out[i] = poly[n - 1 - i];
        }
        return out;
    }

    // ================================================================ Builder

    /** Sammelt Vertices/Faces und berechnet am Ende gegl&auml;ttete Normalen. */
    private static final class Builder {

        private final List<float[]> pos = new ArrayList<float[]>();
        private final List<float[]> uv = new ArrayList<float[]>();
        private final List<int[]> tris = new ArrayList<int[]>();

        int vertexCount() {
            return pos.size();
        }

        void addVertex(float x, float y, float z, float u, float v) {
            pos.add(new float[] { x, y, z });
            uv.add(new float[] { u, v });
        }

        void addTriangle(int a, int b, int c) {
            tris.add(new int[] { a, b, c });
        }

        /** Biegt alles hinter {@link #BEND_START_Z} quadratisch zunehmend zur Seite. */
        void bendTail(float amount) {
            if (Math.abs(amount) < 1e-6f) {
                return;
            }
            float span = BEND_START_Z - BEND_END_Z;
            for (int i = 0; i < pos.size(); i++) {
                float[] p = pos.get(i);
                float t = (BEND_START_Z - p[2]) / span;
                if (t <= 0f) {
                    continue;
                }
                if (t > 1f) {
                    t = 1f;
                }
                p[0] += amount * t * t;
            }
        }

        Mesh toMesh() {
            int vn = pos.size();
            Vec3[] positions = new Vec3[vn];
            Vec2[] uvs = new Vec2[vn];
            float[][] acc = new float[vn][3];

            for (int i = 0; i < vn; i++) {
                float[] p = pos.get(i);
                positions[i] = new Vec3(p[0], p[1], p[2]);
                float[] t = uv.get(i);
                uvs[i] = new Vec2(t[0], t[1]);
            }

            int[] faces = new int[tris.size() * 3];
            for (int t = 0; t < tris.size(); t++) {
                int[] tri = tris.get(t);
                faces[t * 3] = tri[0];
                faces[t * 3 + 1] = tri[1];
                faces[t * 3 + 2] = tri[2];

                float[] a = pos.get(tri[0]);
                float[] b = pos.get(tri[1]);
                float[] c = pos.get(tri[2]);
                float e1x = b[0] - a[0], e1y = b[1] - a[1], e1z = b[2] - a[2];
                float e2x = c[0] - a[0], e2y = c[1] - a[1], e2z = c[2] - a[2];
                float nx = e1y * e2z - e1z * e2y;
                float ny = e1z * e2x - e1x * e2z;
                float nz = e1x * e2y - e1y * e2x;
                for (int k = 0; k < 3; k++) {
                    acc[tri[k]][0] += nx;
                    acc[tri[k]][1] += ny;
                    acc[tri[k]][2] += nz;
                }
            }

            Vec3[] normals = new Vec3[vn];
            for (int i = 0; i < vn; i++) {
                float[] n = acc[i];
                float len = (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
                if (len < 1e-9f) {
                    // Degenerierter Pol-Vertex: radiale Ersatznormale, notfalls +Z.
                    float[] p = pos.get(i);
                    float rl = (float) Math.sqrt(p[0] * p[0] + p[1] * p[1]);
                    normals[i] = rl > 1e-6f
                            ? new Vec3(p[0] / rl, p[1] / rl, 0f)
                            : new Vec3(0f, 0f, p[2] >= 0 ? 1f : -1f);
                } else {
                    normals[i] = new Vec3(n[0] / len, n[1] / len, n[2] / len);
                }
            }

            return new Mesh(positions, normals, uvs, faces);
        }
    }
}
