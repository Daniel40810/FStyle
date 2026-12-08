package com.dan.flegendstyler;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Einfache In-Memory-Implementierung, fluent befüllbar. */
public class DefaultFColorGroupModel implements FColorGroupModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FColorGroup> groups = new ArrayList<>();
    private final Map<Long, FColorGroup> byId = new HashMap<>();

    public DefaultFColorGroupModel addGroup(FColorGroup group) {
        groups.add(group);
        byId.put(group.getId(), group);
        pcs.firePropertyChange("groups", null, groups);
        return this;
    }

    public void removeGroup(long id) {
        FColorGroup g = byId.remove(id);
        if (g != null) {
            groups.remove(g);
            pcs.firePropertyChange("groups", null, groups);
        }
    }

    /** Benachrichtigt gebundene Komponenten nach In-place-Änderungen an Gruppen-Einträgen. */
    public void fireGroupsChanged() {
        pcs.firePropertyChange("groups", null, groups);
    }

    @Override
    public List<FColorGroup> getGroups() {
        return Collections.unmodifiableList(groups);
    }

    @Override
    public FColorGroup findGroup(long id) {
        return byId.get(id);
    }

    @Override
    public int size() {
        return groups.size();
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
