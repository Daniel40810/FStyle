package com.dan.fslimemold;

import com.dan.fstyle.FGlowBuffer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FSlimeMold}. Die 16×16- und 32×32-Icons werden
 * programmatisch gemalt &mdash; eine Schale mit verzweigtem Adernetz, das
 * Leuchten über denselben {@link FGlowBuffer} wie die Komponente.
 *
 * @author com.dan
 */
public class FSlimeMoldBeanInfo extends SimpleBeanInfo {

    private static final Class<FSlimeMold> BEAN = FSlimeMold.class;

    private static final Color DISH = new Color(0x0B, 0x10, 0x18);
    private static final Color RIM  = new Color(140, 200, 255, 170);
    private static final Color VEIN = new Color(0x00, 0xB5, 0xAD);
    private static final Color HOT  = new Color(0xEA, 0xFB, 0xFF);
    private static final Color DEEP = new Color(0x6E, 0x00, 0x20);

    /** Richtungen der Hauptadern: Winkel in Grad und Länge relativ zum Radius. */
    private static final double[][] VEINS = {
            { -90, 0.86 }, { -28, 0.78 }, {  36, 0.88 },
            {  96, 0.74 }, { 152, 0.84 }, { 208, 0.70 }
    };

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
            float d = s - 2 * pad;
            float cx = s / 2f, cy = s / 2f;
            float r = d / 2f;

            Ellipse2D.Float dish = new Ellipse2D.Float(pad, pad, d, d);
            g.setPaint(new GradientPaint(0, pad, DISH.brighter(), 0, pad + d, DISH.darker()));
            g.fill(dish);

            // Adern: leicht gebogene Kurven von der Mitte nach außen
            FGlowBuffer buf = new FGlowBuffer(s, s);
            for (int i = 0; i < VEINS.length; i++) {
                double a = Math.toRadians(VEINS[i][0]);
                double len = VEINS[i][1] * r;
                double ex = cx + Math.cos(a) * len;
                double ey = cy + Math.sin(a) * len;
                double bend = (i % 2 == 0) ? 0.35 : -0.35;
                double mx = cx + Math.cos(a) * len * 0.5 - Math.sin(a) * len * bend * 0.5;
                double my = cy + Math.sin(a) * len * 0.5 + Math.cos(a) * len * bend * 0.5;

                int steps = Math.max(6, s / 2);
                for (int k = 0; k <= steps; k++) {
                    double t = k / (double) steps;
                    double it = 1 - t;
                    double x = it * it * cx + 2 * it * t * mx + t * t * ex;
                    double y = it * it * cy + 2 * it * t * my + t * t * ey;
                    Color c = blend(HOT, DEEP, (float) t);
                    buf.addDisc(x, y, Math.max(1.0, s * 0.075) * (1.1 - 0.45 * t),
                            c.getRed(), c.getGreen(), c.getBlue(), 0.32);
                }
            }
            buf.drawTo(g);

            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.055f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < VEINS.length; i++) {
                double a = Math.toRadians(VEINS[i][0]);
                double len = VEINS[i][1] * r;
                double ex = cx + Math.cos(a) * len;
                double ey = cy + Math.sin(a) * len;
                double bend = (i % 2 == 0) ? 0.35 : -0.35;
                double mx = cx + Math.cos(a) * len * 0.5 - Math.sin(a) * len * bend * 0.5;
                double my = cy + Math.sin(a) * len * 0.5 + Math.cos(a) * len * bend * 0.5;
                g.setColor(VEIN);
                g.draw(new QuadCurve2D.Double(cx, cy, mx, my, ex, ey));
            }

            // Knoten an den Enden und in der Mitte
            float nr = Math.max(1.1f, s * 0.075f);
            for (int i = 0; i < VEINS.length; i++) {
                double a = Math.toRadians(VEINS[i][0]);
                double len = VEINS[i][1] * r;
                double ex = cx + Math.cos(a) * len;
                double ey = cy + Math.sin(a) * len;
                g.setColor(HOT);
                g.fill(new Ellipse2D.Double(ex - nr, ey - nr, nr * 2, nr * 2));
            }
            float hr = nr * 1.7f;
            g.setColor(new Color(0x00, 0xE0, 0xD4));
            g.fill(new Ellipse2D.Float(cx - hr, cy - hr, hr * 2, hr * 2));
            g.setColor(HOT);
            g.setStroke(new BasicStroke(Math.max(0.8f, s * 0.035f)));
            g.draw(new Ellipse2D.Float(cx - hr, cy - hr, hr * 2, hr * 2));

            // Glasrand der Schale
            g.setStroke(new BasicStroke(Math.max(0.9f, s * 0.05f)));
            g.setColor(RIM);
            g.draw(dish);
        } finally {
            g.dispose();
        }
        return img;
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",            "Datenmodell (FSlimeMoldModel) mit den Knoten des Feldes"),
                    pd("palette",          "Farbskala der Pheromonspur"),
                    pd("viewMode",         "Welche Ebenen gezeigt werden (Spur, Agenten, Netz)"),
                    pd("dishShape",        "Form des Substrats: Petrischale oder Platte"),

                    pd("padding",          "Außenabstand in Pixeln"),
                    pd("dishArc",          "Eckenradius der rechteckigen Platte"),
                    pd("nodeRadius",       "Grundradius eines Knotens"),
                    pd("labelGap",         "Abstand der Beschriftung zum Knoten"),
                    pd("rimStrokeWidth",   "Strichbreite des Glasrands"),

                    pd("agentCount",       "Anzahl der Agenten — sät die Population neu aus"),
                    pd("gridScale",        "Pixel je Gitterzelle; größer heißt gröber und schneller"),
                    pd("sensorAngle",      "Öffnungswinkel der seitlichen Sensoren (Radiant)"),
                    pd("sensorDistance",   "Riechweite nach vorn in Gitterzellen"),
                    pd("turnAngle",        "Drehwinkel pro Schritt (Radiant)"),
                    pd("moveSpeed",        "Schrittweite in Gitterzellen"),
                    pd("depositAmount",    "Spurmenge, die ein Agent pro Schritt hinterlässt"),
                    pd("decayRate",        "Verdunstung pro Schritt; höher heißt kurzlebigere Adern"),
                    pd("diffuseRate",      "Anteil der 3×3-Diffusion pro Schritt"),
                    pd("wanderJitter",     "Zufällige Richtungsstreuung pro Schritt"),
                    pd("nodeAttraction",   "Stärke des Lockstoffs der Knoten"),
                    pd("attractionRadius", "Reichweite des Lockstoffs in Gitterzellen"),
                    pd("spawnRadius",      "Streuradius beim Aussäen der Agenten"),
                    pd("respawnRate",      "Anteil der Agenten, die pro Schritt zurückgesetzt werden"),
                    pd("trailScale",       "Spurwert, der als volle Farbsättigung gilt"),
                    pd("trailOpacity",     "Deckkraft der Pheromonspur (0..1)"),
                    pd("stepsPerFrame",    "Simulationsschritte je Frame"),
                    pd("warmupSteps",      "Schritte, die beim Aufbau vorab gerechnet werden"),

                    pd("networkInterval",  "Frames zwischen zwei Netz-Auswertungen"),
                    pd("linkThreshold",    "Ab welcher Spurstärke eine Verbindung gilt"),
                    pd("linkSamples",      "Abtastpunkte je Knotenpaar"),
                    pd("linkEase",         "Trägheit, mit der Kanten ein- und ausblenden"),

                    pd("dishColor",        "Grundfarbe des Substrats"),
                    pd("dishRimColor",     "Randfarbe der Schale"),
                    pd("nodeColor",        "Knotenfarbe; null nimmt die Leitfarbe der Palette"),
                    pd("nodeRimColor",     "Randfarbe der Knoten"),
                    pd("linkColor",        "Kantenfarbe; null nimmt die Leitfarbe der Palette"),
                    pd("agentColor",       "Farbe der einzelnen Agenten"),
                    pd("labelColor",       "Farbe der Knotenbeschriftung"),
                    pd("statusColor",      "Farbe der Statuszeile"),
                    pd("selectionColor",   "Farbe der Auswahlmarkierung"),
                    pd("glassHighlight",   "Farbe des Glanzlichts auf der Schale"),
                    pd("shadowColor",      "Schattenfarbe unter der Schale"),

                    pd("animated",         "Simulation läuft mit"),
                    pd("paused",           "Hält die Simulation an; step() geht weiterhin"),
                    pd("showTrail",        "Pheromonspur anzeigen"),
                    pd("showAgents",       "Agenten als Punkte anzeigen"),
                    pd("showLinks",        "Erkanntes Netz als Kanten anzeigen"),
                    pd("showNodes",        "Knoten anzeigen"),
                    pd("showLabels",       "Knotennamen anzeigen"),
                    pd("showStatus",       "Statuszeile unter der Schale anzeigen"),
                    pd("glassEffects",     "Glanz, Reflexe und Glasrand zeichnen"),
                    pd("interactive",      "Hover-Popup und Auswahl per Klick"),
                    pd("nodesDraggable",   "Knoten lassen sich mit der Maus verschieben"),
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
