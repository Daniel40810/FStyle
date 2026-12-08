package com.dan.fchromatograph;

/**
 * Phasen eines Gel-Laufs im {@link FChromatograph}.
 *
 * <p>Der Ablauf ist streng sequentiell:
 * {@link #IDLE} &rarr; {@link #LOADING} &rarr; {@link #RUNNING} &rarr;
 * {@link #STAINING} &rarr; {@link #DONE}. Jeder Übergang meldet sich über
 * {@link FChromatographListener#phaseChanged}.</p>
 *
 * @author com.dan
 */
public enum FRunPhase {

    /** Gel liegt in der Kammer, nichts passiert. */
    IDLE("Bereit"),

    /** Proben tropfen nacheinander in die Taschen. */
    LOADING("Beladen"),

    /** Spannung liegt an, die Banden wandern. */
    RUNNING("Lauf"),

    /** Der Lauf ist beendet, die Färbung zieht durch das Gel. */
    STAINING("Färben"),

    /** Gel ist ausgewertet, alle Banden stehen. */
    DONE("Fertig");

    private final String displayName;

    FRunPhase(String displayName) {
        this.displayName = displayName;
    }

    /** Anzeigename für Statuszeile und Property-Sheet. */
    public String getDisplayName() { return displayName; }

    /** {@code true}, solange sich die Banden bewegen oder entwickeln. */
    public boolean isActive() {
        return this == LOADING || this == RUNNING || this == STAINING;
    }

    @Override
    public String toString() { return displayName; }
}
