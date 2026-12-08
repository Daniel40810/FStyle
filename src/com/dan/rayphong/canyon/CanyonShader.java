package com.dan.rayphong.canyon;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>CanyonShader</b> — geschichteter {@link Rasterizer.FragmentShader} f&uuml;r
 * Canyon-/Mesa-Formationen.
 *
 * <p>Der entscheidende Unterschied zu {@link com.dan.rayphong.ice.IceShader}
 * (radial-facettierter Kristallbruch) oder {@link com.dan.rayphong.snow.SnowShader}
 * (weicher H&ouml;hengradient): hier legt sich die Farbe in <em>horizontalen,
 * welt-Y-gebundenen B&auml;ndern</em> um die gesamte Formation — genau wie echte
 * Sedimentschichtung, unabh&auml;ngig von Rotation oder lokaler Neigung.</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Sediment-B&auml;nder</b> — alternierende Prim&auml;r-/Sekund&auml;rfarbe in
 *       {@link CanyonType#bandCount} Streifen &uuml;ber die Formationsh&ouml;he</li>
 *   <li><b>Caprock</b> — widerstandsf&auml;higere Deckschicht ganz oben</li>
 *   <li><b>Frakturlinien</b> — Bruchkanten zwischen Facetten in {@link CanyonType#crackColor}</li>
 *   <li><b>Desert Varnish</b> — dunkle, vertikale Erosionsschlieren auf steilen
 *       Fl&auml;chen, gesteuert von {@link CanyonType#varnishStrength}</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CanyonShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Rissbreite (Schwellenwert um die Null-Durchg&auml;nge des Fraktur-Feldes). */
    private static final float CRACK_WIDTH = 0.05f;

    /** Ab dieser Steilheit gilt eine Fl&auml;che als "Wand" (f&uuml;r Varnish). */
    private static final float WALL_SLOPE_MIN = 0.55f;

    // ---------------------------------------------------------------- Felder

    private final CanyonType type;
    private final float      baseY;
    private final float      formHeight;
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] primaryRGB;
    private final float[] secondaryRGB;
    private final float[] caprockRGB;
    private final float[] crackRGB;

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
    public CanyonShader(CanyonType type, float baseY, float formHeight,
                         Vec3 cameraPos, List<PointLight> lights,
                         Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.primaryRGB   = rgb(type.primaryColor);
        this.secondaryRGB = rgb(type.secondaryColor);
        this.caprockRGB   = rgb(type.caprockColor);
        this.crackRGB     = rgb(type.crackColor);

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

        // ---- Steilheit ----
        float slope = 1f - Math.max(0f, N.y);

        // ---- Normierte H&ouml;he (0 = Basis, 1 = Spitze) ----
        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        // ---- Sediment-B&auml;nder ----
        float[] baseCol = bandColor(worldPos, normHeight);

        // ---- Caprock ganz oben ----
        if (type.caprockFraction > 0.001f) {
            float capBlend = smoothstep(1f - type.caprockFraction - 0.04f,
                                        1f - type.caprockFraction + 0.04f, normHeight);
            baseCol[0] = lerp(baseCol[0], caprockRGB[0], capBlend);
            baseCol[1] = lerp(baseCol[1], caprockRGB[1], capBlend);
            baseCol[2] = lerp(baseCol[2], caprockRGB[2], capBlend);
        }

        // ---- Frakturlinien ----
        float crack = crackPattern(worldPos);
        baseCol[0] = lerp(baseCol[0], crackRGB[0], crack);
        baseCol[1] = lerp(baseCol[1], crackRGB[1], crack);
        baseCol[2] = lerp(baseCol[2], crackRGB[2], crack);

        // ---- Desert Varnish: dunkle Schlieren auf steilen Fl&auml;chen ----
        if (type.varnishStrength > 0.01f && slope > WALL_SLOPE_MIN) {
            float wallBlend = smoothstep(WALL_SLOPE_MIN, WALL_SLOPE_MIN + 0.25f, slope);
            float streak = varnishStreak(worldPos, normHeight);
            float v = streak * wallBlend * type.varnishStrength;
            baseCol[0] = lerp(baseCol[0], crackRGB[0], v);
            baseCol[1] = lerp(baseCol[1], crackRGB[1], v);
            baseCol[2] = lerp(baseCol[2], crackRGB[2], v);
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

            // Lambert
            float NdotL = Math.max(0f, N.dot(L));
            rOut += baseCol[0] * diffuseK * NdotL * lR;
            gOut += baseCol[1] * diffuseK * NdotL * lG;
            bOut += baseCol[2] * diffuseK * NdotL * lB;

            // Blinn-Phong Specular (mattes Gestein — nur schwacher Glanz)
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

    // ---------------------------------------------------------------- Sediment-B&auml;nder

    /**
     * Legt die Prim&auml;r-/Sekund&auml;rfarbe in horizontalen B&auml;ndern &uuml;ber
     * die Formation. Bandgrenzen sind leicht verrauscht, damit sie nicht wie
     * gedrechselt wirken.
     */
    private float[] bandColor(Vec3 pos, float normHeight) {
        float jitter = 0.03f * (float) Math.sin(pos.x * 2.3f + pos.z * 1.7f);
        float band = clamp01(normHeight + jitter) * type.bandCount;
        boolean primary = ((int) Math.floor(band)) % 2 == 0;

        // sanfte Kante innerhalb des Bandes, statt hartem Sprung
        float edge = band - (float) Math.floor(band);
        float blend = smoothstep(0.82f, 1.0f, edge);

        float[] a = primary ? primaryRGB   : secondaryRGB;
        float[] b = primary ? secondaryRGB : primaryRGB;

        return new float[]{
                lerp(a[0], b[0], blend),
                lerp(a[1], b[1], blend),
                lerp(a[2], b[2], blend)
        };
    }

    // ---------------------------------------------------------------- Frakturlinien

    private float crackPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.2f + p.z * 1.6f);
        float v2 = (float) Math.sin(p.x * 0.9f - p.z * 2.4f + p.y * 0.6f);
        float v3 = (float) Math.cos(p.x * 3.3f + p.z * 2.8f - p.y * 1.1f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, CRACK_WIDTH, dist);
    }

    // ---------------------------------------------------------------- Desert Varnish

    /**
     * Vertikale, unregelm&auml;&szlig;ig verteilte Schlieren — st&auml;rker nahe der
     * Krone (wo Regenwasser abflie&szlig;t), ausdünnend nach unten.
     */
    private float varnishStreak(Vec3 p, float normHeight) {
        float streakField = (float) Math.sin(p.x * 4.1f + p.z * 3.7f) * 0.5f
                + (float) Math.sin(p.x * 1.3f - p.z * 1.9f) * 0.5f;
        float streak = smoothstep(0.25f, 0.75f, streakField * 0.5f + 0.5f);
        float verticalFade = clamp01(0.3f + normHeight * 0.9f);
        return streak * verticalFade;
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
