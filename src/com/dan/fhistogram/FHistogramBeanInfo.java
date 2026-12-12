package com.dan.fhistogram;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten für {@link FHistogram}. Das Icon wird programmatisch
 * gemalt (glockenförmig gestufte Flüssigkeitssäulen auf Glas) &mdash; keine
 * Bild-Assets.
 *
 * @author com.dan
 */
public class FHistogramBeanInfo extends SimpleBeanInfo {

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
            float[] heights = {0.18f, 0.38f, 0.60f, 0.46f, 0.24f};
            float left = s * 0.16f;
            float w = s * 0.68f / heights.length;
            float base = s * 0.82f;
            for (int i = 0; i < heights.length; i++) {
                float h = heights[i] * s;
                g.setPaint(new GradientPaint(0, base - h, TURQUOISE, 0, base, WINE));
                g.fill(new Rectangle2D.Float(left + i * w, base - h, w - Math.max(0.5f, s * 0.02f), h));
            }
            g.setStroke(new BasicStroke(Math.max(1f, s * 0.045f)));
            g.setColor(new Color(0xCF, 0xF7, 0xF4, 210));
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
            list.add(describe("model", "Model", "Datenmodell: Klassen mit Grenzen und Anzahl, dazu Marken"));
            list.add(describe("title", "Titel", "Überschrift über dem Diagramm"));
            list.add(describe("scale", "Skala", "Höhe der Säulen: Anzahl oder Anteil in Prozent"));
            list.add(describe("showCumulative", "Summenkurve", "Summenkurve über den Säulen, Achse rechts"));
            list.add(describe("showMarkers", "Marken", "Marken des Models als gestrichelte Linien mit Fähnchen"));
            list.add(describe("showValues", "Zahlen", "Höhe über jeder Säule, soweit sie in die Breite passt"));
            list.add(describe("showGrid", "Raster", "Rasterlinien an den Teilstrichen"));
            list.add(describe("showTooltip", "Tooltip", "Grenzen, Anzahl und Anteil der Klasse unter der Maus"));
            list.add(describe("valueFormat", "Zahlenformat", "Muster für Achsen und Tooltip, etwa #,##0.##"));
            list.add(describe("unselectedAlpha", "Deckkraft der übrigen", "Deckkraft der nicht gewählten Säulen (0..1)"));
            list.add(describe("animated", "Animiert", "Säulen steigen beim Laden von links nach rechts"));
            list.add(describe("animationSpeed", "Animationstempo", "0.02 (ruhig) bis 0.5 (schnell)"));
            list.add(describe("arc", "Eckenradius", "Rundung der Glasfläche"));
            list.add(describe("liquidColorTop", "Flüssigkeit oben", "Farbe an der Oberfläche; leer: Primärfarbe des Themas"));
            list.add(describe("liquidColorBottom", "Flüssigkeit unten", "Farbe am Boden; leer: Akzentfarbe des Themas"));
            list.add(describe("panelColorTop", "Fläche oben", "Obere Farbe der Glasfläche; leer: aus dem Thema"));
            list.add(describe("panelColorBottom", "Fläche unten", "Untere Farbe der Glasfläche; leer: aus dem Thema"));
        } catch (IntrospectionException ex) {
            return null;   // dann beschreibt die Introspektion die Properties
        }
        return list.toArray(new PropertyDescriptor[0]);
    }

    private static PropertyDescriptor describe(String name, String display, String description)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, FHistogram.class);
        d.setDisplayName(display);
        d.setShortDescription(description);
        return d;
    }
}
