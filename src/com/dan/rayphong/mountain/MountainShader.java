package com.dan.rayphong.mountain;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>MountainShader</b> — h&ouml;henzonenbasierter {@link Rasterizer.FragmentShader}
 * f&uuml;r Berge.
 *
 * <p>Bestimmt die Farbe jedes Pixels anhand seiner Welt-Y-Position relativ
 * zur Bergh&ouml;he (drei Zonen: Vegetation → Fels → Schnee) und der lokalen
 * Steilheit (steile Fl&auml;chen behalten Felsfarbe, auch &uuml;ber der Schneegrenze).
 * Dar&uuml;ber liegt Standard-Phong-Beleuchtung (Lambert-Diffus + Blinn-Phong-Specular).</p>
 *
 * <h3>Zonen-Modell</h3>
 * <pre>
 *   Gipfel ─── snowLine ─────── Schnee (wei&szlig;, wenn nicht zu steil)
 *            ─── treeLine ─────── Fels   (grau/braun)
 *   Basis  ───────────────────── Vegetation (gr&uuml;n)
 * </pre>
 *
 * <p>Die &Uuml;berg&auml;nge sind weiche Smoothstep-Mischungen, keine harten Kanten.
 * Die Steilheit wird &uuml;ber die Y-Komponente der Weltnormalen bestimmt:
 * {@code slope = 1 − normal.y} (0 = waagrecht, 1 = senkrecht).</p>
 *
 * @author com.dan
 */
public final class MountainShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Breite der Smoothstep-&Uuml;bergangszone (normierte H&ouml;he). */
    private static final float TRANSITION = 0.06f;

    // ---- Phong-Koeffizienten ----
    private static final float AMBIENT_K  = 0.18f;
    private static final float DIFFUSE_K  = 0.74f;
    private static final float SPECULAR_K = 0.06f;
    private static final float SHININESS  = 10f;

    // ---- Schnee-Specular (leicht gl&auml;nzend) ----
    private static final float SNOW_SPECULAR_K = 0.15f;
    private static final float SNOW_SHININESS  = 28f;

    // ---------------------------------------------------------------- Felder

    private final MountainType type;
    private final float        baseY;       // Welt-Y der Bergbasis
    private final float        peakY;       // Welt-Y des Gipfels
    private final Vec3         cameraPos;
    private final List<PointLight> lights;
    private final Color        ambientColor;
    private final float        ambientIntensity;

    // Vorberechnete Zonen-Farben als float[3]
    private final float[] vegRGB;
    private final float[] rockRGB;
    private final float[] snowRGB;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Bergtyp (liefert Farben, Zonengrenzen)
     * @param baseY            Welt-Y des Bergfu&szlig;es (typisch 0)
     * @param peakY            Welt-Y des Gipfels
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public MountainShader(MountainType type, float baseY, float peakY,
                          Vec3 cameraPos, List<PointLight> lights,
                          Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.peakY            = peakY;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.vegRGB  = rgb(type.vegetationColor);
        this.rockRGB = rgb(type.rockColor);
        this.snowRGB = rgb(type.snowColor);
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        // ---- Normierte H&ouml;he und Steilheit ----
        float heightRange = peakY - baseY;
        float normHeight  = (heightRange > 1e-4f)
                ? clamp01((worldPos.y - baseY) / heightRange)
                : 0f;
        float slope = 1f - Math.max(0f, worldNormal.y); // 0=waagrecht, 1=senkrecht

        // ---- Zonen-Farbe bestimmen ----
        float[] baseCol = zoneColor(normHeight, slope);

        // ---- Phong-Beleuchtung ----
        Vec3 N = worldNormal.normalize();
        Vec3 V = cameraPos.sub(worldPos).normalize();

        // Ist das ein Schneepixel? (f&uuml;r erh&ouml;hten Specular)
        boolean isSnow = normHeight > type.snowLine && slope < type.slopeThreshold;
        float specK  = isSnow ? SNOW_SPECULAR_K : SPECULAR_K;
        float shine  = isSnow ? SNOW_SHININESS  : SHININESS;

        // Ambient
        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = baseCol[0] * AMBIENT_K * aR;
        float gOut = baseCol[1] * AMBIENT_K * aG;
        float bOut = baseCol[2] * AMBIENT_K * aB;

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
            rOut += baseCol[0] * DIFFUSE_K * NdotL * lR;
            gOut += baseCol[1] * DIFFUSE_K * NdotL * lG;
            bOut += baseCol[2] * DIFFUSE_K * NdotL * lB;

            // Blinn-Phong Specular
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specK * (float) Math.pow(NdotH, shine);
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

    // ---------------------------------------------------------------- Zonen-Logik

    /**
     * Bestimmt die Basisfarbe aus drei Zonen mit Smoothstep-&Uuml;berg&auml;ngen.
     *
     * @param h    normierte H&ouml;he 0–1
     * @param slope Steilheit 0–1
     * @return RGB als float[3] in [0, 1]
     */
    private float[] zoneColor(float h, float slope) {
        // ---- Vegetation → Fels ----
        float treeBlend = smoothstep(type.treeLine - TRANSITION,
                                     type.treeLine + TRANSITION, h);
        float r = lerp(vegRGB[0],  rockRGB[0], treeBlend);
        float g = lerp(vegRGB[1],  rockRGB[1], treeBlend);
        float b = lerp(vegRGB[2],  rockRGB[2], treeBlend);

        // ---- Fels → Schnee ----
        float snowBlend = smoothstep(type.snowLine - TRANSITION,
                                     type.snowLine + TRANSITION, h);
        // Steile Fl&auml;chen behalten Felsfarbe
        float slopeReduce = smoothstep(type.slopeThreshold - 0.10f,
                                       type.slopeThreshold + 0.10f, slope);
        snowBlend *= (1f - slopeReduce);

        r = lerp(r, snowRGB[0], snowBlend);
        g = lerp(g, snowRGB[1], snowBlend);
        b = lerp(b, snowRGB[2], snowBlend);

        return new float[]{ r, g, b };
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
