package com.dan.fcurvelinechart;

import java.awt.Color;

/**
 * Eine einzelne Datenreihe (Kurve) im {@link FCurveLineChart}.
 *
 * <p>Jede Serie traegt einen Namen, ihre Y-Werte ueber die Kategorien des
 * Charts sowie ein eigenes Farb-Gradient-Paar ({@code colorStart} links bis
 * {@code colorEnd} rechts), das den Strich der Kurve faerbt. Die Werte werden
 * positionsweise auf die Kategorienliste des Models abgebildet: {@code values[i]}
 * gehoert zu {@code categories.get(i)}.</p>
 *
 * <p>Reiner JavaBean: oeffentlicher No-Arg-Konstruktor, Getter/Setter fuer alle
 * Eigenschaften. Aenderungen melden sich nicht selbst beim Chart an &ndash; das
 * uebernimmt das {@link FCurveLineChartModel}.</p>
 */
public class FCurveSeries {

    private String name = "Series";
    private double[] values = new double[0];
    private Color colorStart = new Color(0x00B5AD);
    private Color colorEnd = new Color(0x00E0D2);
    private boolean fillArea = false;
    private boolean visible = true;

    public FCurveSeries() {
    }

    public FCurveSeries(String name, double[] values) {
        this.name = name;
        this.values = (values == null) ? new double[0] : values;
    }

    public FCurveSeries(String name, double[] values, Color colorStart, Color colorEnd) {
        this(name, values);
        if (colorStart != null) {
            this.colorStart = colorStart;
        }
        if (colorEnd != null) {
            this.colorEnd = colorEnd;
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double[] getValues() {
        return values;
    }

    public void setValues(double[] values) {
        this.values = (values == null) ? new double[0] : values;
    }

    public Color getColorStart() {
        return colorStart;
    }

    public void setColorStart(Color colorStart) {
        if (colorStart != null) {
            this.colorStart = colorStart;
        }
    }

    public Color getColorEnd() {
        return colorEnd;
    }

    public void setColorEnd(Color colorEnd) {
        if (colorEnd != null) {
            this.colorEnd = colorEnd;
        }
    }

    public boolean isFillArea() {
        return fillArea;
    }

    public void setFillArea(boolean fillArea) {
        this.fillArea = fillArea;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    /** Groesster Wert der Serie (0, falls leer) &ndash; fuer die Achsen-Skalierung. */
    public double getMaxValue() {
        double max = 0;
        for (double v : values) {
            if (v > max) {
                max = v;
            }
        }
        return max;
    }
}
