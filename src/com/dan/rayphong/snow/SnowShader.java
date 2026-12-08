package com.dan.rayphong.snow;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>SnowShader</b> — eisbasierter {@link Rasterizer.FragmentShader}
 * f&uuml;r Schnee- und Eisformationen.
 *
 * <p>Arbeitet mit <em>H&ouml;hengradient</em> (Schnee oben, Eis in der Tiefe),
 * <em>Steilheit</em> (steile Stellen zeigen Fels), <em>Glitzer-Specular</em>
 * (Eiskristall-Funkeln) und <em>Frost-Muster</em> (Sine-Textur).</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Schnee/Eis-Zonen</b> — oben wei&szlig;er Schnee, unten blaues Eis,
 *       gesteuert durch {@link SnowType#iceFraction}</li>
 *   <li><b>Steilheits-Fels</b> — steile Fl&auml;chen zeigen Felsfarbe</li>
 *   <li><b>Glitzer</b> — Mikro-Specular-Muster simuliert Eiskristall-Funkeln,
 *       gesteuert durch {@link SnowType#sparkleStrength}</li>
 *   <li><b>Frost-Muster</b> — Sine-basierte Textur f&uuml;r Oberfl&auml;chendetail</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SnowShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Ab dieser Steilheit wird Fels sichtbar. */
    private static final float ROCK_SLOPE_MIN = 0.60f;

    /** Volle Felsfarbe ab dieser Steilheit. */
    private static final float ROCK_SLOPE_MAX = 0.80f;

    /** Frost-Muster-Intensit&auml;t. */
    private static final float FROST_INTENSITY = 0.08f;

    /** Glitzer-Mikromuster-Frequenz. */
    private static final float SPARKLE_FREQ = 42.0f;

    /** Glitzer-Schwellenwert (nur die hellsten Peaks gl&auml;nzen). */
    private static final float SPARKLE_THRESHOLD = 0.85f;

    // ---------------------------------------------------------------- Felder

    private final SnowType type;
    private final float    baseY;
    private final float    formHeight;
    private final Vec3     cameraPos;
    private final List<PointLight> lights;
    private final Color    ambientColor;
    private final float    ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] snowRGB;
    private final float[] iceRGB;
    private final float[] rockRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Schneetyp
     * @param baseY            Basis-Y-Position
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public SnowShader(SnowType type, float baseY, float formHeight,
                      Vec3 cameraPos, List<PointLight> lights,
                      Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.snowRGB = rgb(type.snowColor);
        this.iceRGB  = rgb(type.iceColor);
        this.rockRGB = rgb(type.rockColor);

        this.ambientK  = type.ambientK;
        this.diffuseK  = type.diffuseK;
        this.specularK = type.specularK;
        this.shininess = type.shininess;
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 N = worldNormal.normalize();

        // ---- Steilheit ----
        float slope = 1f - Math.max(0f, N.y);

        // ---- Normierte H&ouml;he (0 = Basis, 1 = Spitze) ----
        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        // ---- Schnee/Eis-Zonen-Farbe ----
        float[] baseCol = surfaceColor(normHeight, slope, worldPos);

        // ---- Frost-Muster ----
        float frost = frostPattern(worldPos);
        baseCol[0] += frost * FROST_INTENSITY;
        baseCol[1] += frost * FROST_INTENSITY * 1.1f;
        baseCol[2] += frost * FROST_INTENSITY * 1.3f;   // leicht bl&auml;ulich

        // ---- Phong-Beleuchtung ----
        Vec3 V = cameraPos.sub(worldPos).normalize();

        // Ambient
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * ambientK * aR;
        float gOut = baseCol[1] * ambientK * aG;
        float bOut = baseCol[2] * ambientK * aB;

        // Pro Licht: Diffus + Specular + Glitzer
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

            // Blinn-Phong Specular
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);

                // ---- Glitzer: Mikro-Specular-Peaks ----
                if (type.sparkleStrength > 0.01f && slope < 0.5f) {
                    float sparkle = sparklePattern(worldPos);
                    spec += sparkle * type.sparkleStrength * NdotL;
                }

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

    // ---------------------------------------------------------------- Fl&auml;chenfarbe

    /**
     * Bestimmt Basisfarbe: Schnee (oben) → Eis (unten), mit Fels auf steilen Fl&auml;chen.
     */
    private float[] surfaceColor(float normHeight, float slope, Vec3 pos) {
        // Schnee/Eis-Blend: oben Schnee, unten Eis
        // iceFraction bestimmt, wie hoch das Eis reicht
        float iceBlend = smoothstep(1f - type.iceFraction - 0.10f,
                                    1f - type.iceFraction + 0.10f,
                                    1f - normHeight);
        float r = lerp(snowRGB[0], iceRGB[0], iceBlend);
        float g = lerp(snowRGB[1], iceRGB[1], iceBlend);
        float b = lerp(snowRGB[2], iceRGB[2], iceBlend);

        // Fels auf steilen Fl&auml;chen
        float rockBlend = smoothstep(ROCK_SLOPE_MIN, ROCK_SLOPE_MAX, slope);
        r = lerp(r, rockRGB[0], rockBlend);
        g = lerp(g, rockRGB[1], rockBlend);
        b = lerp(b, rockRGB[2], rockBlend);

        return new float[]{ r, g, b };
    }

    // ---------------------------------------------------------------- Frost-Muster

    /**
     * Sine-basiertes Frost-Kristallmuster. Gibt ~0–1 zur&uuml;ck.
     */
    private float frostPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 3.2f + p.y * 1.8f + p.z * 2.4f);
        float v2 = (float) Math.cos(p.x * 1.6f - p.z * 3.6f + p.y * 0.9f);
        float v3 = (float) Math.sin(p.x * 5.1f + p.z * 4.3f);
        float combined = v1 * 0.4f + v2 * 0.35f + v3 * 0.25f;
        return smoothstep(0.3f, 0.7f, combined * 0.5f + 0.5f);
    }

    // ---------------------------------------------------------------- Glitzer

    /**
     * Mikro-Specular f&uuml;r Eiskristall-Funkeln. Gibt scharfe Peaks
     * an pseudo-zuf&auml;lligen Positionen zur&uuml;ck.
     */
    private float sparklePattern(Vec3 p) {
        // Hochfrequentes Sine-Feld als Pseudo-Zufall
        float s1 = (float) Math.sin(p.x * SPARKLE_FREQ + p.y * SPARKLE_FREQ * 1.3f);
        float s2 = (float) Math.sin(p.z * SPARKLE_FREQ * 0.9f - p.x * SPARKLE_FREQ * 0.7f);
        float s3 = (float) Math.cos(p.y * SPARKLE_FREQ * 1.1f + p.z * SPARKLE_FREQ * 1.5f);
        float combined = s1 * s2 * s3;
        // Nur die h&ouml;chsten Peaks: scharfer Schwellenwert
        return (combined > SPARKLE_THRESHOLD) ? (combined - SPARKLE_THRESHOLD) * 8.0f : 0f;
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
