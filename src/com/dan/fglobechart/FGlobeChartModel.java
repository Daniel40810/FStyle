package com.dan.fglobechart;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FGlobeChart}. Die Komponente rendert ausschließlich
 * aus dem Model und zeichnet neu, sobald ein {@code PropertyChangeEvent} mit
 * dem Namen {@link #PROP_DATA} eintrifft.
 *
 * @author com.dan
 */
public interface FGlobeChartModel {

    /** Property-Name, unter dem Datenänderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Datenpunkte. */
    int getPointCount();

    /**
     * Punkt an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    FGlobePoint getPoint(int index);

    /** Kleinster Wert im Datensatz (für die Farb-/Größenrampe). */
    double getMinValue();

    /** Größter Wert im Datensatz (für die Farb-/Größenrampe). */
    double getMaxValue();

    /** Einheit für Tooltips, z. B. {@code "mm"} oder {@code "°C"}; darf {@code null} sein. */
    String getValueUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
