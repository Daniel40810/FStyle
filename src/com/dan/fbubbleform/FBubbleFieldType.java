package com.dan.fbubbleform;

/**
 * Feldtyp für ein FBubbleForm-Eingabefeld.
 */
public enum FBubbleFieldType {

    TEXT("Text"),
    NUMBER("Zahl"),
    COMBO("Auswahl"),
    DATE("Datum");

    private final String label;

    FBubbleFieldType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
