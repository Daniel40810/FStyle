package com.dan.fkompass;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag für {@link FKompass}: Kurs (Heading), Kamera-/Kartenrotation
 * und aktuelle Position. Die Komponente rendert ausschließlich aus diesem Model.
 *
 * <p>Semantik:</p>
 * <ul>
 *   <li>{@code heading} — Grad, 0 = Norden, im Uhrzeigersinn (z. B. Kurs eines
 *       Fahrzeugs oder eine anzuzeigende Peilung)</li>
 *   <li>{@code cameraHeading} — aktuelle Rotation der gekoppelten Karte/Kamera
 *       in Grad (z. B. aus {@code FGeoChart}); 0 = Karte unrotiert</li>
 *   <li>{@code latitude}/{@code longitude} — aktuelle Position in Dezimalgrad</li>
 * </ul>
 */
public interface FKompassModel {

    double getHeading();

    double getCameraHeading();

    double getLatitude();

    double getLongitude();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
