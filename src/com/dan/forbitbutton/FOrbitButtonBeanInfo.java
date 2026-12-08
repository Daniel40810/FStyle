package com.dan.forbitbutton;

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

/**
 * BeanInfo für {@link FOrbitButton}. Palette-Icons in 16&times;16 und
 * 32&times;32 werden programmatisch gemalt &mdash; kein Bild-Asset im JAR.
 *
 * <p>Das Icon zeigt das Motiv der Komponente: eine Glaskapsel, umlaufen von
 * einer Ellipsenbahn mit zwei leuchtenden Satelliten.</p>
 *
 * @author com.dan
 */
public class FOrbitButtonBeanInfo extends SimpleBeanInfo {

    private static final Class<FOrbitButton> BEAN = FOrbitButton.class;

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case BeanInfo.ICON_COLOR_16x16:
            case BeanInfo.ICON_MONO_16x16:
                return paint(16);
            case BeanInfo.ICON_COLOR_32x32:
            case BeanInfo.ICON_MONO_32x32:
                return paint(32);
            default:
                return null;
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

            final Color turquoise = new Color(0x00, 0xB5, 0xAD);
            final Color wine      = new Color(0x8B, 0x00, 0x24);
            final Color spark     = new Color(0x7C, 0xFF, 0xF4);

            float cx = s * 0.5f;
            float cy = s * 0.5f;

            // ---- Orbit-Bahn ----
            float orx = s * 0.44f;
            float ory = s * 0.30f;
            g.setStroke(new BasicStroke(Math.max(0.8f, s / 22f)));
            g.setColor(new Color(140, 200, 255, 90));
            g.draw(new Ellipse2D.Float(cx - orx, cy - ory, orx * 2, ory * 2));

            // ---- Satellit hinten (oben) ----
            drawSpark(g, cx + orx * 0.62f, cy - ory * 0.78f, s * 0.085f, spark, 0.55f);

            // ---- Glaskapsel ----
            float bw = s * 0.62f;
            float bh = s * 0.34f;
            float bx = cx - bw / 2f;
            float by = cy - bh / 2f;
            float arc = bh;

            RoundRectangle2D.Float capsule =
                    new RoundRectangle2D.Float(bx, by, bw, bh, arc, arc);

            g.setPaint(new GradientPaint(0, by, turquoise, 0, by + bh, wine));
            g.fill(capsule);

            g.setColor(new Color(180, 220, 255, 45));
            g.fill(capsule);

            // Glanzstreifen
            int sw = Math.max(1, (int) (bw * 0.26f));
            g.setPaint(new GradientPaint(bx, 0, new Color(255, 255, 255, 110),
                    bx + sw, 0, new Color(255, 255, 255, 0)));
            g.fillRect((int) bx, (int) by, sw, (int) bh + 1);

            // Rim
            g.setStroke(new BasicStroke(Math.max(0.9f, s / 20f)));
            g.setColor(new Color(140, 200, 255, 175));
            g.draw(capsule);

            // ---- Satellit vorne (unten) ----
            drawSpark(g, cx - orx * 0.55f, cy + ory * 0.84f, s * 0.11f, spark, 1.0f);

        } finally {
            g.dispose();
        }
        return img;
    }

    /** Leuchtpunkt mit weichem Halo (Radialverlauf statt echtem Glow-Puffer). */
    private void drawSpark(Graphics2D g, float x, float y, float r, Color c, float a) {
        float halo = Math.max(1.2f, r * 3.0f);
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(x, y), halo,
                new float[] { 0f, 1f },
                new Color[] {
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (150 * a)),
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
        g.fill(new Ellipse2D.Float(x - halo, y - halo, halo * 2, halo * 2));

        g.setColor(new Color(255, 255, 255, (int) (235 * a)));
        g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                    pd("variant",          "Farbvariante (PRIMARY / ACCENT / DANGER / SUCCESS / GHOST)"),
                    pd("trajectory",       "Bahnkurve der Satelliten"),
                    pd("orbiterCount",     "Anzahl umlaufender Satelliten (0..24)"),
                    pd("orbitSpeed",       "Phasenzuwachs pro Frame; negativ = Gegenlauf"),
                    pd("hoverSpeedBoost",  "Geschwindigkeitsfaktor bei vollem Hover"),
                    pd("particleSize",     "Basisradius eines Satelliten in Pixeln"),
                    pd("glowIntensity",    "Grundhelligkeit des Leuchtens (0..2)"),
                    pd("trailLength",      "Länge des Partikelschweifs (0 = aus)"),
                    pd("parallax",         "Versatz des Labels zum Cursor (0..1)"),
                    pd("orbitVisible",     "Orbit sichtbar"),
                    pd("animated",         "Animation aktiv"),
                    pd("hoverEnabled",     "Hover-Reaktion aktiv"),
                    pd("burstEnabled",     "Funkenausbruch bei Klick/Zündung"),
                    pd("shineVisible",     "Glanzstreifen sichtbar"),

                    pd("chargeRequired",   "Gedrückt halten zum Auslösen (Ladebogen)"),
                    pd("chargeDurationMs", "Ladedauer bis zur Zündung in ms"),
                    pd("chargeReleaseSpeed", "Rückfluss pro Frame beim Loslassen"),
                    pd("chargeArcWidth",   "Strichbreite des Ladebogens"),
                    pd("chargeInflowRate", "Angesaugte Funken pro Frame"),
                    pd("chargeColor",      "Farbe des Ladebogens (null = aus Variante)"),

                    pd("arc",              "Eckenradius des Körpers (999 = Kapsel)"),
                    pd("padX",             "Horizontaler Innenabstand"),
                    pd("padY",             "Vertikaler Innenabstand"),
                    pd("orbitMargin",      "Laufraum außerhalb des Körpers"),
                    pd("ringGap",          "Abstand Bahn zur Körperkante"),
                    pd("rimStrokeWidth",   "Strichbreite des Glasrands"),
                    pd("iconGap",          "Abstand Icon zu Text"),
                    pd("fIcon",            "Optionales Icon links vom Text"),

                    pd("particleColorA",   "Leuchtfarbe erster Satellit (null = Variante)"),
                    pd("particleColorB",   "Leuchtfarbe letzter Satellit (null = Variante)"),
                    pd("glassRim",         "Farbe des Glasrands"),
                    pd("glassBody",        "Farbe der Glasfüllung"),
                    pd("glassHighlight",   "Farbe des Glanzstreifens"),
                    pd("shadowColor",      "Schattenfarbe"),
                    pd("normalTextColor",  "Textfarbe im Ruhezustand"),
                    pd("hoverTextColor",   "Textfarbe beim Hover"),
                    pd("pressTextColor",   "Textfarbe beim Drücken"),

                    pd("restAlpha",        "Glasfläche im Ruhezustand (0..255)"),
                    pd("hoverAlpha",       "Glasfläche beim Hover (0..255)"),
                    pd("pressAlpha",       "Glasfläche beim Drücken (0..255)"),
                    pd("hoverEaseIn",      "Easing beim Einblenden"),
                    pd("hoverEaseOut",     "Easing beim Ausblenden"),
                    pd("pressEase",        "Easing des Press-Sinks"),
                    pd("focusEase",        "Easing des Fokusrings"),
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
