package com.dan.fradarchart;

import java.awt.Color;
import java.io.Serializable;
import java.util.Arrays;

/**
 * Eine Datenserie des Radar-Diagramms: Name, Farbe, Rohwerte je Dimension
 * und Sichtbarkeits-Flag (Toggle ueber die integrierte Legende).
 *
 * Die Werte sind ROH-Werte; die Normierung auf 0..1 uebernimmt
 * {@link FRadarDimension#normalize(float)} beim Rendern.
 *
 * F-Style / com.dan — Java 8.
 */
public class FRadarSeries implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private Color color;
    private float[] values;
    private boolean visible = true;

    /** No-arg Konstruktor (JavaBean). */
    public FRadarSeries() {
        this("Serie", new Color(0x00B5AD), new float[0]);
    }

    public FRadarSeries(String name, Color color, float[] values) {
        this.name = (name == null) ? "" : name;
        this.color = (color == null) ? new Color(0x00B5AD) : color;
        this.values = (values == null) ? new float[0]
                : Arrays.copyOf(values, values.length);
    }

    /** Kurz-Factory mit varargs. */
    public static FRadarSeries of(String name, Color color, float... values) {
        return new FRadarSeries(name, color, values);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = (name == null) ? "" : name; }

    public Color getColor() { return color; }
    public void setColor(Color color) {
        this.color = (color == null) ? new Color(0x00B5AD) : color;
    }

    /** Defensive Kopie der Rohwerte. */
    public float[] getValues() { return Arrays.copyOf(values, values.length); }

    public void setValues(float[] values) {
        this.values = (values == null) ? new float[0]
                : Arrays.copyOf(values, values.length);
    }

    /** Rohwert an Index, 0 wenn ausserhalb. */
    public float valueAt(int index) {
        return (index >= 0 && index < values.length) ? values[index] : 0f;
    }

    public int getValueCount() { return values.length; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    @Override
    public String toString() {
        return "FRadarSeries[" + name + ", " + values.length + " Werte, visible=" + visible + "]";
    }
}
