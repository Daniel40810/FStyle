package com.dan.fdatamicroscope;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag fuer {@link FDataMicroscope}. Die Komponente rendert
 * ausschliesslich aus dem Model und zeichnet neu, sobald ein
 * {@code PropertyChangeEvent} mit dem Namen {@link #PROP_DATA} eintrifft.
 *
 * <p>Neu hinzugekommene Zellen erkennt die Komponente ueber Objektidentitaet
 * und startet fuer sie die Zellteilungs-Animation — Implementierungen muessen
 * dafuer nichts weiter tun, als bestehende {@link FCell}-Instanzen zwischen
 * zwei Ereignissen beizubehalten.</p>
 *
 * @author com.dan
 */
public interface FDataMicroscopeModel {

    /** Property-Name, unter dem Datenaenderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Zellen in der Schale. */
    int getCellCount();

    /**
     * Zelle an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ungueltigem Index
     */
    FCell getCell(int index);

    /** Kleinster Messwert im Datensatz (fuer die Groessenrampe). */
    double getMinValue();

    /** Groesster Messwert im Datensatz (fuer die Groessenrampe). */
    double getMaxValue();

    /** Einheit fuer Tooltips, z. B. {@code "µg/ml"}; darf {@code null} sein. */
    String getValueUnit();

    /** Anzahl bekannter Kategorien (bestimmt die Farbzuordnung). */
    int getCategoryCount();

    /**
     * Kategoriename an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ungueltigem Index
     */
    String getCategory(int index);

    /**
     * Position einer Kategorie in der Kategorieliste — daraus leitet die
     * Komponente den Palettenindex ab.
     *
     * @return Index oder {@code -1}, wenn unbekannt
     */
    int indexOfCategory(String category);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
