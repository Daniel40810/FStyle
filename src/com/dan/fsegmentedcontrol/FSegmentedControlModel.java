package com.dan.fsegmentedcontrol;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag fuer {@link FSegmentedControl}. Genau ein Segment ist immer
 * ausgewaehlt, sobald Items vorhanden sind — kein "deselectable" State (siehe
 * Design-Entscheidung in der Komponenten-Doku).
 *
 * <p>Property-Namen fuer {@code PropertyChangeListener}: {@code "selectedIndex"},
 * {@code "items"}.</p>
 */
public interface FSegmentedControlModel {

    /** @return Index des ausgewaehlten Segments, oder {@code -1} wenn keine Items vorhanden sind */
    int getSelectedIndex();

    /**
     * Setzt den ausgewaehlten Index.
     *
     * @throws IllegalArgumentException wenn der Index ausserhalb von [0, size-1] liegt
     *         (bzw. ungleich -1, solange keine Items vorhanden sind)
     */
    void setSelectedIndex(int index);

    /** @return unveraenderliche Sicht auf die aktuellen Segmente */
    List<FSegmentedControlItem> getItems();

    /** Ersetzt alle Segmente. Waehlt Index 0, falls die Liste nicht leer ist, sonst -1. */
    void setItems(List<FSegmentedControlItem> items);

    /** @return das aktuell ausgewaehlte Item, oder {@code null} wenn keine Items vorhanden sind */
    FSegmentedControlItem getSelectedItem();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
