package com.dan.fprogressbar;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JProgressBar;
import javax.swing.Timer;

/**
 * FProgressBar &mdash; horizontale Glas-Fortschrittsanzeige im ReagenzglasBar-Stil
 * (Laboratory Dark Look).
 *
 * <p>Unterstuetzt zwei Betriebsarten:</p>
 * <ul>
 *   <li><b>Determinate</b> &ndash; ein Liquid-Fill (Weinrot&rarr;Tuerkis-Gradient ueber die
 *       volle Track-Breite) steigt mit weichem Easing und optionalem Overshoot an; die
 *       Fuellkante traegt eine dezente Welle.</li>
 *   <li><b>Indeterminate</b> &ndash; ein leuchtender Comet-Streifen wandert endlos ueber
 *       den Track (kein Schaum, kein Label).</li>
 * </ul>
 *
 * <p>Ein einziger 16&nbsp;ms {@link javax.swing.Timer} treibt beide Animationen. Java&nbsp;8
 * kompatibel, keine externen Assets.</p>
 */
public class FProgressBar extends JProgressBar {

    // --- Glas-Palette (ReagenzglasBar) ---
    private static final Color GLASS_BODY      = new Color(180, 220, 255, 28);
    private static final Color GLASS_RIM       = new Color(140, 200, 255, 150);
    private static final Color GLASS_HIGHLIGHT = new Color(255, 255, 255, 90);
    private static final Color TRACK_FILL      = new Color(10, 16, 24, 180);
    private static final Color TEXT_MAIN       = Color.WHITE;
    private static final Color TEXT_SHADOW     = new Color(0, 0, 0, 120);

    // --- Konfigurierbare Properties ---
    private Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD);
    private Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    private int   arc               = -1;     // -1 = volle Kapsel (Hoehe)
    private boolean showLabel       = true;
    private double overshootFactor  = 0.10;   // 0.0 .. 0.30
    private boolean animated        = true;
    private boolean glow            = true;

    // --- Animationszustand ---
    private enum Phase { IDLE, RISE, SETTLE }
    private Phase phase = Phase.IDLE;
    private double displayFill = 0.0;  // sichtbarer Fuellstand 0..1
    private double finalFill   = 0.0;  // Endziel 0..1
    private double targetFill  = 0.0;  // Overshoot-Ziel 0..1
    private double waveOffset  = 0.0;  // fuer Fuellkanten-Welle
    private double cometPhase  = 0.0;  // 0..1 Position des Indeterminate-Streifens

    private final Timer timer;

    public FProgressBar() {
        setOpaque(false);
        setBorderPainted(false);
        setStringPainted(false);
        setFont(new Font("Segoe UI", Font.BOLD, 11));
        setPreferredSize(new Dimension(240, 18));
        setMinimum(0);
        setMaximum(100);
        timer = new Timer(16, e -> tick());
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void tick() {
        waveOffset += 0.18;

        if (isIndeterminate()) {
            cometPhase += 0.018;
            if (cometPhase > 1.0) {
                cometPhase -= 1.0;
            }
            repaint();
            return;
        }

        switch (phase) {
            case RISE: {
                double diff = targetFill - displayFill;
                if (Math.abs(diff) < 0.0035) {
                    displayFill = targetFill;
                    phase = Phase.SETTLE;
                } else {
                    displayFill += diff * 0.20;
                }
                break;
            }
            case SETTLE: {
                double diff = finalFill - displayFill;
                if (Math.abs(diff) < 0.002) {
                    displayFill = finalFill;
                    phase = Phase.IDLE;
                } else {
                    displayFill += diff * 0.16;
                }
                break;
            }
            default:
                break;
        }
        repaint();
        if (phase == Phase.IDLE && !isIndeterminate()) {
            timer.stop();
        }
    }

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        }
    }

    private double fractionOf(int v) {
        int min = getMinimum();
        int max = getMaximum();
        if (max <= min) {
            return 0.0;
        }
        double f = (double) (v - min) / (double) (max - min);
        return Math.max(0.0, Math.min(1.0, f));
    }

    // ------------------------------------------------------------------
    // Value / Indeterminate overrides
    // ------------------------------------------------------------------

    @Override
    public void setValue(int n) {
        super.setValue(n);
        if (isIndeterminate()) {
            return;
        }
        finalFill = fractionOf(getValue());
        if (!animated) {
            displayFill = finalFill;
            phase = Phase.IDLE;
            repaint();
            return;
        }
        targetFill = Math.min(1.0, finalFill + overshootFactor);
        // Bei Rueckwaerts-Sprung kein Overshoot ueber das Ziel hinaus
        if (targetFill < displayFill) {
            targetFill = finalFill;
        }
        phase = Phase.RISE;
        ensureRunning();
    }

    @Override
    public void setIndeterminate(boolean b) {
        boolean was = isIndeterminate();
        super.setIndeterminate(b);
        if (b) {
            cometPhase = 0.0;
            ensureRunning();
        } else if (was) {
            // zurueck in determinate: aktuellen Wert sauber setzen
            finalFill = fractionOf(getValue());
            displayFill = finalFill;
            phase = Phase.IDLE;
            if (!animated) {
                timer.stop();
            }
            repaint();
        }
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();
        int padX = 2;
        int padY = 2;
        int tx = padX;
        int ty = padY;
        int tw = w - 2 * padX;
        int th = h - 2 * padY;
        if (tw <= 0 || th <= 0) {
            g2.dispose();
            return;
        }
        double r = (arc < 0) ? th : Math.min(arc, th);

        RoundRectangle2D track = new RoundRectangle2D.Double(tx, ty, tw, th, r, r);

        // 1) Aussen-Glow
        if (glow && (displayFill > 0.001 || isIndeterminate())) {
            paintGlow(g2, track, tx, ty, tw, th, r);
        }

        // 2) Track-Hintergrund (dunkles Glas)
        g2.setColor(TRACK_FILL);
        g2.fill(track);

        // 3) Fuellung
        Shape oldClip = g2.getClip();
        g2.clip(track);
        if (isIndeterminate()) {
            paintComet(g2, tx, ty, tw, th);
        } else {
            paintLiquid(g2, tx, ty, tw, th, r);
        }
        g2.setClip(oldClip);

        // 4) Glaskoerper + Rim + Top-Highlight
        g2.setColor(GLASS_BODY);
        g2.fill(track);
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(GLASS_RIM);
        g2.draw(track);
        paintTopHighlight(g2, track, tx, ty, tw, th, r);

        // 5) Label
        if (showLabel && !isIndeterminate()) {
            paintLabel(g2, w, h);
        }

        g2.dispose();
    }

    private void paintGlow(Graphics2D g2, Shape track,
                           int tx, int ty, int tw, int th, double r) {
        // Halo-Ring: aeusserer Bereich minus Track, damit der Glow nicht
        // in den Innenraum blutet (Kontrast bleibt erhalten).
        double gx = tx - 6, gy = ty - 6, gw = tw + 12, gh = th + 12;
        RoundRectangle2D outer = new RoundRectangle2D.Double(gx, gy, gw, gh, r + 6, r + 6);
        Area halo = new Area(outer);
        halo.subtract(new Area(track));
        Shape old = g2.getClip();
        g2.clip(halo);
        float cx = (float) (tx + tw / 2.0);
        float cy = (float) (ty + th / 2.0);
        float rad = (float) (Math.max(gw, gh) / 2.0);
        Color c = liquidColorTop;
        RadialGradientPaint rgp = new RadialGradientPaint(
                cx, cy, rad,
                new float[]{0.55f, 1f},
                new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), 90),
                            new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)});
        g2.setPaint(rgp);
        g2.fill(outer);
        g2.setClip(old);
    }

    private void paintLiquid(Graphics2D g2, int tx, int ty, int tw, int th, double r) {
        if (displayFill <= 0.0008) {
            return;
        }
        int inset = 2;
        int ix = tx + inset;
        int iy = ty + inset;
        int iw = tw - 2 * inset;
        int ih = th - 2 * inset;
        double fillW = displayFill * iw;
        double edge = ix + fillW;

        // Gradient ueber die volle Track-Breite -> konstante Farbtiefe
        GradientPaint grad = new GradientPaint(
                ix, 0, liquidColorBottom,
                ix + iw, 0, liquidColorTop);
        g2.setPaint(grad);

        double waveAmp = Math.min(2.2, ih * 0.16);
        Path2D path = new Path2D.Double();
        path.moveTo(ix, iy + ih);
        path.lineTo(ix, iy);
        int steps = Math.max(4, ih);
        for (int i = 0; i <= steps; i++) {
            double frac = (double) i / steps;
            double yy = iy + frac * ih;
            double dx = Math.sin(frac * Math.PI * 1.6 + waveOffset) * waveAmp;
            path.lineTo(edge + dx, yy);
        }
        path.lineTo(ix, iy + ih);
        path.closePath();
        g2.fill(path);

        // Oberer Glanzstreifen (Licht von oben)
        GradientPaint shine = new GradientPaint(
                0, iy, GLASS_HIGHLIGHT,
                0, iy + ih * 0.55f, new Color(255, 255, 255, 0));
        Shape old = g2.getClip();
        Area clip = new Area(old);
        clip.intersect(new Area(new RoundRectangle2D.Double(ix, iy, Math.max(0, edge - ix), ih, r, r)));
        g2.clip(clip);
        g2.setPaint(shine);
        g2.fillRect(ix, iy, (int) Math.ceil(fillW), (int) (ih * 0.55));
        g2.setClip(old);
    }

    private void paintComet(Graphics2D g2, int tx, int ty, int tw, int th) {
        int inset = 2;
        int ix = tx + inset;
        int iy = ty + inset;
        int iw = tw - 2 * inset;
        int ih = th - 2 * inset;
        double bandW = iw * 0.30;
        // Bewegung mit Rand, damit der Streifen voll ein- und austritt
        double span = iw + bandW;
        double center = ix - bandW / 2 + cometPhase * span;

        Color c = liquidColorTop;
        float x0 = (float) (center - bandW / 2);
        float x1 = (float) (center + bandW / 2);
        if (x1 - x0 < 1f) {
            return;
        }
        GradientPaint comet = new GradientPaint(
                x0, 0, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                (float) center, 0, new Color(c.getRed(), c.getGreen(), c.getBlue(), 210),
                false);
        // zweiteiliger Verlauf: zur Mitte hell, danach wieder transparent
        g2.setPaint(new GradientPaint(
                (float) center, 0, new Color(c.getRed(), c.getGreen(), c.getBlue(), 210),
                x1, 0, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)));
        g2.fillRect((int) center, iy, (int) Math.ceil(x1 - center), ih);
        g2.setPaint(comet);
        g2.fillRect((int) x0, iy, (int) Math.ceil(center - x0) + 1, ih);
    }

    private void paintTopHighlight(Graphics2D g2, Shape track,
                                   int tx, int ty, int tw, int th, double r) {
        Shape old = g2.getClip();
        g2.clip(track);
        GradientPaint hi = new GradientPaint(
                0, ty, new Color(255, 255, 255, 70),
                0, ty + th * 0.5f, new Color(255, 255, 255, 0));
        g2.setPaint(hi);
        g2.fill(new RoundRectangle2D.Double(tx, ty, tw, th * 0.5, r, r));
        g2.setClip(old);
    }

    private void paintLabel(Graphics2D g2, int w, int h) {
        int pct = (int) Math.round(fractionOf(getValue()) * 100.0);
        String text = pct + "%";
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        int x = (w - tw) / 2;
        int y = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(TEXT_SHADOW);
        g2.drawString(text, x + 1, y + 1);
        g2.setColor(TEXT_MAIN);
        g2.drawString(text, x, y);
    }

    // ------------------------------------------------------------------
    // JavaBean-Properties
    // ------------------------------------------------------------------

    public Color getLiquidColorTop() {
        return liquidColorTop;
    }

    public void setLiquidColorTop(Color c) {
        if (c != null) {
            this.liquidColorTop = c;
            repaint();
        }
    }

    public Color getLiquidColorBottom() {
        return liquidColorBottom;
    }

    public void setLiquidColorBottom(Color c) {
        if (c != null) {
            this.liquidColorBottom = c;
            repaint();
        }
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public boolean isShowLabel() {
        return showLabel;
    }

    public void setShowLabel(boolean showLabel) {
        this.showLabel = showLabel;
        repaint();
    }

    public double getOvershootFactor() {
        return overshootFactor;
    }

    public void setOvershootFactor(double overshootFactor) {
        this.overshootFactor = Math.max(0.0, Math.min(0.30, overshootFactor));
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            displayFill = finalFill;
            phase = Phase.IDLE;
            if (!isIndeterminate()) {
                timer.stop();
            }
            repaint();
        } else {
            ensureRunning();
        }
    }

    public boolean isGlow() {
        return glow;
    }

    public void setGlow(boolean glow) {
        this.glow = glow;
        repaint();
    }

    /** Setzt Liquid-Farben aus einem {@link FProgressVariant}-Preset. */
    public void setVariant(FProgressVariant v) {
        if (v != null) {
            setLiquidColorTop(v.getTop());
            setLiquidColorBottom(v.getBottom());
        }
    }
}
