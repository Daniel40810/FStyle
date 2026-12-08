package com.dan.fforgechart;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Veränderliche Standard-Implementierung von {@link FForgeChartModel}.
 *
 * <p>Jede Mutation feuert ein {@code PropertyChangeEvent}. Die Komponente vergleicht
 * anschließend selbst alten und neuen Wertestand, um zu erkennen, welche Barren sich
 * geändert haben (Funkenflug) — das Model muss also keine Index-Granularität liefern.</p>
 *
 * @author com.dan
 */
public class DefaultFForgeChartModel implements FForgeChartModel {

    /** Feuert bei jeder strukturellen Änderung (add/remove/clear). */
    public static final String PROP_DATA = "data";
    /** Feuert, wenn sich der Wert eines bestehenden Barrens ändert. */
    public static final String PROP_VALUE = "value";

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FForgeBar> bars = new ArrayList<FForgeBar>();

    public DefaultFForgeChartModel() {
    }

    // ---- Lesen ---------------------------------------------------------

    @Override
    public int getBarCount() {
        return bars.size();
    }

    @Override
    public FForgeBar getBar(int index) {
        return bars.get(index);
    }

    /** Index des Barrens mit dieser Beschriftung, oder -1. */
    public int indexOf(String label) {
        for (int i = 0; i < bars.size(); i++) {
            if (bars.get(i).getLabel().equals(label)) {
                return i;
            }
        }
        return -1;
    }

    // ---- Schreiben -----------------------------------------------------

    public FForgeBar add(String label, double value) {
        return add(new FForgeBar(label, value));
    }

    public FForgeBar add(String label, double value, Color overrideColor) {
        return add(new FForgeBar(label, value, overrideColor));
    }

    public FForgeBar add(FForgeBar bar) {
        if (bar == null) {
            throw new IllegalArgumentException("bar darf nicht null sein");
        }
        bars.add(bar);
        pcs.firePropertyChange(PROP_DATA, null, bar);
        return bar;
    }

    public void remove(int index) {
        FForgeBar old = bars.remove(index);
        pcs.firePropertyChange(PROP_DATA, old, null);
    }

    public void clear() {
        if (bars.isEmpty()) {
            return;
        }
        bars.clear();
        pcs.firePropertyChange(PROP_DATA, null, null);
    }

    /** Setzt den Wert eines Barrens; löst Glut-Animation und Funkenflug aus. */
    public void setValue(int index, double value) {
        FForgeBar bar = bars.get(index);
        double old = bar.getValue();
        if (old == value) {
            return;
        }
        bar.setValue(value);
        pcs.firePropertyChange(PROP_VALUE, old, value);
    }

    /** Setzt den Wert des Barrens mit dieser Beschriftung; legt ihn bei Bedarf an. */
    public void setValue(String label, double value) {
        int idx = indexOf(label);
        if (idx < 0) {
            add(label, value);
        } else {
            setValue(idx, value);
        }
    }

    /** Ersetzt alle Werte in einem Rutsch (Länge muss zur Barren-Anzahl passen). */
    public void setValues(double[] values) {
        if (values == null || values.length != bars.size()) {
            throw new IllegalArgumentException("values muss genauso lang sein wie die Barren-Liste");
        }
        boolean changed = false;
        for (int i = 0; i < values.length; i++) {
            if (bars.get(i).getValue() != values[i]) {
                bars.get(i).setValue(values[i]);
                changed = true;
            }
        }
        if (changed) {
            pcs.firePropertyChange(PROP_VALUE, null, values);
        }
    }

    /**
     * Meldet der Komponente eine Änderung, die direkt auf einem {@link FForgeBar}-Objekt
     * vorgenommen wurde (z. B. {@code model.getBar(0).setValue(...)}).
     */
    public void fireDataChanged() {
        pcs.firePropertyChange(PROP_VALUE, null, null);
    }

    // ---- Listener ------------------------------------------------------

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
