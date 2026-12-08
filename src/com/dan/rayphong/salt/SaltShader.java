package com.dan.rayphong.salt;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>SaltShader</b> — {@link Rasterizer.FragmentShader} f&uuml;r einzelne
 * Salzkrusten-Formationen (Tepees, Wülste, Kuppen, Blasen, Haufen).
 *
 * <p>Architektur eng an {@link com.dan.rayphong.desert.DesertShader}
 * angelehnt (Steilheits-Zonen, Sonnen-/Schattenseite, H&ouml;henaufhellung
 * am Gipfel), erg&auml;nzt um zwei Salzflächen-typische Effekte:</p>
 * <ul>
 *   <li><b>Krustenrisse</b> — ein pseudo-hexagonales Sechseckmuster
 *       (drei &uuml;berlagerte Sinuswellen bei 0°/60°/120°, keine externe
 *       Noise-Bibliothek n&ouml;tig) dunkelt die Fl&auml;che entlang schmaler
 *       Linien ab — die Bruchkanten der eingetrockneten Kruste.</li>
 *   <li><b>N&auml;sseschimmer</b> — ein additiver, blickwinkelabh&auml;ngiger
 *       Fresnel-Schimmer (stark bei streifendem Blick, schwach von oben)
 *       simuliert den d&uuml;nnen Wasserfilm frisch feuchter Kruste, ohne
 *       eine echte Spiegelung berechnen zu m&uuml;ssen.</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SaltShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Ab dieser Steilheit (0–1) wird Mineralgrund sichtbar. */
    private static final float MINERAL_SLOPE_MIN = 0.55f;

    /** Volle Mineralfarbe ab dieser Steilheit. */
    private static final float MINERAL_SLOPE_MAX = 0.78f;

    /** Zellgr&ouml;&szlig;e des Krustenriss-Musters (h&ouml;her = kleinere Zellen). */
    private static final float CRACK_SCALE = 0.55f;

    /** Untere/obere Schwelle, ab der die Risslinie sichtbar wird. */
    private static final float CRACK_EDGE_LOW  = 0.90f;
    private static final float CRACK_EDGE_HIGH = 0.985f;

    /** Maximale Abdunklung in der Risslinie. */
    private static final float CRACK_DARKEN = 0.55f;

    /** Gipfelaufhellung (frisch auskristallisiertes Salz). */
    private static final float CREST_BRIGHTEN = 0.10f;

    // ---------------------------------------------------------------- Felder

    private final SaltType   type;
    private final float      formHeight;
    private final float      baseY;
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;
    private final Vec3       sunDir;

    // Vorberechnete Farben als float[3]
    private final float[] primaryRGB;
    private final float[] shadowRGB;
    private final float[] mineralRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Formationstyp
     * @param baseY            Basis-Y-Position der Formation
     * @param formHeight       Tats&auml;chliche H&ouml;he (f&uuml;r Gipfelaufhellung)
     * @param sunDirection     Sonnenrichtung (normiert, von Fl&auml;che zur Sonne)
     * @param cameraPos        Kameraposition f&uuml;r Specular/N&auml;sseschimmer
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe (Himmelslicht, f&auml;rbt auch den N&auml;sseschimmer)
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public SaltShader(SaltType type, float baseY, float formHeight,
                       Vec3 sunDirection,
                       Vec3 cameraPos, List<PointLight> lights,
                       Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.sunDir           = sunDirection.normalize();
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.primaryRGB = rgb(type.primaryColor);
        this.shadowRGB  = rgb(type.shadowColor);
        this.mineralRGB = rgb(type.mineralColor);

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

        float slope = 1f - Math.max(0f, N.y);

        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        // ---- Kristallfarbe: Sonnen- vs. Schattenseite ----
        float sunFacing = clamp01(N.dot(sunDir) * 0.5f + 0.5f);
        float[] col = new float[3];
        col[0] = lerp(shadowRGB[0], primaryRGB[0], sunFacing);
        col[1] = lerp(shadowRGB[1], primaryRGB[1], sunFacing);
        col[2] = lerp(shadowRGB[2], primaryRGB[2], sunFacing);

        // ---- Mineralgrund auf steilen Fl&auml;chen ----
        float mineralBlend = smoothstep(MINERAL_SLOPE_MIN, MINERAL_SLOPE_MAX, slope);
        mineralBlend *= (1f - type.crustCoverage);
        col[0] = lerp(col[0], mineralRGB[0], mineralBlend);
        col[1] = lerp(col[1], mineralRGB[1], mineralBlend);
        col[2] = lerp(col[2], mineralRGB[2], mineralBlend);

        // ---- Krustenrisse ----
        if (type.crackStrength > 0.01f && mineralBlend < 0.85f) {
            float crack = crackFactor(worldPos) * type.crackStrength * (1f - mineralBlend);
            float keep = 1f - crack * CRACK_DARKEN;
            col[0] *= keep;
            col[1] *= keep;
            col[2] *= keep;
        }

        // ---- Gipfelaufhellung ----
        float crest = smoothstep(0.6f, 1.0f, normHeight) * CREST_BRIGHTEN;
        col[0] += crest;
        col[1] += crest;
        col[2] += crest * 0.95f;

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

        // ---- N&auml;sseschimmer (additiv, Fresnel-artig) ----
        if (type.wetSheen > 0.01f) {
            float NdotV = clamp01(N.dot(V));
            float fresnel = (float) Math.pow(1f - NdotV, 4.0);
            float sheen = fresnel * type.wetSheen;
            rOut += (ambientColor.getRed()   / 255f) * sheen;
            gOut += (ambientColor.getGreen() / 255f) * sheen;
            bOut += (ambientColor.getBlue()  / 255f) * sheen;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Krustenrisse

    /**
     * Pseudo-hexagonales Zellmuster aus drei bei 60&deg; versetzten Sinuswellen.
     * Der R&uuml;ckgabewert liegt nahe 1, wenn {@code p} nahe einer Zellgrenze
     * liegt — genau dort setzt {@link #shade} die Abdunklung ein.
     */
    static float crackFactor(Vec3 p) {
        float a = (float) Math.abs(Math.sin(p.x * CRACK_SCALE));
        float b = (float) Math.abs(Math.sin((p.x * 0.5f + p.z * 0.866f) * CRACK_SCALE));
        float c = (float) Math.abs(Math.sin((p.x * 0.5f - p.z * 0.866f) * CRACK_SCALE));
        float cell = Math.max(a, Math.max(b, c));
        return smoothstep(CRACK_EDGE_LOW, CRACK_EDGE_HIGH, cell);
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static float[] rgb(Color c) {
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

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int clamp255(float v) {
        int i = (int)(v * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
