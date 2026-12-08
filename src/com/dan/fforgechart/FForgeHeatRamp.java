package com.dan.fforgechart;

import java.awt.Color;

/**
 * Glut-Farbverläufe für {@link FForgeChart}: bildet einen normierten Wert {@code t} in
 * {@code [0,1]} auf Metall-, Glut- und Leuchtstärke ab.
 *
 * <p>Die Trennung in drei Abfragen ist bewusst:</p>
 * <ul>
 *   <li>{@link #metalAt(float)} liefert die <b>diffuse</b> Grundfarbe des Barrens — sie bleibt
 *       immer dunkel, damit Phong-Licht und Schatten die Form lesbar halten.</li>
 *   <li>{@link #emissionAt(float)} liefert die <b>Glutfarbe</b>, die im Shader additiv
 *       aufgeschlagen wird (siehe {@code PhongMaterial.withEmission}).</li>
 *   <li>{@link #emissionStrengthAt(float)} liefert die <b>Stärke</b> mit gamma-artiger Kennlinie:
 *       niedrige Werte bleiben nahezu kaltes Metall, erst oben zündet die Glut.</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FForgeHeatRamp {

    /** Klassische Schmiedehitze: kaltes Stahlgrau → Kirschrot → Orange → Gelbweiß. */
    FORGE(new float[] { 0f, 0.22f, 0.48f, 0.74f, 1f },
            new Color[] {
                new Color(0x2A, 0x2E, 0x34),
                new Color(0x5A, 0x18, 0x10),
                new Color(0xB8, 0x22, 0x0C),
                new Color(0xFF, 0x7A, 0x18),
                new Color(0xFF, 0xEA, 0xB0)
            }, 2.10f, 1.05f),

    /** Gedämpfte Restglut: bleibt im roten Bereich, wird nie gelbweiß. */
    EMBER(new float[] { 0f, 0.35f, 0.72f, 1f },
            new Color[] {
                new Color(0x22, 0x25, 0x2A),
                new Color(0x63, 0x16, 0x08),
                new Color(0xC6, 0x3A, 0x08),
                new Color(0xFF, 0x9A, 0x2E)
            }, 2.40f, 0.85f),

    /** Laboratory-Dark-Variante: Weinrot → Türkis → kaltes Weiß statt Feuerfarben. */
    PLASMA(new float[] { 0f, 0.30f, 0.68f, 1f },
            new Color[] {
                new Color(0x1B, 0x25, 0x30),
                new Color(0x8B, 0x00, 0x24),
                new Color(0x00, 0xB5, 0xAD),
                new Color(0xC4, 0xFF, 0xFB)
            }, 1.85f, 1.00f);

    private final float[] stops;
    private final Color[] colors;
    /** Gamma der Leuchtkennlinie: höher = später zündende Glut. */
    private final float gamma;
    /** Maximale Emissionsstärke bei t = 1. */
    private final float peak;

    FForgeHeatRamp(float[] stops, Color[] colors, float gamma, float peak) {
        this.stops = stops;
        this.colors = colors;
        this.gamma = gamma;
        this.peak = peak;
    }

    /** Rohe Rampenfarbe an Position {@code t} (0..1), linear zwischen den Stützstellen. */
    public Color colorAt(float t) {
        float p = clamp01(t);
        for (int i = 0; i < stops.length - 1; i++) {
            if (p <= stops[i + 1]) {
                float span = stops[i + 1] - stops[i];
                float f = span <= 1e-6f ? 0f : (p - stops[i]) / span;
                return lerp(colors[i], colors[i + 1], f);
            }
        }
        return colors[colors.length - 1];
    }

    /**
     * Diffuse Grundfarbe des Barrens: dunkles Metall, nur leicht in Richtung Glutfarbe
     * getönt. Bewusst gedeckt — die eigentliche Helligkeit kommt aus der Emission, sonst
     * würde der Barren flach und die Phong-Schattierung unlesbar.
     */
    public Color metalAt(float t) {
        Color ramp = colorAt(t);
        float mix = 0.10f + 0.30f * clamp01(t);
        return lerp(new Color(0x33, 0x37, 0x3E), ramp, mix);
    }

    /**
     * Glutfarbe für den Emissions-Term. Gegenüber {@link #colorAt(float)} leicht in
     * Richtung Weiß gezogen, damit die heißesten Barren im additiven Aufschlag nicht
     * in reines Rot clippen.
     */
    public Color emissionAt(float t) {
        float p = clamp01(t);
        return lerp(colorAt(p), Color.WHITE, 0.18f * p * p);
    }

    /**
     * Leuchtstärke mit Gamma-Kennlinie: {@code 0} bei {@code t = 0} (kaltes Metall),
     * {@link #peak} bei {@code t = 1}.
     */
    public float emissionStrengthAt(float t) {
        return peak * (float) Math.pow(clamp01(t), gamma);
    }

    /** Farbe für Halo/Funken im 2D-Overlay — hellste, gesättigte Variante der Rampe. */
    public Color glowAt(float t) {
        return lerp(colorAt(clamp01(t)), Color.WHITE, 0.30f);
    }

    private static Color lerp(Color a, Color b, float f) {
        float g = clamp01(f);
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * g),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * g),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * g));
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
