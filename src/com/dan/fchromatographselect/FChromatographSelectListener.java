package com.dan.fchromatographselect;

/**
 * Ereignisse der {@link FChromatographSelect}.
 *
 * <p>Für Teil-Implementierungen steht {@link Adapter} bereit.</p>
 *
 * @author com.dan
 */
public interface FChromatographSelectListener {

    /** Die Säule wurde geöffnet, die Entwicklung startet. */
    void developmentStarted(FChromatographSelect source);

    /** Die Laufmittelfront hat das obere Ende erreicht. */
    void developmentFinished(FChromatographSelect source);

    /** Die Säule wurde geschlossen (auch bei Abbruch). */
    void analyzerClosed(FChromatographSelect source);

    /**
     * Die Auswahl hat sich geändert.
     *
     * @param index Index oder {@code -1}
     * @param band  Bande oder {@code null}
     */
    void selectionChanged(FChromatographSelect source, int index, FCapillaryBand band);

    /**
     * Eine Bande wird gerade überflogen.
     *
     * @param index Index oder {@code -1}, wenn der Hover endet
     * @param band  Bande oder {@code null}
     */
    void bandHovered(FChromatographSelect source, int index, FCapillaryBand band);

    /** Leere Standard-Implementierung zum selektiven Überschreiben. */
    class Adapter implements FChromatographSelectListener {
        @Override public void developmentStarted(FChromatographSelect source) { }
        @Override public void developmentFinished(FChromatographSelect source) { }
        @Override public void analyzerClosed(FChromatographSelect source) { }
        @Override public void selectionChanged(FChromatographSelect source, int index, FCapillaryBand band) { }
        @Override public void bandHovered(FChromatographSelect source, int index, FCapillaryBand band) { }
    }
}
