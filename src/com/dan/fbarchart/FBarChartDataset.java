package com.dan.fbarchart;

import java.awt.Color;

/**
 * Ein einzelner Datensatz im FBarChart.
 * Enthält Name, Farbe, und die Werte pro Kategorie.
 */
public class FBarChartDataset {

    private String name;
    private Color color;
    private double[] values;

    public FBarChartDataset(String name, Color color, double[] values) {
        this.name   = name;
        this.color  = color;
        this.values = values != null ? values.clone() : new double[0];
    }

    public String getName()  { return name; }
    public void   setName(String name) { this.name = name; }

    public Color getColor()  { return color; }
    public void  setColor(Color color) { this.color = color; }

    public double[] getValues() { return values.clone(); }
    public void     setValues(double[] values) {
        this.values = values != null ? values.clone() : new double[0];
    }

    public int getValueCount() { return values.length; }

    public double getValue(int index) {
        if (index < 0 || index >= values.length) return 0;
        return values[index];
    }
}
