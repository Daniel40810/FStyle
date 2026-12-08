package com.dan.fdatachessboard;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Erzeugt die Figuren-Meshes des {@link FDataChessboard} als <b>Rotationskörper</b> aus den
 * Profilen von {@link FPieceShape} — ohne externe Assets, rein prozedural.
 *
 * <p>Das Profil wird nicht als eine einzige Ringfolge gedreht, sondern <b>segmentweise</b>:
 * Jedes Profilsegment bekommt eigene Vertexringe. An flachen Übergängen werden die Normalen
 * der Nachbarsegmente gemittelt (glattes Shading), an scharfen Übergängen — Sockelkante,
 * Kragen, Turmkrone — bleibt die Kante hart. Ein einziger geteilter Ringsatz würde diese
 * Kanten verschmieren und die Figuren wachsartig aussehen lassen.</p>
 *
 * <p>Die Meshes sind auf Höhe {@code 1.0} und Radius in Feld-Halbmaßen normiert; die
 * Komponente skaliert sie pro Feld über die Model-Matrix. Ergebnisse werden pro
 * (Form, Segmentzahl) gecacht, weil ein Brett dieselbe Geometrie bis zu 64-mal rendert.</p>
 *
 * @author com.dan
 */
public final class FPieceMeshFactory {

    /** Übergänge flacher als dieser Winkel werden glatt geshadet, steilere bleiben Kanten. */
    private static final float SMOOTH_ANGLE_COS = 0.50f; // 60 Grad

    /** Obergrenze des Geometrie-Caches, bevor er komplett verworfen wird. */
    private static final int MAX_CACHE_ENTRIES = 768;

    private static final Map<String, Mesh> CACHE = new HashMap<String, Mesh>();

    private FPieceMeshFactory() {
    }

    /**
     * Mesh einer Figur, auf Höhe 1.0 normiert.
     *
     * @param shape Silhouette, nicht {@code null}
     * @param segments Umfangssegmente (wird auf 6..96 geklemmt)
     */
    public static synchronized Mesh forShape(FPieceShape shape, int segments) {
        int seg = clamp(segments, 6, 96);
        String key = shape.name() + '#' + seg;
        Mesh cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Mesh mesh = lathe(shape.getProfile(), seg);
        CACHE.put(key, mesh);
        return mesh;
    }

    /**
     * Mesh einer Figur mit <b>eingebackener</b> Skalierung: Radien und Höhe werden schon in der
     * Geometrie angewandt, sodass die Komponente nur noch eine reine Translation als
     * Model-Matrix braucht.
     *
     * <p>Das ist kein Mikro-Optimieren, sondern eine Korrektheitsfrage: der Rasterizer
     * transformiert Normalen mit der oberen 3x3 der Model-Matrix statt mit deren inverser
     * Transponierten. Eine ungleichförmige Skalierung (schmale Figur, hoher Wert) würde die
     * Normalen verkippen und die Beleuchtung sichtbar verfälschen. Mit eingebackener Skalierung
     * tritt das Problem gar nicht erst auf.</p>
     *
     * @param shape Silhouette
     * @param segments Umfangssegmente
     * @param radiusScale Weltradius für Profilradius 1.0 (typisch halbes Feldmaß)
     * @param height Weltweite Gesamthöhe der Figur
     */
    public static synchronized Mesh forShape(FPieceShape shape, int segments, float radiusScale, float height) {
        int seg = clamp(segments, 6, 96);
        float r = Math.max(1e-3f, radiusScale);
        float h = Math.max(1e-3f, height);
        String key = shape.name() + '#' + seg + '#' + Math.round(r * 1000f) + '#' + Math.round(h * 1000f);
        Mesh cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        float[] profile = shape.getProfile();
        for (int i = 0; i < profile.length; i += 2) {
            profile[i] *= r;
            profile[i + 1] *= h;
        }
        Mesh mesh = lathe(profile, seg);
        if (CACHE.size() > MAX_CACHE_ENTRIES) {
            CACHE.clear(); // Höhen ändern sich beim Animieren laufend — simpel und ausreichend
        }
        CACHE.put(key, mesh);
        return mesh;
    }

    /** Leert den Geometrie-Cache (z. B. für Speicherdruck oder Tests). */
    public static synchronized void clearCache() {
        CACHE.clear();
    }

    /**
     * Dreht ein Profil um die Y-Achse.
     *
     * @param profile Paare {@code (radius, height)}, aufsteigend in der Höhe
     * @param segments Umfangssegmente, &gt;= 3
     * @return Mesh mit glatten Normalen an flachen und harten Kanten an steilen Übergängen
     */
    public static Mesh lathe(float[] profile, int segments) {
        if (profile == null || profile.length < 4 || profile.length % 2 != 0) {
            throw new IllegalArgumentException("Profil braucht mindestens 2 (radius,height)-Paare");
        }
        int seg = Math.max(3, segments);
        int pointCount = profile.length / 2;
        int segCount = pointCount - 1;

        // 2D-Normale je Profilsegment: Tangente (dr,dy) um 90 Grad gedreht -> (dy,-dr).
        float[] segNr = new float[segCount];
        float[] segNy = new float[segCount];
        for (int s = 0; s < segCount; s++) {
            float dr = profile[(s + 1) * 2] - profile[s * 2];
            float dy = profile[(s + 1) * 2 + 1] - profile[s * 2 + 1];
            float len = (float) Math.sqrt(dr * dr + dy * dy);
            if (len < 1e-7f) {
                segNr[s] = 1f;
                segNy[s] = 0f;
            } else {
                segNr[s] = dy / len;
                segNy[s] = -dr / len;
            }
        }

        // Vorab zählen: entartete Segmente (Länge 0 oder beide Radien 0) fliegen raus.
        boolean[] alive = new boolean[segCount];
        int liveCount = 0;
        for (int s = 0; s < segCount; s++) {
            float r0 = profile[s * 2];
            float r1 = profile[(s + 1) * 2];
            float dy = profile[(s + 1) * 2 + 1] - profile[s * 2 + 1];
            boolean degenerate = (r0 <= 0f && r1 <= 0f) || (Math.abs(dy) < 1e-7f && Math.abs(r1 - r0) < 1e-7f);
            alive[s] = !degenerate;
            if (alive[s]) {
                liveCount++;
            }
        }
        if (liveCount == 0) {
            throw new IllegalArgumentException("Profil erzeugt keine Fläche");
        }

        int ringVerts = seg + 1; // Naht doppelt, damit u sauber von 0 bis 1 läuft
        int vertexCount = liveCount * 2 * ringVerts;
        Vec3[] positions = new Vec3[vertexCount];
        Vec3[] normals = new Vec3[vertexCount];
        Vec2[] uvs = new Vec2[vertexCount];
        int[] faces = new int[liveCount * seg * 6];

        float[] cos = new float[ringVerts];
        float[] sin = new float[ringVerts];
        for (int j = 0; j < ringVerts; j++) {
            double a = 2d * Math.PI * j / seg;
            cos[j] = (float) Math.cos(a);
            sin[j] = (float) Math.sin(a);
        }

        int v = 0;
        int f = 0;
        for (int s = 0; s < segCount; s++) {
            if (!alive[s]) {
                continue;
            }
            float r0 = profile[s * 2];
            float y0 = profile[s * 2 + 1];
            float r1 = profile[(s + 1) * 2];
            float y1 = profile[(s + 1) * 2 + 1];

            // Normale am unteren Rand: mit Vorgängersegment mitteln, falls der Übergang flach ist.
            float[] nBottom = blendedNormal(segNr, segNy, alive, s, previousAlive(alive, s));
            float[] nTop = blendedNormal(segNr, segNy, alive, s, nextAlive(alive, s));

            int base = v;
            for (int j = 0; j < ringVerts; j++) {
                positions[v] = new Vec3(r0 * cos[j], y0, r0 * sin[j]);
                normals[v] = normalize3(nBottom[0] * cos[j], nBottom[1], nBottom[0] * sin[j]);
                uvs[v] = new Vec2((float) j / seg, y0);
                v++;
            }
            for (int j = 0; j < ringVerts; j++) {
                positions[v] = new Vec3(r1 * cos[j], y1, r1 * sin[j]);
                normals[v] = normalize3(nTop[0] * cos[j], nTop[1], nTop[0] * sin[j]);
                uvs[v] = new Vec2((float) j / seg, y1);
                v++;
            }

            // Wicklung gegen den Uhrzeigersinn von außen gesehen -> (p1-p0)x(p2-p0) zeigt nach außen,
            // gleiche Konvention wie MeshFactory.plane().
            for (int j = 0; j < seg; j++) {
                int a = base + j;                 // unten, j
                int b = base + j + 1;             // unten, j+1
                int c = base + ringVerts + j;     // oben, j
                int d = base + ringVerts + j + 1; // oben, j+1
                faces[f++] = a;
                faces[f++] = c;
                faces[f++] = d;
                faces[f++] = a;
                faces[f++] = d;
                faces[f++] = b;
            }
        }

        return new Mesh(positions, normals, uvs, faces);
    }

    /**
     * Mittelt die Normale von Segment {@code s} mit der des Nachbarn, wenn der Knick flach
     * genug ist; sonst bleibt die Segmentnormale unverändert (harte Kante).
     *
     * @param neighbour Index des Nachbarsegments oder {@code -1}
     * @return {@code {radialAnteil, yAnteil}}, normiert
     */
    private static float[] blendedNormal(float[] nr, float[] ny, boolean[] alive, int s, int neighbour) {
        float r = nr[s];
        float y = ny[s];
        if (neighbour >= 0 && alive[neighbour]) {
            float dot = r * nr[neighbour] + y * ny[neighbour];
            if (dot > SMOOTH_ANGLE_COS) {
                r += nr[neighbour];
                y += ny[neighbour];
            }
        }
        float len = (float) Math.sqrt(r * r + y * y);
        if (len < 1e-7f) {
            return new float[]{1f, 0f};
        }
        return new float[]{r / len, y / len};
    }

    private static int previousAlive(boolean[] alive, int s) {
        for (int i = s - 1; i >= 0; i--) {
            if (alive[i]) {
                return i;
            }
        }
        return -1;
    }

    private static int nextAlive(boolean[] alive, int s) {
        for (int i = s + 1; i < alive.length; i++) {
            if (alive[i]) {
                return i;
            }
        }
        return -1;
    }

    private static Vec3 normalize3(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len < 1e-7f) {
            return new Vec3(0, 1, 0);
        }
        return new Vec3(x / len, y / len, z / len);
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
