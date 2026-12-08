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
 * BeanInfo für {@link FTextArea} — liefert ein programmatisch gezeichnetes
 * Palette-Icon (Glaskörper mit Textzeilen, Türkis→Weinrot-Verlauf).
 */
public class FTextAreaBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = size / 3;

            // Glaskörper mit Türkis→Weinrot-Verlauf
            g2.setPaint(new GradientPaint(0, 2, new Color(0x00, 0xB5, 0xAD),
                    0, size - 2, new Color(0x8B, 0x00, 0x24)));
            g2.fillRoundRect(2, 2, size - 4, size - 4, arc, arc);

            // hellblauer Rand
            g2.setColor(new Color(140, 200, 255, 190));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 14f)));
            g2.drawRoundRect(2, 2, size - 5, size - 5, arc, arc);

            // linker Glanz
            g2.setColor(new Color(255, 255, 255, 120));
            g2.drawLine(5, 5, 5, size - 6);

            // Textzeilen
            g2.setColor(new Color(234, 246, 255, 220));
            float lw = Math.max(1f, size / 16f);
            g2.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = size / 4;
            int right = size - size / 4;
            int rows = size >= 32 ? 4 : 3;
            int gap = (size - 8) / (rows + 1);
            for (int i = 1; i <= rows; i++) {
                int y = 4 + i * gap;
                int r = (i == rows) ? left + (right - left) / 2 : right;
                g2.drawLine(left, y, r, y);
            }
        } finally {
            g2.dispose();
        }
        return img;
    }
}
