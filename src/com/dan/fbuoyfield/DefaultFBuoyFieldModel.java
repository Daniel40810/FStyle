package com.dan.fbuoyfield;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FBuoyFieldModel}.
 *
 * <p>Min/Max werden lazy berechnet und bei jeder Datenänderung invalidiert.
 * Alle mutierenden Methoden feuern {@link FBuoyFieldModel#PROP_DATA}.</p>
 *
 * @author com.dan
 */
public class DefaultFBuoyFieldModel implements FBuoyFieldModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FBuoy> buoys = new ArrayList<FBuoy>();

    private String valueUnit;
    private boolean rangeValid;
    private double min;
    private double max;

    /** Leeres Model — JavaBean-tauglicher No-Arg-Konstruktor. */
    public DefaultFBuoyFieldModel() { }

    public DefaultFBuoyFieldModel(Collection<FBuoy> initial) {
        if (initial != null) {
            buoys.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Datenzugriff

    @Override
    public int getBuoyCount() {
        return buoys.size();
    }

    @Override
    public FBuoy getBuoy(int index) {
        return buoys.get(index);
    }

    /** Unveränderliche Sicht auf alle Bojen. */
    public List<FBuoy> getBuoys() {
        return Collections.unmodifiableList(buoys);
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

    /**
     * Alle vorkommenden Kategorien in Einfügereihenfolge — die Reihenfolge
     * bestimmt in {@link FBuoyField} die Farbzuordnung und ist damit stabil,
     * solange sich der Datensatz nicht ändert.
     */
    public Set<String> getCategories() {
        Set<String> out = new LinkedHashSet<String>();
        for (int i = 0; i < buoys.size(); i++) {
            String c = buoys.get(i).getCategory();
            if (c != null && !c.isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    // ------------------------------------------------------------ Mutation

    public DefaultFBuoyFieldModel add(FBuoy b) {
        if (b != null) {
            buoys.add(b);
            fireDataChanged();
        }
        return this;
    }

    /** Bequemer Kurzweg für Position, Wert und Label. */
    public DefaultFBuoyFieldModel add(float x, float z, double value, String label) {
        return add(new FBuoy(x, z, value, label));
    }

    /** Vollständiger Kurzweg inklusive Kategorie und Blinkkennung. */
    public DefaultFBuoyFieldModel add(float x, float z, double value, String label,
                                       String category, FBuoyRhythm rhythm) {
        return add(new FBuoy(x, z, value, label, category, rhythm));
    }

    public DefaultFBuoyFieldModel addAll(Collection<FBuoy> bs) {
        if (bs != null && !bs.isEmpty()) {
            buoys.addAll(bs);
            fireDataChanged();
        }
        return this;
    }

    public void remove(int index) {
        buoys.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (!buoys.isEmpty()) {
            buoys.clear();
            fireDataChanged();
        }
    }

    /**
     * Meldet eine Datenänderung. Muss aufgerufen werden, wenn eine bereits
     * eingefügte {@link FBuoy} von außen mutiert wurde.
     */
    public void fireDataChanged() {
        rangeValid = false;
        pcs.firePropertyChange(PROP_DATA, null, buoys.size());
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
        if (buoys.isEmpty()) {
            min = 0;
            max = 1;
        } else {
            min = Double.MAX_VALUE;
            max = -Double.MAX_VALUE;
            for (int i = 0; i < buoys.size(); i++) {
                double v = buoys.get(i).getValue();
                if (v < min) min = v;
                if (v > max) max = v;
            }
            if (min > max) {
                min = 0;       // nur Bojen ohne Wert (NaN)
                max = 1;
            }
            if (max - min < 1e-9) {
                max = min + 1; // degenerierter Bereich -> Tiefgangsrampe bleibt definiert
            }
        }
        rangeValid = true;
    }
}
