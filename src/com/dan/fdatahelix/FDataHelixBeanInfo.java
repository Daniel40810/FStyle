package com.dan.fdatahelix;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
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
 * BeanInfo für {@link FDataHelix}: gemaltes Palette-Icon (16/32) im F-Stil und
 * beschriftete Properties für das NetBeans-Property-Sheet.
 *
 * <p>Das Icon zeichnet eine Miniatur-Doppelhelix aus zwei gegenläufigen
 * Sinuskurven mit Sprossen und Knotenpunkten &mdash; komplett programmatisch,
 * ohne Bild-Asset.</p>
 *
 * @author com.dan
 */
public class FDataHelixBeanInfo extends SimpleBeanInfo {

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

            float cx = size / 2f;
            float top = size * 0.13f;
            float bottom = size * 0.87f;
            float amp = size * 0.24f;
            // Anderthalb Wicklungen über die Icon-Höhe — genug, um die
            // Verschlingung erkennbar zu machen. Bei zwei oder mehr Wicklungen
            // wird die Kurve bei 16 px zum Zickzack-Matsch.
            float turns = 1.5f;
            int steps = Math.max(16, size * 2);

            // Sprossen zuerst, damit die Knoten darüber liegen
            g2.setStroke(new BasicStroke(Math.max(0.6f, size * 0.035f)));
            for (int i = 0; i <= steps; i += Math.max(2, steps / 7)) {
                float t = (float) i / steps;
                float y = top + (bottom - top) * t;
                float dx = amp * (float) Math.sin(t * turns * 2 * Math.PI);
                float depth = 0.45f + 0.55f * Math.abs((float) Math.cos(t * turns * 2 * Math.PI));
                g2.setColor(new Color(255, 255, 255, Math.round(70 * depth)));
                g2.draw(new java.awt.geom.Line2D.Float(cx - dx, y, cx + dx, y));
            }

            // Die beiden Stränge
            g2.setStroke(new BasicStroke(Math.max(1.1f, size * 0.085f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            drawStrand(g2, cx, top, bottom, amp, turns, steps, 0f, TURQUOISE);
            drawStrand(g2, cx, top, bottom, amp, turns, steps, (float) Math.PI, WINE);

            // Knoten an den Umkehrpunkten, mit Glühen
            for (int k = 0; k < 3; k++) {
                float t = (k + 0.5f) / 3f;
                float y = top + (bottom - top) * t;
                float dx = amp * (float) Math.sin(t * turns * 2 * Math.PI);
                Color c = (k % 2 == 0) ? TURQUOISE : WINE;
                float r = Math.max(1.0f, size * 0.075f);
                float glow = r * 2.6f;
                g2.setPaint(new RadialGradientPaint(
                        new Point2D.Float(cx + dx, y), glow,
                        new float[] { 0f, 1f },
                        new Color[] { new Color(c.getRed(), c.getGreen(), c.getBlue(), 150),
                                      new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
                g2.fill(new Ellipse2D.Float(cx + dx - glow, y - glow, glow * 2, glow * 2));
                g2.setPaint(new GradientPaint(cx + dx - r, y - r, lighten(c),
                        cx + dx + r, y + r, c));
                g2.fill(new Ellipse2D.Float(cx + dx - r, y - r, r * 2, r * 2));
                // Shine
                g2.setColor(new Color(255, 255, 255, 165));
                g2.fill(new Ellipse2D.Float(cx + dx - r * 0.45f, y - r * 0.62f, r * 0.5f, r * 0.38f));
            }

            // Glas-Rim des Grundkörpers
            g2.setStroke(new BasicStroke(Math.max(0.7f, size * 0.04f)));
            g2.setColor(new Color(255, 255, 255, 46));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, size - 1f, size - 1f,
                    size * 0.16f, size * 0.16f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    private static void drawStrand(Graphics2D g2, float cx, float top, float bottom, float amp,
                                    float turns, int steps, float phase, Color color) {
        java.awt.geom.Path2D.Float path = new java.awt.geom.Path2D.Float();
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            float y = top + (bottom - top) * t;
            float x = cx + amp * (float) Math.sin(t * turns * 2 * Math.PI + phase);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        g2.setColor(color);
        g2.draw(path);
    }

    private static Color lighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 90),
                         Math.min(255, c.getGreen() + 90),
                         Math.min(255, c.getBlue() + 90));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        List<PropertyDescriptor> pds = new ArrayList<PropertyDescriptor>();
        try {
            add(pds, "helixRadius", "Helix-Radius", "Abstand der Stränge von der Drehachse.");
            add(pds, "riseStep", "Ganghöhe", "Höhenzuwachs je Datenpaar.");
            add(pds, "twistStep", "Verdrehung", "Winkelzuwachs je Datenpaar in Grad.");
            add(pds, "markerMinRadius", "Marker min.", "Radius beim kleinsten Messwert.");
            add(pds, "markerMaxRadius", "Marker max.", "Radius beim größten Messwert.");
            add(pds, "rungRadius", "Sprossendicke", "Radius der Verbindungszylinder.");
            add(pds, "markerShape", "Marker-Form", "Körperform der Marker: SPHERE, CUBE, TORUS.");
            add(pds, "valueEncoding", "Wertkodierung", "Welche Kanäle den Messwert kodieren.");

            add(pds, "rotation", "Drehwinkel", "Drehung der Helix um die vertikale Achse in Grad.");
            add(pds, "autoRotate", "Auto-Rotation", "Dreht die Helix fortlaufend.");
            add(pds, "autoRotateSpeed", "Rotationsgeschwindigkeit", "Grad pro Sekunde.");
            add(pds, "pitch", "Kameraneigung", "Neigung der Kamera in Grad (-60..60).");
            add(pds, "distance", "Kameraabstand", "Abstand zur Helix-Achse (2.2..24), mit Auto-Fit die Untergrenze.");
            add(pds, "autoFit", "Auto-Fit", "Rückt die Kamera zurück, bis die Helix seitlich ins Bild passt.");
            add(pds, "scrollPosition", "Scrollposition", "Index-Position in der Bildmitte.");
            add(pds, "smoothScroll", "Weiches Scrollen", "Einschwingen statt harter Sprünge.");

            add(pds, "strandColorA", "Farbe Strang A", "null = Theme-Primärfarbe (türkis).");
            add(pds, "strandColorB", "Farbe Strang B", "null = Theme-Akzentfarbe (weinrot).");
            add(pds, "highValueColor", "Farbe Maximum", "Zielfarbe der Wertrampe (null = Theme).");
            add(pds, "rungColor", "Sprossenfarbe", "null = aus beiden Strangfarben gemischt.");
            add(pds, "backWallColor", "Wandfarbe", "null = aus dem Theme ableiten.");
            add(pds, "showBackWall", "Rückwand", "Fläche hinter der Helix als Schattenfänger.");
            add(pds, "showShadow", "Schatten", "Schattenwurf auf die Rückwand.");
            add(pds, "wallDistance", "Wandabstand", "Abstand der Rückwand hinter der Achse.");
            add(pds, "shadowMapSize", "Shadow-Map", "Kantenlänge der Shadow-Map in Texeln.");

            add(pds, "ambientIntensity", "Grundhelligkeit", "Helligkeit der unbeleuchteten Seite (0..1).");
            add(pds, "keyLightIntensity", "Key-Light (türkis)", "Stärke des türkisen Hauptlichts (0..6).");
            add(pds, "fillLightIntensity", "Fill-Light (weinrot)", "Stärke des weinroten Gegenlichts (0..6).");
            add(pds, "glowIntensity", "Leuchtstärke", "Skaliert das Marker-Glühen (0..3).");

            add(pds, "showLabels", "Labels", "Paar-Labels seitlich neben der Helix.");
            add(pds, "showTooltip", "Tooltip", "Glas-Popup beim Überfahren eines Markers.");
            add(pds, "showAxis", "Achse", "Leuchtlinie entlang der Drehachse.");
            add(pds, "interactive", "Interaktiv", "Drehen, Scrollen, Zoomen und Auswahl per Maus.");

            add(pds, "markerStacks", "Marker-Meridiane", "Unterteilungen der Marker-Kugel von Pol zu Pol.");
            add(pds, "markerSlices", "Marker-Breitenkreise", "Unterteilungen um den Äquator.");
            add(pds, "rungSegments", "Sprossen-Segmente", "Umfangssegmente der Zylinder.");
            add(pds, "renderScale", "Renderauflösung", "Obergrenze relativ zur Komponentengröße (0.25..1).");
        } catch (IntrospectionException ex) {
            return null; // Introspection übernimmt
        }
        return pds.toArray(new PropertyDescriptor[0]);
    }

    private static void add(List<PropertyDescriptor> pds, String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FDataHelix.class);
        pd.setDisplayName(display);
        pd.setShortDescription(desc);
        pds.add(pd);
    }
}
