package com.dan.fdataterrain;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Aufbereitetes Höhenfeld zwischen {@link FTerrainModel} und dem Software-Rasterizer.
 *
 * <p>Übernimmt drei Aufgaben, die sonst die Komponente aufblähen würden:</p>
 * <ol>
 *   <li><b>Normierung:</b> Rohwerte werden über {@code valueMin..valueMax} auf {@code 0..1}
 *       abgebildet; {@link Double#NaN} wird iterativ aus Nachbarwerten aufgefüllt, damit die
 *       Oberfläche keine Löcher bekommt.</li>
 *   <li><b>Mesh-Bau:</b> ein Gitterpunkt je Matrixzelle, geglättete Vertex-Normalen aus
 *       zentralen Differenzen (nicht aus Flächennormalen-Mittelung — bei einem regelmäßigen
 *       Gitter ist die analytische Ableitung exakter und deutlich billiger), optional mit
 *       Sockel für den plastischen "Datenlandschaft"-Look.</li>
 *   <li><b>Picking:</b> bilineare Höhenabfrage {@link #heightAtWorld(float, float)} als
 *       Grundlage für das Ray-Marching der Hover-Erkennung.</li>
 * </ol>
 *
 * <p>Die UV-Koordinaten des Meshes transportieren die Zellposition in den Fragment-Shader:
 * {@code u = col/(cols-1)}, {@code v = row/(rows-1)}. Sockelflächen bekommen bewusst
 * {@code u = -1}, damit der Shader sie an {@link #isSkirt(Vec2)} erkennt und weder Gitter
 * noch Hover-Highlight darauf zeichnet.</p>
 */
public final class FTerrainField {

    /** Sockelflächen tragen diese UV-Markierung statt einer Zellposition. */
    public static final float SKIRT_UV = -1f;

    private final int rows;
    private final int cols;
    private final float[][] t;      // normiert 0..1
    private final float[][] slope;  // 0..1, normierte lokale Steigung
    private final float sizeX;
    private final float sizeZ;
    private final float heightScale;

    private FTerrainField(int rows, int cols, float[][] t, float[][] slope,
                          float sizeX, float sizeZ, float heightScale) {
        this.rows = rows;
        this.cols = cols;
        this.t = t;
        this.slope = slope;
        this.sizeX = sizeX;
        this.sizeZ = sizeZ;
        this.heightScale = heightScale;
    }

    /**
     * Baut das Feld aus einem Model.
     *
     * @param model       Datenquelle; {@code null} oder leer ergibt {@code null}
     * @param extent      Weltausdehnung der längeren Achse (die kürzere wird proportional
     *                    skaliert, damit die Zellen quadratisch bleiben)
     * @param heightScale Welthöhe bei normiertem Wert 1.0
     */
    public static FTerrainField from(FTerrainModel model, float extent, float heightScale) {
        if (model == null) {
            return null;
        }
        int rows = model.getRowCount();
        int cols = model.getColumnCount();
        if (rows < 2 || cols < 2) {
            return null; // eine 1×N-Matrix ergibt keine Fläche
        }

        double min = model.getValueMin();
        double max = model.getValueMax();
        double span = max - min;
        if (!(span > 0) || Double.isNaN(span) || Double.isInfinite(span)) {
            span = 1.0;
        }

        float[][] t = new float[rows][cols];
        boolean[][] missing = new boolean[rows][cols];
        double sum = 0;
        int known = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double v = model.getValueAt(r, c);
                if (Double.isNaN(v) || Double.isInfinite(v)) {
                    missing[r][c] = true;
                    t[r][c] = Float.NaN;
                } else {
                    double n = (v - min) / span;
                    if (n < 0) {
                        n = 0;
                    } else if (n > 1) {
                        n = 1;
                    }
                    t[r][c] = (float) n;
                    sum += n;
                    known++;
                }
            }
        }
        fillMissing(t, missing, rows, cols, known > 0 ? (float) (sum / known) : 0.5f);

        // Weltausdehnung: quadratische Zellen, längere Achse bekommt "extent"
        float sizeX;
        float sizeZ;
        if (cols >= rows) {
            sizeX = extent;
            sizeZ = extent * (rows - 1) / (float) (cols - 1);
        } else {
            sizeZ = extent;
            sizeX = extent * (cols - 1) / (float) (rows - 1);
        }

        float[][] slope = computeSlope(t, rows, cols);
        return new FTerrainField(rows, cols, t, slope, sizeX, sizeZ, heightScale);
    }

    /**
     * Füllt {@link Double#NaN}-Zellen iterativ mit dem Mittel der bekannten 4er-Nachbarn.
     * Nach maximal so vielen Durchläufen wie die längste Achse lang ist, sind auch große
     * zusammenhängende Lücken geschlossen; verbleibende Reste bekommen den Globalmittelwert.
     */
    private static void fillMissing(float[][] t, boolean[][] missing, int rows, int cols, float fallback) {
        int passes = Math.max(rows, cols);
        for (int p = 0; p < passes; p++) {
            boolean changed = false;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (!missing[r][c]) {
                        continue;
                    }
                    float acc = 0;
                    int n = 0;
                    if (r > 0 && !missing[r - 1][c]) {
                        acc += t[r - 1][c];
                        n++;
                    }
                    if (r < rows - 1 && !missing[r + 1][c]) {
                        acc += t[r + 1][c];
                        n++;
                    }
                    if (c > 0 && !missing[r][c - 1]) {
                        acc += t[r][c - 1];
                        n++;
                    }
                    if (c < cols - 1 && !missing[r][c + 1]) {
                        acc += t[r][c + 1];
                        n++;
                    }
                    if (n > 0) {
                        t[r][c] = acc / n;
                        missing[r][c] = false;
                        changed = true;
                    }
                }
            }
            if (!changed) {
                break;
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (Float.isNaN(t[r][c])) {
                    t[r][c] = fallback;
                }
            }
        }
    }

    /** Betrag des Gradienten je Zelle, auf {@code 0..1} normiert. */
    private static float[][] computeSlope(float[][] t, int rows, int cols) {
        float[][] s = new float[rows][cols];
        float maxG = 1e-6f;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int cm = Math.max(0, c - 1);
                int cp = Math.min(cols - 1, c + 1);
                int rm = Math.max(0, r - 1);
                int rp = Math.min(rows - 1, r + 1);
                float dx = (t[r][cp] - t[r][cm]) / Math.max(1, cp - cm);
                float dz = (t[rp][c] - t[rm][c]) / Math.max(1, rp - rm);
                float g = (float) Math.sqrt(dx * dx + dz * dz);
                s[r][c] = g;
                if (g > maxG) {
                    maxG = g;
                }
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                s[r][c] /= maxG;
            }
        }
        return s;
    }

    // ---- Geometrie-Abfragen -------------------------------------------

    public int getRowCount() {
        return rows;
    }

    public int getColumnCount() {
        return cols;
    }

    public float getSizeX() {
        return sizeX;
    }

    public float getSizeZ() {
        return sizeZ;
    }

    public float getHeightScale() {
        return heightScale;
    }

    /** Normierter Wert (0..1) der Zelle, NaN-frei. */
    public float normalizedAt(int row, int col) {
        return t[clamp(row, rows)][clamp(col, cols)];
    }

    /** Normierte Steigung (0..1) der Zelle. */
    public float slopeAt(int row, int col) {
        return slope[clamp(row, rows)][clamp(col, cols)];
    }

    /** Weltkoordinate X des Spaltenindex. */
    public float worldX(float col) {
        return (col / (cols - 1) - 0.5f) * sizeX;
    }

    /** Weltkoordinate Z des Zeilenindex. */
    public float worldZ(float row) {
        return (row / (rows - 1) - 0.5f) * sizeZ;
    }

    /** Spaltenindex (float, nicht geklemmt) zur Weltkoordinate X. */
    public float colAtWorldX(float x) {
        return (x / sizeX + 0.5f) * (cols - 1);
    }

    /** Zeilenindex (float, nicht geklemmt) zur Weltkoordinate Z. */
    public float rowAtWorldZ(float z) {
        return (z / sizeZ + 0.5f) * (rows - 1);
    }

    /**
     * Bilinear interpolierte Welthöhe an {@code (x, z)}, skaliert mit {@code reveal}.
     *
     * @return {@link Float#NaN}, wenn der Punkt außerhalb des Geländes liegt
     */
    public float heightAtWorld(float x, float z, float reveal) {
        float fc = colAtWorldX(x);
        float fr = rowAtWorldZ(z);
        if (fc < 0 || fc > cols - 1 || fr < 0 || fr > rows - 1) {
            return Float.NaN;
        }
        int c0 = (int) fc;
        int r0 = (int) fr;
        int c1 = Math.min(cols - 1, c0 + 1);
        int r1 = Math.min(rows - 1, r0 + 1);
        float tx = fc - c0;
        float tz = fr - r0;
        float h00 = t[r0][c0];
        float h01 = t[r0][c1];
        float h10 = t[r1][c0];
        float h11 = t[r1][c1];
        float top = h00 + (h01 - h00) * tx;
        float bot = h10 + (h11 - h10) * tx;
        return (top + (bot - top) * tz) * heightScale * reveal;
    }

    /** {@code true}, wenn diese UV-Koordinate zu einer Sockelfläche gehört. */
    public static boolean isSkirt(Vec2 uv) {
        return uv == null || uv.u < 0f;
    }

    // ---- Mesh-Bau ------------------------------------------------------

    /**
     * Baut das Geländemesh.
     *
     * @param reveal    Höhenfaktor der Aufbau-Animation (0 = flach, 1 = volle Höhe)
     * @param withBase  Sockelwände und Bodenplatte anhängen
     * @param baseDepth Tiefe des Sockels unter y=0 (nur bei {@code withBase})
     */
    public Mesh buildMesh(float reveal, boolean withBase, float baseDepth) {
        int surfaceCount = rows * cols;
        List<Vec3> positions = new ArrayList<Vec3>(surfaceCount + (withBase ? 2 * (rows + cols) * 2 + 4 : 0));
        List<Vec3> normals = new ArrayList<Vec3>(positions.size());
        List<Vec2> uvs = new ArrayList<Vec2>(positions.size());
        List<Integer> faces = new ArrayList<Integer>(6 * (rows - 1) * (cols - 1));

        float dx = sizeX / (cols - 1);
        float dz = sizeZ / (rows - 1);
        float hs = heightScale * reveal;

        // --- Oberfläche: ein Vertex je Zelle, Normale aus zentraler Differenz
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                positions.add(new Vec3(worldX(c), t[r][c] * hs, worldZ(r)));

                int cm = Math.max(0, c - 1);
                int cp = Math.min(cols - 1, c + 1);
                int rm = Math.max(0, r - 1);
                int rp = Math.min(rows - 1, r + 1);
                float dhdx = (t[r][cp] - t[r][cm]) * hs / ((cp - cm) * dx);
                float dhdz = (t[rp][c] - t[rm][c]) * hs / ((rp - rm) * dz);
                normals.add(new Vec3(-dhdx, 1f, -dhdz).normalize());

                uvs.add(new Vec2(c / (float) (cols - 1), r / (float) (rows - 1)));
            }
        }

        for (int r = 0; r < rows - 1; r++) {
            for (int c = 0; c < cols - 1; c++) {
                int a = r * cols + c;           // (r,   c)   kleines x, kleines z
                int b = r * cols + (c + 1);     // (r,   c+1) großes x, kleines z
                int cc = (r + 1) * cols + (c + 1); // (r+1, c+1)
                int d = (r + 1) * cols + c;     // (r+1, c)
                // Wicklung wie MeshFactory.plane: Normale zeigt nach +Y
                faces.add(d);
                faces.add(cc);
                faces.add(b);
                faces.add(d);
                faces.add(b);
                faces.add(a);
            }
        }

        if (withBase) {
            float yBottom = -Math.abs(baseDepth);
            // Nord (z = min) und Süd (z = max)
            for (int c = 0; c < cols - 1; c++) {
                addQuad(positions, normals, uvs, faces,
                        new Vec3(worldX(c), t[0][c] * hs, worldZ(0)),
                        new Vec3(worldX(c + 1), t[0][c + 1] * hs, worldZ(0)),
                        new Vec3(worldX(c + 1), yBottom, worldZ(0)),
                        new Vec3(worldX(c), yBottom, worldZ(0)),
                        new Vec3(0, 0, -1));
                addQuad(positions, normals, uvs, faces,
                        new Vec3(worldX(c), t[rows - 1][c] * hs, worldZ(rows - 1)),
                        new Vec3(worldX(c + 1), t[rows - 1][c + 1] * hs, worldZ(rows - 1)),
                        new Vec3(worldX(c + 1), yBottom, worldZ(rows - 1)),
                        new Vec3(worldX(c), yBottom, worldZ(rows - 1)),
                        new Vec3(0, 0, 1));
            }
            // West (x = min) und Ost (x = max)
            for (int r = 0; r < rows - 1; r++) {
                addQuad(positions, normals, uvs, faces,
                        new Vec3(worldX(0), t[r][0] * hs, worldZ(r)),
                        new Vec3(worldX(0), t[r + 1][0] * hs, worldZ(r + 1)),
                        new Vec3(worldX(0), yBottom, worldZ(r + 1)),
                        new Vec3(worldX(0), yBottom, worldZ(r)),
                        new Vec3(-1, 0, 0));
                addQuad(positions, normals, uvs, faces,
                        new Vec3(worldX(cols - 1), t[r][cols - 1] * hs, worldZ(r)),
                        new Vec3(worldX(cols - 1), t[r + 1][cols - 1] * hs, worldZ(r + 1)),
                        new Vec3(worldX(cols - 1), yBottom, worldZ(r + 1)),
                        new Vec3(worldX(cols - 1), yBottom, worldZ(r)),
                        new Vec3(1, 0, 0));
            }
            // Bodenplatte
            addQuad(positions, normals, uvs, faces,
                    new Vec3(worldX(0), yBottom, worldZ(0)),
                    new Vec3(worldX(cols - 1), yBottom, worldZ(0)),
                    new Vec3(worldX(cols - 1), yBottom, worldZ(rows - 1)),
                    new Vec3(worldX(0), yBottom, worldZ(rows - 1)),
                    new Vec3(0, -1, 0));
        }

        return toMesh(positions, normals, uvs, faces);
    }

    /**
     * Hängt ein flaches Viereck als zwei Dreiecke an. Die Wickelreihenfolge wird anhand der
     * tatsächlichen geometrischen Normale gegen {@code normalHint} geprüft und bei Bedarf
     * umgedreht — so kann keine Sockelwand versehentlich wegge-culled werden.
     */
    private static void addQuad(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs,
                                List<Integer> faces,
                                Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 normalHint) {
        Vec3 geo = p1.sub(p0).cross(p2.sub(p0));
        boolean flip = geo.dot(normalHint) < 0f;

        int base = positions.size();
        positions.add(p0);
        positions.add(p1);
        positions.add(p2);
        positions.add(p3);
        for (int i = 0; i < 4; i++) {
            normals.add(normalHint);
            uvs.add(new Vec2(SKIRT_UV, SKIRT_UV));
        }
        if (flip) {
            faces.add(base);
            faces.add(base + 2);
            faces.add(base + 1);
            faces.add(base);
            faces.add(base + 3);
            faces.add(base + 2);
        } else {
            faces.add(base);
            faces.add(base + 1);
            faces.add(base + 2);
            faces.add(base);
            faces.add(base + 2);
            faces.add(base + 3);
        }
    }

    private static Mesh toMesh(List<Vec3> positions, List<Vec3> normals, List<Vec2> uvs,
                               List<Integer> faces) {
        Vec3[] p = positions.toArray(new Vec3[positions.size()]);
        Vec3[] n = normals.toArray(new Vec3[normals.size()]);
        Vec2[] u = uvs.toArray(new Vec2[uvs.size()]);
        int[] f = new int[faces.size()];
        for (int i = 0; i < f.length; i++) {
            f[i] = faces.get(i).intValue();
        }
        return new Mesh(p, n, u, f);
    }

    private static int clamp(int v, int size) {
        if (v < 0) {
            return 0;
        }
        if (v >= size) {
            return size - 1;
        }
        return v;
    }
}
