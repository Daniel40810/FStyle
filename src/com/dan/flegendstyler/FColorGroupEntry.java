package com.dan.flegendstyler;

import java.awt.Color;

/** Ein einzelner Eintrag einer Farbgruppe: Beschriftung + Farbe (editierbar). */
public final class FColorGroupEntry {

    private String label;
    private Color color;

    public FColorGroupEntry(String label, Color color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    @Override
    public String toString() {
        return label + "=" + (color == null ? "null" : String.format("#%06X", color.getRGB() & 0xFFFFFF));
    }
}
