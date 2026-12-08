package com.dan.rayphong.volcano;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>VolcanoShader</b> — vulkanischer {@link Rasterizer.FragmentShader} mit
 * gl&uuml;hendem Kraterboden und Rissadern.
 *
 * <p>Zwei additive, lichtunabh&auml;ngige Gl&uuml;h-Terme (dasselbe Prinzip wie
 * {@link com.dan.rayphong.crystal.CrystalShader}):</p>
 * <ul>
 *   <li><b>Kraterboden</b> — erkannt &uuml;ber Normalenrichtung (fast senkrecht
 *       nach oben, {@code N.y &gt; 0.7}) <i>und</i> H&ouml;he (nahe der Kraterh&ouml;he) —
 *       so leuchtet nur die flache Kraterschale, nicht die Basiskappe am
 *       Fu&szlig;, obwohl beide technisch dieselbe Cap-Geometrie sind</li>
 *   <li><b>Rissadern</b> — d&uuml;nne, verzweigte Frakturlinien auf der Flanke,
 *       die zus&auml;tzlich zur Rissfarbe auch Licht ausstrahlen</li>
 * </ul>
 *
 * @author com.dan
 */
public final class VolcanoShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Ab dieser Steilheit der Cap-Fl&auml;che gilt sie als "flach" (Kraterboden-Kandidat). */
    private static final float FLAT_NORMAL_MIN = 0.70f;

    /** Rissader-Breite. */
    private static final float FISSURE_WIDTH = 0.035f;

    // ---------------------------------------------------------------- Felder

    private final VolcanoType type;
    private final float       baseY;
    private final float       formHeight;
    private final Vec3        cameraPos;
    private final List<PointLight> lights;
    private final Color       ambientColor;
    private final float       ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] rockRGB;
    private final float[] ashRGB;
    private final float[] lavaRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Formationstyp
     * @param baseY            Basis-Y-Position
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation (bis zum Kraterrand)
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public VolcanoShader(VolcanoType type, float baseY, float formHeight,
                          Vec3 cameraPos, List<PointLight> lights,
                          Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.rockRGB = rgb(type.rockColor);
        this.ashRGB  = rgb(type.ashColor);
        this.lavaRGB = rgb(type.lavaColor);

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

        // ---- Normierte H&ouml;he (0 = Basis, 1 = Kraterrand-H&ouml;he) ----
        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        // ---- Gestein/Asche-Blend (Asche lagert sich oben ab) ----
        float ashBlend = smoothstep(0.35f, 0.85f, normHeight) * (0.5f + 0.5f * patchyBlob(worldPos));
        float[] baseCol = new float[]{
                lerp(rockRGB[0], ashRGB[0], clamp01(ashBlend)),
                lerp(rockRGB[1], ashRGB[1], clamp01(ashBlend)),
                lerp(rockRGB[2], ashRGB[2], clamp01(ashBlend))
        };

        // ---- Rissadern (Farbe) ----
        float fissure = fissurePattern(worldPos);
        if (fissure > 0f) {
            baseCol[0] = lerp(baseCol[0], lavaRGB[0], fissure);
            baseCol[1] = lerp(baseCol[1], lavaRGB[1], fissure);
            baseCol[2] = lerp(baseCol[2], lavaRGB[2], fissure);
        }

        // ---- Phong-Beleuchtung ----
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

            float NdotL = Math.max(0f, N.dot(L));
            rOut += baseCol[0] * diffuseK * NdotL * lR;
            gOut += baseCol[1] * diffuseK * NdotL * lG;
            bOut += baseCol[2] * diffuseK * NdotL * lB;

            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- Rissadern (Eigenleuchten, additiv) ----
        if (fissure > 0f && type.fissureGlowStrength > 0.01f) {
            float glow = fissure * type.fissureGlowStrength;
            rOut += lavaRGB[0] * glow;
            gOut += lavaRGB[1] * glow;
            bOut += lavaRGB[2] * glow;
        }

        // ---- Kraterboden (Eigenleuchten, additiv) ----
        // Flache, nach oben zeigende Fl&auml;che (Cap-Geometrie) hoch oben in der
        // Formation — das ist entweder der Kraterboden oder (am Fu&szlig;) die
        // Sockelkappe. Nur oben soll leuchten, daher zus&auml;tzlich die H&ouml;henpr&uuml;fung.
        if (type.craterGlowStrength > 0.01f && N.y > FLAT_NORMAL_MIN && normHeight > 0.55f) {
            float flatness = smoothstep(FLAT_NORMAL_MIN, 0.95f, N.y);
            float glow = type.craterGlowStrength * flatness;
            rOut += lavaRGB[0] * glow * 1.4f;
            gOut += lavaRGB[1] * glow * 1.4f;
            bOut += lavaRGB[2] * glow * 1.4f;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Asche-Flecken

    private float patchyBlob(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 1.1f + p.z * 0.8f + p.y * 0.5f);
        float v2 = (float) Math.cos(p.x * 0.6f - p.z * 1.4f + p.y * 0.9f + 2.0f);
        float combined = v1 * 0.55f + v2 * 0.45f;
        return combined * 0.5f + 0.5f;
    }

    // ---------------------------------------------------------------- Rissadern

    private float fissurePattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 3.0f + p.z * 2.1f);
        float v2 = (float) Math.sin(p.x * 1.4f - p.z * 3.4f + p.y * 0.8f);
        float v3 = (float) Math.cos(p.x * 4.6f + p.z * 3.9f - p.y * 1.5f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, FISSURE_WIDTH, dist);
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
