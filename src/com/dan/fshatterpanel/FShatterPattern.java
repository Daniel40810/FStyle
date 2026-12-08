package com.dan.fshatterpanel;

/**
 * Verteilungsmuster der Voronoi-Saatpunkte und damit die Form der Glasscherben
 * in {@link FShatterPanel}.
 *
 * <p>Enums sind palette-freundlich: NetBeans erzeugt daraus automatisch ein
 * Dropdown im Property-Sheet.</p>
 *
 * @author com.dan
 */
public enum FShatterPattern {

    /** Gleichverteilt ueber die Flaeche &ndash; unregelmaessige, ruhige Scherben. */
    RANDOM("Zufall"),

    /**
     * Dicht um den Einschlagpunkt, nach aussen groeber werdend &ndash; sieht aus
     * wie echtes Sicherheitsglas nach einem Schlag. Standard.
     */
    RADIAL("Einschlag"),

    /** Raster mit Zufalls-Versatz &ndash; gleichmaessige Kachelgroessen. */
    GRID_JITTER("Raster"),

    /** Ringe und Speichen um den Einschlagpunkt &ndash; Spinnennetz-Bruch. */
    SPIDER_WEB("Spinnennetz");

    private final String displayName;

    FShatterPattern(String displayName) {
        this.displayName = displayName;
    }

    /** Anzeigename fuer UI und Property-Sheet. */
    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
