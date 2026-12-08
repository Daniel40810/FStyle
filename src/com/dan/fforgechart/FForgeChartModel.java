package com.dan.fforgechart;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FForgeChart}. Die Komponente rendert ausschließlich aus dem
 * Model und lauscht über {@link PropertyChangeListener} auf Änderungen.
 *
 * <p>Die Standard-Implementierung ist {@link DefaultFForgeChartModel}.</p>
 *
 * @author com.dan
 */
public interface FForgeChartModel {

    /** Anzahl der Barren. */
    int getBarCount();

    /** Barren an Position {@code index} (0-basiert). */
    FForgeBar getBar(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
