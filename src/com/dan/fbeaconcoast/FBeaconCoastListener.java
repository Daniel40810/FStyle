package com.dan.fbeaconcoast;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FBeaconCoast}.
 *
 * @author com.dan
 */
public interface FBeaconCoastListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen Renderdurchlauf.
     *
     * @param triangleCount gerasterte Dreiecke (Wasser, K&uuml;ste und alle T&uuml;rme)
     * @param renderMillis  Dauer des Durchlaufs
     */
    void coastRendered(int triangleCount, long renderMillis);

    /**
     * Ein Feuer wurde angeklickt.
     *
     * @param index  Index im Model
     * @param beacon angeklicktes Feuer
     */
    void beaconSelected(int index, FBeacon beacon);

    /**
     * Das Feuer unter dem Mauszeiger hat gewechselt.
     *
     * @param index Index im Model oder -1
     * @param beacon Feuer oder {@code null}
     */
    void beaconHovered(int index, FBeacon beacon);

    /**
     * Der Strahl eines Feuers streicht gerade &uuml;ber den Betrachter.
     *
     * <p>Der Moment, in dem ein Leuchtturm einen anblitzt, ist der einzige, in
     * dem er unmissverst&auml;ndlich <i>einen selbst</i> meint. Wer daran eine
     * Aktualisierung, einen Ton oder ein Aufblitzen in einer Liste koppeln will,
     * h&ouml;rt hier zu &mdash; die Kennzahl des Feuers steckt dabei in der Frequenz,
     * mit der dieses Ereignis eintrifft.</p>
     *
     * @param index  Index im Model
     * @param beacon das Feuer, dessen Strahl gerade vorbeizieht
     */
    void beamSweptViewer(int index, FBeacon beacon);
}
