package com.dan.fbadgeavatar;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

public class FBadgeAvatarBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.08f;
        float d = size - 2 * pad;
        Ellipse2D circle = new Ellipse2D.Float(pad, pad, d, d);
        g2.setPaint(new GradientPaint(pad, pad, new Color(0x00, 0xB5, 0xAD), pad, pad + d, new Color(0x8B, 0x00, 0x24)));
        g2.fill(circle);
        g2.setColor(new Color(140, 200, 255, 160));
        g2.draw(circle);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(6, (int) (d * 0.4))));
        String text = "AB";
        java.awt.FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        g2.drawString(text, pad + (d - tw) / 2f, pad + (d + fm.getAscent() - fm.getDescent()) / 2f);

        float r = d * 0.3f;
        float cx = pad + d - r * 0.6f;
        float cy = pad + d - r * 0.6f;
        g2.setColor(new Color(0x12, 0x14, 0x1E));
        g2.fill(new Ellipse2D.Float(cx - r / 2 - 1, cy - r / 2 - 1, r + 2, r + 2));
        g2.setColor(new Color(0x00, 0xCC, 0x66));
        g2.fill(new Ellipse2D.Float(cx - r / 2, cy - r / 2, r, r));

        g2.dispose();
        return img;
    }
}
