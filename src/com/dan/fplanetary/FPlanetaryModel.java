package com.dan.fplanetary;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag von {@link FPlanetaryData}. Die Komponente rendert ausschließlich aus
 * dem Model und lauscht auf {@code PropertyChangeEvent}s, um bei Datenänderung neu
 * zu zeichnen.
 */
public interface FPlanetaryModel {

    /** Name des Zentralgestirns (z. B. "Gesamtscore"). */
    String getCenterName();

    /** Normierter Gesamtwert 0..1 — steuert Helligkeit und Farbe der Sonne. */
    double getCenterValue();

    int getPlanetCount();

    FPlanetKPI getPlanet(int index);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
