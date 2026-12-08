package com.dan.ftimeline;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

/** Palette-Icon: horizontale Achse mit einem Pin-Marker und einem Perioden-Balken. */
public class FTimelineViewerBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        return paintIcon(dim);
    }

    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float s = dim / 16f;

        Color turquoise = new Color(0x00, 0xB5, 0xAD);
        Color wine = new Color(0x8B, 0x00, 0x24);
        Color gold = new Color(0xFF, 0xC1, 0x07);

        // Achse
        g2.setColor(new Color(140, 200, 255, 200));
        g2.setStroke(new BasicStroke(1.3f * s));
        g2.draw(new Line2D.Float(1.5f * s, 9f * s, 14.5f * s, 9f * s));

        // Perioden-Balken unterhalb der Achse
        RoundRectangle2D band = new RoundRectangle2D.Float(3f * s, 10.5f * s, 6f * s, 2.6f * s, 1.6f * s, 1.6f * s);
        g2.setPaint(new GradientPaint(0, 10.5f * s, turquoise, 0, 13.1f * s, wine));
        g2.fill(band);

        // Stem + Meilenstein-Diamant oberhalb der Achse
        g2.setColor(new Color(140, 200, 255, 200));
        g2.draw(new Line2D.Float(11f * s, 9f * s, 11f * s, 6f * s));
        Path2D diamond = new Path2D.Float();
        float cx = 11f * s, cy = 4.3f * s, r = 2.1f * s;
        diamond.moveTo(cx, cy - r); diamond.lineTo(cx + r, cy); diamond.lineTo(cx, cy + r); diamond.lineTo(cx - r, cy); diamond.closePath();
        g2.setPaint(new GradientPaint(0, cy - r, gold, 0, cy + r, new Color(0xB8, 0x86, 0x0B)));
        g2.fill(diamond);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(0.8f * s));
        g2.draw(diamond);

        // kleiner Punkt-Marker weiter links
        g2.setColor(new Color(140, 200, 255, 200));
        g2.draw(new Line2D.Float(4.5f * s, 9f * s, 4.5f * s, 7f * s));
        g2.setPaint(new GradientPaint(0, 5.2f * s, turquoise, 0, 7.2f * s, new Color(0x00, 0x84, 0x7D)));
        g2.fill(new Ellipse2D.Float(3.5f * s, 5.2f * s, 2f * s, 2f * s));

        g2.dispose();
        return img;
    }
}
