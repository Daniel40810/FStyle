package com.dan.flistbox;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FListBox} mit programmatisch gemaltem Palette-Icon
 * (keine Bild-Assets). Zeigt drei Zeilen, die mittlere selektiert
 * (Türkis&rarr;Weinrot-Glas mit Akzent-Balken).
 *
 * @author com.dan
 */
public class FListBoxBeanInfo extends SimpleBeanInfo {

    private static final Color BG     = new Color(0x12, 0x14, 0x1E);
    private static final Color SURF   = new Color(0x1B, 0x25, 0x30);
    private static final Color TURQ   = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE   = new Color(0x8B, 0x00, 0x24);
    private static final Color RIM    = new Color(140, 200, 255, 170);
    private static final Color ROW    = new Color(180, 210, 235, 70);

    @Override
    public java.awt.Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paint(32);
            default:
                return null;
        }
    }

    private BufferedImage paint(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float pad = s * 0.10f;
            float w = s - 2 * pad, h = s - 2 * pad;
            float r = s * 0.18f;

            // Außenfläche
            g.setColor(BG);
            g.fill(new RoundRectangle2D.Float(0, 0, s, s, r, r));
            g.setColor(SURF);
            g.fill(new RoundRectangle2D.Float(pad, pad, w, h, r, r));

            // drei Zeilen
            int rows = 3;
            float gap = h * 0.10f;
            float rowH = (h - (rows + 1) * gap) / rows;
            float rx = pad + gap;
            float rw = w - 2 * gap;
            float rr = Math.max(2f, rowH * 0.35f);

            for (int i = 0; i < rows; i++) {
                float ry = pad + gap + i * (rowH + gap);
                if (i == 1) {
                    // selektierte Zeile: Glas-Füllung + Rim + Akzent-Balken
                    g.setPaint(new GradientPaint(rx, ry, mix(TURQ, 150), rx, ry + rowH, mix(WINE, 150)));
                    g.fill(new RoundRectangle2D.Float(rx, ry, rw, rowH, rr, rr));
                    g.setColor(RIM);
                    g.setStroke(new BasicStroke(Math.max(1f, s / 22f)));
                    g.draw(new RoundRectangle2D.Float(rx, ry, rw, rowH, rr, rr));
                    // Akzent-Balken links
                    float bw = Math.max(1.5f, s * 0.06f);
                    g.setPaint(new GradientPaint(rx, ry, WINE, rx, ry + rowH, TURQ));
                    g.fill(new RoundRectangle2D.Float(rx + 1.5f, ry + 1.5f, bw, rowH - 3f, bw, bw));
                } else {
                    g.setColor(ROW);
                    g.fill(new RoundRectangle2D.Float(rx, ry, rw, rowH, rr, rr));
                }
            }
        } finally {
            g.dispose();
        }
        return img;
    }

    private static Color mix(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }
}
