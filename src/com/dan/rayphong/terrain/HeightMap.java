package com.dan.rayphong.terrain;

import com.dan.rayphong.Vec3;
import com.dan.rayphong.grass.TerrainHeightFunction;

/**
 * <b>HeightMap</b> &mdash; regelm&auml;&szlig;iges 2-D-H&ouml;hengitter mit bilinearer Interpolation,
 * Normalenberechnung und Steigungs-Abfrage.
 *
 * <p>Die Karte deckt einen achsparallelen Bereich der XZ-Ebene ab, definiert durch
 * {@link #worldMinX}/{@link #worldMinZ} und {@link #worldMaxX}/{@link #worldMaxZ}.
 * Innerhalb dieses Bereichs liefert {@link #heightAt(float, float)} einen bilinear
 * interpolierten H&ouml;henwert; au&szlig;erhalb wird auf die n&auml;chste Gitterkante geclampt
 * (keine Extrapol&aacute;tion).</p>
 *
 * <p>Implementiert {@link TerrainHeightFunction}, damit Gras- und Waldmodule
 * die Heightmap direkt als Platzierungsgrundlage verwenden k&ouml;nnen.</p>
 *
 * @author com.dan
 */
public final class HeightMap implements TerrainHeightFunction {

    // ---- Gitter ---------------------------------------------------------------

    /**
     * H&ouml;henwerte in Zeilenordnung: {@code data[row][col]}.
     * row = Z-Achse (0&nbsp;= {@link #worldMinZ}), col = X-Achse (0&nbsp;= {@link #worldMinX}).
     */
    private final float[][] data;

    /** Gitter-Aufl&ouml;sung: Anzahl Spalten (X-Richtung). */
    public final int cols;
    /** Gitter-Aufl&ouml;sung: Anzahl Zeilen (Z-Richtung). */
    public final int rows;

    // ---- Welt-Grenzen ---------------------------------------------------------

    /** Welt-X-Minimum (linker Rand). */
    public final float worldMinX;
    /** Welt-X-Maximum (rechter Rand). */
    public final float worldMaxX;
    /** Welt-Z-Minimum (vorderer Rand). */
    public final float worldMinZ;
    /** Welt-Z-Maximum (hinterer Rand). */
    public final float worldMaxZ;

    // ---- H&ouml;henbereich --------------------------------------------------------

    /** Niedrigster H&ouml;henwert im gesamten Gitter. */
    public final float minHeight;
    /** H&ouml;chster H&ouml;henwert im gesamten Gitter. */
    public final float maxHeight;

    // ---- Abgeleitete Konstanten -----------------------------------------------

    private final float invCellW; // 1 / Zellbreite in X
    private final float invCellD; // 1 / Zelltiefe  in Z

    // ================================================================ Konstruktor

    /**
     * Erzeugt eine Heightmap aus einem fertig berechneten H&ouml;hengitter.
     *
     * @param data     H&ouml;henwerte {@code [rows][cols]}, darf nicht {@code null} sein
     * @param worldMinX linker Rand in Weltkoordinaten
     * @param worldMaxX rechter Rand
     * @param worldMinZ vorderer Rand
     * @param worldMaxZ hinterer Rand
     */
    public HeightMap(float[][] data, float worldMinX, float worldMaxX,
                     float worldMinZ, float worldMaxZ) {
        if (data == null || data.length < 2 || data[0].length < 2) {
            throw new IllegalArgumentException("data muss mindestens 2x2 sein");
        }
        this.data = data;
        this.rows = data.length;
        this.cols = data[0].length;

        this.worldMinX = worldMinX;
        this.worldMaxX = worldMaxX;
        this.worldMinZ = worldMinZ;
        this.worldMaxZ = worldMaxZ;

        float cellW = (worldMaxX - worldMinX) / (cols - 1);
        float cellD = (worldMaxZ - worldMinZ) / (rows - 1);
        this.invCellW = (Math.abs(cellW) < 1e-8f) ? 0f : 1f / cellW;
        this.invCellD = (Math.abs(cellD) < 1e-8f) ? 0f : 1f / cellD;

        // Min/Max bestimmen
        float lo = Float.POSITIVE_INFINITY;
        float hi = Float.NEGATIVE_INFINITY;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float h = data[r][c];
                if (h < lo) lo = h;
                if (h > hi) hi = h;
            }
        }
        this.minHeight = lo;
        this.maxHeight = hi;
    }

    // ================================================================ H&ouml;henabfrage

    /**
     * Bilinear interpolierte H&ouml;he an der angegebenen Weltposition.
     *
     * <p>Au&szlig;erhalb des Gitters wird auf den n&auml;chsten Randwert geclampt &mdash;
     * keine Extrapolation, kein Absturz.</p>
     *
     * @param x Welt-X
     * @param z Welt-Z
     * @return  interpolierte H&ouml;he Y
     */
    @Override
    public float heightAt(float x, float z) {
        // Gitter-Koordinaten (continuous)
        float gx = (x - worldMinX) * invCellW;
        float gz = (z - worldMinZ) * invCellD;

        // Clampen auf [0, cols-1] bzw. [0, rows-1]
        gx = Math.max(0f, Math.min(cols - 1f, gx));
        gz = Math.max(0f, Math.min(rows - 1f, gz));

        int c0 = (int) gx;
        int r0 = (int) gz;
        int c1 = Math.min(c0 + 1, cols - 1);
        int r1 = Math.min(r0 + 1, rows - 1);

        float fx = gx - c0;
        float fz = gz - r0;

        // Bilineare Interpolation
        float h00 = data[r0][c0];
        float h10 = data[r0][c1];
        float h01 = data[r1][c0];
        float h11 = data[r1][c1];

        float hTop = h00 + (h10 - h00) * fx;
        float hBot = h01 + (h11 - h01) * fx;
        return hTop + (hBot - hTop) * fz;
    }

    // ================================================================ Normale

    /**
     * Terrain-Normale an der angegebenen Weltposition (zentrale Differenzen).
     *
     * <p>Berechnet die Kreuzprodukt-Normale aus den H&ouml;henunterschieden der
     * Nachbarpunkte &mdash; gleiche Technik wie
     * {@link com.dan.rayphong.TerrainFactory} und
     * {@link com.dan.rayphong.demo.ForestDemo#buildTerrain}.</p>
     *
     * @param x Welt-X
     * @param z Welt-Z
     * @return  normierter Normalenvektor
     */
    public Vec3 normalAt(float x, float z) {
        float cellW = (worldMaxX - worldMinX) / (cols - 1);
        float cellD = (worldMaxZ - worldMinZ) / (rows - 1);
        float step  = Math.max(cellW, cellD);

        float hL = heightAt(x - step, z);
        float hR = heightAt(x + step, z);
        float hD = heightAt(x, z - step);
        float hU = heightAt(x, z + step);

        // Tangenten in X und Z
        Vec3 dx = new Vec3(step * 2f, hR - hL, 0f);
        Vec3 dz = new Vec3(0f, hU - hD, step * 2f);
        Vec3 n = dz.cross(dx);
        float len = n.length();
        if (len < 1e-7f) return new Vec3(0f, 1f, 0f);
        return n.scale(1f / len);
    }

    // ================================================================ Steigung

    /**
     * Hangneigung an der angegebenen Weltposition.
     *
     * @param x Welt-X
     * @param z Welt-Z
     * @return  Steigungswert 0 (v&ouml;llig flach) bis 1 (senkrecht)
     */
    public float slopeAt(float x, float z) {
        Vec3 n = normalAt(x, z);
        // slope = 1 - dot(normal, up)  ->  flach=0, senkrecht=1
        return 1f - Math.max(0f, n.y);
    }

    // ================================================================ Normierte H&ouml;he

    /**
     * Normierte H&ouml;he an der angegebenen Weltposition: 0 = tiefster Punkt,
     * 1 = h&ouml;chster Punkt des Gitters.
     *
     * @param x Welt-X
     * @param z Welt-Z
     * @return  normierter H&ouml;henwert in [0, 1]
     */
    public float normalizedHeightAt(float x, float z) {
        float h = heightAt(x, z);
        float range = maxHeight - minHeight;
        if (range < 1e-6f) return 0.5f;
        return (h - minHeight) / range;
    }

    // ================================================================ Gitter-Zugriff

    /**
     * Direkter Zugriff auf den H&ouml;henwert an Gitter-Indizes.
     *
     * @param row Zeile (Z-Richtung), 0..{@link #rows}-1
     * @param col Spalte (X-Richtung), 0..{@link #cols}-1
     */
    public float getGridHeight(int row, int col) {
        return data[row][col];
    }

    /**
     * Welt-X-Koordinate f&uuml;r eine Gitterspalte.
     */
    public float gridToWorldX(int col) {
        return worldMinX + col * (worldMaxX - worldMinX) / (cols - 1);
    }

    /**
     * Welt-Z-Koordinate f&uuml;r eine Gitterzeile.
     */
    public float gridToWorldZ(int row) {
        return worldMinZ + row * (worldMaxZ - worldMinZ) / (rows - 1);
    }
}
