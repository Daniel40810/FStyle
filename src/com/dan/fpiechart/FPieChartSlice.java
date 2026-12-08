package com.dan.fpiechart;

import java.awt.Color;

/**
 * Ein einzelnes Segment im FPieChart.
 */
public class FPieChartSlice {

    private String name;
    private double value;
    private Color  color;

    public FPieChartSlice(String name, double value, Color color) {
        this.name  = name;
        this.value = Math.max(0, value);
        this.color = color;
    }

    public String getName()           { return name; }
    public void   setName(String n)   { this.name = n; }

    public double getValue()          { return value; }
    public void   setValue(double v)  { this.value = Math.max(0, v); }

    public Color  getColor()          { return color; }
    public void   setColor(Color c)   { this.color = c; }
}
