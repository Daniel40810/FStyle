package com.dan.flighthousemonitor;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FLighthouseModel}.
 *
 * <p>Der Status kann entweder explizit gesetzt ({@link #setStatus}) oder
 * automatisch aus der Gesundheits-Kennzahl abgeleitet werden
 * ({@link #setStatusDerived(boolean)}, Standard: {@code true}).</p>
 *
 * @author com.dan
 */
public class DefaultFLighthouseModel implements FLighthouseModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FLighthouseDataPoint> points = new ArrayList<FLighthouseDataPoint>();

    private double systemHealth = 1.0d;
    private FLighthouseStatus status = FLighthouseStatus.CALM;
    private boolean statusDerived = true;

    public DefaultFLighthouseModel() {
    }

    // ------------------------------------------------------------- Datenpunkte

    /** Fügt einen Datenpunkt hinzu und meldet die Änderung. */
    public void addDataPoint(FLighthouseDataPoint dp) {
        if (dp == null) throw new IllegalArgumentException("dp == null");
        points.add(dp);
        pcs.firePropertyChange("dataPoints", null, dp);
    }

    /**
     * Bequemer Zugang: legt einen Datenpunkt an und verteilt ihn automatisch
     * gleichmäßig im Kreis, falls {@code azimuthDeg < 0} übergeben wird.
     */
    public FLighthouseDataPoint addDataPoint(String label, double value, String unit,
                                             float azimuthDeg, float distance,
                                             FLighthouseStatus dpStatus) {
        if (azimuthDeg < 0f) {
            azimuthDeg = points.size() * 47f % 360f;
        }
        FLighthouseDataPoint dp =
                new FLighthouseDataPoint(label, value, unit, azimuthDeg, distance, dpStatus);
        addDataPoint(dp);
        return dp;
    }

    /** Verteilt alle vorhandenen Datenpunkte gleichmäßig auf dem Kreis. */
    public void distributeEvenly() {
        int n = points.size();
        for (int i = 0; i < n; i++) {
            points.get(i).setAzimuthDeg(i * 360f / Math.max(1, n));
        }
        pcs.firePropertyChange("dataPoints", null, Integer.valueOf(n));
    }

    public void removeDataPoint(FLighthouseDataPoint dp) {
        if (points.remove(dp)) {
            pcs.firePropertyChange("dataPoints", dp, null);
        }
    }

    public void clear() {
        if (points.isEmpty()) return;
        points.clear();
        pcs.firePropertyChange("dataPoints", null, null);
    }

    /** Aktualisiert einen Wert und meldet die Änderung (für Live-Monitoring). */
    public void updateValue(int index, double value, FLighthouseStatus dpStatus) {
        FLighthouseDataPoint dp = points.get(index);
        Double old = Double.valueOf(dp.getValue());
        dp.setValue(value);
        if (dpStatus != null) dp.setStatus(dpStatus);
        pcs.firePropertyChange("value", old, Double.valueOf(value));
    }

    @Override
    public int getDataPointCount() {
        return points.size();
    }

    @Override
    public FLighthouseDataPoint getDataPoint(int index) {
        return points.get(index);
    }

    // ------------------------------------------------------------------ Status

    @Override
    public double getSystemHealth() {
        return systemHealth;
    }

    /** Setzt die Gesundheit (0..1); bei abgeleitetem Status ändert sich auch dieser. */
    public void setSystemHealth(double health01) {
        double v = health01 < 0d ? 0d : (health01 > 1d ? 1d : health01);
        Double old = Double.valueOf(systemHealth);
        systemHealth = v;
        if (statusDerived) {
            status = FLighthouseStatus.fromHealth(v);
        }
        pcs.firePropertyChange("systemHealth", old, Double.valueOf(v));
    }

    @Override
    public FLighthouseStatus getStatus() {
        return status;
    }

    /** Setzt den Status explizit und schaltet die Ableitung ab. */
    public void setStatus(FLighthouseStatus status) {
        if (status == null) return;
        FLighthouseStatus old = this.status;
        this.status = status;
        this.statusDerived = false;
        pcs.firePropertyChange("status", old, status);
    }

    /** {@code true}: Status folgt automatisch der Gesundheits-Kennzahl. */
    public boolean isStatusDerived() {
        return statusDerived;
    }

    public void setStatusDerived(boolean derived) {
        this.statusDerived = derived;
        if (derived) {
            FLighthouseStatus old = status;
            status = FLighthouseStatus.fromHealth(systemHealth);
            pcs.firePropertyChange("status", old, status);
        }
    }

    // --------------------------------------------------------------- Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    /**
     * Demo-/Palette-freundliches Beispielmodell mit sechs typischen
     * Monitoring-Kennzahlen.
     */
    public static DefaultFLighthouseModel sample() {
        DefaultFLighthouseModel m = new DefaultFLighthouseModel();
        m.addDataPoint("CPU",        41d,  "%",   0f,   3.4f, FLighthouseStatus.CALM);
        m.addDataPoint("Heap",       68d,  "%",   60f,  4.1f, FLighthouseStatus.ELEVATED);
        m.addDataPoint("Latenz",     412d, "ms",  120f, 3.7f, FLighthouseStatus.WARNING);
        m.addDataPoint("Queue",      1240d, "",   180f, 4.6f, FLighthouseStatus.ELEVATED);
        m.addDataPoint("Fehlerrate", 3.8d, "%",   240f, 3.2f, FLighthouseStatus.CRITICAL);
        m.addDataPoint("Uptime",     99.4d, "%",  300f, 4.3f, FLighthouseStatus.CALM);
        m.setSystemHealth(0.72d);
        return m;
    }
}
