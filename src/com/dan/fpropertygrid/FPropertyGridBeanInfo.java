package com.dan.fpropertygrid;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FPropertyGridBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.08f;
        float w = size - 2 * pad;
        float h = size - 2 * pad;
        g2.setColor(new Color(0x1B, 0x25, 0x30));
        g2.fill(new RoundRectangle2D.Float(pad, pad, w, h, size * 0.08f, size * 0.08f));

        float rowH = h / 3.4f;
        float lw = w * 0.5f;
        Color[] accents = {new Color(0x00, 0xB5, 0xAD), new Color(0x8B, 0x00, 0x24), new Color(0xFF, 0x8C, 0x00)};
        for (int i = 0; i < 3; i++) {
            float y = pad + i * (rowH + size * 0.03f);
            g2.setColor(new Color(0xA0, 0xAE, 0xBC, 200));
            g2.fill(new RoundRectangle2D.Float(pad + size * 0.04f, y + rowH * 0.3f, lw * 0.6f, rowH * 0.28f, 2, 2));
            g2.setColor(accents[i]);
            g2.fill(new RoundRectangle2D.Float(pad + lw + size * 0.06f, y + rowH * 0.22f, w * 0.28f, rowH * 0.42f, rowH * 0.2f, rowH * 0.2f));
        }
        g2.setColor(new Color(140, 200, 255, 100));
        g2.drawLine((int) (pad + lw), (int) pad, (int) (pad + lw), (int) (pad + h));

        g2.dispose();
        return img;
    }
}
