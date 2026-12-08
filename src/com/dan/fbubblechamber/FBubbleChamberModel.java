package com.dan.fbubblechamber;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FBubbleChamber}.
 *
 * Strukturelle Änderungen (add/remove/update) feuern PropertyChange "items".
 * Wertänderungen an einem einzelnen Item feuern "value".
 */
public interface FBubbleChamberModel {

    /** Alle Datensätze (unveränderliche Schnappschuss-Liste). */
    List<FBubbleItem> getItems();

    /** Anzahl der Datensätze. */
    int getItemCount();

    /** Item nach Index. */
    FBubbleItem getItem(int index);

    /**
     * Maximaler Wert über alle Items (wird für die Radius-Normierung genutzt).
     * Implementierungen können diesen cachen.
     */
    double getMaxValue();

    /**
     * Minimaler Wert über alle Items.
     */
    double getMinValue();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
