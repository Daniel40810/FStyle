package com.dan.faquarium;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.awt.Image;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Anbindung fuer {@link FDataAquarium}.
 *
 * <p>Das Icon wird programmatisch gemalt (keine externen Bild-Assets): ein Becken im
 * Tuerkis-Wein-Verlauf mit Glasrahmen, zwei schwebenden Objekten und aufsteigenden Blasen.
 * Beide von NetBeans angefragten Groessen (16 und 32) werden separat gezeichnet statt eine
 * skalierte Fassung zu liefern — bei 16&nbsp;px waere eine heruntergerechnete 32er-Version
 * nur noch Matsch.</p>
 */
public class FDataAquariumBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00B5AD);
    private static final Color WINE = new Color(0x8B0024);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FDataAquarium.class);
        bd.setDisplayName("FDataAquarium");
        bd.setShortDescription("Unterwasser-Datenbecken: Phong-beleuchtete Datenpunkte in einem "
                + "Glaskasten, mit Stroemung, Blasen, Sandboden und Schattenwurf.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("animated", "Animation laeuft (Stroemung, Blasen, Rotation)"));
            list.add(describe("tankWidth", "Innenbreite des Beckens in Weltkoordinaten"));
            list.add(describe("tankHeight", "Innenhoehe des Beckens in Weltkoordinaten"));
            list.add(describe("tankDepth", "Innentiefe des Beckens in Weltkoordinaten"));
            list.add(describe("waterTopColor", "Wasserfarbe oben (Verlauf-Startfarbe)"));
            list.add(describe("waterBottomColor", "Wasserfarbe unten (Verlauf-Endfarbe)"));
            list.add(describe("sandColor", "Grundfarbe des Sandbodens"));
            list.add(describe("glassTint", "Eigenfarbe der Glaswaende"));
            list.add(describe("glassOpacity", "Deckkraft der Glaswaende, 0..1"));
            list.add(describe("glassFresnelPower", "Haerte des Randglanzes am Glas, 0.5..8"));
            list.add(describe("ambientIntensity", "Umgebungslichtanteil, 0..2"));
            list.add(describe("showGlass", "Glaswaende zeichnen"));
            list.add(describe("showSand", "Sandboden zeichnen"));
            list.add(describe("showShadows", "Schattenwurf auf den Boden berechnen"));
            list.add(describe("showCaustics", "Lichtnetz (Kaustik) auf dem Sandboden"));
            list.add(describe("showBubbles", "Aufsteigende Blasen zeichnen"));
            list.add(describe("showVignette", "Randabdunkelung"));
            list.add(describe("yaw", "Kamera-Drehung um die Hochachse (rad)"));
            list.add(describe("pitch", "Kamera-Neigung (rad)"));
            list.add(describe("distance", "Kamera-Abstand zum Beckenmittelpunkt"));
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt dann vollstaendig
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private static PropertyDescriptor describe(String name, String description) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDataAquarium.class);
        pd.setShortDescription(description);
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
                return null;
        }
    }

    private static Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float inset = size * 0.09f;
            float w = size - inset * 2f;
            float h = size - inset * 2f;
            float arc = size * 0.22f;

            // Beckenkoerper: Wasserverlauf Tuerkis -> Wein
            RoundRectangle2D.Float tank = new RoundRectangle2D.Float(inset, inset, w, h, arc, arc);
            g.setPaint(new GradientPaint(inset, inset, TURQUOISE.darker(),
                    inset, inset + h, WINE.darker()));
            g.fill(tank);

            // Sandboden
            g.setColor(new Color(0xC8, 0xB4, 0x8A, 210));
            g.fill(new RoundRectangle2D.Float(inset, inset + h * 0.72f, w, h * 0.28f, arc * 0.6f, arc * 0.6f));

            // Zwei schwebende Datenobjekte: Kugel und Oktaeder
            float r = size * 0.14f;
            g.setColor(new Color(0x7F, 0xF2, 0xEC, 235));
            g.fill(new Ellipse2D.Float(inset + w * 0.22f, inset + h * 0.30f, r * 2f, r * 2f));

            float ox = inset + w * 0.66f;
            float oy = inset + h * 0.50f;
            float od = size * 0.15f;
            int[] xs = new int[]{Math.round(ox), Math.round(ox + od), Math.round(ox), Math.round(ox - od)};
            int[] ys = new int[]{Math.round(oy - od), Math.round(oy), Math.round(oy + od), Math.round(oy)};
            g.setColor(new Color(0xFF, 0xC8, 0x6E, 235));
            g.fillPolygon(xs, ys, 4);

            // Blasen
            g.setColor(new Color(255, 255, 255, 180));
            float br = Math.max(1f, size * 0.045f);
            g.fill(new Ellipse2D.Float(inset + w * 0.42f, inset + h * 0.62f, br * 2f, br * 2f));
            g.fill(new Ellipse2D.Float(inset + w * 0.48f, inset + h * 0.40f, br * 1.5f, br * 1.5f));
            g.fill(new Ellipse2D.Float(inset + w * 0.38f, inset + h * 0.22f, br, br));

            // Glasrahmen + Shine
            g.setColor(new Color(0x7F, 0xD9, 0xD4, 220));
            g.setStroke(new java.awt.BasicStroke(Math.max(1f, size * 0.055f)));
            g.draw(tank);

            g.setPaint(new GradientPaint(inset, inset, new Color(255, 255, 255, 110),
                    inset, inset + h * 0.45f, new Color(255, 255, 255, 0)));
            g.fill(new RoundRectangle2D.Float(inset + 1, inset + 1, w - 2, h * 0.45f, arc, arc));
        } finally {
            g.dispose();
        }
        return img;
    }
}
