package com.dan.fdatachessboard;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FDataChessboard}. Die Komponente rendert ausschließlich aus dem
 * Model und zeichnet neu, sobald ein {@code PropertyChangeEvent} mit dem Namen
 * {@link #PROP_DATA} eintrifft.
 *
 * <p>Das Model ist bewusst dünn besetzt gedacht: {@link #getCell(int, int)} darf
 * {@code null} liefern — leere Felder bleiben unbestückt und zeigen nur die Brettkachel.</p>
 *
 * @author com.dan
 */
public interface FDataChessboardModel {

    /** Property-Name, unter dem Datenänderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Zeilen (erste Matrixdimension), &gt;= 0. */
    int getRowCount();

    /** Anzahl der Spalten (zweite Matrixdimension), &gt;= 0. */
    int getColumnCount();

    /** Beschriftung der Zeile; darf {@code null} sein. */
    String getRowLabel(int row);

    /** Beschriftung der Spalte; darf {@code null} sein. */
    String getColumnLabel(int column);

    /**
     * Datenpunkt auf dem Feld, oder {@code null} für ein leeres Feld.
     *
     * @throws IndexOutOfBoundsException bei ungültigen Indizes
     */
    FChessboardCell getCell(int row, int column);

    /** Kleinster Wert im Datensatz (für Höhen- und Farbrampe). */
    double getMinValue();

    /** Größter Wert im Datensatz (für Höhen- und Farbrampe). */
    double getMaxValue();

    /** Einheit für Tooltips, z. B. {@code "%"} oder {@code "r"}; darf {@code null} sein. */
    String getValueUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
