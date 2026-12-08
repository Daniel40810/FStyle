package com.dan.fprismchart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Palette-Metadaten für {@link FPrismChart}. Das Icon wird programmatisch gemalt
 * (Glasprisma mit weißem Einfallsstrahl und aufgefächertem Spektrum) — keine Bild-Assets.
 *
 * @author com.dan
 */
public class FPrismChartBeanInfo extends SimpleBeanInfo {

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
            float cx = s * 0.44f;
            float cy = s * 0.52f;
            float r = s * 0.30f;

            // Einfallender weißer Strahl von links
            g.setStroke(new BasicStroke(Math.max(1f, s * 0.075f), BasicStroke.CAP_ROUND, 0));
            g.setColor(new Color(0xFF, 0xFF, 0xFF, 210));
            g.draw(new Line2D.Float(s * 0.03f, cy - r * 0.18f, cx - r * 0.42f, cy - r * 0.18f));

            // Aufgefächertes Spektrum nach rechts
            float[] hues = {0.00f, 0.10f, 0.17f, 0.33f, 0.55f, 0.72f};
            float exX = cx + r * 0.44f;
            float exY = cy - r * 0.16f;
            g.setStroke(new BasicStroke(Math.max(1f, s * 0.070f), BasicStroke.CAP_ROUND, 0));
            for (int i = 0; i < hues.length; i++) {
                double a = Math.toRadians(16 - i * 11.5);
                float len = s * 0.44f;
                g.setColor(new Color(Color.HSBtoRGB(hues[i], 0.85f, 1.0f) & 0xFFFFFF | 0xDC000000, true));
                g.draw(new Line2D.Float(exX, exY,
                        exX + (float) Math.cos(a) * len,
                        exY - (float) Math.sin(a) * len));
            }

            // Glasprisma (Dreieck) mit Türkis→Wein-Verlauf
            GeneralPath tri = new GeneralPath();
            tri.moveTo(cx, cy - r);
            tri.lineTo(cx - r * 0.87f, cy + r * 0.52f);
            tri.lineTo(cx + r * 0.87f, cy + r * 0.52f);
            tri.closePath();

            g.setPaint(new GradientPaint(cx - r, cy - r, new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(),
                    TURQUOISE.getBlue(), 190),
                    cx + r, cy + r, new Color(WINE.getRed(), WINE.getGreen(), WINE.getBlue(), 205)));
            g.fill(tri);

            // Glas-Rim + Shine
            g.setStroke(new BasicStroke(Math.max(1f, s * 0.055f)));
            g.setColor(new Color(0xCF, 0xF7, 0xF4, 220));
            g.draw(tri);
            g.setColor(new Color(0xFF, 0xFF, 0xFF, 120));
            g.draw(new Line2D.Float(cx - r * 0.12f, cy - r * 0.72f, cx - r * 0.60f, cy + r * 0.34f));
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("model", "Model", "Datenmodell der Kategorien (Strahlbreite = Anteil)"));
            list.add(describe("spectrumPreset", "Spektrum", "Farbzuordnung der gebrochenen Strahlen"));
            list.add(describe("prismShape", "Prismenform", "Querschnitt des Glaskörpers"));
            list.add(describe("rayLabelMode", "Beschriftung", "Beschriftung an der Strahlspitze"));
            list.add(describe("prismRadius", "Prismenradius", "Umkreisradius des Querschnitts"));
            list.add(describe("prismDepth", "Prismentiefe", "Ausdehnung entlang der Prismenachse"));
            list.add(describe("rayLength", "Strahllänge", "Länge der aufgefächerten Strahlen"));
            list.add(describe("beamLength", "Einfallslänge", "Länge des weißen Einfallsstrahls"));
            list.add(describe("fanSpreadDeg", "Fächerwinkel", "Gesamter Öffnungswinkel des Spektrums in Grad"));
            list.add(describe("baseDeviationDeg", "Grundablenkung", "Mittlere Ablenkung des Fächers in Grad"));
            list.add(describe("rayGapDeg", "Strahlabstand", "Winkelabstand zwischen zwei Strahlen in Grad"));
            list.add(describe("glassColor", "Glasfarbe", "Grundfarbe des Phong-beleuchteten Glases"));
            list.add(describe("glassAlpha", "Glas-Deckkraft", "Transparenz des Glaskörpers (0..1)"));
            list.add(describe("rayAlpha", "Strahl-Deckkraft", "Deckkraft der Spektralstrahlen (0..1)"));
            list.add(describe("ambientIntensity", "Umgebungslicht", "Ambienter Lichtanteil (0..1)"));
            list.add(describe("distance", "Kameraabstand", "Abstand der Orbit-Kamera (wirkt als Zoom-Startwert)"));
            list.add(describe("autoFit", "Auto-Fit", "Szene automatisch vollständig einpassen"));
            list.add(describe("fitMargin", "Fit-Rand", "Ausgenutzter Anteil der Komponentenfläche (0..1)"));
            list.add(describe("yaw", "Kamera-Yaw", "Horizontaler Orbit-Winkel im Bogenmaß"));
            list.add(describe("pitch", "Kamera-Pitch", "Vertikaler Orbit-Winkel im Bogenmaß"));
            list.add(describe("autoRotate", "Auto-Rotation", "Kamera dreht sich selbsttätig"));
            list.add(describe("autoRotateSpeed", "Rotationstempo", "Yaw-Zuwachs pro Frame"));
            list.add(describe("animated", "Animiert", "Reveal-, Hover- und Schimmer-Animation aktiv"));
            list.add(describe("showIncidentBeam", "Einfallsstrahl", "Weißen Einfallsstrahl zeichnen"));
            list.add(describe("showInternalBeam", "Innenstrahl", "Strahlverlauf im Glas andeuten"));
            list.add(describe("showPrismWireframe", "Glaskanten", "Kantenlinien des Glaskörpers zeichnen"));
            list.add(describe("showBackdrop", "Hintergrund", "Radialen Theme-Hintergrund malen"));
            list.add(describe("showTooltip", "Hover-Overlay", "Detail-Overlay beim Überfahren eines Strahls"));
            list.add(describe("selectedIndex", "Auswahlindex", "Index des ausgewählten Strahls, -1 = keine"));
        } catch (IntrospectionException ex) {
            return null;
        }
        return list.toArray(new PropertyDescriptor[list.size()]);
    }

    private static PropertyDescriptor describe(String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FPrismChart.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        return pd;
    }
}
