package com.dan.fseachart;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * Wandelt ein {@link FSeaChartModel}-Höhenraster in ein RayPhong-{@link Mesh} (Heightfield):
 * Vertex-Positionen aus dem Raster, geglättete Vertex-Normalen (aus akkumulierten
 * Flächennormalen — korrekt für plastische Küstenlinien und Steilkanten) und UVs für
 * die spätere Tiefen-/Landtextur.
 * <p>
 * Weltachsen: X = Ost-West, Z = Nord-Süd, Y = Höhe. Der Meeresspiegel liegt bei {@code Y=0}.
 * Metrische Höhen werden über {@link #VERTICAL_UNIT} und den Überhöhungsfaktor auf die
 * Welt-Y-Achse abgebildet.
 *
 * @author com.dan
 */
public final class FReliefMesh {

    /** Metrische Höhe → Welt-Y-Einheiten (rein optischer Maßstab, damit flaches Watt sichtbar wird). */
    public static final float VERTICAL_UNIT = 0.075f;

    private FReliefMesh() {
    }

    /** Bildet einen metrischen Höhenwert auf Welt-Y ab. */
    public static float worldY(float meters, float exaggeration) {
        return meters * VERTICAL_UNIT * exaggeration;
    }

    /** Weltkoordinate X aus normierter Rasterkoordinate u (0..1). */
    public static float worldX(FSeaChartModel m, float u) {
        return (u - 0.5f) * m.getWorldWidth();
    }

    /** Weltkoordinate Z aus normierter Rasterkoordinate v (0..1). v=0 ist Nord (+Z). */
    public static float worldZ(FSeaChartModel m, float v) {
        return (0.5f - v) * m.getWorldDepth();
    }

    /** Bilinear abgetastete Höhe (Meter) an normierter Rasterposition (u,v). */
    public static float sampleElevationMeters(FSeaChartModel m, float u, float v) {
        int cols = m.getCols();
        int rows = m.getRows();
        float fc = clamp01(u) * (cols - 1);
        float fr = clamp01(v) * (rows - 1);
        int c0 = (int) Math.floor(fc);
        int r0 = (int) Math.floor(fr);
        int c1 = Math.min(cols - 1, c0 + 1);
        int r1 = Math.min(rows - 1, r0 + 1);
        float tc = fc - c0;
        float tr = fr - r0;

        float e00 = m.getElevation(c0, r0);
        float e10 = m.getElevation(c1, r0);
        float e01 = m.getElevation(c0, r1);
        float e11 = m.getElevation(c1, r1);
        float a = e00 + (e10 - e00) * tc;
        float b = e01 + (e11 - e01) * tc;
        return a + (b - a) * tr;
    }

    /**
     * Baut das Relief-Mesh.
     *
     * @param model        Höhenraster
     * @param exaggeration vertikale Überhöhung (1 = 1:1 zum VERTICAL_UNIT-Maßstab)
     */
    public static Mesh build(FSeaChartModel model, float exaggeration) {
        int cols = model.getCols();
        int rows = model.getRows();
        int vCount = cols * rows;

        Vec3[] positions = new Vec3[vCount];
        Vec2[] uvs = new Vec2[vCount];

        for (int r = 0; r < rows; r++) {
            float v = r / (float) (rows - 1);
            float z = worldZ(model, v);
            for (int c = 0; c < cols; c++) {
                float u = c / (float) (cols - 1);
                float x = worldX(model, u);
                float y = worldY(model.getElevation(c, r), exaggeration);
                int idx = r * cols + c;
                positions[idx] = new Vec3(x, y, z);
                uvs[idx] = new Vec2(u, v);
            }
        }

        // Zwei Dreiecke pro Rasterzelle. Wickelreihenfolge wie MeshFactory.plane (nach +Y gerichtet).
        int cellCols = cols - 1;
        int cellRows = rows - 1;
        int[] faces = new int[cellCols * cellRows * 6];
        int f = 0;
        for (int r = 0; r < cellRows; r++) {
            for (int c = 0; c < cellCols; c++) {
                int p00 = r * cols + c;
                int p10 = r * cols + (c + 1);
                int p01 = (r + 1) * cols + c;
                int p11 = (r + 1) * cols + (c + 1);
                faces[f++] = p00;
                faces[f++] = p10;
                faces[f++] = p11;
                faces[f++] = p00;
                faces[f++] = p11;
                faces[f++] = p01;
            }
        }

        Vec3[] normals = computeSmoothNormals(positions, faces);
        return new Mesh(positions, normals, uvs, faces);
    }

    /** Geglättete Vertex-Normalen aus flächengewichteten Flächennormalen. */
    private static Vec3[] computeSmoothNormals(Vec3[] positions, int[] faces) {
        Vec3[] acc = new Vec3[positions.length];
        for (int i = 0; i < acc.length; i++) {
            acc[i] = Vec3.ZERO;
        }
        for (int t = 0; t < faces.length / 3; t++) {
            int a = faces[t * 3];
            int b = faces[t * 3 + 1];
            int c = faces[t * 3 + 2];
            Vec3 e1 = positions[b].sub(positions[a]);
            Vec3 e2 = positions[c].sub(positions[a]);
            Vec3 fn = e1.cross(e2); // Länge ∝ Flächeninhalt → automatische Flächengewichtung
            acc[a] = acc[a].add(fn);
            acc[b] = acc[b].add(fn);
            acc[c] = acc[c].add(fn);
        }
        Vec3[] normals = new Vec3[positions.length];
        for (int i = 0; i < normals.length; i++) {
            Vec3 n = acc[i];
            normals[i] = n.length() < 1e-8f ? new Vec3(0, 1, 0) : n.normalize();
        }
        return normals;
    }

    private static float clamp01(float v) {
        if (v < 0f) {
            return 0f;
        }
        if (v > 1f) {
            return 1f;
        }
        return v;
    }
}
