package com.dan.fcarouseldial;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag der {@link FCarouselDial}.
 *
 * <p>Die Komponente rendert ausschließlich aus dem Model. Änderungen werden über
 * {@link PropertyChangeListener} gemeldet; verwendete Property-Namen:</p>
 *
 * <ul>
 *   <li>{@code "entries"} &mdash; die Positionsliste hat sich geändert</li>
 *   <li>{@code "selectedIndex"} &mdash; die Auswahl hat sich geändert</li>
 * </ul>
 *
 * @author com.dan
 */
public interface FCarouselDialModel {

    /** Anzahl der Rastpositionen. */
    int getEntryCount();

    /** Position an {@code index} oder {@code null} bei ungültigem Index. */
    FDialEntry getEntry(int index);

    /** Index der gewählten Position oder {@code -1}. */
    int getSelectedIndex();

    /** Setzt die Auswahl; {@code -1} löscht sie. */
    void setSelectedIndex(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
