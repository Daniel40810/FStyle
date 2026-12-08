package com.dan.freactionchamber;

import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.util.List;

/**
 * Fragment-Shader für die <b>transparente Glaswand</b> der Reagenzgläser.
 *
 * <p>Der {@link Rasterizer} kann kein Alpha-Blending — er schreibt den zurückgegebenen ARGB-Wert
 * direkt in das Zielbild. Genau das wird hier ausgenutzt: dieser Shader liefert einen ARGB-Wert
 * <b>mit sinnvollem Alphakanal</b>, das Glas wird in einen eigenen Puffer gerendert und
 * anschließend von der {@link FReactionChamber} über die opake Szene komponiert. Der Rasterizer
 * selbst bleibt dadurch unverändert.</p>
 *
 * <p>Modell: Schlick-Fresnel bestimmt, <i>wie undurchsichtig</i> die Wand an dieser Stelle wirkt.
 * Frontal betrachtete Wandbereiche sind fast klar (kleines Alpha), streifend betrachtete Ränder
 * reflektieren stark und werden hell und deckend — das ist der Effekt, der einem gerenderten
 * Zylinder überhaupt erst die Anmutung von Glas gibt. Dazu kommt pro Punktlicht ein scharfes
 * Blinn-Phong-Glanzlicht, das sowohl die Farbe aufhellt als auch das Alpha anhebt.</p>
 *
 * <p>Java 8 kompatibel.</p>
 */
public final class FGlassShader implements Rasterizer.FragmentShader {

    private final Color tint;
    private final Color rimColor;
    private final Color highlightColor;
    private final Vec3 cameraPos;
    private final List<PointLight> lights;
    private final float baseAlpha;
    private final float fresnelPower;
    private final float shininess;

    /**
     * @param tint Grundfarbe der Glasfüllung (typisch {@code FTheme.getGlassBody()})
     * @param rimColor Farbe des streifenden Randes ({@code FTheme.getGlassRim()})
     * @param highlightColor Farbe der Glanzlichter ({@code FTheme.getGlassHighlight()})
     * @param cameraPos Kameraposition in Weltkoordinaten
     * @param lights Punktlichter der Szene
     * @param baseAlpha Deckkraft der frontal gesehenen Wand, 0..1 (typisch 0.10–0.25)
     * @param fresnelPower Härte des Randabfalls (typisch 2.5–4.0)
     * @param shininess Glanzexponent der Glasoberfläche (typisch 90–220)
     */
    public FGlassShader(Color tint, Color rimColor, Color highlightColor, Vec3 cameraPos,
                         List<PointLight> lights, float baseAlpha, float fresnelPower, float shininess) {
        this.tint = tint;
        this.rimColor = rimColor;
        this.highlightColor = highlightColor;
        this.cameraPos = cameraPos;
        this.lights = lights;
        this.baseAlpha = clamp01(baseAlpha);
        this.fresnelPower = fresnelPower;
        this.shininess = shininess;
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        Vec3 n = worldNormal.normalize();
        Vec3 viewDir = cameraPos.sub(worldPos).normalize();

        float ndotv = n.dot(viewDir);
        if (ndotv < 0f) {
            n = n.negate();      // Rückwand: Normale zur Kamera drehen, sonst kippt der Fresnel-Term
            ndotv = -ndotv;
        }

        // Schlick-Approximation: bei streifendem Blick geht der Term gegen 1.
        float fresnel = (float) Math.pow(1f - clamp01(ndotv), fresnelPower);

        float r = tint.getRed() / 255f;
        float g = tint.getGreen() / 255f;
        float b = tint.getBlue() / 255f;

        // Randaufhellung: zum Rand hin in die Rim-Farbe blenden.
        r = r + (rimColor.getRed() / 255f - r) * fresnel;
        g = g + (rimColor.getGreen() / 255f - g) * fresnel;
        b = b + (rimColor.getBlue() / 255f - b) * fresnel;

        float specSum = 0f;
        if (lights != null) {
            for (int i = 0; i < lights.size(); i++) {
                PointLight light = lights.get(i);
                Vec3 lightDir = light.position.sub(worldPos).normalize();
                if (n.dot(lightDir) <= 0f) {
                    continue;
                }
                Vec3 half = lightDir.add(viewDir).normalize();
                float spec = (float) Math.pow(Math.max(0f, n.dot(half)), shininess);
                specSum += spec * light.intensity * light.attenuationAt(worldPos);
            }
        }
        specSum = Math.min(1.6f, specSum);

        r += highlightColor.getRed() / 255f * specSum;
        g += highlightColor.getGreen() / 255f * specSum;
        b += highlightColor.getBlue() / 255f * specSum;

        // Alpha: Grundschleier + Fresnel-Rand + Glanzlicht. Glanzlichter muessen deckend sein,
        // sonst "schwimmen" sie halbtransparent auf der Fluessigkeit statt auf dem Glas zu sitzen.
        float alpha = baseAlpha + (1f - baseAlpha) * fresnel * 0.92f + specSum * 0.7f;

        return (to255(alpha) << 24) | (to255(r) << 16) | (to255(g) << 8) | to255(b);
    }

    private static int to255(float v) {
        int i = Math.round(clamp01(v) * 255f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
