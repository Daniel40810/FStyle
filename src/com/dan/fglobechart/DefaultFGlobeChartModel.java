package com.dan.fglobechart;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FGlobeChartModel}.
 *
 * <p>Min/Max werden lazy berechnet und bei jeder Datenänderung invalidiert.
 * Alle mutierenden Methoden feuern {@link FGlobeChartModel#PROP_DATA}.</p>
 *
 * @author com.dan
 */
public class DefaultFGlobeChartModel implements FGlobeChartModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FGlobePoint> points = new ArrayList<FGlobePoint>();

    private String valueUnit;
    private boolean rangeValid;
    private double min;
    private double max;

    /** Leeres Model — JavaBean-tauglicher No-Arg-Konstruktor. */
    public DefaultFGlobeChartModel() { }

    public DefaultFGlobeChartModel(Collection<FGlobePoint> initial) {
        if (initial != null) {
            points.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Datenzugriff

    @Override
    public int getPointCount() {
        return points.size();
    }

    @Override
    public FGlobePoint getPoint(int index) {
        return points.get(index);
    }

    /** Unveränderliche Sicht auf alle Punkte. */
    public List<FGlobePoint> getPoints() {
        return Collections.unmodifiableList(points);
    }

    @Override
    public double getMinValue() {
        ensureRange();
        return min;
    }

    @Override
    public double getMaxValue() {
        ensureRange();
        return max;
    }

    @Override
    public String getValueUnit() {
        return valueUnit;
    }

    public void setValueUnit(String valueUnit) {
        this.valueUnit = valueUnit;
        fireDataChanged();
    }

    // ------------------------------------------------------------ Mutation

    /** Fügt einen fertigen Punkt hinzu. */
    public DefaultFGlobeChartModel add(FGlobePoint p) {
        if (p != null) {
            points.add(p);
            fireDataChanged();
        }
        return this;
    }

    /** Bequemer Kurzweg: Koordinate, Wert und Label in einem Aufruf. */
    public DefaultFGlobeChartModel add(double lat, double lon, double value, String label) {
        return add(new FGlobePoint(lat, lon, value, label));
    }

    public DefaultFGlobeChartModel addAll(Collection<FGlobePoint> ps) {
        if (ps != null && !ps.isEmpty()) {
            points.addAll(ps);
            fireDataChanged();
        }
        return this;
    }

    public void remove(int index) {
        points.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (!points.isEmpty()) {
            points.clear();
            fireDataChanged();
        }
    }

    /**
     * Meldet eine Datenänderung. Muss aufgerufen werden, wenn ein bereits
     * eingefügter {@link FGlobePoint} von außen mutiert wurde.
     */
    public void fireDataChanged() {
        rangeValid = false;
        pcs.firePropertyChange(PROP_DATA, null, points.size());
    }

    // ------------------------------------------------------------ Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ---------------------------------------------------------------- intern

    private void ensureRange() {
        if (rangeValid) {
            return;
        }
        if (points.isEmpty()) {
            min = 0;
            max = 1;
        } else {
            min = Double.MAX_VALUE;
            max = -Double.MAX_VALUE;
            for (int i = 0; i < points.size(); i++) {
                double v = points.get(i).getValue();
                if (v < min) min = v;
                if (v > max) max = v;
            }
            if (max - min < 1e-9) {
                max = min + 1; // degenerierter Bereich -> Rampe bleibt definiert
            }
        }
        rangeValid = true;
    }
}
