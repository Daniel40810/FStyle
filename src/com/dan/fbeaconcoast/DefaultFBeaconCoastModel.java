package com.dan.fbeaconcoast;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FBeaconCoastModel}.
 *
 * <p>Die Bezugsgr&ouml;&szlig;e {@link #getMaxThroughput()} wird lazy berechnet und bei
 * jeder Daten&auml;nderung verworfen. Alle mutierenden Methoden feuern
 * {@link FBeaconCoastModel#PROP_DATA}.</p>
 *
 * @author com.dan
 */
public class DefaultFBeaconCoastModel implements FBeaconCoastModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FBeacon> beacons = new ArrayList<FBeacon>();

    private String throughputUnit;
    private boolean maxValid;
    private double maxThroughput;

    /** Leeres Model &mdash; JavaBean-tauglicher No-Arg-Konstruktor. */
    public DefaultFBeaconCoastModel() { }

    public DefaultFBeaconCoastModel(Collection<FBeacon> initial) {
        if (initial != null) {
            beacons.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Datenzugriff

    @Override
    public int getBeaconCount() {
        return beacons.size();
    }

    @Override
    public FBeacon getBeacon(int index) {
        return beacons.get(index);
    }

    /** Unver&auml;nderliche Sicht auf alle Feuer. */
    public List<FBeacon> getBeacons() {
        return Collections.unmodifiableList(beacons);
    }

    @Override
    public double getMaxThroughput() {
        ensureMax();
        return maxThroughput;
    }

    @Override
    public String getThroughputUnit() {
        return throughputUnit;
    }

    public void setThroughputUnit(String unit) {
        this.throughputUnit = unit;
        fireDataChanged();
    }

    /** Alle vorkommenden Kategorien in Einf&uuml;gereihenfolge (stabile Farbzuordnung). */
    public Set<String> getCategories() {
        Set<String> out = new LinkedHashSet<String>();
        for (int i = 0; i < beacons.size(); i++) {
            String c = beacons.get(i).getCategory();
            if (c != null && !c.isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    /** Mittlere Auslastung &uuml;ber alle Feuer, 0..1. */
    public float averageLoad() {
        if (beacons.isEmpty()) {
            return 0f;
        }
        float s = 0f;
        for (int i = 0; i < beacons.size(); i++) {
            s += beacons.get(i).getLoad();
        }
        return s / beacons.size();
    }

    /** Summe des Durchsatzes &uuml;ber alle brennenden Feuer. */
    public double totalThroughput() {
        double s = 0;
        for (int i = 0; i < beacons.size(); i++) {
            FBeacon b = beacons.get(i);
            if (b.getStatus().isLit()) {
                s += b.getThroughput();
            }
        }
        return s;
    }

    /** Anzahl der Feuer mit dem angegebenen Status. */
    public int countWithStatus(FBeaconStatus status) {
        int n = 0;
        for (int i = 0; i < beacons.size(); i++) {
            if (beacons.get(i).getStatus() == status) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------ Mutation

    public DefaultFBeaconCoastModel add(FBeacon beacon) {
        if (beacon != null) {
            beacons.add(beacon);
            fireDataChanged();
        }
        return this;
    }

    /** Kurzweg f&uuml;r Label und beide Kennzahlen. */
    public DefaultFBeaconCoastModel add(String label, float load, double throughput) {
        return add(new FBeacon(label, load, throughput));
    }

    /** Vollst&auml;ndiger Kurzweg inklusive Kategorie, Kennung und Status. */
    public DefaultFBeaconCoastModel add(String label, String category, float load, double throughput,
                                         FBeaconRhythm rhythm, FBeaconStatus status) {
        return add(new FBeacon(label, category, load, throughput, rhythm, status));
    }

    public DefaultFBeaconCoastModel addAll(Collection<FBeacon> list) {
        if (list != null && !list.isEmpty()) {
            beacons.addAll(list);
            fireDataChanged();
        }
        return this;
    }

    public void remove(int index) {
        beacons.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (!beacons.isEmpty()) {
            beacons.clear();
            fireDataChanged();
        }
    }

    /**
     * Verteilt alle Feuer ohne eigene Peilung gleichm&auml;&szlig;ig auf dem Bogen der
     * Bucht.
     *
     * <p>Die R&auml;nder bleiben frei: W&uuml;rden die &auml;u&szlig;ersten Feuer genau auf den
     * Bogenenden sitzen, st&uuml;nden sie am Bildrand und ihre Strahlen liefen zur
     * H&auml;lfte aus dem Bild. Der Einzug betr&auml;gt eine halbe Teilung, dieselbe
     * Regel, nach der man Achsenbeschriftungen setzt.</p>
     *
     * @param arcDegrees &Ouml;ffnungswinkel der Bucht, typisch 120 bis 200
     */
    public DefaultFBeaconCoastModel layoutBay(float arcDegrees) {
        int n = beacons.size();
        if (n == 0) {
            return this;
        }
        float arc = Math.max(20f, Math.min(340f, arcDegrees));
        float step = arc / n;
        float start = -arc * 0.5f + step * 0.5f;
        for (int i = 0; i < n; i++) {
            FBeacon b = beacons.get(i);
            if (!b.hasBearing()) {
                b.setBearing(start + step * i);
            }
        }
        fireDataChanged();
        return this;
    }

    /**
     * Wie {@link #layoutBay(float)}, verteilt zus&auml;tzlich aber deterministisch
     * H&ouml;hen und Gr&ouml;&szlig;en, damit die K&uuml;ste nicht gestempelt wirkt.
     */
    public DefaultFBeaconCoastModel layoutBay(float arcDegrees, long seed) {
        layoutBay(arcDegrees);
        java.util.Random rnd = new java.util.Random(seed);
        for (int i = 0; i < beacons.size(); i++) {
            FBeacon b = beacons.get(i);
            b.setHeight(0.78f + rnd.nextFloat() * 0.5f);
            b.setScale(0.9f + rnd.nextFloat() * 0.25f);
        }
        fireDataChanged();
        return this;
    }

    /**
     * Meldet eine Daten&auml;nderung. Muss aufgerufen werden, wenn ein bereits
     * eingef&uuml;gtes {@link FBeacon} von au&szlig;en mutiert wurde.
     */
    public void fireDataChanged() {
        maxValid = false;
        pcs.firePropertyChange(PROP_DATA, null, beacons.size());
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

    private void ensureMax() {
        if (maxValid) {
            return;
        }
        double m = 0;
        for (int i = 0; i < beacons.size(); i++) {
            double t = beacons.get(i).getThroughput();
            if (t > m) {
                m = t;
            }
        }
        maxThroughput = (m < 1e-9) ? 1d : m;
        maxValid = true;
    }
}
