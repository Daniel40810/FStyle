package com.dan.fspectrometer;

/**
 * Ereignisse des {@link FSpectrometer}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FSpectrometerListener {

    /** Der Scan beginnt, das Band wird von links nach rechts belichtet. */
    void scanStarted(FSpectrometer spectrometer);

    /** Der Scan ist durchgelaufen, alle Linien stehen. */
    void scanFinished(FSpectrometer spectrometer);

    /**
     * Eine Linie wurde angeklickt.
     *
     * @param index Linienindex, {@code -1} bei aufgehobener Auswahl
     * @param line  gewählte Linie oder {@code null}
     */
    void lineSelected(FSpectrometer spectrometer, int index, FSpectralLine line);

    /**
     * Der Messcursor wurde bewegt.
     *
     * @param nm Wellenlänge unter dem Cursor in Nanometern
     */
    void cursorMoved(FSpectrometer spectrometer, double nm);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FSpectrometerListener {
        @Override public void scanStarted(FSpectrometer s) { }
        @Override public void scanFinished(FSpectrometer s) { }
        @Override public void lineSelected(FSpectrometer s, int i, FSpectralLine l) { }
        @Override public void cursorMoved(FSpectrometer s, double nm) { }
    }
}
