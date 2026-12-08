package com.dan.fprogressring;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;

/**
 * Zirkuläres Fortschritts-Motiv fuer {@link FProgressRing}. Jede Konstante malt
 * ausschliesslich den Ring selbst (Track + gefuellter Bogen); Glow-Aura und
 * Zentrums-Label uebernimmt die Komponente zentral.
 *
 * Fuellrichtung: 12-Uhr-Position (oben) im Uhrzeigersinn, analog zu material-
 * typischen Kreis-Fortschrittsanzeigen.
 */
public enum FProgressRingVariant {

    /** Duenner Bogen mit abgerundeten Enden, Liquid-Verlauf. */
    RING("Ring") {
        @Override
        void paint(Graphics2D g2, int dim, FProgressRing r) {
            float cx = dim / 2f, cy = dim / 2f;
            float stroke = r.getRingStroke();
            float rad = dim / 2f - stroke / 2f - 1f;

            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(r.getTrackColor());
            g2.draw(new Ellipse2D.Float(cx - rad, cy - rad, rad * 2, rad * 2));

            float sweep = (float) (r.getDisplayFill() * 360.0);
            if (sweep > 0.01f) {
                Arc2D.Float arc = new Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2, 90f, -sweep, Arc2D.OPEN);
                g2.setPaint(r.resolveLiquidPaint(cx - rad, cy - rad, rad * 2, rad * 2));
                g2.draw(arc);
            }
        }
    },

    /** Dicker, gefuellter Ring (Annulus) mit Glasrand innen und aussen. */
    DONUT("Donut") {
        @Override
        void paint(Graphics2D g2, int dim, FProgressRing r) {
            float cx = dim / 2f, cy = dim / 2f;
            float outerR = dim / 2f - 2f;
            float innerR = Math.max(2f, outerR - r.getRingStroke());

            Area track = new Area(new Ellipse2D.Float(cx - outerR, cy - outerR, outerR * 2, outerR * 2));
            track.subtract(new Area(new Ellipse2D.Float(cx - innerR, cy - innerR, innerR * 2, innerR * 2)));
            g2.setColor(r.getTrackColor());
            g2.fill(track);

            double frac = r.getDisplayFill();
            if (frac > 0.001) {
                Area progress = new Area(track);
                if (frac < 0.999) {
                    float pad = outerR + 4f;
                    Arc2D.Float wedge = new Arc2D.Float(cx - pad, cy - pad, pad * 2, pad * 2,
                            90f, (float) (-frac * 360.0), Arc2D.PIE);
                    progress.intersect(new Area(wedge));
                }
                g2.setPaint(r.resolveLiquidPaint(cx - outerR, cy - outerR, outerR * 2, outerR * 2));
                g2.fill(progress);
                FIconPaint.rim(g2, track, Math.max(1f, dim * 0.02f));
            }
        }
    },

    /** Zwoelf diskrete Segmente mit kleiner Luecke, digitaler Zaehler-Look. */
    SEGMENT("Segmente") {
        @Override
        void paint(Graphics2D g2, int dim, FProgressRing r) {
            int count = 12;
            float gapDeg = 6f;
            float anglePerSeg = 360f / count;
            float fullExtent = -(anglePerSeg - gapDeg);

            float cx = dim / 2f, cy = dim / 2f;
            float stroke = r.getRingStroke();
            float rad = dim / 2f - stroke / 2f - 1f;

            double exact = r.getDisplayFill() * count;
            int full = (int) Math.floor(exact + 1e-6);
            double partial = exact - full;

            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < count; i++) {
                float start = 90f - i * anglePerSeg;
                boolean filled = i < full;
                boolean isPartial = (i == full) && partial > 0.02;

                if (!filled && !isPartial) {
                    g2.setColor(r.getTrackColor());
                    g2.draw(new Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2, start, fullExtent, Arc2D.OPEN));
                    continue;
                }
                float extent = filled ? fullExtent : (float) (fullExtent * partial);
                g2.setPaint(r.resolveLiquidPaint(cx - rad, cy - rad, rad * 2, rad * 2));
                g2.draw(new Arc2D.Float(cx - rad, cy - rad, rad * 2, rad * 2, start, extent, Arc2D.OPEN));
            }
        }
    };

    private final String label;

    FProgressRingVariant(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    abstract void paint(Graphics2D g2, int dim, FProgressRing r);
}
