package com.dan.fbuoyfield;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FBuoyField}: Renderdurchläufe, Auswahl und
 * Hover-Wechsel.
 *
 * @author com.dan
 */
public interface FBuoyFieldListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen 3D-Renderdurchlauf.
     *
     * @param triangleCount gerasterte Dreiecke (Wasser plus alle Bojen)
     * @param renderMillis  Dauer des Durchlaufs
     */
    void fieldRendered(int triangleCount, long renderMillis);

    /**
     * Eine Boje wurde angeklickt.
     *
     * @param index Index im Model
     * @param buoy  angeklickte Boje
     */
    void buoySelected(int index, FBuoy buoy);

    /**
     * Die Boje unter dem Mauszeiger hat gewechselt.
     *
     * @param index Index im Model oder -1, wenn keine Boje mehr unter der Maus liegt
     * @param buoy  Boje oder {@code null}
     */
    void buoyHovered(int index, FBuoy buoy);

    /** Ein Klick aufs Wasser hat die Wahl aufgehoben (siehe {@link FBuoyField#getSelectedIndex()}). */
    default void selectionCleared() { }
}
