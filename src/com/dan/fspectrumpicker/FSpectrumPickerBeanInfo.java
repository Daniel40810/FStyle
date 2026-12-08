package com.dan.fspectrumpicker;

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
 * NetBeans-Palette-Metadaten für {@link FSpectrumPicker}.
 *
 * <p>Malt das Icon (16&times;16 und 32&times;32) programmatisch: ein
 * Spektralbalken mit echtem Wellenlängen-Farbverlauf, darüber drei
 * Emissionslinien unterschiedlicher Höhe und ein heller Scan-Strich. Keine
 * externen Bild-Assets.</p>
 *
 * @author com.dan
 */
public class FSpectrumPickerBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FSpectrumPicker.class);
        bd.setDisplayName("F Spectrum Picker");
        bd.setShortDescription("Spektralauswahl im F-Stil – Alternative zur JComboBox");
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

            float d   = dim;
            float pad = d * 0.10f;
            float w   = d - 2 * pad;
            float barH = d * 0.22f;
            float barY = d - pad - barH;

            // ---- Rahmen ----
            Shape frame = new RoundRectangle2D.Float(pad * 0.6f, pad * 0.6f,
                    d - 1.2f * pad, d - 1.2f * pad, d * 0.18f, d * 0.18f);
            g2.setColor(FIconPaint.alpha(FIconPaint.GLASS_BODY, 110));
            g2.fill(frame);

            // ---- Spektralverlauf als Streifen ----
            int steps = Math.max(10, (int) w);
            float sw = w / steps;
            for (int i = 0; i < steps; i++) {
                double t = (double) i / (steps - 1);
                g2.setColor(FIconPaint.alpha(
                        FSpectrumPalette.colorForWavelength(380.0 + t * 370.0), 235));
                g2.fill(new Rectangle2D.Float(pad + i * sw, barY, sw + 1f, barH));
            }

            // ---- Emissionslinien ----
            float lw = Math.max(1.1f, d * 0.075f);
            g2.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float[] pos = { 0.22f, 0.48f, 0.74f };
            float[] hgt = { 0.42f, 0.78f, 0.55f };
            for (int i = 0; i < pos.length; i++) {
                float x = pad + w * pos[i];
                float top = barY - (barY - pad * 1.4f) * hgt[i];
                g2.setColor(FIconPaint.alpha(
                        FSpectrumPalette.colorForWavelength(380.0 + pos[i] * 370.0), 255));
                g2.draw(new Line2D.Float(x, barY, x, top));
            }

            // ---- Scan-Strich ----
            float sx = pad + w * 0.62f;
            g2.setStroke(new BasicStroke(Math.max(0.9f, d * 0.05f)));
            g2.setColor(FIconPaint.alpha(FIconPaint.HIGHLIGHT, 230));
            g2.draw(new Line2D.Float(sx, pad * 1.2f, sx, barY + barH));

            FIconPaint.rim(g2, frame, Math.max(0.8f, d * 0.04f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> out = new ArrayList<PropertyDescriptor>();
        add(out, "placeholder",      "Platzhaltertext",       "Text, solange nichts gewählt ist");
        add(out, "selectedIndex",    "Ausgewählter Index",    "Index der gewählten Linie, -1 = keine");
        add(out, "arc",              "Eckenradius Feld",      "Eckenradius des geschlossenen Glasfelds");

        add(out, "palette",          "Palette",               "Farbrampe des Spektralbalkens");
        add(out, "scale",            "Skala",                 "Dargestellter Wellenlängenbereich");
        add(out, "customMin",        "Skala von (nm)",        "Untere Grenze bei Skala = CUSTOM");
        add(out, "customMax",        "Skala bis (nm)",        "Obere Grenze bei Skala = CUSTOM");

        add(out, "sweepColor",       "Farbe Scan-Balken",     "Farbe des durchlaufenden Scan-Balkens");
        add(out, "glowColor",        "Farbe Leuchten",        "Farbe des additiven Blooms");
        add(out, "axisColor",        "Farbe Skala",           "Farbe von Achse, Ticks und nm-Werten");
        add(out, "traceColor",       "Farbe Kurve",           "Farbe des Intensitätsdiagramms");
        add(out, "lockColor",        "Farbe Einrasten",       "Farbe von Auswahlmarker und Blitz");
        add(out, "bandColor",        "Farbe Bandzonen",       "Grundton der Bänder ohne Eigenfarbe");
        add(out, "veilColor",        "Farbe Schleier",        "Abdunkelung hinter dem Analysefeld");

        add(out, "panelWidth",       "Feldbreite",            "Bevorzugte Breite des Analysefelds in px");
        add(out, "barHeight",        "Höhe Spektralbalken",   "Höhe des Spektralbalkens in px");
        add(out, "traceHeight",      "Höhe Diagramm",         "Höhe des Intensitätsdiagramms, 0 = aus");
        add(out, "lineWidth",        "Linienbreite",          "Basisbreite einer Emissionslinie");
        add(out, "panelArc",         "Eckenradius Feld",      "Eckenradius des Analysefelds");

        add(out, "veilAlpha",        "Deckkraft Schleier",    "0..1");
        add(out, "spectrumAlpha",    "Deckkraft Spektrum",    "0..1");
        add(out, "bloomAlpha",       "Deckkraft Leuchten",    "0..1");
        add(out, "bandAlpha",        "Deckkraft Bandzonen",   "0..1");
        add(out, "noiseAlpha",       "Deckkraft Rauschen",    "Restsichtbarkeit gefilterter Linien");

        add(out, "sweepSeconds",     "Sweep-Dauer (s)",       "Dauer eines kompletten Scans");
        add(out, "bloomEnabled",     "Leuchten aktiv",        "Additives Bloom zeichnen");
        add(out, "traceVisible",     "Diagramm sichtbar",     "Intensitätskurve zeichnen");
        add(out, "bandsVisible",     "Bandzonen sichtbar",    "Bänder und Bandnamen zeichnen");
        add(out, "axisVisible",      "Skala sichtbar",        "nm-Ticks und Beschriftung zeichnen");
        add(out, "hoverChipVisible", "Chip bei Hover",        "Beschriftungs-Chip beim Überfliegen");
        add(out, "alwaysShowLabels", "Beschriftungen immer",  "Alle Beschriftungen dauerhaft anzeigen");
        add(out, "typeAheadEnabled", "Type-Ahead",            "Tippen filtert die Linien live");
        add(out, "animated",         "Animiert",              "Dauer-Animationen ein/aus");

        return out.toArray(new PropertyDescriptor[out.size()]);
    }

    private static void add(List<PropertyDescriptor> out, String name,
                            String display, String desc) {
        try {
            PropertyDescriptor pd = new PropertyDescriptor(name, FSpectrumPicker.class);
            pd.setDisplayName(display);
            pd.setShortDescription(desc);
            out.add(pd);
        } catch (IntrospectionException ignore) {
            // Property existiert nicht (mehr) – im Palette-Sheet einfach auslassen
        }
    }
}
