package com.dan.fforgechart;

import com.dan.rayphong.texture.Texture;

import java.awt.Color;
import java.util.Random;

/**
 * Backt die Werkbank-/Amboss-Bodenplatte prozedural als {@link Texture} — ohne externe
 * Bild-Assets (F-Stil-Regel).
 *
 * <p>Aufbau in Schichten, von unten nach oben: Grundton aus dem Theme, mehroktavige
 * Value-Noise für gegossenes Metall, waagerechte Schleifriefen, eingebrannte Rostflecken
 * und zuletzt die Plattenfugen des Werkbank-Rasters. Die zugehörige Specular-Map macht
 * blanke Riefen glänzend und Rost matt — dadurch wirkt der Boden metallisch, ohne dass
 * eine Normal Map nötig wäre.</p>
 *
 * <p>Deterministisch: gleicher {@code seed} ⇒ gleiche Textur (kein Flimmern bei Re-Render).</p>
 *
 * @author com.dan
 */
public final class FAnvilTextureFactory {

    private FAnvilTextureFactory() {
    }

    /** Standard-Rostton der Werkbank. */
    private static final Color RUST = new Color(0x6B, 0x33, 0x14);

    /**
     * Diffuse Textur der Bodenplatte.
     *
     * @param size      Kantenlänge in Texeln (Zweierpotenz empfohlen, z. B. 512)
     * @param baseColor Grundton (typ. {@code FTheme.getSurface()})
     * @param gridCells Plattenfugen pro Kachel; {@code 0} = keine Fugen
     * @param rustiness Rostanteil 0..1
     * @param seed      Zufallssaat für reproduzierbares Rauschen
     */
    public static Texture workbench(int size, Color baseColor, int gridCells, float rustiness, long seed) {
        int n = Math.max(16, size);
        Texture tex = new Texture("f-anvil-workbench", n, n);

        float[] coarse = valueNoise(n, 8, seed);
        float[] medium = valueNoise(n, 32, seed + 17);
        float[] fine = valueNoise(n, 128, seed + 91);
        float[] rustMask = valueNoise(n, 12, seed + 313);

        float br = baseColor.getRed() / 255f;
        float bg = baseColor.getGreen() / 255f;
        float bb = baseColor.getBlue() / 255f;

        float rr = RUST.getRed() / 255f;
        float rg = RUST.getGreen() / 255f;
        float rb = RUST.getBlue() / 255f;

        Random rnd = new Random(seed + 4242);

        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int i = y * n + x;

                // Gegossenes Metall: drei Oktaven, absteigend gewichtet.
                float noise = 0.55f * coarse[i] + 0.30f * medium[i] + 0.15f * fine[i];
                float shade = 0.72f + 0.56f * noise;

                // Waagerechte Schleifriefen: hochfrequent in Y, leicht durch Noise verzogen.
                double band = Math.sin((y + medium[i] * 6.0) * 1.35);
                shade *= 1f + 0.085f * (float) band;

                float r = br * shade;
                float g = bg * shade;
                float b = bb * shade;

                // Rost: nur wo die Maske über der Schwelle liegt, weich eingeblendet.
                if (rustiness > 0f) {
                    float m = rustMask[i] * (0.55f + 0.45f * fine[i]);
                    float t = smoothstep(0.62f - 0.30f * rustiness, 0.92f, m) * rustiness;
                    if (t > 0f) {
                        r = r + (rr - r) * t;
                        g = g + (rg - g) * t;
                        b = b + (rb - b) * t;
                    }
                }

                // Plattenfugen des Werkbank-Rasters.
                if (gridCells > 0) {
                    float cell = (float) n / gridCells;
                    float dx = distanceToGrid(x, cell);
                    float dy = distanceToGrid(y, cell);
                    float seam = Math.min(dx, dy);
                    if (seam < 1.6f) {
                        float k = 1f - seam / 1.6f;
                        float darken = 1f - 0.55f * k;      // Fuge liegt tiefer
                        r *= darken;
                        g *= darken;
                        b *= darken;
                    } else if (seam < 2.8f) {
                        float k = 1f - (seam - 1.6f) / 1.2f;
                        float lighten = 1f + 0.18f * k;     // angefaste Kante fängt Licht
                        r *= lighten;
                        g *= lighten;
                        b *= lighten;
                    }
                }

                // Vereinzelte Schlagmarken / Sprenkel.
                if (rnd.nextFloat() < 0.0016f) {
                    float k = 0.55f + rnd.nextFloat() * 0.5f;
                    r *= k;
                    g *= k;
                    b *= k;
                }

                tex.setPixel(x, y, clamp01(r), clamp01(g), clamp01(b));
            }
        }
        return tex;
    }

    /** Bequemlichkeits-Overload mit üblichen Werten (8 Fugen, mäßiger Rost). */
    public static Texture workbench(int size, Color baseColor) {
        return workbench(size, baseColor, 8, 0.35f, 7L);
    }

    /**
     * Passende Specular-Map zur Diffuse-Textur: blank geschliffene Riefen glänzen,
     * Rost und Fugen bleiben matt. Muss mit denselben Parametern erzeugt werden wie
     * {@link #workbench(int, Color, int, float, long)}, sonst passen die Merkmale nicht.
     */
    public static Texture workbenchSpecular(int size, int gridCells, float rustiness, long seed) {
        int n = Math.max(16, size);
        Texture tex = new Texture("f-anvil-workbench-spec", n, n);

        float[] medium = valueNoise(n, 32, seed + 17);
        float[] fine = valueNoise(n, 128, seed + 91);
        float[] rustMask = valueNoise(n, 12, seed + 313);

        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int i = y * n + x;

                double band = Math.sin((y + medium[i] * 6.0) * 1.35);
                float s = 0.42f + 0.34f * (float) band + 0.20f * fine[i];

                if (rustiness > 0f) {
                    float m = rustMask[i] * (0.55f + 0.45f * fine[i]);
                    float t = smoothstep(0.62f - 0.30f * rustiness, 0.92f, m) * rustiness;
                    s *= 1f - 0.85f * t;   // Rost schluckt den Glanz
                }

                if (gridCells > 0) {
                    float cell = (float) n / gridCells;
                    float seam = Math.min(distanceToGrid(x, cell), distanceToGrid(y, cell));
                    if (seam < 1.6f) {
                        s *= 0.25f;
                    }
                }

                float v = clamp01(s);
                tex.setPixel(x, y, v, v, v);
            }
        }
        return tex;
    }

    // --------------------------------------------------------------------

    /** Abstand zur nächsten Rasterlinie im Zellabstand {@code cell}. */
    private static float distanceToGrid(int coord, float cell) {
        float m = coord % cell;
        return Math.min(m, cell - m);
    }

    /**
     * Kachelbare Value-Noise: Zufallswerte auf einem {@code lattice × lattice}-Gitter,
     * bilinear mit Smoothstep-Gewichten interpoliert. Die Gitterindizes werden modulo
     * genommen, dadurch wiederholt sich die Textur nahtlos (wichtig, weil der Boden
     * gekachelt gesampelt wird).
     */
    private static float[] valueNoise(int size, int lattice, long seed) {
        int l = Math.max(2, Math.min(lattice, size));
        float[] grid = new float[l * l];
        Random rnd = new Random(seed);
        for (int i = 0; i < grid.length; i++) {
            grid[i] = rnd.nextFloat();
        }

        float[] out = new float[size * size];
        float scale = (float) l / size;
        for (int y = 0; y < size; y++) {
            float fy = y * scale;
            int y0 = (int) Math.floor(fy);
            float ty = smoothstep(0f, 1f, fy - y0);
            int y0m = ((y0 % l) + l) % l;
            int y1m = (y0m + 1) % l;

            for (int x = 0; x < size; x++) {
                float fx = x * scale;
                int x0 = (int) Math.floor(fx);
                float tx = smoothstep(0f, 1f, fx - x0);
                int x0m = ((x0 % l) + l) % l;
                int x1m = (x0m + 1) % l;

                float v00 = grid[y0m * l + x0m];
                float v10 = grid[y0m * l + x1m];
                float v01 = grid[y1m * l + x0m];
                float v11 = grid[y1m * l + x1m];

                float a = v00 + (v10 - v00) * tx;
                float b = v01 + (v11 - v01) * tx;
                out[y * size + x] = a + (b - a) * ty;
            }
        }
        return out;
    }

    private static float smoothstep(float edge0, float edge1, float v) {
        if (edge1 - edge0 < 1e-6f) {
            return v < edge0 ? 0f : 1f;
        }
        float t = clamp01((v - edge0) / (edge1 - edge0));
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
}
