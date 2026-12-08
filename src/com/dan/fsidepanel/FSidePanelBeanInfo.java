package com.dan.fsidepanel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FSidePanelBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.08f;
        float w = size - 2 * pad;
        float h = size - 2 * pad;
        g2.setColor(new Color(0x12, 0x14, 0x1E, 160));
        g2.fill(new RoundRectangle2D.Float(pad, pad, w, h, size * 0.08f, size * 0.08f));

        float panelW = w * 0.42f;
        g2.setColor(new Color(0x1B, 0x25, 0x30));
        g2.fill(new RoundRectangle2D.Float(pad, pad, panelW, h, size * 0.05f, size * 0.05f));
        g2.setColor(new Color(0x00, 0xB5, 0xAD));
        g2.fill(new java.awt.geom.Rectangle2D.Float(pad, pad + h * 0.28f, size * 0.03f, h * 0.16f));

        g2.setColor(new Color(140, 200, 255, 140));
        for (int i = 0; i < 3; i++) {
            float ly = pad + h * 0.2f + i * h * 0.22f;
            g2.fill(new RoundRectangle2D.Float(pad + panelW * 0.18f, ly, panelW * 0.6f, h * 0.08f, 2, 2));
        }

        g2.dispose();
        return img;
    }
}
