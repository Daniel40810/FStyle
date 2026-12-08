package com.dan.faquarium;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mesh-Quelle des Aquariums: die Platonischen Koerper, die {@code com.dan.rayphong.MeshFactory}
 * (bewusst) nicht mitbringt, plus die Glaswaende des Beckens.
 *
 * <p>Bewusst ein eigener Factory-Typ im Aquarium-Paket statt einer Erweiterung von
 * {@code MeshFactory}: {@code rayphong} bleibt unangetastet und damit fuer alle bestehenden
 * Komponenten (FThreeDViewer, RayPhongEditor, Phase-Demos) risikofrei.</p>
 *
 * <p>Alle Meshes werden <b>flach schattiert</b> gebaut — jedes Dreieck bekommt eigene
 * Vertices mit der Flaechennormale. Genau das erzeugt den kantigen, facettierten Glanz,
 * der ein Oktaeder von einer Kugel unterscheidbar macht; geglaettete Vertex-Normalen
 * wuerden die Kanten optisch wegbuegeln.</p>
 *
 * <p>Die Meshes sind pro Form gecached: die Groesse eines Datenpunktes kommt ueber die
 * Model-Matrix (Skalierung), nicht ueber ein eigenes Mesh. Bei 200 Punkten spart das 200
 * Mesh-Allokationen pro Datenaenderung.</p>
 */
public final class FAquariumMeshes {

    private static final Map<FAquariumShape, Mesh> CACHE = new HashMap<FAquariumShape, Mesh>();

    private FAquariumMeshes() {
    }

    /**
     * Einheits-Mesh der gewuenschten Form mit Radius 1 um den Ursprung. Skalierung erfolgt
     * beim Rendern ueber die Model-Matrix.
     */
    public static synchronized Mesh unitMesh(FAquariumShape shape) {
        FAquariumShape key = shape == null ? FAquariumShape.SPHERE : shape;
        Mesh cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        Mesh mesh;
        switch (key) {
            case OCTAHEDRON:
                mesh = octahedron(1f);
                break;
            case CUBE:
                // MeshFactory.cube() nimmt die Kantenlaenge; fuer einen Umkugelradius von 1
                // ist die Kante 2/sqrt(3), damit Wuerfel und Kugel optisch gleich gross wirken.
                mesh = MeshFactory.cube((float) (2.0 / Math.sqrt(3.0)));
                break;
            case ICOSAHEDRON:
                mesh = icosahedron(1f);
                break;
            case SPHERE:
            default:
                mesh = MeshFactory.sphere(1f, 16, 22);
                break;
        }
        CACHE.put(key, mesh);
        return mesh;
    }

    // ---- Platonische Koerper -----------------------------------------

    /** Oktaeder (8 Dreiecke) mit Umkugelradius {@code r}, flach schattiert. */
    public static Mesh octahedron(float r) {
        Vec3[] corners = new Vec3[]{
                new Vec3(r, 0, 0), new Vec3(-r, 0, 0),
                new Vec3(0, r, 0), new Vec3(0, -r, 0),
                new Vec3(0, 0, r), new Vec3(0, 0, -r)
        };
        // Je Oktant ein Dreieck aus den drei zugehoerigen Achsenspitzen.
        int[][] tris = new int[][]{
                {0, 2, 4}, {0, 4, 3}, {0, 3, 5}, {0, 5, 2},
                {1, 4, 2}, {1, 3, 4}, {1, 5, 3}, {1, 2, 5}
        };
        return flatMesh(corners, tris);
    }

    /** Ikosaeder (20 Dreiecke) mit Umkugelradius {@code r}, flach schattiert. */
    public static Mesh icosahedron(float r) {
        float t = (float) ((1.0 + Math.sqrt(5.0)) / 2.0);
        float s = (float) (r / Math.sqrt(1.0 + t * t)); // auf Umkugelradius r normieren

        Vec3[] corners = new Vec3[]{
                new Vec3(-s, t * s, 0), new Vec3(s, t * s, 0), new Vec3(-s, -t * s, 0), new Vec3(s, -t * s, 0),
                new Vec3(0, -s, t * s), new Vec3(0, s, t * s), new Vec3(0, -s, -t * s), new Vec3(0, s, -t * s),
                new Vec3(t * s, 0, -s), new Vec3(t * s, 0, s), new Vec3(-t * s, 0, -s), new Vec3(-t * s, 0, s)
        };
        int[][] tris = new int[][]{
                {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
                {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
                {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
        };
        return flatMesh(corners, tris);
    }

    /**
     * Baut aus Eckpunkten und Dreiecks-Indizes ein flach schattiertes Mesh und erzwingt
     * dabei die Aussen-Wickelreihenfolge.
     *
     * <p>Die Wicklung wird nicht von Hand gepflegt, sondern geprueft: fuer einen konvexen
     * Koerper um den Ursprung muss die Flaechennormale in dieselbe Richtung zeigen wie der
     * Schwerpunkt des Dreiecks. Zeigt sie nach innen, werden zwei Ecken getauscht. Das ist
     * der Grund, warum hier keine der klassischen "eine Flaeche ist schwarz"-Fehler
     * auftreten koennen — der Rasterizer cullt Rueckseiten und wuerde falsch gewickelte
     * Dreiecke ersatzlos verschlucken.</p>
     */
    private static Mesh flatMesh(Vec3[] corners, int[][] tris) {
        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        for (int i = 0; i < tris.length; i++) {
            Vec3 a = corners[tris[i][0]];
            Vec3 b = corners[tris[i][1]];
            Vec3 c = corners[tris[i][2]];

            Vec3 n = b.sub(a).cross(c.sub(a));
            Vec3 centroid = a.add(b).add(c).scale(1f / 3f);
            if (n.dot(centroid) < 0f) {
                Vec3 swap = b;
                b = c;
                c = swap;
                n = b.sub(a).cross(c.sub(a));
            }
            n = n.normalize();

            int base = positions.size();
            positions.add(a);
            positions.add(b);
            positions.add(c);
            for (int k = 0; k < 3; k++) {
                normals.add(n);
            }
            uvs.add(new Vec2(0f, 0f));
            uvs.add(new Vec2(1f, 0f));
            uvs.add(new Vec2(0.5f, 1f));
            faces.add(base);
            faces.add(base + 1);
            faces.add(base + 2);
        }

        return toMesh(positions, normals, uvs, faces);
    }

    // ---- Glaswaende ---------------------------------------------------

    /**
     * Die vier senkrechten Glaswaende des Beckens als einzelnes Mesh, ohne Boden und ohne
     * Deckel (das Becken ist oben offen, damit Licht ungebrochen einfaellt und die Blasen
     * die Oberflaeche erreichen koennen).
     *
     * <p>Die Normalen zeigen nach aussen. Der Glas-Shader dreht sie beim Schattieren zur
     * Kamera hin, sodass auch die von innen sichtbaren Rueckwaende korrekt glaenzen — das
     * ist billiger und stabiler als vier zusaetzliche, nach innen gewickelte Waende.</p>
     *
     * @param width  Innenmass in X
     * @param height Hoehe in Y (Becken reicht von {@code -height/2} bis {@code +height/2})
     * @param depth  Innenmass in Z
     */
    public static Mesh tankWalls(float width, float height, float depth) {
        float hw = width / 2f;
        float hh = height / 2f;
        float hd = depth / 2f;

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Vorne (+Z)
        addWall(positions, normals, uvs, faces,
                new Vec3(-hw, -hh, hd), new Vec3(hw, -hh, hd), new Vec3(hw, hh, hd), new Vec3(-hw, hh, hd),
                new Vec3(0, 0, 1));
        // Hinten (-Z)
        addWall(positions, normals, uvs, faces,
                new Vec3(hw, -hh, -hd), new Vec3(-hw, -hh, -hd), new Vec3(-hw, hh, -hd), new Vec3(hw, hh, -hd),
                new Vec3(0, 0, -1));
        // Rechts (+X)
        addWall(positions, normals, uvs, faces,
                new Vec3(hw, -hh, hd), new Vec3(hw, -hh, -hd), new Vec3(hw, hh, -hd), new Vec3(hw, hh, hd),
                new Vec3(1, 0, 0));
        // Links (-X)
        addWall(positions, normals, uvs, faces,
                new Vec3(-hw, -hh, -hd), new Vec3(-hw, -hh, hd), new Vec3(-hw, hh, hd), new Vec3(-hw, hh, -hd),
                new Vec3(-1, 0, 0));

        return toMesh(positions, normals, uvs, faces);
    }

    private static void addWall(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs, List<Integer> faces,
                                 Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 normal) {
        int base = positions.size();
        positions.add(p0);
        positions.add(p1);
        positions.add(p2);
        positions.add(p3);
        for (int i = 0; i < 4; i++) {
            normals.add(normal);
        }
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

    private static Mesh toMesh(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs, List<Integer> faces) {
        int[] f = new int[faces.size()];
        for (int i = 0; i < f.length; i++) {
            f[i] = faces.get(i).intValue();
        }
        return new Mesh(
                positions.toArray(new Vec3[positions.size()]),
                normals.toArray(new Vec3[normals.size()]),
                uvs.toArray(new Vec2[uvs.size()]),
                f);
    }
}
