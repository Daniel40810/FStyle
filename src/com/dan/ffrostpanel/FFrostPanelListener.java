package com.dan.ffrostpanel;

/**
 * Ereignisse des {@link FFrostPanel}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FFrostPanelListener {

    /** Der Zustand hat gewechselt. */
    void stateChanged(FFrostPanel panel, FFrostState from, FFrostState to);

    /** Die Scheibe ist vollständig zugefroren, der Inhalt ist gesperrt. */
    void frozen(FFrostPanel panel);

    /** Das Eis ist restlos abgetaut, der Inhalt ist wieder bedienbar. */
    void cleared(FFrostPanel panel);

    /**
     * Auf die vereiste Scheibe wurde geklickt.
     *
     * @param x x der Klickstelle
     * @param y y der Klickstelle
     */
    void iceClicked(FFrostPanel panel, int x, int y);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FFrostPanelListener {
        @Override public void stateChanged(FFrostPanel p, FFrostState f, FFrostState t) { }
        @Override public void frozen(FFrostPanel p) { }
        @Override public void cleared(FFrostPanel p) { }
        @Override public void iceClicked(FFrostPanel p, int x, int y) { }
    }
}
