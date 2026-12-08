package com.dan.ficebergchart;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FIcebergChart}: Renderdurchl&auml;ufe, Auswahl,
 * Hover-Wechsel und das Durchsto&szlig;en der Wasserlinie.
 *
 * @author com.dan
 */
public interface FIcebergChartListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen Renderdurchlauf.
     *
     * @param triangleCount gerasterte Dreiecke (Wasser plus alle K&ouml;rper)
     * @param renderMillis  Dauer des Durchlaufs
     */
    void chartRendered(int triangleCount, long renderMillis);

    /**
     * Ein Eisberg wurde angeklickt.
     *
     * @param index  Index im Model
     * @param berg   angeklickter Eisberg
     */
    void icebergSelected(int index, FIceberg berg);

    /**
     * Der Eisberg unter dem Mauszeiger hat gewechselt.
     *
     * @param index Index im Model oder -1, wenn keiner mehr unter der Maus liegt
     * @param berg  Eisberg oder {@code null}
     */
    void icebergHovered(int index, FIceberg berg);

    /**
     * Die Kamera hat die Wasserlinie durchsto&szlig;en.
     *
     * <p>Der Wechsel zwischen &Uuml;ber- und Unterwassersicht ist der zentrale
     * Bedienvorgang dieser Komponente &mdash; wer eine Legende, eine Beschriftung
     * oder eine Kennzahl daran koppeln will, h&ouml;rt hier zu.</p>
     *
     * @param underwater {@code true}, wenn die Kamera jetzt unter Wasser steht
     */
    void waterlineCrossed(boolean underwater);
}
