package com.dan.fsegmentedcontrol;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FSegmentedControlModel}. Haelt eine
 * private Kopie der Item-Liste (unveraenderlich nach aussen exponiert) und
 * einen stets gueltigen Auswahl-Index.
 */
public class DefaultFSegmentedControlModel implements FSegmentedControlModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private List<FSegmentedControlItem> items = Collections.emptyList();
    private int selectedIndex = -1;

    public DefaultFSegmentedControlModel() {
    }

    public DefaultFSegmentedControlModel(List<FSegmentedControlItem> items) {
        setItems(items);
    }

    @Override
    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public void setSelectedIndex(int index) {
        if (items.isEmpty()) {
            if (index != -1) {
                throw new IllegalArgumentException("Keine Items vorhanden — nur Index -1 gueltig");
            }
            return;
        }
        if (index < 0 || index >= items.size()) {
            throw new IllegalArgumentException(
                    "index " + index + " ausserhalb [0, " + (items.size() - 1) + "]");
        }
        int old = this.selectedIndex;
        if (old == index) {
            return;
        }
        this.selectedIndex = index;
        pcs.firePropertyChange("selectedIndex", old, index);
    }

    @Override
    public List<FSegmentedControlItem> getItems() {
        return items;
    }

    @Override
    public void setItems(List<FSegmentedControlItem> newItems) {
        if (newItems == null) {
            throw new IllegalArgumentException("items darf nicht null sein");
        }
        List<FSegmentedControlItem> old = this.items;
        int oldIndex = this.selectedIndex;

        this.items = Collections.unmodifiableList(new ArrayList<>(newItems));
        this.selectedIndex = this.items.isEmpty() ? -1 : 0;

        pcs.firePropertyChange("items", old, this.items);
        if (oldIndex != this.selectedIndex) {
            pcs.firePropertyChange("selectedIndex", oldIndex, this.selectedIndex);
        }
    }

    @Override
    public FSegmentedControlItem getSelectedItem() {
        return (selectedIndex >= 0 && selectedIndex < items.size()) ? items.get(selectedIndex) : null;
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
