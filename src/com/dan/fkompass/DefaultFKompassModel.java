package com.dan.fkompass;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Mutable Standard-Implementierung von {@link FKompassModel}.
 * Änderungen propagieren über {@link PropertyChangeSupport}
 * (Properties: {@code heading}, {@code cameraHeading}, {@code latitude}, {@code longitude}).
 */
public class DefaultFKompassModel implements FKompassModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private double heading;
    private double cameraHeading;
    private double latitude;
    private double longitude;

    public DefaultFKompassModel() {
    }

    public DefaultFKompassModel(double latitude, double longitude) {
        this.latitude = clampLat(latitude);
        this.longitude = wrapLon(longitude);
    }

    @Override
    public double getHeading() {
        return heading;
    }

    public void setHeading(double heading) {
        double old = this.heading;
        this.heading = normalizeDeg(heading);
        pcs.firePropertyChange("heading", old, this.heading);
    }

    @Override
    public double getCameraHeading() {
        return cameraHeading;
    }

    public void setCameraHeading(double cameraHeading) {
        double old = this.cameraHeading;
        this.cameraHeading = normalizeDeg(cameraHeading);
        pcs.firePropertyChange("cameraHeading", old, this.cameraHeading);
    }

    @Override
    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        double old = this.latitude;
        this.latitude = clampLat(latitude);
        pcs.firePropertyChange("latitude", old, this.latitude);
    }

    @Override
    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        double old = this.longitude;
        this.longitude = wrapLon(longitude);
        pcs.firePropertyChange("longitude", old, this.longitude);
    }

    /** Komfort: Position in einem Rutsch setzen (zwei Property-Change-Events). */
    public void setPosition(double lat, double lon) {
        setLatitude(lat);
        setLongitude(lon);
    }

    private static double normalizeDeg(double deg) {
        double d = deg % 360.0;
        if (d < 0) {
            d += 360.0;
        }
        return d;
    }

    private static double clampLat(double lat) {
        return Math.max(-90.0, Math.min(90.0, lat));
    }

    private static double wrapLon(double lon) {
        return ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0;
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
