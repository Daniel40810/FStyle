package com.dan.fchromatograph;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FChromatograph}: Spuren (Lanes) mit Banden.
 *
 * <p>{@link #getMinimum()} und {@link #getMaximum()} spannen die Skala auf, aus
 * der der {@link FMigrationMode} die Laufweite jeder Bande berechnet. Die
 * Komponente rendert ausschließlich aus dem Model und lauscht auf
 * {@link PropertyChangeListener}.</p>
 *
 * @author com.dan
 */
public interface FChromatographModel {

    /** Anzahl der Spuren (Taschen im Kamm). */
    int getLaneCount();

    /** Beschriftung der Spur über dem Gel. */
    String getLaneName(int lane);

    /** Anzahl Banden in einer Spur. */
    int getBandCount(int lane);

    /** Bande einer Spur. */
    FGelBand getBand(int lane, int index);

    /** Unteres Skalenende (z.&nbsp;B. kleinste Masse). */
    double getMinimum();

    /** Oberes Skalenende (z.&nbsp;B. größte Masse). */
    double getMaximum();

    /** Einheit für Leiter und Popup, z.&nbsp;B. {@code "kDa"} oder {@code "bp"}. */
    String getUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
