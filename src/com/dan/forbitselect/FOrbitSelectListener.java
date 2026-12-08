package com.dan.forbitselect;

/**
 * Ereignisse der {@link FOrbitSelect}.
 *
 * <p>Für Teil-Implementierungen steht {@link Adapter} bereit.</p>
 *
 * @author com.dan
 */
public interface FOrbitSelectListener {

    /** Die Orbitalansicht wurde geöffnet. */
    void orbitOpened(FOrbitSelect source);

    /** Die Orbitalansicht wurde geschlossen (auch bei Abbruch). */
    void orbitClosed(FOrbitSelect source);

    /**
     * Die Auswahl hat sich geändert.
     *
     * @param index   neuer Index oder {@code -1}
     * @param element neues Element oder {@code null}
     */
    void selectionChanged(FOrbitSelect source, int index, FOrbitElement element);

    /**
     * Ein Element wird gerade überflogen.
     *
     * @param index   Index oder {@code -1}, wenn der Hover endet
     * @param element Element oder {@code null}
     */
    void elementHovered(FOrbitSelect source, int index, FOrbitElement element);

    /** Leere Standard-Implementierung zum selektiven Überschreiben. */
    class Adapter implements FOrbitSelectListener {
        @Override public void orbitOpened(FOrbitSelect source) { }
        @Override public void orbitClosed(FOrbitSelect source) { }
        @Override public void selectionChanged(FOrbitSelect source, int index, FOrbitElement element) { }
        @Override public void elementHovered(FOrbitSelect source, int index, FOrbitElement element) { }
    }
}
