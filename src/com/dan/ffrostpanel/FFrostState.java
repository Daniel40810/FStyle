package com.dan.ffrostpanel;

/**
 * Zustand der Vereisung eines {@link FFrostPanel}.
 *
 * <p>Der Ablauf ist ein Kreis: {@link #CLEAR} &rarr; {@link #FREEZING} &rarr;
 * {@link #FROZEN} &rarr; {@link #THAWING} &rarr; {@link #CLEAR}. Jeder Wechsel
 * meldet sich über {@link FFrostPanelListener#stateChanged}.</p>
 *
 * @author com.dan
 */
public enum FFrostState {

    /** Klar &mdash; die Scheibe ist frei, der Inhalt voll bedienbar. */
    CLEAR("Klar"),

    /** Es friert an &mdash; Kristalle wachsen über die Fläche. */
    FREEZING("Friert an"),

    /** Zugefroren &mdash; der Inhalt liegt hinter Eis, Eingaben sind gesperrt. */
    FROZEN("Zugefroren"),

    /** Es taut &mdash; ein Loch frisst sich von der Auftaustelle nach außen. */
    THAWING("Taut auf");

    private final String displayName;

    FFrostState(String displayName) {
        this.displayName = displayName;
    }

    /** {@code true}, solange sich etwas bewegt. */
    public boolean isTransition() {
        return this == FREEZING || this == THAWING;
    }

    /** {@code true}, wenn Eis auf der Scheibe liegt (auch während des Wachsens). */
    public boolean hasIce() {
        return this != CLEAR;
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
