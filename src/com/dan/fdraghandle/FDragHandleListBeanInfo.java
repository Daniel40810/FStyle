package com.dan.fdraghandle;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FDragHandleListBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.12f;
        float w = size - 2 * pad;
        float rowH = w / 3.4f;
        float arc = rowH * 0.4f;

        Color[] rowColors = {
                new Color(0x00, 0xB5, 0xAD),
                new Color(0x33, 0x88, 0x7A),
                new Color(0x8B, 0x00, 0x24)
        };

        for (int i = 0; i < 3; i++) {
            float y = pad + i * (rowH + pad * 0.4f);
            g2.setColor(new Color(0x1B, 0x25, 0x30));
            g2.fill(new RoundRectangle2D.Float(pad, y, w, rowH, arc, arc));
            g2.setColor(rowColors[i]);
            g2.fill(new RoundRectangle2D.Float(pad, y, w * 0.18f, rowH, arc, arc));
            // grip dots
            g2.setColor(new Color(140, 200, 255, 200));
            float dotR = Math.max(1f, size * 0.035f);
            float gx = pad + w * 0.28f;
            float gy = y + rowH / 2f;
            for (int col = 0; col < 2; col++) {
                for (int row = -1; row <= 1; row++) {
                    g2.fill(new Ellipse2D.Float(gx + col * dotR * 2.2f - dotR / 2,
                            gy + row * dotR * 2.2f - dotR / 2, dotR, dotR));
                }
            }
        }
        g2.dispose();
        return img;
    }
}
