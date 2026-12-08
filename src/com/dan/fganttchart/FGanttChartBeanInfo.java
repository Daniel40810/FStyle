package com.dan.fganttchart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer die NetBeans-Palette: programmatisch gemaltes Icon
 * (drei gestaffelte Timeline-Balken im Tuerkis→Wein-Glas-Look mit Rim).
 */
public class FGanttChartBeanInfo extends SimpleBeanInfo {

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

    private Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float s = size / 32f;

            RoundRectangle2D body = new RoundRectangle2D.Float(
                    1.5f * s, 1.5f * s, 29f * s, 29f * s, 9f * s, 9f * s);
            g.setColor(new Color(0x14, 0x1B, 0x26));
            g.fill(body);

            // Drei Timeline-Balken, gestaffelt
            float[][] bars = {
                    {6, 7, 18},   // x, y-row, width (in 32er-Grid)
                    {11, 14, 15},
                    {8, 21, 20}
            };
            Color[][] cols = {
                    {new Color(0x00, 0xB5, 0xAD), new Color(0x00, 0x6E, 0x6A)},
                    {new Color(0xF2, 0xA6, 0x23), new Color(0xB5, 0x6E, 0x0C)},
                    {new Color(0x8B, 0x00, 0x24), new Color(0x50, 0x00, 0x14)}
            };
            float barH = 4.2f * s;
            for (int i = 0; i < bars.length; i++) {
                float bx = bars[i][0] * s;
                float by = bars[i][1] * s;
                float bw = bars[i][2] * s;
                RoundRectangle2D bar = new RoundRectangle2D.Float(bx, by, bw, barH, 2.5f * s, 2.5f * s);
                g.setPaint(new GradientPaint(0, by, cols[i][0], 0, by + barH, cols[i][1]));
                g.fill(bar);
                g.setColor(new Color(255, 255, 255, 55));
                g.fill(new RoundRectangle2D.Float(bx, by, bw, barH * 0.45f, 2f * s, 2f * s));
            }

            // Heute-Linie
            g.setColor(new Color(0xFF, 0x6B, 0x4A, 220));
            g.setStroke(new BasicStroke(Math.max(1f, 1.4f * s)));
            g.drawLine((int) (20 * s), (int) (5 * s), (int) (20 * s), (int) (27 * s));

            // Meilenstein-Raute
            float mcx = 27 * s, mcy = 16 * s, mr = 2.4f * s;
            Path2D dia = new Path2D.Float();
            dia.moveTo(mcx, mcy - mr);
            dia.lineTo(mcx + mr, mcy);
            dia.lineTo(mcx, mcy + mr);
            dia.lineTo(mcx - mr, mcy);
            dia.closePath();
            g.setColor(new Color(0xC8, 0x9B, 0xFF));
            g.fill(dia);

            // Glas-Rim
            g.setColor(new Color(180, 225, 255, 200));
            g.setStroke(new BasicStroke(Math.max(1f, 1.6f * s)));
            g.draw(body);
        } finally {
            g.dispose();
        }
        return img;
    }
}
