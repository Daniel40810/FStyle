package com.dan.forbitmenu;

/**
 * Verteilungsmodus der Satelliten auf der Umlaufbahn.
 *
 * <p>Palette-freundlich: NetBeans erzeugt für Enum-Properties automatisch ein
 * Dropdown im Property-Sheet.</p>
 *
 * @author com.dan
 */
public enum FOrbitLayout {

    /** Voller Kreis &mdash; gleichmäßig über 360°. */
    RING("Vollkreis"),

    /** Halbkreis nach oben &mdash; für Menüs am unteren Fensterrand. */
    ARC_UP("Halbkreis oben"),

    /** Halbkreis nach unten. */
    ARC_DOWN("Halbkreis unten"),

    /** Viertelkreis nach rechts-oben &mdash; für Ecken-Menüs. */
    QUADRANT("Viertelkreis"),

    /** Spirale: der Radius wächst mit dem Index (verspielt, ungleiche Bahnen). */
    SPIRAL("Spirale"),

    /**
     * Doppelring: die ersten Items liegen innen, der Rest außen &mdash;
     * automatisch ab {@code > 8} Items sinnvoll.
     */
    DOUBLE_RING("Doppelring");

    private final String label;

    FOrbitLayout(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    /** Startwinkel der Verteilung in Radiant (0 = rechts, gegen den Uhrzeigersinn). */
    public double startAngle() {
        switch (this) {
            case ARC_UP:   return Math.PI;
            case ARC_DOWN: return 0.0;
            case QUADRANT: return -Math.PI / 2.0;
            default:       return -Math.PI / 2.0;   // oben beginnen
        }
    }

    /** Überstrichener Winkel in Radiant. */
    public double sweepAngle() {
        switch (this) {
            case ARC_UP:
            case ARC_DOWN: return Math.PI;
            case QUADRANT: return Math.PI / 2.0;
            default:       return Math.PI * 2.0;
        }
    }

    /** {@code true}, wenn der letzte Platz mit dem ersten zusammenfällt. */
    public boolean isClosed() {
        return this == RING || this == SPIRAL || this == DOUBLE_RING;
    }

    @Override
    public String toString() { return label; }
}
