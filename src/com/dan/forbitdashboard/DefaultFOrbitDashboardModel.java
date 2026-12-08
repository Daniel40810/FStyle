package com.dan.forbitdashboard;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FOrbitDashboardModel}.
 */
public class DefaultFOrbitDashboardModel implements FOrbitDashboardModel {

    private final PropertyChangeSupport pcs    = new PropertyChangeSupport(this);
    private final List<FOrbitBody>      bodies = new ArrayList<>();

    private String centerLabel = "KERN";
    private double centerValue = 0.0;
    private String centerUnit  = "";

    public DefaultFOrbitDashboardModel() {}

    public DefaultFOrbitDashboardModel(String centerLabel, double centerValue, String centerUnit) {
        this.centerLabel = centerLabel != null ? centerLabel : "KERN";
        this.centerValue = centerValue;
        this.centerUnit  = centerUnit != null ? centerUnit : "";
    }

    // ---- Zentrum -----------------------------------------------------------

    public void setCenterLabel(String l)  {
        centerLabel = l != null ? l : "KERN";
        pcs.firePropertyChange("bodies", null, snapshot());
    }
    public void setCenterValue(double v)  {
        centerValue = v;
        pcs.firePropertyChange("value", null, v);
    }
    public void setCenterUnit(String u)   {
        centerUnit = u != null ? u : "";
        pcs.firePropertyChange("bodies", null, snapshot());
    }

    // ---- Planets -----------------------------------------------------------

    public void addBody(FOrbitBody body) {
        if (body == null) throw new IllegalArgumentException("body must not be null");
        bodies.add(body);
        pcs.firePropertyChange("bodies", null, snapshot());
    }

    public void removeBody(FOrbitBody body) {
        if (bodies.remove(body))
            pcs.firePropertyChange("bodies", null, snapshot());
    }

    public void removeBody(int index) {
        bodies.remove(index);
        pcs.firePropertyChange("bodies", null, snapshot());
    }

    /** Ändert den Wert eines Planeten anhand seiner Id. Feuert "value". */
    public void updateValue(String id, double newValue) {
        for (FOrbitBody b : bodies) {
            if (b.getId().equals(id)) {
                b.setValue(newValue);
                pcs.firePropertyChange("value", null, newValue);
                return;
            }
        }
    }

    /** Ändert Wert UND Geschwindigkeit eines Planeten. */
    public void updateBody(String id, double newValue, double newVelocity) {
        for (FOrbitBody b : bodies) {
            if (b.getId().equals(id)) {
                b.setValue(newValue);
                b.setVelocity(newVelocity);
                pcs.firePropertyChange("value", null, newValue);
                return;
            }
        }
    }

    public void setBodies(List<FOrbitBody> newBodies) {
        bodies.clear();
        if (newBodies != null) bodies.addAll(newBodies);
        pcs.firePropertyChange("bodies", null, snapshot());
    }

    public void clear() {
        bodies.clear();
        pcs.firePropertyChange("bodies", null, snapshot());
    }

    // ---- FOrbitDashboardModel ----------------------------------------------

    @Override public String getCenterLabel() { return centerLabel; }
    @Override public double getCenterValue() { return centerValue; }
    @Override public String getCenterUnit()  { return centerUnit; }
    @Override public int    getBodyCount()   { return bodies.size(); }
    @Override public FOrbitBody getBody(int i){ return bodies.get(i); }
    @Override public List<FOrbitBody> getBodies() { return snapshot(); }

    @Override public double getMaxValue() {
        double max = Double.NEGATIVE_INFINITY;
        for (FOrbitBody b : bodies) max = Math.max(max, Math.abs(b.getValue()));
        return max <= 0 ? 1.0 : max;
    }

    @Override public double getMaxAbsVelocity() {
        double max = 0;
        for (FOrbitBody b : bodies) max = Math.max(max, Math.abs(b.getVelocity()));
        return max <= 0 ? 1.0 : max;
    }

    private List<FOrbitBody> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(bodies));
    }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }
    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
