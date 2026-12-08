package com.dan.rayphong.salt;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>SaltGroundShader</b> — {@link Rasterizer.FragmentShader} f&uuml;r die
 * eigentliche Salzfl&auml;che (den Boden, nicht die aufgesetzten Formationen).
 *
 * <p>Das ist der Shader, der eine Salzw&uuml;ste als solche erkennbar macht:
 * eine fast spiegelglatte, wei&szlig;e Ebene mit dem charakteristischen
 * hexagonalen Rissmuster ({@link SaltShader#crackFactor(Vec3)}, hier
 * wiederverwendet, damit Boden und Formationen exakt dasselbe Zellraster
 * teilen und nicht aus dem Tritt geraten). Zus&auml;tzlich sorgt eine sehr
 * niederfrequente zweite Welligkeit f&uuml;r leichte Farbflecken — kein
 * Salzsee ist perfekt gleichm&auml;&szlig;ig wei&szlig; — und derselbe
 * Fresnel-N&auml;sseschimmer wie bei den Formationen simuliert den d&uuml;nnen
 * Wasserfilm, der die Fl&auml;che bei streifendem Blick spiegeln l&auml;sst.</p>
 *
 * @author com.dan
 */
public final class SaltGroundShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Frequenz der grossfl&auml;chigen Farbflecken. */
    private static final float PATCH_FREQ = 0.045f;

    /** St&auml;rke der Farbflecken-Einmischung. */
    private static final float PATCH_AMOUNT = 0.16f;

    /** Maximale Abdunklung in der Risslinie. */
    private static final float CRACK_DARKEN = 0.50f;

    // ---------------------------------------------------------------- Felder

    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;
    private final Vec3       sunDir;

    private final float[] primaryRGB;
    private final float[] mineralRGB;
    private final float   crackStrength;
    private final float   wetSheen;

    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param primaryColor     Grundfarbe der sauberen Kruste
     * @param mineralColor     Farbe der Verf&auml;rbungen/Flecken
     * @param crackStrength    St&auml;rke der hexagonalen Risslinien (0–1)
     * @param wetSheen         St&auml;rke des N&auml;sseschimmers (0–1)
     * @param sunDirection     Sonnenrichtung (normiert)
     * @param cameraPos        Kameraposition f&uuml;r Specular/N&auml;sseschimmer
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe (f&auml;rbt auch den N&auml;sseschimmer)
     * @param ambientIntensity Ambient-St&auml;rke
     * @param ambientK         Phong Ambient-Koeffizient
     * @param diffuseK         Phong Diffuse-Koeffizient
     * @param specularK        Phong Specular-Koeffizient
     * @param shininess        Phong Glanzexponent
     */
    public SaltGroundShader(Color primaryColor, Color mineralColor,
                             float crackStrength, float wetSheen,
                             Vec3 sunDirection, Vec3 cameraPos, List<PointLight> lights,
                             Color ambientColor, float ambientIntensity,
                             float ambientK, float diffuseK, float specularK, float shininess) {
        this.primaryRGB       = rgb(primaryColor);
        this.mineralRGB       = rgb(mineralColor);
        this.crackStrength    = crackStrength;
        this.wetSheen         = wetSheen;
        this.sunDir           = sunDirection.normalize();
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;
        this.ambientK         = ambientK;
        this.diffuseK         = diffuseK;
        this.specularK        = specularK;
        this.shininess        = shininess;
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 N = worldNormal.normalize();
        Vec3 V = cameraPos.sub(worldPos).normalize();

        // ---- Grossfl&auml;chige Farbflecken ----
        float patch = 0.5f + 0.5f * (float) (Math.sin(worldPos.x * PATCH_FREQ)
                * Math.cos(worldPos.z * (PATCH_FREQ * 0.8))
                + Math.cos(worldPos.x * PATCH_FREQ * 0.4 - worldPos.z * PATCH_FREQ * 0.6));
        float patchBlend = SaltShader.clamp01(patch) * PATCH_AMOUNT;

        float[] col = new float[3];
        col[0] = lerp(primaryRGB[0], mineralRGB[0], patchBlend);
        col[1] = lerp(primaryRGB[1], mineralRGB[1], patchBlend);
        col[2] = lerp(primaryRGB[2], mineralRGB[2], patchBlend);

        // ---- Krustenrisse (dasselbe Zellraster wie die Formationen) ----
        if (crackStrength > 0.01f) {
            float crack = SaltShader.crackFactor(worldPos) * crackStrength;
            float keep = 1f - crack * CRACK_DARKEN;
            col[0] *= keep;
            col[1] *= keep;
            col[2] *= keep;
        }

        // ---- Phong-Beleuchtung ----
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = col[0] * ambientK * aR;
        float gOut = col[1] * ambientK * aG;
        float bOut = col[2] * ambientK * aB;

        for (int li = 0, ln = lights.size(); li < ln; li++) {
            PointLight light = lights.get(li);
            Vec3 L = light.position.sub(worldPos).normalize();
            float att = light.attenuationAt(worldPos);

            float lR = light.color.getRed()   / 255f * light.intensity * att;
            float lG = light.color.getGreen() / 255f * light.intensity * att;
            float lB = light.color.getBlue()  / 255f * light.intensity * att;

            float NdotL = Math.max(0f, N.dot(L));
            rOut += col[0] * diffuseK * NdotL * lR;
            gOut += col[1] * diffuseK * NdotL * lG;
            bOut += col[2] * diffuseK * NdotL * lB;

            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- N&auml;sseschimmer (additiv, Fresnel-artig — der Spiegel-Look) ----
        if (wetSheen > 0.01f) {
            float NdotV = SaltShader.clamp01(N.dot(V));
            float fresnel = (float) Math.pow(1f - NdotV, 4.0);
            float sheen = fresnel * wetSheen;
            rOut += (ambientColor.getRed()   / 255f) * sheen;
            gOut += (ambientColor.getGreen() / 255f) * sheen;
            bOut += (ambientColor.getBlue()  / 255f) * sheen;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static float[] rgb(Color c) {
        return new float[]{
                c.getRed()   / 255f,
                c.getGreen() / 255f,
                c.getBlue()  / 255f
        };
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static int clamp255(float v) {
        int i = (int)(v * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
