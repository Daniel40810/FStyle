package com.dan.ftree;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo f&uuml;r {@link FTextArea}: Glask&ouml;rper mit angedeuteten
 * Textzeilen, in Code gemalt (keine externen Bilddateien).
 *
 * @author com.dan
 */
public class FTextAreaBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            // Glask&ouml;rper (Verlauf)
            g2.setPaint(new GradientPaint(0, size, new Color(0x8B, 0x00, 0x24),
                    0, 0, new Color(0x00, 0xB5, 0xAD)));
            g2.fillRoundRect(1, 1, size - 2, size - 2, size / 3, size / 3);

            // Glasrand
            g2.setColor(new Color(140, 200, 255, 180));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 16f)));
            g2.drawRoundRect(1, 1, size - 3, size - 3, size / 3, size / 3);

            // Textzeilen
            g2.setColor(new Color(255, 255, 255, 210));
            float lw = Math.max(1f, size / 16f);
            g2.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = size / 5;
            int right = size - size / 5;
            int rows = (size >= 32) ? 4 : 3;
            int gap = (size - 2 * (size / 4)) / (rows + 1);
            int y = size / 4;
            for (int i = 0; i < rows; i++) {
                int x2 = (i == rows - 1) ? (left + (right - left) / 2) : right;
                g2.drawLine(left, y, x2, y);
                y += gap;
            }
        } finally {
            g2.dispose();
        }
        return img;
    }
}
