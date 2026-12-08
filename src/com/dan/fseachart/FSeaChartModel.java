package com.dan.fseachart;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FSeaChart3D}. Ein rechteckiges Höhenraster
 * ({@code cols × rows}) plus eine Liste von {@link FSeaMarker Datenpunkten}.
 * <p>
 * Höhenwerte sind in <b>Weltmetern relativ zum Meeresspiegel</b> zu verstehen:
 * positive Werte = Land über Wasser, negative Werte = Meeresboden unter Wasser,
 * {@code 0} = Wasserlinie. Die Komponente überhöht diese Werte beim Rendern über
 * {@link FSeaChart3D#getVerticalExaggeration()} rein optisch.
 * <p>
 * F-Präfix gegen JDK-Kollision (analog {@code FTableModel}). Die Komponente rendert
 * ausschließlich aus dem Model; Änderungen werden über {@link java.beans.PropertyChangeSupport}
 * propagiert.
 *
 * @author com.dan
 */
public interface FSeaChartModel {

    /** Rasterspalten (Punkte entlang der Ost-West-/X-Achse), &ge; 2. */
    int getCols();

    /** Rasterzeilen (Punkte entlang der Nord-Süd-/Z-Achse), &ge; 2. */
    int getRows();

    /**
     * Höhe/Tiefe an einem Rasterknoten in Metern (positiv = Land, negativ = Meeresboden).
     *
     * @param col Spalte 0..cols-1
     * @param row Zeile 0..rows-1
     */
    float getElevation(int col, int row);

    /** Weltausdehnung entlang X (Ost-West) in Welteinheiten, &gt; 0. Zentriert um den Ursprung. */
    float getWorldWidth();

    /** Weltausdehnung entlang Z (Nord-Süd) in Welteinheiten, &gt; 0. Zentriert um den Ursprung. */
    float getWorldDepth();

    /** Kleinste im Raster vorkommende Höhe (Meter) — für Farbrampen/Tiefendämpfung. */
    float getMinElevation();

    /** Größte im Raster vorkommende Höhe (Meter) — für Farbrampen. */
    float getMaxElevation();

    /** Unveränderliche Sicht auf die gesetzten Datenpunkte. */
    List<FSeaMarker> getMarkers();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
