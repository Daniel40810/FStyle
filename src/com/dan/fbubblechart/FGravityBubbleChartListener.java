package com.dan.fbubblechart;

import java.util.EventListener;

/** Hört auf Klicks in ein {@link FGravityBubbleChart}. */
public interface FGravityBubbleChartListener extends EventListener {

    /**
     * Eine Blase wurde angeklickt.
     *
     * @param index Index des Eintrags im Model oder -1 nach einem Klick ins Leere
     */
    void bubbleSelected(FGravityBubbleChart source, int index);
}
