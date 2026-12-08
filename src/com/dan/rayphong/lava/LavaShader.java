package com.dan.rayphong.lava;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>LavaShader</b> — glutbasierter {@link Rasterizer.FragmentShader}
 * f&uuml;r Lava- und Vulkanformationen.
 *
 * <p>Arbeitet mit <em>Krusten/Glut-Zonen</em> (erstarrte Oberfl&auml;che mit
 * gl&uuml;henden Rissen), <em>Steilheits-Fels</em> (steile Stellen zeigen Fels),
 * <em>Hitze-Emission</em> (selbstleuchtende Glutadern) und
 * <em>Obsidian-Specular</em> (glasiger Glanz).</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Glutrisse</b> — Sine-Crack-Muster offenbart hei&szlig;e Glut
 *       unter erstarrter Kruste, gesteuert durch {@link LavaType#crackDensity}</li>
 *   <li><b>Hitze-Emission</b> — selbstleuchtender Beitrag proportional zu
 *       {@link LavaType#heatIntensity}, unabh&auml;ngig von Lichtquellen</li>
 *   <li><b>Steilheits-Fels</b> — steile Fl&auml;chen zeigen Felsfarbe</li>
 *   <li><b>Glasiger Specular</b> — Obsidian-Typen haben hohe Shininess</li>
 * </ul>
 *
 * @author com.dan
 */
public final class LavaShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Ab dieser Steilheit wird Fels sichtbar. */
    private static final float ROCK_SLOPE_MIN = 0.55f;

    /** Volle Felsfarbe ab dieser Steilheit. */
    private static final float ROCK_SLOPE_MAX = 0.78f;

    /** Crack-Muster Hauptfrequenz. */
    private static final float CRACK_FREQ = 5.5f;

    /** Crack-Schwellenwert — &uuml;ber diesem Wert scheint Glut durch. */
    private static final float CRACK_THRESHOLD = 0.62f;

    /** Maximale Emission-Helligkeit. */
    private static final float MAX_EMISSION = 1.8f;

    // ---------------------------------------------------------------- Felder

    private final LavaType type;
    private final float    baseY;
    private final float    formHeight;
    private final Vec3     cameraPos;
    private final List<PointLight> lights;
    private final Color    ambientColor;
    private final float    ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] crustRGB;
    private final float[] glowRGB;
    private final float[] rockRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Lava-Typ
     * @param baseY            Basis-Y-Position
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public LavaShader(LavaType type, float baseY, float formHeight,
                      Vec3 cameraPos, List<PointLight> lights,
                      Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.crustRGB = rgb(type.crustColor);
        this.glowRGB  = rgb(type.glowColor);
        this.rockRGB  = rgb(type.rockColor);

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

        // ---- Basisfarbe: Kruste mit Fels auf steilen Fl&auml;chen ----
        float[] baseCol = surfaceColor(slope);

        // ---- Glutrisse ----
        float crackVal = crackPattern(worldPos);
        float glowBlend = crackVal * type.crackDensity;

        // Glut durch Risse: Mischung Kruste ↔ Glut
        baseCol[0] = lerp(baseCol[0], glowRGB[0], glowBlend);
        baseCol[1] = lerp(baseCol[1], glowRGB[1], glowBlend);
        baseCol[2] = lerp(baseCol[2], glowRGB[2], glowBlend);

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

        // ---- Hitze-Emission (selbstleuchtend, unabh&auml;ngig von Licht) ----
        float emission = glowBlend * type.heatIntensity * MAX_EMISSION;
        // H&ouml;henabh&auml;ngig: Basis gl&uuml;ht st&auml;rker als Spitze (k&uuml;hlt nach oben ab)
        float heatFalloff = 1f - normHeight * 0.5f;
        emission *= heatFalloff;

        rOut += glowRGB[0] * emission;
        gOut += glowRGB[1] * emission * 0.7f;   // Rot-Shift: Gr&uuml;n ged&auml;mpft
        bOut += glowRGB[2] * emission * 0.3f;   // Blau stark ged&auml;mpft

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Fl&auml;chenfarbe

    /**
     * Bestimmt Basisfarbe: Kruste, mit Fels auf steilen Fl&auml;chen.
     */
    private float[] surfaceColor(float slope) {
        float r = crustRGB[0];
        float g = crustRGB[1];
        float b = crustRGB[2];

        // Fels auf steilen Fl&auml;chen
        float rockBlend = smoothstep(ROCK_SLOPE_MIN, ROCK_SLOPE_MAX, slope);
        r = lerp(r, rockRGB[0], rockBlend);
        g = lerp(g, rockRGB[1], rockBlend);
        b = lerp(b, rockRGB[2], rockBlend);

        return new float[]{ r, g, b };
    }

    // ---------------------------------------------------------------- Glutriss-Muster

    /**
     * Sine-basiertes Rissmuster. Gibt 0–1 zur&uuml;ck, wo hohe Werte
     * gl&uuml;hende Risse anzeigen.
     */
    private float crackPattern(Vec3 p) {
        // Mehrere Sine-Felder erzeugen netzartige Risse
        float v1 = (float) Math.sin(p.x * CRACK_FREQ + p.z * CRACK_FREQ * 0.7f);
        float v2 = (float) Math.sin(p.z * CRACK_FREQ * 1.3f - p.x * CRACK_FREQ * 0.5f + 2.1f);
        float v3 = (float) Math.cos(p.x * CRACK_FREQ * 0.8f + p.z * CRACK_FREQ * 1.1f + 0.7f);
        float v4 = (float) Math.sin(p.y * CRACK_FREQ * 2.0f + p.x * 1.5f);

        // Kombination: schmale Peaks f&uuml;r Riss-Optik
        float combined = v1 * v2 + v3 * 0.3f + v4 * 0.15f;
        float norm = combined * 0.5f + 0.5f;

        // Nur &uuml;ber Schwellenwert → Glutrisse
        return (norm > CRACK_THRESHOLD)
                ? smoothstep(CRACK_THRESHOLD, 1f, norm)
                : 0f;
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
