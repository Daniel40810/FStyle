package com.dan.flighthousemonitor;

/**
 * Ein Datenpunkt, der als Objekt im Umkreis des Leuchtturms liegt und vom
 * vorbeistreichenden Lichtkegel enthüllt wird.
 *
 * <p>Die Position ist polar angegeben: {@link #getAzimuthDeg()} ist die Richtung
 * um den Turm (0° = Blickrichtung +Z, im Uhrzeigersinn wachsend),
 * {@link #getDistance()} der Abstand vom Turmfuß in Weltkoordinaten
 * (sinnvoll 2.5 … 6.0).</p>
 *
 * <p>Unveränderlich bis auf {@link #setValue(double)} und
 * {@link #setStatus(FLighthouseStatus)} — Laufzeit-Zustand wie der
 * Enthüllungs-Fortschritt lebt in der Komponente, nicht im Datenobjekt.</p>
 *
 * @author com.dan
 */
public class FLighthouseDataPoint {

    private String label;
    private double value;
    private String unit;
    private float azimuthDeg;
    private float distance;
    private FLighthouseStatus status;

    /** No-arg Konstruktor für JavaBean-/Palette-Nutzung. */
    public FLighthouseDataPoint() {
        this("Metrik", 0d, "", 0f, 3.5f, FLighthouseStatus.CALM);
    }

    public FLighthouseDataPoint(String label, double value, String unit,
                                float azimuthDeg, float distance) {
        this(label, value, unit, azimuthDeg, distance, FLighthouseStatus.CALM);
    }

    public FLighthouseDataPoint(String label, double value, String unit,
                                float azimuthDeg, float distance,
                                FLighthouseStatus status) {
        this.label = label;
        this.value = value;
        this.unit = unit;
        this.azimuthDeg = azimuthDeg;
        this.distance = distance;
        this.status = status == null ? FLighthouseStatus.CALM : status;
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    /** Richtung um den Turm in Grad (0 … 360). */
    public float getAzimuthDeg() { return azimuthDeg; }
    public void setAzimuthDeg(float azimuthDeg) { this.azimuthDeg = azimuthDeg; }

    /** Abstand vom Turmfuß in Weltkoordinaten. */
    public float getDistance() { return distance; }
    public void setDistance(float distance) { this.distance = distance; }

    public FLighthouseStatus getStatus() { return status; }
    public void setStatus(FLighthouseStatus status) {
        this.status = status == null ? FLighthouseStatus.CALM : status;
    }

    /** Formatierter Wert für Overlay-Beschriftung, z. B. {@code "412 ms"}. */
    public String getFormattedValue() {
        String v;
        double abs = Math.abs(value);
        if (abs >= 1000d || value == Math.rint(value)) {
            v = String.valueOf(Math.round(value));
        } else if (abs >= 10d) {
            v = String.format("%.1f", value);
        } else {
            v = String.format("%.2f", value);
        }
        return (unit == null || unit.isEmpty()) ? v : v + " " + unit;
    }

    @Override
    public String toString() {
        return "FLighthouseDataPoint[" + label + "=" + getFormattedValue()
                + ", az=" + azimuthDeg + "°, d=" + distance + ", " + status + "]";
    }
}
