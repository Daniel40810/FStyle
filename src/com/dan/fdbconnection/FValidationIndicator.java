package com.dan.fdbconnection;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Kleine, glasartige Status-Anzeige für den Verbindungstest in
 * {@link FDatabaseConnectionPanel}: ruhender Punkt (IDLE), rotierender
 * Spinner-Bogen (TESTING), einschwingender Haken (VALID) oder X (INVALID).
 *
 * <p>Folgt dem F-Style-Animationsmuster: ein einziger 16-ms-{@link Timer},
 * Easing per {@code progress += (target - progress) * speed}. An
 * {@link FTheme} gebunden (Türkis = Erfolg, Weinrot = Fehler — dieselbe
 * Farbrolle wie das CLOSE-Glyph in FIconType).</p>
 */
public class FValidationIndicator extends JComponent {

    private static final long serialVersionUID = 1L;

    private FConnectionState state = FConnectionState.IDLE;

    /** 0..1 Einschwing-Fortschritt für Check/X. */
    private double morphP = 0.0;
    /** Rotationswinkel des Spinner-Bogens in Grad. */
    private double spinAngle = 0.0;
    /** Idle-Pulsphase. */
    private double pulsePhase = 0.0;

    private int dim = 22;
    public double animationSpeed = 0.22;

    private final Timer timer;
    private FTheme.ThemeListener themeListener;

    public FValidationIndicator() {
        setOpaque(false);
        setPreferredSize(new Dimension(dim, dim));
        setMinimumSize(new Dimension(dim, dim));

        timer = new Timer(16, e -> tick());

        ensureRunning();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        themeListener = theme -> repaint();
        FTheme.getInstance().addThemeListener(themeListener);
    }

    private void tick() {
        boolean animating = false;

        if (state == FConnectionState.TESTING) {
            spinAngle = (spinAngle + 9.0) % 360.0;
            animating = true;
        }

        double target = (state == FConnectionState.VALID || state == FConnectionState.INVALID) ? 1.0 : 0.0;
        if (Math.abs(target - morphP) > 0.004) {
            morphP += (target - morphP) * animationSpeed;
            animating = true;
        } else if (morphP != target) {
            morphP = target;
        }

        if (state == FConnectionState.IDLE) {
            pulsePhase += 0.05;
            animating = true;
        }

        repaint();
        if (!animating) {
            timer.stop();
        }
    }

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    public FConnectionState getState() {
        return state;
    }

    public void setState(FConnectionState state) {
        if (state == null) {
            state = FConnectionState.IDLE;
        }
        this.state = state;
        ensureRunning();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(dim, dim);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            FTheme theme = FTheme.getInstance();
            float pad = dim * 0.08f;
            float sz = dim - 2 * pad;
            Shape ring = new Ellipse2D.Float(pad, pad, sz, sz);

            // Glas-Grundkörper
            g2.setColor(theme.getGlassBody());
            g2.fill(ring);
            g2.setStroke(new BasicStroke(Math.max(1f, dim * 0.07f)));
            g2.setColor(theme.getGlassRim());
            g2.draw(ring);

            switch (state) {
                case TESTING:
                    paintSpinner(g2, theme, pad, sz);
                    break;
                case VALID:
                    paintCheck(g2, theme, pad, sz);
                    break;
                case INVALID:
                    paintCross(g2, theme, pad, sz);
                    break;
                case IDLE:
                default:
                    paintIdleDot(g2, theme, pad, sz);
                    break;
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintSpinner(Graphics2D g2, FTheme theme, float pad, float sz) {
        g2.setStroke(new BasicStroke(Math.max(1.5f, dim * 0.12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(theme.getPrimary());
        Arc2D arc = new Arc2D.Float(pad + sz * 0.12f, pad + sz * 0.12f, sz * 0.76f, sz * 0.76f,
                (float) -spinAngle, 100f, Arc2D.OPEN);
        g2.draw(arc);
    }

    private void paintIdleDot(Graphics2D g2, FTheme theme, float pad, float sz) {
        float alphaPulse = (float) (0.35 + 0.25 * (0.5 + 0.5 * Math.sin(pulsePhase)));
        Color c = FColors.withAlpha(theme.getTextMuted(), alphaPulse);
        g2.setColor(c);
        float r = sz * 0.20f;
        float cx = pad + sz / 2f - r / 2f;
        float cy = pad + sz / 2f - r / 2f;
        g2.fill(new Ellipse2D.Float(cx, cy, r, r));
    }

    private void paintCheck(Graphics2D g2, FTheme theme, float pad, float sz) {
        double p = morphP;
        g2.setStroke(new BasicStroke(Math.max(1.5f, dim * 0.13f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(theme.getPrimary());

        float x1 = pad + sz * 0.22f, y1 = pad + sz * 0.52f;
        float x2 = pad + sz * 0.42f, y2 = pad + sz * 0.72f;
        float x3 = pad + sz * 0.80f, y3 = pad + sz * 0.30f;

        Path2D path = new Path2D.Float();
        path.moveTo(x1, y1);
        if (p <= 0.5) {
            double t = p / 0.5;
            path.lineTo(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t);
        } else {
            path.lineTo(x2, y2);
            double t = (p - 0.5) / 0.5;
            path.lineTo(x2 + (x3 - x2) * t, y2 + (y3 - y2) * t);
        }
        g2.draw(path);
    }

    private void paintCross(Graphics2D g2, FTheme theme, float pad, float sz) {
        double p = morphP;
        g2.setStroke(new BasicStroke(Math.max(1.5f, dim * 0.13f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(theme.getAccent());

        float ax1 = pad + sz * 0.26f, ay1 = pad + sz * 0.26f;
        float ax2 = pad + sz * 0.74f, ay2 = pad + sz * 0.74f;
        float bx1 = pad + sz * 0.74f, by1 = pad + sz * 0.26f;
        float bx2 = pad + sz * 0.26f, by2 = pad + sz * 0.74f;

        double p1 = Math.min(1.0, p / 0.55);
        g2.draw(new java.awt.geom.Line2D.Float(ax1, ay1,
                (float) (ax1 + (ax2 - ax1) * p1), (float) (ay1 + (ay2 - ay1) * p1)));

        if (p > 0.45) {
            double p2 = Math.min(1.0, (p - 0.45) / 0.55);
            g2.draw(new java.awt.geom.Line2D.Float(bx1, by1,
                    (float) (bx1 + (bx2 - bx1) * p2), (float) (by1 + (by2 - by1) * p2)));
        }
    }

    /** Löst den ThemeListener und Timer, wenn die Komponente entfernt wird (kein Leak am Singleton). */
    @Override
    public void removeNotify() {
        super.removeNotify();
        timer.stop();
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
            themeListener = null;
        }
    }
}
