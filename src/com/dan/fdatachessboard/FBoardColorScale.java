package com.dan.fdatachessboard;

import com.dan.fstyle.FColors;

import java.awt.Color;

/**
 * Wie der Datenwert einer Figur auf ihre Farbe abgebildet wird. Die Höhe kodiert den Wert
 * ohnehin; die Farbe ist die redundante, aber schnell lesbare zweite Kodierung — besonders
 * wichtig, wenn die Kamera flach steht und Höhenunterschiede perspektivisch schrumpfen.
 *
 * @author com.dan
 */
public enum FBoardColorScale {

    /** Einfarbige Rampe {@code low → high}: klassisch für Heatmaps mit positivem Wertebereich. */
    SEQUENTIAL("Sequenziell"),

    /**
     * Divergierend um einen Nullpunkt: negative Werte laufen nach {@code low}, positive nach
     * {@code high}, um die Mitte herum entsättigt. Der Standard für Korrelationsmatrizen.
     */
    DIVERGING("Divergierend"),

    /** Alle Figuren in {@code high}: die Unterscheidung trägt allein Höhe und Material. */
    UNIFORM("Einfarbig");

    private final String displayName;

    FBoardColorScale(String displayName) {
        this.displayName = displayName;
    }

    /** Anzeigename für Legende und Property-Sheet. */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Bildet einen Datenwert auf eine Farbe ab.
     *
     * @param value der Datenwert
     * @param min kleinster Wert des Datensatzes
     * @param max größter Wert des Datensatzes
     * @param low Farbe für das untere Ende der Rampe
     * @param mid Farbe für die Mitte (nur bei {@link #DIVERGING} genutzt)
     * @param high Farbe für das obere Ende der Rampe
     */
    public Color colorFor(double value, double min, double max, Color low, Color mid, Color high) {
        switch (this) {
            case UNIFORM:
                return high;
            case DIVERGING: {
                double extent = Math.max(Math.abs(min), Math.abs(max));
                if (extent <= 0d) {
                    return mid;
                }
                double t = value / extent; // -1 .. +1
                if (t >= 0d) {
                    return FColors.blend(mid, high, (float) Math.min(1d, t));
                }
                return FColors.blend(mid, low, (float) Math.min(1d, -t));
            }
            case SEQUENTIAL:
            default: {
                double span = max - min;
                float t = span <= 0d ? 0.5f : (float) ((value - min) / span);
                return FColors.blend(low, high, Math.max(0f, Math.min(1f, t)));
            }
        }
    }
}
