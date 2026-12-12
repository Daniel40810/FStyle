package com.dan.fscatterchart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten für {@link FScatterChart}. Das Icon wird programmatisch
 * gemalt (Punktwolke mit Ausgleichsgerade auf Glas) &mdash; keine Bild-Assets.
 *
 * @author com.dan
 */
public class FScatterChartBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);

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

    private Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            float s = size;
            RoundRectangle2D body = new RoundRectangle2D.Float(s * 0.04f, s * 0.04f, s * 0.92f, s * 0.92f, s * 0.24f, s * 0.24f);
            g.setPaint(new GradientPaint(0, 0, new Color(0x1B, 0x25, 0x30), 0, s, new Color(0x10, 0x16, 0x1E)));
            g.fill(body);
            g.setStroke(new BasicStroke(Math.max(1f, s * 0.05f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 255, 255, 130));
            g.draw(new Line2D.Float(s * 0.18f, s * 0.76f, s * 0.84f, s * 0.26f));
            float[][] dots = {{0.24f, 0.70f}, {0.36f, 0.58f}, {0.44f, 0.68f}, {0.54f, 0.44f}, {0.66f, 0.48f}, {0.76f, 0.28f}};
            float r = Math.max(1.1f, s * 0.075f);
            for (int i = 0; i < dots.length; i++) {
                g.setColor(i % 2 == 0 ? TURQUOISE : new Color(0xE0, 0x3A, 0x5C));
                g.fill(new Ellipse2D.Float(dots[i][0] * s - r, dots[i][1] * s - r, r * 2, r * 2));
            }
            g.setStroke(new BasicStroke(Math.max(1f, s * 0.045f)));
            g.setPaint(new GradientPaint(0, 0, new Color(0xCF, 0xF7, 0xF4, 210), s, s,
                    new Color(WINE.getRed() + 60, WINE.getGreen() + 40, WINE.getBlue() + 60, 210)));
            g.draw(body);
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("model", "Model", "Datenmodell: Reihen aus Punkten mit x und y"));
            list.add(describe("title", "Titel", "Überschrift über dem Diagramm"));
            list.add(describe("marker", "Punktform", "Glasperle, Ring oder Raute"));
            list.add(describe("pointRadius", "Punktradius", "Radius der Punkte; dichte Wolken zeichnet das Diagramm von selbst kleiner"));
            list.add(describe("showTrendLine", "Ausgleichsgerade", "Je Reihe die Gerade der kleinsten Quadrate"));
            list.add(describe("showGrid", "Raster", "Rasterlinien an den Teilstrichen"));
            list.add(describe("showLegend", "Legende", "Legende ab zwei Reihen; ein Klick blendet eine Reihe aus"));
            list.add(describe("showTooltip", "Tooltip", "Werte des Punkts unter der Maus"));
            list.add(describe("valueFormat", "Zahlenformat", "Muster für Achsen und Tooltip, etwa #,##0.##"));
            list.add(describe("animated", "Animiert", "Punkte wachsen beim Laden ins Bild"));
            list.add(describe("animationSpeed", "Animationstempo", "0.02 (ruhig) bis 0.5 (schnell)"));
            list.add(describe("arc", "Eckenradius", "Rundung der Glasfläche"));
            list.add(describe("panelColorTop", "Fläche oben", "Obere Farbe der Glasfläche; leer: aus dem Thema"));
            list.add(describe("panelColorBottom", "Fläche unten", "Untere Farbe der Glasfläche; leer: aus dem Thema"));
            list.add(describe("gridColor", "Rasterfarbe", "Farbe der Rasterlinien; leer: aus dem Thema"));
            list.add(describe("textColor", "Textfarbe", "Farbe von Titel und Werten; leer: aus dem Thema"));
            list.add(describe("axisTextColor", "Achsentext", "Farbe der Achsenbeschriftung; leer: aus dem Thema"));
        } catch (IntrospectionException ex) {
            return null;   // dann beschreibt die Introspektion die Properties
        }
        return list.toArray(new PropertyDescriptor[0]);
    }

    private static PropertyDescriptor describe(String name, String display, String description)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, FScatterChart.class);
        d.setDisplayName(display);
        d.setShortDescription(description);
        return d;
    }
}
