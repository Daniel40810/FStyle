package com.dan.fspectrumpicker;

import java.awt.Color;

/**
 * Farbverlauf des Spektralbalkens der {@link FSpectrumPicker}.
 *
 * <p>{@link #SPECTRAL} rechnet echte Wellenlängen in sichtbare Farben um
 * (Näherung nach Bruton, inklusive Intensitätsabfall an den Bereichsrändern);
 * die übrigen Paletten sind rein ästhetische Farbrampen für Daten <em>ohne</em>
 * physikalische Wellenlänge.</p>
 *
 * <p>{@link #colorAt(double)} erwartet eine normierte Position {@code 0..1} auf
 * der Skala, {@link #colorForWavelength(double)} eine Wellenlänge in nm.</p>
 *
 * @author com.dan
 */
public enum FSpectrumPalette {

    /** Physikalisch motiviert: Wellenlänge &rarr; sichtbare Spektralfarbe. */
    SPECTRAL("Spektral"),

    /** Schwarzkörper-artig: dunkelrot &rarr; orange &rarr; gelb &rarr; weiß. */
    THERMAL("Thermisch"),

    /** Kalt: tiefblau &rarr; türkis &rarr; hellgrün. */
    ICE("Eis"),

    /** Laboratory-Dark-Hausfarbe: weinrot &rarr; türkis. */
    HOUSE("Haus"),

    /** Einfarbig türkis, nur über die Helligkeit moduliert. */
    MONO("Mono");

    private final String label;

    FSpectrumPalette(String label) { this.label = label; }

    /** Kurzbezeichnung für Anzeigen und Legenden. */
    public String getLabel() { return label; }

    /**
     * Farbe an der normierten Position {@code t} (0 = linker Rand, 1 = rechter).
     * Für {@link #SPECTRAL} wird {@code t} auf 380&ndash;750&nbsp;nm abgebildet.
     */
    public Color colorAt(double t) {
        t = clamp01(t);
        switch (this) {
            case SPECTRAL: return colorForWavelength(380.0 + t * 370.0);
            case THERMAL:  return ramp(t, THERMAL_STOPS);
            case ICE:      return ramp(t, ICE_STOPS);
            case HOUSE:    return ramp(t, HOUSE_STOPS);
            case MONO:
            default: {
                int v = (int) Math.round(60 + 195 * t);
                return new Color(clampByte((int) (v * 0.10)), clampByte(v), clampByte((int) (v * 0.92)));
            }
        }
    }

    /**
     * Sichtbare Farbe einer Wellenlänge in nm.
     *
     * <p>Außerhalb von 380&ndash;780&nbsp;nm wird auf die jeweilige Randfarbe
     * geklemmt und stark abgedunkelt &mdash; UV und IR sind für das Auge dunkel,
     * bleiben so aber auf der Skala sichtbar.</p>
     */
    public static Color colorForWavelength(double nm) {
        double r, g, b;

        if (nm < 380.0) {
            double f = clamp01((nm - 300.0) / 80.0) * 0.55 + 0.10;
            return scaled(0.42, 0.0, 0.62, f);
        } else if (nm < 440.0) {
            r = -(nm - 440.0) / 60.0; g = 0.0; b = 1.0;
        } else if (nm < 490.0) {
            r = 0.0; g = (nm - 440.0) / 50.0; b = 1.0;
        } else if (nm < 510.0) {
            r = 0.0; g = 1.0; b = -(nm - 510.0) / 20.0;
        } else if (nm < 580.0) {
            r = (nm - 510.0) / 70.0; g = 1.0; b = 0.0;
        } else if (nm < 645.0) {
            r = 1.0; g = -(nm - 645.0) / 65.0; b = 0.0;
        } else if (nm <= 780.0) {
            r = 1.0; g = 0.0; b = 0.0;
        } else {
            double f = 0.62 - clamp01((nm - 780.0) / 900.0) * 0.50;
            return scaled(0.70, 0.10, 0.06, Math.max(0.10, f));
        }

        // Intensitätsabfall an den Rändern des sichtbaren Bereichs
        double f;
        if (nm < 420.0)      f = 0.30 + 0.70 * (nm - 380.0) / 40.0;
        else if (nm > 700.0) f = 0.30 + 0.70 * (780.0 - nm) / 80.0;
        else                 f = 1.0;

        return scaled(r, g, b, f);
    }

    // ============================================================ Rampen

    private static final Color[] THERMAL_STOPS = {
        new Color(0x2A, 0x00, 0x08), new Color(0x8B, 0x00, 0x24),
        new Color(0xE0, 0x4E, 0x10), new Color(0xFF, 0xB0, 0x30),
        new Color(0xFF, 0xF2, 0xC0)
    };

    private static final Color[] ICE_STOPS = {
        new Color(0x06, 0x12, 0x38), new Color(0x11, 0x4E, 0xA8),
        new Color(0x2A, 0xB8, 0xD8), new Color(0x7A, 0xE8, 0xE0),
        new Color(0xDC, 0xFF, 0xF4)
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
                clampByte((int) Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * f)),
                clampByte((int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * f)),
                clampByte((int) Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * f)));
    }

    private static Color scaled(double r, double g, double b, double f) {
        // Gamma 0.8 – so bleiben die Randbereiche noch erkennbar
        return new Color(
                clampByte((int) Math.round(255 * Math.pow(clamp01(r) * f, 0.80))),
                clampByte((int) Math.round(255 * Math.pow(clamp01(g) * f, 0.80))),
                clampByte((int) Math.round(255 * Math.pow(clamp01(b) * f, 0.80))));
    }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static int clampByte(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    @Override
    public String toString() { return label; }
}
