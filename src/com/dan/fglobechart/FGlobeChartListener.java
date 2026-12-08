package com.dan.fglobechart;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FGlobeChart}: Renderdurchläufe, Pin-Auswahl
 * und Hover-Wechsel.
 *
 * @author com.dan
 */
public interface FGlobeChartListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen 3D-Renderdurchlauf.
     *
     * @param triangleCount Dreiecke der Kugel
     * @param renderMillis  Dauer des Durchlaufs
     */
    void globeRendered(int triangleCount, long renderMillis);

    /**
     * Ein Pin wurde angeklickt.
     *
     * @param index Index im Model
     * @param point angeklickter Datenpunkt
     */
    void pointSelected(int index, FGlobePoint point);

    /**
     * Der unter dem Mauszeiger liegende Pin hat gewechselt.
     *
     * @param index Index im Model oder -1, wenn kein Pin mehr unter der Maus liegt
     * @param point Datenpunkt oder {@code null}
     */
    void pointHovered(int index, FGlobePoint point);
}
