package com.dan.fconstellationtree;

/**
 * Bestimmt die <b>Ruhelage</b> der Federn im {@link FConstellationTree}.
 *
 * <p>Die Physik läuft immer; dieses Enum legt nur fest, wohin die Anker-Federn
 * ziehen. Damit bleibt die Karte lebendig, ohne unlesbar zu driften.</p>
 *
 * @author com.dan
 */
public enum FStarLayout {

    /**
     * Radial um die Wurzel: jede Ebene ein Ring, Geschwister nach Blattgewicht
     * über einen Winkelsektor verteilt. Hierarchie bleibt klar lesbar.
     */
    RADIAL("Radial"),

    /**
     * Wie {@link #RADIAL}, aber jede Ebene bekommt zusätzlich einen festen
     * Winkelversatz &mdash; die Ringe wirken verschraubt statt strahlenförmig.
     */
    SPIRAL("Spiralig"),

    /**
     * Keine Ankerfedern: nur Kantenfedern und Abstoßung bestimmen die Lage.
     * Sehr organisch, dafür ohne garantierte Lesbarkeit.
     */
    FREE("Frei");

    private final String label;

    FStarLayout(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    /** {@code true}, wenn Ankerfedern zu einer berechneten Ruhelage ziehen. */
    public boolean hasAnchors() { return this != FREE; }

    @Override
    public String toString() { return label; }
}
