package com.dan.rayphong.terrain;

/**
 * <b>TerrainNoise</b> &mdash; deterministische 2-D-Rauschgeneratoren f&uuml;r
 * Heightmap-Gel&auml;nde, vollst&auml;ndig aus Sinus-Harmonischen aufgebaut.
 *
 * <p>Gleiche Philosophie wie {@link com.dan.rayphong.TerrainFactory#fractalNoise}:
 * kein Perlin, kein Simplex, keine Gradiententabellen &mdash; eine Summe
 * &uuml;berlagerter Sinusglieder reicht f&uuml;r &uuml;berzeugendes Terrain und ist auf
 * jedem Rechner bitgenau reproduzierbar (gleicher Seed &rarr; gleiches Gel&auml;nde).</p>
 *
 * <p>Drei Varianten stehen bereit:</p>
 * <ul>
 *   <li><b>fBm</b> &mdash; Fractional Brownian Motion: weiche H&uuml;gel und Wellen</li>
 *   <li><b>ridged</b> &mdash; Kammrauschen: scharfe Grate und Bergr&uuml;cken</li>
 *   <li><b>terraced</b> &mdash; Terrassenrauschen: Plateau-Stufen mit sanften Flanken</li>
 * </ul>
 *
 * <p>Alle Funktionen bilden {@code (x, z) &rarr; [-1, 1]} ab und sind per Seed
 * deterministisch.</p>
 *
 * @author com.dan
 */
public final class TerrainNoise {

    private TerrainNoise() { }

    // ================================================================ Noise-Funktion
    // (funktionales Interface, damit man Noise-Instanzen als Lambda weiterreichen kann)

    /**
     * Zweidimensionale Rauschfunktion {@code (x, z) &rarr; Wert}.
     * Wird von {@link HeightmapFactory} als H&ouml;hengenerator verwendet.
     */
    public interface Noise2D {
        /**
         * @param x Weltkoordinate X
         * @param z Weltkoordinate Z
         * @return  Rauschwert, typisch in [-1, 1]
         */
        float at(float x, float z);
    }

    // ================================================================ fBm

    /**
     * <b>Fractional Brownian Motion</b> &mdash; &uuml;berlagerte Sinus-Oktaven mit
     * abnehmender Amplitude.
     *
     * <p>Erzeugt weiche, organisch gewellte Landschaften (H&uuml;gel, Wiesen,
     * sanfte Gebirgsketten). Jede Oktave verdoppelt die R&auml;umliche Frequenz
     * und halbiert (mal {@code persistence}) die Amplitude.</p>
     *
     * @param seed        Zufallssaat (gleicher Seed = gleiche Landschaft)
     * @param octaves     Oktaven, 1..8 (jede weitere feiner und schw&auml;cher)
     * @param persistence Amplituden-Abnahme pro Oktave, typ. 0.45&ndash;0.55
     * @param lacunarity  Frequenz-Zunahme pro Oktave, typ. 1.8&ndash;2.2
     */
    public static Noise2D fbm(final long seed, final int octaves,
                               final float persistence, final float lacunarity) {
        final int oct = clampOctaves(octaves);
        // Aus dem Seed eine Phase ableiten, die alle Sinus-Glieder verschiebt.
        // (seed % 10007) * Goldener Schnitt -> irrational genug fuer pseudozufaellige Phase
        final float phase = (seed % 10007L) * 0.6180339887f;

        return new Noise2D() {
            @Override
            public float at(float x, float z) {
                float sum = 0f;
                float amp = 1f;
                float totalAmp = 0f;
                float freq = 1f;

                for (int i = 0; i < oct; i++) {
                    float fx = x * freq;
                    float fz = z * freq;
                    float p = phase + i * 1.7319f; // Oktav-Verschiebung

                    // Zwei nicht-harmonische Sinus-Paare -> naturwirkendes 2D-Rauschen
                    float v = sinNoise(fx, fz, p, i);
                    sum += v * amp;
                    totalAmp += amp;
                    amp *= persistence;
                    freq *= lacunarity;
                }
                return sum / totalAmp;
            }
        };
    }

    /** fBm mit Standard-Parametern: 5 Oktaven, persistence 0.50, lacunarity 2.0. */
    public static Noise2D fbm(long seed) {
        return fbm(seed, 5, 0.50f, 2.0f);
    }

    // ================================================================ Ridged Noise

    /**
     * <b>Kammrauschen (Ridged Multifractal)</b> &mdash; erzeugt scharfe Grate und
     * Bergr&uuml;cken durch Spiegelung und Potenzierung des Absolutwerts.
     *
     * <p>Mathematisch: {@code ridge(v) = (1 - |v|)^sharpness}. Der Absolutwert
     * kehrt T&auml;ler in Grate um; die Potenz steuert, wie schmal und scharf die
     * Kanten werden. Durch Gewichtung der n&auml;chsten Oktave mit dem aktuellen
     * Wert konzentrieren sich die Details in den T&auml;lern &mdash; genau wie bei
     * echten Erosionsmustern.</p>
     *
     * @param seed      Zufallssaat
     * @param octaves   Oktaven, 1..8
     * @param sharpness Sch&auml;rfe der Grate, typ. 1.5&ndash;3.0
     * @param lacunarity Frequenz-Zunahme pro Oktave
     */
    public static Noise2D ridged(final long seed, final int octaves,
                                  final float sharpness, final float lacunarity) {
        final int oct = clampOctaves(octaves);
        final float phase = (seed % 10007L) * 0.6180339887f;

        return new Noise2D() {
            @Override
            public float at(float x, float z) {
                float sum = 0f;
                float amp = 1f;
                float freq = 1f;
                float weight = 1f; // gewichtete Rueckkopplung

                for (int i = 0; i < oct; i++) {
                    float fx = x * freq;
                    float fz = z * freq;
                    float p = phase + i * 1.7319f;

                    float v = sinNoise(fx, fz, p, i);
                    // Kamm: |v| spiegeln, dann schaerfen
                    float ridge = 1f - Math.abs(v);
                    ridge = (float) Math.pow(ridge, sharpness);
                    ridge *= weight;

                    sum += ridge * amp;
                    // Naechste Oktave weniger stark in "Hochebenen", staerker in Taelern
                    weight = Math.max(0f, Math.min(1f, ridge * 2f));
                    amp *= 0.50f;
                    freq *= lacunarity;
                }
                // Normiert auf ca. [-1, 1]
                return sum * 1.25f - 1f;
            }
        };
    }

    /** Ridged Noise mit Standard-Parametern: 5 Oktaven, sharpness 2.0, lacunarity 2.1. */
    public static Noise2D ridged(long seed) {
        return ridged(seed, 5, 2.0f, 2.1f);
    }

    // ================================================================ Terraced Noise

    /**
     * <b>Terrassenrauschen</b> &mdash; quantisiert ein Basis-Rauschen auf diskrete
     * Stufen und erzeugt damit Mesa-artige Plateaus mit steilen Flanken.
     *
     * <p>Zwischen den Stufen wird ein weicher &Uuml;bergang beibehalten (22&nbsp;%
     * des Originals), damit die Kanten nat&uuml;rlich wirken statt wie Treppenartefakte.
     * Gleiche Technik wie {@link com.dan.rayphong.TerrainFactory#faceted}.</p>
     *
     * @param base   Basis-Rauschen (z.&nbsp;B. {@link #fbm})
     * @param levels Anzahl Stufen pro Vorzeichen, 2..12
     */
    public static Noise2D terraced(final Noise2D base, final int levels) {
        final int n = Math.max(2, Math.min(12, levels));
        return new Noise2D() {
            @Override
            public float at(float x, float z) {
                float v = base.at(x, z);
                float q = Math.round(v * n) / (float) n;
                return q * 0.78f + v * 0.22f;
            }
        };
    }

    // ================================================================ Kombinatoren

    /**
     * Addiert zwei Rauschfunktionen mit einstellbarem Mischverh&auml;ltnis.
     *
     * @param a      erste Funktion
     * @param b      zweite Funktion
     * @param mixB   Anteil von {@code b} (0 = nur a, 1 = nur b, 0.5 = gleich)
     */
    public static Noise2D blend(final Noise2D a, final Noise2D b, final float mixB) {
        final float mixA = 1f - mixB;
        return new Noise2D() {
            @Override
            public float at(float x, float z) {
                return a.at(x, z) * mixA + b.at(x, z) * mixB;
            }
        };
    }

    /**
     * Skaliert Frequenz und Amplitude eines Rauschens.
     *
     * @param noise     Basis-Rauschen
     * @param freqScale Frequenzmultiplikator (gr&ouml;&szlig;er = feiner)
     * @param ampScale  Amplitudenmultiplikator
     */
    public static Noise2D scaled(final Noise2D noise, final float freqScale, final float ampScale) {
        return new Noise2D() {
            @Override
            public float at(float x, float z) {
                return noise.at(x * freqScale, z * freqScale) * ampScale;
            }
        };
    }

    // ================================================================ intern

    /**
     * 2-D-Pseudo-Rauschen aus einer Summe zweier nicht-harmonischer Sinus-Paare.
     *
     * <p>Nicht periodisch in X/Z (anders als {@code TerrainFactory}, wo Periodizit&auml;t
     * in &theta; erw&uuml;nscht ist). Die ganzzahligen Koeffizienten sind Primzahlen, damit
     * die &Uuml;berlagerung m&ouml;glichst selten ein erkennbares Muster bildet.</p>
     */
    private static float sinNoise(float x, float z, float phase, int octave) {
        // Zwei orthogonale Sinus-Paare mit irrationalen Koeffizienten
        float a = (float) Math.sin(x * 1.2713f + z * 0.7921f + phase);
        float b = (float) Math.sin(z * 1.1379f - x * 0.8543f + phase * 1.37f + octave * 2.51f);
        float c = (float) Math.sin(x * 0.6217f + z * 1.4328f - phase * 0.83f);
        // Gewichtete Summe normiert auf ca. [-1,1]
        return (a * 0.45f + b * 0.35f + c * 0.20f);
    }

    private static int clampOctaves(int octaves) {
        return Math.max(1, Math.min(8, octaves));
    }
}
