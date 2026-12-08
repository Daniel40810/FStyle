package com.dan.fnetworkflow;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/** NetBeans-Palette-Icon: gemalte Straße mit Fahrzeug-Punkt, kein PNG-Asset. */
public class FNetworkFlowBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        return new BeanDescriptor(FNetworkFlowVisualizer.class);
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

        g2.setStroke(new java.awt.BasicStroke(d * 0.22f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(0x1FB05A));
        g2.drawLine((int) (d * 0.15f), (int) (d * 0.78f), (int) (d * 0.55f), (int) (d * 0.32f));
        g2.setColor(new Color(0xE8B32C));
        g2.drawLine((int) (d * 0.55f), (int) (d * 0.32f), (int) (d * 0.85f), (int) (d * 0.58f));

        g2.setColor(new Color(0xEAFBFF));
        float carSize = d * 0.16f;
        g2.fill(new Ellipse2D.Float(d * 0.5f - carSize / 2, d * 0.28f - carSize / 2, carSize, carSize));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor showLabels = new PropertyDescriptor("showLabels", FNetworkFlowVisualizer.class);
            showLabels.setDisplayName("Straßennamen anzeigen");
            PropertyDescriptor showLegend = new PropertyDescriptor("showLegend", FNetworkFlowVisualizer.class);
            showLegend.setDisplayName("Legende anzeigen");
            PropertyDescriptor showVehicles = new PropertyDescriptor("showVehicles", FNetworkFlowVisualizer.class);
            showVehicles.setDisplayName("Fahrzeuge animieren");
            PropertyDescriptor animated = new PropertyDescriptor("animated", FNetworkFlowVisualizer.class);
            animated.setDisplayName("Animiert");
            PropertyDescriptor widthScale = new PropertyDescriptor("widthScale", FNetworkFlowVisualizer.class);
            widthScale.setDisplayName("Straßenbreite (Faktor)");
            return new PropertyDescriptor[]{showLabels, showLegend, showVehicles, animated, widthScale};
        } catch (IntrospectionException e) {
            throw new RuntimeException(e);
        }
    }
}
