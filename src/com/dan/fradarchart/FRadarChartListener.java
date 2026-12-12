package com.dan.fradarchart;

import java.util.EventListener;

/** Hoert auf Klicks in ein {@link FRadarChart}. */
public interface FRadarChartListener extends EventListener {

    /**
     * Eine Achse wurde angeklickt.
     *
     * @param dimension Index der Achse oder -1 nach einem Klick ausserhalb des Netzes
     */
    void dimensionSelected(FRadarChart source, int dimension);
}
