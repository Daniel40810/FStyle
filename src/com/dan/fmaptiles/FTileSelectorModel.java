package com.dan.fmaptiles;

import java.beans.PropertyChangeListener;
import java.util.Set;

/**
 * Datenmodell für {@link FMapTileSelector}. Hält das sichtbare Kachel-Fenster
 * (Zoom + Ursprungskachel + Grid-Größe), den Cache-Zustand einzelner Kacheln
 * und die aktuelle Auswahl. Die Komponente rendert ausschließlich aus diesem Model.
 * <p>
 * Auswahl und Zustand sind absolut (über {@link FTileCoord}) statt relativ zum
 * sichtbaren Grid geführt — Schwenken (Ändern von originX/originY) verliert damit
 * weder Auswahl noch Cache-Markierungen außerhalb des aktuell sichtbaren Fensters.
 */
public interface FTileSelectorModel {

    int getZoom();
    void setZoom(int zoom);

    /** X-Kachel-Index (Slippy-Map) der linken oberen sichtbaren Kachel. */
    int getOriginX();
    /** Y-Kachel-Index (Slippy-Map) der linken oberen sichtbaren Kachel. */
    int getOriginY();
    void setOrigin(int originX, int originY);

    int getCols();
    int getRows();
    void setGridSize(int cols, int rows);

    /** Zustand der Kachel an absoluter Koordinate (Default: {@link FTileState#NONE}). */
    FTileState getState(FTileCoord coord);
    void setState(FTileCoord coord, FTileState state);

    boolean isSelected(FTileCoord coord);
    void setSelected(FTileCoord coord, boolean selected);
    /** Ersetzt die gesamte Auswahl in einem Zug (eine Notify statt vieler). */
    void setSelection(Set<FTileCoord> coords);
    void clearSelection();
    /** Unveränderliche Sicht auf die aktuell ausgewählten Kacheln. */
    Set<FTileCoord> getSelectedTiles();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
