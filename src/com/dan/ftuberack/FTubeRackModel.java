package com.dan.ftuberack;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für den gesamten Reagenzglas-Ständer.
 * Verwaltet eine geordnete Liste von {@link FTubeModel}s.
 *
 * Strukturelle Änderungen (add/remove/reorder) feuern PropertyChange "tubes".
 */
public interface FTubeRackModel {

    /** Anzahl der Gläser im Ständer. */
    int getTubeCount();

    /** Glas an Position {@code index}. */
    FTubeModel getTube(int index);

    /** Unveränderliche Schnappschuss-Liste aller Gläser. */
    List<FTubeModel> getTubes();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
