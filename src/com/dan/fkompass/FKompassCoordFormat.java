package com.dan.fkompass;

/**
 * Anzeigeformat für die Koordinaten-Zeile unter dem Kompass-Ring.
 */
public enum FKompassCoordFormat {

    /** z. B. "52.521° N" */
    DECIMAL("Dezimalgrad"),
    /** z. B. "52°31'14.09\"N" */
    DMS("Grad/Minuten/Sekunden"),
    /** z. B. "Zone 32N   E 512345  N 5803210" (vereinfachte UTM/WGS84-Projektion) */
    UTM("UTM");

    private final String label;

    FKompassCoordFormat(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
