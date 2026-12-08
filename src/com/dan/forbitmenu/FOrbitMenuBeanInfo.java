package com.dan.forbitmenu;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FOrbitMenu}. Gemalte 16×16- und 32×32-Icons
 * (Kern mit drei Satelliten auf gestrichelter Bahn) &mdash; kein Bild-Asset.
 *
 * @author com.dan
 */
public class FOrbitMenuBeanInfo extends SimpleBeanInfo {

    private static final Class<FOrbitMenu> BEAN = FOrbitMenu.class;

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE      = new Color(0x8B, 0x00, 0x24);
    private static final Color RIM       = new Color(140, 200, 255, 170);
    private static final Color GLOW      = new Color(0x00, 0xB5, 0xAD, 120);
    private static final Color HIGHLIGHT = new Color(255, 255, 255, 150);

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

            float c  = s / 2f;
            float orbit = s * 0.34f;
            float coreR = s * 0.155f;
            float satR  = s * 0.095f;

            // Glow um den Kern
            float gr = s * 0.46f;
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(c, c), gr,
                    new float[]{0.25f, 1f},
                    new Color[]{GLOW, new Color(GLOW.getRed(), GLOW.getGreen(), GLOW.getBlue(), 0)}));
            g.fill(new Ellipse2D.Float(c - gr, c - gr, gr * 2, gr * 2));

            // Umlaufbahn (gestrichelt)
            g.setStroke(new BasicStroke(Math.max(0.8f, s / 22f), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 10f, new float[]{s * 0.11f, s * 0.13f}, 0f));
            g.setColor(new Color(140, 200, 255, 90));
            g.draw(new Ellipse2D.Float(c - orbit, c - orbit, orbit * 2, orbit * 2));

            // drei Satelliten mit Verbindungslinien
            double[] angles = { -Math.PI / 2, Math.PI / 6, Math.PI * 5 / 6 };
            g.setStroke(new BasicStroke(Math.max(0.7f, s / 26f), BasicStroke.CAP_ROUND, 0));
            for (int i = 0; i < angles.length; i++) {
                float sx = (float) (c + Math.cos(angles[i]) * orbit);
                float sy = (float) (c + Math.sin(angles[i]) * orbit);
                g.setColor(new Color(150, 225, 255, 110));
                g.draw(new Line2D.Float(c, c, sx, sy));
                orb(g, sx, sy, satR, s);
            }

            // Kern
            orb(g, c, c, coreR, s);

        } finally {
            g.dispose();
        }
        return img;
    }

    /** Kleine Glaskugel mit Türkis→Weinrot-Verlauf, Rim und Glanzpunkt. */
    private static void orb(Graphics2D g, float cx, float cy, float r, int s) {
        Ellipse2D.Float e = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g.setPaint(new GradientPaint(cx, cy - r, TURQUOISE, cx, cy + r, WINE));
        g.fill(e);
        g.setColor(new Color(180, 220, 255, 45));
        g.fill(e);

        // Glanz
        float hr = r * 0.55f;
        g.setColor(HIGHLIGHT);
        g.fill(new Ellipse2D.Float(cx - r * 0.45f - hr / 2, cy - r * 0.45f - hr / 2, hr, hr * 0.8f));

        g.setStroke(new BasicStroke(Math.max(0.8f, s / 24f)));
        g.setColor(RIM);
        g.draw(e);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("model",             "Datenmodell (FOrbitMenuModel) mit den Items"),
                    pd("orbitLayout",       "Verteilung der Satelliten (Ring, Halbkreis, Spirale …)"),

                    pd("coreRadius",        "Radius des Kerns in Pixeln"),
                    pd("satelliteRadius",   "Radius eines Satelliten in Pixeln"),
                    pd("orbitRadius",       "Radius der äußeren Umlaufbahn"),
                    pd("innerOrbitRadius",  "Radius der inneren Bahn (Doppelring / Spirale)"),
                    pd("rimStrokeWidth",    "Strichbreite des Glasrands"),
                    pd("labelArc",          "Eckenradius der Hover-Beschriftung"),
                    pd("labelGap",          "Abstand der Beschriftung zum Satelliten"),

                    pd("springStiffness",   "Federhärte: höher = schnelleres Ausschwärmen"),
                    pd("springDamping",     "Dämpfung: niedriger = mehr Überschwingen"),
                    pd("staggerFrames",     "Versatz zwischen zwei Satellitenstarts (Frames)"),
                    pd("swirlAngle",        "Winkel-Vorlauf beim Ausschwärmen (Spiraleffekt, Radiant)"),
                    pd("orbitSpeed",        "Rotation der Bahn in Radiant pro Frame"),
                    pd("hoverEaseIn",       "Easing beim Hover-Aufblenden"),
                    pd("hoverEaseOut",      "Easing beim Hover-Ausblenden"),
                    pd("trailLength",       "Länge des Leuchtschweifs (Anzahl Stützpunkte)"),
                    pd("particleCount",     "Anzahl der Funken beim Öffnen"),

                    pd("liquidColorTop",    "Satellitenfarbe oben (Türkis)"),
                    pd("liquidColorBottom", "Satellitenfarbe unten (Weinrot)"),
                    pd("coreColorTop",      "Kernfarbe oben"),
                    pd("coreColorBottom",   "Kernfarbe unten"),
                    pd("glassRim",          "Farbe des Glasrands"),
                    pd("glassBody",         "Farbe der Glasfüllung"),
                    pd("glassHighlight",    "Farbe des Glanzlichts"),
                    pd("shadowColor",       "Schattenfarbe"),
                    pd("glowColor",         "Farbe des Leuchthofs"),
                    pd("rippleColor",       "Farbe der Druckwelle"),
                    pd("connectorColor",    "Farbe der Verbindungslinien"),
                    pd("orbitRingColor",    "Farbe der Umlaufbahn"),
                    pd("textColor",         "Textfarbe der Beschriftung"),
                    pd("badgeColor",        "Hintergrundfarbe des Badges"),
                    pd("badgeTextColor",    "Textfarbe des Badges"),
                    pd("veilColor",         "Abdunklung im Overlay-Betrieb"),

                    pd("animated",          "Dauer-Animation (Rotation, Atmen) aktiv"),
                    pd("trailsVisible",     "Leuchtschweife sichtbar"),
                    pd("particlesVisible",  "Funken sichtbar"),
                    pd("orbitRingVisible",  "Umlaufbahn sichtbar"),
                    pd("connectorsVisible", "Verbindungslinien sichtbar"),
                    pd("labelsVisible",     "Beschriftung beim Hover sichtbar"),
                    pd("veilVisible",       "Hintergrund abdunkeln (Overlay-Betrieb)"),
                    pd("closeOnSelect",     "Nach Auswahl automatisch schließen"),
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
