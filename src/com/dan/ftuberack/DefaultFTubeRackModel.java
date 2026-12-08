package com.dan.ftuberack;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FTubeRackModel}.
 * Tubes können hinzugefügt, entfernt und neu angeordnet werden;
 * alle Änderungen feuern PropertyChange "tubes".
 */
public class DefaultFTubeRackModel implements FTubeRackModel {

    private final PropertyChangeSupport pcs  = new PropertyChangeSupport(this);
    private final List<FTubeModel>      tubes = new ArrayList<>();

    public DefaultFTubeRackModel() {}

    // ---- Manipulation -------------------------------------------------------

    public void addTube(FTubeModel tube) {
        if (tube == null) throw new IllegalArgumentException("tube must not be null");
        tubes.add(tube);
        pcs.firePropertyChange("tubes", null, Collections.unmodifiableList(tubes));
    }

    public void removeTube(FTubeModel tube) {
        if (tubes.remove(tube)) {
            pcs.firePropertyChange("tubes", null, Collections.unmodifiableList(tubes));
        }
    }

    public void removeTube(int index) {
        tubes.remove(index);
        pcs.firePropertyChange("tubes", null, Collections.unmodifiableList(tubes));
    }

    public void setTubes(List<FTubeModel> newTubes) {
        tubes.clear();
        if (newTubes != null) tubes.addAll(newTubes);
        pcs.firePropertyChange("tubes", null, Collections.unmodifiableList(tubes));
    }

    // ---- FTubeRackModel -----------------------------------------------------

    @Override public int getTubeCount()     { return tubes.size(); }
    @Override public FTubeModel getTube(int i) { return tubes.get(i); }

    @Override
    public List<FTubeModel> getTubes() {
        return Collections.unmodifiableList(tubes);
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
