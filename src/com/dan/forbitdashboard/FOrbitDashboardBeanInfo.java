package com.dan.forbitdashboard;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration für {@link FOrbitDashboard}.
 * Malt einen Stern mit zwei Planeten-Orbits.
 */
public class FOrbitDashboardBeanInfo extends SimpleBeanInfo {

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

            // Hintergrund (Weltraum)
            g2.setColor(new Color(0x0A0C14));
            g2.fillRect(0, 0, dim, dim);

            // Hintergrundsterne
            int[][] starPoints = {{2,3},{12,2},{5,11},{13,9},{3,13},{10,14},{15,5},{7,15}};
            g2.setColor(new Color(255,255,255,120));
            for (int[] sp : starPoints) {
                if (sp[0] < dim && sp[1] < dim) {
                    g2.fillRect(sp[0]*dim/16, sp[1]*dim/16, 1, 1);
                }
            }

            int cx = dim/2, cy = dim/2;

            // Orbit-Ringe (gestrichelt)
            float[] dash = {2f, 3f};
            g2.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, dash, 0f));
            g2.setColor(new Color(0x1A2040));

            int r1 = dim/5, r2 = (int)(dim/2.8);
            g2.drawOval(cx-r1, cy-r1, r1*2, r1*2);
            g2.drawOval(cx-r2, cy-r2, r2*2, r2*2);

            // Trails (vereinfacht: gebogene Bögen)
            g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0x00B5AD));
            g2.drawArc(cx-r1, cy-r1, r1*2, r1*2, 20, 220);
            g2.setColor(new Color(0xFF6B6B));
            g2.drawArc(cx-r2, cy-r2, r2*2, r2*2, 150, 180);

            // Zentralstern (Glow)
            int sr = Math.max(3, dim/6);
            g2.setColor(new Color(0x00B5AD, true) {
                { }
                @Override public int getAlpha() { return 40; }
            });
            // vereinfacht: zwei überlagerte Kreise
            g2.setColor(new Color(0, 181, 173, 35));
            g2.fillOval(cx-sr-3, cy-sr-3, (sr+3)*2, (sr+3)*2);

            GradientPaint starGrad = new GradientPaint(
                cx-sr, cy-sr, new Color(0x55EEDD),
                cx+sr, cy+sr, new Color(0x8B0024));
            g2.setPaint(starGrad);
            g2.fillOval(cx-sr, cy-sr, sr*2, sr*2);
            g2.setColor(new Color(140,200,255,140));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawOval(cx-sr, cy-sr, sr*2, sr*2);

            // Planet 1 (kleiner, innen)
            int p1r = Math.max(2, dim/9);
            int p1x = cx, p1y = cy - r1;
            GradientPaint p1g = new GradientPaint(p1x-p1r, p1y-p1r, new Color(0x55AAFF), p1x+p1r, p1y+p1r, new Color(0x001060));
            g2.setPaint(p1g);
            g2.fillOval(p1x-p1r, p1y-p1r, p1r*2, p1r*2);
            g2.setColor(new Color(140,200,255,120));
            g2.setStroke(new BasicStroke(0.6f));
            g2.drawOval(p1x-p1r, p1y-p1r, p1r*2, p1r*2);

            // Planet 2 (größer, außen)
            int p2r = Math.max(3, dim/7);
            int p2x = (int)(cx + r2 * Math.cos(Math.toRadians(200)));
            int p2y = (int)(cy + r2 * Math.sin(Math.toRadians(200)));
            GradientPaint p2g = new GradientPaint(p2x-p2r, p2y-p2r, new Color(0xFF9966), p2x+p2r, p2y+p2r, new Color(0x663300));
            g2.setPaint(p2g);
            g2.fillOval(p2x-p2r, p2y-p2r, p2r*2, p2r*2);
            g2.setColor(new Color(140,200,255,120));
            g2.setStroke(new BasicStroke(0.6f));
            g2.drawOval(p2x-p2r, p2y-p2r, p2r*2, p2r*2);

        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                pd("minPlanetRadius",  "Mindest-Planetenradius (px)"),
                pd("maxPlanetRadius",  "Max-Planetenradius (px)"),
                pd("centerRadius",     "Sternradius (px)"),
                pd("minOrbitRadius",   "Mindest-Bahnradius (px)"),
                pd("orbitSpacing",     "Abstand zwischen Bahnen (px)"),
                pd("baseOrbitSpeed",   "Basis-Umlaufgeschwindigkeit"),
                pd("speedMultiplier",  "Geschwindigkeits-Einfluss der Änderungsrate"),
                pd("trailLength",      "Schweif-Länge (Punkte)"),
                pd("trailWidth",       "Schweif-Breite (px)"),
                pd("glowLayers",       "Glow-Schichten"),
                pd("warnPulseSpeed",   "Warn-Puls-Geschwindigkeit"),
                pd("critPulseSpeed",   "Kritisch-Puls-Geschwindigkeit"),
                pd("showOrbitLines",   "Bahnen anzeigen"),
                pd("showTrail",        "Schweif anzeigen"),
                pd("showLabels",       "Beschriftung anzeigen"),
                pd("showValues",       "Werte anzeigen"),
                pd("showStarfield",    "Sternenfeld anzeigen"),
                pd("orbitMode",        "Bahnmodus"),
                pd("backgroundColor",  "Hintergrundfarbe"),
                pd("orbitLineColor",   "Bahnlinien-Farbe"),
                pd("orbitLineAlpha",   "Bahnlinien-Transparenz"),
            };
        } catch (IntrospectionException e) { return new PropertyDescriptor[0]; }
    }

    private PropertyDescriptor pd(String prop, String display) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(prop, FOrbitDashboard.class);
        d.setDisplayName(display);
        return d;
    }
}
