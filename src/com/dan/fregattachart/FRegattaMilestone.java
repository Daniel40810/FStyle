package com.dan.fregattachart;

import java.awt.Color;

/**
 * Ein Meilenstein auf der Regattabahn — dargestellt als Boje quer zur Bahn.
 * {@code value} liegt in derselben Einheit wie {@link FRegattaBoat#getValue()}.
 */
public class FRegattaMilestone {

    private String label = "Boje";
    private double value;
    private Color color = new Color(0xF2, 0x8C, 0x28);

    public FRegattaMilestone() {
    }

    public FRegattaMilestone(String label, double value) {
        this.label = label;
        this.value = value;
    }

    public FRegattaMilestone(String label, double value, Color color) {
        this.label = label;
        this.value = value;
        this.color = color == null ? Color.ORANGE : color;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color == null ? Color.ORANGE : color;
    }

    @Override
    public String toString() {
        return label;
    }
}
