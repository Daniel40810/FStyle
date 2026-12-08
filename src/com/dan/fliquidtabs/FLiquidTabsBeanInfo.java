package com.dan.fliquidtabs;

import java.awt.Color;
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
 * BeanInfo für {@link FLiquidTabs}. Zeigt Leiste <i>und</i> Inhaltsfläche;
 * der Tropfen wird von {@link FLiquidTabBarBeanInfo} gemalt &mdash; kein
 * Bild-Asset.
 *
 * @author com.dan
 */
public class FLiquidTabsBeanInfo extends SimpleBeanInfo {

    private static final Class<FLiquidTabs> BEAN = FLiquidTabs.class;

    private static final Color CONTENT = new Color(0x12, 0x14, 0x1E);
    private static final Color RIM     = new Color(140, 200, 255, 110);

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:  return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:  return paint(32);
            default: return null;
        }
    }

    private Image paint(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            float pad = s * 0.06f;
            float w = s - 2 * pad;
            float barY = s * 0.10f;
            float barH = s * 0.34f;

            // Inhaltsfläche unter der Leiste
            float cy = barY + barH;
            float ch = s - cy - pad;
            float arc = s * 0.16f;
            g.setColor(CONTENT);
            g.fill(new RoundRectangle2D.Float(pad, cy, w, ch, arc, arc));
            g.setColor(RIM);
            g.setStroke(new java.awt.BasicStroke(Math.max(0.8f, s / 26f)));
            g.draw(new RoundRectangle2D.Float(pad, cy, w, ch, arc, arc));

            // Leiste mit Tropfen
            FLiquidTabBarBeanInfo.paintBarIcon(g, s, barY, barH);

        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",                    "Datenmodell (FLiquidTabsModel) mit den Tabs"),
                    pd("selectedIndex",            "Index des gewählten Tabs"),
                    pd("placement",                "Lage der Leiste (oben / unten)"),
                    pd("overflow",                 "Verhalten bei zu vielen Tabs"),

                    pd("contentFadeEnabled",       "Inhalte beim Wechsel überblenden"),
                    pd("contentFadeSpeed",         "Geschwindigkeit der Überblendung"),
                    pd("contentSlide",             "Versatz, um den die Inhalte gegeneinander gleiten"),
                    pd("contentBackground",        "Hintergrundfarbe der Inhaltsfläche"),
                    pd("contentBackgroundPainted", "Inhaltsfläche einfärben"),

                    pd("popupBackground",          "Hintergrund der Überlauf-Liste"),
                    pd("popupRim",                 "Randfarbe der Überlauf-Liste"),
                    pd("popupArc",                 "Eckenradius der Überlauf-Liste"),
                    pd("popupRowHeight",           "Zeilenhöhe der Überlauf-Liste"),
                    pd("popupMaxRows",             "Maximal sichtbare Zeilen (darüber wird gescrollt)"),
                    pd("popupWidthMax",            "Maximale Breite der Überlauf-Liste"),

                    expert("bar", "Die eingebettete Leiste — hier sitzen Farben und Tropfen-Physik"),
            };
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, BEAN);
        d.setShortDescription(desc);
        return d;
    }

    private static PropertyDescriptor expert(String name, String desc)
            throws IntrospectionException {
        PropertyDescriptor d = pd(name, desc);
        d.setExpert(true);
        return d;
    }
}
