package com.dan.fbubbleform;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für FBubbleForm — gemaltes Palette-Icon, PropertyDescriptors.
 */
public class FBubbleFormBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FBubbleForm.class);
        bd.setDisplayName("FBubbleForm");
        bd.setShortDescription("Physik-Blasen-Eingabeformular im F-Style");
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

        // Drei Blasen
        float[][] positions = {
                {s * 0.3f, s * 0.35f, s * 0.22f},
                {s * 0.68f, s * 0.3f, s * 0.18f},
                {s * 0.5f, s * 0.68f, s * 0.2f}
        };

        for (float[] pos : positions) {
            float bx = pos[0], by = pos[1], br = pos[2];
            Ellipse2D circle = new Ellipse2D.Float(bx - br, by - br, br * 2, br * 2);

            // Glasfüllung
            g2.setColor(new Color(180, 220, 255, 40));
            g2.fill(circle);

            // Liquid
            GradientPaint liq = new GradientPaint(0, by + br, wine, 0, by - br, turquoise);
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
            g2.setPaint(liq);
            g2.fill(circle);
            g2.setComposite(old);

            // Rim
            g2.setColor(new Color(140, 200, 255, 150));
            g2.setStroke(new BasicStroke(Math.max(1f, s * 0.04f)));
            g2.draw(circle);

            // Glanz
            g2.setColor(new Color(255, 255, 255, 100));
            g2.fill(new Ellipse2D.Float(bx - br * 0.5f, by - br * 0.6f,
                    br * 0.5f, br * 0.5f));
        }

        // Verbindungslinien
        g2.setColor(new Color(0x00, 0xB5, 0xAD, 40));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawLine((int) (s * 0.3), (int) (s * 0.35), (int) (s * 0.68), (int) (s * 0.3));
        g2.drawLine((int) (s * 0.68), (int) (s * 0.3), (int) (s * 0.5), (int) (s * 0.68));
        g2.drawLine((int) (s * 0.5), (int) (s * 0.68), (int) (s * 0.3), (int) (s * 0.35));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor primary = new PropertyDescriptor("primaryColor", FBubbleForm.class);
            primary.setDisplayName("Primärfarbe");
            primary.setShortDescription("Hauptfarbe der Blasen");

            PropertyDescriptor accent = new PropertyDescriptor("accentColor", FBubbleForm.class);
            accent.setDisplayName("Akzentfarbe");

            PropertyDescriptor completed = new PropertyDescriptor("completedColor", FBubbleForm.class);
            completed.setDisplayName("Abgeschlossen-Farbe");

            PropertyDescriptor radius = new PropertyDescriptor("bubbleRadius", FBubbleForm.class);
            radius.setDisplayName("Blasen-Radius");

            PropertyDescriptor repulsion = new PropertyDescriptor("repulsionStrength", FBubbleForm.class);
            repulsion.setDisplayName("Abstoßungs-Stärke");
            repulsion.setExpert(true);

            PropertyDescriptor mouseRepel = new PropertyDescriptor("mouseRepelRadius", FBubbleForm.class);
            mouseRepel.setDisplayName("Maus-Abstoßungsradius");
            mouseRepel.setExpert(true);

            return new PropertyDescriptor[]{primary, accent, completed, radius, repulsion, mouseRepel};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
