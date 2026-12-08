package com.dan.fribbon;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mutable Default-Implementierung von {@link FRibbonModel}. Aenderungen propagieren
 * ueber {@link PropertyChangeSupport}, damit {@link FRibbon} bei Datenaenderung neu aufbaut.
 */
public class DefaultFRibbonModel implements FRibbonModel {

    public static final String PROP_GROUPS = "groups";

    private final List<FRibbonGroup> groups = new ArrayList<>();
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    @Override
    public int getGroupCount() {
        return groups.size();
    }

    @Override
    public FRibbonGroup getGroup(int index) {
        return groups.get(index);
    }

    @Override
    public List<FRibbonGroup> getGroups() {
        return Collections.unmodifiableList(groups);
    }

    @Override
    public void addGroup(FRibbonGroup group) {
        if (group == null) {
            throw new IllegalArgumentException("group darf nicht null sein");
        }
        groups.add(group);
        pcs.firePropertyChange(PROP_GROUPS, null, group);
    }

    @Override
    public void removeGroup(FRibbonGroup group) {
        if (groups.remove(group)) {
            pcs.firePropertyChange(PROP_GROUPS, group, null);
        }
    }

    @Override
    public void clear() {
        if (!groups.isEmpty()) {
            groups.clear();
            pcs.firePropertyChange(PROP_GROUPS, null, null);
        }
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
