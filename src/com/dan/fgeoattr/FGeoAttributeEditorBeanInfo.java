package com.dan.fgeoattr;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/** NetBeans-Palette-Icon: gemaltes Formular mit Farbpunkt, kein PNG-Asset. */
public class FGeoAttributeEditorBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        return new BeanDescriptor(FGeoAttributeEditor.class);
    }

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == ICON_MONO_16x16 || kind == ICON_COLOR_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintGlyph(g2, dim);
        g2.dispose();
        return img;
    }

    private void paintGlyph(Graphics2D g2, int dim) {
        float d = dim;
        g2.setColor(new Color(0x12141E));
        g2.fillRoundRect(0, 0, dim, dim, (int) (d * 0.2f), (int) (d * 0.2f));

        // Formularzeilen
        g2.setStroke(new BasicStroke(Math.max(1f, d * 0.07f)));
        g2.setColor(new Color(0xEAFBFF));
        float y = d * 0.28f;
        for (int i = 0; i < 3; i++) {
            g2.drawLine((int) (d * 0.18f), (int) y, (int) (d * 0.66f), (int) y);
            y += d * 0.19f;
        }

        // ColorAdmin-Farbpunkt
        g2.setColor(new Color(0x00B5AD));
        float r = d * 0.2f;
        g2.fillOval((int) (d * 0.66f), (int) (d * 0.62f), (int) r, (int) r);
        g2.setColor(new Color(0x8B0024));
        g2.fillOval((int) (d * 0.74f), (int) (d * 0.2f), (int) (r * 0.7f), (int) (r * 0.7f));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor readOnly = new PropertyDescriptor("readOnly", FGeoAttributeEditor.class);
            readOnly.setDisplayName("Nur lesen");
            PropertyDescriptor colorSection = new PropertyDescriptor("showColorSection", FGeoAttributeEditor.class);
            colorSection.setDisplayName("Farbsektion anzeigen");
            PropertyDescriptor title = new PropertyDescriptor("title", FGeoAttributeEditor.class);
            title.setDisplayName("Titel");
            return new PropertyDescriptor[]{title, readOnly, colorSection};
        } catch (IntrospectionException e) {
            throw new RuntimeException(e);
        }
    }
}
