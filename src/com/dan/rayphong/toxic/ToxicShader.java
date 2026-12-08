package com.dan.rayphong.toxic;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>ToxicShader</b> — {@link Rasterizer.FragmentShader} f&uuml;r Giftsumpf-Formationen.
 *
 * <p>Aufbau &auml;hnlich {@link com.dan.rayphong.swamp.SwampShader} (Basisfarbe +
 * klumpige Blob-Textur + Feuchtzone am Fu&szlig; + Phong), mit einer zus&auml;tzlichen
 * Schicht, die kein anderes RayPhong-Biom hat: einem <b>additiven, pulsierenden
 * Leuchten</b>. Der Gl&uuml;h-Term wird &uuml;ber ein Aderrisse-Muster ({@link
 * #veinPattern}, package-private, wiederverwendet von {@link ToxicGroundShader})
 * berechnet, mit {@code sin(time * pulseSpeed + Ortsphase)} pulsiert und
 * <em>nach</em> der normalen Phong-Summe addiert — die Formation leuchtet also
 * auch dort schwach nach, wo kein Licht hinf&auml;llt, statt nur heller reflektiert
 * zu werden.</p>
 *
 * @author com.dan
 */
public final class ToxicShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Felder

    private final ToxicType  type;
    private final float      baseY;
    private final float      formHeight;
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;
    private final float      time;

    private final float[] skinRGB;
    private final float[] glowRGB;
    private final float[] oozeRGB;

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
     * @param time             Laufende Animationszeit f&uuml;r das Pulsieren
     */
    public ToxicShader(ToxicType type, float baseY, float formHeight,
                        Vec3 cameraPos, List<PointLight> lights,
                        Color ambientColor, float ambientIntensity, float time) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;
        this.time             = time;

        this.skinRGB = rgb(type.skinColor);
        this.glowRGB = rgb(type.glowColor);
        this.oozeRGB = rgb(type.oozeColor);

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

        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        float[] baseCol = new float[]{ skinRGB[0], skinRGB[1], skinRGB[2] };

        // ---- Giftschleim am Fu&szlig; ----
        if (type.oozeFraction > 0.001f) {
            float oozeBlend = smoothstep(type.oozeFraction + 0.06f, type.oozeFraction - 0.06f, normHeight);
            baseCol[0] = lerp(baseCol[0], oozeRGB[0], oozeBlend);
            baseCol[1] = lerp(baseCol[1], oozeRGB[1], oozeBlend);
            baseCol[2] = lerp(baseCol[2], oozeRGB[2], oozeBlend);
        }

        // ---- Pusteln/Blasen (klumpig) ----
        if (type.pustuleCoverage > 0.01f) {
            float blob = pustuleBlob(worldPos);
            float amount = clamp01(blob - (1f - type.pustuleCoverage));
            baseCol[0] = lerp(baseCol[0], glowRGB[0] * 0.6f + skinRGB[0] * 0.4f, amount);
            baseCol[1] = lerp(baseCol[1], glowRGB[1] * 0.6f + skinRGB[1] * 0.4f, amount);
            baseCol[2] = lerp(baseCol[2], glowRGB[2] * 0.6f + skinRGB[2] * 0.4f, amount);
        }

        // ---- Phong-Beleuchtung ----
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * ambientK * aR;
        float gOut = baseCol[1] * ambientK * aG;
        float bOut = baseCol[2] * ambientK * aB;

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

            float NdotL = Math.max(0f, N.dot(L));
            rOut += baseCol[0] * diffuseK * NdotL * lR;
            gOut += baseCol[1] * diffuseK * NdotL * lG;
            bOut += baseCol[2] * diffuseK * NdotL * lB;

            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * wetBoost * (float) Math.pow(NdotH, shininess);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- Additives, pulsierendes Leuchten (Signature-Merkmal) ----
        if (type.glowIntensity > 0.01f) {
            float vein = veinPattern(worldPos);
            float phase = worldPos.x * 0.7f + worldPos.z * 0.9f + worldPos.y * 0.5f;
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * type.pulseSpeed + phase);
            float glow = vein * type.glowIntensity * (0.35f + 0.65f * pulse);

            rOut += glowRGB[0] * glow;
            gOut += glowRGB[1] * glow;
            bOut += glowRGB[2] * glow;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Pusteln

    private float pustuleBlob(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 1.4f + p.z * 1.0f + p.y * 0.5f);
        float v2 = (float) Math.cos(p.x * 0.8f - p.z * 1.7f + p.y * 1.2f + 2.3f);
        float v3 = (float) Math.sin(p.x * 2.3f + p.z * 1.9f - p.y * 0.7f + 4.6f);
        float combined = v1 * 0.4f + v2 * 0.35f + v3 * 0.25f;
        return combined * 0.5f + 0.5f;
    }

    // ---------------------------------------------------------------- Adernmuster (geteilt mit ToxicGroundShader)

    /**
     * Feine, unregelm&auml;&szlig;ige Risslinien — dienen als Maske f&uuml;r den
     * additiven Gl&uuml;h-Term. Package-private, damit {@link ToxicGroundShader}
     * dieselbe Funktion f&uuml;r die leuchtenden Blasen im Bodenschlamm verwendet.
     */
    static float veinPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.6f + p.z * 2.0f);
        float v2 = (float) Math.sin(p.x * 1.1f - p.z * 2.8f + p.y * 0.6f);
        float v3 = (float) Math.cos(p.x * 3.7f + p.z * 3.1f - p.y * 1.4f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, 0.06f, dist);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    static float[] rgb(Color c) {
        return new float[]{
                c.getRed()   / 255f,
                c.getGreen() / 255f,
                c.getBlue()  / 255f
        };
    }

    static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp01((x - edge0) / (edge1 - edge0 + 1e-6f));
        return t * t * (3f - 2f * t);
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    static int clamp255(float v) {
        int i = (int)(v * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
