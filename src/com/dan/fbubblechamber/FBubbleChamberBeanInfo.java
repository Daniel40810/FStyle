package com.dan.fbubblechamber;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration für {@link FBubbleChamber}.
 * Malt 3 Glasblaschen unterschiedlicher Größe mit Türkis→Weinrot-Füllung,
 * Glasrand und Glanzstreifen.
 */
public class FBubbleChamberBeanInfo extends SimpleBeanInfo {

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

            // 3 Blasen: groß Mitte, zwei kleinere
            int cx = dim / 2, cy = dim / 2;
            int r1 = dim / 3;       // Groß, Mitte
            int r2 = dim / 5;       // Mittel, links-oben
            int r3 = (int)(dim/6.5);// Klein, rechts-unten

            paintMiniBubble(g2, cx, cy, r1,
                new Color(0x00B5AD), new Color(0x8B0024));
            paintMiniBubble(g2, cx - r1 + r2/2, cy - r1 + r2/2, r2,
                new Color(0xFF6B6B), new Color(0x8B0024));
            paintMiniBubble(g2, cx + r1 - r3, cy + r1/2, r3,
                new Color(0xFFD166), new Color(0x663300));

        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paintMiniBubble(Graphics2D g2, int cx, int cy, int r,
                                  Color top, Color bot) {
        int ix = cx - r, iy = cy - r, id = r * 2;

        // Schatten
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fillOval(ix + 1, iy + 1, id, id);

        // Füllung
        GradientPaint fill = new GradientPaint(ix, iy, top, ix+id, iy+id, bot);
        g2.setPaint(fill);
        g2.fillOval(ix, iy, id, id);

        // Glas-Body
        g2.setColor(new Color(180, 220, 255, 30));
        g2.fillOval(ix, iy, id, id);

        // Glasrand
        g2.setColor(new Color(140, 200, 255, 160));
        g2.setStroke(new BasicStroke(Math.max(0.7f, r * 0.07f)));
        g2.drawOval(ix, iy, id, id);

        // Glanzstreifen
        Shape savedClip = g2.getClip();
        g2.setClip(new Ellipse2D.Float(ix, iy, id, id));
        int sr = Math.max(2, r / 2);
        GradientPaint shine = new GradientPaint(
            ix + r/4, iy + r/4, new Color(255,255,255,110),
            ix + sr, iy + sr, new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fillOval(ix + r/4, iy + r/4, sr, sr/2 + sr/4);
        g2.setClip(savedClip);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                pd("minRadius",         "Mindest-Radius (px)"),
                pd("maxRadius",         "Maximal-Radius (px)"),
                pd("gravity",           "Gravitations-Stärke"),
                pd("restitution",       "Elastizität (0–1)"),
                pd("damping",           "Dämpfung (0.5–0.99)"),
                pd("hoverRepel",        "Hover-Abstoßungskraft"),
                pd("hoverRepelRadius",  "Hover-Abstoßungsradius (Vielfaches)"),
                pd("bubbleLayout",      "Layout-Modus"),
                pd("labelInside",       "Label in Blase anzeigen"),
                pd("valueLabel",        "Wert in Blase anzeigen"),
                pd("trailEnabled",      "Drag-Spur aktiv"),
                pd("popupSpeed",        "Popup-Animations-Speed"),
                pd("rimAlpha",          "Glasrand-Transparenz"),
                pd("bodyAlpha",         "Glasfüllung-Transparenz"),
                pd("shineAlpha",        "Glanzstreifen-Transparenz"),
                pd("shadowLayers",      "Schatten-Lagen"),
                pd("backgroundColor",  "Hintergrundfarbe"),
            };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }

    private PropertyDescriptor pd(String prop, String display)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(prop, FBubbleChamber.class);
        d.setDisplayName(display);
        return d;
    }
}
