package com.dan.fcarouseldial;

/**
 * Ereignisse der {@link FCarouselDial}.
 *
 * <p>Für Teil-Implementierungen steht {@link Adapter} bereit.</p>
 *
 * @author com.dan
 */
public interface FCarouselDialListener {

    /** Das Zifferblatt wurde geöffnet. */
    void dialOpened(FCarouselDial source);

    /** Das Zifferblatt wurde geschlossen (auch bei Abbruch). */
    void dialClosed(FCarouselDial source);

    /**
     * Die Scheibe ist auf einer neuen Position eingerastet &mdash; das passiert
     * beim Drehen laufend, noch <em>ohne</em> endgültige Auswahl.
     *
     * @param index Index der Rastposition
     * @param entry Eintrag an dieser Position
     */
    void detentReached(FCarouselDial source, int index, FDialEntry entry);

    /**
     * Die endgültige Auswahl steht fest.
     *
     * @param index Index oder {@code -1}
     * @param entry Eintrag oder {@code null}
     */
    void selectionChanged(FCarouselDial source, int index, FDialEntry entry);

    /** Leere Standard-Implementierung zum selektiven Überschreiben. */
    class Adapter implements FCarouselDialListener {
        @Override public void dialOpened(FCarouselDial source) { }
        @Override public void dialClosed(FCarouselDial source) { }
        @Override public void detentReached(FCarouselDial source, int index, FDialEntry entry) { }
        @Override public void selectionChanged(FCarouselDial source, int index, FDialEntry entry) { }
    }
}
