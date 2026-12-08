package com.dan.fprogressbar;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer {@link FProgressBar}. Malt 16x16- und 32x32-Palette-Icons
 * programmatisch (keine externen Bild-Assets).
 */
public class FProgressBarBeanInfo extends SimpleBeanInfo {

    private static final Color TURKIS = new Color(0x00, 0xB5, 0xAD);
    private static final Color WEIN   = new Color(0x8B, 0x00, 0x24);
    private static final Color TRACK  = new Color(10, 16, 24);
    private static final Color RIM    = new Color(140, 200, 255, 170);

    @Override
    public java.awt.Image getIcon(int iconKind) {
        switch (iconKind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paintIcon(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return null;
        }
    }

    private java.awt.Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float pad = size * 0.12f;
        float h = size * 0.34f;
        float y = (size - h) / 2f;
        float w = size - 2 * pad;
        float r = h;

        RoundRectangle2D track = new RoundRectangle2D.Float(pad, y, w, h, r, r);
        g.setColor(TRACK);
        g.fill(track);

        float fillW = w * 0.66f;
        RoundRectangle2D fill = new RoundRectangle2D.Float(pad, y, fillW, h, r, r);
        g.setPaint(new GradientPaint(pad, 0, WEIN, pad + w, 0, TURKIS));
        g.fill(fill);

        // Top-Highlight
        g.setPaint(new GradientPaint(0, y, new Color(255, 255, 255, 90),
                                     0, y + h * 0.5f, new Color(255, 255, 255, 0)));
        g.fill(new RoundRectangle2D.Float(pad, y, w, h * 0.5f, r, r));

        g.setStroke(new java.awt.BasicStroke(Math.max(1f, size / 18f)));
        g.setColor(RIM);
        g.draw(track);

        g.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor top    = new PropertyDescriptor("liquidColorTop", FProgressBar.class);
            top.setDisplayName("Liquid Color Top");
            PropertyDescriptor bottom = new PropertyDescriptor("liquidColorBottom", FProgressBar.class);
            bottom.setDisplayName("Liquid Color Bottom");
            PropertyDescriptor arc    = new PropertyDescriptor("arc", FProgressBar.class);
            arc.setDisplayName("Arc");
            PropertyDescriptor label  = new PropertyDescriptor("showLabel", FProgressBar.class);
            label.setDisplayName("Show Label");
            PropertyDescriptor over   = new PropertyDescriptor("overshootFactor", FProgressBar.class);
            over.setDisplayName("Overshoot Factor");
            PropertyDescriptor anim   = new PropertyDescriptor("animated", FProgressBar.class);
            anim.setDisplayName("Animated");
            PropertyDescriptor glow   = new PropertyDescriptor("glow", FProgressBar.class);
            glow.setDisplayName("Glow");
            return new PropertyDescriptor[]{top, bottom, arc, label, over, anim, glow};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
