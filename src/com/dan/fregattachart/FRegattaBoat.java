package com.dan.fregattachart;

import java.awt.Color;

/**
 * Ein Teilnehmer der Regatta — ein Segelboot auf der Bahn.
 *
 * <p>Reiner Datensatz (JavaBean): Beschriftung, aktueller Wert und Segel-/Rumpffarbe.
 * Der gesamte Animationszustand (geglätteter Anzeigewert, Segel-Blähung, Krängung,
 * Kielwasser, Zieleinlauf) liegt bewusst NICHT hier, sondern in {@link FRegattaChart} —
 * das Model bleibt damit serialisierbar und frei von Renderdetails.</p>
 */
public class FRegattaBoat {

    private String label = "Boot";
    private double value;
    private Color color = new Color(0x00, 0xB5, 0xAD);
    private String sublabel;

    public FRegattaBoat() {
    }

    public FRegattaBoat(String label, double value) {
        this.label = label;
        this.value = value;
    }

    public FRegattaBoat(String label, double value, Color color) {
        this.label = label;
        this.value = value;
        this.color = color == null ? Color.GRAY : color;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
    }

    /** Zusatzzeile für Tooltip/Rangliste, z. B. Region oder Team. Optional. */
    public String getSublabel() {
        return sublabel;
    }

    public void setSublabel(String sublabel) {
        this.sublabel = sublabel;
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
        this.color = color == null ? Color.GRAY : color;
    }

    @Override
    public String toString() {
        return label + " = " + value;
    }
}
