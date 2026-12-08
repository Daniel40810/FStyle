package com.dan.fflowfunnel;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration für {@link FFlowFunnel}.
 * Malt einen Miniatur-Trichter mit 3 Kammern und Partikelstrom.
 */
public class FFlowFunnelBeanInfo extends SimpleBeanInfo {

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
            int pad = dim / 8;

            // 3 Kammern (Trapeze)
            int[] topWidths    = {dim - pad*2, dim - pad*3, dim - pad*4};
            int[] botWidths    = {dim - pad*3, dim - pad*4, dim - pad*5};
            int[] chamberH     = {dim/5, dim/5, dim/5};
            Color[] cols       = {new Color(0x00B5AD), new Color(0x55AAFF), new Color(0xFF6B6B)};
            int[] startY       = {pad, pad + dim/5 + dim/12, pad + (dim/5 + dim/12)*2};

            for (int i = 0; i < 3; i++) {
                int tw = topWidths[i], bw = botWidths[i];
                int ty = startY[i], by = ty + chamberH[i];

                Path2D trap = new Path2D.Float();
                trap.moveTo(cx - tw/2f, ty);
                trap.lineTo(cx + tw/2f, ty);
                trap.lineTo(cx + bw/2f, by);
                trap.lineTo(cx - bw/2f, by);
                trap.closePath();

                // Füllung
                g2.setColor(new Color(cols[i].getRed(), cols[i].getGreen(), cols[i].getBlue(), 45));
                g2.fill(trap);
                // Glasrand
                g2.setColor(new Color(140,200,255,130));
                g2.setStroke(new BasicStroke(0.8f));
                g2.draw(trap);

                // Glanz
                g2.setColor(new Color(255,255,255,40));
                g2.fillRect(cx - tw/2 + 1, ty, tw/5, chamberH[i]/2);

                // Verengung (Hals)
                if (i < 2) {
                    int neckW = dim/7;
                    g2.setColor(new Color(0x334455));
                    g2.fillRect(cx - neckW/2, by, neckW, dim/12);
                    g2.setColor(new Color(0,181,173,90));
                    g2.setStroke(new BasicStroke(0.6f));
                    g2.drawRect(cx - neckW/2, by, neckW, dim/12);
                }
            }

            // Partikel
            float[][] pts = {{cx-2f,pad+3},{cx+3f,pad+8},{cx-4f,pad+12},
                             {cx+1f,startY[1]+4},{cx-3f,startY[1]+9}};
            Color[] pcols = {new Color(0x00B5AD),new Color(0x55AAFF),new Color(0x00B5AD),
                             new Color(0x55AAFF),new Color(0xFF6B6B)};
            for (int k=0; k<pts.length; k++) {
                int pr = dim/16+1;
                g2.setColor(new Color(pcols[k].getRed(),pcols[k].getGreen(),pcols[k].getBlue(),180));
                g2.fillOval((int)(pts[k][0]-pr),(int)(pts[k][1]-pr),pr*2,pr*2);
            }

            // Abbruch-Tropfen
            g2.setColor(new Color(0x8B0024));
            int dr = dim/14+1;
            g2.fillOval(cx + topWidths[1]/2 + 1, startY[1] + chamberH[1]/2, dr, dr);

        } finally { g2.dispose(); }
        return img;
    }

    @Override public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                pd("chamberWidth",      "Kammerbreite (px)"),
                pd("chamberHeight",     "Kammerhöhe (px)"),
                pd("neckHeight",        "Verengungshöhe (px)"),
                pd("neckMinWidth",      "Mindest-Verengungsbreite (px)"),
                pd("particleRadius",    "Partikelgröße (px)"),
                pd("maxParticles",      "Max. Partikel"),
                pd("particleSpeed",     "Partikelgeschwindigkeit"),
                pd("particleSpawnRate", "Spawn-Rate (0–1)"),
                pd("dropSpawnRate",     "Abbruch-Tropfen-Rate (0–1)"),
                pd("glowLayers",        "Glow-Schichten"),
                pd("wallThickness",     "Wandstärke (px)"),
                pd("showLabels",        "Beschriftung anzeigen"),
                pd("showValues",        "Werte anzeigen"),
                pd("showConversion",    "Konversionsrate anzeigen"),
                pd("showDrops",         "Abbruch-Tropfen anzeigen"),
                pd("funnelOrientation", "Ausrichtung"),
                pd("backgroundColor",  "Hintergrundfarbe"),
                pd("chamberRimColor",  "Kammerrand-Farbe"),
                pd("dropColor",        "Abbruch-Tropfen-Farbe"),
            };
        } catch (IntrospectionException e) { return new PropertyDescriptor[0]; }
    }

    private PropertyDescriptor pd(String prop, String display) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(prop, FFlowFunnel.class);
        d.setDisplayName(display);
        return d;
    }
}
