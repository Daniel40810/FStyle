package com.dan.fcarouseldial;

import java.awt.Color;

/**
 * Farbgebung der Skalenpositionen in {@link FCarouselDial}.
 *
 * <p>Die Rampe wird über die Position im Ring ausgewertet (0&nbsp;=&nbsp;erster
 * Eintrag, 1&nbsp;=&nbsp;letzter). Jeder Wert entspricht einem Gerätetyp mit
 * eigener Anmutung.</p>
 *
 * @author com.dan
 */
public enum FDialTint {

    /** Messgerät: kaltes Türkis über Blau bis Weiß. */
    INSTRUMENT("Messgerät"),

    /** Skalenlampe: warmes Bernstein über Orange bis Cremeweiß. */
    AMBER("Bernstein"),

    /** Oszilloskop: sattes Phosphorgrün. */
    PHOSPHOR("Phosphor"),

    /** Laboratory-Dark-Hausfarbe: weinrot &rarr; türkis. */
    HOUSE("Haus"),

    /** Einfarbig türkis, nur über die Helligkeit moduliert. */
    MONO("Mono");

    private final String label;

    FDialTint(String label) { this.label = label; }

    /** Kurzbezeichnung für Anzeigen und Legenden. */
    public String getLabel() { return label; }

    /** Farbe an der normierten Ringposition {@code t}. */
    public Color colorAt(double t) {
        switch (this) {
            case INSTRUMENT: return ramp(t, INSTRUMENT_STOPS);
            case AMBER:      return ramp(t, AMBER_STOPS);
            case PHOSPHOR:   return ramp(t, PHOSPHOR_STOPS);
            case MONO:       return ramp(t, MONO_STOPS);
            case HOUSE:
            default:         return ramp(t, HOUSE_STOPS);
        }
    }

    /** Farbe des Lichtstrahls auf der aktiven Position. */
    public Color beamColor() {
        switch (this) {
            case AMBER:    return new Color(0xFF, 0xD0, 0x80);
            case PHOSPHOR: return new Color(0xB4, 0xFF, 0xB0);
            case HOUSE:    return new Color(0xFF, 0xD9, 0x6B);
            case MONO:     return new Color(0xCC, 0xFA, 0xF2);
            case INSTRUMENT:
            default:       return new Color(0xEA, 0xFB, 0xFF);
        }
    }

    // ============================================================ Rampen

    private static final Color[] INSTRUMENT_STOPS = {
        new Color(0x0E, 0x3A, 0x52), new Color(0x18, 0x74, 0x8E),
        new Color(0x2A, 0xB8, 0xD8), new Color(0x7A, 0xE8, 0xE0),
        new Color(0xDC, 0xFF, 0xF4)
    };

    private static final Color[] AMBER_STOPS = {
        new Color(0x3A, 0x1E, 0x06), new Color(0x8E, 0x4C, 0x0E),
        new Color(0xD0, 0x86, 0x1A), new Color(0xF0, 0xB8, 0x44),
        new Color(0xFF, 0xEC, 0xC0)
    };

    private static final Color[] PHOSPHOR_STOPS = {
        new Color(0x06, 0x2A, 0x10), new Color(0x14, 0x6E, 0x28),
        new Color(0x2E, 0xB8, 0x44), new Color(0x7C, 0xE8, 0x78),
        new Color(0xD0, 0xFF, 0xC8)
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
