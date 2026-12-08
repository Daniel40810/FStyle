package com.dan.fcentrifuge;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FCentrifuge}: die Becherplätze des Rotors.
 *
 * <p>Ein Platz kann leer sein &mdash; dann liefert {@link #getSample(int)}
 * {@code null}. Genau daraus entsteht die Unwucht, die die Komponente
 * ausrechnet und anzeigt.</p>
 *
 * @author com.dan
 */
public interface FCentrifugeModel {

    /** Anzahl der Becherplätze am Rotor. */
    int getBucketCount();

    /** Probe auf einem Platz, oder {@code null} für einen leeren Becher. */
    FSample getSample(int bucket);

    /** Radius des Rotors bis zum Becherboden in Zentimetern. */
    double getRotorRadiusCm();

    /** Höchstdrehzahl des Rotors in Umdrehungen je Minute. */
    double getMaxRpm();

    /** Bezeichnung des Rotors für die Statuszeile. */
    String getRotorName();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
