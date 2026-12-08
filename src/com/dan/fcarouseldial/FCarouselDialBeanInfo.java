package com.dan.fcarouseldial;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * NetBeans-Palette-Metadaten für {@link FCarouselDial}.
 *
 * <p>Malt das Icon (16&times;16 und 32&times;32) programmatisch: eine Messscheibe
 * mit umlaufenden Tick-Marken (lange Haupt-, kurze Nebenmarken), heller Nabe und
 * einem Zeiger oben. Keine externen Bild-Assets.</p>
 *
 * @author com.dan
 */
public class FCarouselDialBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FCarouselDial.class);
        bd.setDisplayName("F Carousel Dial");
        bd.setShortDescription("Drehschalter im F-Stil – Alternative zur JComboBox");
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
            float cy = d / 2f + d * 0.045f;
            float r  = d * 0.40f;

            // ---- Scheibe ----
            Shape disc = new Ellipse2D.Float(cx - r, cy - r, 2 * r, 2 * r);
            g2.setPaint(FIconPaint.liquid(cx - r, cy - r, 2 * r, 2 * r));
            g2.fill(disc);
            g2.setColor(FIconPaint.alpha(FIconPaint.DARK_HOLE, 190));
            g2.fill(disc);

            // ---- Tick-Marken ----
            int ticks = 12;
            for (int i = 0; i < ticks; i++) {
                double a = -Math.PI / 2 + i * 2 * Math.PI / ticks;
                boolean major = i % 3 == 0;
                float len = major ? r * 0.36f : r * 0.20f;
                float r1 = r - d * 0.045f;
                float r2 = r1 - len;
                g2.setStroke(new BasicStroke(major ? Math.max(1.1f, d * 0.065f)
                                                   : Math.max(0.8f, d * 0.042f),
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, major ? 245 : 165));
                g2.draw(new Line2D.Double(cx + r1 * Math.cos(a), cy + r1 * Math.sin(a),
                                          cx + r2 * Math.cos(a), cy + r2 * Math.sin(a)));
            }

            // ---- Nabe ----
            float hr = r * 0.34f;
            Shape hub = new Ellipse2D.Float(cx - hr, cy - hr, 2 * hr, 2 * hr);
            g2.setPaint(FIconPaint.liquid(cx - hr, cy - hr, 2 * hr, 2 * hr));
            g2.fill(hub);
            FIconPaint.rim(g2, hub, Math.max(0.6f, d * 0.03f));

            // ---- Zeiger oben ----
            GeneralPath ptr = new GeneralPath();
            float tipY = cy - r - d * 0.055f;
            ptr.moveTo(cx, tipY + d * 0.15f);
            ptr.lineTo(cx - d * 0.085f, tipY);
            ptr.lineTo(cx + d * 0.085f, tipY);
            ptr.closePath();
            g2.setColor(FIconPaint.alpha(FIconPaint.HIGHLIGHT, 245));
            g2.fill(ptr);

            FIconPaint.rim(g2, disc, Math.max(0.8f, d * 0.04f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> out = new ArrayList<PropertyDescriptor>();
        add(out, "placeholder",         "Platzhaltertext",     "Text, solange nichts gewählt ist");
        add(out, "selectedIndex",       "Ausgewählter Index",  "Index der gewählten Rastung, -1 = keine");
        add(out, "arc",                 "Eckenradius Feld",    "Eckenradius des geschlossenen Glasfelds");

        add(out, "tint",                "Farbgebung",          "Farbrampe der Rastpositionen");
        add(out, "mode",                "Bauform",             "Rundskala, Segmentskala oder Trommel");
        add(out, "friction",            "Reibung",             "Auslaufverhalten; kleiner bremst schneller");
        add(out, "detentGrip",          "Rastkraft",           "Steifigkeit der Rastfeder");
        add(out, "wheelStep",           "Rad-Schrittweite",    "Positionen pro Mausrad-Rastung");

        add(out, "beamColor",           "Farbe Lichtstrahl",   "Strahl auf der aktiven Position");
        add(out, "glowColor",           "Farbe Leuchten",      "Farbe des additiven Blooms");
        add(out, "tickColor",           "Farbe Marken",        "Farbe von Ticks und Skalentext");
        add(out, "lockColor",           "Farbe Rastung",       "Zeiger, Auswahlmarker und Blitz");
        add(out, "plateColor",          "Farbe Scheibe",       "Farbe des Scheibenkörpers");
        add(out, "glassColor",          "Farbe Glas",          "Glasabdeckung über der Scheibe");
        add(out, "veilColor",           "Farbe Schleier",      "Abdunkelung hinter dem Zifferblatt");

        add(out, "dialRadius",          "Scheibenradius",      "Radius der Messscheibe in px");
        add(out, "majorTick",           "Länge Hauptmarke",    "Strichlänge der Hauptmarken in px");
        add(out, "minorTick",           "Länge Nebenmarke",    "Strichlänge der Nebenmarken in px");
        add(out, "hubRadius",           "Nabenradius",         "Radius der Nabe in px");
        add(out, "panelArc",            "Eckenradius Kammer",  "Eckenradius der Kammer");
        add(out, "tickStroke",          "Strichbreite Marken", "Strichbreite der Tick-Marken");

        add(out, "veilAlpha",           "Deckkraft Schleier",  "0..1");
        add(out, "bloomAlpha",          "Deckkraft Leuchten",  "0..1");
        add(out, "glassAlpha",          "Deckkraft Glas",      "0..1");
        add(out, "dimAlpha",            "Deckkraft gefiltert", "Restsichtbarkeit gefilterter Positionen");
        add(out, "depthAmount",         "Tiefenwirkung",       "Wie stark entfernte Positionen schrumpfen");

        add(out, "bloomEnabled",        "Leuchten aktiv",      "Additives Bloom zeichnen");
        add(out, "beamVisible",         "Strahl sichtbar",     "Lichtstrahl zur aktiven Position");
        add(out, "scaleLabelsVisible",  "Skalentext sichtbar", "Beschriftung an den Hauptmarken");
        add(out, "hubVisible",          "Nabe sichtbar",       "Nabe mit großem Wert in der Mitte");
        add(out, "tickFlashEnabled",    "Marken blitzen",      "Passierte Marke blitzt kurz auf");
        add(out, "typeAheadEnabled",    "Type-Ahead",          "Tippen filtert die Positionen");
        add(out, "wheelOnFieldEnabled", "Rad ohne Öffnen",     "Mausrad rastet direkt auf dem Feld");
        add(out, "animated",            "Animiert",            "Dauer-Animationen ein/aus");

        return out.toArray(new PropertyDescriptor[out.size()]);
    }

    private static void add(List<PropertyDescriptor> out, String name,
                            String display, String desc) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FCarouselDial.class);
            pd.setDisplayName(display);
            pd.setShortDescription(desc);
            out.add(pd);
        } catch (IntrospectionException ignore) {
            // Property existiert nicht (mehr) – im Palette-Sheet einfach auslassen
        }
    }
}
