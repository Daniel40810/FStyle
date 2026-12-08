package com.dan.freactionchamber;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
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
 * Palette-Metadaten für die {@link FReactionChamber}. Das Icon wird programmatisch gemalt —
 * die Bibliothek enthält bewusst keine Bild-Assets.
 *
 * <p>Java 8 kompatibel.</p>
 */
public class FReactionChamberBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00B5AD);
    private static final Color WINE = new Color(0x8B0024);
    private static final Color GLASS_RIM = new Color(140, 200, 255, 200);
    private static final Color GLASS_BODY = new Color(180, 220, 255, 55);
    private static final Color BACKDROP = new Color(0x10, 0x16, 0x1E);

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FReactionChamber.class);
        bd.setDisplayName("F Reaction Chamber");
        bd.setShortDescription("3D-Chemielabor-Dashboard: Reagenzglaeser im Gestell, "
                + "Fuellhoehe = Wert, Farbe = Kategorie.");
        return bd;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> list = new ArrayList<PropertyDescriptor>();
        try {
            list.add(describe("quality", "Renderqualitaet (Aufloesung, Tesselierung, Schatten)"));
            list.add(describe("tubeRadius", "Aussenradius eines Reagenzglases in Weltunits"));
            list.add(describe("tubeHeight", "Gesamthoehe eines Reagenzglases in Weltunits"));
            list.add(describe("tubeSpacing", "Mittenabstand zweier Glaeser in Weltunits"));
            list.add(describe("glassBaseAlpha", "Deckkraft der frontal gesehenen Glaswand (0..1)"));
            list.add(describe("glassFresnelPower", "Haerte des Fresnel-Randabfalls"));
            list.add(describe("glassShininess", "Glanzexponent der Glasoberflaeche"));
            list.add(describe("ambientIntensity", "Globales Umgebungslicht"));
            list.add(describe("tableColor", "Farbe der Labortisch-Ebene"));
            list.add(describe("rackColor", "Farbe des Reagenzglas-Gestells"));
            list.add(describe("tableVisible", "Labortisch-Ebene zeichnen"));
            list.add(describe("rackVisible", "Gestell zeichnen"));
            list.add(describe("foamVisible", "Schaumkrone auf der Fluessigkeit"));
            list.add(describe("bubblesEnabled", "Aufsteigende Blasen bei Wertwechsel"));
            list.add(describe("labelsVisible", "Beschriftung unter den Glaesern"));
            list.add(describe("valuesVisible", "Zahlenwert ueber der Oberflaeche"));
            list.add(describe("animated", "Animation aktiv"));
            list.add(describe("idleAnimation", "Auch im Ruhezustand leicht wellen (kostet CPU)"));
            list.add(describe("overshootFactor", "Ueberschwing-Anteil beim Fuellen, 0.0-0.30"));
            list.add(describe("maxWaveAmplitude", "Maximale Wellenamplitude in Weltunits"));
            list.add(describe("yaw", "Kamera-Drehwinkel um die Y-Achse (rad)"));
            list.add(describe("pitch", "Kamera-Neigung (rad)"));
            list.add(describe("autoFit", "Kamera automatisch auf die gesamte Bestueckung einpassen"));
            list.add(describe("zoom", "Zusaetzlicher Zoomfaktor (0.35-3.5)"));
            list.add(describe("distance", "Kameraabstand (nur bei autoFit = false)"));
            list.add(describe("selectedIndex", "Index des ausgewaehlten Glases, -1 = keines"));
        } catch (IntrospectionException ex) {
            return null; // Introspection uebernimmt dann komplett
        }
        return list.toArray(new PropertyDescriptor[0]);
    }

    private static PropertyDescriptor describe(String name, String description)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FReactionChamber.class);
        pd.setShortDescription(description);
        return pd;
    }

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

    /** Malt drei unterschiedlich hoch gefüllte Reagenzgläser auf dunklem Grund. */
    private static Image paintIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float s = size / 32f;
            g.setColor(BACKDROP);
            g.fill(new RoundRectangle2D.Float(0, 0, size, size, 6 * s, 6 * s));

            float tubeW = 6.4f * s;
            float top = 4.5f * s;
            float bottom = 26f * s;
            float[] centers = {8f * s, 16f * s, 24f * s};
            float[] fills = {0.72f, 0.38f, 0.90f};

            for (int i = 0; i < centers.length; i++) {
                float x = centers[i] - tubeW / 2f;
                Area tube = new Area(new RoundRectangle2D.Float(
                        x, top, tubeW, (bottom - top) - tubeW / 2f, tubeW * 0.35f, tubeW * 0.35f));
                tube.add(new Area(new Ellipse2D.Float(x, bottom - tubeW, tubeW, tubeW)));

                // Fluessigkeit: Weinrot -> Tuerkis ueber die volle Rohrhoehe
                java.awt.Shape oldClip = g.getClip();
                g.clip(tube);
                float surfaceY = bottom - fills[i] * (bottom - top);
                g.setPaint(new GradientPaint(0, bottom, WINE, 0, top, TURQUOISE));
                g.fillRect((int) x, (int) surfaceY, (int) Math.ceil(tubeW), (int) Math.ceil(bottom - surfaceY));
                // Schaumkante
                g.setColor(new Color(255, 255, 255, 190));
                g.fillRect((int) x, (int) surfaceY, (int) Math.ceil(tubeW), Math.max(1, (int) (1.1f * s)));
                g.setClip(oldClip);

                // Glaskoerper + Rand
                g.setColor(GLASS_BODY);
                g.fill(tube);
                g.setStroke(new BasicStroke(Math.max(0.8f, 1.4f * s)));
                g.setColor(GLASS_RIM);
                g.draw(tube);

                // Linker Glanzstreifen
                g.clip(tube);
                g.setColor(new Color(255, 255, 255, 90));
                g.fillRect((int) (x + tubeW * 0.14f), (int) top,
                        Math.max(1, (int) (tubeW * 0.20f)), (int) (bottom - top));
                g.setClip(oldClip);
            }

            // Gestell-Leiste
            g.setColor(new Color(0x2A, 0x38, 0x46));
            g.fillRect((int) (3f * s), (int) (26.5f * s), (int) (26f * s), Math.max(1, (int) (3f * s)));
            g.setColor(new Color(0x00, 0xB5, 0xAD, 140));
            g.fillRect((int) (3f * s), (int) (26.5f * s), (int) (26f * s), Math.max(1, (int) (0.9f * s)));
        } finally {
            g.dispose();
        }
        return img;
    }
}
