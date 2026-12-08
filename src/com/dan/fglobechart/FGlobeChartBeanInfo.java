package com.dan.fglobechart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * BeanInfo für {@link FGlobeChart}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties für das NetBeans-Property-Sheet.
 *
 * @author com.dan
 */
public class FGlobeChartBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE = new Color(0x8B, 0x00, 0x24);
    private static final Color DARK = new Color(0x0E, 0x14, 0x1C);

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            // Dunkler Grund
            g2.setColor(DARK);
            g2.fill(new RoundRectangle2D.Float(0, 0, size, size, size * 0.16f, size * 0.16f));

            float d = size * 0.70f;
            float x = (size - d) / 2f;
            float y = (size - d) / 2f + size * 0.02f;
            float cx = x + d / 2f;
            float cy = y + d / 2f;

            // Atmosphären-Halo
            float halo = d * 0.78f;
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), halo,
                    new float[] { 0.62f, 1f },
                    new Color[] { new Color(0, 181, 173, 96), new Color(0, 181, 173, 0) }));
            g2.fill(new Ellipse2D.Float(cx - halo, cy - halo, halo * 2, halo * 2));

            // Kugel: Türkis -> Weinrot
            Ellipse2D.Float globe = new Ellipse2D.Float(x, y, d, d);
            g2.setPaint(new GradientPaint(x, y, TURQUOISE, x + d, y + d, WINE));
            g2.fill(globe);

            // Meridiane / Äquator, auf die Kugel geclippt
            Area clip = new Area(globe);
            Graphics2D gg = (Graphics2D) g2.create();
            gg.clip(clip);
            gg.setStroke(new BasicStroke(Math.max(0.7f, size * 0.035f)));
            gg.setColor(new Color(255, 255, 255, 96));
            gg.draw(new Ellipse2D.Float(x, cy - d * 0.13f, d, d * 0.26f));       // Äquator
            gg.draw(new Ellipse2D.Float(cx - d * 0.26f, y, d * 0.52f, d));        // Meridian
            gg.dispose();

            // Glas-Rim
            g2.setStroke(new BasicStroke(Math.max(0.8f, size * 0.045f)));
            g2.setColor(new Color(255, 255, 255, 120));
            g2.draw(globe);

            // Shine
            g2.setColor(new Color(255, 255, 255, 150));
            g2.fill(new Ellipse2D.Float(x + d * 0.20f, y + d * 0.15f, d * 0.24f, d * 0.17f));

            // Leuchtender Daten-Pin oben rechts
            float px = x + d * 0.72f;
            float py = y + d * 0.20f;
            float pr = Math.max(1.1f, size * 0.075f);
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(px, py), pr * 3f,
                    new float[] { 0f, 1f },
                    new Color[] { new Color(255, 240, 210, 180), new Color(255, 240, 210, 0) }));
            g2.fill(new Ellipse2D.Float(px - pr * 3f, py - pr * 3f, pr * 6f, pr * 6f));
            g2.setColor(new Color(0xFF, 0xE7, 0xB0));
            g2.fill(new Ellipse2D.Float(px - pr, py - pr, pr * 2, pr * 2));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "autoRotate", "Auto-Rotation", "Dreht den Globus fortlaufend um die Polachse.");
            add(pds, "autoRotateSpeed", "Rotationsgeschwindigkeit", "Grad pro Sekunde.");
            add(pds, "yaw", "Längendrehung", "Drehung um die Polachse in Grad.");
            add(pds, "pitch", "Neigung", "Neigung der Polachse in Grad (-85..85).");
            add(pds, "distance", "Kameraabstand", "Abstand zum Erdmittelpunkt (Kugelradius = 1).");
            add(pds, "markerShape", "Marker-Form", "Darstellung der Datenpunkte: PIN, DOT, RING, BEACON.");
            add(pds, "pinHeight", "Pin-Höhe", "Maximale Pin-Länge als Vielfaches des Kugelradius.");
            add(pds, "pinBaseSize", "Pin-Größe", "Basisradius des Pin-Kopfs in Pixeln.");
            add(pds, "lowColor", "Farbe Minimum", "Rampenfarbe für den kleinsten Messwert (null = Theme).");
            add(pds, "highColor", "Farbe Maximum", "Rampenfarbe für den größten Messwert (null = Theme).");
            add(pds, "oceanColor", "Ozeanfarbe", "null = aus dem Theme ableiten.");
            add(pds, "landColor", "Landfarbe", "null = aus dem Theme ableiten.");
            add(pds, "coastColor", "Küstenfarbe", "Kontur der Landmassen, null = aus dem Theme.");
            add(pds, "graticuleColor", "Gitterfarbe", "null = aus dem Theme ableiten.");
            add(pds, "showGraticule", "Gitternetz", "Lat/Lon-Gitter auf der Kugel.");
            add(pds, "graticuleStep", "Gitterabstand", "Abstand der Gitterlinien in Grad.");
            add(pds, "showAtmosphere", "Atmosphäre", "Weicher Lichtsaum um die Kugelsilhouette.");
            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit der unbeleuchteten Seite (0..1).");
            add(pds, "keyLightIntensity", "Key-Light (türkis)", "Stärke des türkisen Hauptlichts (0..4).");
            add(pds, "fillLightIntensity", "Fill-Light (weinrot)", "Stärke des weinroten Gegenlichts (0..4).");
            add(pds, "glowIntensity", "Leuchtstärke", "Skaliert Pin- und Atmosphärenglühen (0..3).");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren eines Pins.");
            add(pds, "interactive", "Interaktiv", "Drehen, Zoomen und Pin-Auswahl per Maus.");
            add(pds, "textureWidth", "Texturbreite", "Breite der gebackenen Erdtextur in Pixeln.");
            add(pds, "sphereStacks", "Kugel-Meridiane", "Unterteilungen von Pol zu Pol.");
            add(pds, "sphereSlices", "Kugel-Breitenkreise", "Unterteilungen um den Äquator.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.25..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection übernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FGlobeChart.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
