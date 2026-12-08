package com.dan.fdatastream;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Animations-Kern von {@link FDataStream}.
 *
 * <p>Hält pro Zeile (identifiziert über {@link FDataStreamModel#getRowId(int)})
 * einen {@link RowState} mit eigener Feder-Physik und rechnet ihn in
 * {@link #tick()} genau einen 16&nbsp;ms-Schritt weiter. Die Komponente besitzt
 * den Timer — dieser Animator besitzt nur Zustand und Mathematik.</p>
 *
 * <p><b>Feder statt linearem Easing:</b> Positionen laufen über
 * {@code v += (ziel - y) * stiffness; v *= damping; y += v}. Das erzeugt den
 * charakteristischen Overshoot beim Sortieren, ohne Keyframes.</p>
 *
 * <p><b>Dissolve:</b> Herausgefilterte Kapseln zerfallen in Partikel, die
 * aufsteigen und ausblenden — visuell an das Ink-Verhalten von
 * {@code FInkField} angelehnt, aber ohne Text-Sampling.</p>
 *
 * @author com.dan
 */
public class FCapsuleAnimator {

    /** Animationszustand einer Kapsel. */
    public static final class RowState {

        /** Stabile Id aus dem Model. */
        public Object id;
        /** Aktueller Zeilenindex im Model (kann sich bei Re-Layout ändern). */
        public int modelRow;
        /** Position in der Sichtreihenfolge (-1 = herausgefiltert). */
        public int viewIndex = -1;

        /** Aktuelle / angestrebte Y-Position. */
        public double y, targetY;
        /** Feder-Geschwindigkeit. */
        public double vy;

        /** Deckkraft 0..1. */
        public double alpha, targetAlpha;
        /** Einblend-Fortschritt 0..1 (gestaffelter Auftritt). */
        public double appear, targetAppear;
        /** Verzögerung des Auftritts in Ticks. */
        public int appearDelay;

        /** Hover 0..1. */
        public double hover, targetHover;
        /** Aufklappen 0..1. */
        public double expand, targetExpand;
        /** Wert-Puls 0..1 (klingt ab). */
        public double pulse;
        /** Animierter Füllstand der Leit-Säule 0..1. */
        public double fill, targetFill;
        /** Position des Hover-Lichtstreifs 0..1 (&gt;1 = aus). */
        public double sweep = 2d;
        /** Zeile wird gerade entfernt/ausgefiltert. */
        public boolean dying;

        RowState(Object id) { this.id = id; }
    }

    private static final class Particle {
        double x, y, vx, vy, life, size;
        Color color;
    }

    // ---------------------------------------------------------- Parameter

    private double stiffness    = 0.26d;
    private double damping      = 0.72d;
    private double hoverEase    = 0.22d;
    private double expandEase   = 0.20d;
    private double fillEase     = 0.14d;
    private double pulseDecay   = 0.055d;
    private double sweepSpeed   = 0.075d;
    private double settle       = 0.004d;
    private int    staggerTicks = 3;
    private boolean animated    = true;

    // ------------------------------------------------------------ Zustand

    private final Map<Object, RowState> states = new HashMap<Object, RowState>();
    private final List<RowState> order = new ArrayList<RowState>();
    private final List<Particle> particles = new ArrayList<Particle>();
    private double wavePhase = 0d;

    public FCapsuleAnimator() { }

    // ---------------------------------------------------------- Zugriff

    /** Zustand zu einer Row-Id, legt ihn bei Bedarf an. */
    public RowState state(Object id) {
        RowState s = states.get(id);
        if (s == null) {
            s = new RowState(id);
            states.put(id, s);
            order.add(s);
        }
        return s;
    }

    /** Bereits vorhandener Zustand oder {@code null}. */
    public RowState peek(Object id) { return states.get(id); }

    /** Alle bekannten Zustände (inklusive gerade zerfallender). */
    public List<RowState> states() { return order; }

    /** Aktuelle Phase der Wellenbewegung in Radiant. */
    public double getWavePhase() { return wavePhase; }

    /** Anzahl lebender Dissolve-Partikel. */
    public int getParticleCount() { return particles.size(); }

    /** Verwirft allen Zustand. */
    public void clear() {
        states.clear();
        order.clear();
        particles.clear();
    }

    /** Markiert eine Kapsel als neu — sie tritt gestaffelt und von unten ein. */
    public void spawn(RowState s, double y, int staggerIndex) {
        s.y = y + 18d;
        s.targetY = y;
        s.vy = 0d;
        s.alpha = 0d;
        s.targetAlpha = 1d;
        s.appear = 0d;
        s.targetAppear = 1d;
        s.appearDelay = animated ? staggerIndex * staggerTicks : 0;
        s.dying = false;
    }

    /** Startet den Zerfall einer Kapsel in Partikel. */
    public void dissolve(RowState s, int x, int width, int height, Color color) {
        s.dying = true;
        s.targetAlpha = 0d;
        s.targetAppear = 0d;
        if (!animated) return;
        int n = Math.max(10, Math.min(90, width / 6));
        for (int i = 0; i < n; i++) {
            Particle p = new Particle();
            p.x = x + Math.random() * width;
            p.y = s.y + Math.random() * height;
            p.vx = (Math.random() - 0.5d) * 0.9d;
            p.vy = -0.35d - Math.random() * 0.9d;
            p.life = 1d;
            p.size = 1d + Math.random() * 2.2d;
            p.color = color;
            particles.add(p);
        }
    }

    /** Löst den Wert-Puls aus. */
    public void pulse(RowState s) { if (s != null) s.pulse = 1d; }

    /** Startet den Hover-Lichtstreif. */
    public void sweep(RowState s) { if (s != null && animated) s.sweep = 0d; }

    // ------------------------------------------------------------- Tick

    /**
     * Rechnet einen Animationsschritt.
     *
     * @return {@code true}, solange noch Bewegung stattfindet (Timer weiterlaufen lassen)
     */
    public boolean tick() {
        boolean busy = false;
        wavePhase += 0.16d;
        if (wavePhase > Math.PI * 2000d) wavePhase = 0d;

        for (int i = order.size() - 1; i >= 0; i--) {
            RowState s = order.get(i);

            if (!animated) {
                s.y = s.targetY;
                s.alpha = s.targetAlpha;
                s.appear = s.targetAppear;
                s.hover = s.targetHover;
                s.expand = s.targetExpand;
                s.fill = s.targetFill;
                s.pulse = 0d;
                s.sweep = 2d;
            } else {
                // Feder für die Y-Position
                double dy = s.targetY - s.y;
                s.vy += dy * stiffness;
                s.vy *= damping;
                s.y += s.vy;
                if (Math.abs(dy) < 0.35d && Math.abs(s.vy) < 0.35d) {
                    s.y = s.targetY;
                    s.vy = 0d;
                } else {
                    busy = true;
                }

                if (s.appearDelay > 0) {
                    s.appearDelay--;
                    busy = true;
                } else {
                    s.appear += (s.targetAppear - s.appear) * 0.18d;
                    if (Math.abs(s.targetAppear - s.appear) < settle) s.appear = s.targetAppear;
                    else busy = true;
                }

                s.alpha += (s.targetAlpha - s.alpha) * 0.20d;
                if (Math.abs(s.targetAlpha - s.alpha) < settle) s.alpha = s.targetAlpha; else busy = true;

                s.hover += (s.targetHover - s.hover) * hoverEase;
                if (Math.abs(s.targetHover - s.hover) < settle) s.hover = s.targetHover; else busy = true;

                s.expand += (s.targetExpand - s.expand) * expandEase;
                if (Math.abs(s.targetExpand - s.expand) < settle) s.expand = s.targetExpand; else busy = true;

                s.fill += (s.targetFill - s.fill) * fillEase;
                if (Math.abs(s.targetFill - s.fill) < settle) s.fill = s.targetFill; else busy = true;

                if (s.pulse > 0d) {
                    s.pulse -= pulseDecay;
                    if (s.pulse < 0d) s.pulse = 0d;
                    busy = true;
                }

                if (s.sweep <= 1.3d) {
                    s.sweep += sweepSpeed;
                    busy = true;
                }
            }

            if (s.dying && s.alpha <= 0.02d) {
                states.remove(s.id);
                order.remove(i);
            }
        }

        // Partikel
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.vy -= 0.012d;              // Auftrieb
            p.vx *= 0.985d;
            p.vy *= 0.985d;
            p.x += p.vx;
            p.y += p.vy;
            p.life -= 0.022d;
            if (p.life <= 0d) it.remove();
        }
        if (!particles.isEmpty()) busy = true;

        return busy;
    }

    /** Malt die Dissolve-Partikel (nach den Kapseln aufrufen). */
    public void paintParticles(Graphics2D g2) {
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            float a = (float) Math.max(0d, Math.min(1d, p.life));
            Color c = p.color == null ? Color.WHITE : p.color;
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(),
                                  (int) (a * 160)));
            double r = p.size * (0.5d + p.life * 0.7d);
            g2.fill(new Ellipse2D.Double(p.x - r, p.y - r, r * 2, r * 2));
        }
    }

    // -------------------------------------------------------- Properties

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean animated) { this.animated = animated; }

    public double getStiffness() { return stiffness; }
    public void setStiffness(double v) { this.stiffness = clamp(v, 0.02d, 0.9d); }

    public double getDamping() { return damping; }
    public void setDamping(double v) { this.damping = clamp(v, 0.2d, 0.98d); }

    public double getHoverEase() { return hoverEase; }
    public void setHoverEase(double v) { this.hoverEase = clamp(v, 0.02d, 1d); }

    public double getExpandEase() { return expandEase; }
    public void setExpandEase(double v) { this.expandEase = clamp(v, 0.02d, 1d); }

    public double getFillEase() { return fillEase; }
    public void setFillEase(double v) { this.fillEase = clamp(v, 0.01d, 1d); }

    public double getPulseDecay() { return pulseDecay; }
    public void setPulseDecay(double v) { this.pulseDecay = clamp(v, 0.005d, 0.5d); }

    public double getSweepSpeed() { return sweepSpeed; }
    public void setSweepSpeed(double v) { this.sweepSpeed = clamp(v, 0.01d, 0.5d); }

    /** Verzögerung pro Zeile beim gestaffelten Auftritt (in Ticks). */
    public int getStaggerTicks() { return staggerTicks; }
    public void setStaggerTicks(int t) { this.staggerTicks = Math.max(0, Math.min(20, t)); }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
