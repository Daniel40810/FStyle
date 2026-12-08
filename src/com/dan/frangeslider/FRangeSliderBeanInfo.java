package com.dan.frangeslider;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Integration fuer FRangeSlider.
 * Icon programmatisch gemalt: glasierte Spur mit Fuellzone (Tuerkis->Wein)
 * und zwei Glasthumbs.
 */
public class FRangeSliderBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FRangeSlider.class);
        bd.setDisplayName("FRangeSlider");
        bd.setShortDescription("Bereichs-Slider mit zwei Glasthumbs, Liquid-Fuellzone, "
                + "Overshoot-Easing und Ripple (ReagenzglasBar-Look)");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor variant = pd("variant", "Variante", "STANDARD / MINIMAL / TICKS");
            PropertyDescriptor lowValue = pd("lowValue", "Unterer Wert", "Position des linken Griffs");
            PropertyDescriptor highValue = pd("highValue", "Oberer Wert", "Position des rechten Griffs");
            PropertyDescriptor thumbSize = pd("thumbSize", "Griffgroesse", null);
            PropertyDescriptor tickCount = pd("tickCount", "Ticks", "Anzahl Skalenstriche");
            PropertyDescriptor showValueBubble = pd("showValueBubble", "Werte-Pill", null);
            PropertyDescriptor glowEnabled = pd("glowEnabled", "Glow", null);
            PropertyDescriptor idleWaveEnabled = pd("idleWaveEnabled", "Idle-Welle", "Welle auch ohne Interaktion");
            PropertyDescriptor animated = pd("animated", "Animiert", null);
            PropertyDescriptor overshoot = pd("overshoot", "Overshoot", "Ueberschwingen beim Gleiten (0..0.3)");
            PropertyDescriptor liquidTop = pd("liquidColorTop", "Liquid oben", null);
            PropertyDescriptor liquidBottom = pd("liquidColorBottom", "Liquid unten", null);

            return new PropertyDescriptor[]{
                    variant, lowValue, highValue, thumbSize, tickCount, showValueBubble,
                    glowEnabled, idleWaveEnabled, animated, overshoot, liquidTop, liquidBottom
            };
        } catch (IntrospectionException ex) {
            return null;
        }
    }

    private PropertyDescriptor pd(String name, String display, String desc) throws IntrospectionException {
        PropertyDescriptor p = new PropertyDescriptor(name, FRangeSlider.class);
        p.setDisplayName(display);
        if (desc != null) {
            p.setShortDescription(desc);
        }
        return p;
    }

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case ICON_COLOR_16x16:
            case ICON_MONO_16x16:
                return paintIcon(16);
            case ICON_COLOR_32x32:
            case ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return null;
        }
    }

    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);
            float d = dim;

            float trackH = Math.max(3f, d * 0.20f);
            float trackY = (d - trackH) / 2f;
            float trackX = d * 0.10f;
            float trackW = d - 2 * trackX;

            // 1) Glasierte Spur (Groove)
            RoundRectangle2D groove = new RoundRectangle2D.Float(
                    trackX, trackY, trackW, trackH, trackH, trackH);
            g2.setColor(FIconPaint.GLASS_BODY);
            g2.fill(groove);
            FIconPaint.rim(g2, groove, Math.max(1f, d * 0.04f));

            // 2) Fuellzone zwischen den Griffen (Tuerkis -> Wein)
            float fillLeft = trackX + trackW * 0.28f;
            float fillRight = trackX + trackW * 0.72f;
            RoundRectangle2D fill = new RoundRectangle2D.Float(
                    fillLeft, trackY, fillRight - fillLeft, trackH, trackH, trackH);
            Shape oldClip = g2.getClip();
            g2.clip(fill);
            g2.setPaint(new LinearGradientPaint(
                    fillLeft, trackY, fillRight, trackY,
                    new float[]{0f, 1f},
                    new Color[]{FIconPaint.WINE_RED, FIconPaint.TURQUOISE}));
            g2.fill(fill);
            FIconPaint.shine(g2, fillLeft, trackY, (fillRight - fillLeft), trackH * 0.5f);
            g2.setClip(oldClip);

            // 3) Zwei Glasthumbs
            float thumbR = d * 0.16f;
            paintThumb(g2, fillLeft, d / 2f, thumbR, d);
            paintThumb(g2, fillRight, d / 2f, thumbR, d);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paintThumb(Graphics2D g2, float cx, float cy, float r, float d) {
        Ellipse2D body = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setPaint(new LinearGradientPaint(
                cx, cy - r, cx, cy + r,
                new float[]{0f, 1f},
                new Color[]{FIconPaint.alpha(FIconPaint.GLASS_BODY, 220), FIconPaint.TURQUOISE}));
        g2.fill(body);
        g2.setColor(FIconPaint.alpha(FIconPaint.HIGHLIGHT, 170));
        g2.fill(new Ellipse2D.Float(cx - r * 0.5f, cy - r * 0.7f, r * 0.8f, r * 0.5f));
        g2.setStroke(new BasicStroke(Math.max(1f, d * 0.045f)));
        g2.setColor(FIconPaint.GLASS_RIM);
        g2.draw(body);
    }
}
