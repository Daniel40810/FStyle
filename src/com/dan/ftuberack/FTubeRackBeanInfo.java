package com.dan.ftuberack;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration für {@link FTubeRack}.
 * Malt ein 16×16 und 32×32 Thumbnail: drei mini Reagenzgläser
 * mit türkis→weinrot Flüssigkeit, Glasrand und Glanz.
 */
public class FTubeRackBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        if (iconKind == BeanInfo.ICON_COLOR_16x16) return paintIcon(16);
        if (iconKind == BeanInfo.ICON_COLOR_32x32) return paintIcon(32);
        return null;
    }

    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Hintergrund
            g2.setColor(new Color(0x12141E));
            g2.fillRect(0, 0, dim, dim);

            // 3 Miniatur-Reagenzgläser
            int n       = 3;
            int pad     = Math.max(1, dim / 10);
            int gap     = Math.max(1, dim / 14);
            int avail   = dim - pad * 2 - gap * (n - 1);
            int tw      = avail / n;
            int th      = dim - pad * 2 - dim / 6;

            double[] fills = {0.75, 0.45, 0.90};
            Color[]  tops  = {new Color(0x00B5AD), new Color(0x1E7AFF), new Color(0xAA3366)};
            Color[]  bots  = {new Color(0x8B0024),  new Color(0xFF6B00), new Color(0x220055)};

            for (int i = 0; i < n; i++) {
                int tx = pad + i * (tw + gap);
                int ty = pad;
                paintMiniTube(g2, tx, ty, tw, th, fills[i], tops[i], bots[i]);
            }

            // Ständer-Sockel
            int baseY = pad + th;
            g2.setColor(new Color(0x1E2232));
            g2.fillRoundRect(pad - 1, baseY, dim - pad * 2 + 2, dim / 6, 2, 2);
            g2.setColor(new Color(0x00B5AD));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(pad - 1, baseY, dim - pad * 2 + 2, dim / 6, 2, 2);

        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paintMiniTube(Graphics2D g2, int tx, int ty, int tw, int th,
                                double fill, Color top, Color bot) {
        // Form
        Area tube = buildMiniTubeArea(tx, ty, tw, th);

        // Schatten
        g2.setColor(new Color(0,0,0,50));
        AffineTransform saved = g2.getTransform();
        g2.translate(1, 1);
        g2.fill(tube);
        g2.setTransform(saved);

        // Glas-Body
        g2.setColor(new Color(180, 220, 255, 25));
        g2.fill(tube);

        // Flüssigkeit (geclippt)
        if (fill > 0) {
            int bottomY = ty + th;
            int surfY   = (int)(bottomY - fill * th);
            Shape clip  = g2.getClip();
            g2.setClip(tube);
            GradientPaint liq = new GradientPaint(0, bottomY, bot, 0, ty, top);
            g2.setPaint(liq);
            g2.fillRect(tx, surfY, tw, bottomY - surfY + 1);
            // Glanz
            g2.setColor(new Color(255,255,255,50));
            g2.fillRect(tx + 1, surfY, Math.max(1, tw/4), bottomY - surfY);
            g2.setClip(clip);
        }

        // Glasrand
        g2.setColor(new Color(140, 200, 255, 160));
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(tube);

        // Mündungsring
        g2.drawOval(tx, ty, tw - 1, Math.max(1, tw/3));
    }

    private Area buildMiniTubeArea(int tx, int ty, int tw, int th) {
        double arc = tw * 0.30;
        RoundRectangle2D rect = new RoundRectangle2D.Double(tx, ty, tw, th - tw/2.0, arc, arc);
        Ellipse2D bottom = new Ellipse2D.Double(tx, ty + th - tw, tw, tw);
        Area area = new Area(rect);
        area.add(new Area(bottom));
        return area;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                namedPD("tubeWidth",      "Rohrbreite (px)"),
                namedPD("tubeHeight",     "Rohrhöhe (px)"),
                namedPD("tubeGap",        "Abstand zwischen Gläsern (px)"),
                namedPD("tiltAngleDeg",   "Hover-Kippwinkel (Grad)"),
                namedPD("overshootFactor","Überschwingfaktor (0.0–0.30)"),
                namedPD("bubblesEnabled", "Blasen aktiv"),
                namedPD("foamEnabled",    "Schaumkrone aktiv"),
                namedPD("tiltEnabled",    "Hover-Kippung aktiv"),
                namedPD("labelVisible",   "Beschriftung anzeigen"),
                namedPD("fitToSize",      "Gläser füllen die Komponente"),
                namedPD("maxFitTubeWidth","Größte Rohrbreite beim Füllen (px)"),
                namedPD("waveSamples",    "Wellensimulations-Punkte"),
                namedPD("backgroundColor","Hintergrundfarbe"),
                namedPD("rackColor",      "Ständer-Farbe"),
                namedPD("rackRimColor",   "Ständer-Rand-Farbe"),
            };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }

    private PropertyDescriptor namedPD(String prop, String display)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(prop, FTubeRack.class);
        pd.setDisplayName(display);
        return pd;
    }
}
