package com.dan.fsplitpane;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-BeanInfo für {@link FSplitPane}.
 * Gemaltes Icon: zwei Panel-Blöcke (Türkis/Weinrot-Verlauf) mit vertikalem
 * Glas-Divider dazwischen — kein externes Bild-Asset.
 */
public class FSplitPaneBeanInfo extends SimpleBeanInfo {

    private static final Class<FSplitPane> BEAN = FSplitPane.class;

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        return paint(size);
    }

    private Image paint(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int pad = Math.max(1, size / 16);
            int dividerW = Math.max(2, size / 8);
            int panelH = size - 2 * pad;
            int leftW = (size - 2 * pad - dividerW) * 3 / 5;
            int rightW = size - 2 * pad - dividerW - leftW;

            // Linkes Panel: Türkis-Verlauf
            g2.setPaint(new GradientPaint(pad, size, new Color(0x00, 0x60, 0x58), pad, 0, new Color(0x00, 0xB5, 0xAD)));
            g2.fillRoundRect(pad, pad, leftW, panelH, size / 6, size / 6);

            // Rechtes Panel: Weinrot-Verlauf
            int rightX = pad + leftW + dividerW;
            g2.setPaint(new GradientPaint(rightX, size, new Color(0x40, 0x00, 0x10), rightX, 0, new Color(0x8B, 0x00, 0x24)));
            g2.fillRoundRect(rightX, pad, rightW, panelH, size / 6, size / 6);

            // Divider: Glasstreifen mit Rim
            int divX = pad + leftW;
            g2.setColor(new Color(180, 220, 255, 90));
            g2.fillRect(divX, pad, dividerW, panelH);
            g2.setColor(new Color(140, 200, 255, 190));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 20f)));
            g2.drawLine(divX, pad, divX, size - pad);
            g2.drawLine(divX + dividerW, pad, divX + dividerW, size - pad);

            // Grip-Punkte auf dem Divider
            g2.setColor(new Color(255, 255, 255, 200));
            int gcx = divX + dividerW / 2;
            int gcy = size / 2;
            int gap = Math.max(2, size / 8);
            for (int i = -1; i <= 1; i++) {
                int gr = Math.max(1, size / 24);
                g2.fillOval(gcx - gr, gcy + i * gap - gr, gr * 2, gr * 2);
            }

            // Glanzstreifen oben links
            g2.setColor(new Color(255, 255, 255, 90));
            g2.fillRoundRect(pad + 1, pad + 1, Math.max(2, leftW / 4), Math.max(2, panelH / 3), size / 8, size / 8);
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                    pd("orientation", "Ausrichtung"),
                    pd("dividerPosition", "Divider-Position (0..1)"),
                    pd("dividerPositionPixel", "Divider-Position (px)"),
                    pd("dividerWidth", "Divider-Breite"),
                    pd("oneTouchExpandable", "One-Touch Ein-/Ausklappen"),
                    pd("continuousLayout", "Live-Layout beim Ziehen"),
                    pd("resizeWeight", "Resize-Gewichtung"),
                    pd("minimumComponentSize", "Minimale Panel-Größe"),
                    pd("animated", "Animiert"),
                    pd("leftComponent", "Linke/Obere Komponente"),
                    pd("rightComponent", "Rechte/Untere Komponente"),
            };
        } catch (IntrospectionException ex) {
            return null;
        }
    }

    private static PropertyDescriptor pd(String name, String displayName) throws IntrospectionException {
        PropertyDescriptor p = new PropertyDescriptor(name, BEAN);
        p.setDisplayName(displayName);
        return p;
    }
}
