package com.dan.fmodelcombo;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * DefaultFModelPartsModel &mdash; Standard-Implementierung von {@link FModelPartsModel}: eine
 * feste Liste von {@link FModelPart}s (typischerweise aus {@link FGroupedObjLoader}) mit
 * Auswahl- und Hover-Index.
 *
 * @author com.dan
 */
public class DefaultFModelPartsModel implements FModelPartsModel {

    private final List<FModelPart> parts;
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private int selectedIndex = -1;
    private int hoveredIndex = -1;

    public DefaultFModelPartsModel() {
        this.parts = new ArrayList<FModelPart>();
    }

    public DefaultFModelPartsModel(List<FModelPart> parts) {
        this.parts = new ArrayList<FModelPart>(parts);
        if (!this.parts.isEmpty()) {
            this.selectedIndex = 0;
        }
    }

    @Override
    public int getPartCount() {
        return parts.size();
    }

    @Override
    public FModelPart getPart(int index) {
        return (index < 0 || index >= parts.size()) ? null : parts.get(index);
    }

    @Override
    public List<FModelPart> getParts() {
        return Collections.unmodifiableList(parts);
    }

    @Override
    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public void setSelectedIndex(int index) {
        int clamped = (index < -1 || index >= parts.size()) ? -1 : index;
        if (selectedIndex == clamped) {
            return;
        }
        int old = selectedIndex;
        selectedIndex = clamped;
        pcs.firePropertyChange("selectedIndex", old, selectedIndex);
    }

    @Override
    public int getHoveredIndex() {
        return hoveredIndex;
    }

    @Override
    public void setHoveredIndex(int index) {
        int clamped = (index < -1 || index >= parts.size()) ? -1 : index;
        if (hoveredIndex == clamped) {
            return;
        }
        int old = hoveredIndex;
        hoveredIndex = clamped;
        pcs.firePropertyChange("hoveredIndex", old, hoveredIndex);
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
