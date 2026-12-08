package com.dan.fcardcarousel;

/**
 * Feldtyp für eine Karussell-Karte.
 */
public enum FCardFieldType {

    TEXT("Text"),
    NUMBER("Zahl"),
    COMBO("Auswahl"),
    DATE("Datum"),
    MULTILINE("Mehrzeilig");

    private final String label;

    FCardFieldType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
