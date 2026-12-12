package com.dan.fhistogram;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FHistogram}: aneinandergrenzende Klassen mit unterer
 * und oberer Grenze und der Zahl der Werte darin, dazu beliebig viele
 * Marken auf der Werteachse (Mittelwert, Median, ein Grenzwert).
 *
 * <p>Das Model liefert fertige Klassen; wie sie aus Rohwerten entstehen, ist
 * Sache dessen, der es füllt. {@link DefaultFHistogramModel#ofValues} tut es
 * für den einfachen Fall. Die Komponente zeichnet neu, sobald ein
 * {@code PropertyChangeEvent} mit dem Namen {@link #PROP_DATA} eintrifft.</p>
 *
 * @author com.dan
 */
public interface FHistogramModel {

    /** Name des Ereignisses, das jede Änderung der Daten meldet. */
    String PROP_DATA = "data";

    int getBinCount();

    /** Untere Grenze einer Klasse (eingeschlossen). */
    double getLowerBound(int bin);

    /** Obere Grenze einer Klasse (ausgeschlossen; bei der letzten Klasse eingeschlossen). */
    double getUpperBound(int bin);

    /** Zahl der Werte in einer Klasse; gewichtete Zählungen dürfen gebrochen sein. */
    double getCount(int bin);

    /** Was gemessen wurde, als Titel der Werteachse; leer oder {@code null}: ohne. */
    String getValueTitle();

    int getMarkerCount();

    String getMarkerLabel(int marker);

    double getMarkerValue(int marker);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
