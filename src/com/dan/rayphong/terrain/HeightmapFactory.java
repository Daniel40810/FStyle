package com.dan.rayphong.terrain;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * <b>HeightmapFactory</b> &mdash; erzeugt {@link HeightMap} und {@link Mesh} aus
 * prozeduralem Rauschen oder einem {@link TerrainType}-Preset.
 *
 * <p>Arbeitet in drei Schritten:</p>
 * <ol>
 *   <li><b>Heightmap erzeugen</b> &mdash; {@link #buildHeightMap}: legt ein
 *       regelm&auml;&szlig;iges Gitter an und f&uuml;llt es &uuml;ber eine
 *       {@link TerrainNoise.Noise2D}-Funktion.</li>
 *   <li><b>Mesh erzeugen</b> &mdash; {@link #buildMesh}: baut aus der Heightmap
 *       ein Dreiecksnetz mit Vertex-Normalen (zentrale Differenzen) und UVs.</li>
 *   <li><b>Convenience</b> &mdash; {@link #create(TerrainType, int, float, long)}:
 *       Heightmap + Mesh in einem Aufruf f&uuml;r ein {@link TerrainType}-Preset.</li>
 * </ol>
 *
 * <p>Das UV-Layout kachelt {@code uTiles}&times;{@code vTiles} &uuml;ber die Fl&auml;che
 * (Standard: 4&times;4, passend zu {@code Texture.WrapMode.REPEAT}).</p>
 *
 * @author com.dan
 */
public final class HeightmapFactory {

    private HeightmapFactory() { }

    // ================================================================ Heightmap

    /**
     * Erzeugt eine {@link HeightMap} aus einer Noise-Funktion.
     *
     * @param noise       2-D-Rauschgenerator
     * @param resolution  Gitter-Aufl&ouml;sung (Anzahl Vertices pro Achse, &gt;= 2)
     * @param worldSize   Seitenl&auml;nge in Welteinheiten (zentriert um den Ursprung)
     * @param heightScale Multiplikator f&uuml;r die H&ouml;he (Noise [-1,1] &times; heightScale = Y)
     * @param freqScale   Frequenzmultiplikator (Welt-XZ &times; freqScale &rarr; Noise-Eingabe)
     */
    public static HeightMap buildHeightMap(TerrainNoise.Noise2D noise,
                                           int resolution, float worldSize,
                                           float heightScale, float freqScale) {
        int res = Math.max(2, resolution);
        float half = worldSize * 0.5f;

        float[][] data = new float[res][res];
        for (int row = 0; row < res; row++) {
            float z = -half + row * worldSize / (res - 1);
            for (int col = 0; col < res; col++) {
                float x = -half + col * worldSize / (res - 1);
                data[row][col] = noise.at(x * freqScale, z * freqScale) * heightScale;
            }
        }

        return new HeightMap(data, -half, half, -half, half);
    }

    // ================================================================ Mesh

    /**
     * Baut ein Dreiecksnetz aus einer {@link HeightMap}.
     *
     * <p>Das Gitter enth&auml;lt {@code (rows) &times; (cols)} Vertices, verbunden
     * durch Quads aus je zwei Dreiecken (CCW von oben). Normalen werden per
     * zentraler Differenz der Nachbarh&ouml;hen berechnet &mdash; gleiche Technik wie
     * {@link com.dan.rayphong.demo.ForestDemo#buildTerrain}.</p>
     *
     * @param hm     Heightmap
     * @param uTiles UV-Wiederholungen in X-Richtung
     * @param vTiles UV-Wiederholungen in Z-Richtung
     */
    public static Mesh buildMesh(HeightMap hm, float uTiles, float vTiles) {
        int rows = hm.rows;
        int cols = hm.cols;
        int totalVerts = rows * cols;

        Vec3[] positions = new Vec3[totalVerts];
        Vec3[] normals   = new Vec3[totalVerts];
        Vec2[] uvs       = new Vec2[totalVerts];

        // ---- Positionen und UVs ----
        for (int row = 0; row < rows; row++) {
            float z = hm.gridToWorldZ(row);
            float v = (float) row / (rows - 1) * vTiles;
            for (int col = 0; col < cols; col++) {
                float x = hm.gridToWorldX(col);
                float y = hm.getGridHeight(row, col);
                float u = (float) col / (cols - 1) * uTiles;

                int idx = row * cols + col;
                positions[idx] = new Vec3(x, y, z);
                uvs[idx]       = new Vec2(u, v);
            }
        }

        // ---- Normalen per zentraler Differenz ----
        float cellW = (hm.worldMaxX - hm.worldMinX) / (cols - 1);
        float cellD = (hm.worldMaxZ - hm.worldMinZ) / (rows - 1);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int idx = row * cols + col;
                float x = positions[idx].x;
                float z = positions[idx].z;

                float hL = hm.heightAt(x - cellW, z);
                float hR = hm.heightAt(x + cellW, z);
                float hD = hm.heightAt(x, z - cellD);
                float hU = hm.heightAt(x, z + cellD);

                Vec3 dx = new Vec3(cellW * 2f, hR - hL, 0f);
                Vec3 dz = new Vec3(0f, hU - hD, cellD * 2f);
                Vec3 n  = dz.cross(dx);
                float len = n.length();
                normals[idx] = (len < 1e-7f)
                    ? new Vec3(0f, 1f, 0f)
                    : n.scale(1f / len);
            }
        }

        // ---- Dreiecks-Indizes ----
        int quadCount = (rows - 1) * (cols - 1);
        int[] faces = new int[quadCount * 6];
        int fi = 0;
        for (int row = 0; row < rows - 1; row++) {
            for (int col = 0; col < cols - 1; col++) {
                int a = row * cols + col;
                int b = a + 1;
                int c = a + cols;
                int d = c + 1;
                // Zwei Dreiecke pro Quad (CCW von oben — konsistent mit ForestDemo)
                faces[fi++] = a; faces[fi++] = c; faces[fi++] = b;
                faces[fi++] = b; faces[fi++] = c; faces[fi++] = d;
            }
        }

        return new Mesh(positions, normals, uvs, faces);
    }

    /** Mesh mit Standard-Kachelung 4&times;4. */
    public static Mesh buildMesh(HeightMap hm) {
        return buildMesh(hm, 4f, 4f);
    }

    // ================================================================ Convenience

    /**
     * Erzeugt Heightmap + Mesh in einem Aufruf aus einem {@link TerrainType}-Preset.
     *
     * @param type       Gel&auml;ndetyp
     * @param resolution Gitter-Aufl&ouml;sung (Vertices pro Achse)
     * @param worldSize  Seitenl&auml;nge des Gel&auml;ndes in Welteinheiten
     * @param seed       Zufallssaat (deterministisch)
     * @return Array: {@code [0]} = {@link HeightMap}, {@code [1]} = {@link Mesh}
     */
    public static Object[] create(TerrainType type, int resolution,
                                   float worldSize, long seed) {
        TerrainNoise.Noise2D noise = buildNoiseForType(type, seed);
        HeightMap hm = buildHeightMap(noise, resolution, worldSize,
                                       type.heightScale, type.freqScale);
        Mesh mesh = buildMesh(hm);
        return new Object[]{ hm, mesh };
    }

    /**
     * Typ-sichere Convenience: gibt nur die {@link HeightMap} zur&uuml;ck.
     */
    public static HeightMap createHeightMap(TerrainType type, int resolution,
                                             float worldSize, long seed) {
        TerrainNoise.Noise2D noise = buildNoiseForType(type, seed);
        return buildHeightMap(noise, resolution, worldSize,
                              type.heightScale, type.freqScale);
    }

    /**
     * Typ-sichere Convenience: gibt nur den {@link Mesh} zur&uuml;ck.
     */
    public static Mesh createMesh(TerrainType type, int resolution,
                                   float worldSize, long seed) {
        Object[] result = create(type, resolution, worldSize, seed);
        return (Mesh) result[1];
    }

    // ================================================================ Noise-Builder

    /**
     * Baut den passenden Noise-Generator f&uuml;r einen {@link TerrainType}.
     */
    static TerrainNoise.Noise2D buildNoiseForType(TerrainType type, long seed) {
        switch (type.noiseKind) {
            case RIDGED:
                return TerrainNoise.ridged(seed, type.octaves, 2.0f, 2.1f);
            case TERRACED:
                return TerrainNoise.terraced(
                    TerrainNoise.fbm(seed, type.octaves, 0.50f, 2.0f),
                    4
                );
            case FBM:
            default:
                return TerrainNoise.fbm(seed, type.octaves, 0.50f, 2.0f);
        }
    }
}
