package com.dan.rayphong.toxic;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * <b>ToxicGroundShader</b> — {@link Rasterizer.FragmentShader} f&uuml;r den
 * Giftschlamm-Boden zwischen den Formationen.
 *
 * <p>Architektur analog zu {@link com.dan.rayphong.salt.SaltGroundShader}: ein
 * eigener, schlanker Shader f&uuml;r die Bodenfl&auml;che, der Muster-Hilfsmethoden
 * von {@link ToxicShader} wiederverwendet ({@link ToxicShader#veinPattern})
 * statt sie zu duplizieren. Der Boden ist dunkler, matter Schlamm mit
 * vereinzelten, leise pulsierenden Gasblasen — deutlich dezenter als das
 * Leuchten der Formationen selbst, damit diese optisch f&uuml;hrend bleiben.</p>
 *
 * @author com.dan
 */
public final class ToxicGroundShader implements Rasterizer.FragmentShader {

    // ---------------------------------------------------------------- Konstanten

    private static final float MUD_R = 0x1C / 255f;
    private static final float MUD_G = 0x20 / 255f;
    private static final float MUD_B = 0x16 / 255f;

    private static final float BUBBLE_R = 0x8C / 255f;
    private static final float BUBBLE_G = 0xE8 / 255f;
    private static final float BUBBLE_B = 0x5C / 255f;

    private static final float BUBBLE_INTENSITY = 0.30f;
    private static final float BUBBLE_PULSE_SPEED = 1.6f;

    private static final float AMBIENT_K  = 0.20f;
    private static final float DIFFUSE_K  = 0.62f;
    private static final float SPECULAR_K = 0.20f;
    private static final float SHININESS  = 14f;

    // ---------------------------------------------------------------- Felder

    private final Vec3 cameraPos;
    private final List<PointLight> lights;
    private final Color ambientColor;
    private final float ambientIntensity;
    private final float time;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param cameraPos        Kameraposition f&uuml;r Specular
     * @param lights           Lichtquellen
     * @param ambientColor     Ambient-Farbe
     * @param ambientIntensity Ambient-St&auml;rke
     * @param time             Laufende Animationszeit f&uuml;r das Blasen-Pulsieren
     */
    public ToxicGroundShader(Vec3 cameraPos, List<PointLight> lights,
                              Color ambientColor, float ambientIntensity, float time) {
        this.cameraPos        = cameraPos;
        this.lights           = lights;
        this.ambientColor     = ambientColor;
        this.ambientIntensity = ambientIntensity;
        this.time              = time;
    }

    // ---------------------------------------------------------------- FragmentShader

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 N = worldNormal.normalize();
        Vec3 V = cameraPos.sub(worldPos).normalize();

        float rBase = MUD_R, gBase = MUD_G, bBase = MUD_B;

        float aR = ambientColor.getRed()   / 255f * ambientIntensity;
        float aG = ambientColor.getGreen() / 255f * ambientIntensity;
        float aB = ambientColor.getBlue()  / 255f * ambientIntensity;

        float rOut = rBase * AMBIENT_K * aR;
        float gOut = gBase * AMBIENT_K * aG;
        float bOut = bBase * AMBIENT_K * aB;

        for (int li = 0, ln = lights.size(); li < ln; li++) {
            PointLight light = lights.get(li);
            Vec3 L = light.position.sub(worldPos).normalize();
            float att = light.attenuationAt(worldPos);

            float lR = light.color.getRed()   / 255f * light.intensity * att;
            float lG = light.color.getGreen() / 255f * light.intensity * att;
            float lB = light.color.getBlue()  / 255f * light.intensity * att;

            float NdotL = Math.max(0f, N.dot(L));
            rOut += rBase * DIFFUSE_K * NdotL * lR;
            gOut += gBase * DIFFUSE_K * NdotL * lG;
            bOut += bBase * DIFFUSE_K * NdotL * lB;

            if (NdotL > 0f) {
                Vec3 H = L.add(V).normalize();
                float NdotH = Math.max(0f, N.dot(H));
                float spec = SPECULAR_K * (float) Math.pow(NdotH, SHININESS);
                rOut += spec * lR;
                gOut += spec * lG;
                bOut += spec * lB;
            }
        }

        // ---- Vereinzelte, leise pulsierende Gasblasen im Schlamm ----
        float vein = ToxicShader.veinPattern(worldPos.scale(0.6f));
        float phase = worldPos.x * 0.5f + worldPos.z * 0.4f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(time * BUBBLE_PULSE_SPEED + phase);
        float glow = vein * BUBBLE_INTENSITY * (0.30f + 0.70f * pulse);

        rOut += BUBBLE_R * glow;
        gOut += BUBBLE_G * glow;
        bOut += BUBBLE_B * glow;

        return 0xFF000000
                | (ToxicShader.clamp255(rOut) << 16)
                | (ToxicShader.clamp255(gOut) <<  8)
                |  ToxicShader.clamp255(bOut);
    }
}
