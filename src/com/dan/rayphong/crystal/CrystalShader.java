package com.dan.rayphong.crystal;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>CrystalShader</b> — selbstleuchtender {@link Rasterizer.FragmentShader} f&uuml;r
 * H&ouml;hlenkristalle.
 *
 * <p>Der entscheidende Unterschied zu {@link com.dan.rayphong.ice.IceShader}:
 * eine H&ouml;hle hat kein Sonnenlicht. Damit die Kristalle in der Dunkelheit
 * &uuml;berhaupt sichtbar sind, tr&auml;gt dieser Shader einen rein <b>additiven</b>
 * Gl&uuml;h-Term auf — unabh&auml;ngig von Lichtquellen und Normalenrichtung,
 * st&auml;rker zur Spitze hin ({@link CrystalType#glowStrength}). Das ist derselbe
 * Grundgedanke wie {@link com.dan.rayphong.PhongMaterial#emissionColor}, nur
 * direkt im Shader verankert, weil die St&auml;rke hier von der H&ouml;he abh&auml;ngt.</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Gesteinsfu&szlig;</b> — dunkler, unbewachsener H&ouml;hlenfels am Sockel</li>
 *   <li><b>Facettenglanz</b> — helle, klare Reflexionen in {@link CrystalType#facetColor}</li>
 *   <li><b>Eigenleuchten</b> — additives Gl&uuml;hen der Spitzen in {@link CrystalType#glowColor}</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CrystalShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Facettenglanz-Mikromuster-Frequenz. */
    private static final float GLINT_FREQ = 38.0f;

    /** Facettenglanz-Schwellenwert. */
    private static final float GLINT_THRESHOLD = 0.80f;

    // ---------------------------------------------------------------- Felder

    private final CrystalType type;
    private final float       baseY;
    private final float       formHeight;
    private final Vec3        cameraPos;
    private final List<PointLight> lights;
    private final Color       ambientColor;
    private final float       ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] primaryRGB;
    private final float[] facetRGB;
    private final float[] glowRGB;
    private final float[] rockRGB;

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
     * @param lights           Lichtquellen (z. B. Fackeln, sp&auml;rlich in der H&ouml;hle)
     * @param ambientColor     Ambient-Farbe (in der H&ouml;hle typ. fast schwarz)
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public CrystalShader(CrystalType type, float baseY, float formHeight,
                          Vec3 cameraPos, List<PointLight> lights,
                          Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.primaryRGB = rgb(type.primaryColor);
        this.facetRGB   = rgb(type.facetColor);
        this.glowRGB    = rgb(type.glowColor);
        this.rockRGB    = rgb(type.rockColor);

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

        float[] baseCol = new float[]{ primaryRGB[0], primaryRGB[1], primaryRGB[2] };

        // ---- Gesteinsfu&szlig; ----
        if (type.rockFraction > 0.001f) {
            float rockBlend = smoothstep(type.rockFraction + 0.05f,
                                         type.rockFraction - 0.05f, normHeight);
            baseCol[0] = lerp(baseCol[0], rockRGB[0], rockBlend);
            baseCol[1] = lerp(baseCol[1], rockRGB[1], rockBlend);
            baseCol[2] = lerp(baseCol[2], rockRGB[2], rockBlend);
        }

        // ---- Phong-Beleuchtung (spärliches H&ouml;hlenlicht) ----
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * ambientK * aR;
        float gOut = baseCol[1] * ambientK * aG;
        float bOut = baseCol[2] * ambientK * aB;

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

            // Blinn-Phong Specular + Facettenglanz
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);

                float glint = glintPattern(worldPos);
                if (glint > 0f) {
                    rOut += glint * facetRGB[0] * NdotL * lR * 1.5f;
                    gOut += glint * facetRGB[1] * NdotL * lG * 1.5f;
                    bOut += glint * facetRGB[2] * NdotL * lB * 1.5f;
                }

                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- Eigenleuchten (additiv, unabh&auml;ngig von Lichtquellen) ----
        if (type.glowStrength > 0.01f) {
            float glowZone = smoothstep(type.rockFraction, 1f, normHeight);
            float glow = type.glowStrength * glowZone;
            rOut += glowRGB[0] * glow;
            gOut += glowRGB[1] * glow;
            bOut += glowRGB[2] * glow;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Facettenglanz

    /**
     * Scharfe Mikro-Glanzpunkte auf Facettenkanten — simuliert das
     * charakteristische Funkeln von Kristallfl&auml;chen im Fackellicht.
     */
    private float glintPattern(Vec3 p) {
        float s1 = (float) Math.sin(p.x * GLINT_FREQ + p.y * GLINT_FREQ * 1.2f);
        float s2 = (float) Math.sin(p.z * GLINT_FREQ * 0.85f - p.x * GLINT_FREQ * 0.65f);
        float s3 = (float) Math.cos(p.y * GLINT_FREQ * 1.15f + p.z * GLINT_FREQ * 1.4f);
        float combined = s1 * s2 * s3;
        return (combined > GLINT_THRESHOLD) ? (combined - GLINT_THRESHOLD) * 6.0f : 0f;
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
