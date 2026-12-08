package com.dan.faquarium;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag des {@link FDataAquarium}. Die Komponente rendert ausschliesslich aus dem
 * Model — sie haelt selbst keine Punktliste.
 *
 * <p>Aenderungen werden ueber {@link PropertyChangeListener} propagiert; die Komponente
 * verteilt daraufhin neue Startpositionen im Becken und rendert neu. Property-Name fuer
 * strukturelle Aenderungen ist {@code "points"}.</p>
 */
public interface FDataAquariumModel {

    /** Property-Name, der bei jeder strukturellen Aenderung der Punktliste gefeuert wird. */
    String POINTS_PROPERTY = "points";

    int getPointCount();

    FAquariumPoint getPoint(int index);

    /**
     * Unveraenderliche Sicht auf alle Punkte — bequem fuer Renderpasses, die ueber die
     * gesamte Liste iterieren, ohne sie zu veraendern.
     */
    List<FAquariumPoint> getPoints();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
