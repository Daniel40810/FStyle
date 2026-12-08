package com.dan.fprismchart;

import java.awt.Color;
import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FPrismChart}.
 *
 * <p>Jedes Segment entspricht einem gebrochenen Lichtstrahl. Der Wert bestimmt die
 * <em>Winkelbreite</em> des Strahls im Brechungsfächer (analog zum Kreissegment eines
 * Pie-/Sunburst-Charts, nur als physikalische Lichtbrechung dargestellt).</p>
 *
 * <p>Änderungen werden über {@link PropertyChangeListener} propagiert; die Komponente
 * zeichnet daraufhin neu und startet die Reveal-Animation erneut.</p>
 *
 * @author com.dan
 */
public interface FPrismChartModel {

    /** Property-Name, der bei jeder Datenänderung gefeuert wird. */
    String PROPERTY_DATA = "data";

    int getSegmentCount();

    String getLabel(int index);

    double getValue(int index);

    /**
     * Optionale explizite Farbe eines Segments.
     *
     * @return {@code null}, wenn die Farbe aus dem {@link FSpectrumPreset} abgeleitet werden soll
     */
    Color getColor(int index);

    /** Summe aller Werte; Basis für die Prozentanteile der Strahlbreiten. */
    double getTotal();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
