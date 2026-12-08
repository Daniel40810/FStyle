package com.dan.fradarchart;

import java.io.Serializable;

/**
 * Eine Achse (Dimension) des Radar-Diagramms.
 * Haelt Label, Wertebereich (min/max) und optionale Einheit.
 * Rohwerte der Serien werden gegen diesen Bereich normiert.
 *
 * F-Style / com.dan — Java 8.
 */
public class FRadarDimension implements Serializable {

    private static final long serialVersionUID = 1L;

    private String label;
    private float minValue;
    private float maxValue;
    private String unit;

    /** No-arg Konstruktor (JavaBean / NetBeans). */
    public FRadarDimension() {
        this("Dimension", 0f, 1f, null);
    }

    public FRadarDimension(String label, float minValue, float maxValue, String unit) {
        this.label = (label == null) ? "" : label;
        this.minValue = minValue;
        this.maxValue = (maxValue <= minValue) ? minValue + 1f : maxValue;
        this.unit = unit;
    }

    /** Kurz-Factory ohne Einheit. */
    public static FRadarDimension of(String label, float min, float max) {
        return new FRadarDimension(label, min, max, null);
    }

    /** Kurz-Factory mit Einheit. */
    public static FRadarDimension of(String label, float min, float max, String unit) {
        return new FRadarDimension(label, min, max, unit);
    }

    /** Normiert einen Rohwert auf 0..1 (geclamped). */
    public float normalize(float raw) {
        float t = (raw - minValue) / (maxValue - minValue);
        return (t < 0f) ? 0f : (t > 1f) ? 1f : t;
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = (label == null) ? "" : label; }

    public float getMinValue() { return minValue; }
    public void setMinValue(float minValue) { this.minValue = minValue; }

    public float getMaxValue() { return maxValue; }
    public void setMaxValue(float maxValue) { this.maxValue = maxValue; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    @Override
    public String toString() {
        return "FRadarDimension[" + label + " " + minValue + ".." + maxValue
                + (unit != null ? " " + unit : "") + "]";
    }
}
