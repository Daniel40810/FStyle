package com.dan.rayphong.desert;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>DesertShader</b> — sandbasierter {@link Rasterizer.FragmentShader}
 * f&uuml;r W&uuml;stend&uuml;nen.
 *
 * <p>Im Gegensatz zum {@link com.dan.rayphong.mountain.MountainShader} (H&ouml;henzonen)
 * arbeitet dieser Shader mit <em>Steilheit</em> (Sand vs. Fels),
 * <em>Lichtrichtung</em> (Sonnenseite warm, Schattenseite k&uuml;hl) und
 * <em>Wind-Rippel</em> (feines Sine-Muster auf der Sandoberfl&auml;che).</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Steilheits-Zonen</b> — flache Fl&auml;chen = Sand, steile = Fels</li>
 *   <li><b>Licht/Schatten-Farbe</b> — Sonnenseite bekommt {@link DesertType#sandColor},
 *       Schattenseite blended zu {@link DesertType#shadowColor}</li>
 *   <li><b>Wind-Rippel</b> — feines Sine-Wellenfeld, gesteuert
 *       durch {@link DesertType#windRippleStrength}</li>
 *   <li><b>H&ouml;hen-Aufhellung</b> — D&uuml;nenk&auml;mme (hohe Punkte) leicht heller</li>
 * </ul>
 *
 * @author com.dan
 */
public final class DesertShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Ab dieser Steilheit (0–1) wird Fels sichtbar. */
    private static final float ROCK_SLOPE_MIN = 0.55f;

    /** Volle Felsfarbe ab dieser Steilheit. */
    private static final float ROCK_SLOPE_MAX = 0.75f;

    /** Rippel-Frequenz (h&ouml;her = feinere Wellen). */
    private static final float RIPPLE_FREQ    = 8.0f;

    /** Rippel-Einfluss auf Farbmodulation. */
    private static final float RIPPLE_COLOR_AMOUNT = 0.06f;

    /** H&ouml;henaufhellung am D&uuml;nenkamm. */
    private static final float CREST_BRIGHTEN = 0.12f;

    // ---------------------------------------------------------------- Felder

    private final DesertType type;
    private final float      duneHeight;     // Tats&auml;chliche D&uuml;nenh&ouml;he
    private final float      baseY;          // Basis-Y
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] sandRGB;
    private final float[] shadowRGB;
    private final float[] rockRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // Sonnenrichtung (normiert, f&uuml;r Warm/Kalt-Seite)
    private final Vec3 sunDir;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             D&uuml;nentyp
     * @param baseY            Basis-Y-Position der D&uuml;ne
     * @param duneHeight       Tats&auml;chliche H&ouml;he (f&uuml;r H&ouml;hengradient)
     * @param sunDirection     Sonnenrichtung (normiert, von Fl&auml;che zur Sonne)
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public DesertShader(DesertType type, float baseY, float duneHeight,
                        Vec3 sunDirection,
                        Vec3 cameraPos, List<PointLight> lights,
                        Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.duneHeight       = duneHeight;
        this.sunDir           = sunDirection.normalize();
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.sandRGB   = rgb(type.sandColor);
        this.shadowRGB = rgb(type.shadowColor);
        this.rockRGB   = rgb(type.rockColor);

        this.ambientK  = type.ambientK;
        this.diffuseK  = type.diffuseK;
        this.specularK = type.specularK;
        this.shininess = type.shininess;
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 N = worldNormal.normalize();

        // ---- Steilheit: 0 = waagrecht, 1 = senkrecht ----
        float slope = 1f - Math.max(0f, N.y);

        // ---- Normierte H&ouml;he (0 = Basis, 1 = Kamm) ----
        float normHeight = (duneHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / duneHeight)
                : 0f;

        // ---- Sand-Basisfarbe (Sonnen- vs. Schattenseite) ----
        float sunFacing = clamp01(N.dot(sunDir) * 0.5f + 0.5f);
        float[] baseCol = new float[3];
        baseCol[0] = lerp(shadowRGB[0], sandRGB[0], sunFacing);
        baseCol[1] = lerp(shadowRGB[1], sandRGB[1], sunFacing);
        baseCol[2] = lerp(shadowRGB[2], sandRGB[2], sunFacing);

        // ---- Fels einblenden auf steilen Fl&auml;chen ----
        float rockBlend = smoothstep(ROCK_SLOPE_MIN, ROCK_SLOPE_MAX, slope);
        // Sand-Bedeckung reduziert Fels-Sichtbarkeit
        rockBlend *= (1f - type.sandCoverage);
        baseCol[0] = lerp(baseCol[0], rockRGB[0], rockBlend);
        baseCol[1] = lerp(baseCol[1], rockRGB[1], rockBlend);
        baseCol[2] = lerp(baseCol[2], rockRGB[2], rockBlend);

        // ---- Wind-Rippel ----
        if (type.windRippleStrength > 0.01f && rockBlend < 0.8f) {
            float ripple = windRipple(worldPos);
            float rippleInfluence = type.windRippleStrength * RIPPLE_COLOR_AMOUNT
                                    * (1f - rockBlend);
            baseCol[0] += ripple * rippleInfluence;
            baseCol[1] += ripple * rippleInfluence * 0.8f;
            baseCol[2] += ripple * rippleInfluence * 0.5f;
        }

        // ---- H&ouml;henaufhellung am D&uuml;nenkamm ----
        float crestFactor = smoothstep(0.6f, 1.0f, normHeight) * CREST_BRIGHTEN;
        baseCol[0] += crestFactor;
        baseCol[1] += crestFactor * 0.9f;
        baseCol[2] += crestFactor * 0.7f;

        // ---- Phong-Beleuchtung ----
        Vec3 V = cameraPos.sub(worldPos).normalize();

        // Ambient
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * ambientK * aR;
        float gOut = baseCol[1] * ambientK * aG;
        float bOut = baseCol[2] * ambientK * aB;

        // Pro Licht: Diffus + Specular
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

    // ---------------------------------------------------------------- Wind-Rippel

    /**
     * Sine-basiertes Rippelfeld — simuliert parallele Windwellen im Sand.
     * Gibt einen Wert ~−1 bis +1 zur&uuml;ck.
     */
    private float windRipple(Vec3 p) {
        // Haupt-Rippelrichtung (leicht diagonal)
        float r1 = (float) Math.sin(p.x * RIPPLE_FREQ + p.z * RIPPLE_FREQ * 0.3f);
        // Feinere &Uuml;berlagerung
        float r2 = (float) Math.sin(p.x * RIPPLE_FREQ * 2.1f - p.z * RIPPLE_FREQ * 0.7f) * 0.4f;
        // Moduliert mit Querwelle f&uuml;r nat&uuml;rliches Aussehen
        float mod = (float) Math.cos(p.z * RIPPLE_FREQ * 0.4f + p.x * 0.5f) * 0.3f + 0.7f;
        return (r1 + r2) * mod;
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
