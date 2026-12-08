package com.dan.ftabpane;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FTabPane} mit programmatisch gemalten 16×16- und
 * 32×32-Palette-Icons (kein externes Bild-Asset). Enum-Properties wie
 * {@code tabStyle} erscheinen in NetBeans automatisch als Dropdown.
 *
 * @author com.dan
 */
public class FTabPaneBeanInfo extends SimpleBeanInfo {

    private static final Class<FTabPane> BEAN = FTabPane.class;

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paint(32);
            default:
                return null;
        }
    }

    private Image paint(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float pad = s * 0.10f;
            float arc = s * 0.18f;
            float tabH = s * 0.30f;

            Color top = new Color(0x00, 0xB5, 0xAD);
            Color bot = new Color(0x8B, 0x00, 0x24);
            Color rim = new Color(140, 200, 255, 200);

            // Inhalts-Fläche
            g.setColor(new Color(0x10, 0x14, 0x1C));
            g.fill(new RoundRectangle2D.Float(pad, pad + tabH * 0.6f,
                    s - 2 * pad, s - 2 * pad - tabH * 0.6f, arc, arc));

            // zwei Tabs oben
            float tw = (s - 2 * pad) * 0.42f;
            float ty = pad;
            // aktiver Tab (Gradient)
            g.setPaint(new GradientPaint(0, ty, top, 0, ty + tabH, bot));
            g.fill(new RoundRectangle2D.Float(pad, ty, tw, tabH, arc, arc));
            // inaktiver Tab (dezent)
            g.setColor(new Color(180, 220, 255, 50));
            g.fill(new RoundRectangle2D.Float(pad + tw + s * 0.05f, ty, tw, tabH, arc, arc));

            // Rim um aktiven Tab
            g.setColor(rim);
            g.setStroke(new java.awt.BasicStroke(Math.max(1f, s / 24f)));
            g.draw(new RoundRectangle2D.Float(pad, ty, tw, tabH, arc, arc));

            // Akzent-Unterstrich unter aktivem Tab
            g.setColor(top);
            g.fillRoundRect((int) pad, (int) (ty + tabH - s * 0.06f),
                    (int) tw, Math.max(1, s / 16), s / 16, s / 16);
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                    pd("tabStyle", "Tab-Variante (FILL / OUTLINE / GLOW)"),
                    pd("liquidColorTop", "Akzentfarbe oben (Türkis)"),
                    pd("liquidColorBottom", "Akzentfarbe unten (Weinrot)"),
                    pd("arc", "Eckenradius der Tabs"),
                    pd("tabHeightF", "Mindest-Tabhöhe"),
                    pd("closeable", "Tabs schließbar (Standard)"),
                    pd("scrollableTabs", "Scroll-Leiste statt Umbruch"),
                    pd("hoverEnabled", "Hover-Glas aktiv"),
                    pd("rippleEnabled", "Ripple beim Klick"),
                    pd("contentFadeEnabled", "Content-Fade beim Wechsel"),
                    pd("contextMenuEnabled", "Rechtsklick-Menü"),
                    pd("animated", "Shimmer im Unterstrich")
            };
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, BEAN);
        d.setShortDescription(desc);
        return d;
    }
}
