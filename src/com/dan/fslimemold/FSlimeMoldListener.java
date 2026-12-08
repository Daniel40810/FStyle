package com.dan.fslimemold;

/**
 * Ereignisse des {@link FSlimeMold}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FSlimeMoldListener {

    /** Spur gelöscht, Agenten neu ausgesät. */
    void simulationReset(FSlimeMold mold);

    /**
     * Das aus der Spur zurückgelesene Netz hat sich geändert.
     *
     * @param linkCount     Anzahl erkannter Verbindungen
     * @param totalStrength Summe ihrer Stärken
     */
    void networkChanged(FSlimeMold mold, int linkCount, double totalStrength);

    /**
     * Ein Knoten wurde angeklickt.
     *
     * @param index Knotenindex, {@code -1} bei aufgehobener Auswahl
     * @param node  gewählter Knoten oder {@code null}
     */
    void nodeSelected(FSlimeMold mold, int index, FSlimeNode node);

    /** Ein Knoten wurde mit der Maus verschoben. */
    void nodeMoved(FSlimeMold mold, int index, FSlimeNode node);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FSlimeMoldListener {
        @Override public void simulationReset(FSlimeMold m) { }
        @Override public void networkChanged(FSlimeMold m, int c, double s) { }
        @Override public void nodeSelected(FSlimeMold m, int i, FSlimeNode n) { }
        @Override public void nodeMoved(FSlimeMold m, int i, FSlimeNode n) { }
    }
}
