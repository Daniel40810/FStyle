package com.dan.fcradle;

import java.awt.Color;

/**
 * Eine einzelne Kugel des Kugelstoßpendels.
 * <p>
 * Reine Datenhaltung: Auslenkwinkel, Winkelgeschwindigkeit, Farbe und
 * Interaktionszustand. Die Integration der Pendelgleichung sowie das Rendering
 * übernimmt {@link FNewtonCradle} — hier stehen nur die Zustandsgrößen.
 * <p>
 * <b>Winkelkonvention:</b> {@code theta} ist der Auslenkwinkel gegen die
 * Senkrechte in <i>Radiant</i>. Negativ = nach links, positiv = nach rechts,
 * 0 = Ruhelage. Bei Ruhelage berühren sich benachbarte Kugeln gerade.
 *
 * @author com.dan
 */
public class FCradleBall {

    /** Auslenkwinkel gegen die Senkrechte (rad). Negativ = links, positiv = rechts. */
    public double theta;

    /** Winkelgeschwindigkeit (rad/s). */
    public double omega;

    /** Grundfarbe der Glaskugel. */
    public Color color;

    /** {@code true}, solange die Kugel per Maus gehalten wird. */
    public boolean dragged;

    /**
     * Aufprall-Leuchten 0..1 — wird bei einer Kollision gesetzt und klingt ab.
     * Erzeugt den kurzen Glow-Blitz an der getroffenen Kugel.
     */
    public float impactGlow;

    public FCradleBall() {
        this(Color.GRAY);
    }

    public FCradleBall(Color color) {
        this.color = color;
        this.theta = 0.0;
        this.omega = 0.0;
        this.dragged = false;
        this.impactGlow = 0f;
    }

    /** Setzt die Kugel in die Ruhelage zurück (Winkel und Geschwindigkeit null). */
    public void rest() {
        theta = 0.0;
        omega = 0.0;
        impactGlow = 0f;
        dragged = false;
    }

    /**
     * Mechanische Energie der Kugel bei gegebener Pendellänge und Erdbeschleunigung
     * (Einheitsmasse). Lage- plus Bewegungsenergie:
     * {@code E = g*L*(1-cos θ) + ½·L²·ω²}.
     *
     * @param length  Pendellänge
     * @param gravity Erdbeschleunigung
     * @return mechanische Gesamtenergie (Einheitsmasse)
     */
    public double energy(double length, double gravity) {
        double potential = gravity * length * (1.0 - Math.cos(theta));
        double kinetic   = 0.5 * length * length * omega * omega;
        return potential + kinetic;
    }
}
