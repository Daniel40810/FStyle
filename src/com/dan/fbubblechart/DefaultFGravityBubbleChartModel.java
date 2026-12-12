package com.dan.fbubblechart;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable default implementation of {@link FGravityBubbleChartModel}.
 * <p>
 * Thread-affinity: mutate on the EDT. All mutators fire the appropriate
 * property change so the chart animates spawn / implode / resize.
 * </p>
 */
public class DefaultFGravityBubbleChartModel implements FGravityBubbleChartModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FBubbleEntry> entries = new ArrayList<FBubbleEntry>();

    public DefaultFGravityBubbleChartModel() { }

    // ── Mutators ─────────────────────────────────────────────────

    /** Add a categorized entry. */
    public FBubbleEntry add(String label, double value, FBubbleCategory category) {
        FBubbleEntry e = new FBubbleEntry(label, value, category);
        entries.add(e);
        pcs.firePropertyChange(PROP_DATA, null, e);
        return e;
    }

    /** Add a free-colored entry. */
    public FBubbleEntry add(String label, double value,
                            java.awt.Color top, java.awt.Color bottom) {
        FBubbleEntry e = new FBubbleEntry(label, value, top, bottom);
        entries.add(e);
        pcs.firePropertyChange(PROP_DATA, null, e);
        return e;
    }

    public void add(FBubbleEntry e) {
        entries.add(e);
        pcs.firePropertyChange(PROP_DATA, null, e);
    }

    /** Remove an entry (chart will implode its bubble). */
    public boolean remove(FBubbleEntry e) {
        boolean removed = entries.remove(e);
        if (removed) pcs.firePropertyChange(PROP_DATA, e, null);
        return removed;
    }

    public FBubbleEntry removeAt(int index) {
        FBubbleEntry e = entries.remove(index);
        pcs.firePropertyChange(PROP_DATA, e, null);
        return e;
    }

    private double reference;

    public void clear() {
        if (entries.isEmpty()) return;
        entries.clear();
        pcs.firePropertyChange(PROP_DATA, null, null);
    }

    /** Replace an entry in place (e.g. new value); fires PROP_VALUE. */
    public void update(int index, FBubbleEntry replacement) {
        FBubbleEntry old = entries.set(index, replacement);
        pcs.firePropertyChange(PROP_VALUE, old, replacement);
    }

    // ── Accessors ────────────────────────────────────────────────

    public int getEntryCount() { return entries.size(); }

    public FBubbleEntry getEntry(int index) { return entries.get(index); }

    public List<FBubbleEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    /**
     * Ein Bezugswert für die Größe der Blasen: Die größte Blase steht für den
     * größeren aus diesem Wert und dem größten Eintrag. Mehrere Diagramme mit
     * demselben Bezug zeigen gleiche Werte gleich groß. 0 hebt ihn auf.
     */
    public void setReferenceMaximum(double reference) {
        this.reference = Math.max(0, reference);
        pcs.firePropertyChange(PROP_VALUE, null, null);
    }

    public double getReferenceMaximum() { return reference; }

    public double getMaxValue() {
        double max = reference;
        for (int i = 0; i < entries.size(); i++) {
            double v = entries.get(i).getValue();
            if (v > max) max = v;
        }
        return max <= 0 ? 1.0 : max;
    }

    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
