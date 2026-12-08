package com.dan.rayphong.ice;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>IceShader</b> — kristalliner {@link Rasterizer.FragmentShader} f&uuml;r Eisformationen.
 *
 * <p>Anders als {@link com.dan.rayphong.snow.SnowShader} (weicher Schnee/Eis-H&ouml;hengradient)
 * modelliert dieser Shader <em>brechendes</em> Eis:</p>
 * <ul>
 *   <li><b>Kern/Oberfl&auml;che</b> — verdichtetes, &auml;lteres Eis am Grund/Innern
 *       schimmert als ges&auml;ttigtes Blau durch, gesteuert von {@link IceType#coreFraction}</li>
 *   <li><b>Frakturlinien</b> — scharfe, zellul&auml;re Risslinien in {@link IceType#crackColor}
 *       markieren Bruchkanten zwischen Facetten</li>
 *   <li><b>Randglanz (Pseudo-Transluzenz)</b> — an flachen Blickwinkeln (Fresnel-artig)
 *       schimmert die Kernfarbe additiv durch den Rand, gesteuert von {@link IceType#rimGlow}</li>
 *   <li><b>Kristallglanz</b> — scharfe Mikro-Specular-Peaks, gesteuert von
 *       {@link IceType#glintStrength}</li>
 * </ul>
 *
 * @author com.dan
 */
public final class IceShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    /** Rissbreite (Schwellenwert um die Null-Durchg&auml;nge des Fraktur-Feldes). */
    private static final float CRACK_WIDTH = 0.045f;

    /** Glitzer-Mikromuster-Frequenz. */
    private static final float GLINT_FREQ = 46.0f;

    /** Glitzer-Schwellenwert (nur die hellsten Peaks gl&auml;nzen). */
    private static final float GLINT_THRESHOLD = 0.88f;

    // ---------------------------------------------------------------- Felder

    private final IceType type;
    private final float   baseY;
    private final float   formHeight;
    private final Vec3    cameraPos;
    private final List<PointLight> lights;
    private final Color   ambientColor;
    private final float   ambientIntensity;

    // Vorberechnete Farben als float[3]
    private final float[] surfaceRGB;
    private final float[] coreRGB;
    private final float[] crackRGB;

    // Phong-Koeffizienten
    private final float ambientK;
    private final float diffuseK;
    private final float specularK;
    private final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param type             Eistyp
     * @param baseY            Basis-Y-Position
     * @param formHeight       Tats&auml;chliche H&ouml;he der Formation
     * @param cameraPos        Kameraposition f&uuml;r Specular/Rand-Effekte
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     */
    public IceShader(IceType type, float baseY, float formHeight,
                      Vec3 cameraPos, List<PointLight> lights,
                      Color ambientColor, float ambientIntensity) {
        this.type             = type;
        this.baseY            = baseY;
        this.formHeight       = formHeight;
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;

        this.surfaceRGB = rgb(type.surfaceColor);
        this.coreRGB    = rgb(type.coreColor);
        this.crackRGB   = rgb(type.crackColor);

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

        // ---- Kern/Oberfl&auml;che-Blend: unten/innen mehr Kernfarbe ----
        float[] baseCol = surfaceColor(normHeight);

        // ---- Frakturlinien einf&auml;rben ----
        float crack = crackPattern(worldPos);
        baseCol[0] = lerp(baseCol[0], crackRGB[0], crack);
        baseCol[1] = lerp(baseCol[1], crackRGB[1], crack);
        baseCol[2] = lerp(baseCol[2], crackRGB[2], crack);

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

            // Blinn-Phong Specular
            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = specularK * (float) Math.pow(NdotH, shininess);

                // ---- Kristallglanz: scharfe Mikro-Specular-Peaks ----
                if (type.glintStrength > 0.01f) {
                    float glint = glintPattern(worldPos);
                    spec += glint * type.glintStrength * NdotL;
                }

                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- Randglanz (Pseudo-Transluzenz): Fresnel-artiges Kernfarb-Schimmern ----
        if (type.rimGlow > 0.01f) {
            float NdotV = Math.max(0f, N.dot(V));
            float rim = (float) Math.pow(1f - NdotV, 2.5) * type.rimGlow;
            rOut += coreRGB[0] * rim * 0.9f;
            gOut += coreRGB[1] * rim * 0.9f;
            bOut += coreRGB[2] * rim * 1.1f;   // leicht bl&auml;ulich betont
        }

        return 0xFF000000
                | (clamp255(rOut) << 16)
                | (clamp255(gOut) <<  8)
                |  clamp255(bOut);
    }

    // ---------------------------------------------------------------- Fl&auml;chenfarbe

    /**
     * Blendet Oberfl&auml;chen- und Kernfarbe: unten/innen dominiert die
     * verdichtete Kernfarbe, oben/au&szlig;en die helle Oberfl&auml;che.
     */
    private float[] surfaceColor(float normHeight) {
        float coreBlend = smoothstep(1f - type.coreFraction - 0.10f,
                                     1f - type.coreFraction + 0.10f,
                                     1f - normHeight);
        float r = lerp(surfaceRGB[0], coreRGB[0], coreBlend);
        float g = lerp(surfaceRGB[1], coreRGB[1], coreBlend);
        float b = lerp(surfaceRGB[2], coreRGB[2], coreBlend);
        return new float[]{ r, g, b };
    }

    // ---------------------------------------------------------------- Frakturlinien

    /**
     * Zellul&auml;res Sine-Feld; gibt hohe Werte nahe der Null-Durchg&auml;nge
     * zur&uuml;ck (die "N&auml;hte" zwischen Facetten), sonst 0.
     */
    private float crackPattern(Vec3 p) {
        float v1 = (float) Math.sin(p.x * 2.6f + p.z * 1.4f);
        float v2 = (float) Math.sin(p.x * 1.1f - p.z * 2.9f + p.y * 0.7f);
        float v3 = (float) Math.cos(p.x * 3.8f + p.z * 3.1f - p.y * 1.3f);
        float combined = v1 * 0.45f + v2 * 0.35f + v3 * 0.20f;
        float dist = Math.abs(combined);
        return 1f - smoothstep(0f, CRACK_WIDTH, dist);
    }

    // ---------------------------------------------------------------- Kristallglanz

    /**
     * Mikro-Specular f&uuml;r scharfe Eiskristall-Glanzpunkte.
     */
    private float glintPattern(Vec3 p) {
        float s1 = (float) Math.sin(p.x * GLINT_FREQ + p.y * GLINT_FREQ * 1.2f);
        float s2 = (float) Math.sin(p.z * GLINT_FREQ * 0.85f - p.x * GLINT_FREQ * 0.65f);
        float s3 = (float) Math.cos(p.y * GLINT_FREQ * 1.15f + p.z * GLINT_FREQ * 1.4f);
        float combined = s1 * s2 * s3;
        return (combined > GLINT_THRESHOLD) ? (combined - GLINT_THRESHOLD) * 9.0f : 0f;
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
