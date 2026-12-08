package com.dan.fspectrometer;

import java.awt.Color;

/**
 * Farbgebung des Spektrums.
 *
 * <p>{@link #TRUE_COLOR} ist der Normalfall und rechnet jede Farbe aus der
 * Wellenlänge aus. Die übrigen Modi ersetzen die Physik durch eine Skala
 * &mdash; nützlich, wenn die Komponente Daten statt Licht zeigt oder wenn ein
 * Screenshot in Graustufen lesbar bleiben muss.</p>
 *
 * @author com.dan
 */
public enum FSpectrumTint {

    /** Echtfarben aus der Wellenlänge. */
    TRUE_COLOR("Echtfarbe"),

    /** Hausfarben: Weinrot &rarr; Türkis über den Spektralbereich. */
    F_STYLE("F-Style"),

    /** Glühfarben: schwarz &rarr; rot &rarr; gelb &rarr; weiß. */
    HEAT("Glühfarben"),

    /** Graustufen. */
    MONO("Graustufen");

    private final String displayName;

    FSpectrumTint(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Farbe für eine Wellenlänge innerhalb des dargestellten Bereichs.
     *
     * @param nm        Wellenlänge in Nanometern
     * @param lo        linkes Ende des dargestellten Bereichs
     * @param hi        rechtes Ende des dargestellten Bereichs
     * @param intensity Helligkeitsfaktor 0..1
     */
    public Color colorFor(double nm, double lo, double hi, double intensity) {
        double k = FWavelength.clamp(intensity, 0, 1);
        switch (this) {
            case F_STYLE: {
                double t = position(nm, lo, hi);
                Color c = ramp(t,
                        new Color(0x6E, 0x00, 0x20), new Color(0x8B, 0x00, 0x24),
                        new Color(0x00, 0xB5, 0xAD), new Color(0xEA, 0xFB, 0xFF));
                return scale(c, k);
            }
            case HEAT: {
                double t = position(nm, lo, hi);
                Color c = ramp(t,
                        new Color(0x2A, 0x00, 0x00), new Color(0xC8, 0x28, 0x00),
                        new Color(0xFF, 0xC8, 0x20), new Color(0xFF, 0xFF, 0xF0));
                return scale(c, k);
            }
            case MONO: {
                double t = position(nm, lo, hi);
                int v = (int) Math.round(40 + 215 * t);
                return scale(new Color(v, v, v), k);
            }
            case TRUE_COLOR:
            default:
                return FWavelength.toColor(nm, k);
        }
    }

    private static double position(double nm, double lo, double hi) {
        if (Math.abs(hi - lo) < 1e-9) return 0.5;
        return FWavelength.clamp((nm - lo) / (hi - lo), 0, 1);
    }

    private static Color ramp(double t, Color c0, Color c1, Color c2, Color c3) {
        double seg = FWavelength.clamp(t, 0, 1) * 3.0;
        int i = (int) seg;
        if (i > 2) i = 2;
        float f = (float) (seg - i);
        Color a = (i == 0) ? c0 : (i == 1 ? c1 : c2);
        Color b = (i == 0) ? c1 : (i == 1 ? c2 : c3);
        return lerp(a, b, f);
    }

    private static Color lerp(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    private static Color scale(Color c, double k) {
        return new Color(
                (int) Math.round(c.getRed() * k),
                (int) Math.round(c.getGreen() * k),
                (int) Math.round(c.getBlue() * k));
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
