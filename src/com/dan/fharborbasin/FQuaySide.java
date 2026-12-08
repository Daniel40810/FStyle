package com.dan.fharborbasin;

/**
 * Kai-Seite des Hafenbeckens. Das Becken verläuft entlang der Z-Achse, die Kais liegen
 * links und rechts davon.
 */
public enum FQuaySide {

    /** Westkai — negative X-Seite. */
    WEST("Westkai", -1),
    /** Ostkai — positive X-Seite. */
    EAST("Ostkai", 1);

    private final String label;
    private final int sign;

    FQuaySide(String label, int sign) {
        this.label = label;
        this.sign = sign;
    }

    /** Anzeigename für Tooltip und Beschriftung. */
    public String getLabel() {
        return label;
    }

    /** Vorzeichen der X-Richtung: -1 für {@link #WEST}, +1 für {@link #EAST}. */
    public int getSign() {
        return sign;
    }

    @Override
    public String toString() {
        return label;
    }
}
