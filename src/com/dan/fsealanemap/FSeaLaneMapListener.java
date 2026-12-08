package com.dan.fsealanemap;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FSeaLaneMap}.
 *
 * @author com.dan
 */
public interface FSeaLaneMapListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen Renderdurchlauf.
     *
     * @param triangleCount gerasterte Dreiecke (Wasser, H&auml;fen und alle Schiffe)
     * @param renderMillis  Dauer des Durchlaufs
     */
    void mapRendered(int triangleCount, long renderMillis);

    /**
     * Ein Schiff wurde angeklickt.
     *
     * @param index  Index im Model
     * @param vessel angeklicktes Schiff
     */
    void vesselSelected(int index, FVessel vessel);

    /**
     * Das Schiff unter dem Mauszeiger hat gewechselt.
     *
     * @param index  Index im Model oder -1
     * @param vessel Schiff oder {@code null}
     */
    void vesselHovered(int index, FVessel vessel);

    /**
     * Ein Schiff hat seinen Zielhafen erreicht.
     *
     * <p>Ausgel&ouml;st vom <b>gemeldeten</b> Fortschritt, nicht vom gezeichneten:
     * Eine Ankunft ist ein fachliches Ereignis und darf nicht davon abh&auml;ngen,
     * wie weit die Koppelnavigation gerade vorausgelaufen ist.</p>
     *
     * @param index  Index im Model
     * @param vessel angekommenes Schiff
     * @param port   erreichter Hafen
     */
    void vesselArrived(int index, FVessel vessel, FPort port);
}
