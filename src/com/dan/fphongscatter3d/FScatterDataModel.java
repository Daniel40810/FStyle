package com.dan.fphongscatter3d;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FPhongScatter3D}. Die Komponente rendert ausschließlich aus dem Model
 * und zeichnet neu, sobald ein {@link PropertyChangeListener} über die Property
 * {@value #PROPERTY_DATA} benachrichtigt wird.
 *
 * @author com.dan
 */
public interface FScatterDataModel {

    /** Property-Name, den Implementierungen bei jeder Datenänderung feuern müssen. */
    String PROPERTY_DATA = "data";

    /** Anzahl der Datenpunkte. */
    int getPointCount();

    /**
     * Punkt an Position {@code index}.
     *
     * @param index 0 &le; index &lt; {@link #getPointCount()}
     */
    FScatterPoint getPoint(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
