package com.dan.fseachart;

import java.awt.Color;

/**
 * Feste Auswahlmenge der Datenpunkt-Arten, die als Pins auf dem Relief sitzen.
 * Jeder Typ liefert seine Kopf-Farbe und ein kleines gemaltes Glyph-Kürzel.
 * JavaBean-/Palette-freundlich (NetBeans zeigt Enums als Dropdown).
 *
 * @author com.dan
 */
public enum FPinType {

    /** Feste Messstation (Pegel, Boje mit Sensorik). */
    STATION(new Color(0x00, 0xB5, 0xAD), "S"),
    /** Bewegliche Schiffsposition (AIS). */
    VESSEL(new Color(0xFF, 0xC1, 0x07), "V"),
    /** Gefahrenstelle / Untiefe / Wrack. */
    HAZARD(new Color(0xB3, 0x00, 0x1B), "!"),
    /** Hafen / Anleger. */
    PORT(new Color(0x4F, 0xC3, 0xF7), "P");

    private final Color headColor;
    private final String glyph;

    FPinType(Color headColor, String glyph) {
        this.headColor = headColor;
        this.glyph = glyph;
    }

    /** Farbe des Pin-Kopfes. */
    public Color getHeadColor() {
        return headColor;
    }

    /** Ein-Zeichen-Kürzel, das mittig in den Pin-Kopf gemalt wird. */
    public String getGlyph() {
        return glyph;
    }
}
