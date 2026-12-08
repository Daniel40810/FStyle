package com.dan.fdatachessboard;

/**
 * Wie der Datenwert einer Figur auf ihre Höhe abgebildet wird.
 *
 * <p>Die Unterscheidung ist bei vorzeichenbehafteten Daten entscheidend: Bei einer
 * Korrelationsmatrix wäre eine lineare Abbildung irreführend, weil {@code r = -0.9} — ein
 * <em>starker</em> Zusammenhang — als niedrigste Figur des Bretts erschiene. {@link #MAGNITUDE}
 * überlässt das Vorzeichen der Farbskala und lässt die Höhe den Betrag zeigen.</p>
 *
 * @author com.dan
 */
public enum FBoardHeightMode {

    /** Linear von {@code minValue} (niedrigste Figur) bis {@code maxValue} (höchste Figur). */
    VALUE("Wert"),

    /** Betrag: {@code |value|} relativ zum größten vorkommenden Betrag. Vorzeichen zeigt die Farbe. */
    MAGNITUDE("Betrag");

    private final String displayName;

    FBoardHeightMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return normierter Höhenanteil 0..1
     */
    public float normalize(double value, double min, double max) {
        switch (this) {
            case MAGNITUDE: {
                double extent = Math.max(Math.abs(min), Math.abs(max));
                if (extent <= 0d) {
                    return 0f;
                }
                return (float) Math.min(1d, Math.abs(value) / extent);
            }
            case VALUE:
            default: {
                double span = max - min;
                if (span <= 0d) {
                    return 0.5f;
                }
                return (float) ((value - min) / span);
            }
        }
    }
}
