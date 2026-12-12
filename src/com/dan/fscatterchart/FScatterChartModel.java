package com.dan.fscatterchart;

import java.awt.Color;
import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FScatterChart}: Reihen aus Punkten mit je einer
 * x- und einer y-Zahl.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model und zeichnet neu,
 * sobald ein {@code PropertyChangeEvent} mit dem Namen {@link #PROP_DATA}
 * eintrifft. Die Standard-Implementierung ist {@link DefaultFScatterChartModel}.</p>
 *
 * @author com.dan
 */
public interface FScatterChartModel {

    /** Name des Ereignisses, das jede Änderung der Daten meldet. */
    String PROP_DATA = "data";

    int getSeriesCount();

    String getSeriesName(int series);

    /** Farbe der Reihe; {@code null}: Die Komponente nimmt eine aus dem Thema. */
    Color getSeriesColor(int series);

    int getPointCount(int series);

    double getX(int series, int index);

    double getY(int series, int index);

    /** Beschriftung eines Punkts für den Tooltip; darf {@code null} sein. */
    String getLabel(int series, int index);

    /** Titel der x-Achse; leer oder {@code null}: ohne. */
    String getXTitle();

    /** Titel der y-Achse; leer oder {@code null}: ohne. */
    String getYTitle();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
