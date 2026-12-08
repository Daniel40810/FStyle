package com.dan.fpropertygrid;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/** Datenmodell für {@link FPropertyGrid}: geordnete Itemliste + Value-Change-Notification. */
public interface FPropertyModel {

    List<FPropertyItem> getItems();

    void addItem(FPropertyItem item);

    /** Vom Grid nach committetem Editor-Wert aufgerufen — feuert "valueChanged". */
    void notifyValueChanged(FPropertyItem item, Object oldValue, Object newValue);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    class DefaultFPropertyModel implements FPropertyModel {

        private final List<FPropertyItem> items = new ArrayList<FPropertyItem>();
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFPropertyModel() {
        }

        @Override
        public List<FPropertyItem> getItems() {
            return items;
        }

        @Override
        public void addItem(FPropertyItem item) {
            items.add(item);
            pcs.firePropertyChange("items", null, items);
        }

        @Override
        public void notifyValueChanged(FPropertyItem item, Object oldValue, Object newValue) {
            pcs.firePropertyChange("valueChanged:" + item.getName(), oldValue, newValue);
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
}
