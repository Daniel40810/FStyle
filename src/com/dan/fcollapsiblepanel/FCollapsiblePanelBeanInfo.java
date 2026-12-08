package com.dan.fcollapsiblepanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Icon fuer {@link FCollapsiblePanel}: gemaltes Glas-Panel
 * mit Header-Balken, Akzentlinie und Chevron - keine externen Bild-Assets.
 */
public class FCollapsiblePanelBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float arc = size / 4f;
            RoundRectangle2D body = new RoundRectangle2D.Float(1.5f, 1.5f, size - 3f, size - 3f, arc, arc);

            // Glasfuellung
            g2.setColor(new Color(180, 220, 255, 40));
            g2.fill(body);

            // Header-Balken (oberes Drittel)
            float headerH = size * 0.36f;
            Graphics2D hg = (Graphics2D) g2.create();
            hg.clip(body);
            hg.setColor(new Color(0x1B, 0x25, 0x30));
            hg.fill(new RoundRectangle2D.Float(1.5f, 1.5f, size - 3f, headerH, arc, arc));
            hg.dispose();

            // Akzentlinie
            g2.setPaint(new GradientPaint(0, 0, new Color(0x00B5AD), size, 0, new Color(0x8B0024)));
            g2.fill(new java.awt.geom.Rectangle2D.Float(1.5f, 1.5f + headerH - Math.max(1f, size / 16f),
                    size - 3f, Math.max(1f, size / 16f)));

            // Rim
            g2.setColor(new Color(140, 200, 255, 180));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 14f)));
            g2.draw(body);

            // Chevron (zeigt nach unten = expanded)
            float cx = size * 0.28f;
            float cy = 1.5f + headerH / 2f;
            GeneralPath chevron = new GeneralPath();
            chevron.moveTo(cx - size * 0.09f, cy - size * 0.07f);
            chevron.lineTo(cx, cy + size * 0.09f);
            chevron.lineTo(cx + size * 0.09f, cy - size * 0.07f);
            g2.setColor(new Color(0xEA, 0xFB, 0xFF));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(chevron);

            // Titel-Andeutung (kleiner Strich)
            g2.setColor(new Color(0xEA, 0xFB, 0xFF, 200));
            g2.fillRoundRect(Math.round(size * 0.44f), Math.round(cy - size * 0.045f),
                    Math.round(size * 0.34f), Math.max(1, Math.round(size * 0.09f)), 2, 2);

            // Body-Andeutung (zwei Zeilen unterhalb des Headers)
            float bodyY = 1.5f + headerH + Math.max(2f, size * 0.08f);
            g2.setColor(new Color(255, 255, 255, 90));
            g2.fillRoundRect(Math.round(size * 0.16f), Math.round(bodyY),
                    Math.round(size * 0.5f), Math.max(1, Math.round(size * 0.08f)), 2, 2);
            g2.fillRoundRect(Math.round(size * 0.16f), Math.round(bodyY + size * 0.16f),
                    Math.round(size * 0.34f), Math.max(1, Math.round(size * 0.08f)), 2, 2);
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public BeanDescriptor getBeanDescriptor() {
        return new BeanDescriptor(FCollapsiblePanel.class);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor title = new PropertyDescriptor("title", FCollapsiblePanel.class);
            title.setDisplayName("Titel");
            title.setShortDescription("Text im Header");

            PropertyDescriptor expanded = new PropertyDescriptor("expanded", FCollapsiblePanel.class);
            expanded.setDisplayName("Ausgeklappt");
            expanded.setShortDescription("Aktueller Expand/Collapse-Zustand");

            PropertyDescriptor collapsible = new PropertyDescriptor("collapsible", FCollapsiblePanel.class);
            collapsible.setDisplayName("Einklappbar");
            collapsible.setShortDescription("Ob der Header klickbar ist");

            PropertyDescriptor headerHeight = new PropertyDescriptor("headerHeight", FCollapsiblePanel.class);
            headerHeight.setDisplayName("Header-Hoehe");

            PropertyDescriptor overshoot = new PropertyDescriptor("overshootFactor", FCollapsiblePanel.class);
            overshoot.setDisplayName("Ueberschwing-Faktor");
            overshoot.setShortDescription("0.0 - 0.30, Bounce beim Ausklappen");

            return new PropertyDescriptor[] { title, expanded, collapsible, headerHeight, overshoot };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
