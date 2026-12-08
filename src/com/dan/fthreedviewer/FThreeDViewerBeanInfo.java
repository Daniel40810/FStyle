package com.dan.fthreedviewer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FThreeDViewerBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(0x12, 0x14, 0x1E));
        g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size * 0.15f, size * 0.15f));

        // Boden-Ellipse
        g2.setColor(new Color(0x1B, 0x25, 0x30));
        g2.fill(new Ellipse2D.Float(size * 0.1f, size * 0.68f, size * 0.8f, size * 0.18f));

        // Kugel mit Verlauf (Türkis -> Weinrot), Glanzpunkt
        float d = size * 0.62f;
        float x = (size - d) / 2f;
        float y = size * 0.14f;
        g2.setPaint(new GradientPaint(x, y, new Color(0x00, 0xB5, 0xAD), x + d, y + d, new Color(0x8B, 0x00, 0x24)));
        g2.fill(new Ellipse2D.Float(x, y, d, d));
        g2.setColor(new Color(255, 255, 255, 160));
        g2.fill(new Ellipse2D.Float(x + d * 0.22f, y + d * 0.18f, d * 0.22f, d * 0.16f));

        g2.dispose();
        return img;
    }
}
