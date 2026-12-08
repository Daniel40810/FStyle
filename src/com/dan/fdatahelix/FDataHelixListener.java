package com.dan.fdatahelix;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FDataHelix}: Renderdurchläufe, Marker-Auswahl,
 * Hover-Wechsel und Scrollbewegungen entlang der Helix-Achse.
 *
 * @author com.dan
 */
public interface FDataHelixListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen 3D-Renderdurchlauf.
     *
     * @param triangleCount gerenderte Dreiecke (Marker, Sprossen, Rückwand)
     * @param renderMillis  Dauer des Durchlaufs
     */
    void helixRendered(int triangleCount, long renderMillis);

    /**
     * Ein Marker wurde angeklickt.
     *
     * @param index  Index im Model
     * @param pair   angeklicktes Paar
     * @param strand welcher der beiden Stränge getroffen wurde
     */
    void pairSelected(int index, FHelixPair pair, FHelixStrand strand);

    /**
     * Der Marker unter dem Mauszeiger hat gewechselt.
     *
     * @param index  Index im Model oder -1, wenn kein Marker mehr unter der Maus liegt
     * @param pair   Paar oder {@code null}
     * @param strand getroffener Strang oder {@code null}
     */
    void pairHovered(int index, FHelixPair pair, FHelixStrand strand);

    /**
     * Die Scrollposition entlang der Helix-Achse hat sich geändert.
     *
     * @param scrollPosition Index-Position in der Bildmitte (gebrochen, 0..pairCount-1)
     */
    void scrollChanged(double scrollPosition);
}
