package com.dan.ftuberack;

import java.awt.Color;
import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für ein einzelnes Reagenzglas im FTubeRack.
 * Ein FTubeModel hält den aktuellen Wert, Wertebereich,
 * Beschriftung, optionale Einheit und Flüssigkeitsfarben.
 *
 * Änderungen feuern PropertyChange "value", "label", "color*".
 */
public interface FTubeModel {

    /** Aktueller Wert (innerhalb [getMinimum(), getMaximum()]). */
    double getValue();

    /** Untere Grenze. Default 0. */
    double getMinimum();

    /** Obere Grenze. Default 100. */
    double getMaximum();

    /** Kurzbezeichnung, erscheint unter dem Glas. */
    String getLabel();

    /** Optionale Einheit (z.B. "°C", "%", "m³"). Darf null / leer sein. */
    String getUnit();

    /** Flüssigkeitsfarbe oben (Oberfläche). */
    Color getLiquidColorTop();

    /** Flüssigkeitsfarbe unten (Bodensatz). */
    Color getLiquidColorBottom();

    /** Normierter Füllstand 0.0–1.0 (berechnet aus value/min/max). */
    default double getFillFraction() {
        double range = getMaximum() - getMinimum();
        if (range <= 0) return 0.0;
        double f = (getValue() - getMinimum()) / range;
        return Math.max(0.0, Math.min(1.0, f));
    }

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
