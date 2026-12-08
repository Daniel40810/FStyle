package com.dan.fspectrometer;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FSpectrometer}: die Linien einer Lichtquelle.
 *
 * <p>{@link #getMinimum()} und {@link #getMaximum()} werden nur gebraucht, wenn
 * die Werte über ein {@link FValueMapping} erst auf Wellenlängen abgebildet
 * werden. Im physikalischen Normalfall bleiben sie ungenutzt.</p>
 *
 * @author com.dan
 */
public interface FSpectrometerModel {

    /** Anzahl der Linien. */
    int getLineCount();

    /** Linie an einem Index. */
    FSpectralLine getLine(int index);

    /** Name der Lichtquelle für Statuszeile und Popup, z.&nbsp;B. {@code "Neon"}. */
    String getSourceName();

    /** Unteres Skalenende der Rohwerte (nur für abbildende Modi). */
    double getMinimum();

    /** Oberes Skalenende der Rohwerte (nur für abbildende Modi). */
    double getMaximum();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
