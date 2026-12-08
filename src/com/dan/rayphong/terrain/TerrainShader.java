package com.dan.rayphong.terrain;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>TerrainShader</b> &mdash; Fragment-Shader f&uuml;r Heightmap-Terrain mit
 * h&ouml;hen- und neigungsabh&auml;ngiger Farbgebung.
 *
 * <p>Pro Fragment wird anhand der Weltposition die normierte H&ouml;he und die
 * Hangneigung aus der {@link HeightMap} berechnet und &uuml;ber
 * {@link MaterialZone#colorAt} die Basisfarbe bestimmt. Darauf l&auml;uft ein
 * vereinfachtes Phong-Modell (Ambient + Lambert-Diffus + Specular), das
 * strukturgleich zu {@link com.dan.rayphong.PhongShader} ist, aber keine
 * Textur-Maps braucht &mdash; die &bdquo;Textur&ldquo; wird prozedural aus der
 * Materialzone berechnet.</p>
 *
 * @author com.dan
 */
public final class TerrainShader implements Rasterizer.FragmentShader {

    // ---- Szene ---------------------------------------------------------------

    private final HeightMap    heightMap;
    private final MaterialZone materialZone;

    // ---- Beleuchtung ---------------------------------------------------------

    private final Vec3             eye;
    private final List<PointLight> lights;
    private final float            ambR, ambG, ambB;
    private final float            ambientIntensity;

    // ---- Material-Koeffizienten (fest fuer Terrain) --------------------------

    private static final float AMBIENT_K  = 0.20f;
    private static final float DIFFUSE_K  = 0.75f;
    private static final float SPECULAR_K = 0.08f;
    private static final float SHININESS  = 12f;

    // ================================================================ Konstruktor

    /**
     * @param heightMap       Heightmap f&uuml;r H&ouml;hen-/Neigungsabfrage
     * @param materialZone    Materialzonen-Zuordnung
     * @param eye             Kamera-Weltposition (f&uuml;r Specular)
     * @param lights          Punktlichtquellen
     * @param ambientColor    Ambiente Lichtfarbe
     * @param ambientIntensity Ambiente Intensit&auml;t
     */
    public TerrainShader(HeightMap heightMap, MaterialZone materialZone,
                         Vec3 eye, List<PointLight> lights,
                         Color ambientColor, float ambientIntensity) {
        this.heightMap      = heightMap;
        this.materialZone   = materialZone;
        this.eye            = eye;
        this.lights         = lights;
        this.ambientIntensity = ambientIntensity;

        this.ambR = ambientColor.getRed()   / 255f;
        this.ambG = ambientColor.getGreen() / 255f;
        this.ambB = ambientColor.getBlue()  / 255f;
    }

    // ================================================================ FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return shadeInternal(worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        return shadeInternal(worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent) {
        return shadeInternal(worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv,
                     Vec3 worldTangent, Vec2 uvDx, Vec2 uvDy) {
        return shadeInternal(worldPos, worldNormal);
    }

    // ================================================================ Kern-Shader

    private int shadeInternal(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 n = worldNormal.normalize();

        // 1. Normierte Hoehe und Steigung aus der Heightmap
        float normalizedH = heightMap.normalizedHeightAt(worldPos.x, worldPos.z);
        float slope       = heightMap.slopeAt(worldPos.x, worldPos.z);

        // 2. Basisfarbe aus der Materialzone
        float[] baseRGB = materialZone.colorAt(normalizedH, slope);
        float baseR = baseRGB[0];
        float baseG = baseRGB[1];
        float baseB = baseRGB[2];

        // 3. Ambient-Term
        float r = baseR * ambR * ambientIntensity * AMBIENT_K;
        float g = baseG * ambG * ambientIntensity * AMBIENT_K;
        float b = baseB * ambB * ambientIntensity * AMBIENT_K;

        Vec3 viewDir = eye.sub(worldPos).normalize();

        // 4. Diffuse + Specular je Lichtquelle
        for (int i = 0; i < lights.size(); i++) {
            PointLight light = lights.get(i);

            Vec3 toLight = light.position.sub(worldPos);
            float dist = toLight.length();
            if (dist < 1e-6f) continue;
            Vec3 lightDir = toLight.scale(1f / dist);

            float atten = light.attenuationAt(worldPos) * light.intensity;
            if (atten <= 0f) continue;

            float lr = light.color.getRed()   / 255f;
            float lg = light.color.getGreen() / 255f;
            float lb = light.color.getBlue()  / 255f;

            // Lambert-Diffus
            float ndotl = Math.max(0f, n.dot(lightDir));
            if (ndotl > 0f) {
                float diff = DIFFUSE_K * ndotl * atten;
                r += baseR * lr * diff;
                g += baseG * lg * diff;
                b += baseB * lb * diff;

                // Specular (Phong)
                Vec3 reflectDir = lightDir.reflect(n);
                float rdotv = Math.max(0f, reflectDir.dot(viewDir));
                float spec = SPECULAR_K * (float) Math.pow(rdotv, SHININESS) * atten;
                r += lr * spec;
                g += lg * spec;
                b += lb * spec;
            }
        }

        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    // ================================================================ Hilfsmethode

    private static int clamp(float v) {
        int i = Math.round(v * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
