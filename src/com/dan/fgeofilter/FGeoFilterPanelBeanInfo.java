package com.dan.fgeofilter;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten für {@link FGeoFilterPanel}. Icon vollständig
 * programmatisch gemalt (kein PNG-Asset): Glaskachel mit Rechteck, Radius-
 * Kreis und Polygon-Eckpunkten im Türkis→Weinrot-Verlauf.
 */
public class FGeoFilterPanelBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        return paintIcon(dim);
    }

    private BufferedImage paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float d = dim;
            Color turquoise = new Color(0x00, 0xB5, 0xAD);
            Color wine = new Color(0x8B, 0x00, 0x24);
            Color rim = new Color(140, 200, 255, 170);
            Color ink = new Color(0xEA, 0xFB, 0xFF);

            // Glaskachel-Hintergrund
            RoundRectangle2D.Float tile = new RoundRectangle2D.Float(
                    d * 0.04f, d * 0.04f, d * 0.92f, d * 0.92f, d * 0.22f, d * 0.22f);
            g2.setPaint(new GradientPaint(0, 0, turquoise, d, d, wine));
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.20f));
            g2.fill(tile);
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 1f));
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.045f)));
            g2.setColor(rim);
            g2.draw(tile);

            // Rechteck-Filter (oben links)
            float rx = d * 0.16f, ry = d * 0.16f, rw = d * 0.34f, rh = d * 0.28f;
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.05f)));
            g2.setColor(ink);
            g2.drawRoundRect((int) rx, (int) ry, (int) rw, (int) rh, (int) (d * 0.06f), (int) (d * 0.06f));

            // Radius-Kreis (unten links)
            float cx = d * 0.32f, cy = d * 0.68f, cr = d * 0.16f;
            g2.setColor(turquoise);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.045f)));
            g2.draw(new Ellipse2D.Float(cx - cr, cy - cr, cr * 2, cr * 2));
            g2.fill(new Ellipse2D.Float(cx - d * 0.025f, cy - d * 0.025f, d * 0.05f, d * 0.05f));

            // Polygon-Eckpunkte (rechts)
            float px1x = d * 0.62f, px1y = d * 0.22f;
            float px2x = d * 0.90f, px2y = d * 0.40f;
            float px3x = d * 0.80f, px3y = d * 0.72f;
            float px4x = d * 0.58f, px4y = d * 0.60f;
            Path2D.Float poly = new Path2D.Float();
            poly.moveTo(px1x, px1y);
            poly.lineTo(px2x, px2y);
            poly.lineTo(px3x, px3y);
            poly.lineTo(px4x, px4y);
            poly.closePath();
            g2.setColor(new Color(wine.getRed(), wine.getGreen(), wine.getBlue(), 90));
            g2.fill(poly);
            g2.setColor(wine);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.04f)));
            g2.draw(poly);
            for (float[] p : new float[][]{{px1x, px1y}, {px2x, px2y}, {px3x, px3y}, {px4x, px4y}}) {
                g2.fill(new Ellipse2D.Float(p[0] - d * 0.03f, p[1] - d * 0.03f, d * 0.06f, d * 0.06f));
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor mode = new PropertyDescriptor("filterMode", FGeoFilterPanel.class);
            mode.setDisplayName("Filtertyp");
            mode.setShortDescription("Rechteck, Radius oder Polygon");

            PropertyDescriptor geomCol = new PropertyDescriptor("geometryColumnName", FGeoFilterPanel.class);
            geomCol.setDisplayName("Geometriespalte");
            geomCol.setShortDescription("Spaltenname für die generierte WHERE-Klausel");

            PropertyDescriptor liquidTop = new PropertyDescriptor("liquidColorTop", FGeoFilterPanel.class);
            liquidTop.setDisplayName("Akzentfarbe oben");

            PropertyDescriptor liquidBottom = new PropertyDescriptor("liquidColorBottom", FGeoFilterPanel.class);
            liquidBottom.setDisplayName("Akzentfarbe unten");

            PropertyDescriptor themeAware = new PropertyDescriptor("themeAware", FGeoFilterPanel.class);
            themeAware.setDisplayName("Theme-gebunden");
            themeAware.setShortDescription("Farben automatisch aus FTheme übernehmen");

            return new PropertyDescriptor[]{mode, geomCol, liquidTop, liquidBottom, themeAware};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
