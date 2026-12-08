package com.dan.flinechart;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

public class FLineChartBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Background
            g2.setColor(new Color(14,16,28,220));
            g2.fillRoundRect(0,0,size,size,size/4,size/4);
            g2.setColor(new Color(140,200,255,110));
            g2.setStroke(new BasicStroke(Math.max(0.7f,size/20f)));
            g2.drawRoundRect(0,0,size-1,size-1,size/4,size/4);

            // Axes
            int mx = size/7, my = size-size/5;
            g2.setColor(new Color(140,160,200,140));
            g2.setStroke(new BasicStroke(Math.max(0.5f,size/28f)));
            g2.drawLine(mx,size/6,mx,my);
            g2.drawLine(mx,my,size-size/7,my);

            // Grid lines subtle
            g2.setColor(new Color(255,255,255,18));
            g2.setStroke(new BasicStroke(0.5f));
            int steps = 2;
            for(int i=1;i<=steps;i++){
                int gy = size/6 + (my-size/6)*i/(steps+1);
                g2.drawLine(mx,gy,size-size/7,gy);
            }

            // Series 1 – turquoise
            int[] xs={mx, mx+(size-2*mx)/3, mx+2*(size-2*mx)/3, size-size/7};
            int[] y1={my-(int)((my-size/5)*0.45), my-(int)((my-size/5)*0.75),
                      my-(int)((my-size/5)*0.55), my-(int)((my-size/5)*0.85)};
            int[] y2={my-(int)((my-size/5)*0.20), my-(int)((my-size/5)*0.45),
                      my-(int)((my-size/5)*0.30), my-(int)((my-size/5)*0.60)};

            drawMiniLine(g2, xs, y1, new Color(0x00B5AD), my, size);
            drawMiniLine(g2, xs, y2, new Color(0x8B0024), my, size);

        } finally { g2.dispose(); }
        return img;
    }

    private void drawMiniLine(Graphics2D g2, int[] xs, int[] ys, Color c, int baseY, int size) {
        // Area fill
        Path2D area = new Path2D.Double();
        area.moveTo(xs[0], baseY);
        area.lineTo(xs[0], ys[0]);
        for (int i=1;i<xs.length;i++) area.lineTo(xs[i],ys[i]);
        area.lineTo(xs[xs.length-1],baseY); area.closePath();
        g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),30));
        g2.fill(area);

        // Line
        g2.setColor(c);
        g2.setStroke(new BasicStroke(Math.max(1f,size/18f),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        Path2D line = new Path2D.Double();
        line.moveTo(xs[0],ys[0]);
        for(int i=1;i<xs.length;i++) line.lineTo(xs[i],ys[i]);
        g2.draw(line);

        // Dots
        int dr = Math.max(1, size/14);
        for (int i=0;i<xs.length;i++){
            g2.setColor(c.darker());
            g2.fillOval(xs[i]-dr,ys[i]-dr,dr*2,dr*2);
            g2.setColor(new Color(255,255,255,140));
            g2.fillOval(xs[i]-dr/2,ys[i]-dr,dr/2,dr/2);
        }
    }
}
