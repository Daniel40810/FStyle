package com.dan.fforgechart;

import java.util.EventListener;

/**
 * Ereignisse des {@link FForgeChart}.
 *
 * @author com.dan
 */
public interface FForgeChartListener extends EventListener {

    /**
     * Der überfahrene Barren hat gewechselt.
     *
     * @param index Index des Barrens, oder {@code -1} wenn keiner mehr überfahren wird
     * @param bar   der Barren, oder {@code null} bei {@code index == -1}
     */
    void barHovered(int index, FForgeBar bar);

    /** Ein Barren wurde angeklickt. */
    void barClicked(int index, FForgeBar bar);

    /**
     * Ein Renderdurchlauf ist abgeschlossen.
     *
     * @param barCount     Anzahl gerenderter Barren
     * @param renderMillis Dauer des Durchlaufs in Millisekunden
     */
    void rendered(int barCount, long renderMillis);
}
