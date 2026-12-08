package com.dan.flegendstyler;

import java.beans.PropertyChangeListener;
import java.util.List;

/** Datenmodell-Vertrag für {@link FLegendStyler}. */
public interface FColorGroupModel {

    List<FColorGroup> getGroups();

    FColorGroup findGroup(long id);

    int size();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
