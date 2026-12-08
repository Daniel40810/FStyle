package com.dan.fheatmapscale;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration fuer FAnimatedHeatmapScale.
 * Icon vollstaendig programmatisch gemalt (kein PNG-Asset):
 * vertikale Heatmap-Rampe im Glas-Look mit Indikator-Nadel.
 */
public class FAnimatedHeatmapScaleBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FAnimatedHeatmapScale.class);
        bd.setDisplayName("FAnimatedHeatmapScale");
        bd.setShortDescription("Animierte Heatmap-Farbskala im Laboratory-Dark-Look "
                + "(Palette aus COLOR_ADMIN, Easing-Nadel, Glas-Optik)");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor orientation =
                    new PropertyDescriptor("orientation", FAnimatedHeatmapScale.class);
            orientation.setDisplayName("Ausrichtung");
            orientation.setShortDescription("Vertikal (Karten-Legende) oder horizontal (Toolbar)");

            PropertyDescriptor value =
                    new PropertyDescriptor("value", FAnimatedHeatmapScale.class);
            value.setDisplayName("Wert");
            value.setShortDescription("Aktueller Realwert; Nadel animiert zur Position");

            PropertyDescriptor tickCount =
                    new PropertyDescriptor("tickCount", FAnimatedHeatmapScale.class);
            tickCount.setDisplayName("Ticks");
            tickCount.setShortDescription("Anzahl der Skalenstriche (min. 2)");

            PropertyDescriptor showLabels =
                    new PropertyDescriptor("showLabels", FAnimatedHeatmapScale.class);
            showLabels.setDisplayName("Labels anzeigen");

            PropertyDescriptor showValuePill =
                    new PropertyDescriptor("showValuePill", FAnimatedHeatmapScale.class);
            showValuePill.setDisplayName("Werte-Pill anzeigen");
            showValuePill.setShortDescription("Aktueller Wert als Glas-Pill neben der Nadel");

            PropertyDescriptor animated =
                    new PropertyDescriptor("animated", FAnimatedHeatmapScale.class);
            animated.setDisplayName("Animiert");

            PropertyDescriptor active =
                    new PropertyDescriptor("active", FAnimatedHeatmapScale.class);
            active.setDisplayName("Aktiv (Puls)");
            active.setShortDescription("Dauerhafter Glow-Puls an der Nadel");

            PropertyDescriptor barThickness =
                    new PropertyDescriptor("barThickness", FAnimatedHeatmapScale.class);
            barThickness.setDisplayName("Balkendicke");

            PropertyDescriptor keyIncrement =
                    new PropertyDescriptor("keyIncrement", FAnimatedHeatmapScale.class);
            keyIncrement.setDisplayName("Tasten-Schrittweite");
            keyIncrement.setShortDescription("Anteil 0..1 pro Pfeiltasten-Druck");

            PropertyDescriptor needleColor =
                    new PropertyDescriptor("needleColor", FAnimatedHeatmapScale.class);
            needleColor.setDisplayName("Nadelfarbe");

            return new PropertyDescriptor[]{
                    orientation, value, tickCount, showLabels, showValuePill,
                    animated, active, barThickness, keyIncrement, needleColor
            };
        } catch (IntrospectionException ex) {
            return null;
        }
    }

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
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

    /**
     * Malt das Palette-Icon: Glas-Kachel mit vertikaler Heatmap-Rampe
     * (Tuerkis unten -> Wein oben via FIconPaint.liquid) und Nadel-Dreieck.
     */
    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);

            float d = dim;
            float pad = d * 0.08f;

            // 1) Glas-Kachel als Hintergrund
            RoundRectangle2D tile = new RoundRectangle2D.Float(
                    pad, pad, d - 2 * pad, d - 2 * pad, d * 0.28f, d * 0.28f);
            g2.setColor(FIconPaint.GLASS_BODY);
            g2.fill(tile);

            // 2) Heatmap-Balken: 3-Stop-Rampe Tuerkis -> Gelbgruen -> Wein
            float barW = d * 0.30f;
            float barX = d * 0.24f;
            float barY = pad + d * 0.10f;
            float barH = d - 2 * pad - d * 0.20f;
            RoundRectangle2D barShape = new RoundRectangle2D.Float(
                    barX, barY, barW, barH, d * 0.12f, d * 0.12f);

            g2.setPaint(new LinearGradientPaint(
                    barX, barY + barH, barX, barY,
                    new float[]{0f, 0.5f, 1f},
                    new Color[]{FIconPaint.TURQUOISE,
                            new Color(0xC8, 0xD4, 0x30),
                            FIconPaint.WINE_RED}));
            g2.fill(barShape);

            // 3) Glanzstreifen entlang der linken Balkenkante (geclippt)
            java.awt.Shape oldClip = g2.getClip();
            g2.clip(barShape);
            FIconPaint.shine(g2, barX, barY, barW * 0.5f, barH);
            g2.setClip(oldClip);

            // 4) Glasrand um den Balken
            FIconPaint.rim(g2, barShape, Math.max(1f, d * 0.05f));

            // 5) Nadel: Querlinie + Dreieck rechts, zeigt in den Balken
            float ny = barY + barH * 0.38f;
            g2.setColor(FIconPaint.INK);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.06f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) (barX + 1), (int) ny, (int) (barX + barW - 1), (int) ny);

            float ts = d * 0.14f;
            float tx = barX + barW + d * 0.05f;
            Path2D tri = new Path2D.Float();
            tri.moveTo(tx + ts, ny - ts);
            tri.lineTo(tx + ts, ny + ts);
            tri.lineTo(tx, ny);
            tri.closePath();
            g2.setColor(FIconPaint.INK);
            g2.fill(tri);

            // 6) Zwei kleine Tick-Punkte rechts unter der Nadel
            g2.setColor(FIconPaint.alpha(FIconPaint.INK, 130));
            float dot = Math.max(1f, d * 0.06f);
            g2.fillOval((int) (tx + ts * 0.4f), (int) (barY + barH * 0.68f), (int) dot, (int) dot);
            g2.fillOval((int) (tx + ts * 0.4f), (int) (barY + barH * 0.88f), (int) dot, (int) dot);

            // 7) Glasrand um die Kachel
            FIconPaint.rim(g2, tile, Math.max(1f, d * 0.045f));
        } finally {
            g2.dispose();
        }
        return img;
    }
}
