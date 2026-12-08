package com.dan.ftuberack;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Standard-Implementierung von {@link FTubeModel}.
 * Alle Setter feuern PropertyChange; die Komponente zeichnet sich dadurch
 * automatisch neu.
 */
public class DefaultFTubeModel implements FTubeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private double value   = 0.0;
    private double minimum = 0.0;
    private double maximum = 100.0;
    private String label   = "";
    private String unit    = "";
    private Color  liquidColorTop    = new Color(0x00B5AD);
    private Color  liquidColorBottom = new Color(0x8B0024);

    /** Leerer Konstruktor (NetBeans-GUI-Builder). */
    public DefaultFTubeModel() {}

    /** Schnell-Konstruktor mit Label und Anfangswert. */
    public DefaultFTubeModel(String label, double value) {
        this.label = label;
        this.value = value;
    }

    /** Schnell-Konstruktor mit Label, Wert und Farbgradient. */
    public DefaultFTubeModel(String label, double value,
                             Color liquidTop, Color liquidBottom) {
        this.label           = label;
        this.value           = value;
        this.liquidColorTop  = liquidTop;
        this.liquidColorBottom = liquidBottom;
    }

    // ---- FTubeModel --------------------------------------------------------

    @Override public double getValue()           { return value; }
    @Override public double getMinimum()         { return minimum; }
    @Override public double getMaximum()         { return maximum; }
    @Override public String getLabel()           { return label; }
    @Override public String getUnit()            { return unit; }
    @Override public Color  getLiquidColorTop()  { return liquidColorTop; }
    @Override public Color  getLiquidColorBottom(){ return liquidColorBottom; }

    // ---- Setter ------------------------------------------------------------

    public void setValue(double v) {
        double old = this.value;
        this.value = Math.max(minimum, Math.min(maximum, v));
        pcs.firePropertyChange("value", old, this.value);
    }

    public void setMinimum(double min) {
        double old = this.minimum;
        this.minimum = min;
        pcs.firePropertyChange("minimum", old, min);
    }

    public void setMaximum(double max) {
        double old = this.maximum;
        this.maximum = max;
        pcs.firePropertyChange("maximum", old, max);
    }

    public void setLabel(String label) {
        String old = this.label;
        this.label = label == null ? "" : label;
        pcs.firePropertyChange("label", old, this.label);
    }

    public void setUnit(String unit) {
        String old = this.unit;
        this.unit = unit == null ? "" : unit;
        pcs.firePropertyChange("unit", old, this.unit);
    }

    public void setLiquidColorTop(Color c) {
        Color old = this.liquidColorTop;
        this.liquidColorTop = c != null ? c : new Color(0x00B5AD);
        pcs.firePropertyChange("liquidColorTop", old, this.liquidColorTop);
    }

    public void setLiquidColorBottom(Color c) {
        Color old = this.liquidColorBottom;
        this.liquidColorBottom = c != null ? c : new Color(0x8B0024);
        pcs.firePropertyChange("liquidColorBottom", old, this.liquidColorBottom);
    }

    // ---- PropertyChange ----------------------------------------------------

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
