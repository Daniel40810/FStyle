package com.dan.fparticlegauge;

import java.awt.Color;

/**
 * Ein Wertebereich mit eigener Farbe und Temperatur &mdash; z.&nbsp;B. Normal,
 * Warnung, Alarm.
 *
 * <p>Zonen erscheinen als farbige Segmente auf dem äußeren Ring. Betritt der
 * Messwert eine Zone, färbt sich der Partikelstrom in Richtung
 * {@link #getColor()} und wird um {@link #getHeat()} unruhiger und heller.</p>
 *
 * <p>JavaBean: public no-arg Konstruktor, Getter/Setter für alle Properties.</p>
 *
 * @author com.dan
 */
public class FGaugeZone {

    private double from;
    private double to;
    private Color color = new Color(0x00, 0xB5, 0xAD);
    private String label = "";
    private double heat;
    private boolean alarm;

    public FGaugeZone() { }

    public FGaugeZone(double from, double to, Color color, String label) {
        this.from = from;
        this.to = to;
        this.color = color;
        this.label = label == null ? "" : label;
    }

    public FGaugeZone(double from, double to, Color color, String label,
                      double heat, boolean alarm) {
        this(from, to, color, label);
        this.heat = heat;
        this.alarm = alarm;
    }

    /** {@code true}, wenn {@code value} in {@code [from, to)} liegt. */
    public boolean contains(double value) {
        return value >= from && value < to;
    }

    // ============================================================== Properties

    public double getFrom() { return from; }
    public void setFrom(double from) { this.from = from; }

    public double getTo() { return to; }
    public void setTo(double to) { this.to = to; }

    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /**
     * Zusätzliche &bdquo;Hitze&ldquo; 0..1, die der Partikelstrom in dieser Zone
     * aufnimmt: mehr Turbulenz, hellere Farbe, größere Partikel.
     */
    public double getHeat() { return heat; }
    public void setHeat(double heat) {
        this.heat = heat < 0 ? 0 : (heat > 1 ? 1 : heat);
    }

    /** Löst beim Betreten eine Schockwelle aus und lässt den Ring pulsieren. */
    public boolean isAlarm() { return alarm; }
    public void setAlarm(boolean alarm) { this.alarm = alarm; }

    // ============================================================== Presets

    /** Ruhiger Normalbereich in Türkis. */
    public static FGaugeZone normal(double from, double to) {
        return new FGaugeZone(from, to, new Color(0x00, 0xB5, 0xAD), "Normal", 0.0, false);
    }

    /** Warnbereich in Bernstein, spürbar unruhiger. */
    public static FGaugeZone warning(double from, double to) {
        return new FGaugeZone(from, to, new Color(0xE8, 0xA3, 0x1C), "Warnung", 0.35, false);
    }

    /** Alarmbereich in Weinrot, heiß und mit Schockwelle. */
    public static FGaugeZone alarm(double from, double to) {
        return new FGaugeZone(from, to, new Color(0xD1, 0x2B, 0x3E), "Alarm", 0.85, true);
    }

    @Override
    public String toString() {
        return label + " [" + from + " … " + to + ")";
    }
}
