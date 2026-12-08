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
 * BeanInfo f&uuml;r {@link FTree} mit einem in Code gemalten Palette-Icon
 * (T&uuml;rkis&rarr;Weinrot-Glas, Glasrand, Glanz, Baum-Symbol).
 * Keine externen Bilddateien n&ouml;tig.
 *
 * @author com.dan
 */
public class FTreeBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            // Glas-Panel (Verlauf)
            g2.setPaint(new GradientPaint(0, size, new Color(0x8B, 0x00, 0x24),
                    0, 0, new Color(0x00, 0xB5, 0xAD)));
            g2.fillRoundRect(1, 1, size - 2, size - 2, size / 3, size / 3);

            // Glasrand
            g2.setColor(new Color(140, 200, 255, 180));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 16f)));
            g2.drawRoundRect(1, 1, size - 3, size - 3, size / 3, size / 3);

            // Glanzstreifen links
            g2.setColor(new Color(255, 255, 255, 110));
            g2.fillRoundRect(2, 2, Math.max(2, size / 6), size - 4, size / 4, size / 4);

            // Baum-Symbol: Wurzel + zwei Kinder mit Verbindungslinien
            float lw = Math.max(1f, size / 16f);
            g2.setStroke(new BasicStroke(lw));
            int rootX = size / 3;
            int rootY = size / 3;
            int childX = (int) (size * 0.60);
            int c1Y = (int) (size * 0.40);
            int c2Y = (int) (size * 0.70);
            int dot = Math.max(2, size / 7);

            g2.setColor(new Color(255, 255, 255, 210));
            // Verbindungen (Elbow-Linien)
            g2.drawLine(rootX, rootY + dot / 2, rootX, c2Y + dot / 2);
            g2.drawLine(rootX, c1Y + dot / 2, childX, c1Y + dot / 2);
            g2.drawLine(rootX, c2Y + dot / 2, childX, c2Y + dot / 2);

            // Knoten-Punkte
            g2.fillOval(rootX - dot / 2, rootY, dot, dot);
            g2.fillOval(childX, c1Y, dot, dot);
            g2.fillOval(childX, c2Y, dot, dot);
        } finally {
            g2.dispose();
        }
        return img;
    }
}
