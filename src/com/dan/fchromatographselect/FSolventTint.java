package com.dan.fchromatographselect;

import java.awt.Color;

/**
 * Anfärbung der Banden in {@link FChromatographSelect} &mdash; das
 * chromatographische Gegenstück zu einer Farbpalette.
 *
 * <p>Jeder Wert entspricht einem gebräuchlichen Detektionsverfahren und liefert
 * eine dazu passende Farbrampe über den Retentionsfaktor {@code Rf}:
 * {@link #NATIVE} zeigt Eigenfarben eines echten Pflanzenextrakts,
 * {@link #UV_254} das kalte Löschbild unter der UV-Lampe, {@link #IODINE} die
 * braunen Iodkammer-Flecken, {@link #NINHYDRIN} das violette Aminosäure-Bild.
 * {@link #HOUSE} ist die Laboratory-Dark-Hausfarbe.</p>
 *
 * @author com.dan
 */
public enum FSolventTint {

    /** Eigenfarben, wie sie ein Blattfarbstoff-Extrakt zeigt. */
    NATIVE("Nativ"),

    /** Fluoreszenzlöschung unter 254&nbsp;nm: kaltes Blaugrün auf Dunkel. */
    UV_254("UV 254 nm"),

    /** Iodkammer: warme Braun- und Ockertöne. */
    IODINE("Iod"),

    /** Ninhydrin: violette bis purpurne Flecken. */
    NINHYDRIN("Ninhydrin"),

    /** Laboratory-Dark-Hausfarbe: weinrot &rarr; türkis. */
    HOUSE("Haus");

    private final String label;

    FSolventTint(String label) { this.label = label; }

    /** Kurzbezeichnung für Anzeigen und Legenden. */
    public String getLabel() { return label; }

    /**
     * Farbe für den normierten Retentionsfaktor {@code rf} (0 = Basislinie,
     * 1 = Laufmittelfront).
     */
    public Color colorAt(double rf) {
        switch (this) {
            case NATIVE:    return ramp(rf, NATIVE_STOPS);
            case UV_254:    return ramp(rf, UV_STOPS);
            case IODINE:    return ramp(rf, IODINE_STOPS);
            case NINHYDRIN: return ramp(rf, NINHYDRIN_STOPS);
            case HOUSE:
            default:        return ramp(rf, HOUSE_STOPS);
        }
    }

    /** Farbe des Laufmittels selbst (unterhalb der Front). */
    public Color solventColor() {
        switch (this) {
            case UV_254:    return new Color(0x14, 0x2C, 0x4A);
            case IODINE:    return new Color(0x3A, 0x2A, 0x14);
            case NINHYDRIN: return new Color(0x2A, 0x18, 0x38);
            case NATIVE:
            case HOUSE:
            default:        return new Color(0x14, 0x2E, 0x34);
        }
    }

    // ============================================================ Rampen

    /** Chlorophyll b → Chlorophyll a → Xanthophylle → Carotine. */
    private static final Color[] NATIVE_STOPS = {
        new Color(0x1E, 0x6B, 0x3A), new Color(0x3F, 0xA8, 0x4C),
        new Color(0xC9, 0xC2, 0x40), new Color(0xE8, 0xB0, 0x2A),
        new Color(0xE8, 0x6A, 0x1E)
    };

    private static final Color[] UV_STOPS = {
        new Color(0x0E, 0x3A, 0x52), new Color(0x18, 0x74, 0x8E),
        new Color(0x2A, 0xB8, 0xD8), new Color(0x7A, 0xE8, 0xE0),
        new Color(0xCC, 0xFA, 0xF2)
    };

    private static final Color[] IODINE_STOPS = {
        new Color(0x3A, 0x24, 0x10), new Color(0x6B, 0x42, 0x18),
        new Color(0x9C, 0x66, 0x22), new Color(0xC8, 0x8E, 0x38),
        new Color(0xE4, 0xBC, 0x72)
    };

    private static final Color[] NINHYDRIN_STOPS = {
        new Color(0x30, 0x10, 0x44), new Color(0x5C, 0x22, 0x7A),
        new Color(0x8E, 0x3A, 0xAE), new Color(0xB8, 0x62, 0xCE),
        new Color(0xE0, 0xA8, 0xE8)
    };

    private static final Color[] HOUSE_STOPS = {
        new Color(0x4D, 0x00, 0x10), new Color(0x8B, 0x00, 0x24),
        new Color(0x6B, 0x4A, 0x66), new Color(0x00, 0xB5, 0xAD),
        new Color(0x9C, 0xF2, 0xEA)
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
