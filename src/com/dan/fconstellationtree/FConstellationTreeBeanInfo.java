package com.dan.fconstellationtree;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;
import java.util.Random;

/**
 * BeanInfo für {@link FConstellationTree}. Die gemalten 16×16- und 32×32-Icons
 * zeigen ein kleines Sternbild und benutzen dafür denselben {@link FGlowBuffer}
 * wie die Komponente &mdash; kein Bild-Asset.
 *
 * @author com.dan
 */
public class FConstellationTreeBeanInfo extends SimpleBeanInfo {

    private static final Class<FConstellationTree> BEAN = FConstellationTree.class;

    private static final Color SPACE = new Color(0x08, 0x0B, 0x14);
    private static final Color EDGE  = new Color(150, 225, 255, 110);
    private static final Color INNER = new Color(0x14, 0xD8, 0xCB);
    private static final Color OUTER = new Color(0x8B, 0x00, 0x24);
    private static final Color CORE  = new Color(0xEA, 0xFB, 0xFF);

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

            // Raum
            g.setColor(SPACE);
            g.fillRoundRect(0, 0, s, s, (int) (s * 0.28f), (int) (s * 0.28f));

            float cx = s / 2f, cy = s / 2f;
            float r = s * 0.32f;

            // vier Satelliten auf einem Ring
            double[] ang = { -Math.PI / 2, Math.PI / 6, Math.PI * 5 / 6, Math.PI };
            float[] sxs = new float[ang.length];
            float[] sys = new float[ang.length];
            for (int i = 0; i < ang.length; i++) {
                sxs[i] = (float) (cx + Math.cos(ang[i]) * r * (i == 3 ? 0.62 : 1.0));
                sys[i] = (float) (cy + Math.sin(ang[i]) * r * (i == 3 ? 0.62 : 1.0));
            }

            // Bahnen
            g.setColor(EDGE);
            g.setStroke(new BasicStroke(Math.max(0.7f, s / 26f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < ang.length; i++) {
                g.draw(new Line2D.Float(cx, cy, sxs[i], sys[i]));
            }

            // Sterne additiv
            FGlowBuffer buf = new FGlowBuffer(s, s);
            Random rnd = new Random(1701L);

            // Hintergrundsterne
            for (int i = 0; i < s; i++) {
                double bx = rnd.nextDouble() * s;
                double by = rnd.nextDouble() * s;
                double m = 0.2 + rnd.nextDouble() * 0.5;
                buf.addDisc(bx, by, s / 24.0, 190, 220, 255, 0.30 * m);
            }

            // Wurzelstern
            star(buf, cx, cy, s * 0.11f, INNER, 1.0);
            // Satelliten
            for (int i = 0; i < ang.length; i++) {
                double t = (i + 1) / (double) (ang.length + 1);
                Color c = blend(INNER, OUTER, t);
                star(buf, sxs[i], sys[i], s * 0.072f, c, 0.85);
            }
            buf.drawTo(g);

        } finally {
            g.dispose();
        }
        return img;
    }

    private static void star(FGlowBuffer buf, double x, double y, double r,
                             Color c, double intensity) {
        buf.addDisc(x, y, r * 3.4, c.getRed(), c.getGreen(), c.getBlue(), 0.16 * intensity);
        buf.addDisc(x, y, r * 1.5, c.getRed(), c.getGreen(), c.getBlue(), 0.55 * intensity);
        buf.addDisc(x, y, r * 0.55, CORE.getRed(), CORE.getGreen(), CORE.getBlue(),
                Math.min(1.0, 1.10 * intensity));
    }

    private static Color blend(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",              "Datenmodell (FConstellationTreeModel) mit Wurzel und Querverbindungen"),
                    pd("starLayout",         "Ruhelage der Federn (radial, spiralig, frei)"),
                    pd("labelPolicy",        "Wann Sternnamen eingeblendet werden"),
                    pd("labelZoomThreshold", "Zoomstufe, ab der alle Namen erscheinen"),
                    pd("selectedStar",       "Ausgewählter Stern"),
                    pd("zoom",               "Aktuelle Zoomstufe"),

                    pd("ringGap",            "Abstand zweier Ebenen in Weltkoordinaten"),
                    pd("baseStarRadius",     "Grundradius eines Sterns"),
                    pd("depthFalloff",       "Wie stark Sterne mit der Tiefe schrumpfen"),
                    pd("edgeBow",            "Krümmung der Energiebahnen"),
                    pd("glowSpread",         "Radius des Leuchthofs als Vielfaches des Sternradius"),
                    pd("glowIntensity",      "Helligkeit der Sterne (0..1)"),
                    pd("labelArc",           "Eckenradius der Namensplakette"),
                    pd("rimStrokeWidth",     "Strichbreite des Glasrands"),

                    pd("anchorStiffness",    "Federhärte zur berechneten Ruhelage"),
                    pd("linkStiffness",      "Federhärte zum Elternstern"),
                    pd("repulsion",          "Stärke der Abstoßung zwischen Sternen"),
                    pd("repulsionRadius",    "Reichweite der Abstoßung"),
                    pd("repulsionMaxNodes",  "Obergrenze, bis zu der die Abstoßung berechnet wird"),
                    pd("damping",            "Dämpfung der Bewegung (niedriger = träger)"),
                    pd("spawnImpulse",       "Wurfstärke beim Aufklappen"),
                    pd("fadeSpeed",          "Ein- und Ausblendgeschwindigkeit"),
                    pd("spiralTwist",        "Winkelversatz je Ebene im Spiral-Layout"),
                    pd("cameraEase",         "Trägheit von Schwenk und Zoom"),
                    pd("minZoom",            "Kleinste Zoomstufe"),
                    pd("maxZoom",            "Größte Zoomstufe"),

                    pd("starfieldCount",     "Anzahl der Hintergrundsterne"),
                    pd("parallaxMin",        "Geringste Parallaxe (fernste Sterne)"),
                    pd("parallaxMax",        "Größte Parallaxe (nächste Sterne)"),
                    pd("pulseSpeed",         "Geschwindigkeit der Energieimpulse"),
                    pd("pulsesPerEdge",      "Impulse je Bahn"),

                    pd("spaceColor",         "Hintergrundfarbe des Raums"),
                    pd("starCoreColor",      "Farbe des Sternkerns"),
                    pd("starInnerColor",     "Sternfarbe nahe der Wurzel"),
                    pd("starOuterColor",     "Sternfarbe in großer Tiefe"),
                    pd("edgeColor",          "Farbe der Hierarchiebahnen"),
                    pd("pulseColor",         "Farbe der Energieimpulse"),
                    pd("linkColor",          "Farbe der Querverbindungen"),
                    pd("selectionColor",     "Farbe von Auswahlring und Pfad"),
                    pd("backgroundStarColor","Farbe der Hintergrundsterne"),
                    pd("labelColor",         "Textfarbe der Sternnamen"),
                    pd("labelBackground",    "Füllfarbe der Namensplakette"),
                    pd("glassRim",           "Farbe des Glasrands"),
                    pd("glassHighlight",     "Farbe des Glanzlichts"),
                    pd("shadowColor",        "Schattenfarbe"),
                    pd("badgeColor",         "Hintergrundfarbe des Badges"),
                    pd("badgeTextColor",     "Textfarbe des Badges"),

                    pd("animated",           "Physik, Funkeln und Impulse laufen"),
                    pd("starfieldVisible",   "Hintergrund-Sternenfeld anzeigen"),
                    pd("linksVisible",       "Querverbindungen anzeigen"),
                    pd("edgesVisible",       "Hierarchiebahnen anzeigen"),
                    pd("pulsesVisible",      "Energieimpulse anzeigen"),
                    pd("iconsVisible",       "Symbole in großen Sternen anzeigen"),
                    pd("badgesVisible",      "Badges anzeigen"),
                    pd("selectionPathVisible","Pfad zur Wurzel hervorheben"),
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
