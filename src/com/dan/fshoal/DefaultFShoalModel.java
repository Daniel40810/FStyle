package com.dan.fshoal;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FShoalModel}.
 *
 * <p>Jede &Auml;nderung feuert {@link FShoalModel#PROPERTY_DATA}. Bei asynchronem Laden
 * die Daten in einem {@code SwingWorker} beschaffen und {@link #setAll(Collection)} in
 * {@code done()} auf dem EDT aufrufen.</p>
 *
 * @author com.dan
 */
public class DefaultFShoalModel implements FShoalModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FShoalDataPoint> points = new ArrayList<FShoalDataPoint>();

    public DefaultFShoalModel() {
    }

    public DefaultFShoalModel(Collection<FShoalDataPoint> initial) {
        if (initial != null) {
            points.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Vertrag

    @Override
    public int getPointCount() {
        return points.size();
    }

    @Override
    public FShoalDataPoint getPoint(int index) {
        return points.get(index);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ------------------------------------------------------------ Mutation

    public void add(FShoalDataPoint p) {
        if (p == null) {
            return;
        }
        points.add(p);
        fireData();
    }

    public FShoalDataPoint add(String id, String label, String category, double value) {
        FShoalDataPoint p = new FShoalDataPoint(id, label, category, value);
        add(p);
        return p;
    }

    public void addAll(Collection<FShoalDataPoint> more) {
        if (more == null || more.isEmpty()) {
            return;
        }
        points.addAll(more);
        fireData();
    }

    public void setAll(Collection<FShoalDataPoint> all) {
        points.clear();
        if (all != null) {
            points.addAll(all);
        }
        fireData();
    }

    public void remove(int index) {
        points.remove(index);
        fireData();
    }

    public void clear() {
        if (points.isEmpty()) {
            return;
        }
        points.clear();
        fireData();
    }

    /** Meldet eine Wert&auml;nderung an bereits enthaltenen Punkten (z. B. Live-Daten). */
    public void fireDataChanged() {
        fireData();
    }

    // ------------------------------------------------------------ Auswertung

    /** Alle vorkommenden Kategorien in Einf&uuml;gereihenfolge. */
    public List<String> getCategories() {
        Set<String> set = new LinkedHashSet<String>();
        for (int i = 0; i < points.size(); i++) {
            set.add(points.get(i).getCategory());
        }
        return new ArrayList<String>(set);
    }

    public List<FShoalDataPoint> getPoints() {
        return Collections.unmodifiableList(points);
    }

    private void fireData() {
        pcs.firePropertyChange(PROPERTY_DATA, null, points.size());
    }
}
