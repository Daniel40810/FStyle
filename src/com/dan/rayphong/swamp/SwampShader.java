package com.dan.rayphong.swamp;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>SwampShader</b> — organischer {@link Rasterizer.FragmentShader} f&uuml;r
 * Sumpf-/Dschungelformationen.
 *
 * <p>Anders als {@link com.dan.rayphong.canyon.CanyonShader} (harte, welt-Y-
 * gebundene Sedimentb&auml;nder) oder {@link com.dan.rayphong.ice.IceShader}
 * (radial-facettierter Kristallbruch) &uuml;berlagert dieser Shader eine
 * <em>unregelm&auml;&szlig;ige, klumpige Moos-Textur</em> &uuml;ber die Rinde — Moos
 * w&auml;chst in Flecken, nicht in geometrischen Mustern.</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Moos-Flecken</b> — klumpige Blob-Textur, st&auml;rker in feuchter
 *       mittlerer H&ouml;he, gesteuert von {@link SwampType#mossCoverage}</li>
 *   <li><b>Schlamm-/Wasserlinie</b> — dunkler, matter Fu&szlig;bereich</li>
 *   <li><b>N&auml;sse-Glanz</b> — zus&auml;tzlicher Specular-Boost nahe der Basis,
 *       gesteuert von {@link SwampType#wetness}</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SwampShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Felder

    private final SwampType type;
    private final float     baseY;
    private final float     formHeight;
    private final Vec3      cameraPos;
    private final List<PointLight> lights;
    private final Color     ambientColor;
    private final float     ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] barkRGB;
    private final float[] mossRGB;
    private final float[] mudRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Formationstyp
     * @param baseY            Basis-Y-Position
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public SwampShader(SwampType type, float baseY, float formHeight,
                        Vec3 cameraPos, List<PointLight> lights,
                        Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.barkRGB = rgb(type.barkColor);
        this.mossRGB = rgb(type.mossColor);
        this.mudRGB  = rgb(type.mudColor);

        this.ambientK  = type.ambientK;
        this.diffuseK  = type.diffuseK;
        this.specularK = type.specularK;
        this.shininess = type.shininess;
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 N = worldNormal.normalize();
        Vec3 V = cameraPos.sub(worldPos).normalize();

        // ---- Normierte H&ouml;he (0 = Basis, 1 = Spitze) ----
        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        // ---- Rinden-Basisfarbe ----
        float[] baseCol = new float[]{ barkRGB[0], barkRGB[1], barkRGB[2] };

        // ---- Schlamm-/Wasserlinie am Fu&szlig; ----
        if (type.mudFraction > 0.001f) {
            float mudBlend = smoothstep(type.mudFraction + 0.06f, type.mudFraction - 0.06f, normHeight);
            baseCol[0] = lerp(baseCol[0], mudRGB[0], mudBlend);
            baseCol[1] = lerp(baseCol[1], mudRGB[1], mudBlend);
            baseCol[2] = lerp(baseCol[2], mudRGB[2], mudBlend);
        }

        // ---- Moos-Flecken (klumpig, st&auml;rker in feuchter mittlerer H&ouml;he) ----
        if (type.mossCoverage > 0.01f) {
            float moss = mossBlob(worldPos);
            float dampness = smoothstep(0.0f, 0.35f, normHeight) * (1f - smoothstep(0.55f, 0.95f, normHeight));
            float mossAmount = clamp01(moss - (1f - type.mossCoverage)) * (0.4f + 0.6f * dampness);
            baseCol[0] = lerp(baseCol[0], mossRGB[0], mossAmount);
            baseCol[1] = lerp(baseCol[1], mossRGB[1], mossAmount);
            baseCol[2] = lerp(baseCol[2], mossRGB[2], mossAmount);
        }

        // ---- Phong-Beleuchtung ----
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * ambientK * aR;
        float gOut = baseCol[1] * ambientK * aG;
        float bOut = baseCol[2] * ambientK * aB;

        // ---- N&auml;sse-Glanz nahe der Basis ----
        float wetBoost = 1f;
        if (type.wetness > 0.01f) {
            float wetZone = 1f - smoothstep(0.0f, 0.30f, normHeight);
            wetBoost = 1f + type.wetness * wetZone * 2.2f;
        }

        for (int li = 0, ln = lights.size(); li < ln; li++) {
            PointLight light = lights.get(li);
            Vec3 L = light.position.sub(worldPos).normalize();
            float att = light.attenuationAt(worldPos);

            float lR = light.color.getRed()   / 255f * light.intensity * att;
            float lG = light.color.getGreen() / 255f * light.intensity * att;
            float lB = light.color.getBlue()  / 255f * light.intensity * att;

            // Lambert
            float NdotL = Math.max(0f, N.dot(L));
            rOut += baseCol[0] * diffuseK * NdotL * lR;
            gOut += baseCol[1] * diffuseK * NdotL * lG;
            bOut += baseCol[2] * diffuseK * NdotL * lB;

            // Blinn-Phong Specular (nasse Rinde = st&auml;rkerer, engerer Glanz)
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * wetBoost * (float) Math.pow(NdotH, shininess);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Moos-Blobs

    /**
     * Klumpige, unregelm&auml;&szlig;ige Blob-Textur — kein periodisches Muster,
     * mehrere &uuml;berlagerte Sinusfelder unterschiedlicher Frequenz und Phase.
     */
    private float mossBlob(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 1.3f + p.z * 0.9f + p.y * 0.4f);
        float v2 = (float) Math.cos(p.x * 0.7f - p.z * 1.6f + p.y * 1.1f + 2.1f);
        float v3 = (float) Math.sin(p.x * 2.1f + p.z * 1.8f - p.y * 0.6f + 4.4f);
        float combined = v1 * 0.4f + v2 * 0.35f + v3 * 0.25f;
        return combined * 0.5f + 0.5f;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static float[] rgb(Color c) {
        return new float[]{
                c.getRed()   / 255f,
                c.getGreen() / 255f,
                c.getBlue()  / 255f
        };
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp01((x - edge0) / (edge1 - edge0 + 1e-6f));
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int clamp255(float v) {
        int i = (int)(v * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
