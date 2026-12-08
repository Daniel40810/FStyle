package com.dan.forbitdashboard;

import java.awt.Color;

/**
 * Ein KPI-"Planet" im FOrbitDashboard.
 *
 * <ul>
 *   <li>{@code id}        – eindeutiger Schlüssel</li>
 *   <li>{@code label}     – Kurzbezeichnung (auf dem Planeten)</li>
 *   <li>{@code value}     – Primärwert → steuert Planetengröße</li>
 *   <li>{@code velocity}  – Änderungsrate → steuert Umlaufgeschwindigkeit</li>
 *   <li>{@code orbitRadius} – gewünschter Bahnradius in px (0 = automatisch)</li>
 *   <li>{@code color}     – Planetenfarbe (null = Theme-gesteuert)</li>
 *   <li>{@code unit}      – Einheit (z.B. "%", "€", "ms")</li>
 *   <li>{@code detail}    – Zusatztext für Hover-Popup</li>
 *   <li>{@code warning}   – Warngrenze; Planet pulsiert rot wenn value ≥ warning</li>
 *   <li>{@code critical}  – Kritisch-Grenze; stärkeres Pulsieren wenn value ≥ critical</li>
 * </ul>
 */
public class FOrbitBody {

    private final String id;
    private String label;
    private double value;
    private double velocity;      // Änderungsrate, beeinflusst Umlaufgeschwindigkeit
    private double orbitRadius;   // 0 = auto
    private Color  color;
    private String unit;
    private String detail;
    private double warning  = Double.MAX_VALUE;
    private double critical = Double.MAX_VALUE;

    public FOrbitBody(String id, String label, double value) {
        if (id == null || id.isEmpty()) throw new IllegalArgumentException("id required");
        this.id    = id;
        this.label = label != null ? label : id;
        this.value = value;
    }

    public FOrbitBody(String id, String label, double value, double velocity, Color color) {
        this(id, label, value);
        this.velocity = velocity;
        this.color    = color;
    }

    // ---- Getters / Setters -------------------------------------------------

    public String getId()              { return id; }

    public String getLabel()           { return label; }
    public void   setLabel(String l)   { this.label = l != null ? l : id; }

    public double getValue()           { return value; }
    public void   setValue(double v)   { this.value = v; }

    public double getVelocity()        { return velocity; }
    public void   setVelocity(double v){ this.velocity = v; }

    public double getOrbitRadius()     { return orbitRadius; }
    public void   setOrbitRadius(double r){ this.orbitRadius = r; }

    public Color  getColor()           { return color; }
    public void   setColor(Color c)    { this.color = c; }

    public String getUnit()            { return unit; }
    public void   setUnit(String u)    { this.unit = u; }

    public String getDetail()          { return detail; }
    public void   setDetail(String d)  { this.detail = d; }

    public double getWarning()         { return warning; }
    public void   setWarning(double w) { this.warning = w; }

    public double getCritical()        { return critical; }
    public void   setCritical(double c){ this.critical = c; }

    /** Ist dieser Planet im Warnzustand? */
    public boolean isWarning()  { return value >= warning  && value < critical; }
    /** Ist dieser Planet im kritischen Zustand? */
    public boolean isCritical() { return value >= critical; }

    @Override public String toString() {
        return "FOrbitBody[" + id + " v=" + value + "]";
    }
}
