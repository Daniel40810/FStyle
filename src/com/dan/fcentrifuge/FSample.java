package com.dan.fcentrifuge;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Eine Probe im Becher.
 *
 * <p>Die {@link #getMass() Masse} geht in die Unwuchtrechnung ein &mdash; ein
 * ungleich beladener Rotor eiert, genau wie im Labor. Die
 * {@link FFraction Phasen} bestimmen, was sich im Lauf voneinander trennt.</p>
 *
 * <p>Direkte Setter benachrichtigen das Model <b>nicht</b>. Zur Laufzeit
 * {@link DefaultFCentrifugeModel#setSampleMass(int, double)} benutzen.</p>
 *
 * @author com.dan
 */
public class FSample {

    private String label = "";
    private double mass  = 10.0;
    private Color  color = null;
    private String annotation = null;

    private final List<FFraction> fractions = new ArrayList<FFraction>();

    public FSample() { }

    public FSample(String label, double mass) {
        setLabel(label);
        setMass(mass);
    }

    /** Bezeichnung der Probe. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Masse in Gramm &mdash; Grundlage der Unwuchtrechnung. */
    public double getMass() { return mass; }
    public void setMass(double mass) { this.mass = mass < 0 ? 0 : mass; }

    /** Farbe des Röhrchendeckels; {@code null} nimmt die Palette. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Optionale Zusatzzeile im Popup. */
    public String getAnnotation() { return annotation; }
    public void setAnnotation(String annotation) { this.annotation = annotation; }

    // ================================================================ Phasen

    public FFraction addFraction(FFraction f) {
        if (f != null) fractions.add(f);
        return f;
    }

    public FFraction addFraction(String label, double share, double density) {
        return addFraction(new FFraction(label, share, density));
    }

    public FFraction addFraction(String label, double share, double density, Color color) {
        return addFraction(new FFraction(label, share, density, color));
    }

    public int getFractionCount() { return fractions.size(); }

    public FFraction getFraction(int index) {
        return (index >= 0 && index < fractions.size()) ? fractions.get(index) : null;
    }

    public void removeFraction(int index) {
        if (index >= 0 && index < fractions.size()) fractions.remove(index);
    }

    public void clearFractions() { fractions.clear(); }

    /**
     * Die Phasen nach Dichte sortiert, schwerste zuerst &mdash; das ist die
     * Reihenfolge, in der sie sich vom äußeren Ende her ablagern.
     */
    public List<FFraction> getFractionsByDensity() {
        List<FFraction> out = new ArrayList<FFraction>(fractions);
        Collections.sort(out, new Comparator<FFraction>() {
            @Override public int compare(FFraction a, FFraction b) {
                return Double.compare(b.getDensity(), a.getDensity());
            }
        });
        return out;
    }

    /** Summe aller Anteile &mdash; sollte nahe 1.0 liegen. */
    public double getTotalShare() {
        double s = 0;
        for (int i = 0; i < fractions.size(); i++) s += fractions.get(i).getShare();
        return s;
    }

    /** Mittlere Dichte, nach Anteilen gewichtet. */
    public double getMeanDensity() {
        double s = getTotalShare();
        if (s <= 0) return 1.0;
        double d = 0;
        for (int i = 0; i < fractions.size(); i++) {
            FFraction f = fractions.get(i);
            d += f.getDensity() * f.getShare();
        }
        return d / s;
    }

    @Override
    public String toString() {
        return "FSample[" + label + ", " + mass + " g, "
                + fractions.size() + " Phasen]";
    }
}
