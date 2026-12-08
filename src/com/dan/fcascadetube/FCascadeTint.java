package com.dan.fcascadetube;

import java.awt.Color;

/**
 * Farbgebung der Flüssigkeitsschichten in {@link FCascadeTube}.
 *
 * <p>Die Rampe wird über die Position einer Schicht im Röhrchen ausgewertet
 * (0&nbsp;=&nbsp;unterste, 1&nbsp;=&nbsp;oberste), sodass ein Röhrchen wie eine
 * geschichtete Lösung wirkt. Jeder Wert entspricht einer gebräuchlichen
 * Laborsituation.</p>
 *
 * @author com.dan
 */
public enum FCascadeTint {

    /** Bunte Reagenzlösungen: tiefblau &rarr; türkis &rarr; grün &rarr; gelb. */
    REAGENT("Reagenz"),

    /** Universalindikator: rot &rarr; orange &rarr; grün &rarr; blau &rarr; violett. */
    INDICATOR("Indikator"),

    /** Mineralische Lösungen: kupfergrün &rarr; ocker &rarr; rostrot. */
    MINERAL("Mineral"),

    /** Laboratory-Dark-Hausfarbe: weinrot &rarr; türkis. */
    HOUSE("Haus"),

    /** Einfarbig türkis, nur über die Helligkeit moduliert. */
    MONO("Mono");

    private final String label;

    FCascadeTint(String label) { this.label = label; }

    /** Kurzbezeichnung für Anzeigen und Legenden. */
    public String getLabel() { return label; }

    /** Farbe an der normierten Schichtposition {@code t} (0 = unten, 1 = oben). */
    public Color colorAt(double t) {
        switch (this) {
            case REAGENT:   return ramp(t, REAGENT_STOPS);
            case INDICATOR: return ramp(t, INDICATOR_STOPS);
            case MINERAL:   return ramp(t, MINERAL_STOPS);
            case MONO:      return ramp(t, MONO_STOPS);
            case HOUSE:
            default:        return ramp(t, HOUSE_STOPS);
        }
    }

    /** Farbe des Tropfens, der zur nächsten Ebene läuft. */
    public Color dropColor() {
        switch (this) {
            case INDICATOR: return new Color(0x7A, 0xE8, 0xA0);
            case MINERAL:   return new Color(0xE4, 0xBC, 0x72);
            case MONO:      return new Color(0x9C, 0xF2, 0xEA);
            case REAGENT:
            case HOUSE:
            default:        return new Color(0x7A, 0xE8, 0xE0);
        }
    }

    // ============================================================ Rampen

    private static final Color[] REAGENT_STOPS = {
        new Color(0x10, 0x3A, 0x6E), new Color(0x14, 0x7C, 0xA8),
        new Color(0x2A, 0xB8, 0xC8), new Color(0x4C, 0xC8, 0x8A),
        new Color(0xC8, 0xD8, 0x54)
    };

    private static final Color[] INDICATOR_STOPS = {
        new Color(0xC8, 0x2A, 0x2A), new Color(0xE0, 0x8A, 0x24),
        new Color(0x5C, 0xB8, 0x4C), new Color(0x2A, 0x74, 0xC8),
        new Color(0x7A, 0x3A, 0xB8)
    };

    private static final Color[] MINERAL_STOPS = {
        new Color(0x1E, 0x6B, 0x5A), new Color(0x3F, 0x9C, 0x74),
        new Color(0xB0, 0xA0, 0x48), new Color(0xC8, 0x74, 0x30),
        new Color(0x9C, 0x38, 0x24)
    };

    private static final Color[] HOUSE_STOPS = {
        new Color(0x4D, 0x00, 0x10), new Color(0x8B, 0x00, 0x24),
        new Color(0x6B, 0x4A, 0x66), new Color(0x00, 0xB5, 0xAD),
        new Color(0x9C, 0xF2, 0xEA)
    };

    private static final Color[] MONO_STOPS = {
        new Color(0x0A, 0x3A, 0x38), new Color(0x00, 0x7A, 0x74),
        new Color(0x00, 0xB5, 0xAD), new Color(0x5C, 0xD8, 0xD0),
        new Color(0xB8, 0xF4, 0xEE)
    };

    private static Color ramp(double t, Color[] stops) {
        double x = clamp01(t) * (stops.length - 1);
        int i = (int) Math.floor(x);
        if (i >= stops.length - 1) return stops[stops.length - 1];
        double f = x - i;
        Color a = stops[i], b = stops[i + 1];
        return new Color(
                lerp(a.getRed(),   b.getRed(),   f),
                lerp(a.getGreen(), b.getGreen(), f),
                lerp(a.getBlue(),  b.getBlue(),  f));
    }

    private static int lerp(int a, int b, double f) {
        int v = (int) Math.round(a + (b - a) * f);
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    @Override
    public String toString() { return label; }
}
