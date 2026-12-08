package com.dan.fsidepanel;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/** Datenmodell für {@link FSidePanel}: Navigationseinträge + exklusive Auswahl. */
public interface FDrawerModel {

    int getItemCount();

    FDrawerItem getItem(int index);

    int getSelectedIndex();

    void setSelectedIndex(int index);

    void addItem(FDrawerItem item);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    class DefaultFDrawerModel implements FDrawerModel {

        private final List<FDrawerItem> items = new ArrayList<FDrawerItem>();
        private int selectedIndex = -1;
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFDrawerModel() {
        }

        public DefaultFDrawerModel(String... labels) {
            for (String l : labels) {
                items.add(new FDrawerItem.DefaultFDrawerItem(l));
            }
            if (!items.isEmpty()) {
                selectedIndex = 0;
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public FDrawerItem getItem(int index) {
            return items.get(index);
        }

        @Override
        public int getSelectedIndex() {
            return selectedIndex;
        }

        @Override
        public void setSelectedIndex(int index) {
            if (index < -1 || index >= items.size() || index == selectedIndex) {
                return;
            }
            int old = selectedIndex;
            selectedIndex = index;
            pcs.firePropertyChange("selectedIndex", old, selectedIndex);
        }

        @Override
        public void addItem(FDrawerItem item) {
            items.add(item);
            if (selectedIndex == -1) {
                selectedIndex = 0;
            }
            pcs.firePropertyChange("items", null, items);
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
