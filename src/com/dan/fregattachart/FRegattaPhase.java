package com.dan.fregattachart;

/** Lebenszyklus eines Boots im Rennen. */
public enum FRegattaPhase {

    /** Noch nicht gestartet bzw. Wert 0. */
    IDLE("Start"),
    /** Unterwegs auf der Bahn. */
    SAILING("Auf Kurs"),
    /** Zieleinlauf läuft gerade — Einlauf-Animation aktiv. */
    FINISHING("Zieleinlauf"),
    /** Ziel erreicht, Animation abgeklungen. */
    FINISHED("Im Ziel");

    private final String displayName;

    FRegattaPhase(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
