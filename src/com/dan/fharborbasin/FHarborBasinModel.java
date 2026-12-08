package com.dan.fharborbasin;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FHarborBasin}. Die Komponente rendert ausschließlich aus dem Model
 * und hält selbst keine Fachdaten.
 *
 * <p>{@link #tick(float)} erlaubt es einem Model, eine eigene Zustandsmaschine mitzuführen
 * (Ein-/Ausfahrt, Umschlagdauer). Models ohne Simulation implementieren die Methode leer.</p>
 */
public interface FHarborBasinModel {

    /** Anzahl Schiffe (auch nicht sichtbare im Zustand {@link FShipState#QUEUED}). */
    int getShipCount();

    /** Schiff an Position {@code index}, 0-basiert. */
    FShip getShip(int index);

    /** Anzahl Liegeplätze. */
    int getBerthCount();

    /** Liegeplatz an Position {@code index}, 0-basiert. */
    FBerth getBerth(int index);

    /** Liegeplatz zu einer Id, oder {@code null}. */
    FBerth getBerthById(String berthId);

    /**
     * Schreibt die Simulation um {@code dtSeconds} fort. Wird von {@link FHarborBasin} auf dem
     * EDT gerufen, solange {@code animated} und {@code simulationEnabled} gesetzt sind.
     * Implementierungen ohne Eigenbewegung lassen die Methode leer.
     */
    void tick(float dtSeconds);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
