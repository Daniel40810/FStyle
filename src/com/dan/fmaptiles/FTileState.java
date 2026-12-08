package com.dan.fmaptiles;

/**
 * Cache-Zustand einer einzelnen Kachel. Feste Auswahlmenge → Enum
 * (nicht int-Konstanten), damit die Komponente/Palette typsicher bleibt.
 */
public enum FTileState {

    /** Unbekannt / noch nicht geprüft. */
    NONE("Unbekannt"),
    /** Bereits lokal im Cache vorhanden. */
    CACHED("Im Cache"),
    /** Für den nächsten Download vorgemerkt (vom Nutzer ausgewählt). */
    SELECTED("Ausgewählt"),
    /** Download angestoßen, noch nicht abgeschlossen. */
    QUEUED("Wird geladen"),
    /** Download fehlgeschlagen. */
    ERROR("Fehler");

    private final String label;

    FTileState(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
