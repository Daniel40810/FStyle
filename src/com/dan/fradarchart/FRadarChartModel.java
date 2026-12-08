package com.dan.fradarchart;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Daten-Vertrag des Radar-Diagramms.
 * Die Komponente rendert ausschliesslich aus diesem Model;
 * Aenderungen propagieren ueber PropertyChangeSupport ("data").
 *
 * F-Style / com.dan — Java 8.
 */
public interface FRadarChartModel {

    /** Achsen in Zeichnungsreihenfolge (12-Uhr, im Uhrzeigersinn). */
    List<FRadarDimension> getDimensions();

    /** Alle Serien (sichtbare und unsichtbare). */
    List<FRadarSeries> getSeries();

    int getDimensionCount();

    int getSeriesCount();

    void addSeries(FRadarSeries series);

    /** Entfernt die erste Serie mit diesem Namen (case-insensitiv). */
    void removeSeries(String name);

    /** Ersetzt alle Serien in einem Rutsch (eine Notify). */
    void setSeries(List<FRadarSeries> series);

    /** Manuelles Notify, z. B. nach In-place-Aenderung einer Serie. */
    void fireDataChanged();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
