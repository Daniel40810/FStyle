package com.dan.fdatacrystal;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FDataCrystal}. Die Komponente rendert ausschließlich aus dem Model
 * und lauscht über {@link PropertyChangeListener} auf Änderungen, um Kristalle animiert
 * wachsen/schrumpfen zu lassen.
 *
 * <p>F-Präfix bewusst gesetzt (Konvention + keine JDK-Kollision). Standard-Implementierung:
 * {@link DefaultFDataCrystalModel}.</p>
 */
public interface FDataCrystalModel {

    /** Anzahl der Kristalle (Datenpunkte). */
    int getCrystalCount();

    /** Datenpunkt an Position {@code index}. */
    FCrystalDatum getCrystal(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
