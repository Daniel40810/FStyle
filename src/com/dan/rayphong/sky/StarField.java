package com.dan.rayphong.sky;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.io.Serializable;
import java.util.Random;

/**
 * <b>StarField</b> &mdash; Sternenhimmel oberhalb der Horizontlinie.
 *
 * <p>Die Sterne liegen im Bildschirmraum, nicht in der Szene. F&uuml;r eine
 * Dashboard-Komponente ist das die richtige Wahl: Ein echter Himmelsk&ouml;rper
 * m&uuml;sste bei jeder Kamerabewegung neu projiziert werden und w&uuml;rde beim Drehen
 * mitwandern &mdash; ein Effekt, den bei einer 400&nbsp;Pixel gro&szlig;en Kachel
 * niemand als Realismus liest, sondern als Flimmern. Stattdessen sitzen sie
 * fest, funkeln aber zeitabh&auml;ngig.</p>
 *
 * <p>Positionen und Helligkeiten stammen aus einem festen Seed: gleicher Seed
 * hei&szlig;t gleicher Himmel &uuml;ber alle Neuzeichnungen hinweg. Erzeugt wird das
 * Feld erst beim ersten Zeichnen und nur dann neu, wenn sich Gr&ouml;&szlig;e, Anzahl
 * oder Seed ge&auml;ndert haben.</p>
 *
 * @author com.dan
 */
public class StarField implements Serializable {

    private static final long serialVersionUID = 1L;

    private int count = 140;
    private long seed = 424242L;
    private Color color = new Color(0xDCE9F5);
    private float twinkleSpeed = 1.4f;

    private transient float[] xs;
    private transient float[] ys;      // 0..1, Anteil der Bildhoehe oberhalb des Horizonts
    private transient float[] mags;
    private transient float[] phases;
    private transient int builtCount = -1;
    private transient long builtSeed = Long.MIN_VALUE;

    public StarField() { }

    public int getCount() { return count; }

    public void setCount(int count) {
        this.count = Math.max(0, Math.min(2000, count));
    }

    public long getSeed() { return seed; }

    public void setSeed(long seed) { this.seed = seed; }

    public Color getColor() { return color; }

    public void setColor(Color c) { if (c != null) { this.color = c; } }

    public float getTwinkleSpeed() { return twinkleSpeed; }

    public void setTwinkleSpeed(float v) { this.twinkleSpeed = Math.max(0f, v); }

    /**
     * Zeichnet die Sterne in den Bereich oberhalb von {@code horizonY}.
     *
     * @param opacity Gesamtdeckkraft 0..1 &mdash; damit l&auml;sst sich der Himmel mit dem
     *                Sonnenstand ein- und ausblenden, statt hart umzuschalten
     * @param time    Zeit in Sekunden f&uuml;r das Funkeln
     */
    public void paint(Graphics2D g2, int w, int h, float horizonY, float opacity, float time) {
        if (count <= 0 || opacity <= 0.01f || w <= 0 || h <= 0) {
            return;
        }
        float limit = Math.min(horizonY, h);
        if (limit <= 1f) {
            return;
        }
        ensureStars();

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.clipRect(0, 0, w, Math.round(limit));
            for (int i = 0; i < count; i++) {
                float px = xs[i] * w;
                float py = ys[i] * limit;
                float twinkle = 0.72f + 0.28f * (float) Math.sin(time * twinkleSpeed + phases[i]);
                float a = mags[i] * twinkle * opacity;
                if (a <= 0.02f) {
                    continue;
                }
                float r = 0.6f + 1.5f * mags[i];
                gg.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                        Math.round(255 * Math.min(1f, a))));
                gg.fill(new Ellipse2D.Float(px - r, py - r, r * 2, r * 2));
            }
        } finally {
            gg.dispose();
        }
    }

    private void ensureStars() {
        if (xs != null && builtCount == count && builtSeed == seed) {
            return;
        }
        Random rnd = new Random(seed);
        xs = new float[count];
        ys = new float[count];
        mags = new float[count];
        phases = new float[count];
        for (int i = 0; i < count; i++) {
            xs[i] = rnd.nextFloat();
            // Quadratische Verteilung: oben dichter, direkt ueber dem Horizont duenner -
            // dort steht in der Natur der Dunst.
            float v = rnd.nextFloat();
            ys[i] = v * v;
            float m = rnd.nextFloat();
            mags[i] = 0.18f + 0.82f * m * m;   // wenige helle, viele schwache
            phases[i] = rnd.nextFloat() * (float) (Math.PI * 2);
        }
        builtCount = count;
        builtSeed = seed;
    }
}
