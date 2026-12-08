package com.dan.fharborbasin;

/**
 * Ereignisse von {@link FHarborBasin}. Alle Methoden werden auf dem EDT gerufen.
 * {@code null} als Schiff bedeutet "keine Auswahl" bzw. "Hover verlassen".
 */
public interface FHarborBasinListener {

    /** Maus liegt über einem Schiff (oder {@code null}, wenn der Hover endet). */
    void shipHovered(FShip ship);

    /** Schiff wurde angeklickt (oder {@code null} bei Klick ins Wasser = Auswahl aufheben). */
    void shipSelected(FShip ship);

    /** Schiff hat seinen Liegeplatz erreicht (Zustandswechsel nach {@link FShipState#BERTHED}). */
    void shipArrived(FShip ship, FBerth berth);

    /** Schiff hat das Becken verlassen (Zustandswechsel nach {@link FShipState#QUEUED}). */
    void shipDeparted(FShip ship);
}
