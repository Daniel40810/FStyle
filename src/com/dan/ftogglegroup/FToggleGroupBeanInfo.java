package com.dan.ftogglegroup;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FToggleGroupBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.1f;
        float w = size - 2 * pad;
        float h = size * 0.34f;
        float y = (size - h) / 2f;
        float arc = h * 0.6f;

        RoundRectangle2D track = new RoundRectangle2D.Float(pad, y, w, h, arc, arc);
        g2.setColor(new Color(0x1B, 0x1E, 0x28));
        g2.fill(track);
        g2.setColor(new Color(140, 200, 255, 120));
        g2.draw(track);

        float pillW = w * 0.5f;
        RoundRectangle2D pill = new RoundRectangle2D.Float(pad, y, pillW, h, arc, arc);
        g2.setPaint(new GradientPaint(pad, y, new Color(0x00, 0xB5, 0xAD), pad, y + h, new Color(0x8B, 0x00, 0x24)));
        g2.fill(pill);

        g2.dispose();
        return img;
    }
}
