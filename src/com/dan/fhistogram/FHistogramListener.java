package com.dan.fhistogram;

/**
 * Hört auf Maus und Klicks in einem {@link FHistogram}.
 *
 * <p>{@link #binSelected} meldet nur Klicks des Benutzers, nicht
 * {@link FHistogram#setSelectedBin(int)}: So lassen sich Diagramm und Tabelle
 * koppeln, ohne dass sie sich gegenseitig aufschaukeln.</p>
 *
 * @author com.dan
 */
public interface FHistogramListener {

    /** Die Maus steht über einer Klasse; -1, wenn über keiner mehr. */
    void binHovered(FHistogram source, int bin);

    /** Der Benutzer hat eine Klasse gewählt; -1, wenn der Klick ins Leere ging. */
    void binSelected(FHistogram source, int bin);
}
