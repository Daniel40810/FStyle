package com.dan.fmobiletree;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration für {@link FMobileTree}.
 * Malt ein Miniatur-Calder-Mobile: Anker oben, Balken, drei Knotenkugeln.
 */
public class FMobileTreeBeanInfo extends SimpleBeanInfo {

    @Override public Image getIcon(int iconKind) {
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

            int cx = dim / 2;
            int anchorY = dim / 7;
            int beamY   = (int)(dim * 0.38);
            int nodeY   = (int)(dim * 0.68);
            int beamHalf = (int)(dim * 0.38);
            int bThick   = Math.max(2, dim / 8);

            // Anker-Linie
            g2.setColor(new Color(0x00B5AD));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx - dim/5, anchorY, cx + dim/5, anchorY);
            g2.drawLine(cx, anchorY, cx, beamY);

            // Balken
            GradientPaint bp = new GradientPaint(cx, beamY-bThick/2, new Color(0x2A3C50),
                                                  cx, beamY+bThick/2, new Color(0x12141E));
            g2.setPaint(bp);
            g2.fillRoundRect(cx - beamHalf, beamY - bThick/2, beamHalf*2, bThick, 2, 2);
            g2.setColor(new Color(0x00B5AD, true) {{ }});
            g2.setColor(new Color(0,181,173,100));
            g2.setStroke(new BasicStroke(0.7f));
            g2.drawRoundRect(cx - beamHalf, beamY - bThick/2, beamHalf*2, bThick, 2, 2);

            // Fäden zu 3 Knoten
            int[] nodeX = {cx - beamHalf + beamHalf/3, cx, cx + beamHalf - beamHalf/3};
            Color[] cols = {new Color(0x00B5AD), new Color(0xFF6B6B), new Color(0xFFD166)};
            g2.setColor(new Color(0x334455));
            g2.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int nx : nodeX) g2.drawLine(nx, beamY + bThick/2, nx, nodeY);

            // Knoten-Kugeln
            int nr = Math.max(3, dim / 6);
            for (int i = 0; i < 3; i++) {
                int nx = nodeX[i];
                GradientPaint np = new GradientPaint(
                    nx-nr, nodeY-nr, FColors.lighten(cols[i], 0.25f),
                    nx+nr, nodeY+nr, FColors.darken(cols[i], 0.35f));
                g2.setPaint(np);
                g2.fillOval(nx-nr, nodeY-nr, nr*2, nr*2);
                // Glas-Body
                g2.setColor(new Color(180,220,255,22));
                g2.fillOval(nx-nr, nodeY-nr, nr*2, nr*2);
                // Rand
                g2.setColor(new Color(140,200,255,140));
                g2.setStroke(new BasicStroke(0.7f));
                g2.drawOval(nx-nr, nodeY-nr, nr*2, nr*2);
                // Glanz
                Shape clip = g2.getClip();
                g2.setClip(new Ellipse2D.Float(nx-nr, nodeY-nr, nr*2, nr*2));
                g2.setColor(new Color(255,255,255,80));
                g2.fillOval(nx-nr+1, nodeY-nr+1, nr, nr/2+nr/3);
                g2.setClip(clip);
            }

        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                pd("leafRadius",       "Blatt-Knotenradius (px)"),
                pd("innerRadius",      "Innen-Knotenradius (px)"),
                pd("beamThickness",    "Balkendicke (px)"),
                pd("levelSpacing",     "Vertikaler Ebenenabstand (px)"),
                pd("maxBeamHalf",      "Max. Balken-Halbbreite (px)"),
                pd("minBeamHalf",      "Min. Balken-Halbbreite (px)"),
                pd("torsionStiffness", "Federsteifigkeit"),
                pd("torsionDamping",   "Dämpfung (0.5–0.99)"),
                pd("expandImpulse",    "Aufklapp-Impuls (rad)"),
                pd("glowLayers",       "Glow-Schichten"),
                pd("showValues",       "Werte anzeigen"),
                pd("curvedThreads",    "Gebogene Fäden"),
                pd("beamLengthScale",  "Balken-Gewichtsskalierung"),
                pd("threadWidth",      "Fadenbreite (px)"),
                pd("labelFontSize",    "Label-Schriftgröße"),
                pd("backgroundColor",  "Hintergrundfarbe"),
                pd("anchorColor",      "Anker-Farbe"),
                pd("beamRimColor",     "Balken-Randfarbe"),
            };
        } catch (IntrospectionException e) { return new PropertyDescriptor[0]; }
    }

    private PropertyDescriptor pd(String prop, String display) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(prop, FMobileTree.class);
        d.setDisplayName(display);
        return d;
    }
}

// Kleiner Helfer, da FColors-Import nicht im BeanInfo-Paket erwünscht
class FColors {
    static java.awt.Color lighten(java.awt.Color c, float amt) {
        int r = Math.min(255, c.getRed()   + (int)(amt*255));
        int g = Math.min(255, c.getGreen() + (int)(amt*255));
        int b = Math.min(255, c.getBlue()  + (int)(amt*255));
        return new java.awt.Color(r,g,b,c.getAlpha());
    }
    static java.awt.Color darken(java.awt.Color c, float amt) {
        int r = Math.max(0, c.getRed()   - (int)(amt*255));
        int g = Math.max(0, c.getGreen() - (int)(amt*255));
        int b = Math.max(0, c.getBlue()  - (int)(amt*255));
        return new java.awt.Color(r,g,b,c.getAlpha());
    }
}
