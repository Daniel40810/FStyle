package com.dan.rayphong.fjord;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>FjordShader</b> — geschichteter {@link Rasterizer.FragmentShader} f&uuml;r
 * Fjord-/Kliffformationen.
 *
 * <p>Architektur eng an {@link com.dan.rayphong.canyon.CanyonShader} angelehnt
 * (horizontale, welt-Y-gebundene Gesteinsb&auml;nder, Frakturlinien), mit drei
 * fjordtypischen Erg&auml;nzungen:</p>
 * <ul>
 *   <li><b>Krone</b> — statt Caprock eine H&ouml;henzone in {@link FjordType#crownColor}
 *       (Gras, Moos oder Schnee, je nach Typ)</li>
 *   <li><b>Schlieren</b> — vertikale Streifen in {@link FjordType#streakColor}; bei
 *       den meisten Typen dunkle Nässeschlieren, bei {@code WATERFALL_BLUFF}
 *       ein einzelner breiter, heller Wasserfall-Streifen</li>
 *   <li><b>Wasserlinien-Sheen</b> — additiver Fresnel-Schimmer, aber anders als
 *       beim {@code SaltShader} nicht winkel-, sondern <em>h&ouml;hengebunden</em>:
 *       nur die untersten Meter nahe der Wasserlinie sind nass genug, um zu
 *       schimmern.</li>
 * </ul>
 *
 * @author com.dan
 */
public final class FjordShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Rissbreite (Schwellenwert um die Null-Durchg&auml;nge des Fraktur-Feldes). */
    private static final float CRACK_WIDTH = 0.045f;

    /** H&ouml;henanteil oberhalb der Basis, bis zu dem der Wasserlinien-Sheen reicht. */
    private static final float WATERLINE_ZONE = 0.10f;

    // ---------------------------------------------------------------- Felder

    private final FjordType  type;
    private final float      baseY;
    private final float      formHeight;
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] rockPrimaryRGB;
    private final float[] rockSecondaryRGB;
    private final float[] crownRGB;
    private final float[] crackRGB;
    private final float[] streakRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Formationstyp
     * @param baseY            Basis-Y-Position (Wasserlinie)
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe (typ. k&uuml;hles, bedecktes Nordlicht)
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public FjordShader(FjordType type, float baseY, float formHeight,
                        Vec3 cameraPos, List<PointLight> lights,
                        Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.rockPrimaryRGB   = rgb(type.rockPrimaryColor);
        this.rockSecondaryRGB = rgb(type.rockSecondaryColor);
        this.crownRGB         = rgb(type.crownColor);
        this.crackRGB         = rgb(type.crackColor);
        this.streakRGB        = rgb(type.streakColor);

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

        // ---- Gesteinsb&auml;nder ----
        float[] baseCol = bandColor(worldPos, normHeight);

        // ---- Krone (Gras/Moos/Schnee) ganz oben ----
        if (type.crownFraction > 0.001f) {
            float crownBlend = smoothstep(1f - type.crownFraction - 0.04f,
                                          1f - type.crownFraction + 0.04f, normHeight);
            // Auf sehr steilen W&auml;nden kann selbst am Kronenrand nichts wachsen.
            crownBlend *= (1f - smoothstep(0.75f, 0.95f, slope));
            baseCol[0] = lerp(baseCol[0], crownRGB[0], crownBlend);
            baseCol[1] = lerp(baseCol[1], crownRGB[1], crownBlend);
            baseCol[2] = lerp(baseCol[2], crownRGB[2], crownBlend);
        }

        // ---- Frakturlinien ----
        float crack = crackPattern(worldPos);
        baseCol[0] = lerp(baseCol[0], crackRGB[0], crack);
        baseCol[1] = lerp(baseCol[1], crackRGB[1], crack);
        baseCol[2] = lerp(baseCol[2], crackRGB[2], crack);

        // ---- Vertikale Schlieren (Nässe oder Wasserfall) ----
        if (type.streakStrength > 0.01f && slope > 0.35f) {
            float wallBlend = smoothstep(0.35f, 0.60f, slope);
            float streak = streakPattern(worldPos);
            float v = streak * wallBlend * type.streakStrength;
            baseCol[0] = lerp(baseCol[0], streakRGB[0], v);
            baseCol[1] = lerp(baseCol[1], streakRGB[1], v);
            baseCol[2] = lerp(baseCol[2], streakRGB[2], v);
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

        // ---- Wasserlinien-Sheen (additiv, h&ouml;hengebunden statt winkelgebunden) ----
        if (type.wetSheen > 0.01f) {
            float waterlineFade = 1f - smoothstep(0f, WATERLINE_ZONE, normHeight);
            if (waterlineFade > 0.001f) {
                float NdotV = clamp01(N.dot(V));
                float fresnel = (float) Math.pow(1f - NdotV, 3.0);
                float sheen = fresnel * type.wetSheen * waterlineFade;
                rOut += (ambientColor.getRed()   / 255f) * sheen;
                gOut += (ambientColor.getGreen() / 255f) * sheen;
                bOut += (ambientColor.getBlue()  / 255f) * sheen;
            }
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Gesteinsb&auml;nder

    private float[] bandColor(Vec3 pos, float normHeight) {
        float jitter = 0.03f * (float) Math.sin(pos.x * 2.1f + pos.z * 1.9f);
        float band = clamp01(normHeight + jitter) * type.bandCount;
        boolean primary = ((int) Math.floor(band)) % 2 == 0;

        float edge = band - (float) Math.floor(band);
        float blend = smoothstep(0.82f, 1.0f, edge);

        float[] a = primary ? rockPrimaryRGB   : rockSecondaryRGB;
        float[] b = primary ? rockSecondaryRGB : rockPrimaryRGB;

        return new float[]{
                lerp(a[0], b[0], blend),
                lerp(a[1], b[1], blend),
                lerp(a[2], b[2], blend)
        };
    }

    // ---------------------------------------------------------------- Frakturlinien

    private float crackPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.0f + p.z * 1.5f);
        float v2 = (float) Math.sin(p.x * 0.8f - p.z * 2.2f + p.y * 0.55f);
        float v3 = (float) Math.cos(p.x * 3.1f + p.z * 2.6f - p.y * 1.0f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, CRACK_WIDTH, dist);
    }

    // ---------------------------------------------------------------- Schlieren

    /**
     * F&uuml;r die meisten Typen ein unregelm&auml;&szlig;iges Feld d&uuml;nner Schlieren
     * (N&auml;sse). Bei {@code WATERFALL_BLUFF} ({@link FjordType#streakStrength}
     * hoch, {@link FjordType#streakColor} wei&szlig;) wirkt derselbe Mechanismus
     * durch die hohe Schwelle wie ein einzelner, breiter Wasserfall-Streifen,
     * weil dann nur noch ein schmales Band um {@code theta &asymp; 0} den
     * Schwellenwert &uuml;berschreitet.
     */
    private float streakPattern(Vec3 p) {
        float streakField = (float) Math.sin(p.x * 3.4f + p.z * 0.6f) * 0.5f
                + (float) Math.sin(p.x * 1.1f - p.z * 0.3f) * 0.5f;
        float threshold = 1f - clamp01(type.streakStrength);
        return smoothstep(threshold, 1f, streakField * 0.5f + 0.5f);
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
