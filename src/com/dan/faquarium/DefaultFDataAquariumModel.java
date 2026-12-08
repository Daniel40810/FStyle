package com.dan.faquarium;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Mutierbare Standard-Implementierung von {@link FDataAquariumModel}.
 *
 * <p>Alle strukturellen Aenderungen feuern {@link FDataAquariumModel#POINTS_PROPERTY}.
 * Aenderungen <em>innerhalb</em> eines bereits eingefuegten {@link FAquariumPoint}
 * (z.&nbsp;B. neuer Wert) feuern absichtlich nicht — die Komponente rendert ohnehin
 * kontinuierlich; ein Event pro Wertaenderung waere reiner Overhead. Wer eine sofortige
 * Neuverteilung will, ruft {@link #fireChanged()}.</p>
 */
public class DefaultFDataAquariumModel implements FDataAquariumModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FAquariumPoint> points = new ArrayList<FAquariumPoint>();

    public DefaultFDataAquariumModel() {
    }

    public DefaultFDataAquariumModel(Collection<FAquariumPoint> initial) {
        if (initial != null) {
            points.addAll(initial);
        }
    }

    @Override
    public int getPointCount() {
        return points.size();
    }

    @Override
    public FAquariumPoint getPoint(int index) {
        return points.get(index);
    }

    @Override
    public List<FAquariumPoint> getPoints() {
        return Collections.unmodifiableList(points);
    }

    // ---- Mutation ----------------------------------------------------

    public void addPoint(FAquariumPoint p) {
        if (p == null) {
            return;
        }
        points.add(p);
        fireChanged();
    }

    /** Bequemer Kurzweg fuer Demos und einfache Datensaetze. */
    public FAquariumPoint addPoint(String label, double value, Color color, FAquariumShape shape, float radius) {
        FAquariumPoint p = new FAquariumPoint(label, value, color, shape, radius);
        points.add(p);
        fireChanged();
        return p;
    }

    public void addPoints(Collection<FAquariumPoint> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }
        points.addAll(batch);
        fireChanged();
    }

    public void removePoint(FAquariumPoint p) {
        if (points.remove(p)) {
            fireChanged();
        }
    }

    public void clear() {
        if (points.isEmpty()) {
            return;
        }
        points.clear();
        fireChanged();
    }

    /**
     * Meldet der Komponente, dass sich die Daten geaendert haben. Auch oeffentlich nutzbar,
     * wenn Anwendungscode Punkte direkt ueber {@link FAquariumPoint}-Setter aktualisiert
     * hat und eine Neuverteilung im Becken wuenscht.
     */
    public void fireChanged() {
        pcs.firePropertyChange(POINTS_PROPERTY, null, points.size());
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
