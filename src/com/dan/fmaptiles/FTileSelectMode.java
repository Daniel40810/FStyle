package com.dan.fmaptiles;

/**
 * Auswahl-Interaktionsmodus der {@link FMapTileSelector}-Komponente.
 */
public enum FTileSelectMode {

    /** Klick/Drag zieht ein rechteckiges Auswahlgebiet auf (typisch für Cache-Bereiche). */
    RECTANGLE("Rechteck-Auswahl"),
    /** Jeder Klick schaltet genau eine Kachel um (An/Aus), kein Rubber-Band. */
    TOGGLE("Einzel-Umschalten");

    private final String label;

    FTileSelectMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
