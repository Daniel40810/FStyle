package com.dan.fchromatographselect;

import java.awt.Color;

/**
 * Eine Spur (Säule) der {@link FChromatographSelect}.
 *
 * <p>Mehrere Spuren stehen nebeneinander wie die Auftragspunkte einer
 * DC-Platte &mdash; so lassen sich Gruppen nebeneinander entwickeln und
 * vergleichen, statt sie in eine einzige Liste zu quetschen. Jede Spur kann
 * eine eigene Tönung und einen eigenen Frontvorlauf haben; der
 * {@link #getSpeed() Geschwindigkeitsfaktor} lässt eine Spur bewusst schneller
 * oder langsamer laufen.</p>
 *
 * @author com.dan
 */
public class FCapillaryLane {

    private String  name  = "";
    private Color   tint;
    private double  speed = 1.0;
    private double  widthFactor = 1.0;

    public FCapillaryLane() { }

    public FCapillaryLane(String name) {
        setName(name);
    }

    public FCapillaryLane(String name, Color tint) {
        setName(name);
        this.tint = tint;
    }

    public FCapillaryLane(String name, Color tint, double speed) {
        this(name, tint);
        setSpeed(speed);
    }

    /** Erzeugt {@code count} schlicht durchnummerierte Spuren. */
    public static FCapillaryLane[] numbered(int count) {
        if (count < 1) count = 1;
        FCapillaryLane[] out = new FCapillaryLane[count];
        for (int i = 0; i < count; i++) {
            out[i] = new FCapillaryLane(String.valueOf((char) ('A' + (i % 26))));
        }
        return out;
    }

    /** Anzeigename unter der Säule. */
    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    /** Eigene Tönung der Säule; {@code null} nutzt die Styler-Farbe. */
    public Color getTint() { return tint; }
    public void setTint(Color tint) { this.tint = tint; }

    /** Relative Laufgeschwindigkeit der Front in dieser Spur (0.25&ndash;2.0). */
    public double getSpeed() { return speed; }
    public void setSpeed(double s) {
        this.speed = s < 0.25 ? 0.25 : (s > 2.0 ? 2.0 : s);
    }

    /** Relative Breite der Säule (0.4&ndash;2.0). */
    public double getWidthFactor() { return widthFactor; }
    public void setWidthFactor(double w) {
        this.widthFactor = w < 0.4 ? 0.4 : (w > 2.0 ? 2.0 : w);
    }

    /** Tiefe Kopie. */
    public FCapillaryLane copy() {
        FCapillaryLane l = new FCapillaryLane();
        l.name = name;
        l.tint = tint;
        l.speed = speed;
        l.widthFactor = widthFactor;
        return l;
    }

    @Override
    public String toString() { return name; }
}
