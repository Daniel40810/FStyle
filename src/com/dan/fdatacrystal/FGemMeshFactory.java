package com.dan.fdatacrystal;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.ObjLoader;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Erzeugt facettierte Edelstein-Meshes (Brilliant-Schliff-Look) für {@link FDataCrystal}.
 *
 * <p>Der Kristall steht auf seiner <b>Culet-Spitze</b> bei {@code y = 0} und wächst nach oben
 * (Girdle als breiteste Stelle, darüber die Krone bis zur flachen Tafel). Dadurch lässt er
 * sich über eine reine Y-Skalierung "aus der Bodenplatte wachsen" lassen, ohne dass die
 * Standfläche wandert. Alle Facetten bekommen <b>flache Normalen</b> (jede Dreiecksfläche
 * eigene Vertices), damit die für Edelsteine typischen harten Glanzkanten entstehen.</p>
 *
 * <p>Bewusst als eigenständige Fabrik im {@code com.dan.fdatacrystal}-Paket gehalten (statt
 * {@code rayphong.MeshFactory} zu erweitern) — eine Komponentenfamilie, ein Paket. Wer die
 * Original-{@code gem.obj} aus Phase 5 nutzen will, lädt sie über {@link #fromObj(InputStream)}
 * — beides ist austauschbar, das Ergebnis ist immer ein {@link Mesh}.</p>
 */
public final class FGemMeshFactory {

    private FGemMeshFactory() {
    }

    /**
     * Standard-Edelstein mit ausgewogenen Proportionen (8 Facetten-Seiten).
     * Höhe ~1.0, Girdle-Radius ~0.5 — passt zur Default-Skalierung von {@link FDataCrystal}.
     */
    public static Mesh gem() {
        return gem(8, 0.5f, 0.30f, 0.34f, 1.0f);
    }

    /**
     * Facettierter Edelstein, culet bei {@code y=0}, Tafel bei {@code y=totalHeight}.
     *
     * @param sides        Anzahl radialer Facetten-Seiten (>= 3; 6 = Quarz-artig, 8 = klassischer Brilliant)
     * @param girdleRadius Radius an der breitesten Stelle (Girdle)
     * @param tableRadius  Radius der flachen oberen Tafel (< girdleRadius)
     * @param girdleHeight Höhe der Girdle über der Culet-Spitze (Pavillon-Höhe)
     * @param totalHeight  Gesamthöhe (Spitze bis Tafel)
     */
    public static Mesh gem(int sides, float girdleRadius, float tableRadius,
                           float girdleHeight, float totalHeight) {
        if (sides < 3) {
            throw new IllegalArgumentException("sides muss >= 3 sein");
        }
        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> normals = new ArrayList<Vec3>();
        List<Vec2> uvs = new ArrayList<Vec2>();
        List<Integer> faces = new ArrayList<Integer>();

        Vec3 culet = new Vec3(0, 0, 0);
        Vec3 tableCenter = new Vec3(0, totalHeight, 0);

        // Leicht verdrehte Girdle-/Tafel-Ringe (halbe Facettenbreite Versatz) erzeugen die
        // typische, versetzte Brilliant-Facettierung zwischen Pavillon und Krone.
        Vec3[] girdle = ring(sides, girdleRadius, girdleHeight, 0f);
        Vec3[] table = ring(sides, tableRadius, totalHeight, (float) (Math.PI / sides));

        for (int i = 0; i < sides; i++) {
            int next = (i + 1) % sides;

            // Pavillon: Spitze -> zwei benachbarte Girdle-Punkte (ein Dreieck pro Seite)
            addFacet(positions, normals, uvs, faces, culet, girdle[next], girdle[i]);

            // Krone: Girdle-Kante zur versetzten Tafel-Kante (Quad aus zwei Dreiecken)
            addFacet(positions, normals, uvs, faces, girdle[i], girdle[next], table[next]);
            addFacet(positions, normals, uvs, faces, girdle[i], table[next], table[i]);

            // Tafel-Deckel: Fächer um das Zentrum
            addFacet(positions, normals, uvs, faces, table[i], table[next], tableCenter);
        }

        Vec3[] pArr = positions.toArray(new Vec3[0]);
        Vec3[] nArr = normals.toArray(new Vec3[0]);
        Vec2[] uvArr = uvs.toArray(new Vec2[0]);
        int[] fArr = new int[faces.size()];
        for (int i = 0; i < fArr.length; i++) {
            fArr[i] = faces.get(i);
        }
        return new Mesh(pArr, nArr, uvArr, fArr);
    }

    /** Lädt einen Kristall aus einer Wavefront-OBJ (z. B. der Original-{@code gem.obj} aus Phase 5). */
    public static Mesh fromObj(InputStream in) throws IOException {
        return ObjLoader.load(in);
    }

    // ---- intern -------------------------------------------------------

    private static Vec3[] ring(int sides, float radius, float y, float phase) {
        Vec3[] r = new Vec3[sides];
        for (int i = 0; i < sides; i++) {
            float a = phase + (float) (2 * Math.PI * i / sides);
            r[i] = new Vec3(radius * (float) Math.cos(a), y, radius * (float) Math.sin(a));
        }
        return r;
    }

    /**
     * Fügt ein flach schattiertes Dreieck an: drei eigene Vertices mit gemeinsamer Flächennormale,
     * gewickelt CCW von außen. So bleibt jede Facette hart abgesetzt (Edelstein-Glanz).
     */
    private static void addFacet(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs,
                                 List<Integer> faces, Vec3 a, Vec3 b, Vec3 c) {
        Vec3 faceNormal = b.sub(a).cross(c.sub(a));
        if (faceNormal.length() < 1e-8f) {
            return; // entartetes Dreieck überspringen
        }
        faceNormal = faceNormal.normalize();
        int base = positions.size();
        positions.add(a);
        positions.add(b);
        positions.add(c);
        normals.add(faceNormal);
        normals.add(faceNormal);
        normals.add(faceNormal);
        uvs.add(new Vec2(0, 0));
        uvs.add(new Vec2(1, 0));
        uvs.add(new Vec2(0.5f, 1));
        faces.add(base);
        faces.add(base + 1);
        faces.add(base + 2);
    }
}
