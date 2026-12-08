package com.dan.rayphong.water;

import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.awt.Color;

/**
 * <b>FresnelWaterShader</b> &mdash; Wasseroberfl&auml;che, die man je nach Blickwinkel
 * durchschauen kann.
 *
 * <p>Der beleuchtete Farbwert kommt weiterhin vom untergelegten Shader
 * (typischerweise ein {@code PhongShader} mit Wassermaterial). Neu ist die
 * <b>Deckkraft</b>: Sie folgt der Fresnel-Gleichung in Schlicks N&auml;herung,
 * also dem Anteil des Lichts, der an einer Grenzfl&auml;che reflektiert statt
 * durchgelassen wird.</p>
 *
 * <p>Das ist genau das Verhalten, das jeder von einem See kennt: Senkrecht von
 * oben sieht man bis auf den Grund, flach &uuml;ber die Fl&auml;che geblickt wird
 * dieselbe Fl&auml;che zum Spiegel. F&uuml;r eine Darstellung, bei der es auf das
 * Verh&auml;ltnis von Sichtbarem &uuml;ber und Verborgenem unter der Wasserlinie
 * ankommt, ist das kein Schmuck, sondern die Bedienlogik: Der Betrachter
 * <i>neigt die Kamera</i>, um mehr oder weniger von der verborgenen Masse
 * freizugeben.</p>
 *
 * <p>Der Rasterizer schreibt den zur&uuml;ckgegebenen ARGB-Wert unver&auml;ndert ins
 * Zielbild &mdash; die Transparenz wirkt also nicht innerhalb eines Durchlaufs,
 * sondern erst beim Zusammensetzen der Lagen. Wasserfl&auml;che und alles darunter
 * m&uuml;ssen deshalb in getrennte Bilder gerendert und in dieser Reihenfolge
 * &uuml;bereinandergelegt werden.</p>
 *
 * @author com.dan
 */
public class FresnelWaterShader implements Rasterizer.FragmentShader {

    private final Rasterizer.FragmentShader delegate;
    private final Vec3 cameraPos;

    private float f0 = 0.02f;          // Reflexionsgrad bei senkrechtem Einfall (Wasser: ~2 %)
    private float minAlpha = 0.16f;    // Resttruebung: reines Wasser gibt es nicht
    private float maxAlpha = 1f;
    private float turbidity = 0f;      // zusaetzliche Truebung, 0..1
    private Color turbidityColor = new Color(0x11, 0x3B, 0x4A);

    public FresnelWaterShader(Rasterizer.FragmentShader delegate, Vec3 cameraPos) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate darf nicht null sein");
        }
        this.delegate = delegate;
        this.cameraPos = (cameraPos == null) ? Vec3.ZERO : cameraPos;
    }

    public FresnelWaterShader f0(float v) {
        this.f0 = clamp(v, 0f, 1f);
        return this;
    }

    /** Untergrenze der Deckkraft bei senkrechtem Blick (0 = v&ouml;llig klar). */
    public FresnelWaterShader minAlpha(float v) {
        this.minAlpha = clamp(v, 0f, 1f);
        return this;
    }

    public FresnelWaterShader maxAlpha(float v) {
        this.maxAlpha = clamp(v, 0f, 1f);
        return this;
    }

    /** Tr&uuml;bung: mischt unabh&auml;ngig vom Winkel Schwebstofffarbe zu. */
    public FresnelWaterShader turbidity(float v, Color color) {
        this.turbidity = clamp(v, 0f, 1f);
        if (color != null) {
            this.turbidityColor = color;
        }
        return this;
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return apply(delegate.shade(worldPos, worldNormal), worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        return apply(delegate.shade(worldPos, worldNormal, uv), worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent) {
        return apply(delegate.shade(worldPos, worldNormal, uv, worldTangent), worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent, Vec2 uvDx, Vec2 uvDy) {
        return apply(delegate.shade(worldPos, worldNormal, uv, worldTangent, uvDx, uvDy), worldPos, worldNormal);
    }

    private int apply(int argb, Vec3 worldPos, Vec3 worldNormal) {
        Vec3 viewDir = cameraPos.sub(worldPos).normalize();
        float cos = Math.abs(worldNormal.dot(viewDir));   // Betrag: gilt auch von unten
        float one = 1f - clamp(cos, 0f, 1f);
        float fresnel = f0 + (1f - f0) * one * one * one * one * one;   // Schlick

        float a = minAlpha + (maxAlpha - minAlpha) * clamp(fresnel, 0f, 1f);
        a = a + (1f - a) * turbidity;

        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        if (turbidity > 0f) {
            r = Math.round(r + (turbidityColor.getRed() - r) * turbidity * 0.5f);
            g = Math.round(g + (turbidityColor.getGreen() - g) * turbidity * 0.5f);
            b = Math.round(b + (turbidityColor.getBlue() - b) * turbidity * 0.5f);
        }

        int alpha = Math.round(255 * clamp(a, 0f, 1f));
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
