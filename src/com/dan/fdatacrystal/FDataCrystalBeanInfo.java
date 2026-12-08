package com.dan.fdatacrystal;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten für {@link FDataCrystal}: programmatisch gemaltes Icon (16×16 und
 * 32×32), ohne Bild-Asset — ein facettierter Edelstein im Türkis→Wein-Verlauf auf dunklem Grund.
 */
public class FDataCrystalBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        switch (iconKind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paintIcon(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return null;
        }
    }

    private Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Dunkler Laborhintergrund
        g.setColor(new Color(0x10, 0x16, 0x1E));
        g.fillRect(0, 0, size, size);

        float cx = size / 2f;
        float girdleY = size * 0.5f;
        float topY = size * 0.2f;
        float tipY = size * 0.86f;
        float halfW = size * 0.30f;
        float tableW = size * 0.15f;

        // Edelstein-Silhouette (Krone + Pavillon)
        GeneralPath gem = new GeneralPath();
        gem.moveTo(cx - tableW, topY);
        gem.lineTo(cx + tableW, topY);
        gem.lineTo(cx + halfW, girdleY);
        gem.lineTo(cx, tipY);
        gem.lineTo(cx - halfW, girdleY);
        gem.closePath();

        g.setPaint(new GradientPaint(0, topY, new Color(0x00, 0xB5, 0xAD),
                0, tipY, new Color(0x8B, 0x00, 0x24)));
        g.fill(gem);

        // Facetten-Kanten (Glanzlinien)
        g.setColor(new Color(255, 255, 255, 150));
        g.drawLine((int) (cx - tableW), (int) topY, (int) (cx - halfW), (int) girdleY);
        g.drawLine((int) (cx + tableW), (int) topY, (int) (cx + halfW), (int) girdleY);
        g.drawLine((int) (cx - halfW), (int) girdleY, (int) cx, (int) tipY);
        g.drawLine((int) (cx + halfW), (int) girdleY, (int) cx, (int) tipY);
        g.drawLine((int) (cx - tableW), (int) topY, (int) cx, (int) tipY);

        // Tafel-Glanzpunkt
        g.setColor(new Color(255, 255, 255, 200));
        g.fillOval((int) (cx - tableW * 0.5f), (int) (topY + size * 0.03f),
                Math.max(1, (int) (tableW * 0.6f)), Math.max(1, (int) (size * 0.05f)));

        g.dispose();
        return img;
    }
}
