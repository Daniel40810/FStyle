package com.dan.forbitselect;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag der {@link FOrbitSelect}.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model. Änderungen werden über
 * {@link PropertyChangeListener} gemeldet; verwendete Property-Namen:</p>
 *
 * <ul>
 *   <li>{@code "elements"} &mdash; die Elementliste hat sich geändert</li>
 *   <li>{@code "shells"} &mdash; die Schalendefinition hat sich geändert</li>
 *   <li>{@code "selectedIndex"} &mdash; die Auswahl hat sich geändert</li>
 * </ul>
 *
 * @author com.dan
 */
public interface FOrbitSelectModel {

    /** Anzahl der Auswahlelemente. */
    int getElementCount();

    /** Element an {@code index}; nie {@code null} für gültige Indizes. */
    FOrbitElement getElement(int index);

    /** Anzahl der Schalen; mindestens 1. */
    int getShellCount();

    /** Schale an {@code index}; nie {@code null} für gültige Indizes. */
    FOrbitShell getShell(int index);

    /** Index des gewählten Elements oder {@code -1}. */
    int getSelectedIndex();

    /** Setzt die Auswahl; {@code -1} löscht sie. */
    void setSelectedIndex(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
