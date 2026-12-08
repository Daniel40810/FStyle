package com.dan.fseachart;

import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;

/**
 * Fragment-Shader für das Land-/Meeresboden-Relief. Phong-artige Beleuchtung durch das
 * Streiflicht der tiefstehenden Sonne (ein gerichtetes Licht) plus Himmels-Ambient. Die
 * Grundfarbe kommt aus einer Höhen-/Tiefenrampe; submerse Flächen werden zusätzlich
 * tiefenabhängig zur Tiefwasserfarbe gedämpft — so wirkt der Meeresboden "durch Wasser
 * gesehen" umso matter, je tiefer er liegt.
 *
 * @author com.dan
 */
final class FSeaFloorShader implements Rasterizer.FragmentShader {

    private final Vec3 cameraPos;
    private final Vec3 sunDir;
    private final float exaggeration;

    private final float sunR, sunG, sunB, sunI;
    private final float ambR, ambG, ambB, ambI;

    private final Color shallow;
    private final Color shore;
    private final Color landLow;
    private final Color landHigh;
    private final float deepR, deepG, deepB;
    private final float depthFade;

    FSeaFloorShader(FSeaChartStyler s, Vec3 cameraPos, float exaggeration) {
        this.cameraPos = cameraPos;
        this.sunDir = s.sunDirection();
        this.exaggeration = exaggeration <= 0f ? 1f : exaggeration;

        this.sunR = s.getSunColor().getRed() / 255f;
        this.sunG = s.getSunColor().getGreen() / 255f;
        this.sunB = s.getSunColor().getBlue() / 255f;
        this.sunI = s.getSunIntensity();

        this.ambR = s.getAmbientColor().getRed() / 255f;
        this.ambG = s.getAmbientColor().getGreen() / 255f;
        this.ambB = s.getAmbientColor().getBlue() / 255f;
        this.ambI = s.getAmbientIntensity();

        this.shallow = s.getShallowSeabedColor();
        this.shore = s.getShoreColor();
        this.landLow = s.getLandLowColor();
        this.landHigh = s.getLandHighColor();
        this.deepR = s.getWaterDeepColor().getRed() / 255f;
        this.deepG = s.getWaterDeepColor().getGreen() / 255f;
        this.deepB = s.getWaterDeepColor().getBlue() / 255f;
        this.depthFade = s.getDepthFadeMeters();
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        float meters = worldPos.y / (FReliefMesh.VERTICAL_UNIT * exaggeration);

        // Grundfarbe aus Höhen-/Tiefenrampe.
        float br, bg, bb;
        if (meters >= 0f) {
            // Land: Wasserlinie → Marsch → Düne/Fels.
            float tLow = smooth(clamp01(meters / 1.4f));
            float r1 = mix(shore.getRed(), landLow.getRed(), tLow);
            float g1 = mix(shore.getGreen(), landLow.getGreen(), tLow);
            float b1 = mix(shore.getBlue(), landLow.getBlue(), tLow);
            float tHigh = clamp01((meters - 1.4f) / 5.0f);
            br = mixf(r1, landHigh.getRed(), tHigh) / 255f;
            bg = mixf(g1, landHigh.getGreen(), tHigh) / 255f;
            bb = mixf(b1, landHigh.getBlue(), tHigh) / 255f;
        } else {
            br = shallow.getRed() / 255f;
            bg = shallow.getGreen() / 255f;
            bb = shallow.getBlue() / 255f;
        }

        // Beleuchtung: Ambient + Lambert-Diffus des Sonnen-Streiflichts.
        float ndotl = worldNormal.dot(sunDir);
        if (ndotl < 0f) {
            ndotl = 0f;
        }

        float litR = br * (ambR * ambI + sunR * sunI * ndotl);
        float litG = bg * (ambG * ambI + sunG * sunI * ndotl);
        float litB = bb * (ambB * ambI + sunB * sunI * ndotl);

        // Feuchter Glanz auf Watt/Boden: kleiner spekularer Anteil (Blinn-Phong, niedrige Härte).
        Vec3 viewDir = cameraPos.sub(worldPos).normalize();
        Vec3 half = sunDir.add(viewDir).normalize();
        float nh = worldNormal.dot(half);
        if (nh > 0f) {
            float wet = meters < 0f ? 0.35f : 0.08f;
            float spec = (float) Math.pow(nh, 18.0) * sunI * wet;
            litR += sunR * spec;
            litG += sunG * spec;
            litB += sunB * spec;
        }

        // Tiefendämpfung: je tiefer unter Wasser, desto stärker zur Tiefwasserfarbe (Absorption).
        if (meters < 0f) {
            float depth = -meters;
            float f = 1f - (float) Math.exp(-depth / depthFade);
            litR = litR + (deepR - litR) * f;
            litG = litG + (deepG - litG) * f;
            litB = litB + (deepB - litB) * f;
        }

        return 0xFF000000 | (clamp255(litR) << 16) | (clamp255(litG) << 8) | clamp255(litB);
    }

    private static float mix(int a, int b, float t) {
        return a + (b - a) * t;
    }

    private static float mixf(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float clamp01(float v) {
        if (v < 0f) {
            return 0f;
        }
        if (v > 1f) {
            return 1f;
        }
        return v;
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
