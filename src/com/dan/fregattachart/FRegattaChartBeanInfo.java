package com.dan.fregattachart;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

/**
 * Palette-Icon für {@link FRegattaChart} — vollständig gemalt (keine externen Assets):
 * dunkler Glaskörper, Türkis→Weinrot-Gradient im Segel, Wasserlinie mit Kielwasser.
 */
public class FRegattaChartBeanInfo extends SimpleBeanInfo {

    private static final Color INK = new Color(0x12, 0x14, 0x1E);
    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color WATER = new Color(0x1B, 0x35, 0x44);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float s = size;

        // Glaskörper
        g2.setColor(INK);
        g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.16f, s * 0.16f));

        // Wasser mit Wellenkante
        GeneralPath sea = new GeneralPath();
        sea.moveTo(0, s * 0.66f);
        sea.quadTo(s * 0.25f, s * 0.60f, s * 0.5f, s * 0.66f);
        sea.quadTo(s * 0.75f, s * 0.72f, s, s * 0.64f);
        sea.lineTo(s, s);
        sea.lineTo(0, s);
        sea.closePath();
        g2.setColor(WATER);
        g2.fill(sea);

        // Kielwasser
        g2.setColor(new Color(0x4F, 0x8E, 0x9E, 170));
        g2.fill(new Ellipse2D.Float(s * 0.06f, s * 0.72f, s * 0.52f, s * 0.09f));

        // Segel: gebauchtes Dreieck mit Türkis -> Weinrot
        GeneralPath sail = new GeneralPath();
        sail.moveTo(s * 0.62f, s * 0.14f);
        sail.quadTo(s * 0.86f, s * 0.42f, s * 0.70f, s * 0.62f);
        sail.lineTo(s * 0.34f, s * 0.62f);
        sail.quadTo(s * 0.50f, s * 0.38f, s * 0.62f, s * 0.14f);
        sail.closePath();
        g2.setPaint(new GradientPaint(s * 0.34f, s * 0.14f, TURQUOISE, s * 0.86f, s * 0.62f, WINE));
        g2.fill(sail);

        // Mast + Rumpf
        g2.setColor(new Color(0xE6, 0xEC, 0xF2, 210));
        g2.fillRect(Math.round(s * 0.60f), Math.round(s * 0.13f), Math.max(1, Math.round(s * 0.045f)),
                Math.round(s * 0.52f));
        GeneralPath hull = new GeneralPath();
        hull.moveTo(s * 0.20f, s * 0.64f);
        hull.lineTo(s * 0.84f, s * 0.64f);
        hull.lineTo(s * 0.66f, s * 0.79f);
        hull.lineTo(s * 0.30f, s * 0.79f);
        hull.closePath();
        g2.setPaint(new GradientPaint(s * 0.2f, s * 0.64f, TURQUOISE, s * 0.84f, s * 0.79f, WINE));
        g2.fill(hull);

        // Glanzkante
        g2.setColor(new Color(255, 255, 255, 55));
        g2.drawLine(Math.round(s * 0.20f), Math.round(s * 0.65f),
                Math.round(s * 0.84f), Math.round(s * 0.65f));

        g2.dispose();
        return img;
    }
}
