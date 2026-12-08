package com.dan.rayphong.grass;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>GrassFactory</b> — erzeugt ein {@link GrassField} mit Crossed-Billboard-Mesh.
 *
 * <h3>Crossed-Billboard-Geometrie (pro Halm)</h3>
 * <p>Jeder Halm besteht aus <b>2 Quads bei 90°</b> zueinander,
 * die sich in der Halm-Mittellinie schneiden.
 * Das garantiert, dass von jeder horizontalen Kameraposition mindestens
 * ein Quad die Rasterizer-Rückseiten-Culling-Prüfung besteht.</p>
 *
 * <pre>
 *   8 Vertices pro Halm (Indices vi+0 .. vi+7):
 *
 *   dir1 = (cos_a, 0, sin_a)   — Hauptrichtung
 *   dir2 = (−sin_a, 0, cos_a) — Querrichtung (= dir1 ⊥ in XZ)
 *
 *   Quad1 (Fläche entlang dir1, sichtbar aus dir2-Seite):
 *     vi+0  Basis-Links  = base − hw·dir1    windWeight=0  UV=(0,0)
 *     vi+1  Basis-Rechts = base + hw·dir1    windWeight=0  UV=(1,0)
 *     vi+2  Spitze-Rechts= tip  + tHw·dir1   windWeight=1  UV=(1,1)
 *     vi+3  Spitze-Links = tip  − tHw·dir1   windWeight=1  UV=(0,1)
 *
 *   Quad2 (Fläche entlang dir2, sichtbar aus dir1-Seite):
 *     vi+4  Basis-Links  = base − hw·dir2    windWeight=0  UV=(0,0)
 *     vi+5  Basis-Rechts = base + hw·dir2    windWeight=0  UV=(1,0)
 *     vi+6  Spitze-Rechts= tip  + tHw·dir2   windWeight=1  UV=(1,1)
 *     vi+7  Spitze-Links = tip  − tHw·dir2   windWeight=1  UV=(0,1)
 *
 *   12 Dreiecks-Indices pro Halm (CCW-Wicklung je Quad):
 *     Quad1: (vi+0,vi+1,vi+2), (vi+0,vi+2,vi+3)
 *     Quad2: (vi+4,vi+6,vi+5), (vi+4,vi+7,vi+6)
 *
 *   Normalen (nach oben geneigt für Sonnen-Diffus):
 *     Quad1-Normal = normalize(−sin_a,  0.5, cos_a)
 *     Quad2-Normal = normalize( cos_a,  0.5, sin_a)
 * </pre>
 *
 * @author com.dan
 */
public final class GrassFactory {

    private GrassFactory() { }

    // ---------------------------------------------------------------- Factory-API

    /**
     * Streut Grashalme über eine quadratische, am Ursprung zentrierte Fläche.
     *
     * @param type     Grastyp
     * @param count    Anzahl Halme
     * @param areaSize Seitenlänge des Spawnbereichs (m)
     * @param heightFn Terrain-Höhenfunktion für Y-Platzierung (oder {@code null} → Y=0)
     * @param seed     Zufallssaat
     * @return Befülltes {@link GrassField}
     */
    public static GrassField create(GrassType type, int count, float areaSize,
                                    TerrainHeightFunction heightFn, long seed) {
        return create(type, count, areaSize, areaSize, 0f, 0f, heightFn, seed);
    }

    /**
     * Streut Grashalme über eine rechteckige Fläche mit explizitem Mittelpunkt.
     *
     * @param type     Grastyp
     * @param count    Anzahl Halme
     * @param areaW    Breite des Spawnbereichs (X-Achse, m)
     * @param areaD    Tiefe des Spawnbereichs (Z-Achse, m)
     * @param centerX  Welt-X-Mitte
     * @param centerZ  Welt-Z-Mitte
     * @param heightFn Terrain-Höhenfunktion (oder {@code null} → Y=0)
     * @param seed     Zufallssaat
     * @return Befülltes {@link GrassField}
     */
    public static GrassField create(GrassType type, int count,
                                    float areaW,  float areaD,
                                    float centerX, float centerZ,
                                    TerrainHeightFunction heightFn, long seed) {
        Random rng = new Random(seed);

        List<GrassBlade> blades = new ArrayList<GrassBlade>(count);
        for (int i = 0; i < count; i++) {
            float x = centerX + (rng.nextFloat() - 0.5f) * areaW;
            float z = centerZ + (rng.nextFloat() - 0.5f) * areaD;
            float y = (heightFn != null) ? heightFn.heightAt(x, z) : 0f;

            float angle       = rng.nextFloat() * (float)(Math.PI * 2.0);
            float phaseOffset = rng.nextFloat() * (float)(Math.PI * 2.0);
            float heightScale = 0.72f + rng.nextFloat() * 0.56f; // 0.72 – 1.28

            blades.add(new GrassBlade(x, y, z, angle, phaseOffset, heightScale, type));
        }

        return buildMesh(type, blades);
    }

    // ---------------------------------------------------------------- Mesh-Aufbau

    private static GrassField buildMesh(GrassType type, List<GrassBlade> blades) {
        final int N = blades.size();

        Vec3[]  positions   = new Vec3 [8  * N];
        Vec3[]  normals     = new Vec3 [8  * N];
        Vec2[]  uvs         = new Vec2 [8  * N];
        int[]   faces       = new int  [12 * N];
        float[] windWeights = new float[8  * N];
        int[]   vertexBlade = new int  [8  * N];

        for (int b = 0; b < N; b++) {
            GrassBlade blade = blades.get(b);
            final int vi = b * 8;
            final int fi = b * 12;

            final float ca = (float) Math.cos(blade.angle);
            final float sa = (float) Math.sin(blade.angle);
            // dir1 = ( ca, 0,  sa)   Hauptrichtung der Quad1-Fläche
            // dir2 = (-sa, 0,  ca)   Querrichtung  der Quad2-Fläche

            final float hw   = blade.type.baseWidth * 0.5f * blade.heightScale;
            final float tHw  = hw * 0.12f; // Spitzenbreite ≈ 12% der Basisbreite

            final float bx   = blade.x;
            final float by   = blade.y;
            final float bz   = blade.z;
            final float tipY = by + blade.type.height * blade.heightScale;

            // ---- Normalen (nach oben geneigt → Sonnen-Diffus) ---------------
            // Quad1-Normal zeigt in dir2-Richtung + Y-Anteil
            Vec3 n1 = vecNorm(-sa,  0.5f, ca);
            // Quad2-Normal zeigt in dir1-Richtung + Y-Anteil
            Vec3 n2 = vecNorm( ca,  0.5f, sa);

            // ==== Quad 1 — Fläche entlang dir1 ================================
            // v0: Basis-Links  = base − hw·dir1
            positions[vi  ] = new Vec3(bx - hw * ca,    by,   bz - hw * sa);
            // v1: Basis-Rechts = base + hw·dir1
            positions[vi+1] = new Vec3(bx + hw * ca,    by,   bz + hw * sa);
            // v2: Spitze-Rechts= tip  + tHw·dir1
            positions[vi+2] = new Vec3(bx + tHw * ca,   tipY, bz + tHw * sa);
            // v3: Spitze-Links = tip  − tHw·dir1
            positions[vi+3] = new Vec3(bx - tHw * ca,   tipY, bz - tHw * sa);

            normals[vi  ] = n1;  normals[vi+1] = n1;
            normals[vi+2] = n1;  normals[vi+3] = n1;

            uvs[vi  ] = new Vec2(0f, 0f);   // Basis-Links
            uvs[vi+1] = new Vec2(1f, 0f);   // Basis-Rechts
            uvs[vi+2] = new Vec2(1f, 1f);   // Spitze-Rechts
            uvs[vi+3] = new Vec2(0f, 1f);   // Spitze-Links

            // ==== Quad 2 — Fläche entlang dir2 = (−sa, 0, ca) ================
            // v4: Basis-Links  = base − hw·dir2  = (bx+hw·sa, by, bz−hw·ca)
            positions[vi+4] = new Vec3(bx + hw * sa,    by,   bz - hw * ca);
            // v5: Basis-Rechts = base + hw·dir2  = (bx−hw·sa, by, bz+hw·ca)
            positions[vi+5] = new Vec3(bx - hw * sa,    by,   bz + hw * ca);
            // v6: Spitze-Rechts= tip  + tHw·dir2 = (bx−tHw·sa, tipY, bz+tHw·ca)
            positions[vi+6] = new Vec3(bx - tHw * sa,   tipY, bz + tHw * ca);
            // v7: Spitze-Links = tip  − tHw·dir2 = (bx+tHw·sa, tipY, bz−tHw·ca)
            positions[vi+7] = new Vec3(bx + tHw * sa,   tipY, bz - tHw * ca);

            normals[vi+4] = n2;  normals[vi+5] = n2;
            normals[vi+6] = n2;  normals[vi+7] = n2;

            uvs[vi+4] = new Vec2(0f, 0f);
            uvs[vi+5] = new Vec2(1f, 0f);
            uvs[vi+6] = new Vec2(1f, 1f);
            uvs[vi+7] = new Vec2(0f, 1f);

            // ---- Wind-Gewichte (Wurzel=0, Spitze=1) -------------------------
            windWeights[vi  ] = 0f;  windWeights[vi+1] = 0f;
            windWeights[vi+2] = 1f;  windWeights[vi+3] = 1f;
            windWeights[vi+4] = 0f;  windWeights[vi+5] = 0f;
            windWeights[vi+6] = 1f;  windWeights[vi+7] = 1f;

            for (int k = 0; k < 8; k++) vertexBlade[vi + k] = b;

            // ---- Dreiecks-Indices (CCW-Wicklung) ----------------------------
            // Quad1 — CCW von der dir2-Seite aus:
            faces[fi  ] = vi;    faces[fi+1] = vi+1;  faces[fi+2] = vi+2;
            faces[fi+3] = vi;    faces[fi+4] = vi+2;  faces[fi+5] = vi+3;
            // Quad2 — CCW von der dir1-Seite aus:
            faces[fi+6] = vi+4;  faces[fi+7] = vi+6;  faces[fi+8]  = vi+5;
            faces[fi+9] = vi+4;  faces[fi+10]= vi+7;  faces[fi+11] = vi+6;
        }

        Mesh restMesh = new Mesh(positions, normals, uvs, faces);
        return new GrassField(type, blades, restMesh, windWeights, vertexBlade);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static Vec3 vecNorm(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len < 1e-7f) return new Vec3(0f, 1f, 0f);
        return new Vec3(x / len, y / len, z / len);
    }
}
