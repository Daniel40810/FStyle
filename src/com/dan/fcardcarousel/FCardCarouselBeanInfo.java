package com.dan.fcardcarousel;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für FCardCarousel — gemaltes Palette-Icon.
 */
public class FCardCarouselBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FCardCarousel.class);
        bd.setDisplayName("FCardCarousel");
        bd.setShortDescription("3D-Karussell mit Tiefenstaffelung im F-Style");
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

        // Drei gestaffelte Karten (hinten → vorn)
        float[][] cards = {
                // x, y, w, h, alpha
                {s * 0.12f, s * 0.28f, s * 0.35f, s * 0.44f, 0.3f},   // links hinten
                {s * 0.53f, s * 0.28f, s * 0.35f, s * 0.44f, 0.3f},   // rechts hinten
                {s * 0.22f, s * 0.20f, s * 0.56f, s * 0.55f, 1.0f},   // vorn (Mitte)
        };

        for (float[] c : cards) {
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, c[4]));

            RoundRectangle2D rect = new RoundRectangle2D.Float(c[0], c[1], c[2], c[3],
                    s * 0.08f, s * 0.08f);

            // Kartenfläche
            g2.setColor(new Color(0x18, 0x1C, 0x28));
            g2.fill(rect);

            // Glas
            g2.setColor(new Color(180, 220, 255, 30));
            g2.fill(rect);

            // Akzentleiste oben
            Shape oldClip = g2.getClip();
            g2.setClip(rect);
            GradientPaint accent = new GradientPaint(c[0], c[1], turquoise,
                    c[0] + c[2], c[1] + 2, wine);
            g2.setPaint(accent);
            g2.fillRect((int) c[0], (int) c[1], (int) c[2], 2);
            g2.setClip(oldClip);

            // Rand
            g2.setColor(new Color(140, 200, 255, (int) (130 * c[4])));
            g2.setStroke(new BasicStroke(Math.max(0.7f, s * 0.03f)));
            g2.draw(rect);

            g2.setComposite(old);
        }

        // Pfeile links/rechts
        g2.setColor(new Color(turquoise.getRed(), turquoise.getGreen(),
                turquoise.getBlue(), 120));
        g2.setStroke(new BasicStroke(Math.max(1f, s * 0.06f), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        // Links
        g2.drawLine((int) (s * 0.08), (int) (s * 0.5), (int) (s * 0.16), (int) (s * 0.42));
        g2.drawLine((int) (s * 0.08), (int) (s * 0.5), (int) (s * 0.16), (int) (s * 0.58));
        // Rechts
        g2.drawLine((int) (s * 0.92), (int) (s * 0.5), (int) (s * 0.84), (int) (s * 0.42));
        g2.drawLine((int) (s * 0.92), (int) (s * 0.5), (int) (s * 0.84), (int) (s * 0.58));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor primary = new PropertyDescriptor("primaryColor", FCardCarousel.class);
            primary.setDisplayName("Primärfarbe");

            PropertyDescriptor accent = new PropertyDescriptor("accentColor", FCardCarousel.class);
            accent.setDisplayName("Akzentfarbe");

            PropertyDescriptor completed = new PropertyDescriptor("completedColor", FCardCarousel.class);
            completed.setDisplayName("Abgeschlossen-Farbe");

            PropertyDescriptor cw = new PropertyDescriptor("cardWidth", FCardCarousel.class);
            cw.setDisplayName("Kartenbreite");

            PropertyDescriptor ch = new PropertyDescriptor("cardHeight", FCardCarousel.class);
            ch.setDisplayName("Kartenhöhe");

            PropertyDescriptor depth = new PropertyDescriptor("depthRadius", FCardCarousel.class);
            depth.setDisplayName("Tiefenradius");
            depth.setExpert(true);

            PropertyDescriptor minS = new PropertyDescriptor("minScale", FCardCarousel.class);
            minS.setDisplayName("Min. Skalierung");
            minS.setExpert(true);

            PropertyDescriptor tilt = new PropertyDescriptor("tiltFactor", FCardCarousel.class);
            tilt.setDisplayName("Perspektive-Neigung");
            tilt.setExpert(true);

            return new PropertyDescriptor[]{primary, accent, completed, cw, ch, depth, minS, tilt};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
