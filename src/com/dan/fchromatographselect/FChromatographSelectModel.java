package com.dan.fchromatographselect;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag der {@link FChromatographSelect}.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model. Änderungen werden über
 * {@link PropertyChangeListener} gemeldet; verwendete Property-Namen:</p>
 *
 * <ul>
 *   <li>{@code "bands"} &mdash; die Bandenliste hat sich geändert</li>
 *   <li>{@code "lanes"} &mdash; die Spuraufteilung hat sich geändert</li>
 *   <li>{@code "selectedIndex"} &mdash; die Auswahl hat sich geändert</li>
 * </ul>
 *
 * @author com.dan
 */
public interface FChromatographSelectModel {

    /** Anzahl der Banden. */
    int getBandCount();

    /** Bande an {@code index} oder {@code null} bei ungültigem Index. */
    FCapillaryBand getBand(int index);

    /** Anzahl der Spuren; mindestens 1. */
    int getLaneCount();

    /** Spur an {@code index}; nie {@code null} für gültige Indizes. */
    FCapillaryLane getLane(int index);

    /** Index der gewählten Bande oder {@code -1}. */
    int getSelectedIndex();

    /** Setzt die Auswahl; {@code -1} löscht sie. */
    void setSelectedIndex(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
