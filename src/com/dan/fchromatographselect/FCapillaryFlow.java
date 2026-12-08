package com.dan.fchromatographselect;

/**
 * Laufrichtung der Entwicklung in {@link FChromatographSelect}.
 *
 * <p>{@link #ASCENDING} entspricht der klassischen aufsteigenden
 * Dünnschichtchromatographie: die Basislinie liegt unten, das Laufmittel steigt
 * durch Kapillarkraft nach oben. {@link #DESCENDING} dreht die Säule um &mdash;
 * die Basislinie liegt oben und die Front läuft nach unten.</p>
 *
 * @author com.dan
 */
public enum FCapillaryFlow {

    /** Basislinie unten, Front steigt nach oben. */
    ASCENDING("Aufsteigend"),

    /** Basislinie oben, Front läuft nach unten. */
    DESCENDING("Absteigend");

    private final String label;

    FCapillaryFlow(String label) { this.label = label; }

    /** Kurzbezeichnung für Anzeigen. */
    public String getLabel() { return label; }

    /** {@code true} für {@link #ASCENDING}. */
    public boolean isAscending() { return this == ASCENDING; }

    @Override
    public String toString() { return label; }
}
