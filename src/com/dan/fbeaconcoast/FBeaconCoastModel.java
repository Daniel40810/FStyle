package com.dan.fbeaconcoast;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag f&uuml;r {@link FBeaconCoast}. Die Komponente rendert ausschlie&szlig;lich
 * aus dem Model und zeichnet neu, sobald ein {@code PropertyChangeEvent} mit
 * dem Namen {@link #PROP_DATA} eintrifft.
 *
 * @author com.dan
 */
public interface FBeaconCoastModel {

    /** Property-Name, unter dem Daten&auml;nderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Leuchtfeuer. */
    int getBeaconCount();

    /**
     * Feuer an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ung&uuml;ltigem Index
     */
    FBeacon getBeacon(int index);

    /**
     * Gr&ouml;&szlig;ter Durchsatz im Datensatz.
     *
     * <p>Bezugsgr&ouml;&szlig;e f&uuml;r die Strahlreichweite. Ohne gemeinsamen Bezug w&auml;re
     * jeder Strahl f&uuml;r sich skaliert und der Vergleich zwischen zwei Feuern
     * bedeutungslos &mdash; genau der Vergleich ist aber der Zweck einer
     * K&uuml;stenansicht.</p>
     */
    double getMaxThroughput();

    /** Einheit des Durchsatzes f&uuml;r Tooltips, z.&nbsp;B. {@code "Vorg./h"}; darf {@code null} sein. */
    String getThroughputUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
