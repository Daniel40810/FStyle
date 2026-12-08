package com.dan.rayphong.ruins;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>RuinShader</b> — {@link Rasterizer.FragmentShader} f&uuml;r Ruinenformationen.
 *
 * <p>Drei Materialschichten &uuml;ber dem nackten Stein, ganz &auml;hnlich dem
 * dreiteiligen Aufbau von {@link com.dan.rayphong.island.IslandShader}
 * (Fels/Erdreich/Gras), hier aber architektonisch gedeutet:</p>
 * <ul>
 *   <li><b>Fugen/Ritzen</b> — dunkle Linien wie {@link
 *       com.dan.rayphong.canyon.CanyonShader#shade}, hier Fugen und
 *       Bruchkanten statt Sedimentrisse</li>
 *   <li><b>Efeu</b> — klettert von der Basis nach oben bis {@link
 *       RuinType#vineCoverage}, mit unregelm&auml;&szlig;ig ausgefranster
 *       Oberkante (Rauschen statt harter Schwelle) und bevorzugt auf
 *       steileren Fl&auml;chen</li>
 *   <li><b>Moos</b> — fleckig, bevorzugt auf nahezu waagerechten Fl&auml;chen
 *       (Stufen, Kapitelle, umgest&uuml;rzte Quader liegen anders als sie
 *       gebaut wurden)</li>
 * </ul>
 *
 * @author com.dan
 */
public final class RuinShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    private static final float CRACK_WIDTH = 0.045f;

    /** Moos-Mikromuster-Frequenz. */
    private static final float MOSS_FREQ = 2.2f;

    /** Moos-Schwellenwert. */
    private static final float MOSS_THRESHOLD = 0.32f;

    /** Grund-Deckungsst&auml;rke des Mooses auf flachen Fl&auml;chen. */
    private static final float MOSS_AMOUNT = 0.55f;

    // ---------------------------------------------------------------- Felder

    private final RuinType   type;
    private final float      baseY;
    private final float      formHeight;
    private final Vec3       cameraPos;
    private final List<PointLight> lights;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    private final float[] stoneRGB;
    private final float[] shadowRGB;
    private final float[] vineRGB;
    private final float[] mossRGB;

    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Bauwerkstyp
     * @param baseY            Basis-Y-Position
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public RuinShader(RuinType type, float baseY, float formHeight,
                       Vec3 cameraPos, List<PointLight> lights,
                       Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.stoneRGB  = rgb(type.stoneColor);
        this.shadowRGB = rgb(type.shadowColor);
        this.vineRGB   = rgb(type.vineColor);
        this.mossRGB   = rgb(type.mossColor);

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

        float slopeFlat = clamp01(N.y);   // 1 = waagerecht nach oben, 0 = senkrecht/unten

        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        float[] col = new float[]{ stoneRGB[0], stoneRGB[1], stoneRGB[2] };

        // ---- Fugen/Ritzen ----
        float crack = crackPattern(worldPos);
        col[0] = lerp(col[0], shadowRGB[0], crack);
        col[1] = lerp(col[1], shadowRGB[1], crack);
        col[2] = lerp(col[2], shadowRGB[2], crack);

        // ---- Efeu — klettert von der Basis nach oben, ausgefranste Oberkante ----
        if (type.vineCoverage > 0.01f) {
            float edgeNoise = 0.5f + 0.5f * (float) Math.sin(
                    worldPos.x * 2.3f + worldPos.z * 1.7f + worldPos.y * 0.4f);
            float vineTop = clamp01(type.vineCoverage * (0.65f + 0.7f * edgeNoise));
            float vineBlend = 1f - smoothstep(vineTop - 0.10f, vineTop + 0.03f, normHeight);
            // Auf ganz flachen Fl&auml;chen (Stufen, Deckel) rankt kein Efeu, dort w&auml;chst Moos.
            vineBlend *= (1f - smoothstep(0.55f, 0.85f, slopeFlat));

            col[0] = lerp(col[0], vineRGB[0], vineBlend);
            col[1] = lerp(col[1], vineRGB[1], vineBlend);
            col[2] = lerp(col[2], vineRGB[2], vineBlend);
        }

        // ---- Moos — fleckig, bevorzugt waagerechte Fl&auml;chen ----
        float mossZone = smoothstep(0.55f, 0.85f, slopeFlat);
        if (mossZone > 0.01f) {
            float patch = mossPattern(worldPos);
            float mossBlend = patch * mossZone * MOSS_AMOUNT;
            col[0] = lerp(col[0], mossRGB[0], mossBlend);
            col[1] = lerp(col[1], mossRGB[1], mossBlend);
            col[2] = lerp(col[2], mossRGB[2], mossBlend);
        }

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

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Fugen/Ritzen

    private float crackPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.4f + p.z * 1.8f);
        float v2 = (float) Math.sin(p.x * 0.9f - p.z * 2.6f + p.y * 0.5f);
        float v3 = (float) Math.cos(p.x * 3.4f + p.z * 2.9f - p.y * 1.2f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, CRACK_WIDTH, dist);
    }

    // ---------------------------------------------------------------- Moosmuster

    private float mossPattern(Vec3 p) {
        float s1 = (float) Math.sin(p.x * MOSS_FREQ + p.y * MOSS_FREQ * 0.6f);
        float s2 = (float) Math.cos(p.z * MOSS_FREQ * 0.85f - p.y * MOSS_FREQ * 0.45f);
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
