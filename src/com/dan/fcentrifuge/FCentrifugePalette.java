package com.dan.fcentrifuge;

import java.awt.Color;

/**
 * Einfärbung der Phasen nach Dichte.
 *
 * <p>Wo eine {@link FFraction} keine eigene Farbe mitbringt, entscheidet die
 * Palette: leichte Phasen bekommen das eine Ende der Skala, schwere das andere.
 * So bleibt ein Röhrchen auch ohne Beschriftung lesbar &mdash; oben leicht,
 * unten schwer.</p>
 *
 * @author com.dan
 */
public enum FCentrifugePalette {

    /** Hausfarben: Türkis (leicht) nach Weinrot (schwer). */
    F_STYLE("F-Style",
            new Color(0x00, 0xE0, 0xD4), new Color(0x00, 0xB5, 0xAD),
            new Color(0xB3, 0x00, 0x1B), new Color(0x5A, 0x00, 0x14)),

    /** Blutbank: Plasma, Buffy Coat, Erythrozyten. */
    BLOOD("Blutbank",
            new Color(0xF2, 0xDF, 0x8A), new Color(0xE8, 0xE2, 0xD0),
            new Color(0xC0, 0x2A, 0x2A), new Color(0x7A, 0x10, 0x18)),

    /** Dichteskala: kühles Blau nach warmem Rot. */
    DENSITY("Dichteskala",
            new Color(0x6E, 0xC8, 0xFF), new Color(0x4A, 0xE0, 0xB0),
            new Color(0xFF, 0xB0, 0x20), new Color(0xE5, 0x39, 0x35)),

    /** Graustufen. */
    MONO("Graustufen",
            new Color(0xE6, 0xEC, 0xF5), new Color(0xB4, 0xBE, 0xCA),
            new Color(0x78, 0x84, 0x92), new Color(0x3A, 0x42, 0x4C));

    private final String displayName;
    private final Color  light;
    private final Color  midLight;
    private final Color  midHeavy;
    private final Color  heavy;

    FCentrifugePalette(String displayName, Color light, Color midLight,
                       Color midHeavy, Color heavy) {
        this.displayName = displayName;
        this.light    = light;
        this.midLight = midLight;
        this.midHeavy = midHeavy;
        this.heavy    = heavy;
    }

    /**
     * Farbe für eine Dichte innerhalb des vorkommenden Bereichs.
     *
     * @param density Dichte der Phase
     * @param lo      kleinste Dichte im Röhrchen
     * @param hi      größte Dichte im Röhrchen
     */
    public Color colorFor(double density, double lo, double hi) {
        double t;
        if (Math.abs(hi - lo) < 1e-9) {
            t = 0.5;
        } else {
            t = (density - lo) / (hi - lo);
        }
        return ramp(t);
    }

    /** Farbe für eine normierte Lage 0 (leicht) bis 1 (schwer). */
    public Color ramp(double t) {
        double v = t < 0 ? 0 : (t > 1 ? 1 : t);
        double seg = v * 3.0;
        int i = (int) seg;
        if (i > 2) i = 2;
        float f = (float) (seg - i);
        Color a = (i == 0) ? light : (i == 1 ? midLight : midHeavy);
        Color b = (i == 0) ? midLight : (i == 1 ? midHeavy : heavy);
        return lerp(a, b, f);
    }

    /** Leitfarbe für Rahmen, Auswahl und Anzeige. */
    public Color getAccent() { return midLight; }

    private static Color lerp(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
