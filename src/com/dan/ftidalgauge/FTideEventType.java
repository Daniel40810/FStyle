package com.dan.ftidalgauge;

/**
 * Art einer Gezeiten-Extremstelle.
 *
 * @author com.dan
 */
public enum FTideEventType {

    /** Hochwasser (lokales Maximum der Tidenkurve). */
    HIGH_WATER("HW", "Hochwasser"),

    /** Niedrigwasser (lokales Minimum der Tidenkurve). */
    LOW_WATER("NW", "Niedrigwasser");

    private final String shortLabel;
    private final String displayName;

    FTideEventType(String shortLabel, String displayName) {
        this.shortLabel = shortLabel;
        this.displayName = displayName;
    }

    /** Kurzk&uuml;rzel f&uuml;r die Beschriftung an der Marke ("HW" / "NW"). */
    public String getShortLabel() { return shortLabel; }

    /** Ausgeschriebener Name. */
    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
