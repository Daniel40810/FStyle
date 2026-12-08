package com.dan.rayphong.water;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.io.Serializable;
import java.util.Random;

/**
 * <b>LightShafts</b> &mdash; Lichtsch&auml;chte, wie sie unter der Wasseroberfl&auml;che von
 * der bewegten Wasserhaut nach unten geworfen werden.
 *
 * <p>Physikalisch entstehen sie durch Brechung: Wellenkr&uuml;mmungen b&uuml;ndeln das
 * Sonnenlicht zu Linien, die sich mit der D&uuml;nung verschieben. Nachgebildet wird
 * das als F&auml;cher schmaler, nach unten auslaufender Keile, deren Breite und
 * Deckkraft langsam atmen &mdash; getrieben von derselben Zeitachse wie der
 * Seegang, damit Wasser und Licht nicht auseinanderlaufen.</p>
 *
 * <p>Bewusst als 2D-Lage &uuml;ber der Geometrie: Echte Volumenstreuung w&auml;re
 * pro Pixel ein Integral entlang des Sehstrahls &mdash; f&uuml;r eine Swing-Komponente
 * unbezahlbar und optisch kaum unterscheidbar von diesem F&auml;cher, solange die
 * Sch&auml;chte dort ansetzen, wo die Sonne tats&auml;chlich steht.</p>
 *
 * @author com.dan
 */
public class LightShafts implements Serializable {

    private static final long serialVersionUID = 1L;

    private int count = 9;
    private float intensity = 0.55f;
    private float spread = 0.62f;      // Anteil der Bildbreite, ueber den der Faecher streut
    private float driftSpeed = 0.22f;
    private long seed = 90210L;
    private Color color = new Color(0xBFE9F2);

    private transient float[] offsets;
    private transient float[] widths;
    private transient float[] phases;
    private transient int builtCount = -1;
    private transient long builtSeed = Long.MIN_VALUE;

    public LightShafts() { }

    public int getCount() { return count; }

    public void setCount(int count) { this.count = Math.max(0, Math.min(64, count)); }

    public float getIntensity() { return intensity; }

    public void setIntensity(float v) { this.intensity = clamp(v, 0f, 1f); }

    public float getSpread() { return spread; }

    public void setSpread(float v) { this.spread = clamp(v, 0.05f, 2f); }

    public float getDriftSpeed() { return driftSpeed; }

    public void setDriftSpeed(float v) { this.driftSpeed = Math.max(0f, v); }

    public long getSeed() { return seed; }

    public void setSeed(long seed) { this.seed = seed; }

    public Color getColor() { return color; }

    public void setColor(Color c) { if (c != null) { this.color = c; } }

    /**
     * Zeichnet den F&auml;cher.
     *
     * @param originX Bildschirm-X der Lichtquelle (projizierte Sonne)
     * @param topY    Bildschirm-Y der Wasseroberfl&auml;che &mdash; dort setzen die Sch&auml;chte an
     * @param time    Zeit in Sekunden
     */
    public void paint(Graphics2D g2, int w, int h, float originX, float topY, float time) {
        if (count <= 0 || intensity <= 0.01f || w <= 0 || h <= 0) {
            return;
        }
        ensureShafts();
        float span = w * spread;
        float bottom = h * 1.15f;

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.clipRect(0, Math.max(0, Math.round(topY)), w, h);
            for (int i = 0; i < count; i++) {
                float drift = (float) Math.sin(time * driftSpeed + phases[i]);
                float x0 = originX + (offsets[i] + drift * 0.06f) * span;
                float halfTop = widths[i] * w * 0.012f;
                // Nach unten aufweiten und leicht zur Bildmitte kippen: so laufen die
                // Schaechte perspektivisch zusammen statt parallel zu stehen.
                float halfBottom = halfTop * (5.5f + 2.5f * widths[i]);
                float x1 = x0 + (w * 0.5f - x0) * 0.22f;

                GeneralPath p = new GeneralPath();
                p.moveTo(x0 - halfTop, topY);
                p.lineTo(x0 + halfTop, topY);
                p.lineTo(x1 + halfBottom, bottom);
                p.lineTo(x1 - halfBottom, bottom);
                p.closePath();

                float a = intensity * (0.45f + 0.55f * (0.5f + 0.5f * drift));
                gg.setPaint(new LinearGradientPaint(
                        new Point2D.Float(0, topY), new Point2D.Float(0, bottom),
                        new float[] { 0f, 0.28f, 1f },
                        new Color[] { alpha(color, Math.round(120 * a)),
                                      alpha(color, Math.round(52 * a)),
                                      alpha(color, 0) }));
                gg.fill(p);
            }
        } finally {
            gg.dispose();
        }
    }

    private void ensureShafts() {
        if (offsets != null && builtCount == count && builtSeed == seed) {
            return;
        }
        Random rnd = new Random(seed);
        offsets = new float[count];
        widths = new float[count];
        phases = new float[count];
        for (int i = 0; i < count; i++) {
            offsets[i] = rnd.nextFloat() * 2f - 1f;
            widths[i] = 0.35f + rnd.nextFloat() * 0.9f;
            phases[i] = rnd.nextFloat() * (float) (Math.PI * 2);
        }
        builtCount = count;
        builtSeed = seed;
    }

    private static Color alpha(Color c, int a) {
        int v = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), v);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
