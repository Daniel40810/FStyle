package com.dan.fdatacrystal;

import java.util.EventListener;

/**
 * Beobachtet Interaktionen und Renderdurchläufe von {@link FDataCrystal}.
 */
public interface FDataCrystalListener extends EventListener {

    /**
     * Der unter dem Mauszeiger liegende Kristall hat gewechselt.
     *
     * @param index  Index des jetzt gehoverten Kristalls oder {@code -1}, wenn keiner
     * @param datum  zugehöriger Datenpunkt oder {@code null}
     */
    void crystalHovered(int index, FCrystalDatum datum);

    /**
     * Ein Renderdurchlauf ist fertig.
     *
     * @param triangleCount gezeichnete Dreiecke (inkl. Boden)
     * @param renderMillis  Dauer des Durchlaufs in Millisekunden
     */
    void rendered(int triangleCount, long renderMillis);
}
