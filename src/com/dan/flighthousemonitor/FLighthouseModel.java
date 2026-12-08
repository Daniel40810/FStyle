package com.dan.flighthousemonitor;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FLighthouseMonitor}. Die Komponente rendert
 * ausschließlich aus diesem Model.
 *
 * <p>Änderungen werden über {@link PropertyChangeListener} propagiert;
 * die Komponente rendert daraufhin neu. Bei asynchroner Beladung ist das
 * {@code firePropertyChange} auf dem EDT auszulösen (z. B. via
 * {@code SwingWorker.done()}).</p>
 *
 * @author com.dan
 */
public interface FLighthouseModel {

    /** Anzahl der Datenpunkte im Umkreis. */
    int getDataPointCount();

    /** Datenpunkt an Position {@code index}. */
    FLighthouseDataPoint getDataPoint(int index);

    /** Gesamt-Gesundheit 0.0 (Totalausfall) … 1.0 (alles gesund). */
    double getSystemHealth();

    /** Aktueller Systemzustand — steuert Blinkfrequenz, Farbe und Nebeldichte. */
    FLighthouseStatus getStatus();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
