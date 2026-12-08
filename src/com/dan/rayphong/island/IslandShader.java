package com.dan.rayphong.island;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>IslandShader</b> — {@link Rasterizer.FragmentShader} f&uuml;r schwebende
 * Inseln mit dreiteiligem Material (Gras, Erdreich, Fels) und einem
 * Moosakzent an Rissen und der beschatteten Unterseite.
 *
 * <p>Die Materialwahl h&auml;ngt von zwei Gr&ouml;&szlig;en ab: dem Tiefenanteil
 * unterhalb der Deckfl&auml;che ({@code depthT}, 0 = Plateau, 1 =
 * Wurzelspitze) und der Neigung der Fl&auml;che ({@code N.y}). Nur nahezu
 * waagerechte Fl&auml;chen nahe der Deckfl&auml;che werden Gras — steile
 * Felsw&auml;nde bleiben auch innerhalb der Erdreich-Zone kahl, genau wie am
 * echten Berg. Zus&auml;tzlich tr&auml;gt dieser Shader einen additiven,
 * schwachen &laquo;Himmelsr&uuml;ckwurf&raquo;-Term: Fl&auml;chen, die nach unten
 * zeigen, empfangen kein direktes Sonnenlicht, aber etwas von unten
 * reflektiertes Wolkenlicht — ohne diesen Trick s&auml;he die Unterseite
 * einer schwebenden Insel unnat&uuml;rlich schwarz aus.</p>
 *
 * @author com.dan
 */
public final class IslandShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Moos-Mikromuster-Frequenz. */
    private static final float MOSS_FREQ = 2.6f;

    /** Moos-Schwellenwert. */
    private static final float MOSS_THRESHOLD = 0.30f;

    // ---------------------------------------------------------------- Felder

    private final IslandType type;
    private final float      baseY;      // Welt-Y der Deckfl&auml;che (Plateau)
    private final float      formHeight;
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;
    private final Color      skyBounceColor;
    private final float      skyBounceStrength;

    // Vorberechnete Farben als float[3]
    private final float[] grassRGB;
    private final float[] dirtRGB;
    private final float[] rockRGB;
    private final float[] mossRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type              Formationstyp
     * @param baseY             Welt-Y der Deckfl&auml;che (Plateau-Oberkante)
     * @param formHeight        Tats&auml;chliche H&ouml;he des h&auml;ngenden K&ouml;rpers
     * @param cameraPos         Kameraposition f&uuml;r Specular
     * @param lights            Lichtquellen (typ. Sonne + k&uuml;hles F&uuml;lllicht)
     * @param ambientColor      Ambient-Farbe (Taghimmel)
     * @param ambientIntensity  Ambient-St&auml;rke
     * @param skyBounceColor    Farbe des von unten reflektierten Himmelslichts
     * @param skyBounceStrength St&auml;rke des Himmelsr&uuml;ckwurfs, 0 = aus
     */
    public IslandShader(IslandType type, float baseY, float formHeight,
                         Vec3 cameraPos, List<PointLight> lights,
                         Color ambientColor, float ambientIntensity,
                         Color skyBounceColor, float skyBounceStrength) {
        this.type              = type;
        this.baseY             = baseY;
        this.formHeight        = formHeight;
        this.cameraPos         = cameraPos;
        this.lights            = lights;
        this.ambientColor      = ambientColor;
        this.ambientIntensity  = ambientIntensity;
        this.skyBounceColor    = skyBounceColor;
        this.skyBounceStrength = skyBounceStrength;

        this.grassRGB = rgb(type.grassColor);
        this.dirtRGB  = rgb(type.dirtColor);
        this.rockRGB  = rgb(type.rockColor);
        this.mossRGB  = rgb(type.mossColor);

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

        // ---- Tiefenanteil unterhalb der Deckfl&auml;che (0 = Plateau, 1 = Wurzelspitze) ----
        float depthT = (formHeight > 0.01f)
                ? clamp01((baseY - worldPos.y) / formHeight)
                : 0f;

        // ---- Neigung: 1 = flach nach oben, 0/negativ = Wand oder Unterseite ----
        float slopeFlat = clamp01(N.y);

        // ---- Materialmischung ----
        float soilZone  = type.soilFraction * (0.30f + 0.70f * slopeFlat);
        float soilBlend = 1f - smoothstep(soilZone * 0.60f, Math.max(soilZone, 1e-4f), depthT);
        float grassAmt  = soilBlend * (0.25f + 0.75f * slopeFlat);

        float[] col = new float[]{ rockRGB[0], rockRGB[1], rockRGB[2] };
        col[0] = lerp(col[0], dirtRGB[0], soilBlend);
        col[1] = lerp(col[1], dirtRGB[1], soilBlend);
        col[2] = lerp(col[2], dirtRGB[2], soilBlend);
        col[0] = lerp(col[0], grassRGB[0], grassAmt);
        col[1] = lerp(col[1], grassRGB[1], grassAmt);
        col[2] = lerp(col[2], grassRGB[2], grassAmt);

        // ---- Moosakzent an Rissen der beschatteten Unterseite ----
        if (slopeFlat < 0.45f && depthT > soilZone * 0.5f) {
            float moss = mossPattern(worldPos);
            float mossWeight = moss * (1f - slopeFlat / 0.45f);
            col[0] = lerp(col[0], mossRGB[0], mossWeight);
            col[1] = lerp(col[1], mossRGB[1], mossWeight);
            col[2] = lerp(col[2], mossRGB[2], mossWeight);
        }

        // ---- Phong-Beleuchtung (Tageslicht) ----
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

        // ---- Himmelsr&uuml;ckwurf (additiv, nur auf nach unten gerichteten Fl&auml;chen) ----
        if (skyBounceStrength > 0.001f) {
            float underside = clamp01(-N.y);
            float bounce = skyBounceStrength * underside;
            rOut += (skyBounceColor.getRed()   / 255f) * bounce;
            gOut += (skyBounceColor.getGreen() / 255f) * bounce;
            bOut += (skyBounceColor.getBlue()  / 255f) * bounce;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Moosmuster

    /**
     * Weiche, fleckige Moosverteilung — bewusst niederfrequenter als das
     * Facettenglitzern der Kristallh&ouml;hle, weil Moos in Flecken statt in
     * scharfen Punkten wächst.
     */
    private float mossPattern(Vec3 p) {
        float s1 = (float) Math.sin(p.x * MOSS_FREQ + p.y * MOSS_FREQ * 0.7f);
        float s2 = (float) Math.cos(p.z * MOSS_FREQ * 0.9f - p.y * MOSS_FREQ * 0.5f);
        float combined = 0.5f + 0.5f * s1 * s2;
        return (combined > MOSS_THRESHOLD) ? (combined - MOSS_THRESHOLD) / (1f - MOSS_THRESHOLD) : 0f;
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
