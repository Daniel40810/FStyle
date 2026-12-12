package com.dan.rayphong;

import java.util.ArrayList;
import java.util.List;

/** Erzeugt Standard-Meshes. Rein statische Fabrikmethoden. */
public final class MeshFactory {

    private MeshFactory() {
    }

    /**
     * Kegel auf der XZ-Ebene: Grundfläche bei {@code y = 0}, Spitze bei
     * {@code y = height}, Rotationsachse Y. Die Grundfläche ist geschlossen.
     *
     * @param radius   Radius der Grundfläche
     * @param height   Höhe bis zur Spitze
     * @param segments Segmente um den Umfang (&gt;= 3)
     */
    public static Mesh cone(float radius, float height, int segments) {
        return frustum(radius, 0f, height, segments, true, false);
    }

    /**
     * Kegelstumpf (oder Zylinder, wenn beide Radien gleich sind): untere
     * Kreisfläche bei {@code y = 0}, obere bei {@code y = height}, Rotationsachse
     * Y. Der Mantel ist glatt schattiert; seine Normalen stehen senkrecht auf der
     * schrägen Mantellinie. Deckel haben wie bei {@link #cylinder} eigene,
     * flache Normalen. Ein Radius von 0 ergibt eine Spitze ohne Deckel.
     *
     * @param bottomRadius Radius unten
     * @param topRadius    Radius oben
     * @param height       Höhe
     * @param segments     Segmente um den Umfang (&gt;= 3)
     * @param bottomCap    {@code true} schließt die untere Fläche
     * @param topCap       {@code true} schließt die obere Fläche
     */
    public static Mesh frustum(float bottomRadius, float topRadius, float height, int segments,
                               boolean bottomCap, boolean topCap) {
        int seg = Math.max(3, segments);
        float rb = Math.max(0f, bottomRadius);
        float rt = Math.max(0f, topRadius);

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Mantelnormale: senkrecht zur Mantellinie, die von (rb, 0) nach (rt, height) läuft
        float ny = rb - rt;
        float nr = height;
        float len = (float) Math.sqrt(ny * ny + nr * nr);
        if (len < 1e-6f) {
            ny = 0f;
            nr = 1f;
            len = 1f;
        }
        ny /= len;
        nr /= len;

        // Zeile 0 = oben, Zeile 1 = unten, wie bei cylinder()
        for (int i = 0; i <= 1; i++) {
            float y = (i == 0) ? height : 0f;
            float r = (i == 0) ? rt : rb;
            for (int j = 0; j <= seg; j++) {
                float u = (float) j / seg;
                float theta = (float) (u * 2 * Math.PI);
                float cx = (float) Math.cos(theta);
                float cz = (float) Math.sin(theta);
                positions.add(new Vec3(cx * r, y, cz * r));
                normals.add(new Vec3(cx * nr, ny, cz * nr));
                uvs.add(new Vec2(u, (float) i));
            }
        }
        int rowLen = seg + 1;
        for (int j = 0; j < seg; j++) {
            int a = j;
            int c = a + 1;
            int b = a + rowLen;
            int d = b + 1;
            if (rt > 0f) {        // oben in einem Punkt: dieses Dreieck hätte keine Fläche
                faces.add(a);
                faces.add(c);
                faces.add(b);
            }
            if (rb > 0f) {        // unten in einem Punkt: ebenso
                faces.add(c);
                faces.add(d);
                faces.add(b);
            }
        }
        if (topCap && rt > 0f) {
            addCap(positions, normals, uvs, faces, rt, height, seg, true);
        }
        if (bottomCap && rb > 0f) {
            addCap(positions, normals, uvs, faces, rb, 0f, seg, false);
        }
        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Reagenzglas: halbkugeliger Boden, dessen tiefster Punkt bei {@code y = 0}
     * liegt, darüber ein zylindrischer Mantel bis {@code y = height}; oben offen.
     * Rotationsachse Y, Normalen nach außen, glatt schattiert.
     *
     * @param radius   Radius des Glases
     * @param height   Gesamthöhe vom tiefsten Punkt bis zum Rand (mindestens {@code radius})
     * @param radial   Segmente um den Umfang (&gt;= 3)
     * @param cap      Ringe der Bodenhalbkugel (&gt;= 1)
     */
    public static Mesh testTube(float radius, float height, int radial, int cap) {
        int seg = Math.max(3, radial);
        int rings = Math.max(1, cap);
        float r = Math.max(1e-4f, radius);
        float h = Math.max(r, height);

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Profil von oben nach unten: {y, Ringradius, Normale y, Normale radial}
        List<float[]> profile = new ArrayList<float[]>();
        profile.add(new float[] {h, r, 0f, 1f});
        for (int k = 0; k <= rings; k++) {
            double phi = Math.PI / 2 * k / rings;              // 0 am Äquator, π/2 am Boden
            float s = (float) Math.sin(phi);
            float c = (float) Math.cos(phi);
            profile.add(new float[] {r - r * s, r * c, -s, c});
        }

        int rowLen = seg + 1;
        for (int i = 0; i < profile.size(); i++) {
            float[] p = profile.get(i);
            for (int j = 0; j <= seg; j++) {
                float u = (float) j / seg;
                float theta = (float) (u * 2 * Math.PI);
                float cx = (float) Math.cos(theta);
                float cz = (float) Math.sin(theta);
                positions.add(new Vec3(cx * p[1], p[0], cz * p[1]));
                normals.add(new Vec3(cx * p[3], p[2], cz * p[3]));
                uvs.add(new Vec2(u, 1f - p[0] / h));
            }
        }
        for (int i = 0; i < profile.size() - 1; i++) {
            boolean point = profile.get(i + 1)[1] < 1e-5f;
            for (int j = 0; j < seg; j++) {
                int a = i * rowLen + j;
                int c = a + 1;
                int b = a + rowLen;
                int d = b + 1;
                faces.add(a);
                faces.add(c);
                faces.add(b);
                if (!point) {
                    faces.add(c);
                    faces.add(d);
                    faces.add(b);
                }
            }
        }
        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * UV-Kugel um den Ursprung. Vertex-Normalen = normierte Position (glattes Shading).
     *
     * @param radius Radius
     * @param stacks Anzahl horizontaler Ringe (>= 2)
     * @param slices Anzahl vertikaler Segmente (>= 3)
     */
    public static Mesh sphere(float radius, int stacks, int slices) {
        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();

        for (int i = 0; i <= stacks; i++) {
            float v = (float) i / stacks;              // 0..1
            float phi = (float) (v * Math.PI);          // 0..PI (Pol zu Pol)
            float y = (float) Math.cos(phi);
            float ringRadius = (float) Math.sin(phi);

            for (int j = 0; j <= slices; j++) {
                float u = (float) j / slices;            // 0..1
                float theta = (float) (u * 2 * Math.PI);
                float x = ringRadius * (float) Math.cos(theta);
                float z = ringRadius * (float) Math.sin(theta);

                Vec3 n = new Vec3(x, y, z); // bereits Einheitsvektor auf Einheitskugel
                positions.add(n.scale(radius));
                normals.add(n);
                // Standard äquirektangulare UV-Mapping: u = Längengrad, v = Breitengrad (Pol=0, Pol=1)
                uvs.add(new Vec2(u, v));
            }
        }

        List<Integer> faces = new ArrayList<Integer>();
        int rowLen = slices + 1;
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int a = i * rowLen + j;
                int b = a + rowLen;
                int c = a + 1;
                int d = b + 1;

                // zwei Dreiecke pro Quad, CCW von außen betrachtet (konsistent mit den
                // Auswärts-Vertex-Normalen — verifiziert per Debug-Test gegen faceNormal.dot(vertexNormal))
                faces.add(a);
                faces.add(c);
                faces.add(b);

                faces.add(c);
                faces.add(d);
                faces.add(b);
            }
        }

        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Würfel mit scharfen Kanten (24 Vertices, pro Seite eigene Flach-Normalen).
     *
     * @param size Kantenlänge
     */
    public static Mesh cube(float size) {
        float h = size / 2f;

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Für jede der 6 Seiten: 4 Vertices mit gemeinsamer Flach-Normalen, 2 Dreiecke (CCW nach außen)
        addQuadFace(positions, normals, uvs, faces,
                new Vec3(-h, -h, h), new Vec3(h, -h, h), new Vec3(h, h, h), new Vec3(-h, h, h),
                new Vec3(0, 0, 1)); // +Z (vorne)

        addQuadFace(positions, normals, uvs, faces,
                new Vec3(h, -h, -h), new Vec3(-h, -h, -h), new Vec3(-h, h, -h), new Vec3(h, h, -h),
                new Vec3(0, 0, -1)); // -Z (hinten)

        addQuadFace(positions, normals, uvs, faces,
                new Vec3(h, -h, h), new Vec3(h, -h, -h), new Vec3(h, h, -h), new Vec3(h, h, h),
                new Vec3(1, 0, 0)); // +X (rechts)

        addQuadFace(positions, normals, uvs, faces,
                new Vec3(-h, -h, -h), new Vec3(-h, -h, h), new Vec3(-h, h, h), new Vec3(-h, h, -h),
                new Vec3(-1, 0, 0)); // -X (links)

        addQuadFace(positions, normals, uvs, faces,
                new Vec3(-h, h, h), new Vec3(h, h, h), new Vec3(h, h, -h), new Vec3(-h, h, -h),
                new Vec3(0, 1, 0)); // +Y (oben)

        addQuadFace(positions, normals, uvs, faces,
                new Vec3(-h, -h, -h), new Vec3(h, -h, -h), new Vec3(h, -h, h), new Vec3(-h, -h, h),
                new Vec3(0, -1, 0)); // -Y (unten)

        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Flache, horizontale Bodenebene bei y=0 (Normale (0,1,0)), zentriert im Ursprung.
     * Gleiche Wickelrichtung wie die +Y-Seite von {@link #cube(float)} (verifiziert korrekt).
     * UV läuft 0..1 über die gesamte Fläche (keine Kachelung) — für Wiederholungs-Texturen
     * (Boden-Material) siehe {@link #plane(float, float, float, float)}.
     */
    public static Mesh plane(float width, float depth) {
        return plane(width, depth, 1f, 1f);
    }

    /**
     * Wie {@link #plane(float, float)}, aber mit Kachel-Faktor: UV läuft 0..{@code uTiles} bzw.
     * 0..{@code vTiles} statt 0..1. Damit eine Textur dabei sichtbar wiederholt statt gestreckt
     * wird, muss sie mit {@link com.dan.rayphong.texture.Texture.WrapMode#REPEAT} (Standard)
     * gesampelt werden — {@code Texture} macht das bereits automatisch.
     *
     * @param uTiles Wiederholungen entlang X (Breite), &gt;0
     * @param vTiles Wiederholungen entlang Z (Tiefe), &gt;0
     */
    public static Mesh plane(float width, float depth, float uTiles, float vTiles) {
        float hw = width / 2f;
        float hd = depth / 2f;

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Gleiche Eckpunkt-/Wickelreihenfolge wie addQuadFace, aber mit skalierten UVs statt
        // fest 0..1 — addQuadFace selbst bleibt unangetastet (wird auch von cube() genutzt,
        // das nie gekachelt werden soll).
        positions.add(new Vec3(-hw, 0, hd));
        positions.add(new Vec3(hw, 0, hd));
        positions.add(new Vec3(hw, 0, -hd));
        positions.add(new Vec3(-hw, 0, -hd));
        for (int i = 0; i < 4; i++) {
            normals.add(new Vec3(0, 1, 0));
        }
        uvs.add(new Vec2(0, 0));
        uvs.add(new Vec2(uTiles, 0));
        uvs.add(new Vec2(uTiles, vTiles));
        uvs.add(new Vec2(0, vTiles));
        faces.add(0);
        faces.add(1);
        faces.add(2);
        faces.add(0);
        faces.add(2);
        faces.add(3);

        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Zylinder um den Ursprung, Rotationsachse = Y, mit geschlossenen Deckeln.
     *
     * <p>Der Mantel bekommt glatte Vertex-Normalen (radial nach außen), die
     * Deckel eigene Flach-Normalen &mdash; deshalb werden Deckelringe als
     * separate Vertices angelegt und nicht mit dem Mantel geteilt. Ohne diese
     * Trennung würde die Kante zwischen Mantel und Deckel weichgemittelt und
     * der Zylinder sähe an den Enden aufgeblasen aus.</p>
     *
     * <p>UV-Layout des Mantels: {@code u} = Umlauf 0..1, {@code v} = 0 oben,
     * 1 unten (gleiche Orientierung wie {@link #sphere}).</p>
     *
     * @param radius   Radius
     * @param height   Gesamthöhe (von -height/2 bis +height/2)
     * @param segments Segmente um den Umfang (&gt;= 3)
     * @param caps     {@code true} erzeugt Deckelscheiben oben und unten
     */
    public static Mesh cylinder(float radius, float height, int segments, boolean caps) {
        int seg = Math.max(3, segments);
        float hy = height / 2f;

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // ---- Mantel: Zeile 0 = oben, Zeile 1 = unten (i wächst nach unten wie bei sphere())
        for (int i = 0; i <= 1; i++) {
            float y = (i == 0) ? hy : -hy;
            for (int j = 0; j <= seg; j++) {
                float u = (float) j / seg;
                float theta = (float) (u * 2 * Math.PI);
                float cx = (float) Math.cos(theta);
                float cz = (float) Math.sin(theta);
                Vec3 n = new Vec3(cx, 0, cz);   // bereits normiert
                positions.add(new Vec3(cx * radius, y, cz * radius));
                normals.add(n);
                uvs.add(new Vec2(u, (float) i));
            }
        }

        int rowLen = seg + 1;
        for (int j = 0; j < seg; j++) {
            int a = j;                 // oben,  j
            int c = a + 1;             // oben,  j+1
            int b = a + rowLen;        // unten, j
            int d = b + 1;             // unten, j+1
            // Gleiche Wickelrichtung wie sphere()/torus() -> Normalen zeigen nach außen
            faces.add(a);
            faces.add(c);
            faces.add(b);

            faces.add(c);
            faces.add(d);
            faces.add(b);
        }

        if (caps) {
            addCap(positions, normals, uvs, faces, radius, hy, seg, true);
            addCap(positions, normals, uvs, faces, radius, -hy, seg, false);
        }

        return toMesh(positions, normals, uvs, faces);
    }

    /** Zylinder mit Deckeln &mdash; Kurzform von {@link #cylinder(float, float, int, boolean)}. */
    public static Mesh cylinder(float radius, float height, int segments) {
        return cylinder(radius, height, segments, true);
    }

    /**
     * Deckelscheibe als Dreiecksfächer um einen Mittelpunkt-Vertex.
     *
     * @param up {@code true} = Normale +Y (oberer Deckel), sonst -Y
     */
    private static void addCap(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs,
                                List<Integer> faces, float radius, float y, int seg, boolean up) {
        Vec3 n = up ? new Vec3(0, 1, 0) : new Vec3(0, -1, 0);
        int center = positions.size();
        positions.add(new Vec3(0, y, 0));
        normals.add(n);
        uvs.add(new Vec2(0.5f, 0.5f));

        for (int j = 0; j <= seg; j++) {
            float theta = (float) ((float) j / seg * 2 * Math.PI);
            float cx = (float) Math.cos(theta);
            float cz = (float) Math.sin(theta);
            positions.add(new Vec3(cx * radius, y, cz * radius));
            normals.add(n);
            uvs.add(new Vec2(0.5f + 0.5f * cx, 0.5f + 0.5f * cz));
        }

        for (int j = 0; j < seg; j++) {
            int p0 = center + 1 + j;
            int p1 = center + 2 + j;
            if (up) {
                // von +Y betrachtet gegen den Uhrzeigersinn -> Face-Normale +Y
                faces.add(center);
                faces.add(p1);
                faces.add(p0);
            } else {
                faces.add(center);
                faces.add(p0);
                faces.add(p1);
            }
        }
    }

    /**
     * Torus (Donut) um den Ursprung, Rotationsachse = Y. Glatte Vertex-Normalen.
     *
     * @param majorRadius Abstand Ringmitte -> Rohrmitte
     * @param minorRadius Rohrradius (Dicke)
     * @param majorSegments Segmente um die große Ringachse (>= 3)
     * @param minorSegments Segmente um den Rohrquerschnitt (>= 3)
     */
    public static Mesh torus(float majorRadius, float minorRadius, int majorSegments, int minorSegments) {
        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();

        for (int i = 0; i <= majorSegments; i++) {
            float u = (float) (2 * Math.PI * i / majorSegments);
            float cu = (float) Math.cos(u);
            float su = (float) Math.sin(u);
            // Mittelpunkt des Rohrquerschnitts an diesem Punkt des großen Rings
            Vec3 ringCenter = new Vec3(cu * majorRadius, 0, su * majorRadius);

            for (int j = 0; j <= minorSegments; j++) {
                float v = (float) (2 * Math.PI * j / minorSegments);
                float cv = (float) Math.cos(v);
                float sv = (float) Math.sin(v);

                // Normale zeigt radial vom Rohrquerschnitt weg (unabhängig vom Radius selbst)
                Vec3 normal = new Vec3(cu * cv, sv, su * cv);
                Vec3 pos = ringCenter.add(normal.scale(minorRadius));

                positions.add(pos);
                normals.add(normal);
                // u/v normiert auf 0..1 (Ring-Umlauf / Rohr-Umlauf)
                uvs.add(new Vec2((float) i / majorSegments, (float) j / minorSegments));
            }
        }

        List<Integer> faces = new ArrayList<Integer>();
        int rowLen = minorSegments + 1;
        for (int i = 0; i < majorSegments; i++) {
            for (int j = 0; j < minorSegments; j++) {
                int a = i * rowLen + j;
                int b = a + rowLen;
                int c = a + 1;
                int d = b + 1;

                // Gleiche Wickelrichtung wie die (gefixte) sphere() — verifiziert per Debug-Test
                faces.add(a);
                faces.add(c);
                faces.add(b);

                faces.add(c);
                faces.add(d);
                faces.add(b);
            }
        }

        return toMesh(positions, normals, uvs, faces);
    }

    private static void addQuadFace(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs, List<Integer> faces,
                                     Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 normal) {
        int base = positions.size();
        positions.add(p0);
        positions.add(p1);
        positions.add(p2);
        positions.add(p3);
        for (int i = 0; i < 4; i++) {
            normals.add(normal);
        }
        // Standard-Quad-UV-Mapping, passend zur Wickelreihenfolge unten (0,0)->(1,0)->(1,1)->(0,1)
        uvs.add(new Vec2(0, 0));
        uvs.add(new Vec2(1, 0));
        uvs.add(new Vec2(1, 1));
        uvs.add(new Vec2(0, 1));
        faces.add(base);
        faces.add(base + 1);
        faces.add(base + 2);
        faces.add(base);
        faces.add(base + 2);
        faces.add(base + 3);
    }

    static Mesh toMesh(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs, List<Integer> faces) {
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
