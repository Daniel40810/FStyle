package com.dan.fpiechart;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

public class FPieChartBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Background
            g2.setColor(new Color(14, 16, 28, 220));
            g2.fillRoundRect(0, 0, size, size, size/4, size/4);
            g2.setColor(new Color(140, 200, 255, 110));
            g2.setStroke(new BasicStroke(Math.max(0.7f, size/20f)));
            g2.drawRoundRect(0, 0, size-1, size-1, size/4, size/4);

            // Donut slices
            int cx  = size/2, cy = size/2 + 1;
            int r   = size/2 - 3;
            int ri  = (int)(r * 0.40);

            int[][] segs = {
                { 0x00B5AD, -90, 130 },
                { 0x8B0024, -90+130+2, 110 },
                { 0x6A5ACD, -90+130+2+110+2, 116 },
            };
            for (int[] seg : segs) {
                Color c = new Color(seg[0]);
                Arc2D.Double arc = new Arc2D.Double(cx-r, cy-r, r*2, r*2,
                        seg[1], seg[2], Arc2D.PIE);
                Area donut = new Area(arc);
                donut.subtract(new Area(new Ellipse2D.Double(cx-ri, cy-ri, ri*2, ri*2)));
                g2.setPaint(new GradientPaint(cx-r, cy-r, c.brighter(), cx+r, cy+r, c.darker()));
                g2.fill(donut);
                g2.setColor(new Color(140,200,255,80));
                g2.setStroke(new BasicStroke(0.6f));
                g2.draw(donut);
            }

            // Center hole
            g2.setColor(new Color(14, 16, 28, 240));
            g2.fillOval(cx-ri, cy-ri, ri*2, ri*2);
            g2.setColor(new Color(140,200,255,60));
            g2.setStroke(new BasicStroke(0.6f));
            g2.drawOval(cx-ri, cy-ri, ri*2, ri*2);

        } finally { g2.dispose(); }
        return img;
    }
}
