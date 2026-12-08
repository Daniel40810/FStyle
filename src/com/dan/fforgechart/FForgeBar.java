package com.dan.fforgechart;

import java.awt.Color;

/**
 * Ein einzelner Datenbalken des {@link FForgeChart} — in der Metapher der Komponente
 * ein Metallbarren auf der Werkbank.
 *
 * <p>Reiner Datenträger ohne Render-Wissen: Beschriftung, Wert und optional eine
 * Farbüberschreibung. Ist {@link #getOverrideColor()} {@code null} (Standard), leitet
 * die Komponente Metall- und Glutfarbe aus der {@link FForgeHeatRamp} ab.</p>
 *
 * @author com.dan
 */
public class FForgeBar {

    private String label;
    private double value;
    private Color overrideColor;
    private String unit;

    public FForgeBar() {
        this("", 0d);
    }

    public FForgeBar(String label, double value) {
        this(label, value, null);
    }

    public FForgeBar(String label, double value, Color overrideColor) {
        this.label = label == null ? "" : label;
        this.value = value;
        this.overrideColor = overrideColor;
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

    /** {@code null} = Farbe aus der Heat-Ramp ableiten (Standard). */
    public Color getOverrideColor() {
        return overrideColor;
    }

    public void setOverrideColor(Color overrideColor) {
        this.overrideColor = overrideColor;
    }

    /** Optionale Einheit für Tooltip und Wertanzeige, z. B. {@code "°C"}. {@code null} = keine. */
    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    @Override
    public String toString() {
        return "FForgeBar[" + label + " = " + value + "]";
    }
}
