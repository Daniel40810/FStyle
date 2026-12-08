package com.dan.fhelixinput;

/**
 * Feldtyp für ein Helix-Eingabefeld.
 */
public enum FHelixFieldType {

    TEXT("Text"),
    NUMBER("Zahl"),
    COMBO("Auswahl"),
    DATE("Datum");

    private final String label;

    FHelixFieldType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
