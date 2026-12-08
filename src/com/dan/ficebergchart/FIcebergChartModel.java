package com.dan.ficebergchart;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag f&uuml;r {@link FIcebergChart}. Die Komponente rendert ausschlie&szlig;lich
 * aus dem Model und zeichnet neu, sobald ein {@code PropertyChangeEvent} mit
 * dem Namen {@link #PROP_DATA} eintrifft.
 *
 * @author com.dan
 */
public interface FIcebergChartModel {

    /** Property-Name, unter dem Daten&auml;nderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Eisberge. */
    int getIcebergCount();

    /**
     * Eisberg an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ung&uuml;ltigem Index
     */
    FIceberg getIceberg(int index);

    /**
     * Gr&ouml;&szlig;te Gesamtmenge im Datensatz (sichtbar + verborgen).
     *
     * <p>Bezugsgr&ouml;&szlig;e f&uuml;r die K&ouml;rpergr&ouml;&szlig;e: Alle Eisberge werden gegen diesen
     * Wert normiert, damit ihre Gr&ouml;&szlig;en untereinander vergleichbar bleiben. Ohne
     * gemeinsamen Bezug w&auml;re jeder K&ouml;rper f&uuml;r sich skaliert und der Vergleich
     * zwischen zwei Posten unm&ouml;glich.</p>
     */
    double getMaxTotal();

    /** Einheit f&uuml;r Tooltips, z.&nbsp;B. {@code "T&euro;"} oder {@code "PT"}; darf {@code null} sein. */
    String getValueUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
