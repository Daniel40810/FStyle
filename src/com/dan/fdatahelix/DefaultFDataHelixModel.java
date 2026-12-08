package com.dan.fdatahelix;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Standard-Implementierung von {@link FDataHelixModel}.
 *
 * <p>Min/Max werden lazy über beide Stränge berechnet und bei jeder
 * Datenänderung invalidiert. Alle mutierenden Methoden feuern
 * {@link FDataHelixModel#PROP_DATA}.</p>
 *
 * @author com.dan
 */
public class DefaultFDataHelixModel implements FDataHelixModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FHelixPair> pairs = new ArrayList<FHelixPair>();

    private String seriesNameA = "A";
    private String seriesNameB = "B";
    private String valueUnit;

    private boolean rangeValid;
    private double min;
    private double max;

    /** Leeres Model &mdash; JavaBean-tauglicher No-Arg-Konstruktor. */
    public DefaultFDataHelixModel() { }

    public DefaultFDataHelixModel(Collection<FHelixPair> initial) {
        if (initial != null) {
            pairs.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Datenzugriff

    @Override
    public int getPairCount() {
        return pairs.size();
    }

    @Override
    public FHelixPair getPair(int index) {
        return pairs.get(index);
    }

    /** Unveränderliche Sicht auf alle Paare. */
    public List<FHelixPair> getPairs() {
        return Collections.unmodifiableList(pairs);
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
    public String getSeriesName(FHelixStrand strand) {
        return (strand == FHelixStrand.B) ? seriesNameB : seriesNameA;
    }

    public String getSeriesNameA() { return seriesNameA; }

    /** Anzeigename des Strangs A, z. B. {@code "Soll"}. */
    public void setSeriesNameA(String name) {
        this.seriesNameA = name;
        fireDataChanged();
    }

    public String getSeriesNameB() { return seriesNameB; }

    /** Anzeigename des Strangs B, z. B. {@code "Ist"}. */
    public void setSeriesNameB(String name) {
        this.seriesNameB = name;
        fireDataChanged();
    }

    /** Setzt beide Reihennamen in einem Aufruf. */
    public DefaultFDataHelixModel setSeriesNames(String nameA, String nameB) {
        this.seriesNameA = nameA;
        this.seriesNameB = nameB;
        fireDataChanged();
        return this;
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

    /** Fügt ein fertiges Paar hinzu. */
    public DefaultFDataHelixModel add(FHelixPair pair) {
        if (pair != null) {
            pairs.add(pair);
            fireDataChanged();
        }
        return this;
    }

    /** Bequemer Kurzweg: Label und beide Werte in einem Aufruf. */
    public DefaultFDataHelixModel add(String label, double valueA, double valueB) {
        return add(new FHelixPair(label, valueA, valueB));
    }

    public DefaultFDataHelixModel addAll(Collection<FHelixPair> ps) {
        if (ps != null && !ps.isEmpty()) {
            pairs.addAll(ps);
            fireDataChanged();
        }
        return this;
    }

    public void remove(int index) {
        pairs.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (!pairs.isEmpty()) {
            pairs.clear();
            fireDataChanged();
        }
    }

    /**
     * Meldet eine Datenänderung. Muss aufgerufen werden, wenn ein bereits
     * eingefügtes {@link FHelixPair} von außen mutiert wurde.
     */
    public void fireDataChanged() {
        rangeValid = false;
        pcs.firePropertyChange(PROP_DATA, null, pairs.size());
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
        if (pairs.isEmpty()) {
            min = 0;
            max = 1;
        } else {
            min = Double.MAX_VALUE;
            max = -Double.MAX_VALUE;
            for (int i = 0; i < pairs.size(); i++) {
                FHelixPair p = pairs.get(i);
                double a = p.getValueA();
                double b = p.getValueB();
                if (a < min) min = a;
                if (a > max) max = a;
                if (b < min) min = b;
                if (b > max) max = b;
            }
            if (max - min < 1e-9) {
                max = min + 1; // degenerierter Bereich -> Rampe bleibt definiert
            }
        }
        rangeValid = true;
    }
}
