package com.dan.fbuoyfield;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FBuoyField}. Die Komponente rendert ausschließlich
 * aus dem Model und zeichnet neu, sobald ein {@code PropertyChangeEvent} mit
 * dem Namen {@link #PROP_DATA} eintrifft.
 *
 * @author com.dan
 */
public interface FBuoyFieldModel {

    /** Property-Name, unter dem Datenänderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Bojen im Feld. */
    int getBuoyCount();

    /**
     * Boje an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    FBuoy getBuoy(int index);

    /** Kleinster Wert im Datensatz — bildet den geringsten Tiefgang ab. */
    double getMinValue();

    /** Größter Wert im Datensatz — bildet den tiefsten Tiefgang ab. */
    double getMaxValue();

    /** Einheit für Tooltips, z. B. {@code "t"} oder {@code "%"}; darf {@code null} sein. */
    String getValueUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
