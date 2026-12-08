package com.dan.fharborbasin;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Prozedurale Geometrie für {@link FHarborBasin} — Schiffsrümpfe, Kaimauern, Portalkräne und
 * die animierte Wasserfläche. Keine externen Assets, alles zur Laufzeit erzeugt.
 *
 * <p>Konventionen: Y ist oben, das Becken verläuft entlang Z, +Z zeigt Richtung Bug bzw.
 * Hafeneinfahrt. Ein Rumpf wird so gebaut, dass die Deckkante bei y≈0 liegt und der Kiel bei
 * y=-{@code depth} — damit entspricht die Modellposition y=0 exakt der Wasserlinie bei
 * Tiefgang 100 %; geringerer Tiefgang wird durch Anheben des Modells erreicht.</p>
 */
public final class FHarborMeshFactory {

    /** Völligkeit des Spantquerschnitts: kleiner = kastiger, 1.0 = Halbellipse. */
    private static final float SECTION_FULLNESS = 0.55f;

    private static final Map<String, Mesh> HULL_CACHE = new HashMap<String, Mesh>();
    private static Mesh unitBox;

    private FHarborMeshFactory() {
    }

    // ------------------------------------------------------------------ Box

    /**
     * Würfel mit Kantenlänge 1, zentriert im Ursprung, scharfe Kanten. Wird über eine
     * nicht-uniforme Skalierungsmatrix zu Kaimauern, Kranträgern und Deckshäusern gestreckt —
     * bei achsparallelen Normalen bleibt die Normalenrichtung dabei korrekt.
     */
    public static Mesh unitBox() {
        if (unitBox == null) {
            unitBox = MeshFactory.cube(1f);
        }
        return unitBox;
    }

    // ----------------------------------------------------------------- Rumpf

    /**
     * Schiffsrumpf mit Standard-Auflösung. Ergebnisse werden nach gerundeten Maßen gecacht,
     * damit pro Frame keine Geometrie neu entsteht.
     *
     * @param length Länge über alles (entlang Z)
     * @param beam   größte Breite (entlang X)
     * @param depth  Seitenhöhe Deckkante→Kiel (entlang -Y)
     */
    public static Mesh hull(float length, float beam, float depth) {
        String key = round2(length) + "/" + round2(beam) + "/" + round2(depth);
        Mesh cached = HULL_CACHE.get(key);
        if (cached == null) {
            cached = buildHull(length, beam, depth, 22, 16);
            HULL_CACHE.put(key, cached);
        }
        return cached;
    }

    /** Rumpf mit expliziter Auflösung, ohne Cache. */
    public static Mesh buildHull(float length, float beam, float depth, int stations, int sectionPoints) {
        stations = Math.max(6, stations);
        sectionPoints = Math.max(6, sectionPoints);

        float halfL = length * 0.5f;
        int ring = sectionPoints + 1;

        List<Vec3> pos = new ArrayList<Vec3>();
        List<Vec2> uv = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // --- 1. Rumpfschale: Loft über Spanten (eigene Vertexgruppe -> glatte Normalen)
        for (int i = 0; i <= stations; i++) {
            float t = (float) i / stations;
            float z = -halfL + length * t;
            float w = beam * 0.5f * widthFactor(t);
            float d = depth * depthFactor(t);
            float deckY = sheer(t) * depth;

            for (int j = 0; j <= sectionPoints; j++) {
                float s = (float) j / sectionPoints;
                double theta = Math.PI * (1.0 - s);
                float c = (float) Math.cos(theta);
                float sn = (float) Math.sin(theta);
                float x = w * signPow(c, SECTION_FULLNESS);
                float y = deckY - d * (float) Math.pow(Math.abs(sn), SECTION_FULLNESS);
                pos.add(new Vec3(x, y, z));
                uv.add(new Vec2(s, t * 3f));
            }
        }
        for (int i = 0; i < stations; i++) {
            for (int j = 0; j < sectionPoints; j++) {
                int a = i * ring + j;
                int b = a + ring;
                addQuad(faces, a, a + 1, b + 1, b);
            }
        }

        // --- 2. Deck: eigene Vertexgruppe, damit die Deckkante eine harte Kante bleibt
        int deckBase = pos.size();
        for (int i = 0; i <= stations; i++) {
            float t = (float) i / stations;
            float z = -halfL + length * t;
            float w = beam * 0.5f * widthFactor(t);
            float deckY = sheer(t) * depth;
            pos.add(new Vec3(-w, deckY, z));
            uv.add(new Vec2(0f, t * 3f));
            pos.add(new Vec3(w, deckY, z));
            uv.add(new Vec2(1f, t * 3f));
        }
        for (int i = 0; i < stations; i++) {
            int a = deckBase + i * 2;
            addQuad(faces, a, a + 1, a + 3, a + 2);
        }

        // --- 3. Spiegelheck (Station 0) als Fächer um den Sektionsmittelpunkt
        addCap(pos, uv, faces, 0, ring, sectionPoints);
        // --- 4. Bugabschluss (letzte Station) — bei starker Verjüngung nahezu ein Punkt
        addCap(pos, uv, faces, stations * ring, ring, sectionPoints);

        Vec3[] pArr = pos.toArray(new Vec3[0]);
        int[] fArr = toIntArray(faces);
        orientOutward(pArr, fArr);
        Vec3[] nArr = smoothNormals(pArr, fArr);
        return new Mesh(pArr, nArr, uv.toArray(new Vec2[0]), fArr);
    }

    /** Deckel über einen Spantring: Mittelpunkt einfügen und als Dreiecksfächer schließen. */
    private static void addCap(List<Vec3> pos, List<Vec2> uv, List<Integer> faces,
                                int ringStart, int ring, int sectionPoints) {
        float cx = 0f;
        float cy = 0f;
        float cz = 0f;
        for (int j = 0; j <= sectionPoints; j++) {
            Vec3 p = pos.get(ringStart + j);
            cx += p.x;
            cy += p.y;
            cz += p.z;
        }
        int n = sectionPoints + 1;
        Vec3 center = new Vec3(cx / n, cy / n, cz / n);

        int base = pos.size();
        pos.add(center);
        uv.add(new Vec2(0.5f, 0.5f));
        for (int j = 0; j <= sectionPoints; j++) {
            Vec3 p = pos.get(ringStart + j);
            pos.add(new Vec3(p.x, p.y, p.z));
            uv.add(new Vec2((float) j / sectionPoints, 0f));
        }
        for (int j = 0; j < sectionPoints; j++) {
            faces.add(Integer.valueOf(base));
            faces.add(Integer.valueOf(base + 1 + j));
            faces.add(Integer.valueOf(base + 2 + j));
        }
    }

    /** Breitenverlauf 0 (Heck) .. 1 (Bug): volles Mittelschiff, spitz zulaufender Bug. */
    private static float widthFactor(float t) {
        if (t < 0.28f) {
            return 0.80f + 0.20f * smoothstep(t / 0.28f);
        }
        if (t <= 0.62f) {
            return 1f;
        }
        float u = (t - 0.62f) / 0.38f;
        return 0.04f + 0.96f * (float) Math.pow(1f - u, 0.85);
    }

    /** Tiefgangsverlauf: Kiel läuft am Bug hoch, am Heck leicht an. */
    private static float depthFactor(float t) {
        if (t < 0.15f) {
            return 0.72f + 0.28f * smoothstep(t / 0.15f);
        }
        if (t <= 0.70f) {
            return 1f;
        }
        float u = (t - 0.70f) / 0.30f;
        return 1f - 0.62f * (float) Math.pow(u, 1.4);
    }

    /** Decksprung (Sheer): Deckkante steigt zu Bug und Heck hin an. */
    private static float sheer(float t) {
        float k = 2f * t - 1f;
        return 0.10f * k * k;
    }

    // ---------------------------------------------------------------- Wasser

    /**
     * Animierte Wasserfläche als Gitter-Mesh bei y≈0. Die Wellenhöhe ist eine Summe aus drei
     * Sinus-Zügen unterschiedlicher Richtung und Frequenz, die Normalen werden aus der
     * erzeugten Geometrie geglättet (weiche Glanzlichter statt harter Facetten).
     *
     * @param width      Ausdehnung entlang X
     * @param depth      Ausdehnung entlang Z
     * @param cols       Unterteilungen entlang X (>= 2)
     * @param rows       Unterteilungen entlang Z (>= 2)
     * @param time       Animationszeit in Sekunden
     * @param amplitude  maximale Wellenhöhe
     * @param wavelength Grundwellenlänge in Weltkoordinaten
     */
    public static Mesh waterGrid(float width, float depth, int cols, int rows,
                                  float time, float amplitude, float wavelength) {
        cols = Math.max(2, cols);
        rows = Math.max(2, rows);
        float hw = width * 0.5f;
        float hd = depth * 0.5f;
        float k = (float) (2 * Math.PI) / Math.max(0.5f, wavelength);

        int vw = cols + 1;
        Vec3[] pos = new Vec3[vw * (rows + 1)];
        Vec2[] uv = new Vec2[pos.length];

        for (int j = 0; j <= rows; j++) {
            float fz = (float) j / rows;
            float z = -hd + depth * fz;
            for (int i = 0; i <= cols; i++) {
                float fx = (float) i / cols;
                float x = -hw + width * fx;
                float y = waveHeight(x, z, time, amplitude, k);
                int idx = j * vw + i;
                pos[idx] = new Vec3(x, y, z);
                uv[idx] = new Vec2(fx * 8f, fz * 8f);
            }
        }

        int[] faces = new int[cols * rows * 6];
        int f = 0;
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int p00 = j * vw + i;
                int p10 = p00 + 1;
                int p01 = p00 + vw;
                int p11 = p01 + 1;
                // Wickelreihenfolge wie MeshFactory.plane() -> Normale zeigt nach +Y
                faces[f++] = p01;
                faces[f++] = p11;
                faces[f++] = p10;
                faces[f++] = p01;
                faces[f++] = p10;
                faces[f++] = p00;
            }
        }

        Vec3[] normals = smoothNormals(pos, faces);
        return new Mesh(pos, normals, uv, faces);
    }

    /** Wellenhöhe an einer Weltposition — auch außerhalb des Gitters nutzbar (Schiffs-Trimm). */
    public static float waveHeight(float x, float z, float time, float amplitude, float k) {
        double h = 0.55 * Math.sin(k * (x * 0.80f + z * 0.60f) + time * 1.70)
                 + 0.30 * Math.sin(k * 1.90f * (-x * 0.50f + z * 0.85f) + time * 2.40)
                 + 0.15 * Math.sin(k * 0.55f * (x * 0.30f - z * 0.20f) + time * 1.05);
        return amplitude * (float) h;
    }

    // ------------------------------------------------------------- Werkzeuge

    /**
     * Dreht die Wickelreihenfolge aller Dreiecke so, dass die Flächennormale vom Mesh-Schwerpunkt
     * weg zeigt. Damit ist das Backface-Culling des Rasterizers für prozedurale, konvexnahe
     * Körper immer korrekt — unabhängig davon, in welcher Reihenfolge der Loft gebaut wurde.
     */
    public static void orientOutward(Vec3[] pos, int[] faces) {
        float cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < pos.length; i++) {
            cx += pos[i].x;
            cy += pos[i].y;
            cz += pos[i].z;
        }
        Vec3 center = new Vec3(cx / pos.length, cy / pos.length, cz / pos.length);

        for (int t = 0; t + 2 < faces.length; t += 3) {
            Vec3 a = pos[faces[t]];
            Vec3 b = pos[faces[t + 1]];
            Vec3 c = pos[faces[t + 2]];
            Vec3 n = b.sub(a).cross(c.sub(a));
            Vec3 outward = new Vec3((a.x + b.x + c.x) / 3f - center.x,
                                    (a.y + b.y + c.y) / 3f - center.y,
                                    (a.z + b.z + c.z) / 3f - center.z);
            if (n.dot(outward) < 0f) {
                int tmp = faces[t + 1];
                faces[t + 1] = faces[t + 2];
                faces[t + 2] = tmp;
            }
        }
    }

    /** Vertex-Normalen als flächengewichteter Mittelwert der angrenzenden Dreiecksnormalen. */
    public static Vec3[] smoothNormals(Vec3[] pos, int[] faces) {
        float[] nx = new float[pos.length];
        float[] ny = new float[pos.length];
        float[] nz = new float[pos.length];

        for (int t = 0; t + 2 < faces.length; t += 3) {
            int i0 = faces[t];
            int i1 = faces[t + 1];
            int i2 = faces[t + 2];
            Vec3 n = pos[i1].sub(pos[i0]).cross(pos[i2].sub(pos[i0]));
            nx[i0] += n.x; ny[i0] += n.y; nz[i0] += n.z;
            nx[i1] += n.x; ny[i1] += n.y; nz[i1] += n.z;
            nx[i2] += n.x; ny[i2] += n.y; nz[i2] += n.z;
        }

        Vec3[] normals = new Vec3[pos.length];
        for (int i = 0; i < pos.length; i++) {
            float len = (float) Math.sqrt(nx[i] * nx[i] + ny[i] * ny[i] + nz[i] * nz[i]);
            if (len < 1e-8f) {
                normals[i] = new Vec3(0, 1, 0);
            } else {
                normals[i] = new Vec3(nx[i] / len, ny[i] / len, nz[i] / len);
            }
        }
        return normals;
    }

    private static void addQuad(List<Integer> faces, int a, int b, int c, int d) {
        faces.add(Integer.valueOf(a));
        faces.add(Integer.valueOf(b));
        faces.add(Integer.valueOf(c));
        faces.add(Integer.valueOf(a));
        faces.add(Integer.valueOf(c));
        faces.add(Integer.valueOf(d));
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] arr = new int[list.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = list.get(i).intValue();
        }
        return arr;
    }

    private static float signPow(float v, float exp) {
        float a = (float) Math.pow(Math.abs(v), exp);
        return v < 0 ? -a : a;
    }

    private static float smoothstep(float t) {
        if (t <= 0f) {
            return 0f;
        }
        if (t >= 1f) {
            return 1f;
        }
        return t * t * (3f - 2f * t);
    }

    private static String round2(float v) {
        return Integer.toString(Math.round(v * 20f));
    }
}
