package com.dan.fmenu;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

public class FMenuBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Sidebar-Hintergrund (Gradient)
            GradientPaint grad = new GradientPaint(0, 0, new Color(0x00B5AD), 0, size, new Color(0x8B0024));
            g2.setPaint(grad);
            g2.fillRoundRect(1, 1, size / 3, size - 3, 4, 4);

            // Content-Fläche (hell)
            g2.setColor(new Color(240, 240, 240));
            g2.fillRoundRect(size / 3 + 2, 1, size - size / 3 - 3, size - 3, 4, 4);

            // Menü-Linien
            g2.setColor(new Color(255, 255, 255, 180));
            int lineX = 3, lineW = size / 3 - 6;
            for (int i = 0; i < 3; i++) {
                int lineY = size / 4 + i * (size / 5);
                if (i == 1) {
                    // Selektierter Eintrag (Pill)
                    g2.setColor(new Color(255, 255, 255, 220));
                    g2.fillRoundRect(lineX - 1, lineY - 2, lineW + 2, 4, 3, 3);
                } else {
                    g2.setColor(new Color(255, 255, 255, 120));
                    g2.fillRoundRect(lineX, lineY, lineW, 2, 1, 1);
                }
            }

            // Glasrand
            g2.setColor(new Color(140, 200, 255, 140));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(1, 1, size / 3 - 1, size - 3, 4, 4);

        } finally {
            g2.dispose();
        }
        return img;
    }
}
