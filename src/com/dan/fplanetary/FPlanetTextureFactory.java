package com.dan.fplanetary;

import com.dan.rayphong.texture.Texture;

/**
 * Erzeugt prozedurale Planeten-Diffusetexturen — kein einziges Bild-Asset, alles gerechnet.
 *
 * <p>Aufbau je Textur: Breitengrad-Bänder (value-Rauschen über v, glatt interpoliert)
 * × fraktales Wert-Rauschen über (u, v) für Wolken-/Gesteinsstruktur, zusätzlich eine
 * Polkappen-Aufhellung. Die Amplitude sinkt mit steigender Zielerreichung: schlechte KPIs
 * sehen zerklüftet und schmutzig aus, gute glatt und homogen — die Textur verstärkt also
 * dieselbe Aussage wie der Glanzexponent.</p>
 *
 * <p>Der Seed kommt aus dem KPI-Namen, damit derselbe KPI über Sessions hinweg identisch
 * aussieht.</p>
 */
public final class FPlanetTextureFactory {

    private FPlanetTextureFactory() {
    }

    /** Bequemlichkeits-Overload mit Standardauflösung 128×64. */
    public static Texture planetTexture(FPlanetKPI kpi) {
        return planetTexture(kpi, 128, 64);
    }

    /**
     * @param kpi    liefert Seed (Name) und Rauheit (1 − value)
     * @param width  Textur-Breite (u = Längengrad, wraparound)
     * @param height Textur-Höhe (v = Breitengrad)
     */
    public static Texture planetTexture(FPlanetKPI kpi, int width, int height) {
        int w = Math.max(8, width);
        int h = Math.max(8, height);

        int seed = kpi.getName() == null ? 12345 : kpi.getName().hashCode();
        float roughness = (float) (1d - kpi.getValue()); // 0 = perfekt glatt, 1 = zerklüftet

        // Bandkontrast und Fleckigkeit skalieren mit der Rauheit
        float bandAmp = 0.06f + 0.26f * roughness;
        float noiseAmp = 0.04f + 0.22f * roughness;

        Texture tex = new Texture("fplanet-" + Integer.toHexString(seed), w, h);
        tex.setWrapMode(Texture.WrapMode.REPEAT);

        for (int y = 0; y < h; y++) {
            float v = (y + 0.5f) / h;

            // Breitengradbänder: mehrere Sinus-Oktaven mit seed-abhängiger Phase
            float band = 0f;
            band += 0.55f * (float) Math.sin(v * 11.0f + phase(seed, 1));
            band += 0.30f * (float) Math.sin(v * 23.0f + phase(seed, 2));
            band += 0.15f * (float) Math.sin(v * 47.0f + phase(seed, 3));
            band *= bandAmp;

            // Polkappen: Aufhellung an v nahe 0 und 1
            float polar = (float) Math.pow(Math.abs(v * 2f - 1f), 6.0);
            polar *= 0.35f;

            for (int x = 0; x < w; x++) {
                float u = (x + 0.5f) / w;

                float n = fbm(u, v, seed) * noiseAmp;

                float shade = 1f + band + n + polar;
                if (shade < 0.35f) {
                    shade = 0.35f;
                } else if (shade > 1.55f) {
                    shade = 1.55f;
                }

                // Leichte Farbtemperatur-Variation, damit die Kugel nicht monochrom wirkt
                float warm = 1f + 0.05f * n / Math.max(1e-4f, noiseAmp);
                float r = clamp(shade * warm, 0f, 1.6f);
                float g = clamp(shade, 0f, 1.6f);
                float b = clamp(shade / warm, 0f, 1.6f);

                tex.setPixel(x, y, r, g, b);
            }
        }
        return tex;
    }

    /** Fraktales Wert-Rauschen (4 Oktaven), nahtlos in u. */
    private static float fbm(float u, float v, int seed) {
        float sum = 0f;
        float amp = 1f;
        float freq = 4f;
        float norm = 0f;
        for (int o = 0; o < 4; o++) {
            sum += amp * valueNoise(u * freq, v * freq, seed + o * 7919);
            norm += amp;
            amp *= 0.5f;
            freq *= 2.07f;
        }
        return (sum / norm) * 2f - 1f; // -1..1
    }

    /** Bilinear interpoliertes Wert-Rauschen mit Hash-Gitter, in x periodisch. */
    private static float valueNoise(float x, float y, int seed) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        float xf = x - xi;
        float yf = y - yi;

        float sx = xf * xf * (3f - 2f * xf);
        float sy = yf * yf * (3f - 2f * yf);

        float n00 = hash(xi, yi, seed);
        float n10 = hash(xi + 1, yi, seed);
        float n01 = hash(xi, yi + 1, seed);
        float n11 = hash(xi + 1, yi + 1, seed);

        float ix0 = n00 + (n10 - n00) * sx;
        float ix1 = n01 + (n11 - n01) * sx;
        return ix0 + (ix1 - ix0) * sy;
    }

    /** Deterministischer 2D-Hash -> 0..1. */
    private static float hash(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1274126177;
        n = (n ^ (n >>> 13)) * 1274126177;
        n = n ^ (n >>> 16);
        return (n & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
    }

    private static float phase(int seed, int k) {
        return hash(k, k * 3, seed) * 6.2831855f;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
