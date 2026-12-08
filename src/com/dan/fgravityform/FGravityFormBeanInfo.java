package com.dan.fgravityform;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für FGravityForm — gemaltes Palette-Icon.
 */
public class FGravityFormBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FGravityForm.class);
        bd.setDisplayName("FGravityForm");
        bd.setShortDescription("Schwerkraft-Eingabeformular im F-Style");
        return bd;
    }

    @Override
    public Image getIcon(int kind) {
        int size = (kind == ICON_COLOR_16x16 || kind == ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float s = size;
        Color turquoise = new Color(0x00, 0xB5, 0xAD);
        Color wine = new Color(0x8B, 0x00, 0x24);

        // Hintergrund
        g2.setColor(new Color(0x12, 0x14, 0x1E));
        g2.fillRoundRect(0, 0, size, size, (int) (s * 0.25), (int) (s * 0.25));

        // Regal-Linie
        int shelfY = (int) (s * 0.72);
        g2.setColor(new Color(turquoise.getRed(), turquoise.getGreen(),
                turquoise.getBlue(), 80));
        g2.setStroke(new BasicStroke(Math.max(1f, s * 0.04f)));
        g2.drawLine(1, shelfY, size - 1, shelfY);

        // Zwei Kacheln auf dem Regal
        float tw = s * 0.35f, th = s * 0.22f;
        float arc = s * 0.06f;

        // Kachel 1 (auf Regal)
        RoundRectangle2D tile1 = new RoundRectangle2D.Float(
                s * 0.1f, shelfY - th, tw, th, arc, arc);
        g2.setColor(new Color(0x18, 0x1C, 0x2A));
        g2.fill(tile1);
        g2.setColor(new Color(180, 220, 255, 28));
        g2.fill(tile1);
        // Akzent
        Shape oldClip = g2.getClip();
        g2.setClip(tile1);
        GradientPaint ac1 = new GradientPaint(s * 0.1f, shelfY - th, turquoise,
                s * 0.1f, shelfY - th + 2, wine);
        g2.setPaint(ac1);
        g2.fillRect((int) (s * 0.1f), (int) (shelfY - th), (int) tw, 2);
        g2.setClip(oldClip);
        g2.setColor(new Color(140, 200, 255, 110));
        g2.setStroke(new BasicStroke(Math.max(0.6f, s * 0.03f)));
        g2.draw(tile1);

        // Kachel 2 (auf Regal)
        RoundRectangle2D tile2 = new RoundRectangle2D.Float(
                s * 0.55f, shelfY - th, tw, th, arc, arc);
        g2.setColor(new Color(0x18, 0x1C, 0x2A));
        g2.fill(tile2);
        g2.setColor(new Color(0x00, 0xCC, 0x66, 30));
        g2.fill(tile2);
        g2.setColor(new Color(0x00, 0xCC, 0x66, 120));
        g2.draw(tile2);

        // Fallende Kachel (oben, leicht rotiert)
        AffineTransform origT = g2.getTransform();
        float fallX = s * 0.4f, fallY = s * 0.2f;
        g2.translate(fallX + tw / 2, fallY + th / 2);
        g2.rotate(0.15);
        RoundRectangle2D tile3 = new RoundRectangle2D.Float(
                -tw / 2, -th / 2, tw, th, arc, arc);
        g2.setColor(new Color(0x18, 0x1C, 0x2A));
        g2.fill(tile3);
        g2.setColor(new Color(180, 220, 255, 28));
        g2.fill(tile3);
        g2.setColor(new Color(140, 200, 255, 110));
        g2.draw(tile3);
        g2.setTransform(origT);

        // Pfeil nach unten (Schwerkraft)
        g2.setColor(new Color(turquoise.getRed(), turquoise.getGreen(),
                turquoise.getBlue(), 100));
        g2.setStroke(new BasicStroke(Math.max(1f, s * 0.05f), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        float ax = s * 0.4f + tw / 2, ay1 = s * 0.35f, ay2 = s * 0.52f;
        g2.draw(new Line2D.Float(ax, ay1, ax, ay2));
        g2.draw(new Line2D.Float(ax - s * 0.06f, ay2 - s * 0.06f, ax, ay2));
        g2.draw(new Line2D.Float(ax + s * 0.06f, ay2 - s * 0.06f, ax, ay2));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor primary = new PropertyDescriptor("primaryColor", FGravityForm.class);
            primary.setDisplayName("Primärfarbe");

            PropertyDescriptor accent = new PropertyDescriptor("accentColor", FGravityForm.class);
            accent.setDisplayName("Akzentfarbe");

            PropertyDescriptor compl = new PropertyDescriptor("completedColor", FGravityForm.class);
            compl.setDisplayName("Abgeschlossen-Farbe");

            PropertyDescriptor tw = new PropertyDescriptor("tileWidth", FGravityForm.class);
            tw.setDisplayName("Kachelbreite");

            PropertyDescriptor th = new PropertyDescriptor("tileHeight", FGravityForm.class);
            th.setDisplayName("Kachelhöhe");

            PropertyDescriptor grav = new PropertyDescriptor("gravity", FGravityForm.class);
            grav.setDisplayName("Schwerkraft");
            grav.setExpert(true);

            PropertyDescriptor bounce = new PropertyDescriptor("bounceFactor", FGravityForm.class);
            bounce.setDisplayName("Bounce-Faktor");
            bounce.setExpert(true);

            PropertyDescriptor shake = new PropertyDescriptor("shakeThreshold", FGravityForm.class);
            shake.setDisplayName("Shake-Schwelle");
            shake.setExpert(true);

            return new PropertyDescriptor[]{primary, accent, compl, tw, th, grav, bounce, shake};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
