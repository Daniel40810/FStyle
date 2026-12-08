package com.dan.fcascadetube;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.GeneralPath;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * NetBeans-Palette-Metadaten für {@link FCascadeTube}.
 *
 * <p>Malt das Icon (16&times;16 und 32&times;32) programmatisch: zwei
 * Reagenzgläser mit unterschiedlich hoch geschichteter Flüssigkeit und einer
 * Rohrleitung, die vom ersten ins zweite läuft. Keine externen Bild-Assets.</p>
 *
 * @author com.dan
 */
public class FCascadeTubeBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FCascadeTube.class);
        bd.setDisplayName("F Cascade Tube");
        bd.setShortDescription("Hierarchische Auswahl im F-Stil – Ersatz für verschachtelte Menüs");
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
            float tw = d * 0.30f;
            float th = d * 0.66f;
            float y0 = d * 0.20f;
            float x1 = d * 0.07f;
            float x2 = d - x1 - tw;

            // ---- Rohrleitung vom ersten ins zweite Glas ----
            GeneralPath pipe = new GeneralPath();
            pipe.moveTo(x1 + tw, y0 + th * 0.46f);
            pipe.curveTo(x1 + tw + d * 0.10f, y0 + th * 0.46f,
                         x2 + tw / 2f, y0 - d * 0.05f,
                         x2 + tw / 2f, y0);
            g2.setStroke(new BasicStroke(Math.max(1.4f, d * 0.085f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, 190));
            g2.draw(pipe);

            // ---- Zwei Gläser ----
            paintTube(g2, x1, y0, tw, th, d, new float[] { 0.30f, 0.28f },
                      new Color[] { new Color(0x2A, 0xB8, 0xC8), new Color(0x14, 0x7C, 0xA8) });
            paintTube(g2, x2, y0, tw, th, d, new float[] { 0.22f, 0.20f, 0.16f },
                      new Color[] { new Color(0xC8, 0xD8, 0x54), new Color(0x4C, 0xC8, 0x8A),
                                    new Color(0x2A, 0xB8, 0xC8) });
        } finally {
            g2.dispose();
        }
        return img;
    }

    /** Ein Reagenzglas mit von unten gestapelten Schichten. */
    private static void paintTube(Graphics2D g2, float x, float y, float w, float h,
                                  float d, float[] layers, Color[] colors) {
        float r = w / 2f;
        float tr = Math.max(1f, w * 0.18f);

        GeneralPath tube = new GeneralPath();
        tube.moveTo(x, y + tr);
        tube.quadTo(x, y, x + tr, y);
        tube.lineTo(x + w - tr, y);
        tube.quadTo(x + w, y, x + w, y + tr);
        tube.lineTo(x + w, y + h - r);
        tube.quadTo(x + w, y + h, x + w / 2f, y + h);
        tube.quadTo(x, y + h, x, y + h - r);
        tube.closePath();

        g2.setColor(FIconPaint.alpha(FIconPaint.GLASS_BODY, 120));
        g2.fill(tube);

        Shape oldClip = g2.getClip();
        g2.clip(tube);
        float acc = 0f;
        for (int i = 0; i < layers.length && i < colors.length; i++) {
            float lh = h * layers[i];
            float ly = y + h - acc - lh;
            g2.setColor(FIconPaint.alpha(colors[i], 250));
            g2.fill(new Rectangle2D.Float(x, ly, w, lh));
            acc += lh;
        }
        // Meniskus
        g2.setColor(FIconPaint.alpha(FIconPaint.HIGHLIGHT, 220));
        g2.fill(new Rectangle2D.Float(x, y + h - acc, w, Math.max(0.7f, d * 0.035f)));
        g2.setClip(oldClip);

        FIconPaint.rim(g2, tube, Math.max(0.7f, d * 0.04f));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> out = new ArrayList<PropertyDescriptor>();
        add(out, "placeholder",       "Platzhaltertext",      "Text, solange nichts gewählt ist");
        add(out, "pathSeparator",     "Pfadtrenner",          "Trenner zwischen den Pfadstufen");
        add(out, "arc",               "Eckenradius Feld",     "Eckenradius des geschlossenen Glasfelds");

        add(out, "tint",              "Farbgebung",           "Farbrampe der Flüssigkeitsschichten");
        add(out, "flow",              "Laufrichtung",         "Aufreihung der Ebenen und Tropfenlauf");
        add(out, "fillSeconds",       "Füllzeit (s)",         "Dauer einer Röhrchenfüllung");
        add(out, "dropSeconds",       "Tropfenzeit (s)",      "Dauer eines Tropfenlaufs");

        add(out, "liquidHighlight",   "Farbe Meniskus",       "Farbe von Meniskus und Tropfenglanz");
        add(out, "glowColor",         "Farbe Leuchten",       "Farbe des additiven Blooms");
        add(out, "pipeColor",         "Farbe Rohrleitung",    "Farbe der Leitung zwischen den Gläsern");
        add(out, "commitColor",       "Farbe Abschluss",      "Farbe von Auswahlmarker und Blitz");
        add(out, "glassColor",        "Farbe Glas",           "Glasfarbe der Röhrchen");
        add(out, "veilColor",         "Farbe Schleier",       "Abdunkelung hinter der Kammer");

        add(out, "panelWidth",        "Kammerbreite",         "Bevorzugte Breite der Kammer in px");
        add(out, "tubeHeight",        "Röhrchenhöhe",         "Höhe der Röhrchen in px");
        add(out, "tubeWidth",         "Röhrchenbreite",       "Breite eines Röhrchens in px");
        add(out, "tubeGap",           "Röhrchenabstand",      "Abstand zwischen zwei Röhrchen");
        add(out, "maxTubes",          "Sichtbare Ebenen",     "Höchstzahl gleichzeitig sichtbarer Röhrchen");
        add(out, "panelArc",          "Eckenradius Kammer",   "Eckenradius der Kammer");

        add(out, "veilAlpha",         "Deckkraft Schleier",   "0..1");
        add(out, "liquidAlpha",       "Deckkraft Flüssigkeit","0..1");
        add(out, "bloomAlpha",        "Deckkraft Leuchten",   "0..1");
        add(out, "clearAlpha",        "Deckkraft gefiltert",  "Restsichtbarkeit gefilterter Schichten");
        add(out, "glassAlpha",        "Deckkraft Glas",       "0..1");

        add(out, "bloomEnabled",      "Leuchten aktiv",       "Additives Bloom zeichnen");
        add(out, "bubblesVisible",    "Bläschen sichtbar",    "Aufsteigende Bläschen zeichnen");
        add(out, "wavesVisible",      "Wellen sichtbar",      "Wellenbewegung des Meniskus");
        add(out, "pipelineVisible",   "Pfadleitung sichtbar", "Rohrleitungs-Breadcrumb unten");
        add(out, "layerLabelsVisible","Beschriftungen",       "Namen in den Schichten anzeigen");
        add(out, "hoverChipVisible",  "Chip bei Hover",       "Beschriftungs-Chip beim Überfliegen");
        add(out, "typeAheadEnabled",  "Type-Ahead",           "Tippen filtert die aktuelle Ebene");
        add(out, "animated",          "Animiert",             "Dauer-Animationen ein/aus");

        return out.toArray(new PropertyDescriptor[out.size()]);
    }

    private static void add(List<PropertyDescriptor> out, String name,
                            String display, String desc) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FCascadeTube.class);
            pd.setDisplayName(display);
            pd.setShortDescription(desc);
            out.add(pd);
        } catch (IntrospectionException ignore) {
            // Property existiert nicht (mehr) – im Palette-Sheet einfach auslassen
        }
    }
}
