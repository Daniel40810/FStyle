package com.dan.fcurvelinechart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.awt.image.BufferedImage;

/**
 * BeanInfo fuer den {@link FCurveLineChart} &ndash; liefert das in Code gemalte
 * Palette-Icon (16x16 / 32x32) und gruppiert die wichtigsten Properties fuer die
 * NetBeans-Eigenschaftsliste. Kein externes Bildmaterial noetig.
 */
public class FCurveLineChartBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            // Dunkler Glas-Hintergrund
            int r = size / 4;
            RoundRectangle2D bg = new RoundRectangle2D.Double(1, 1, size - 2, size - 2, r, r);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x1B, 0x20, 0x2E), 0, size, new Color(0x12, 0x14, 0x1E)));
            g2.fill(bg);

            // dezentes Gitter
            g2.setColor(new Color(140, 200, 255, 40));
            g2.setStroke(new BasicStroke(Math.max(0.5f, size / 32f)));
            for (int i = 1; i <= 2; i++) {
                int y = (int) (size * (0.30 + i * 0.22));
                g2.drawLine(3, y, size - 3, y);
            }

            // weiche Kurve (Tuerkis -> Weinrot)
            float inset = size * 0.14f;
            float w = size - inset * 2;
            Path2D.Double path = new Path2D.Double();
            float baseY = size * 0.70f;
            float amp = size * 0.26f;
            int steps = 24;
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                double x = inset + t * w;
                double y = baseY - Math.sin(t * Math.PI * 1.6) * amp * (0.55 + 0.45 * t);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            g2.setPaint(new GradientPaint(inset, 0, new Color(0x00B5AD), inset + w, 0, new Color(0xD8, 0x1E, 0x4A)));
            g2.setStroke(new BasicStroke(Math.max(1.4f, size / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);

            // Glas-Rim
            g2.setColor(new Color(140, 200, 255, 150));
            g2.setStroke(new BasicStroke(Math.max(0.8f, size / 20f)));
            g2.draw(new RoundRectangle2D.Double(1, 1, size - 3, size - 3, r, r));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                prop("title", "Titel ueber dem Chart"),
                prop("animated", "Einfahr-Animation aktiv"),
                prop("animationSpeed", "Easing-Geschwindigkeit (0.02-0.5)"),
                prop("overshootFactor", "Ueberschwing-Anteil (0.0-0.30)"),
                prop("strokeWidth", "Liniendicke der Kurve (1-12)"),
                prop("showLegend", "Glas-Legende anzeigen"),
                prop("showGrid", "Hintergrund-Gitter anzeigen"),
                prop("showTooltip", "Glas-Tooltip beim Hover"),
                prop("showDots", "Markierungspunkte beim Hover"),
                prop("clampToZero", "Kurve ohne negative Werte bleibt ueber der Nulllinie"),
                prop("gridLineCount", "Anzahl Gitterlinien / Achsen-Ticks"),
                prop("valueFormat", "Zahlenformat der Y-Achse"),
                prop("panelColorTop", "Panel-Verlauf oben"),
                prop("panelColorBottom", "Panel-Verlauf unten"),
                prop("glassRimColor", "Farbe des Glasrands"),
                prop("glassBodyColor", "Glasfuellung (transluzent)"),
                prop("gridColor", "Gitterlinien-Farbe"),
                prop("textColor", "Werte-/Tooltip-Textfarbe"),
                prop("axisTextColor", "Achsenbeschriftungs-Farbe"),
                prop("titleColor", "Titelfarbe"),
                prop("arc", "Eckenradius des Panels"),
            };
        } catch (IntrospectionException e) {
            return super.getPropertyDescriptors();
        }
    }

    private PropertyDescriptor prop(String name, String desc) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FCurveLineChart.class);
        pd.setShortDescription(desc);
        return pd;
    }

    @Override
    public BeanInfo[] getAdditionalBeanInfo() {
        return null;
    }
}
