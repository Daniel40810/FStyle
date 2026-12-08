package com.dan.rayphong.coral;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>CoralShader</b> — lebendes-Gewebe-{@link Rasterizer.FragmentShader} f&uuml;r
 * Korallenformationen.
 *
 * <p>Anders als {@link com.dan.rayphong.swamp.SwampShader} (gro&szlig;e, klumpige
 * Moos-Flecken) traegt dieser Shader eine <em>feine Punkt-Textur</em> auf
 * (Polypen-Stipple), dazu eine leuchtende Spitzenfarbe an den Wachstumsenden
 * und einen Fresnel-artigen Randglanz f&uuml;r d&uuml;nnes, halbtransparentes
 * Gewebe — analog zu {@link com.dan.rayphong.ice.IceShader#shade}, aber in
 * Korallenfarben statt Eisblau.</p>
 *
 * <h3>Besonderheiten</h3>
 * <ul>
 *   <li><b>Riffgestein-Basis</b> — dunkler, unbewachsener Fu&szlig;bereich</li>
 *   <li><b>Polypen-Stipple</b> — feine, scharfe Punkttextur in {@link CoralType#speckleColor}</li>
 *   <li><b>Spitzenglühen</b> — leuchtende {@link CoralType#tipColor} an Wachstumsenden</li>
 *   <li><b>Randglanz</b> — Pseudo-Transluzenz d&uuml;nnen Gewebes, gesteuert von
 *       {@link CoralType#translucency}</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CoralShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Stipple-Mikromuster-Frequenz. */
    private static final float STIPPLE_FREQ = 30.0f;

    /** Stipple-Schwellenwert (Anteil der Fl&auml;che, der als Punkt erscheint). */
    private static final float STIPPLE_THRESHOLD = 0.72f;

    // ---------------------------------------------------------------- Felder

    private final CoralType type;
    private final float     baseY;
    private final float     formHeight;
    private final Vec3      cameraPos;
    private final List<PointLight> lights;
    private final Color     ambientColor;
    private final float     ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] primaryRGB;
    private final float[] tipRGB;
    private final float[] speckleRGB;
    private final float[] baseRockRGB;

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
     * @param cameraPos        Kameraposition f&uuml;r Specular/Randglanz
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public CoralShader(CoralType type, float baseY, float formHeight,
                        Vec3 cameraPos, List<PointLight> lights,
                        Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.primaryRGB  = rgb(type.primaryColor);
        this.tipRGB      = rgb(type.tipColor);
        this.speckleRGB  = rgb(type.speckleColor);
        this.baseRockRGB = rgb(type.baseRockColor);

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

        // ---- Normierte H&ouml;he (0 = Basis, 1 = Spitze) ----
        float normHeight = (formHeight > 0.01f)
                ? clamp01((worldPos.y - baseY) / formHeight)
                : 0f;

        float[] baseCol = new float[]{ primaryRGB[0], primaryRGB[1], primaryRGB[2] };

        // ---- Riffgestein-Basis am Fu&szlig; ----
        if (type.baseRockFraction > 0.001f) {
            float rockBlend = smoothstep(type.baseRockFraction + 0.05f,
                                         type.baseRockFraction - 0.05f, normHeight);
            baseCol[0] = lerp(baseCol[0], baseRockRGB[0], rockBlend);
            baseCol[1] = lerp(baseCol[1], baseRockRGB[1], rockBlend);
            baseCol[2] = lerp(baseCol[2], baseRockRGB[2], rockBlend);
        }

        // ---- Polypen-Stipple ----
        float stipple = stipplePattern(worldPos);
        baseCol[0] = lerp(baseCol[0], speckleRGB[0], stipple);
        baseCol[1] = lerp(baseCol[1], speckleRGB[1], stipple);
        baseCol[2] = lerp(baseCol[2], speckleRGB[2], stipple);

        // ---- Leuchtende Spitzen ----
        if (type.tipGlowFraction > 0.001f) {
            float tipBlend = smoothstep(1f - type.tipGlowFraction - 0.06f,
                                        1f - type.tipGlowFraction + 0.06f, normHeight);
            baseCol[0] = lerp(baseCol[0], tipRGB[0], tipBlend);
            baseCol[1] = lerp(baseCol[1], tipRGB[1], tipBlend);
            baseCol[2] = lerp(baseCol[2], tipRGB[2], tipBlend);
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

            // Blinn-Phong Specular (nass-glänzendes Gewebe)
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- Randglanz (Pseudo-Transluzenz d&uuml;nnen Gewebes) ----
        if (type.translucency > 0.01f) {
            float NdotV = Math.max(0f, N.dot(V));
            float rim = (float) Math.pow(1f - NdotV, 2.2) * type.translucency;
            rOut += tipRGB[0] * rim * 0.8f;
            gOut += tipRGB[1] * rim * 0.8f;
            bOut += tipRGB[2] * rim * 0.8f;
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Polypen-Stipple

    /**
     * Feine, scharfe Punkttextur — simuliert einzelne Polypen auf der
     * Gewebeoberfl&auml;che. H&ouml;here Frequenz und sch&auml;rferer Schwellenwert
     * als {@link com.dan.rayphong.ice.IceShader#glintPattern}, da hier keine
     * Glanzpunkte, sondern Farbflecken entstehen sollen.
     */
    private float stipplePattern(Vec3 p) {
        float s1 = (float) Math.sin(p.x * STIPPLE_FREQ + p.y * STIPPLE_FREQ * 0.7f);
        float s2 = (float) Math.sin(p.z * STIPPLE_FREQ * 0.8f - p.x * STIPPLE_FREQ * 0.5f);
        float s3 = (float) Math.cos(p.y * STIPPLE_FREQ * 0.9f + p.z * STIPPLE_FREQ * 1.1f);
        float combined = Math.abs(s1 * s2 * s3);
        return (combined > STIPPLE_THRESHOLD)
                ? clamp01((combined - STIPPLE_THRESHOLD) * 6.0f)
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
