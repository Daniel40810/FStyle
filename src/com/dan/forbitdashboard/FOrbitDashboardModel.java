package com.dan.forbitdashboard;

import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Datenvertrag für {@link FOrbitDashboard}.
 * Strukturelle Änderungen feuern PropertyChange "bodies".
 * Werteänderungen feuern PropertyChange "value".
 */
public interface FOrbitDashboardModel {

    /** Label des zentralen Sterns (Hauptkennzahl / Systemname). */
    String getCenterLabel();

    /** Wert des zentralen Sterns (0 = keiner). */
    double getCenterValue();

    /** Einheit des Zentralwerts. */
    String getCenterUnit();

    /** Alle Planeten (unveränderliche Schnappschuss-Liste). */
    List<FOrbitBody> getBodies();

    /** Anzahl der Planeten. */
    int getBodyCount();

    /** Planet an Position {@code index}. */
    FOrbitBody getBody(int index);

    /** Maximaler Wert über alle Planeten (für Radius-Normierung). */
    double getMaxValue();

    /** Maximale absolute Geschwindigkeit (für Umlaufgeschwindigkeit-Normierung). */
    double getMaxAbsVelocity();

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
