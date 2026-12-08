package com.dan.fdatachessboard;

import java.util.EventListener;

/**
 * Benachrichtigungen des {@link FDataChessboard} über Hover, Auswahl und abgeschlossene
 * Renderdurchläufe.
 *
 * @author com.dan
 */
public interface FDataChessboardListener extends EventListener {

    /**
     * Die unter dem Mauszeiger liegende Figur hat gewechselt.
     *
     * @param cell die Figur unter dem Zeiger, oder {@code null} beim Verlassen
     * @param row Zeilenindex, oder {@code -1}
     * @param column Spaltenindex, oder {@code -1}
     */
    void cellHovered(FChessboardCell cell, int row, int column);

    /**
     * Eine Figur wurde angeklickt. Ein Klick ins Leere meldet {@code null} / {@code -1}.
     */
    void cellSelected(FChessboardCell cell, int row, int column);

    /**
     * Ein Renderdurchlauf ist fertig — nützlich für Performance-Anzeigen.
     *
     * @param triangleCount rasterisierte Dreiecke inklusive Brett
     * @param renderMillis Dauer des Durchlaufs
     */
    void boardRendered(int triangleCount, long renderMillis);
}
