package com.dan.fbarchart;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

public class FBarChartBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Background
            g2.setColor(new Color(14, 16, 28, 220));
            g2.fillRoundRect(0, 0, size, size, size / 4, size / 4);

            // Glass rim
            g2.setColor(new Color(140, 200, 255, 130));
            g2.setStroke(new BasicStroke(Math.max(0.8f, size / 20f)));
            g2.drawRoundRect(0, 0, size - 1, size - 1, size / 4, size / 4);

            // Mini bars  (3 bars with gradient)
            int pad  = size / 6;
            int bw   = Math.max(2, (size - pad * 2) / 4);
            int base = size - pad;
            int[][] bars = {
                { pad,         (int)(size * 0.35f), 0x00B5AD },
                { pad + bw + 2,(int)(size * 0.55f), 0x5E3A8C },
                { pad + (bw + 2) * 2, (int)(size * 0.25f), 0x8B0024 },
            };
            for (int[] bar : bars) {
                int bx = bar[0], bh = bar[1], col = bar[2];
                Color c = new Color(col);
                g2.setPaint(new GradientPaint(bx, base - bh, c.brighter(), bx, base, c.darker()));
                g2.fillRoundRect(bx, base - bh, bw, bh, 2, 2);
                g2.setColor(new Color(255,255,255,60));
                g2.fillRect(bx + 1, base - bh + 1, bw / 3, bh / 2);
            }

            // Axis
            g2.setColor(new Color(140, 160, 200, 160));
            g2.setStroke(new BasicStroke(Math.max(0.5f, size / 24f)));
            g2.drawLine(pad - 1, pad / 2, pad - 1, base);
            g2.drawLine(pad - 1, base, size - pad / 2, base);

        } finally {
            g2.dispose();
        }
        return img;
    }
}
