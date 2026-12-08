package com.dan.forbitbutton;

import com.dan.fstyle.FGlowBuffer;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Partikel-Maschine des {@link FOrbitButton}: umlaufende Satelliten auf einer
 * {@link FOrbitTrajectory} plus freifliegende Funken (Burst, Ansaugung).
 *
 * <p>Bewusst ohne jeden Swing-Bezug &mdash; die Klasse kennt weder Komponente
 * noch {@code Graphics2D}. Sie rechnet Positionen und schreibt Leuchtbeiträge in
 * einen {@link FGlowBuffer}; alles Weitere (Reihenfolge, Glas, Text) macht der
 * Button. Dadurch lässt sich das System isoliert testen und in anderen
 * F-Komponenten wiederverwenden.</p>
 *
 * <p><b>Tiefensortierung:</b> jeder Satellit trägt einen {@code depth}-Wert
 * ({@code -1} hinten &hellip; {@code +1} vorne). Der Button rendert zuerst die
 * hintere Hälfte, dann den Glaskörper, dann die vordere Hälfte &mdash; so
 * umkreisen die Partikel den Button wirklich, statt nur darauf zu liegen.</p>
 *
 * <p>Nicht threadsicher &mdash; für den EDT gedacht.</p>
 *
 * @author com.dan
 */
public class FOrbitParticleSystem {

    // ============================================================== Datenklassen

    /** Ein Satellit auf der Bahn. */
    public static final class Orbiter {
        double phase;       // 0..1 Bahnparameter
        double speedMul;    // individuelle Geschwindigkeit
        double sizeF;       // relative Größe
        double bright;      // relative Helligkeit
        double mix;         // 0..1 Farbmischung particleA -> particleB
        double x, y, depth; // vom letzten layout() berechnet
    }

    /** Ein freier Funke (Burst, Ansaugung, Zündung). */
    public static final class Spark {
        double x, y, vx, vy;
        double life = 1.0;      // 1 -> 0
        double decay = 0.03;
        double size = 2.0;
        double drag = 0.94;
        int r = 255, g = 255, b = 255;
    }

    // ============================================================== Zustand

    private Orbiter[] orbiters = new Orbiter[0];
    private final List<Spark> sparks = new ArrayList<Spark>();
    private final Random rnd = new Random(0xF0B17L);

    /** Obergrenze, damit ein Dauerdruck den EDT nicht flutet. */
    private int maxSparks = 220;

    // Layout des letzten Frames
    private FOrbitTrajectory trajectory = FOrbitTrajectory.ELLIPSE;
    private double cx, cy, rx, ry;
    private double wobble;        // 0..1 radiale Modulation
    private double wobblePhase;

    private final double[] tmp = new double[2];

    // ============================================================== Aufbau

    public FOrbitParticleSystem() {
        setCount(3);
    }

    /** Setzt die Anzahl der Satelliten und verteilt sie gleichmäßig auf der Bahn. */
    public void setCount(int n) {
        int c = Math.max(0, Math.min(24, n));
        if (c == orbiters.length) return;
        Orbiter[] next = new Orbiter[c];
        for (int i = 0; i < c; i++) {
            Orbiter o = new Orbiter();
            o.phase    = c == 0 ? 0 : (double) i / c;
            o.speedMul = 0.88 + 0.24 * rnd.nextDouble();
            o.sizeF    = 0.80 + 0.40 * rnd.nextDouble();
            o.bright   = 0.75 + 0.35 * rnd.nextDouble();
            o.mix      = c <= 1 ? 0.0 : (double) i / (c - 1);
            next[i] = o;
        }
        orbiters = next;
    }

    public int getCount() {
        return orbiters.length;
    }

    public int getSparkCount() {
        return sparks.size();
    }

    public int getMaxSparks() {
        return maxSparks;
    }

    public void setMaxSparks(int v) {
        this.maxSparks = Math.max(0, v);
        while (sparks.size() > maxSparks) {
            sparks.remove(sparks.size() - 1);   // aelteste zuerst behalten
        }
    }

    /** Für reproduzierbare Tests/Screenshots. */
    public void setSeed(long seed) {
        rnd.setSeed(seed);
    }

    /** Entfernt alle Funken (z.&nbsp;B. beim Deaktivieren). */
    public void clearSparks() {
        sparks.clear();
    }

    // ============================================================== Simulation

    /**
     * Rückt Bahnphasen und Funken um einen Frame vor.
     *
     * @param speed     Phasenzuwachs pro Frame (typ. 0.004&ndash;0.02)
     * @param swirlBoost zusätzlicher Faktor, z.&nbsp;B. beim Laden (1.0 = neutral)
     * @return {@code true}, wenn noch etwas in Bewegung ist
     */
    public boolean advance(double speed, double swirlBoost) {
        double s = speed * swirlBoost;
        for (int i = 0; i < orbiters.length; i++) {
            Orbiter o = orbiters[i];
            o.phase += s * o.speedMul;
            if (o.phase >= 1.0) o.phase -= Math.floor(o.phase);
            else if (o.phase < 0.0) o.phase += Math.ceil(-o.phase);
        }
        wobblePhase += 0.045;
        if (wobblePhase > 2 * Math.PI) wobblePhase -= 2 * Math.PI;

        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= p.drag;
            p.vy *= p.drag;
            p.life -= p.decay;
            if (p.life <= 0.0) it.remove();
        }
        return orbiters.length > 0 || !sparks.isEmpty();
    }

    /**
     * Legt die Bahngeometrie für dieses Frame fest und berechnet alle
     * Satellitenpositionen neu.
     *
     * @param wobble radiale Modulation 0..1 (lebendiges "Atmen" der Bahn)
     */
    public void layout(FOrbitTrajectory traj, double cx, double cy,
                       double rx, double ry, double wobble) {
        this.trajectory = traj == null ? FOrbitTrajectory.ELLIPSE : traj;
        this.cx = cx;
        this.cy = cy;
        this.rx = Math.max(1.0, rx);
        this.ry = Math.max(1.0, ry);
        this.wobble = wobble < 0 ? 0 : (wobble > 1 ? 1 : wobble);

        for (int i = 0; i < orbiters.length; i++) {
            Orbiter o = orbiters[i];
            positionAt(o.phase, i, tmp);
            o.x = tmp[0];
            o.y = tmp[1];
            o.depth = this.trajectory.depth(o.phase, this.ry);
        }
    }

    /** Bahnpunkt inklusive Wobble-Modulation. {@code seed} entkoppelt die Satelliten. */
    private void positionAt(double phase, int seed, double[] out) {
        double m = 1.0;
        if (wobble > 0.001) {
            m += wobble * 0.10 * Math.sin(phase * 2 * Math.PI * 3.0 + wobblePhase + seed * 1.7);
        }
        trajectory.point(phase, cx, cy, rx * m, ry * m, out);
    }

    // ============================================================== Funken erzeugen

    /**
     * Lässt an jeder Satellitenposition Funken tangential nach außen platzen
     * &mdash; die Zündung des Charge-Modus.
     */
    public void burstFromOrbiters(int perOrbiter, double power, Color a, Color b) {
        for (int i = 0; i < orbiters.length; i++) {
            Orbiter o = orbiters[i];
            Color c = lerp(a, b, (float) o.mix);
            for (int k = 0; k < perOrbiter; k++) {
                double ang = rnd.nextDouble() * 2 * Math.PI;
                double v   = power * (0.35 + 0.85 * rnd.nextDouble());
                addSpark(o.x, o.y,
                        Math.cos(ang) * v, Math.sin(ang) * v,
                        0.030 + 0.030 * rnd.nextDouble(),
                        1.4 + 2.2 * rnd.nextDouble(), c, 0.93);
            }
        }
    }

    /** Radialer Ausbruch aus einem Punkt (Klick-Ripple im Normalmodus). */
    public void burstAt(double x, double y, int count, double power, Color a, Color b) {
        for (int i = 0; i < count; i++) {
            double ang = rnd.nextDouble() * 2 * Math.PI;
            double v   = power * (0.25 + 0.95 * rnd.nextDouble());
            Color c = lerp(a, b, rnd.nextFloat());
            addSpark(x, y, Math.cos(ang) * v, Math.sin(ang) * v,
                    0.035 + 0.035 * rnd.nextDouble(),
                    1.2 + 1.8 * rnd.nextDouble(), c, 0.90);
        }
    }

    /**
     * Ansaugung: Funken entstehen außerhalb der Bahn und fallen nach innen
     * &mdash; die sichtbare Energiezufuhr während des Ladens.
     */
    public void inflow(int count, double radiusFactor, double speed, Color a, Color b) {
        for (int i = 0; i < count; i++) {
            double ang = rnd.nextDouble() * 2 * Math.PI;
            double sx  = cx + rx * radiusFactor * Math.cos(ang);
            double sy  = cy + ry * radiusFactor * Math.sin(ang);
            double dx  = cx - sx;
            double dy  = cy - sy;
            double len = Math.max(0.001, Math.hypot(dx, dy));
            Color c = lerp(a, b, rnd.nextFloat());
            addSpark(sx, sy,
                    dx / len * speed, dy / len * speed,
                    0.040 + 0.020 * rnd.nextDouble(),
                    1.0 + 1.6 * rnd.nextDouble(), c, 1.02);   // drag > 1: beschleunigt
        }
    }

    private void addSpark(double x, double y, double vx, double vy,
                          double decay, double size, Color c, double drag) {
        if (sparks.size() >= maxSparks) return;
        Spark p = new Spark();
        p.x = x; p.y = y;
        p.vx = vx; p.vy = vy;
        p.decay = decay;
        p.size = size;
        p.drag = drag;
        p.r = c.getRed(); p.g = c.getGreen(); p.b = c.getBlue();
        sparks.add(p);
    }

    // ============================================================== Rendering

    /**
     * Rendert die Satelliten einer Tiefenhälfte in den Glow-Puffer.
     *
     * @param buf       Zielpuffer (additiv)
     * @param front     {@code true} = vordere Hälfte (depth &ge; 0)
     * @param a         Leuchtfarbe des ersten Satelliten
     * @param b         Leuchtfarbe des letzten Satelliten
     * @param sizePx    Basisradius eines Satelliten in Pixeln
     * @param intensity Grundhelligkeit 0..1
     * @param trail     Anzahl Schweif-Stützpunkte (0 = kein Schweif)
     * @param trailStep Phasenabstand der Stützpunkte (typ. 0.010&ndash;0.030)
     */
    public void paintOrbiters(FGlowBuffer buf, boolean front, Color a, Color b,
                              double sizePx, double intensity,
                              int trail, double trailStep) {
        if (buf == null || intensity <= 0.004) return;
        double[] p = new double[2];

        for (int i = 0; i < orbiters.length; i++) {
            Orbiter o = orbiters[i];
            if ((o.depth >= 0.0) != front) continue;

            Color c = lerp(a, b, (float) o.mix);
            // Tiefe -> Perspektive: vorne größer und heller
            double dz    = (o.depth + 1.0) * 0.5;           // 0 hinten .. 1 vorne
            double persp = 0.62 + 0.58 * dz;
            double baseR = sizePx * o.sizeF * persp;
            double baseI = intensity * o.bright * (0.45 + 0.55 * dz);

            // Schweif zuerst (damit der Kopf oben liegt)
            for (int k = trail; k >= 1; k--) {
                double f = 1.0 - (double) k / (trail + 1);   // 0 (hinten) .. 1 (Kopf)
                positionAt(o.phase - k * trailStep, i, p);
                buf.addDisc(p[0], p[1], baseR * (0.40 + 0.60 * f),
                        c.getRed(), c.getGreen(), c.getBlue(),
                        baseI * 0.55 * f * f);
            }

            // Halo + Kern
            buf.addDisc(o.x, o.y, baseR * 3.6, c.getRed(), c.getGreen(), c.getBlue(), baseI * 0.30);
            buf.addDisc(o.x, o.y, baseR * 1.7, c.getRed(), c.getGreen(), c.getBlue(), baseI * 0.60);
            buf.addDisc(o.x, o.y, baseR * 0.8, 255, 255, 255, baseI * 1.00);
        }
    }

    /** Rendert alle Funken in den Glow-Puffer. */
    public void paintSparks(FGlowBuffer buf, double sizeScale, double intensity) {
        if (buf == null || sparks.isEmpty() || intensity <= 0.004) return;
        for (int i = 0; i < sparks.size(); i++) {
            Spark p = sparks.get(i);
            double l = p.life < 0 ? 0 : (p.life > 1 ? 1 : p.life);
            double r = p.size * sizeScale * (0.45 + 0.55 * l);
            buf.addDisc(p.x, p.y, r * 2.6, p.r, p.g, p.b, intensity * 0.18 * l);
            buf.addDisc(p.x, p.y, r,       p.r, p.g, p.b, intensity * 0.55 * l);
            buf.addDisc(p.x, p.y, r * 0.45, 255, 255, 255, intensity * 0.75 * l * l);
        }
    }

    // ============================================================== Abfragen

    /** Position eines Satelliten (für Andock-Effekte am Button). */
    public double getX(int index) { return orbiters[index].x; }
    public double getY(int index) { return orbiters[index].y; }
    public double getDepth(int index) { return orbiters[index].depth; }
    public double getPhase(int index) { return orbiters[index].phase; }

    /** Setzt alle Phasen zurück auf die Gleichverteilung. */
    public void resetPhases() {
        int c = orbiters.length;
        for (int i = 0; i < c; i++) {
            orbiters[i].phase = c == 0 ? 0 : (double) i / c;
        }
    }

    // ============================================================== Helfer

    private static Color lerp(Color a, Color b, float t) {
        if (t <= 0f) return a;
        if (t >= 1f) return b;
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }
}
