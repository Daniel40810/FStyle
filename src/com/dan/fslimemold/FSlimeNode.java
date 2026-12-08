package com.dan.fslimemold;

import java.awt.Color;

/**
 * Ein Knoten im Feld &mdash; Nahrungsquelle, Knotenpunkt oder Markierung.
 *
 * <p>Die Position ist <b>normiert</b> ({@code 0.0&ndash;1.0} in beiden Achsen)
 * und damit unabhängig von der Größe der Komponente. Der {@link #getValue()
 * Wert} skaliert Lockstoff, Startpopulation und Radius.</p>
 *
 * <p>Direkte Setter benachrichtigen das Model <b>nicht</b>. Zur Laufzeit
 * {@link DefaultFSlimeMoldModel#setNodePosition(int, double, double)} und
 * {@link DefaultFSlimeMoldModel#setNodeValue(int, double)} benutzen.</p>
 *
 * @author com.dan
 */
public class FSlimeNode {

    private String label = "";
    private double value = 1.0;
    private double x     = 0.5;
    private double y     = 0.5;
    private FSlimeNodeType type = FSlimeNodeType.FOOD;
    private Color  color      = null;
    private String annotation = null;

    public FSlimeNode() { }

    public FSlimeNode(String label, double x, double y) {
        setLabel(label);
        setX(x);
        setY(y);
    }

    public FSlimeNode(String label, double x, double y, double value) {
        this(label, x, y);
        setValue(value);
    }

    public FSlimeNode(String label, double x, double y, double value, FSlimeNodeType type) {
        this(label, x, y, value);
        setType(type);
    }

    /** Beschriftung neben dem Knoten und im Popup. */
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Gewicht &mdash; skaliert Lockstoff, Startpopulation und Radius. */
    public double getValue() { return value; }
    public void setValue(double value) { this.value = value < 0 ? 0 : value; }

    /** Normierte x-Position 0.0&ndash;1.0. */
    public double getX() { return x; }
    public void setX(double x) { this.x = clamp(x); }

    /** Normierte y-Position 0.0&ndash;1.0. */
    public double getY() { return y; }
    public void setY(double y) { this.y = clamp(y); }

    public FSlimeNodeType getType() { return type; }
    public void setType(FSlimeNodeType type) {
        this.type = type == null ? FSlimeNodeType.FOOD : type;
    }

    /** Eigene Farbe oder {@code null} für die Leitfarbe der Palette. */
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    /** Optionale Zusatzzeile im Popup. */
    public String getAnnotation() { return annotation; }
    public void setAnnotation(String annotation) { this.annotation = annotation; }

    private static double clamp(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    @Override
    public String toString() {
        return "FSlimeNode[" + label + " @ " + x + "/" + y + "]";
    }
}
