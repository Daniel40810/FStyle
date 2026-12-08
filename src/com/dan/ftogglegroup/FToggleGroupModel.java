package com.dan.ftogglegroup;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/** Datenmodell für {@link FToggleGroup}: Optionsliste + exklusiver Auswahlindex. */
public interface FToggleGroupModel {

    int getOptionCount();

    FToggleOption getOption(int index);

    int getSelectedIndex();

    void setSelectedIndex(int index);

    void addOption(FToggleOption option);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    class DefaultFToggleGroupModel implements FToggleGroupModel {

        private final List<FToggleOption> options = new ArrayList<FToggleOption>();
        private int selectedIndex = -1;
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFToggleGroupModel() {
        }

        public DefaultFToggleGroupModel(String... labels) {
            for (String l : labels) {
                options.add(new FToggleOption.DefaultFToggleOption(l));
            }
            if (options.size() > 0) {
                selectedIndex = 0;
            }
        }

        @Override
        public int getOptionCount() {
            return options.size();
        }

        @Override
        public FToggleOption getOption(int index) {
            return options.get(index);
        }

        @Override
        public int getSelectedIndex() {
            return selectedIndex;
        }

        @Override
        public void setSelectedIndex(int index) {
            if (index < -1 || index >= options.size() || index == selectedIndex) {
                return;
            }
            int old = selectedIndex;
            selectedIndex = index;
            pcs.firePropertyChange("selectedIndex", old, selectedIndex);
        }

        @Override
        public void addOption(FToggleOption option) {
            options.add(option);
            if (selectedIndex == -1) {
                selectedIndex = 0;
            }
            pcs.firePropertyChange("options", null, options);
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
