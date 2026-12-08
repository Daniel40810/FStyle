package com.dan.fslimemold;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FSlimeMold}: die Knoten im Feld.
 *
 * <p>Mehr braucht die Simulation nicht &mdash; das Netz dazwischen entsteht
 * von allein und wird von der Komponente aus der Pheromonspur zurückgelesen.</p>
 *
 * @author com.dan
 */
public interface FSlimeMoldModel {

    /** Anzahl der Knoten. */
    int getNodeCount();

    /** Knoten an einem Index. */
    FSlimeNode getNode(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
