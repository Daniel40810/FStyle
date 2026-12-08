package com.dan.fchipinput;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Palette-Icon für {@link FChipInput}: zwei kleine Glas-Pillen mit "×", im
 * Türkis→Weinrot-Verlauf der ReagenzglasBar-Identität. Programmatisch gemalt.
 */
public class FChipInputBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            paint(g2, dim);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paint(Graphics2D g2, int dim) {
        float d = dim;
        Color top = new Color(0x00, 0xB5, 0xAD);
        Color bottom = new Color(0x8B, 0x00, 0x24);

        float pillH = d * 0.28f;
        float y1 = d * 0.16f;
        float y2 = d * 0.56f;
        float w1 = d * 0.62f;
        float w2 = d * 0.46f;
        float x = d * 0.08f;

        g2.setColor(withAlpha(top, 0.55f));
        g2.fillRoundRect(Math.round(x), Math.round(y1), Math.round(w1), Math.round(pillH),
                Math.round(pillH), Math.round(pillH));
        g2.setColor(withAlpha(blend(top, bottom, 0.6f), 0.6f));
        g2.fillRoundRect(Math.round(x), Math.round(y2), Math.round(w2), Math.round(pillH),
                Math.round(pillH), Math.round(pillH));

        // "x"-Glyph am Ende der oberen Pille
        float cx = x + w1 - pillH * 0.5f;
        float cy = y1 + pillH * 0.5f;
        float r = pillH * 0.18f;
        g2.setColor(new Color(0xEA, 0xFB, 0xFF, 220));
        g2.setStroke(new BasicStroke(Math.max(1f, d * 0.05f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(Math.round(cx - r), Math.round(cy - r), Math.round(cx + r), Math.round(cy + r));
        g2.drawLine(Math.round(cx - r), Math.round(cy + r), Math.round(cx + r), Math.round(cy - r));
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static Color withAlpha(Color c, float alpha01) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha01)) * 255);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = new PropertyDescriptor("model", FChipInput.class);
            model.setDisplayName("Model");
            model.setShortDescription("Datenquelle der Chip-Liste");

            PropertyDescriptor colorMode = new PropertyDescriptor("colorMode", FChipInput.class);
            colorMode.setDisplayName("Farbmodus");
            colorMode.setShortDescription("NEUTRAL, ACCENT oder HASH (Farbe pro Chip aus Text)");

            PropertyDescriptor placeholder = new PropertyDescriptor("placeholder", FChipInput.class);
            placeholder.setDisplayName("Platzhaltertext");
            placeholder.setShortDescription("Angezeigt, solange keine Chips vorhanden und Feld leer ist");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FChipInput.class);
            animated.setDisplayName("Animiert");
            animated.setShortDescription("Hover-Übergänge animiert vs. sofort");

            return new PropertyDescriptor[]{model, colorMode, placeholder, animated};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
