package com.dan.fkanban;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FKanbanBoardBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.08f;
        float gap = size * 0.06f;
        float colW = (size - 2 * pad - 2 * gap) / 3f;
        float colH = size - 2 * pad;
        Color[] accents = {
                new Color(0x00, 0xCC, 0x66),
                new Color(0xFF, 0x8C, 0x00),
                new Color(0xB3, 0x00, 0x1B)
        };
        for (int i = 0; i < 3; i++) {
            float x = pad + i * (colW + gap);
            g2.setColor(new Color(0x1B, 0x25, 0x30));
            g2.fill(new RoundRectangle2D.Float(x, pad, colW, colH, size * 0.08f, size * 0.08f));
            float cardH = colH * 0.22f;
            int cardsInCol = 3 - i;
            for (int c = 0; c < cardsInCol; c++) {
                float cy = pad + size * 0.06f + c * (cardH + size * 0.05f);
                g2.setColor(new Color(0x0F, 0x12, 0x1A));
                g2.fill(new RoundRectangle2D.Float(x + size * 0.02f, cy, colW - size * 0.04f, cardH, size * 0.04f, size * 0.04f));
                g2.setColor(accents[i]);
                g2.fill(new RoundRectangle2D.Float(x + size * 0.02f, cy, size * 0.03f, cardH, size * 0.02f, size * 0.02f));
            }
        }
        g2.dispose();
        return img;
    }
}
