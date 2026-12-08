package com.dan.fdataterrain;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FDataTerrain}: eine rechteckige Matrix aus {@code double}-Werten
 * (Zeilen × Spalten), die als 3D-Höhenkarte gerendert wird.
 *
 * <p>Jede Zelle {@code (row, col)} wird zu einem Gitterpunkt der Geländeoberfläche. Die
 * Höhe ergibt sich aus dem normierten Wert zwischen {@link #getValueMin()} und
 * {@link #getValueMax()}, die Farbe aus derselben Normierung über die Palette der
 * Komponente.</p>
 *
 * <p>Nicht vorhandene Werte werden als {@link Double#NaN} zurückgegeben; die Komponente
 * ersetzt sie beim Mesh-Bau durch den Mittelwert der Nachbarn, damit keine Löcher in der
 * Oberfläche entstehen.</p>
 */
public interface FTerrainModel {

    /** Anzahl der Matrixzeilen (Ausdehnung in Z-Richtung). */
    int getRowCount();

    /** Anzahl der Matrixspalten (Ausdehnung in X-Richtung). */
    int getColumnCount();

    /**
     * Wert der Zelle. Implementierungen dürfen {@link Double#NaN} für fehlende Werte liefern.
     *
     * @param row 0 .. {@code getRowCount()-1}
     * @param col 0 .. {@code getColumnCount()-1}
     */
    double getValueAt(int row, int col);

    /** Beschriftung der Zeile für Hover-Tooltip; darf {@code null} sein. */
    String getRowLabel(int row);

    /** Beschriftung der Spalte für Hover-Tooltip; darf {@code null} sein. */
    String getColumnLabel(int col);

    /** Untere Grenze der Wertenormierung (Höhe 0). */
    double getValueMin();

    /** Obere Grenze der Wertenormierung (maximale Höhe). */
    double getValueMax();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
