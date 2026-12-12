package com.dan.fdataterrain;

import java.util.EventListener;

/**
 * Ereignisse von {@link FDataTerrain}. Alle Methoden werden auf dem EDT gerufen.
 */
public interface FDataTerrainListener extends EventListener {

    /**
     * Die unter dem Mauszeiger liegende Zelle hat gewechselt.
     *
     * @param row   Zeilenindex oder {@code -1}, wenn der Zeiger das Gelände verlassen hat
     * @param col   Spaltenindex oder {@code -1}
     * @param value Rohwert der Zelle oder {@link Double#NaN}
     */
    void cellHovered(int row, int col, double value);

    /**
     * Eine Zelle wurde angeklickt.
     *
     * @param row   Zeilenindex
     * @param col   Spaltenindex
     * @param value Rohwert der Zelle
     */
    void cellClicked(int row, int col, double value);

    /**
     * Ein Renderdurchlauf ist fertig — nützlich für Statusleisten und Performance-Tuning.
     *
     * @param triangleCount gezeichnete Dreiecke
     * @param renderMillis  Dauer des Durchlaufs
     */
    void terrainRendered(int triangleCount, long renderMillis);

    /**
     * Ein Klick neben das Gelände hat die Auswahl aufgehoben. Vorgabe: nichts
     * tun, damit bestehende Zuhörer unverändert bleiben.
     */
    default void selectionCleared() { }
}
