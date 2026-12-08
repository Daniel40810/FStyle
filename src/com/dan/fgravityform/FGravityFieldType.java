package com.dan.fgravityform;

/**
 * Feldtyp für eine Schwerkraft-Kachel.
 */
public enum FGravityFieldType {

    TEXT("Text", "Aa"),
    NUMBER("Zahl", "#"),
    COMBO("Auswahl", "▾"),
    DATE("Datum", "◷");

    private final String label;
    private final String glyph;

    FGravityFieldType(String label, String glyph) {
        this.label = label;
        this.glyph = glyph;
    }

    public String getLabel() { return label; }
    public String getGlyph() { return glyph; }
}
