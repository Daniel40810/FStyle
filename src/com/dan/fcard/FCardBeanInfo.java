package com.dan.fcard;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

public class FCardBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = size / 5;

            // Karten-Rahmen
            g2.setColor(new Color(0x1A, 0x1C, 0x2A));
            g2.fillRoundRect(2, 2, size - 4, size - 4, arc, arc);

            // Bild-Bereich (obere 60%)
            int imgH = size * 6 / 10;
            GradientPaint gp = new GradientPaint(2, 2, new Color(0x00B5AD), size - 2, imgH, new Color(0x8B0024));
            g2.setPaint(gp);
            g2.fillRoundRect(2, 2, size - 4, imgH - 1, arc, arc);
            g2.setColor(new Color(0x1A, 0x1C, 0x2A));
            g2.fillRect(2, imgH - arc / 2, size - 4, arc / 2 + 1);

            // Accent-Trennlinie
            g2.setColor(new Color(0x00B5AD));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(2, imgH, size - 2, imgH);

            // Titel-Streifen
            g2.setColor(new Color(0x15, 0x17, 0x26));
            g2.fillRect(2, imgH, size - 4, size / 5);
            g2.setColor(Color.WHITE);
            g2.fillRect(3, imgH + 2, size / 3, 2);

            // Glasrand
            g2.setColor(new Color(140, 200, 255, 130));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(2, 2, size - 5, size - 5, arc, arc);

        } finally {
            g2.dispose();
        }
        return img;
    }
}
