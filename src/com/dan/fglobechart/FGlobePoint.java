package com.dan.fglobechart;

import java.awt.Color;
import java.io.Serializable;

/**
 * Ein einzelner Datenpunkt auf dem Globus: Geo-Koordinate + Messwert + Label.
 *
 * <p>Unveränderlich bis auf {@link #setColor(Color)} / {@link #setValue(double)} /
 * {@link #setLabel(String)} — Änderungen an einem Punkt werden vom
 * {@link DefaultFGlobeChartModel} nicht automatisch gemeldet; nutze dafür
 * {@link DefaultFGlobeChartModel#fireDataChanged()}.</p>
 *
 * @author com.dan
 */
public class FGlobePoint implements Serializable {

    private static final long serialVersionUID = 1L;

    private double latitude;
    private double longitude;
    private double value;
    private String label;
    private Color color;
    private Object userObject;

    /** JavaBean-Konstruktor: Nullmeridian am Äquator, Wert 0. */
    public FGlobePoint() {
        this(0, 0, 0, null);
    }

    public FGlobePoint(double latitude, double longitude, double value) {
        this(latitude, longitude, value, null);
    }

    public FGlobePoint(double latitude, double longitude, double value, String label) {
        this.latitude = FGeoUtil.clampLat(latitude);
        this.longitude = FGeoUtil.normalizeLon(longitude);
        this.value = value;
        this.label = label;
    }

    public double getLatitude() { return latitude; }

    public void setLatitude(double latitude) { this.latitude = FGeoUtil.clampLat(latitude); }

    public double getLongitude() { return longitude; }

    public void setLongitude(double longitude) { this.longitude = FGeoUtil.normalizeLon(longitude); }

    public double getValue() { return value; }

    public void setValue(double value) { this.value = value; }

    public String getLabel() { return label; }

    public void setLabel(String label) { this.label = label; }

    /** Individuelle Pin-Farbe oder {@code null} für die Farbrampe der Komponente. */
    public Color getColor() { return color; }

    public void setColor(Color color) { this.color = color; }

    /** Beliebige Nutzlast (z. B. der Datensatz hinter dem Punkt). */
    public Object getUserObject() { return userObject; }

    public void setUserObject(Object userObject) { this.userObject = userObject; }

    /** Anzeigetext für Tooltips: Label, sonst formatierte Koordinate. */
    public String displayName() {
        return (label != null && !label.isEmpty())
                ? label
                : FGeoUtil.format(latitude, longitude);
    }

    @Override
    public String toString() {
        return "FGlobePoint[" + displayName() + " = " + value + "]";
    }
}
