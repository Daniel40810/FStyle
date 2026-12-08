package com.dan.fnixiecounter;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FNixieCounter}: aktueller Zählerstand, sichtbare
 * Stellenzahl und ob führende Nullen als leuchtende {@code 0}-Ziffern oder als
 * unbeleuchtete (leere) Röhren dargestellt werden.
 *
 * <p>Die Komponente rendert ausschließlich aus diesem Model. Wertänderungen
 * lösen die Ziffern-Morph-Animation auf den betroffenen Röhren aus; ein
 * externer Produzent (z.&nbsp;B. ein {@code SwingWorker}, der einen KPI-Wert
 * pollt) kann daher unabhängig von der UI-Komponente auf {@link #setValue(long)}
 * schreiben.</p>
 *
 * @author com.dan
 */
public interface FNixieCounterModel {

    /** Aktueller Zählerstand (kann negativ sein; die Anzeige zeigt den Betrag). */
    long getValue();

    /** Setzt den Zählerstand. Löst bei Änderung eine Ziffern-Animation aus. */
    void setValue(long value);

    /** Anzahl sichtbarer Röhren/Stellen (1..20). */
    int getDigitCount();

    void setDigitCount(int digitCount);

    /** Ob führende Nullen als leuchtende {@code 0} statt als leere Röhre erscheinen. */
    boolean isLeadingZeros();

    void setLeadingZeros(boolean leadingZeros);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
