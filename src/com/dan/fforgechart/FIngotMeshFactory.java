package com.dan.fforgechart;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Erzeugt die Barren-Geometrien für {@link FForgeChart}.
 *
 * <p>Anders als bei {@code MeshFactory.cube} + Skalierungsmatrix wird die Geometrie hier mit
 * ihren <b>echten</b> Abmessungen gebaut. Grund: eine nicht-uniforme Skalierung in der
 * Model-Matrix verzerrt die Normalen (dafür bräuchte es die inverse Transponierte), was bei
 * einem glänzenden Metallmaterial sofort als falsches Specular-Highlight sichtbar wäre.
 * Ein Barren hat 24 Vertices — ihn pro Frame neu zu bauen ist billiger als der Fehler.</p>
 *
 * <p>Alle Meshes stehen <b>auf</b> der Bodenebene: Grundfläche bei {@code y = 0},
 * Deckfläche bei {@code y = height}, zentriert über der X/Z-Achse. Die Model-Matrix
 * braucht daher nur noch eine Translation.</p>
 *
 * @author com.dan
 */
public final class FIngotMeshFactory {

    private FIngotMeshFactory() {
    }

    /**
     * Barren in der gewünschten Form.
     *
     * @param shape    Körperform
     * @param width    Breite (X)
     * @param height   Höhe (Y), Grundfläche liegt bei y=0
     * @param depth    Tiefe (Z)
     * @param segments Umfangssegmente für {@link FForgeBarShape#ROD} (&ge; 3)
     */
    public static Mesh forShape(FForgeBarShape shape, float width, float height, float depth, int segments) {
        if (shape == FForgeBarShape.ROD) {
            return rod(Math.min(width, depth) / 2f, height, Math.max(3, segments));
        }
        return taperedBox(width, height, depth, shape.topScale);
    }

    /**
     * Quader mit verjüngter Deckfläche (Gussbarren). {@code topScale == 1} ergibt einen
     * geraden Knüppel. Flache Normalen pro Seitenfläche — Metallkanten sollen hart bleiben.
     *
     * @param topScale Verhältnis Deckfläche zu Grundfläche, typ. 0.6–1.0
     */
    public static Mesh taperedBox(float width, float height, float depth, float topScale) {
        float bw = width / 2f;
        float bd = depth / 2f;
        float tw = bw * topScale;
        float td = bd * topScale;
        float h = height;

        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        // Seitenflächen — Wickelrichtung wie MeshFactory.cube: von außen betrachtet CCW,
        // beginnend unten links.
        addQuad(positions, normals, uvs, faces, true,
                new Vec3(-bw, 0, bd), new Vec3(bw, 0, bd), new Vec3(tw, h, td), new Vec3(-tw, h, td));   // +Z
        addQuad(positions, normals, uvs, faces, true,
                new Vec3(bw, 0, -bd), new Vec3(-bw, 0, -bd), new Vec3(-tw, h, -td), new Vec3(tw, h, -td)); // -Z
        addQuad(positions, normals, uvs, faces, true,
                new Vec3(bw, 0, bd), new Vec3(bw, 0, -bd), new Vec3(tw, h, -td), new Vec3(tw, h, td));   // +X
        addQuad(positions, normals, uvs, faces, true,
                new Vec3(-bw, 0, -bd), new Vec3(-bw, 0, bd), new Vec3(-tw, h, td), new Vec3(-tw, h, -td)); // -X

        // Deckfläche (glüht am stärksten) und Grundfläche.
        addQuad(positions, normals, uvs, faces, false,
                new Vec3(-tw, h, td), new Vec3(tw, h, td), new Vec3(tw, h, -td), new Vec3(-tw, h, -td)); // +Y
        addQuad(positions, normals, uvs, faces, false,
                new Vec3(-bw, 0, -bd), new Vec3(bw, 0, -bd), new Vec3(bw, 0, bd), new Vec3(-bw, 0, bd)); // -Y

        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Rundstahl: Zylinder mit Deckeln, Grundfläche bei {@code y = 0}.
     * Nutzt {@link MeshFactory#cylinder} (dort um den Ursprung zentriert) und hebt die
     * Vertices anschließend um {@code height/2} an — eine reine Translation, die Normalen
     * unverändert lässt.
     */
    public static Mesh rod(float radius, float height, int segments) {
        Mesh base = MeshFactory.cylinder(radius, height, segments, true);
        Vec3[] lifted = new Vec3[base.positions.length];
        float dy = height / 2f;
        for (int i = 0; i < lifted.length; i++) {
            Vec3 p = base.positions[i];
            lifted[i] = new Vec3(p.x, p.y + dy, p.z);
        }
        return new Mesh(lifted, base.normals, base.uvs, base.faces);
    }

    // --------------------------------------------------------------------

    /**
     * Hängt ein Viereck mit gemeinsamer Flach-Normalen an. Die Normale wird aus der
     * Wickelrichtung berechnet, damit auch die schrägen Seitenflächen des verjüngten
     * Barrens korrekt beleuchtet werden.
     *
     * @param vertical {@code true} = Seitenfläche (v läuft 1 unten → 0 oben),
     *                 {@code false} = Deckel/Boden (UV planar 0..1)
     */
    private static void addQuad(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs,
                                 List<Integer> faces, boolean vertical,
                                 Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3) {
        Vec3 n = p1.sub(p0).cross(p2.sub(p0)).normalize();
        int base = positions.size();

        positions.add(p0);
        positions.add(p1);
        positions.add(p2);
        positions.add(p3);
        for (int i = 0; i < 4; i++) {
            normals.add(n);
        }

        if (vertical) {
            uvs.add(new Vec2(0, 1));
            uvs.add(new Vec2(1, 1));
            uvs.add(new Vec2(1, 0));
            uvs.add(new Vec2(0, 0));
        } else {
            uvs.add(new Vec2(0, 0));
            uvs.add(new Vec2(1, 0));
            uvs.add(new Vec2(1, 1));
            uvs.add(new Vec2(0, 1));
        }

        faces.add(base);
        faces.add(base + 1);
        faces.add(base + 2);
        faces.add(base);
        faces.add(base + 2);
        faces.add(base + 3);
    }

    private static Mesh toMesh(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs, List<Integer> faces) {
        Vec3[] p = positions.toArray(new Vec3[0]);
        Vec3[] n = normals.toArray(new Vec3[0]);
        Vec2[] u = uvs.toArray(new Vec2[0]);
        int[] f = new int[faces.size()];
        for (int i = 0; i < f.length; i++) {
            f[i] = faces.get(i).intValue();
        }
        return new Mesh(p, n, u, f);
    }
}
