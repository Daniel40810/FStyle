package com.dan.fphongscatter3d;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Eine Achse des {@link FPhongScatter3D}: Beschriftung, Wertebereich, Tick-Anzahl und
 * Auto-Skalierung. Die Achse rechnet Datenwerte auf den normierten Bereich 0&hellip;1 um, aus dem
 * die Komponente die Weltkoordinate ableitet.
 *
 * <p>Bei {@link #isAutoRange()} == {@code true} übernimmt {@link FPhongScatter3D} vor jedem Render
 * den Min/Max des Datenbestands (mit kleinem Rand) über {@link #applyAutoRange(double, double)}.</p>
 *
 * @author com.dan
 */
public class FScatterAxis {

    /** Property-Name für jede Änderung an dieser Achse. */
    public static final String PROPERTY_AXIS = "axis";

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private String label = "";
    private double min = 0d;
    private double max = 1d;
    private boolean autoRange = true;
    private int tickCount = 5;
    private boolean visible = true;
    private String tickFormat = "%.1f";
    /** Zusätzlicher Rand bei Auto-Skalierung, als Anteil der Spannweite. */
    private double autoRangePadding = 0.06d;

    /** JavaBean-Konstruktor. */
    public FScatterAxis() {
    }

    public FScatterAxis(String label) {
        this.label = label;
    }

    public FScatterAxis(String label, double min, double max) {
        this.label = label;
        this.min = min;
        this.max = max;
        this.autoRange = false;
    }

    // ============================================================== Rechnen

    /** Bildet einen Datenwert auf 0&hellip;1 ab (außerhalb liegende Werte werden geklemmt). */
    public float normalize(double value) {
        double span = max - min;
        if (span <= 0d || Double.isNaN(span)) {
            return 0.5f;
        }
        double t = (value - min) / span;
        if (t < 0d) {
            t = 0d;
        } else if (t > 1d) {
            t = 1d;
        }
        return (float) t;
    }

    /** Umkehrung von {@link #normalize(double)} — für Tick-Beschriftungen. */
    public double denormalize(float t) {
        return min + (max - min) * t;
    }

    /**
     * Übernimmt einen gemessenen Datenbereich, sofern {@link #isAutoRange()} aktiv ist.
     * Degenerierte Bereiche (min == max) werden künstlich aufgeweitet.
     */
    public void applyAutoRange(double dataMin, double dataMax) {
        if (!autoRange) {
            return;
        }
        if (Double.isNaN(dataMin) || Double.isNaN(dataMax) || dataMin > dataMax) {
            return;
        }
        double span = dataMax - dataMin;
        if (span <= 1e-9d) {
            double pad = Math.max(0.5d, Math.abs(dataMin) * 0.1d);
            setRangeQuiet(dataMin - pad, dataMax + pad);
            return;
        }
        double pad = span * autoRangePadding;
        setRangeQuiet(dataMin - pad, dataMax + pad);
    }

    /** Setzt den Bereich ohne PropertyChange — verhindert Render-Rekursion aus dem Render-Pfad. */
    private void setRangeQuiet(double newMin, double newMax) {
        this.min = newMin;
        this.max = newMax;
    }

    /** Formatiert einen Tick-Wert gemäß {@link #getTickFormat()}. */
    public String formatTick(double value) {
        try {
            return String.format(tickFormat, value);
        } catch (RuntimeException ex) {
            return Double.toString(value);
        }
    }

    // ============================================================== Bean-Properties

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        String old = this.label;
        this.label = label == null ? "" : label;
        pcs.firePropertyChange(PROPERTY_AXIS, old, this.label);
    }

    public double getMin() {
        return min;
    }

    public void setMin(double min) {
        double old = this.min;
        this.min = min;
        this.autoRange = false;
        pcs.firePropertyChange(PROPERTY_AXIS, old, min);
    }

    public double getMax() {
        return max;
    }

    public void setMax(double max) {
        double old = this.max;
        this.max = max;
        this.autoRange = false;
        pcs.firePropertyChange(PROPERTY_AXIS, old, max);
    }

    /** Setzt Min und Max in einem Zug und schaltet die Auto-Skalierung ab. */
    public void setRange(double min, double max) {
        this.min = min;
        this.max = max;
        this.autoRange = false;
        pcs.firePropertyChange(PROPERTY_AXIS, null, Double.valueOf(max));
    }

    public boolean isAutoRange() {
        return autoRange;
    }

    public void setAutoRange(boolean autoRange) {
        boolean old = this.autoRange;
        this.autoRange = autoRange;
        pcs.firePropertyChange(PROPERTY_AXIS, old, autoRange);
    }

    public int getTickCount() {
        return tickCount;
    }

    public void setTickCount(int tickCount) {
        int old = this.tickCount;
        this.tickCount = Math.max(2, Math.min(20, tickCount));
        pcs.firePropertyChange(PROPERTY_AXIS, old, this.tickCount);
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        boolean old = this.visible;
        this.visible = visible;
        pcs.firePropertyChange(PROPERTY_AXIS, old, visible);
    }

    /** Format-String im Stil von {@link String#format(String, Object...)}, z.&nbsp;B. {@code "%.2f"}. */
    public String getTickFormat() {
        return tickFormat;
    }

    public void setTickFormat(String tickFormat) {
        String old = this.tickFormat;
        this.tickFormat = tickFormat == null ? "%.1f" : tickFormat;
        pcs.firePropertyChange(PROPERTY_AXIS, old, this.tickFormat);
    }

    public double getAutoRangePadding() {
        return autoRangePadding;
    }

    public void setAutoRangePadding(double autoRangePadding) {
        double old = this.autoRangePadding;
        this.autoRangePadding = Math.max(0d, autoRangePadding);
        pcs.firePropertyChange(PROPERTY_AXIS, old, this.autoRangePadding);
    }

    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    @Override
    public String toString() {
        return "FScatterAxis[" + label + " " + min + ".." + max + (autoRange ? " auto" : "") + "]";
    }
}
