package com.dan.fcentrifuge;

import java.awt.Color;

/**
 * Eine Phase innerhalb einer Probe &mdash; das, was sich im Lauf voneinander
 * trennt.
 *
 * <p>Der {@link #getShare() Anteil} sagt, wie viel des Röhrchens diese Phase
 * einnimmt, die {@link #getDensity() Dichte} entscheidet, wohin sie wandert:
 * Schweres sammelt sich am äußeren Ende, Leichtes bleibt oben. Ohne eigene
 * {@link #getColor() Farbe} färbt die {@link FCentrifugePalette} nach Dichte
 * ein.</p>
 *
 * @author com.dan
 */
public class FFraction {

    private String label   = "";
    private double share   = 0.33;
    private double density = 1.00;
    private Color  color   = null;
    private String annotation = null;

    public FFraction() { }

    public FFraction(String label, double share, double density) {
        setLabel(label);
        setShare(share);
        setDensity(density);
    }

    public FFraction(String label, double share, double density, Color color) {
        this(label, share, density);
        this.color = color;
    }

    /** Bezeichnung der Phase, z.&nbsp;B. {@code "Plasma"}. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Volumenanteil im Röhrchen, 0.0&ndash;1.0. */
    public double getShare() { return share; }
    public void setShare(double share) {
        this.share = share < 0 ? 0 : (share > 1 ? 1 : share);
    }

    /** Dichte in g/cm³ &mdash; bestimmt die Reihenfolge im getrennten Röhrchen. */
    public double getDensity() { return density; }
    public void setDensity(double density) {
        this.density = density < 0 ? 0 : density;
    }

    /** Eigene Farbe oder {@code null} für die Einfärbung nach Dichte. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Optionale Zusatzzeile im Popup. */
    public String getAnnotation() { return annotation; }
    public void setAnnotation(String annotation) { this.annotation = annotation; }

    @Override
    public String toString() {
        return "FFraction[" + label + " " + share + " @ " + density + " g/cm³]";
    }
}
