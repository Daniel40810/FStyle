package com.dan.rayphong.moor;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>MoorShader</b> — organischer {@link Rasterizer.FragmentShader} f&uuml;r
 * Moorformationen.
 *
 * <p>Struktur identisch zu {@link com.dan.rayphong.swamp.SwampShader}
 * (Basisfarbe + klumpige Blob-Textur + Wasserlinie am Fu&szlig; + N&auml;sse-Glanz +
 * Phong), mit zwei Unterschieden, die die Moor- von der Dschungelstimmung
 * abheben:</p>
 * <ul>
 *   <li><b>Torfriss-Textur</b> statt weicher Schlammlinie — dieselbe
 *       Riss-Technik wie {@link com.dan.rayphong.canyon.CanyonShader}, hier
 *       als Fu&szlig;zone statt als Sedimentb&auml;nder, weil trockengefallener
 *       Torf am Rand von Moortümpeln sichtbar aufrei&szlig;t.</li>
 *   <li><b>Reif-/Taurand</b> nahe der Spitze — ein sanftes, additionsfreies
 *       Aufhellen/Entsättigen der Farbe ganz oben, das Swamp nicht hat: im
 *       k&uuml;hlen, offenen Moor liegt morgens Tau/Reif l&auml;nger als im
 *       geschlossenen Blattdach des Sumpfes.</li>
 * </ul>
 *
 * @author com.dan
 */
public final class MoorShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    private static final float CRACK_WIDTH = 0.05f;

    // ---------------------------------------------------------------- Felder

    private final MoorType type;
    private final float    baseY;
    private final float    formHeight;
    private final Vec3     cameraPos;
    private final List<PointLight> lights;
    private final Color    ambientColor;
    private final float    ambientIntensity;

    private final float[] peatRGB;
    private final float[] heatherRGB;
    private final float[] waterRGB;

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
    public MoorShader(MoorType type, float baseY, float formHeight,
                       Vec3 cameraPos, List<PointLight> lights,
                       Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.peatRGB    = rgb(type.peatColor);
        this.heatherRGB = rgb(type.heatherColor);
        this.waterRGB   = rgb(type.waterColor);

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

        float[] col = new float[]{ peatRGB[0], peatRGB[1], peatRGB[2] };

        // ---- Torfriss-Textur am Fu&szlig; (statt weicher Schlammlinie) ----
        if (type.waterFraction > 0.001f) {
            float waterZone = smoothstep(type.waterFraction + 0.06f, type.waterFraction - 0.06f, normHeight);
            float crack     = crackPattern(worldPos);
            float waterBlend = Math.max(waterZone, waterZone * crack * 1.3f);
            waterBlend = clamp01(waterBlend);
            col[0] = lerp(col[0], waterRGB[0], waterBlend);
            col[1] = lerp(col[1], waterRGB[1], waterBlend);
            col[2] = lerp(col[2], waterRGB[2], waterBlend);
        }

        // ---- Heide-/Wollgras-Flecken (klumpig) ----
        if (type.heatherCoverage > 0.01f) {
            float blob = heatherBlob(worldPos);
            float dampness = smoothstep(0.05f, 0.40f, normHeight) * (1f - smoothstep(0.60f, 0.98f, normHeight));
            float amount = clamp01(blob - (1f - type.heatherCoverage)) * (0.4f + 0.6f * dampness);
            col[0] = lerp(col[0], heatherRGB[0], amount);
            col[1] = lerp(col[1], heatherRGB[1], amount);
            col[2] = lerp(col[2], heatherRGB[2], amount);
        }

        // ---- Reif-/Taurand nahe der Spitze — leichtes Aufhellen/Entsättigen ----
        float frostZone = smoothstep(0.80f, 1.0f, normHeight);
        if (frostZone > 0.001f) {
            float gray = (col[0] + col[1] + col[2]) / 3f;
            float frostAmt = frostZone * 0.35f;
            col[0] = lerp(col[0], lerp(gray, 1f, 0.5f), frostAmt);
            col[1] = lerp(col[1], lerp(gray, 1f, 0.5f), frostAmt);
            col[2] = lerp(col[2], lerp(gray, 1f, 0.5f), frostAmt);
        }

        // ---- Phong-Beleuchtung ----
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = col[0] * ambientK * aR;
        float gOut = col[1] * ambientK * aG;
        float bOut = col[2] * ambientK * aB;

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
            rOut += col[0] * diffuseK * NdotL * lR;
            gOut += col[1] * diffuseK * NdotL * lG;
            bOut += col[2] * diffuseK * NdotL * lB;

            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * wetBoost * (float) Math.pow(NdotH, shininess);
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

    // ---------------------------------------------------------------- Torfriss

    private float crackPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.6f + p.z * 2.0f);
        float v2 = (float) Math.sin(p.x * 1.0f - p.z * 2.7f + p.y * 0.6f);
        float v3 = (float) Math.cos(p.x * 3.5f + p.z * 3.0f - p.y * 1.3f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, CRACK_WIDTH, dist);
    }

    // ---------------------------------------------------------------- Heide-Blobs

    private float heatherBlob(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 1.3f + p.z * 0.9f + p.y * 0.4f);
        float v2 = (float) Math.cos(p.x * 0.7f - p.z * 1.6f + p.y * 1.1f + 2.1f);
        float v3 = (float) Math.sin(p.x * 2.1f + p.z * 1.8f - p.y * 0.6f + 4.4f);
        float combined = v1 * 0.4f + v2 * 0.35f + v3 * 0.25f;
        return combined * 0.5f + 0.5f;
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
