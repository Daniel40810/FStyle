package com.dan.ftextarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FScrollPane} — Palette-Icon mit Glaskörper und einer
 * schlanken Türkis→Weinrot-Scrollbar an der rechten Kante.
 */
public class FScrollPaneBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = size / 3;

            // Glaskörper (dezent)
            g2.setColor(new Color(180, 220, 255, 60));
            g2.fillRoundRect(2, 2, size - 4, size - 4, arc, arc);

            // hellblauer Rand
            g2.setColor(new Color(140, 200, 255, 190));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 14f)));
            g2.drawRoundRect(2, 2, size - 5, size - 5, arc, arc);

            // Textzeilen
            g2.setColor(new Color(234, 246, 255, 200));
            float lw = Math.max(1f, size / 18f);
            g2.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = size / 5;
            int right = size - size / 3;
            int rows = size >= 32 ? 4 : 3;
            int gap = (size - 8) / (rows + 1);
            for (int i = 1; i <= rows; i++) {
                int y = 4 + i * gap;
                g2.drawLine(left, y, right, y);
            }

            // Scrollbar-Thumb rechts, Türkis→Weinrot
            int barW = Math.max(2, size / 8);
            int bx = size - 3 - barW;
            int by = size / 4;
            int bh = size / 2;
            g2.setPaint(new GradientPaint(0, by, new Color(0x00, 0xB5, 0xAD),
                    0, by + bh, new Color(0x8B, 0x00, 0x24)));
            g2.fillRoundRect(bx, by, barW, bh, barW, barW);
        } finally {
            g2.dispose();
        }
        return img;
    }
}
