package com.dan.forbitselect;

import java.awt.Color;

/**
 * Eine Elektronenschale der {@link FOrbitSelect} &mdash; die Bahn, auf der eine
 * Gruppe von {@link FOrbitElement}en kreist.
 *
 * <p>Die Bahn ist eine perspektivisch gestauchte, geneigte Ellipse:
 * {@code rx = radiusFactor * R}, {@code ry = rx * (1 - squash)}, anschließend um
 * {@link #getInclination()} rotiert. Der Sinus des Bahnwinkels liefert die Tiefe:
 * Elemente in der vorderen Hälfte werden größer und heller gezeichnet.</p>
 *
 * @author com.dan
 */
public class FOrbitShell {

    private String  name;
    private double  radiusFactor = 1.0;
    private double  angularSpeed = 0.34;
    private double  squash       = 0.58;
    private double  inclination  = -0.20;
    private double  phase        = 0.0;
    private boolean clockwise    = true;
    private Color   trackColor;

    // ============================================================ Konstruktoren

    public FOrbitShell() { }

    public FOrbitShell(double radiusFactor, double angularSpeed) {
        setRadiusFactor(radiusFactor);
        setAngularSpeed(angularSpeed);
    }

    public FOrbitShell(double radiusFactor, double angularSpeed,
                       double squash, double inclination) {
        setRadiusFactor(radiusFactor);
        setAngularSpeed(angularSpeed);
        setSquash(squash);
        setInclination(inclination);
    }

    /**
     * Baut {@code count} harmonisch gestaffelte Schalen: nach außen größer,
     * langsamer und wechselnd geneigt &mdash; abwechselnd gegenläufig, damit die
     * Bewegung nicht monoton wirkt.
     */
    public static FOrbitShell[] cascade(int count) {
        if (count < 1) count = 1;
        FOrbitShell[] out = new FOrbitShell[count];
        for (int i = 0; i < count; i++) {
            double t = count == 1 ? 1.0 : (double) (i + 1) / count;
            FOrbitShell s = new FOrbitShell();
            s.name         = "K" + (i + 1);
            s.radiusFactor = 0.44 + 0.56 * t;
            s.angularSpeed = 0.46 - 0.20 * t;
            s.squash       = 0.62 - 0.14 * t;
            s.inclination  = (i % 2 == 0 ? -1 : 1) * (0.16 + 0.13 * i);
            s.phase        = i * 0.7;
            s.clockwise    = (i % 2 == 0);
            out[i] = s;
        }
        return out;
    }

    // ============================================================ Properties

    /** Optionaler Gruppenname (z.&nbsp;B. für Legenden). */
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    /** Bahnradius relativ zum verfügbaren Außenradius (0.1&ndash;1.0). */
    public double getRadiusFactor() { return radiusFactor; }
    public void setRadiusFactor(double f) {
        this.radiusFactor = f < 0.10 ? 0.10 : (f > 1.0 ? 1.0 : f);
    }

    /** Winkelgeschwindigkeit in rad/s. */
    public double getAngularSpeed() { return angularSpeed; }
    public void setAngularSpeed(double s) {
        this.angularSpeed = s < 0.0 ? 0.0 : (s > 4.0 ? 4.0 : s);
    }

    /** Perspektivische Stauchung 0 (Kreis) bis 0.95 (fast Linie). */
    public double getSquash() { return squash; }
    public void setSquash(double s) {
        this.squash = s < 0.0 ? 0.0 : (s > 0.95 ? 0.95 : s);
    }

    /** Neigung der Bahnebene in Radiant. */
    public double getInclination() { return inclination; }
    public void setInclination(double i) { this.inclination = i; }

    /** Startphase in Radiant. */
    public double getPhase() { return phase; }
    public void setPhase(double p) { this.phase = p; }

    /** Umlaufrichtung. */
    public boolean isClockwise() { return clockwise; }
    public void setClockwise(boolean b) { this.clockwise = b; }

    /** Eigene Bahnfarbe oder {@code null} für die Styler-Bahnfarbe. */
    public Color getTrackColor() { return trackColor; }
    public void setTrackColor(Color c) { this.trackColor = c; }

    /** Vorzeichenbehaftete Winkelgeschwindigkeit. */
    public double getSignedSpeed() {
        return clockwise ? angularSpeed : -angularSpeed;
    }

    /** Tiefe Kopie. */
    public FOrbitShell copy() {
        FOrbitShell s = new FOrbitShell();
        s.name         = name;
        s.radiusFactor = radiusFactor;
        s.angularSpeed = angularSpeed;
        s.squash       = squash;
        s.inclination  = inclination;
        s.phase        = phase;
        s.clockwise    = clockwise;
        s.trackColor   = trackColor;
        return s;
    }

    @Override
    public String toString() {
        return name != null ? name : ("Shell(r=" + radiusFactor + ")");
    }
}
