package com.dan.fribbon;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Vertrag fuer das Datenmodell von {@link FRibbon}. {@code setModel(...)} auf FRibbon
 * ist der primaere Daten-API-Vertrag; die Komponente rendert ausschliesslich aus dem Model.
 */
public interface FRibbonModel {

    int getGroupCount();

    FRibbonGroup getGroup(int index);

    List<FRibbonGroup> getGroups();

    void addGroup(FRibbonGroup group);

    void removeGroup(FRibbonGroup group);

    void clear();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
