package com.dan.fconstellationtree;

/**
 * Wann Sternnamen eingeblendet werden.
 *
 * <p>Bei vielen Knoten wird eine dauerhaft beschriftete Karte schnell zur
 * Textwüste &mdash; daher ist {@link #HOVER_AND_ZOOM} die Voreinstellung.</p>
 *
 * @author com.dan
 */
public enum FLabelPolicy {

    /** Keine Beschriftung. */
    NEVER("Nie"),

    /** Nur der Stern unter dem Mauszeiger und der ausgewählte Stern. */
    HOVER("Nur bei Hover"),

    /**
     * Wie {@link #HOVER}, zusätzlich alle Sterne, sobald der Zoom über
     * {@code labelZoomThreshold} liegt.
     */
    HOVER_AND_ZOOM("Hover + ab Zoomstufe"),

    /** Immer alle Sterne beschriften. */
    ALWAYS("Immer");

    private final String label;

    FLabelPolicy(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }
}
