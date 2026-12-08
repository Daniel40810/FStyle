package com.dan.fchromatographselect;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * NetBeans-Palette-Metadaten für {@link FChromatographSelect}.
 *
 * <p>Malt das Icon (16&times;16 und 32&times;32) programmatisch: eine stehende
 * Glassäule mit Laufmittel, drei getrennten Banden auf unterschiedlichen
 * Rf-Höhen, gestrichelter Basislinie und heller Laufmittelfront. Keine externen
 * Bild-Assets.</p>
 *
 * @author com.dan
 */
public class FChromatographSelectBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FChromatographSelect.class);
        bd.setDisplayName("F Chromatograph Select");
        bd.setShortDescription("Chromatographische Auswahl im F-Stil – Alternative zur JComboBox");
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

            float d    = dim;
            float padX = d * 0.24f;
            float padY = d * 0.08f;
            float w    = d - 2 * padX;
            float h    = d - 2 * padY;
            float top  = padY;
            float bot  = padY + h;

            Shape tube = new RoundRectangle2D.Float(padX, top, w, h, d * 0.22f, d * 0.22f);

            // ---- Glaskörper ----
            g2.setColor(FIconPaint.alpha(FIconPaint.GLASS_BODY, 120));
            g2.fill(tube);

            // ---- Laufmittel bis zur Front ----
            float frontY = top + h * 0.16f;
            g2.setColor(FIconPaint.alpha(new java.awt.Color(0x14, 0x2E, 0x34), 210));
            g2.fill(new Rectangle2D.Float(padX, frontY, w, bot - frontY));

            // ---- Drei getrennte Banden auf unterschiedlichen Rf ----
            float bh = Math.max(1.4f, d * 0.085f);
            float[] rf = { 0.72f, 0.46f, 0.20f };
            java.awt.Color[] cols = {
                new java.awt.Color(0xE8, 0xB0, 0x2A),
                new java.awt.Color(0x3F, 0xA8, 0x4C),
                new java.awt.Color(0x1E, 0x6B, 0x3A)
            };
            for (int i = 0; i < rf.length; i++) {
                float y = bot - h * rf[i];
                g2.setColor(FIconPaint.alpha(cols[i], 250));
                g2.fill(new Rectangle2D.Float(padX + 1f, y - bh / 2f, w - 2f, bh));
            }

            // ---- Basislinie gestrichelt ----
            g2.setStroke(new BasicStroke(Math.max(0.8f, d * 0.045f), BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_MITER, 10f, new float[] { d * 0.10f, d * 0.10f }, 0f));
            g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, 200));
            g2.draw(new Line2D.Float(padX, bot - h * 0.04f, padX + w, bot - h * 0.04f));

            // ---- Laufmittelfront ----
            g2.setStroke(new BasicStroke(Math.max(0.9f, d * 0.055f)));
            g2.setColor(FIconPaint.alpha(FIconPaint.HIGHLIGHT, 235));
            g2.draw(new Line2D.Float(padX, frontY, padX + w, frontY));

            FIconPaint.rim(g2, tube, Math.max(0.8f, d * 0.045f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> out = new ArrayList<PropertyDescriptor>();
        add(out, "placeholder",        "Platzhaltertext",       "Text, solange nichts gewählt ist");
        add(out, "selectedIndex",      "Ausgewählter Index",    "Index der gewählten Bande, -1 = keine");
        add(out, "arc",                "Eckenradius Feld",      "Eckenradius des geschlossenen Glasfelds");

        add(out, "tint",               "Anfärbung",             "Detektionsverfahren und Farbrampe");
        add(out, "flow",               "Laufrichtung",          "Aufsteigend oder absteigend");
        add(out, "developSeconds",     "Laufzeit (s)",          "Dauer einer kompletten Entwicklung");

        add(out, "frontColor",         "Farbe Front",           "Farbe der Laufmittelfront");
        add(out, "glowColor",          "Farbe Leuchten",        "Farbe des additiven Blooms");
        add(out, "axisColor",          "Farbe Rf-Skala",        "Farbe von Skala und Basislinie");
        add(out, "traceColor",         "Farbe Densitogramm",    "Farbe der Intensitätskurve");
        add(out, "elutionColor",       "Farbe Elution",         "Farbe von Auswahlmarker und Blitz");
        add(out, "glassColor",         "Farbe Glas",            "Glasfarbe der Säulen");
        add(out, "veilColor",          "Farbe Schleier",        "Abdunkelung hinter der Kammer");

        add(out, "panelWidth",         "Kammerbreite",          "Bevorzugte Breite der Kammer in px");
        add(out, "columnHeight",       "Säulenhöhe",            "Höhe der Säulen in px");
        add(out, "laneWidth",          "Spurbreite",            "Maximale Breite einer Spur in px");
        add(out, "laneGap",            "Spurabstand",           "Abstand zwischen zwei Spuren in px");
        add(out, "densitogramWidth",   "Breite Densitogramm",   "Breite der Kurve rechts, 0 = aus");
        add(out, "panelArc",           "Eckenradius Kammer",    "Eckenradius der Kammer");
        add(out, "bandHeight",         "Bandenhöhe",            "Grundhöhe einer Bande vor Diffusion");

        add(out, "veilAlpha",          "Deckkraft Schleier",    "0..1");
        add(out, "solventAlpha",       "Deckkraft Laufmittel",  "0..1");
        add(out, "bloomAlpha",         "Deckkraft Leuchten",    "0..1");
        add(out, "smearAlpha",         "Deckkraft Schlieren",   "Restsichtbarkeit gefilterter Banden");
        add(out, "glassAlpha",         "Deckkraft Glas",        "0..1");

        add(out, "bloomEnabled",       "Leuchten aktiv",        "Additives Bloom zeichnen");
        add(out, "densitogramVisible", "Densitogramm sichtbar", "Kurve der überflogenen Spur zeichnen");
        add(out, "bubblesVisible",     "Bläschen sichtbar",     "Aufsteigende Bläschen zeichnen");
        add(out, "rfAxisVisible",      "Rf-Skala sichtbar",     "Rf-Ticks und Beschriftung zeichnen");
        add(out, "laneLabelsVisible",  "Spurnamen sichtbar",    "Namen unter den Säulen zeichnen");
        add(out, "hoverChipVisible",   "Chip bei Hover",        "Beschriftungs-Chip beim Überfliegen");
        add(out, "alwaysShowLabels",   "Beschriftungen immer",  "Alle Beschriftungen dauerhaft anzeigen");
        add(out, "typeAheadEnabled",   "Type-Ahead",            "Tippen filtert die Banden live");
        add(out, "animated",           "Animiert",              "Dauer-Animationen ein/aus");

        return out.toArray(new PropertyDescriptor[out.size()]);
    }

    private static void add(List<PropertyDescriptor> out, String name,
                            String display, String desc) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FChromatographSelect.class);
            pd.setDisplayName(display);
            pd.setShortDescription(desc);
            out.add(pd);
        } catch (IntrospectionException ignore) {
            // Property existiert nicht (mehr) – im Palette-Sheet einfach auslassen
        }
    }
}
