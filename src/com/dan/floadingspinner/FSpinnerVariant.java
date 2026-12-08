package com.dan.floadingspinner;

import com.dan.fstyle.FColors;
import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Animations-Motiv fuer {@link FLoadingSpinner}. Jede Konstante malt ausschliesslich
 * das Symbol selbst (kein Glow/Halo -- das uebernimmt die Komponente zentral).
 *
 * Koordinatensystem: Quadrat [0,0 .. dim,dim], {@code phase} laeuft 0..360 im Kreis
 * und wird pro Timer-Tick um {@code speed} erhoeht.
 */
public enum FSpinnerVariant {

    /** Rotierender Glasring: Bogen (270 Grad) im Liquid-Verlauf ueber gedaempftem Vollring. */
    RING("Glasring") {
        @Override
        void paint(Graphics2D g2, int dim, double phase, FLoadingSpinner s) {
            float cx = dim / 2f, cy = dim / 2f;
            float strokeW = Math.max(2f, dim * 0.09f);
            float r = dim / 2f - strokeW / 2f - 1f;

            g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(s.getTrackColor());
            g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));

            Arc2D.Float arc = new Arc2D.Float(cx - r, cy - r, r * 2, r * 2,
                    (float) -phase, 270f, Arc2D.OPEN);
            g2.setPaint(FIconPaint.liquid(cx - r, cy - r, r * 2, r * 2));
            g2.draw(arc);
        }
    },

    /** Acht kreisende Punkte mit Schweif-Verblassen (Primaer- zu Akzentfarbe). */
    DOTS("Punkte") {
        @Override
        void paint(Graphics2D g2, int dim, double phase, FLoadingSpinner s) {
            int count = 8;
            float cx = dim / 2f, cy = dim / 2f;
            float r = dim * 0.34f;
            float dotR = dim * 0.075f;

            for (int i = 0; i < count; i++) {
                double angle = Math.toRadians(phase + i * (360.0 / count));
                float px = (float) (cx + r * Math.cos(angle));
                float py = (float) (cy + r * Math.sin(angle));

                float fade = 1f - (i / (float) count);
                int alpha = (int) (50 + fade * 190);
                Color c = FColors.blend(s.getAccentColor(), s.getPrimaryColor(), fade);
                g2.setColor(FColors.withAlpha(c, Math.max(0, Math.min(255, alpha))));
                g2.fill(new Ellipse2D.Float(px - dotR, py - dotR, dotR * 2, dotR * 2));
            }
        }
    },

    /** Herzschlag: zwei phasenversetzte, verblassende Ausbreitungsringe um einen Glaskern. */
    PULSE("Puls") {
        @Override
        void paint(Graphics2D g2, int dim, double phase, FLoadingSpinner s) {
            float cx = dim / 2f, cy = dim / 2f;
            float maxR = dim * 0.48f;
            float coreR = dim * 0.16f;

            drawPing(g2, cx, cy, coreR, maxR, phase, s.getPrimaryColor(), dim);
            drawPing(g2, cx, cy, coreR, maxR, phase + 180, s.getAccentColor(), dim);

            Ellipse2D.Float core = new Ellipse2D.Float(cx - coreR, cy - coreR, coreR * 2, coreR * 2);
            g2.setPaint(FIconPaint.liquid(cx - coreR, cy - coreR, coreR * 2, coreR * 2));
            g2.fill(core);
            FIconPaint.rim(g2, core, Math.max(1f, dim * 0.03f));
        }

        private void drawPing(Graphics2D g2, float cx, float cy, float coreR, float maxR,
                               double phase, Color color, int dim) {
            double cycle = ((phase % 360.0) + 360.0) % 360.0 / 360.0;
            float ringR = coreR + (maxR - coreR) * (float) cycle;
            int alpha = (int) (200 * (1f - cycle));
            if (alpha <= 0) {
                return;
            }
            g2.setStroke(new BasicStroke(Math.max(1.5f, dim * 0.045f)));
            g2.setColor(FColors.withAlpha(color, alpha));
            g2.draw(new Ellipse2D.Float(cx - ringR, cy - ringR, ringR * 2, ringR * 2));
        }
    },

    /** Fluessigkeits-Blob: wellig deformierter, rotierender Kreis im Liquid-Verlauf. */
    WAVE("Welle") {
        @Override
        void paint(Graphics2D g2, int dim, double phase, FLoadingSpinner s) {
            float cx = dim / 2f, cy = dim / 2f;
            float r = dim * 0.38f;

            g2.setColor(s.getTrackColor());
            g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));

            Path2D.Float path = new Path2D.Float();
            int steps = 72;
            double phaseRad = Math.toRadians(phase);
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double angle = t * 2 * Math.PI;
                double wobble = Math.sin(angle * 5 + phaseRad * 3) * dim * 0.035
                        + Math.sin(angle * 2 - phaseRad * 1.5) * dim * 0.02;
                float rr = (float) (r + wobble);
                float x = (float) (cx + rr * Math.cos(angle));
                float y = (float) (cy + rr * Math.sin(angle));
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.closePath();

            g2.setPaint(FIconPaint.liquid(cx - r, cy - r, r * 2, r * 2));
            g2.fill(path);
            FIconPaint.rim(g2, path, Math.max(1f, dim * 0.04f));

            Shape oldClip = g2.getClip();
            g2.clip(path);
            FIconPaint.shine(g2, cx - r, cy - r * 0.9f, r * 1.3f, r * 0.5f);
            g2.setClip(oldClip);
        }
    };

    private final String label;

    FSpinnerVariant(String label) {
        this.label = label;
    }

    /** Deutscher Anzeigename, z. B. fuer Tooltips oder Property-Sheets. */
    public String getLabel() {
        return label;
    }

    /** Malt das Motiv in [0,0 .. dim,dim]. Antialiasing ist beim Aufruf bereits gesetzt. */
    abstract void paint(Graphics2D g2, int dim, double phase, FLoadingSpinner s);
}
