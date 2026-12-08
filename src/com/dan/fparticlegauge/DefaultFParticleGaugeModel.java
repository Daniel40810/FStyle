package com.dan.fparticlegauge;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FParticleGaugeModel}.
 *
 * <pre>{@code
 * DefaultFParticleGaugeModel m = new DefaultFParticleGaugeModel(0, 250, 0);
 * m.setUnit("bar");
 * m.addZone(FGaugeZone.normal(0, 170));
 * m.addZone(FGaugeZone.warning(170, 215));
 * m.addZone(FGaugeZone.alarm(215, 250));
 * m.setValue(184);
 * m.setFlowRate(0.62);
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFParticleGaugeModel implements FParticleGaugeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FGaugeZone> zones = new ArrayList<FGaugeZone>();

    private double minimum = 0.0;
    private double maximum = 100.0;
    private double value;
    private double flowRate = 0.5;
    private String unit = "";

    public DefaultFParticleGaugeModel() { }

    public DefaultFParticleGaugeModel(double min, double max, double value) {
        this.minimum = min;
        this.maximum = max;
        this.value = clampToRange(value);
    }

    /** Beispiel-Model für den GUI-Builder: 0&ndash;250 bar mit drei Zonen. */
    public static DefaultFParticleGaugeModel sample() {
        DefaultFParticleGaugeModel m = new DefaultFParticleGaugeModel(0, 250, 148);
        m.setUnit("bar");
        m.addZone(FGaugeZone.normal(0, 170));
        m.addZone(FGaugeZone.warning(170, 215));
        m.addZone(FGaugeZone.alarm(215, 250));
        m.setFlowRate(0.55);
        return m;
    }

    // ============================================================== Vertrag

    @Override public double getMinimum() { return minimum; }
    @Override public double getMaximum() { return maximum; }
    @Override public double getValue()   { return value; }
    @Override public double getFlowRate(){ return flowRate; }
    @Override public String getUnit()    { return unit; }

    @Override
    public List<FGaugeZone> getZones() { return Collections.unmodifiableList(zones); }

    @Override
    public FGaugeZone getZoneFor(double v) {
        for (int i = 0; i < zones.size(); i++) {
            FGaugeZone z = zones.get(i);
            if (z.contains(v)) return z;
        }
        // Randfall: Wert exakt auf dem Maximum → letzte Zone, die dort endet
        for (int i = zones.size() - 1; i >= 0; i--) {
            FGaugeZone z = zones.get(i);
            if (v >= z.getFrom() && v <= z.getTo()) return z;
        }
        return null;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }

    // ============================================================== Setter

    public void setValue(double v) {
        double old = this.value;
        this.value = clampToRange(v);
        if (old != this.value) pcs.firePropertyChange(PROP_VALUE, old, this.value);
    }

    public void setFlowRate(double f) {
        double old = this.flowRate;
        this.flowRate = f < 0 ? 0 : (f > 1 ? 1 : f);
        if (old != this.flowRate) pcs.firePropertyChange(PROP_FLOW, old, this.flowRate);
    }

    public void setMinimum(double v) {
        this.minimum = v;
        this.value = clampToRange(this.value);
        pcs.firePropertyChange(PROP_RANGE, null, v);
    }

    public void setMaximum(double v) {
        this.maximum = v;
        this.value = clampToRange(this.value);
        pcs.firePropertyChange(PROP_RANGE, null, v);
    }

    /** Setzt Minimum und Maximum in einem Rutsch (eine Benachrichtigung). */
    public void setRange(double min, double max) {
        this.minimum = min;
        this.maximum = max;
        this.value = clampToRange(this.value);
        pcs.firePropertyChange(PROP_RANGE, null, max);
    }

    public void setUnit(String u) {
        this.unit = u == null ? "" : u;
        pcs.firePropertyChange(PROP_RANGE, null, this.unit);
    }

    // ============================================================== Zonen

    public void addZone(FGaugeZone z) {
        if (z == null) return;
        zones.add(z);
        pcs.firePropertyChange(PROP_ZONES, null, zones);
    }

    public void removeZone(FGaugeZone z) {
        if (z != null && zones.remove(z)) {
            pcs.firePropertyChange(PROP_ZONES, null, zones);
        }
    }

    public void clearZones() {
        zones.clear();
        pcs.firePropertyChange(PROP_ZONES, null, zones);
    }

    public void setZones(List<FGaugeZone> list) {
        zones.clear();
        if (list != null) zones.addAll(list);
        pcs.firePropertyChange(PROP_ZONES, null, zones);
    }

    private double clampToRange(double v) {
        double lo = Math.min(minimum, maximum);
        double hi = Math.max(minimum, maximum);
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
