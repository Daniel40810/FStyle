package com.dan.fspectrumpicker;

/**
 * Ereignisse der {@link FSpectrumPicker}.
 *
 * <p>Für Teil-Implementierungen steht {@link Adapter} bereit.</p>
 *
 * @author com.dan
 */
public interface FSpectrumPickerListener {

    /** Das Analysefeld wurde geöffnet, der Sweep startet. */
    void analyzerOpened(FSpectrumPicker source);

    /** Der Sweep hat den Balken einmal komplett durchlaufen. */
    void sweepFinished(FSpectrumPicker source);

    /** Das Analysefeld wurde geschlossen (auch bei Abbruch). */
    void analyzerClosed(FSpectrumPicker source);

    /**
     * Die Auswahl hat sich geändert.
     *
     * @param index Index oder {@code -1}
     * @param entry Linie oder {@code null}
     */
    void selectionChanged(FSpectrumPicker source, int index, FSpectralEntry entry);

    /**
     * Eine Linie wird gerade überflogen.
     *
     * @param index Index oder {@code -1}, wenn der Hover endet
     * @param entry Linie oder {@code null}
     */
    void lineHovered(FSpectrumPicker source, int index, FSpectralEntry entry);

    /** Leere Standard-Implementierung zum selektiven Überschreiben. */
    class Adapter implements FSpectrumPickerListener {
        @Override public void analyzerOpened(FSpectrumPicker source) { }
        @Override public void sweepFinished(FSpectrumPicker source) { }
        @Override public void analyzerClosed(FSpectrumPicker source) { }
        @Override public void selectionChanged(FSpectrumPicker source, int index, FSpectralEntry entry) { }
        @Override public void lineHovered(FSpectrumPicker source, int index, FSpectralEntry entry) { }
    }
}
