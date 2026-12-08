package com.dan.freactionchamber;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Erzeugt die Spezial-Meshes der {@link FReactionChamber}, die über die generischen Primitive
 * in {@link com.dan.rayphong.MeshFactory} hinausgehen — vor allem das <b>Flüssigkeitsvolumen</b>
 * mit gewellter Oberfläche.
 *
 * <p>Die Flüssigkeit ist ein eigenständiger, geschlossener Körper (Boden-Halbkugel + Mantel +
 * Deckelscheibe) und kein per Clip beschnittenes Glas: nur so bekommt die Oberfläche eine
 * eigene Normale und damit den charakteristischen Glanzstreifen, wenn die Welle darüberläuft.</p>
 *
 * <p>Lokales Koordinatensystem wie bei {@link com.dan.rayphong.MeshFactory#testTube}: der
 * tiefste Punkt liegt bei {@code y = 0}, die Y-Achse ist die Rotationsachse.</p>
 *
 * <p>Java 8 kompatibel.</p>
 */
public final class FTubeMeshFactory {

    private FTubeMeshFactory() {
    }

    /** Frequenz der Hauptwelle, bezogen auf den Flüssigkeitsdurchmesser (vgl. ReagenzglasBar). */
    private static final float WAVE_K1 = 2.5f;
    /** Frequenz der Oberwelle — bewusst kein ganzzahliges Vielfaches, erzeugt die Asymmetrie. */
    private static final float WAVE_K2 = 1.3f;
    /** Amplitudenanteil der Oberwelle. */
    private static final float WAVE_SUB = 0.4f;

    /**
     * Flüssigkeitskörper in einem Reagenzglas.
     *
     * @param radius Innenradius der Flüssigkeit (etwas kleiner als der Glasradius)
     * @param surfaceY Höhe der Oberfläche über dem tiefsten Punkt, in {@code [0, tubeHeight]}
     * @param waveAmp Wellenamplitude in Weltunits (0 = spiegelglatt)
     * @param wavePhase fortlaufender Phasenwinkel der Welle
     * @param radialSegments Segmente um die Y-Achse (&gt;= 3)
     * @param capSegments Ringe der unteren Halbkugel (&gt;= 1)
     * @return Mesh, oder {@code null} wenn die Füllhöhe praktisch null ist
     */
    public static Mesh liquid(float radius, float surfaceY, float waveAmp, float wavePhase,
                               int radialSegments, int capSegments) {
        if (surfaceY <= 1e-4f || radius <= 0f) {
            return null;
        }

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // --- Profil von der Oberflaeche (oben) abwaerts zum tiefsten Punkt -------------------
        // Eintraege: {y, ringRadius, normalY, normalRadialScale}
        List<float[]> profile = new ArrayList<float[]>();

        if (surfaceY > radius) {
            // Mantelanteil: von der Oberflaeche bis zum Aequator der Bodenkuppe.
            int shaftSegments = Math.max(1, capSegments / 2);
            for (int i = 0; i <= shaftSegments; i++) {
                float t = (float) i / shaftSegments;
                profile.add(new float[]{surfaceY + (radius - surfaceY) * t, radius, 0f, 1f});
            }
            // Volle Bodenkuppe.
            for (int i = 1; i <= capSegments; i++) {
                float a = (float) (Math.PI / 2.0 * i / capSegments);
                profile.add(new float[]{radius - radius * (float) Math.sin(a),
                        radius * (float) Math.cos(a), -(float) Math.sin(a), (float) Math.cos(a)});
            }
        } else {
            // Nur ein Teil der Bodenkuppe ist gefuellt: Startwinkel aus der Oberflaechenhoehe.
            // y = radius - radius*sin(a)  ->  sin(a) = (radius - y) / radius
            float sinStart = Math.max(-1f, Math.min(1f, (radius - surfaceY) / radius));
            float aStart = (float) Math.asin(sinStart);
            float aEnd = (float) (Math.PI / 2.0);
            for (int i = 0; i <= capSegments; i++) {
                float a = aStart + (aEnd - aStart) * i / capSegments;
                profile.add(new float[]{radius - radius * (float) Math.sin(a),
                        radius * (float) Math.cos(a), -(float) Math.sin(a), (float) Math.cos(a)});
            }
        }

        float surfaceRadius = profile.get(0)[1];
        int rowLen = radialSegments + 1;

        // --- Mantel/Kuppe als Rotationskoerper ---------------------------------------------
        for (int i = 0; i < profile.size(); i++) {
            float[] p = profile.get(i);
            float v = (float) i / Math.max(1, profile.size() - 1);
            for (int j = 0; j <= radialSegments; j++) {
                float u = (float) j / radialSegments;
                float theta = (float) (u * 2 * Math.PI);
                float cos = (float) Math.cos(theta);
                float sin = (float) Math.sin(theta);
                float x = cos * p[1];
                float z = sin * p[1];
                // Nur der oberste Ring folgt der Welle, damit Mantel und Deckel luecklos schliessen.
                float y = i == 0 ? p[0] + waveY(x, z, radius, waveAmp, wavePhase) : p[0];
                positions.add(new Vec3(x, y, z));
                normals.add(new Vec3(cos * p[3], p[2], sin * p[3]).normalize());
                uvs.add(new Vec2(u, v));
            }
        }
        for (int i = 0; i < profile.size() - 1; i++) {
            for (int j = 0; j < radialSegments; j++) {
                int a = i * rowLen + j;
                int b = a + rowLen;
                int c = a + 1;
                int d = b + 1;
                faces.add(a);
                faces.add(c);
                faces.add(b);
                faces.add(c);
                faces.add(d);
                faces.add(b);
            }
        }

        // --- Oberflaechenscheibe mit Welle --------------------------------------------------
        // Konzentrische Ringe, damit die Welle auch in der Mitte der Oberflaeche sichtbar ist
        // (eine Triangle-Fan-Scheibe haette nur am Rand Auslenkung).
        int surfRings = Math.max(2, capSegments);
        int surfBase = positions.size();
        for (int i = 0; i <= surfRings; i++) {
            float rr = surfaceRadius * (1f - (float) i / surfRings); // aussen -> Mitte
            for (int j = 0; j <= radialSegments; j++) {
                float u = (float) j / radialSegments;
                float theta = (float) (u * 2 * Math.PI);
                float x = (float) Math.cos(theta) * rr;
                float z = (float) Math.sin(theta) * rr;
                float y = profile.get(0)[0] + waveY(x, z, radius, waveAmp, wavePhase);
                positions.add(new Vec3(x, y, z));
                normals.add(waveNormal(x, z, radius, waveAmp, wavePhase));
                uvs.add(new Vec2(0.5f + 0.5f * x / Math.max(1e-4f, surfaceRadius),
                        0.5f + 0.5f * z / Math.max(1e-4f, surfaceRadius)));
            }
        }
        for (int i = 0; i < surfRings; i++) {
            for (int j = 0; j < radialSegments; j++) {
                int a = surfBase + i * rowLen + j;
                int b = a + rowLen;
                int c = a + 1;
                int d = b + 1;
                // Umgekehrte Wickelrichtung gegenueber dem Mantel: die Scheibe schaut nach oben.
                faces.add(a);
                faces.add(b);
                faces.add(c);
                faces.add(c);
                faces.add(b);
                faces.add(d);
            }
        }

        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Flache Schaumkrone: eine leicht über der Flüssigkeitsoberfläche schwebende Scheibe.
     * Wird mit hoher Ambient- und geringer Specular-Komponente gerendert und ergibt so den
     * matten, weißen Schaumfilm der ReagenzglasBar.
     */
    public static Mesh foamDisc(float radius, float y, int radialSegments) {
        return foamDisc(radius, y, radialSegments, 0f, 0f, 0f, 1f, 4);
    }

    /** @deprecated Ohne {@code rings} bleibt der Schaum eine Fächer-Scheibe — siehe Überladung. */
    @Deprecated
    public static Mesh foamDisc(float radius, float y, int radialSegments,
                                 float waveAmp, float wavePhase, float lift, float waveRadius) {
        return foamDisc(radius, y, radialSegments, waveAmp, wavePhase, lift, waveRadius, 4);
    }

    /**
     * Schaumkrone, die <b>derselben Welle folgt</b> wie die Flüssigkeit darunter. Ohne die
     * gemeinsame Auslenkung würde die flache Scheibe die gewellte Oberfläche durchdringen —
     * das erzeugt Z-Fighting und sieht als dunkle Fleckenbildung im Schaum aus.
     *
     * @param y Basishöhe (Flüssigkeitsoberfläche)
     * @param lift konstanter Abstand über der Oberfläche
     * @param waveRadius Bezugsradius der Wellenfunktion (Flüssigkeitsradius!)
     */
    public static Mesh foamDisc(float radius, float y, int radialSegments,
                                 float waveAmp, float wavePhase, float lift, float waveRadius,
                                 int rings) {
        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Konzentrische Ringe statt Dreiecksfaecher: die Fluessigkeitsoberflaeche darunter ist
        // ebenfalls in Ringen aufgebaut. Eine Faecher-Scheibe wuerde zwischen Mittelpunkt und
        // Rand linear interpolieren und dabei durch die gewellte Oberflaeche stossen — sichtbar
        // als ausgefranste, zerrissene Schaumkrone.
        int r = Math.max(2, rings);
        int rowLen = radialSegments + 1;
        for (int i = 0; i <= r; i++) {
            float rr = radius * (1f - (float) i / r);
            for (int j = 0; j <= radialSegments; j++) {
                float theta = (float) ((double) j / radialSegments * 2 * Math.PI);
                float cos = (float) Math.cos(theta);
                float sin = (float) Math.sin(theta);
                float x = cos * rr;
                float z = sin * rr;
                positions.add(new Vec3(x, y + lift + waveY(x, z, waveRadius, waveAmp, wavePhase), z));
                normals.add(new Vec3(0, 1, 0));
                uvs.add(new Vec2(0.5f + 0.5f * cos * (rr / Math.max(1e-4f, radius)),
                        0.5f + 0.5f * sin * (rr / Math.max(1e-4f, radius))));
            }
        }
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < radialSegments; j++) {
                int a = i * rowLen + j;
                int b = a + rowLen;
                int c = a + 1;
                int d = b + 1;
                faces.add(a);
                faces.add(b);
                faces.add(c);
                faces.add(c);
                faces.add(b);
                faces.add(d);
            }
        }
        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Radius der Flüssigkeitsoberfläche bei gegebener Füllhöhe — im Bereich der Bodenkuppe ist
     * die Oberfläche schmaler als der Rohrquerschnitt. Wird gebraucht, damit die Schaumkrone
     * bei fast leerem Glas nicht breiter ist als die Flüssigkeit darunter.
     */
    public static float surfaceRadius(float radius, float surfaceY) {
        if (surfaceY >= radius) {
            return radius;
        }
        if (surfaceY <= 0f) {
            return 0f;
        }
        float d = radius - surfaceY;
        return (float) Math.sqrt(Math.max(0f, radius * radius - d * d));
    }

    /**
     * Wellenauslenkung an einem Punkt der Oberfläche — zwei überlagerte Sinuswellen mit
     * nicht-harmonischen Frequenzen (identisches Rezept wie in der ReagenzglasBar, nur in
     * zwei Raumrichtungen statt einer).
     */
    public static float waveY(float x, float z, float radius, float amp, float phase) {
        if (amp <= 0f) {
            return 0f;
        }
        float u = x / Math.max(1e-4f, radius);
        float w = z / Math.max(1e-4f, radius);
        return (float) (Math.sin(u * Math.PI * WAVE_K1 + phase) * amp
                + Math.sin(w * Math.PI * WAVE_K2 + phase * 0.7) * amp * WAVE_SUB);
    }

    /** Analytische Normale der Wellenoberfläche (Kreuzprodukt der beiden Tangenten). */
    private static Vec3 waveNormal(float x, float z, float radius, float amp, float phase) {
        if (amp <= 0f) {
            return new Vec3(0, 1, 0);
        }
        float invR = 1f / Math.max(1e-4f, radius);
        float u = x * invR;
        float w = z * invR;
        float dydx = (float) (Math.cos(u * Math.PI * WAVE_K1 + phase) * amp * Math.PI * WAVE_K1 * invR);
        float dydz = (float) (Math.cos(w * Math.PI * WAVE_K2 + phase * 0.7) * amp * WAVE_SUB
                * Math.PI * WAVE_K2 * invR);
        return new Vec3(-dydx, 1f, -dydz).normalize();
    }

    private static Mesh toMesh(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs, List<Integer> faces) {
        Vec3[] pArr = positions.toArray(new Vec3[0]);
        Vec3[] nArr = normals.toArray(new Vec3[0]);
        Vec2[] uvArr = uvs.toArray(new Vec2[0]);
        int[] fArr = new int[faces.size()];
        for (int i = 0; i < fArr.length; i++) {
            fArr[i] = faces.get(i);
        }
        return new Mesh(pArr, nArr, uvArr, fArr);
    }
}
