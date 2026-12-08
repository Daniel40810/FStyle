package com.dan.fpendulumwave;

import java.awt.Color;

/**
 * Ein einzelnes Pendel der Pendelwelle.
 * <p>
 * Reine Datenhaltung: Länge, Phase, Farbe und der laufende Auslenkzustand.
 * Die Auslenkung folgt der harmonischen Näherung
 * {@code θ(t) = amplitude · cos(2π·f·t)} mit pendelindividueller Frequenz
 * {@code f}. Integration und Rendering übernimmt {@link FPendulumWave}.
 *
 * @author com.dan
 */
public class FWavePendulum {

    /** Seillänge in Pixeln (rein visuell — bestimmt den Aufhängepunkt der Kugel). */
    public double length;

    /** Schwingungsfrequenz in Hz (Schwingungen pro Sekunde). */
    public double frequency;

    /** Aktueller Auslenkwinkel gegen die Senkrechte (rad). */
    public double theta;

    /** Grundfarbe der Glaskugel. */
    public Color color;

    /**
     * Aufprall-/Umkehr-Leuchten 0..1 — wird gesetzt, wenn das Pendel durch die
     * Ruhelage schwingt (schnellster Punkt), und klingt dann ab. Erzeugt den
     * kurzen Glow-Puls im Takt der jeweiligen Periode.
     */
    public float swingGlow;

    /** Vorzeichen der letzten Durchgangsrichtung — zum Erkennen des Nulldurchgangs. */
    public int lastSign;

    public FWavePendulum() {
        this(Color.GRAY);
    }

    public FWavePendulum(Color color) {
        this.color = color;
        this.length = 100.0;
        this.frequency = 1.0;
        this.theta = 0.0;
        this.swingGlow = 0f;
        this.lastSign = 0;
    }

    /**
     * Periodendauer in Sekunden ({@code T = 1/f}).
     *
     * @return Zeit für eine volle Schwingung
     */
    public double period() {
        return frequency > 0 ? 1.0 / frequency : 0.0;
    }
}
