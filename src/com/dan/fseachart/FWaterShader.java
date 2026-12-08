package com.dan.fseachart;

import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;

/**
 * Fragment-Shader für die halbtransparente Wasseroberfläche (flache Ebene bei {@code Y=0}).
 * Liefert die Oberflächenfarbe mit Fresnel-Aufhellung zum Horizont und scharfen Sonnen-Glints
 * (Blinn-Phong, hohe Härte) des Streiflichts. Die <b>Deckkraft</b> wird in den Alpha-Kanal des
 * Rückgabewerts kodiert: Grund-Transparenz plus zusätzliche Deckung an Glitzerstellen. Die
 * Komponente wertet diesen Alpha-Kanal beim Compositing über dem Meeresboden aus.
 * <p>
 * {@code shimmerPhase} wird pro Frame fortgeschrieben und lässt die Glitzerpunkte wandern.
 *
 * @author com.dan
 */
final class FWaterShader implements Rasterizer.FragmentShader {

    private final Vec3 cameraPos;
    private final Vec3 sunDir;
    private final float shimmerPhase;
    private final float baseAlpha;
    private final float shininess;

    private final float surfR, surfG, surfB;
    private final float glintR, glintG, glintB;
    private final float horizonR, horizonG, horizonB;
    private final float sunI;

    FWaterShader(FSeaChartStyler s, Vec3 cameraPos, float shimmerPhase) {
        this.cameraPos = cameraPos;
        this.sunDir = s.sunDirection();
        this.shimmerPhase = shimmerPhase;
        this.baseAlpha = s.getWaterAlpha();
        this.shininess = s.getWaterShininess();
        this.sunI = s.getSunIntensity();

        Color surf = s.getWaterSurfaceColor();
        this.surfR = surf.getRed() / 255f;
        this.surfG = surf.getGreen() / 255f;
        this.surfB = surf.getBlue() / 255f;

        Color glint = s.getGlintColor();
        this.glintR = glint.getRed() / 255f;
        this.glintG = glint.getGreen() / 255f;
        this.glintB = glint.getBlue() / 255f;

        // Horizont-/Reflexionsfarbe: aufgehellter unterer Hintergrund.
        Color hz = s.getBackgroundBottom();
        this.horizonR = Math.min(1f, hz.getRed() / 255f + 0.18f);
        this.horizonG = Math.min(1f, hz.getGreen() / 255f + 0.20f);
        this.horizonB = Math.min(1f, hz.getBlue() / 255f + 0.22f);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        // Gewellte Normale: kleine Auslenkung aus zwei wandernden Sinuswellen.
        float w1 = (float) Math.sin(worldPos.x * 2.3f + shimmerPhase);
        float w2 = (float) Math.cos(worldPos.z * 2.7f - shimmerPhase * 0.8f);
        Vec3 n = new Vec3(w1 * 0.06f, 1f, w2 * 0.06f).normalize();

        Vec3 viewDir = cameraPos.sub(worldPos).normalize();

        // Fresnel: streifender Blick spiegelt stärker → zum Horizont aufhellen.
        float ndotv = n.dot(viewDir);
        if (ndotv < 0f) {
            ndotv = 0f;
        }
        float fres = 0.04f + 0.96f * (float) Math.pow(1f - ndotv, 5.0);

        float r = surfR + (horizonR - surfR) * fres * 0.7f;
        float g = surfG + (horizonG - surfG) * fres * 0.7f;
        float b = surfB + (horizonB - surfB) * fres * 0.7f;

        // Sonnen-Glint (Blinn-Phong).
        Vec3 half = sunDir.add(viewDir).normalize();
        float nh = n.dot(half);
        float glint = 0f;
        if (nh > 0f) {
            glint = (float) Math.pow(nh, shininess) * sunI;
            r += glintR * glint;
            g += glintG * glint;
            b += glintB * glint;
        }

        // Deckkraft: Grundtransparenz + zusätzliche Deckung an Glints und am aufgehellten Horizont.
        float alpha = baseAlpha + glint * 0.7f + fres * 0.15f;

        return (clamp255(alpha) << 24)
                | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    private static int clamp255(float v) {
        int i = Math.round(v * 255f);
        if (i < 0) {
            return 0;
        }
        if (i > 255) {
            return 255;
        }
        return i;
    }
}
