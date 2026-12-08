package com.dan.fliquidtabs;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FLiquidTabBar}. Die gemalten 16×16- und 32×32-Icons
 * zeigen den abreißenden Quecksilber-Tropfen und benutzen dafür dieselbe
 * {@link FMetaball}-Konstruktion wie die Komponente selbst &mdash; kein
 * Bild-Asset.
 *
 * @author com.dan
 */
public class FLiquidTabBarBeanInfo extends SimpleBeanInfo {

    private static final Class<FLiquidTabBar> BEAN = FLiquidTabBar.class;

    static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    static final Color WINE      = new Color(0x8B, 0x00, 0x24);
    static final Color RIM       = new Color(140, 200, 255, 170);
    static final Color BAR       = new Color(0x1B, 0x25, 0x30);
    static final Color HIGHLIGHT = new Color(255, 255, 255, 150);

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
            paintBarIcon(g, s, s * 0.16f, s * 0.68f);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Leiste mit dem gerade abreißenden Tropfen (auch von FLiquidTabsBeanInfo genutzt). */
    static void paintBarIcon(Graphics2D g, int s, float barY, float barH) {
        float pad = s * 0.06f;
        float barW = s - 2 * pad;
        float arc = s * 0.20f;

        // Leiste
        g.setColor(BAR);
        g.fill(new RoundRectangle2D.Float(pad, barY, barW, barH, arc, arc));

        // Tropfen: großer Kopf rechts, kleiner Rest links, Brücke dazwischen
        float cy = barY + barH * 0.5f;
        float rH = barH * 0.34f;
        float rT = barH * 0.19f;
        float xH = pad + barW * 0.66f;
        float xT = pad + barW * 0.27f;

        Area blob = new Area(new Ellipse2D.Float(xH - rH * 1.6f, cy - rH,
                rH * 3.2f, rH * 2f));
        blob.add(new Area(new Ellipse2D.Float(xT - rT, cy - rT, rT * 2, rT * 2)));
        Path2D.Double b = FMetaball.bridge(xT, cy, rT, xH - rH * 0.6f, cy, rH,
                2.9, 0.62, 3.4);
        if (b != null) blob.add(new Area(b));

        g.setPaint(new GradientPaint(0, cy - rH, TURQUOISE, 0, cy + rH, WINE));
        g.fill(blob);
        g.setColor(new Color(180, 220, 255, 45));
        g.fill(blob);

        // Glanz
        g.setColor(HIGHLIGHT);
        float hr = rH * 0.55f;
        g.fill(new Ellipse2D.Float(xH - hr, cy - rH * 0.55f, hr * 1.6f, hr * 0.7f));

        g.setStroke(new BasicStroke(Math.max(0.8f, s / 24f)));
        g.setColor(RIM);
        g.draw(blob);

        // Akzentkante unten
        g.setPaint(new GradientPaint(pad, 0, TURQUOISE, pad + barW, 0, WINE));
        float ah = Math.max(1f, s / 13f);
        g.fill(new RoundRectangle2D.Float(pad, barY + barH - ah, barW, ah, ah, ah));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",             "Datenmodell (FLiquidTabsModel) mit den Tabs"),
                    pd("selectedIndex",     "Index des gewählten Tabs"),
                    pd("placement",         "Lage der Leiste (oben / unten)"),
                    pd("overflow",          "Verhalten bei zu vielen Tabs"),

                    pd("barHeight",         "Höhe der Leiste in Pixeln"),
                    pd("tabPadX",           "Horizontaler Innenabstand eines Tabs"),
                    pd("tabGap",            "Abstand zwischen zwei Tabs"),
                    pd("tabMarginY",        "Vertikaler Rand — bestimmt die Tropfenhöhe"),
                    pd("indicatorInset",    "Seitliches Einrücken des Tropfens im Tab"),
                    pd("iconSize",          "Kantenlänge des Tab-Symbols"),
                    pd("iconGap",           "Abstand zwischen Symbol und Text"),
                    pd("closeSize",         "Größe des Schließen-Kreuzes"),
                    pd("chevronWidth",      "Breite des Überlauf-Chevrons"),
                    pd("edgeFadeWidth",     "Breite der Randabblendung beim Scrollen"),
                    pd("rimStrokeWidth",    "Strichbreite des Glasrands"),
                    pd("accentHeight",      "Höhe der Akzentkante"),

                    pd("headStiffness",     "Federhärte des führenden Tropfens"),
                    pd("headDamping",       "Dämpfung des führenden Tropfens (niedriger = mehr Überschwingen)"),
                    pd("tailStiffness",     "Federhärte des zurückbleibenden Rests"),
                    pd("tailDamping",       "Dämpfung des zurückbleibenden Rests"),
                    pd("widthEase",         "Easing der Tropfenbreite"),
                    pd("wobbleAmount",      "Stärke des Nachwobbelns beim Ankommen"),
                    pd("wobbleDecay",       "Abklingen des Wobbelns pro Frame"),
                    pd("wobbleSpeed",       "Frequenz des Wobbelns"),
                    pd("stretchFactor",     "Längung des Tropfens durch Eigengeschwindigkeit"),
                    pd("breakDistanceFactor", "Abstand, bei dem der Faden reißt (Vielfaches der Radien)"),
                    pd("curvature",         "Wölbung der Fadenflanken (0..1)"),
                    pd("handleSize",        "Länge der Bézier-Griffe des Fadens"),
                    pd("hoverEaseIn",       "Easing beim Hover-Aufblenden"),
                    pd("hoverEaseOut",      "Easing beim Hover-Ausblenden"),
                    pd("rippleSpeed",       "Ausbreitung des Klick-Ripples"),
                    pd("rippleFade",        "Abklingen des Klick-Ripples"),
                    pd("scrollEase",        "Easing beim Scrollen der Leiste"),

                    pd("liquidColorTop",    "Tropfenfarbe oben (Türkis)"),
                    pd("liquidColorBottom", "Tropfenfarbe unten (Weinrot)"),
                    pd("barColor",          "Grundfarbe der Leiste"),
                    pd("glassRim",          "Farbe des Glasrands"),
                    pd("glassBody",         "Farbe der Glasfüllung"),
                    pd("glassHighlight",    "Farbe des Glanzlichts"),
                    pd("shadowColor",       "Schattenfarbe"),
                    pd("glowColor",         "Farbe des Leuchthofs"),
                    pd("rippleColor",       "Farbe von Ripple und Spritzer"),
                    pd("textColor",         "Textfarbe nicht gewählter Tabs"),
                    pd("selectedTextColor", "Textfarbe des gewählten Tabs"),
                    pd("badgeColor",        "Hintergrundfarbe des Badges"),
                    pd("badgeTextColor",    "Textfarbe des Badges"),
                    pd("accentColor",       "Farbe der Akzentkante"),

                    pd("animated",          "Animation aktiv"),
                    pd("rippleEnabled",     "Ripple beim Klick aktiv"),
                    pd("indicatorGlow",     "Leuchthof um den Tropfen"),
                    pd("splashOnBreak",     "Spritzer im Moment des Abrisses"),
                    pd("showIcons",         "Symbole anzeigen"),
                    pd("showLabels",        "Beschriftungen anzeigen"),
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
}
