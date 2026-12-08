package com.dan.fspectrometer;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FSpectrometer}. Die 16×16- und 32×32-Icons werden
 * programmatisch gemalt &mdash; Prisma mit einfallendem Strahl und
 * aufgefächertem Spektrum, die Farben aus {@link FWavelength} berechnet, das
 * Leuchten über denselben {@link FGlowBuffer} wie die Komponente.
 *
 * @author com.dan
 */
public class FSpectrometerBeanInfo extends SimpleBeanInfo {

    private static final Class<FSpectrometer> BEAN = FSpectrometer.class;

    private static final Color BACK = new Color(0x0B, 0x10, 0x18);
    private static final Color RIM  = new Color(140, 200, 255, 170);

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

            float pad = Math.max(1f, s * 0.07f);
            float w = s - 2 * pad;
            float h = s - 2 * pad;

            g.setColor(BACK);
            g.fill(new RoundRectangle2D.Float(pad, pad, w, h,
                    Math.max(2f, s * 0.16f), Math.max(2f, s * 0.16f)));

            // Prisma links oben
            float px = pad + w * 0.30f;
            float py = pad + h * 0.14f;
            float ps = w * 0.34f;
            Path2D.Float tri = new Path2D.Float();
            tri.moveTo(px, py);
            tri.lineTo(px + ps * 0.5f, py + ps * 0.866f);
            tri.lineTo(px - ps * 0.5f, py + ps * 0.866f);
            tri.closePath();

            // einfallender Strahl
            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.055f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(0xEA, 0xFB, 0xFF));
            g.draw(new java.awt.geom.Line2D.Float(pad + w * 0.06f, py + ps * 0.55f,
                    px - ps * 0.22f, py + ps * 0.50f));

            // Spektralband unten, echte Wellenlängenfarben
            float by = pad + h * 0.62f;
            float bh = Math.max(2.5f, h * 0.26f);
            int cols = Math.max(12, (int) w);
            FGlowBuffer buf = new FGlowBuffer(s, s);
            for (int i = 0; i < cols; i++) {
                double u = i / (double) (cols - 1);
                double nm = 380 + u * 400;
                Color c = FWavelength.toColor(nm, 1.0);
                float x = pad + (float) (u * w);
                g.setColor(c);
                g.fill(new Rectangle2D.Float(x, by, Math.max(1f, w / cols + 0.6f), bh));
                if (i % Math.max(1, cols / 8) == 0) {
                    buf.addDisc(x, by + bh * 0.5, bh * 0.55,
                            c.getRed(), c.getGreen(), c.getBlue(), 0.22);
                }
            }
            buf.drawTo(g);

            // Fächer vom Prisma zum Band
            Path2D.Float fan = new Path2D.Float();
            fan.moveTo(px + ps * 0.30f, py + ps * 0.62f);
            fan.lineTo(pad, by);
            fan.lineTo(pad + w, by);
            fan.closePath();
            g.setColor(new Color(0xEA, 0xFB, 0xFF, 26));
            g.fill(fan);

            // Prisma über dem Fächer
            g.setColor(new Color(180, 220, 255, 60));
            g.fill(tri);
            g.setStroke(new BasicStroke(Math.max(0.8f, s * 0.045f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(RIM);
            g.draw(tri);

            // Rahmen
            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.05f)));
            g.setColor(RIM);
            g.draw(new RoundRectangle2D.Float(pad, pad, w, h,
                    Math.max(2f, s * 0.16f), Math.max(2f, s * 0.16f)));
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",              "Datenmodell (FSpectrometerModel) mit den Linien der Quelle"),
                    pd("mode",               "Emission, Absorption oder reines Kontinuum"),
                    pd("tint",               "Farbgebung: Echtfarbe aus der Wellenlänge oder Ersatzskala"),
                    pd("mapping",            "Abbildung des Linienwerts auf Nanometer"),
                    pd("scanProgress",       "Belichtungsfortschritt 0..1 — auch von Hand setzbar"),

                    pd("padding",            "Außenabstand in Pixeln"),
                    pd("headHeight",         "Höhe des Kopfbereichs mit Lampe und Prisma"),
                    pd("bandHeight",         "Höhe des Spektralbands"),
                    pd("scaleHeight",        "Höhe der Wellenlängenskala"),
                    pd("curveGap",           "Abstand zwischen Skala und Intensitätskurve"),
                    pd("prismSize",          "Kantenlänge des Prismas"),
                    pd("bandArc",            "Eckenradius des Spektralbands"),
                    pd("rimStrokeWidth",     "Strichbreite der Glasränder"),

                    pd("minWavelength",      "Linkes Ende des dargestellten Bereichs in nm"),
                    pd("maxWavelength",      "Rechtes Ende des dargestellten Bereichs in nm"),
                    pd("prismDispersion",    "0 = lineare Skala, 1 = volle Prismendispersion"),
                    pd("lineSharpness",      "Grundbreite einer Linie in Pixeln"),
                    pd("glowSpread",         "Radius des Leuchthofs als Vielfaches der Linienbreite"),
                    pd("glowIntensity",      "Deckkraft des Leuchtens um die Linien"),
                    pd("continuumBrightness","Helligkeit des durchgehenden Farbbands"),
                    pd("absorptionDepth",    "Wie schwarz eine Absorptionslinie wird"),
                    pd("flickerAmount",      "Flackern der Linien wie bei einer Gasentladung"),
                    pd("driftAmount",        "Langsames Wandern der Kalibrierung in Pixeln"),
                    pd("curveHeadroom",      "Anteil der Kurvenhöhe für den höchsten Peak"),

                    pd("scanSpeed",          "Fortschritt der Belichtung pro Frame"),
                    pd("igniteSpread",       "Anteil des Scans, über den die Linien zünden"),
                    pd("igniteRamp",         "Wie schnell eine einzelne Linie hochkommt"),
                    pd("flashAmount",        "Stärke des Blitzes im Moment des Zündens"),
                    pd("loopPause",          "Frames Pause vor dem nächsten Durchlauf"),

                    pd("housingColor",       "Grundfarbe des Messfelds hinter der Kurve"),
                    pd("bandBackColor",      "Untergrund des Spektralbands"),
                    pd("bandRimColor",       "Randfarbe des Spektralbands"),
                    pd("lampColor",          "Farbe der Lichtquelle"),
                    pd("beamColor",          "Farbe des einfallenden Strahls"),
                    pd("prismColor",         "Glasfarbe des Prismas"),
                    pd("prismRimColor",      "Randfarbe des Prismas"),
                    pd("scaleColor",         "Farbe der Skalenstriche"),
                    pd("scaleLabelColor",    "Farbe der Skalenbeschriftung"),
                    pd("curveGridColor",     "Farbe des Rasters hinter der Kurve"),
                    pd("curveAxisColor",     "Farbe der Grundlinie der Kurve"),
                    pd("curveLineColor",     "Farbe des Kurvenzugs"),
                    pd("cursorColor",        "Farbe des Messcursors"),
                    pd("selectionColor",     "Farbe der Auswahlmarkierung"),
                    pd("labelColor",         "Farbe der Ableseanzeigen"),
                    pd("statusColor",        "Farbe der Statuszeile"),
                    pd("glassHighlight",     "Farbe der Glanzlichter"),
                    pd("shadowColor",        "Schattenfarbe"),

                    pd("animated",           "Dauer-Animationen (Flackern, Staub) laufen"),
                    pd("autoScan",           "Startet den Scan, sobald die Komponente sichtbar wird"),
                    pd("loop",               "Wiederholt den Scan endlos"),
                    pd("glowEnabled",        "Leuchthof um die Linien (kostet Rechenzeit)"),
                    pd("glassEffects",       "Glanz und Reflexe auf dem Band"),
                    pd("prismVisible",       "Kopfbereich mit Lampe, Strahl und Prisma anzeigen"),
                    pd("beamVisible",        "Einfallenden Strahl anzeigen"),
                    pd("dustVisible",        "Staubteilchen im Strahl anzeigen"),
                    pd("bandVisible",        "Spektralband anzeigen"),
                    pd("scaleVisible",       "Wellenlängenskala anzeigen"),
                    pd("curveVisible",       "Intensitätskurve anzeigen"),
                    pd("curveFillVisible",   "Fläche unter der Kurve mit Spektralfarben füllen"),
                    pd("gridVisible",        "Raster hinter der Kurve anzeigen"),
                    pd("statusVisible",      "Statuszeile anzeigen"),
                    pd("lineLabelsVisible",  "Liniennamen senkrecht ins Band schreiben"),
                    pd("cursorVisible",      "Messcursor mit Wellenlängenanzeige"),
                    pd("interactive",        "Hover-Popup, Auswahl und Messcursor"),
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
