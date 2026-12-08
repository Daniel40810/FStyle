package com.dan.flinechart;

import java.awt.Color;

/**
 * Eine Datenreihe im FLineChart.
 */
public class FLineChartSeries {

    private String   name;
    private Color    color;
    private double[] values;

    public FLineChartSeries(String name, Color color, double[] values) {
        this.name   = name;
        this.color  = color;
        this.values = values != null ? values.clone() : new double[0];
    }

    public String   getName()              { return name; }
    public void     setName(String n)      { this.name = n; }

    public Color    getColor()             { return color; }
    public void     setColor(Color c)      { this.color = c; }

    public double[] getValues()            { return values.clone(); }
    public void     setValues(double[] v)  { this.values = v != null ? v.clone() : new double[0]; }

    public int      getValueCount()        { return values.length; }
    public double   getValue(int i)        { return (i >= 0 && i < values.length) ? values[i] : 0; }
}
