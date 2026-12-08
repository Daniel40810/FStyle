package com.dan.fphongscatter3d;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Standard-Implementierung von {@link FScatterDataModel} auf Basis einer {@link java.util.ArrayList}.
 *
 * <p>Alle mutierenden Methoden feuern {@link FScatterDataModel#PROPERTY_DATA}. Für Massen-Ladungen
 * gibt es {@link #setPoints(java.util.Collection)} und {@link #addAll(java.util.Collection)}, die
 * nur <b>eine</b> Benachrichtigung auslösen (kein Repaint-Sturm bei 10.000 Punkten).</p>
 *
 * @author com.dan
 */
public class DefaultFScatterDataModel implements FScatterDataModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FScatterPoint> points = new ArrayList<FScatterPoint>();

    /** JavaBean-Konstruktor: leeres Model. */
    public DefaultFScatterDataModel() {
    }

    public DefaultFScatterDataModel(Collection<FScatterPoint> initial) {
        if (initial != null) {
            points.addAll(initial);
        }
    }

    @Override
    public int getPointCount() {
        return points.size();
    }

    @Override
    public FScatterPoint getPoint(int index) {
        return points.get(index);
    }

    /** Unveränderliche Sicht auf die Punktliste. */
    public List<FScatterPoint> getPoints() {
        return Collections.unmodifiableList(points);
    }

    public void add(FScatterPoint p) {
        if (p == null) {
            return;
        }
        points.add(p);
        fireDataChanged();
    }

    /** Bequemlichkeit: Punkt aus Rohwerten anlegen und anhängen. */
    public void add(double x, double y, double z, double size, double colorValue, String label) {
        add(new FScatterPoint(x, y, z, size, colorValue, label));
    }

    public void addAll(Collection<FScatterPoint> more) {
        if (more == null || more.isEmpty()) {
            return;
        }
        points.addAll(more);
        fireDataChanged();
    }

    /** Ersetzt den kompletten Datenbestand in einem Rutsch. */
    public void setPoints(Collection<FScatterPoint> newPoints) {
        points.clear();
        if (newPoints != null) {
            points.addAll(newPoints);
        }
        fireDataChanged();
    }

    public void remove(int index) {
        points.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (points.isEmpty()) {
            return;
        }
        points.clear();
        fireDataChanged();
    }

    /** Feuert die Datenänderung manuell — nötig, wenn extern an der Liste vorbei geändert wurde. */
    public void fireDataChanged() {
        pcs.firePropertyChange(PROPERTY_DATA, null, points.size());
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ============================================================== Demo-/Testdaten

    /**
     * Erzeugt ein reproduzierbares Beispiel-Model (drei Gauss-Cluster) — für Demos, Palette-Vorschau
     * und Smoke-Tests, damit die Komponente ohne Anwendungsdaten etwas Sinnvolles zeigt.
     *
     * @param count Anzahl der Punkte insgesamt
     * @param seed  Zufalls-Seed für Reproduzierbarkeit
     */
    public static DefaultFScatterDataModel sampleClusters(int count, long seed) {
        Random rnd = new Random(seed);
        double[][] centers = {
                {-2.2, -1.6, 1.4},
                {1.9, 2.1, 3.6},
                {2.4, -2.3, 1.0}
        };
        String[] names = {"Alpha", "Beta", "Gamma"};

        List<FScatterPoint> list = new ArrayList<FScatterPoint>(count);
        for (int i = 0; i < count; i++) {
            int c = i % centers.length;
            double x = centers[c][0] + rnd.nextGaussian() * 1.15;
            double y = centers[c][1] + rnd.nextGaussian() * 1.15;
            double z = Math.max(0.05, centers[c][2] + rnd.nextGaussian() * 0.85);
            double size = 0.35 + rnd.nextDouble() * 0.65;
            double colorValue = z;
            list.add(new FScatterPoint(x, y, z, size, colorValue, names[c] + "-" + (i / centers.length + 1)));
        }
        return new DefaultFScatterDataModel(list);
    }
}
