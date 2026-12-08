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
 * BeanInfo f&uuml;r {@link FScrollPane}: Glas-Rahmen mit schlankem Thumb,
 * in Code gemalt (keine externen Bilddateien).
 *
 * @author com.dan
 */
public class FScrollPaneBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            // dunkles Glas-Panel
            g2.setColor(new Color(0x14, 0x18, 0x22));
            g2.fillRoundRect(1, 1, size - 2, size - 2, size / 3, size / 3);

            // Glasrand mit Verlauf
            g2.setPaint(new GradientPaint(0, size, new Color(0x8B, 0x00, 0x24),
                    0, 0, new Color(0x00, 0xB5, 0xAD)));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 12f)));
            g2.drawRoundRect(1, 1, size - 3, size - 3, size / 3, size / 3);

            // Scroll-Thumb rechts
            int tw = Math.max(2, size / 7);
            int tx = size - tw - 3;
            int ty = 4;
            int th = size - 10;
            g2.setPaint(new GradientPaint(0, ty, new Color(0x00, 0xB5, 0xAD),
                    0, ty + th, new Color(0x8B, 0x00, 0x24)));
            g2.fillRoundRect(tx, ty, tw, th, tw, tw);
        } finally {
            g2.dispose();
        }
        return img;
    }
}
