package com.dan.fheatmapscale;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag der FAnimatedHeatmapScale.
 *
 * Haelt die Farbrampe (geordnete Farbliste, Index 0 = Minimum),
 * den Wertebereich (min/max in Realwerten) und den aktuellen Wert.
 * Die Komponente rendert ausschliesslich aus diesem Model.
 *
 * Aenderungen propagieren ueber PropertyChangeSupport mit den
 * Property-Namen "value", "range" und "colors".
 */
public interface FHeatmapScaleModel {

    /** Geordnete Farbrampe, Index 0 = Minimum. Nie leer, nie null. */
    List<Color> getColors();

    /** Unteres Ende des Wertebereichs (Realwert, z. B. -5.0 Grad). */
    double getMinimum();

    /** Oberes Ende des Wertebereichs (Realwert, z. B. 40.0 Grad). */
    double getMaximum();

    /** Aktueller Wert, immer innerhalb [min .. max]. */
    double getValue();

    /** Setzt den aktuellen Wert; Implementierungen klemmen auf [min .. max]. */
    void setValue(double value);

    /** Normierter Wert 0..1 relativ zum Bereich. */
    double getNormalizedValue();

    /** Farbe an normierter Position t (0..1), diskret aus der Rampe. */
    Color colorAt(double t);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
