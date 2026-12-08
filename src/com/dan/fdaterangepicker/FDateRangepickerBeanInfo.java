package com.dan.fdaterangepicker;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FDateRangepickerBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.1f;
        float w = size - 2 * pad;
        float h = size - 2 * pad;
        RoundRectangle2D card = new RoundRectangle2D.Float(pad, pad, w, h, size * 0.12f, size * 0.12f);
        g2.setColor(new Color(0x14, 0x17, 0x22));
        g2.fill(card);
        g2.setColor(new Color(140, 200, 255, 140));
        g2.draw(card);

        // kleine Grid-Punkte als Tage
        float cell = w / 4f;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 4; c++) {
                float cx = pad + c * cell + cell / 2f;
                float cy = pad + h * 0.35f + r * cell * 0.7f;
                boolean inRange = (r == 1 && c >= 1 && c <= 2);
                if (inRange) {
                    g2.setPaint(new GradientPaint(cx - 2, cy - 2, new Color(0x00, 0xB5, 0xAD),
                            cx + 2, cy + 2, new Color(0x8B, 0x00, 0x24)));
                } else {
                    g2.setColor(new Color(0xA0, 0xAE, 0xBC));
                }
                float r2 = Math.max(1f, size * 0.045f);
                g2.fillOval((int) (cx - r2), (int) (cy - r2), (int) (r2 * 2), (int) (r2 * 2));
            }
        }
        g2.dispose();
        return img;
    }
}
