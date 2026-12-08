package com.dan.fconstellationtree;

/**
 * Ereignisse des {@link FConstellationTree}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FConstellationTreeListener {

    /** Ein Stern wurde ausgewählt; {@code node} kann {@code null} sein. */
    void starSelected(FConstellationTree tree, FStarNode node);

    /** Ein Stern wurde aufgeklappt &mdash; die Kinder fliegen gerade heraus. */
    void starExpanded(FConstellationTree tree, FStarNode node);

    /** Ein Stern wurde zugeklappt &mdash; die Kinder fallen gerade zurück. */
    void starCollapsed(FConstellationTree tree, FStarNode node);

    /** Die Kamera hat sich geändert (Schwenken oder Zoomen). */
    void cameraChanged(FConstellationTree tree, double camX, double camY, double zoom);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FConstellationTreeListener {
        @Override public void starSelected(FConstellationTree t, FStarNode n) { }
        @Override public void starExpanded(FConstellationTree t, FStarNode n) { }
        @Override public void starCollapsed(FConstellationTree t, FStarNode n) { }
        @Override public void cameraChanged(FConstellationTree t, double x, double y, double z) { }
    }
}
