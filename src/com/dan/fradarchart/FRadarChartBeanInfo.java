package com.dan.fradarchart;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer {@link FRadarChart} — programmatisch gemaltes Palette-Icon
 * (Spinnennetz + Tuerkis→Wein-Polygon) in 16x16 und 32x32.
 *
 * F-Style / com.dan — Java 8.
 */
public class FRadarChartBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FRadarChart.class);
        bd.setDisplayName("FRadarChart");
        bd.setShortDescription(
                "Radar-/Spin-Diagramm im F-Style: multi-dimensionale Serien, "
                + "Intro-Sweep, Morphing, Hover-Wobble, integrierte Legende.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor pModel = new PropertyDescriptor("model", FRadarChart.class);
            pModel.setDisplayName("Model");
            pModel.setShortDescription("Daten-Model (Dimensionen + Serien)");

            PropertyDescriptor pGrid = new PropertyDescriptor("showGrid", FRadarChart.class);
            pGrid.setDisplayName("Gitternetz");

            PropertyDescriptor pRings = new PropertyDescriptor("gridRingCount", FRadarChart.class);
            pRings.setDisplayName("Ring-Anzahl");

            PropertyDescriptor pLabels = new PropertyDescriptor("showAxisLabels", FRadarChart.class);
            pLabels.setDisplayName("Achsen-Labels");

            PropertyDescriptor pLegend = new PropertyDescriptor("legendVisible", FRadarChart.class);
            pLegend.setDisplayName("Legende");

            PropertyDescriptor pGlow = new PropertyDescriptor("glowEnabled", FRadarChart.class);
            pGlow.setDisplayName("Hover-Glow");

            PropertyDescriptor pAnim = new PropertyDescriptor("animated", FRadarChart.class);
            pAnim.setDisplayName("Animiert");

            PropertyDescriptor pIntro = new PropertyDescriptor("introDurationMs", FRadarChart.class);
            pIntro.setDisplayName("Intro-Dauer (ms)");

            PropertyDescriptor pFill = new PropertyDescriptor("fillAlpha", FRadarChart.class);
            pFill.setDisplayName("Fuell-Alpha (0..255)");

            return new PropertyDescriptor[] {
                    pModel, pGrid, pRings, pLabels, pLegend, pGlow, pAnim, pIntro, pFill
            };
        } catch (IntrospectionException e) {
            return null; // Introspection uebernimmt
        }
    }

    @Override
    public Image getIcon(int iconKind) {
        switch (iconKind) {
            case ICON_COLOR_16x16:
            case ICON_MONO_16x16:
                return paintIcon(16);
            case ICON_COLOR_32x32:
            case ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return null;
        }
    }

    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);
            float d = dim;

            // Dunkler Glas-Kartenhintergrund
            RoundRectangle2D card = new RoundRectangle2D.Float(
                    0.5f, 0.5f, d - 1f, d - 1f, d * 0.28f, d * 0.28f);
            g2.setColor(new Color(0x12141E));
            g2.fill(card);
            g2.setColor(FIconPaint.GLASS_BODY);
            g2.fill(card);

            float cx = d * 0.5f, cy = d * 0.52f, r = d * 0.36f;
            int n = 6;

            // Spinnennetz: 2 Ringe + Strahlen
            g2.setColor(FIconPaint.alpha(FIconPaint.INK, 70));
            g2.setStroke(new BasicStroke(Math.max(0.6f, d * 0.03f)));
            for (int ring = 1; ring <= 2; ring++) {
                float rr = r * ring / 2f;
                Path2D.Float p = new Path2D.Float();
                for (int i = 0; i < n; i++) {
                    double a = -Math.PI / 2 + Math.PI * 2 * i / n;
                    float x = cx + (float) (rr * Math.cos(a));
                    float y = cy + (float) (rr * Math.sin(a));
                    if (i == 0) {
                        p.moveTo(x, y);
                    } else {
                        p.lineTo(x, y);
                    }
                }
                p.closePath();
                g2.draw(p);
            }
            for (int i = 0; i < n; i++) {
                double a = -Math.PI / 2 + Math.PI * 2 * i / n;
                g2.drawLine((int) cx, (int) cy,
                        (int) (cx + r * Math.cos(a)),
                        (int) (cy + r * Math.sin(a)));
            }

            // Daten-Polygon (unregelmaessig) mit Liquid-Gradient
            float[] vals = { 0.9f, 0.55f, 0.8f, 0.6f, 0.95f, 0.5f };
            Path2D.Float poly = new Path2D.Float();
            for (int i = 0; i < n; i++) {
                double a = -Math.PI / 2 + Math.PI * 2 * i / n;
                float rr = r * vals[i];
                float x = cx + (float) (rr * Math.cos(a));
                float y = cy + (float) (rr * Math.sin(a));
                if (i == 0) {
                    poly.moveTo(x, y);
                } else {
                    poly.lineTo(x, y);
                }
            }
            poly.closePath();

            g2.setPaint(FIconPaint.liquid(cx - r, cy - r, 2 * r, 2 * r));
            g2.fill(poly);
            FIconPaint.rim(g2, poly, Math.max(1f, d * 0.05f));

            // Vertex-Punkte (nur bei 32er sichtbar sinnvoll)
            if (dim >= 24) {
                g2.setColor(FIconPaint.INK);
                for (int i = 0; i < n; i++) {
                    double a = -Math.PI / 2 + Math.PI * 2 * i / n;
                    float rr = r * vals[i];
                    float x = cx + (float) (rr * Math.cos(a));
                    float y = cy + (float) (rr * Math.sin(a));
                    g2.fill(new Ellipse2D.Float(x - 1.4f, y - 1.4f, 2.8f, 2.8f));
                }
            }

            // Glasrand um die Karte
            g2.setColor(FIconPaint.GLASS_RIM);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.045f)));
            g2.draw(card);
        } finally {
            g2.dispose();
        }
        return img;
    }
}
