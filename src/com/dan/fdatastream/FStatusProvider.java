package com.dan.fdatastream;

import java.awt.Color;

/**
 * Bestimmt die Farbe des Statuspunkts links in jeder Kapsel — die Farbe, die
 * auch der rotierende Orbit-Ring der selektierten Zeile aufnimmt.
 *
 * <p>Standardverhalten in {@link FDataStream}, wenn kein Provider gesetzt ist:
 * erste {@link FLaneType#BADGE}-Lane gewinnt; sonst wird zwischen Akzent- und
 * Primärfarbe nach dem Füllstand der ersten {@link FLaneType#LIQUID_BAR}-Lane
 * geblendet; sonst Primärfarbe.</p>
 *
 * @author com.dan
 */
public interface FStatusProvider {

    /**
     * @param model    das Datenmodell
     * @param rowModel Zeilenindex im Model
     * @return Statusfarbe, oder {@code null} für das Standardverhalten
     */
    Color getStatusColor(FDataStreamModel model, int rowModel);
}
