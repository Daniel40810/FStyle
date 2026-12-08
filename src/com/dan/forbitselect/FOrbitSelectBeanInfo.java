package com.dan.forbitselect;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * NetBeans-Palette-Metadaten für {@link FOrbitSelect}.
 *
 * <p>Malt das Icon (16&times;16 und 32&times;32) programmatisch: zwei geneigte
 * Bahnellipsen im Türkis-Glas-Look, ein weinroter Kern und ein hervorgehobenes
 * Elektron auf der äußeren Bahn. Keine externen Bild-Assets.</p>
 *
 * @author com.dan
 */
public class FOrbitSelectBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FOrbitSelect.class);
        bd.setDisplayName("F Orbit Select");
        bd.setShortDescription("Orbitale Auswahl im F-Stil – Alternative zur JComboBox");
        return bd;
    }

    @Override
    public Image getIcon(int kind) {
        if (kind != BeanInfo.ICON_COLOR_16x16 && kind != BeanInfo.ICON_COLOR_32x32
                && kind != BeanInfo.ICON_MONO_16x16 && kind != BeanInfo.ICON_MONO_32x32) {
            return null;
        }
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;

        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);

            float d  = dim;
            float cx = d / 2f;
            float cy = d / 2f;
            float rx = d * 0.44f;
            float ry = rx * 0.40f;
            float stroke = Math.max(0.9f, d * 0.055f);

            // ---- Zwei gegenläufig geneigte Bahnen ----
            double[] tilt = { -0.55, 0.55 };
            for (int i = 0; i < tilt.length; i++) {
                Shape orbit = new Ellipse2D.Float(cx - rx, cy - ry, 2 * rx, 2 * ry);
                Shape rot = AffineTransform.getRotateInstance(tilt[i], cx, cy)
                                           .createTransformedShape(orbit);
                g2.setColor(FIconPaint.alpha(FIconPaint.GLASS_BODY, 90));
                g2.fill(rot);
                g2.setStroke(new BasicStroke(stroke));
                g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, 215));
                g2.draw(rot);
            }

            // ---- Kern ----
            float nr = d * 0.15f;
            Shape core = new Ellipse2D.Float(cx - nr, cy - nr, 2 * nr, 2 * nr);
            g2.setPaint(FIconPaint.liquid(cx - nr, cy - nr, 2 * nr, 2 * nr));
            g2.fill(core);
            g2.setColor(FIconPaint.alpha(FIconPaint.WINE_RED, 235));
            g2.fill(core);
            FIconPaint.rim(g2, core, Math.max(0.7f, d * 0.035f));

            // ---- Hervorgehobenes Elektron auf der oberen Bahn ----
            double a = -0.55;
            double ex = cx + (rx * Math.cos(-0.9)) * Math.cos(a) - (ry * Math.sin(-0.9)) * Math.sin(a);
            double ey = cy + (rx * Math.cos(-0.9)) * Math.sin(a) + (ry * Math.sin(-0.9)) * Math.cos(a);
            float er = d * 0.115f;
            Shape el = new Ellipse2D.Double(ex - er, ey - er, 2 * er, 2 * er);
            g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, 255));
            g2.fill(el);
            g2.setColor(FIconPaint.alpha(FIconPaint.HIGHLIGHT, 200));
            g2.fill(new Ellipse2D.Double(ex - er * 0.45, ey - er * 0.65, er * 0.7, er * 0.7));
            FIconPaint.rim(g2, el, Math.max(0.6f, d * 0.03f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> out = new ArrayList<PropertyDescriptor>();
        add(out, "placeholder",      "Platzhaltertext",        "Text, solange nichts gewählt ist");
        add(out, "selectedIndex",    "Ausgewählter Index",     "Index des gewählten Elements, -1 = keines");
        add(out, "arc",              "Eckenradius Feld",       "Eckenradius des geschlossenen Glasfelds");

        add(out, "nucleusColor",     "Farbe Kern",             "Farbe des Nukleus im Zentrum");
        add(out, "electronColor",    "Farbe Elektronen",       "Grundfarbe der Elemente ohne Eigenfarbe");
        add(out, "trackColor",       "Farbe Bahnen",           "Farbe der Bahnlinien");
        add(out, "glowColor",        "Farbe Leuchten",         "Farbe des additiven Blooms");
        add(out, "captureColor",     "Farbe Energieblitz",     "Farbe von Auswahlring und Blitz");
        add(out, "veilColor",        "Farbe Schleier",         "Abdunkelung hinter der Orbitalansicht");

        add(out, "orbitRadius",      "Bahnradius",             "Außenradius der äußersten Bahn in px");
        add(out, "particleRadius",   "Partikelradius",         "Basisradius eines Elektrons in px");
        add(out, "nucleusRadius",    "Kernradius",             "Radius des Nukleus in px");
        add(out, "trackStroke",      "Strichbreite Bahn",      "Strichbreite der Bahnlinien");

        add(out, "veilAlpha",        "Deckkraft Schleier",     "0..1");
        add(out, "trackAlpha",       "Deckkraft Bahnen",       "0..1");
        add(out, "bloomAlpha",       "Deckkraft Leuchten",     "0..1");
        add(out, "trailLength",      "Länge Schweif",          "Länge der Kometenschweife in Radiant");
        add(out, "spinFactor",       "Tempofaktor",            "Globaler Faktor der Rotationsgeschwindigkeit");

        add(out, "bloomEnabled",     "Leuchten aktiv",         "Additives Bloom zeichnen");
        add(out, "nucleusVisible",   "Kern sichtbar",          "Nukleus im Zentrum zeichnen");
        add(out, "trailsVisible",    "Schweife sichtbar",      "Kometenschweife zeichnen");
        add(out, "hoverChipVisible", "Chip bei Hover",         "Beschriftungs-Chip beim Überfliegen");
        add(out, "alwaysShowLabels", "Beschriftungen immer",   "Alle Beschriftungen dauerhaft anzeigen");
        add(out, "typeAheadEnabled", "Type-Ahead",             "Tippen filtert die Elemente live");
        add(out, "animated",         "Animiert",               "Dauer-Animationen ein/aus");

        return out.toArray(new PropertyDescriptor[out.size()]);
    }

    private static void add(List<PropertyDescriptor> out, String name,
                            String display, String desc) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FOrbitSelect.class);
            pd.setDisplayName(display);
            pd.setShortDescription(desc);
            out.add(pd);
        } catch (IntrospectionException ignore) {
            // Property existiert nicht (mehr) – im Palette-Sheet einfach auslassen
        }
    }
}
