package com.dan.fbubblechamber;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FBubbleChamberModel}.
 * Thread-Zugriff sollte auf dem EDT erfolgen (Swing-üblich).
 */
public class DefaultFBubbleChamberModel implements FBubbleChamberModel {

    private final PropertyChangeSupport pcs   = new PropertyChangeSupport(this);
    private final List<FBubbleItem>     items = new ArrayList<>();

    public DefaultFBubbleChamberModel() {}

    // ---- Manipulation -------------------------------------------------------

    public void addItem(FBubbleItem item) {
        if (item == null) throw new IllegalArgumentException("item must not be null");
        items.add(item);
        pcs.firePropertyChange("items", null, snapshot());
    }

    public void removeItem(FBubbleItem item) {
        if (items.remove(item)) pcs.firePropertyChange("items", null, snapshot());
    }

    public void removeItem(int index) {
        items.remove(index);
        pcs.firePropertyChange("items", null, snapshot());
    }

    /** Wert eines vorhandenen Items ändern (feuert "value" + Layout-Neuberechnung). */
    public void updateValue(String id, double newValue) {
        for (FBubbleItem it : items) {
            if (it.getId().equals(id)) {
                double old = it.getValue();
                it.setValue(newValue);
                pcs.firePropertyChange("value", old, newValue);
                return;
            }
        }
    }

    public void setItems(List<FBubbleItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        pcs.firePropertyChange("items", null, snapshot());
    }

    public void clear() {
        items.clear();
        pcs.firePropertyChange("items", null, snapshot());
    }

    // ---- FBubbleChamberModel -----------------------------------------------

    @Override public int getItemCount()       { return items.size(); }
    @Override public FBubbleItem getItem(int i){ return items.get(i); }

    @Override public List<FBubbleItem> getItems() { return snapshot(); }

    @Override public double getMaxValue() {
        double max = Double.NEGATIVE_INFINITY;
        for (FBubbleItem it : items) max = Math.max(max, it.getValue());
        return max == Double.NEGATIVE_INFINITY ? 1.0 : max;
    }

    @Override public double getMinValue() {
        double min = Double.POSITIVE_INFINITY;
        for (FBubbleItem it : items) min = Math.min(min, it.getValue());
        return min == Double.POSITIVE_INFINITY ? 0.0 : min;
    }

    private List<FBubbleItem> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    // ---- PropertyChange ----------------------------------------------------

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }
    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
