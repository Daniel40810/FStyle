package com.dan.fdatahelix;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FDataHelix}. Die Komponente rendert ausschließlich
 * aus dem Model und baut die Szene neu auf, sobald ein
 * {@code PropertyChangeEvent} mit dem Namen {@link #PROP_DATA} eintrifft.
 *
 * @author com.dan
 */
public interface FDataHelixModel {

    /** Property-Name, unter dem Datenänderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Datenpaare (= Anzahl der Sprossen). */
    int getPairCount();

    /**
     * Paar an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    FHelixPair getPair(int index);

    /**
     * Kleinster Wert über <b>beide</b> Stränge. Bewusst gemeinsam und nicht je
     * Strang: nur eine geteilte Skala macht die Kugelgrößen der beiden Stränge
     * direkt vergleichbar &mdash; und genau dieser Vergleich ist der Zweck der
     * Doppelhelix.
     */
    double getMinValue();

    /** Größter Wert über beide Stränge. */
    double getMaxValue();

    /** Anzeigename einer Reihe, z. B. {@code "Soll"} / {@code "Ist"}; darf {@code null} sein. */
    String getSeriesName(FHelixStrand strand);

    /** Einheit für Tooltips, z. B. {@code "kg"} oder {@code "%"}; darf {@code null} sein. */
    String getValueUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
