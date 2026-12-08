package com.dan.fphongscatter3d;

import java.util.EventListener;

/**
 * Hört auf Hover- und Auswahl-Ereignisse des {@link FPhongScatter3D}.
 *
 * @author com.dan
 */
public interface FScatterSelectionListener extends EventListener {

    /**
     * Die Maus steht über einem Punkt — oder über keinem mehr.
     *
     * @param index Index im Model, oder {@code -1} wenn die Maus keinen Punkt mehr berührt
     * @param point der Punkt, oder {@code null} bei {@code index == -1}
     */
    void pointHovered(int index, FScatterPoint point);

    /**
     * Ein Punkt wurde angeklickt — oder die Auswahl wurde durch Klick ins Leere aufgehoben.
     *
     * @param index Index im Model, oder {@code -1} bei aufgehobener Auswahl
     * @param point der Punkt, oder {@code null} bei {@code index == -1}
     */
    void pointSelected(int index, FScatterPoint point);
}
