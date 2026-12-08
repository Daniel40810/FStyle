package com.dan.fdatastream;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Anbindung für {@link FDataStream}.
 *
 * <p>Das Icon wird programmatisch gemalt (keine externen Bild-Assets): drei
 * gestapelte Glaskapseln mit Türkis&rarr;Weinrot-Verlauf, Statuspunkt und
 * Rim-Glanz.</p>
 *
 * @author com.dan
 */
public class FDataStreamBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED  = new Color(0x8B, 0x00, 0x24);
    private static final Color GLASS_RIM = new Color(140, 200, 255, 170);
    private static final Color HIGHLIGHT = new Color(255, 255, 255, 150);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FDataStream.class);
        bd.setDisplayName("F DataStream");
        bd.setShortDescription("Kapsel-Tabelle im F-Stil: animierte Alternative zu JTable "
                + "mit Spring-Sort, Morph-Expand, Liquid-Säulen und Ink-Dissolve.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    describe("variant",       "Erscheinungsbild (Glas, Minimal, Dicht)"),
                    describe("animated",      "Alle Animationen ein-/ausschalten"),
                    describe("headerVisible", "Kopfzeile mit Lane-Titeln anzeigen"),
                    describe("rowHeight",     "Höhe einer Kapsel in px"),
                    describe("rowGap",        "Abstand zwischen den Kapseln in px"),
                    describe("arc",           "Eckenradius der Kapsel (999 = Pille)"),
                    describe("detailHeight",  "Höhe des aufgeklappten Detailbereichs"),
                    describe("filterText",    "Filtertext — nicht passende Kapseln zerfallen"),
                    describe("sortLane",      "Index der Sortier-Lane (-1 = unsortiert)"),
                    describe("sortAscending", "Sortierrichtung"),
                    describe("primaryColor",  "Primärfarbe (Säulen, Selektion, Puls)"),
                    describe("accentColor",   "Akzentfarbe"),
                    describe("bodyColor",     "Grundfarbe des Kapselkörpers"),
                    describe("rimColor",      "Farbe des Glasrands"),
                    describe("textColor",     "Textfarbe"),
                    describe("mutedColor",    "Gedämpfte Textfarbe"),
                    describe("shineColor",    "Farbe des Glanzlichts"),
                    describe("shadowColor",   "Schattenfarbe"),
                    describe("backgroundColor", "Hintergrund (nur bei opaque)")
            };
        } catch (IntrospectionException e) {
            return null;   // Introspection übernimmt
        }
    }

    private static PropertyDescriptor describe(String name, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDataStream.class);
        pd.setShortDescription(desc);
        return pd;
    }

    @Override
    public Image getIcon(int iconKind) {
        switch (iconKind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paintIcon(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paintIcon(32);
            default:
                return paintIcon(16);
        }
    }

    /** Malt das Palette-Icon in der gewünschten Kantenlänge. */
    protected Image paintIcon(int d) {
        BufferedImage img = new BufferedImage(d, d, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            float pad = d * 0.09f;
            float w = d - pad * 2f;
            float h = d * 0.20f;
            float gap = d * 0.075f;
            float y = pad + d * 0.055f;

            for (int i = 0; i < 3; i++) {
                RoundRectangle2D cap = new RoundRectangle2D.Float(pad, y, w, h, h, h);

                g2.setPaint(new GradientPaint(pad, y, blend(TURQUOISE, WINE_RED, i * 0.42f),
                        pad, y + h, darken(blend(TURQUOISE, WINE_RED, i * 0.42f))));
                g2.fill(cap);

                // Füllstand als hellerer Kopf
                float fill = (i == 0) ? 0.72f : (i == 1 ? 0.46f : 0.24f);
                java.awt.Shape old = g2.getClip();
                g2.clip(cap);
                g2.setColor(new Color(255, 255, 255, 46));
                g2.fillRect((int) pad, (int) y, (int) (w * fill), (int) Math.max(1f, h * 0.5f));
                g2.setClip(old);

                // Rim
                g2.setStroke(new BasicStroke(Math.max(0.8f, d * 0.045f)));
                g2.setColor(GLASS_RIM);
                g2.draw(cap);

                // Statuspunkt
                float dr = h * 0.20f;
                g2.setColor(HIGHLIGHT);
                g2.fill(new Ellipse2D.Float(pad + h * 0.32f - dr, y + h / 2f - dr, dr * 2, dr * 2));

                y += h + gap;
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    private static Color blend(Color a, Color b, float t) {
        float u = Math.max(0f, Math.min(1f, t));
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * u),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * u),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * u));
    }

    private static Color darken(Color c) {
        return new Color(Math.round(c.getRed() * 0.62f),
                         Math.round(c.getGreen() * 0.62f),
                         Math.round(c.getBlue() * 0.62f));
    }
}
