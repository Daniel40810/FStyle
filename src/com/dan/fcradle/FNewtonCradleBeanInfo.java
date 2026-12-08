package com.dan.fcradle;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * BeanInfo für {@link FNewtonCradle} — gemaltes Palette-Icon + Property-Descriptors.
 * <p>
 * Das Icon zeigt ein Mini-Kugelstoßpendel: Querbalken, drei Kugeln an Fäden,
 * die linke ausgelenkt. Komplett programmatisch, kein PNG-Asset.
 *
 * @author com.dan
 */
public class FNewtonCradleBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED  = new Color(0x8B, 0x00, 0x24);
    private static final Color GLASS_RIM = new Color(140, 200, 255, 150);
    private static final Color RIG       = new Color(0x24, 0x2E, 0x3C);

    @Override
    public Image getIcon(int kind) {
        int sz = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float d = sz;
        float barY = d * 0.16f;
        float barH = Math.max(1.5f, d * 0.09f);
        float left = d * 0.10f, right = d * 0.90f;

        // Querbalken
        RoundRectangle2D bar = new RoundRectangle2D.Float(
                left, barY, right - left, barH, barH * 0.6f, barH * 0.6f);
        g2.setPaint(new GradientPaint(0, barY, RIG.brighter(), 0, barY + barH, RIG));
        g2.fill(bar);
        g2.setStroke(new BasicStroke(Math.max(0.6f, d * 0.03f)));
        g2.setColor(GLASS_RIM);
        g2.draw(bar);

        // drei Kugeln: links ausgelenkt, zwei in Ruhe
        float r = d * 0.13f;
        float anchorY = barY + barH;
        float len = d * 0.42f;
        float midX = d * 0.5f;

        // Ruhelage-Kugeln (Mitte + rechts)
        drawPendulum(g2, midX,           anchorY, len, 0f,   r, TURQUOISE, d);
        drawPendulum(g2, midX + 2 * r,   anchorY, len, 0f,   r, WINE_RED,  d);
        // ausgelenkte Kugel links
        drawPendulum(g2, midX - 2 * r,   anchorY, len, -0.75f, r, TURQUOISE, d);

        g2.dispose();
        return img;
    }

    /** Malt Faden + Glaskugel für einen Pendelarm. */
    private void drawPendulum(Graphics2D g2, float px, float anchorY, float len,
                              float theta, float r, Color c, float d) {
        float bx = (float) (px + len * Math.sin(theta));
        float by = (float) (anchorY + len * Math.cos(theta));

        // Faden
        g2.setStroke(new BasicStroke(Math.max(0.5f, d * 0.022f)));
        g2.setColor(new Color(160, 210, 245, 190));
        g2.draw(new Line2D.Float(px, anchorY, bx, by));

        // Kugel mit radialem Gradient
        Ellipse2D ball = new Ellipse2D.Float(bx - r, by - r, r * 2, r * 2);
        RadialGradientPaint body = new RadialGradientPaint(
            new Point2D.Float(bx, by), r,
            new Point2D.Float(bx - r * 0.32f, by - r * 0.36f),
            new float[]{ 0f, 0.45f, 1f },
            new Color[]{
                lighten(c, 0.7f),
                c,
                darken(c, 0.6f)
            },
            MultipleGradientPaint.CycleMethod.NO_CYCLE);
        g2.setPaint(body);
        g2.fill(ball);

        // Rim
        g2.setStroke(new BasicStroke(Math.max(0.5f, d * 0.028f)));
        g2.setColor(GLASS_RIM);
        g2.draw(ball);

        // Glanzpunkt
        float hr = r * 0.32f;
        g2.setColor(new Color(255, 255, 255, 200));
        g2.fill(new Ellipse2D.Float(bx - r * 0.42f - hr / 2, by - r * 0.42f - hr / 2, hr, hr));
    }

    private static Color lighten(Color c, float t) {
        return new Color(
            (int) (c.getRed()   + (255 - c.getRed())   * t),
            (int) (c.getGreen() + (255 - c.getGreen()) * t),
            (int) (c.getBlue()  + (255 - c.getBlue())  * t));
    }

    private static Color darken(Color c, float t) {
        return new Color(
            (int) (c.getRed()   * (1 - t)),
            (int) (c.getGreen() * (1 - t)),
            (int) (c.getBlue()  * (1 - t)));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor preset = new PropertyDescriptor("preset", FNewtonCradle.class);
            preset.setDisplayName("Farbschema");
            preset.setShortDescription("Komplette Kugel-, Faden- und Gestellpalette");

            PropertyDescriptor ballCount = new PropertyDescriptor("ballCountProperty", FNewtonCradle.class);
            ballCount.setDisplayName("Kugel-Anzahl");
            ballCount.setShortDescription("Anzahl der Pendelkugeln (2-12)");

            PropertyDescriptor gravity = new PropertyDescriptor("gravity", FNewtonCradle.class);
            gravity.setDisplayName("Erdbeschleunigung");
            gravity.setShortDescription("Bestimmt die Schwingungsdauer (px/s²)");

            PropertyDescriptor damping = new PropertyDescriptor("damping", FNewtonCradle.class);
            damping.setDisplayName("Dämpfung");
            damping.setShortDescription("Luftreibung je Teilschritt — 1.0 = verlustfrei");

            PropertyDescriptor restitution = new PropertyDescriptor("restitution", FNewtonCradle.class);
            restitution.setDisplayName("Stoßzahl");
            restitution.setShortDescription("1.0 = ideal elastisch (Energieerhaltung)");

            PropertyDescriptor ballShine = new PropertyDescriptor("ballShine", FNewtonCradle.class);
            ballShine.setDisplayName("Glanzstärke");

            PropertyDescriptor rigVisible = new PropertyDescriptor("rigVisible", FNewtonCradle.class);
            rigVisible.setDisplayName("Gestell sichtbar");

            PropertyDescriptor shadows = new PropertyDescriptor("shadowsVisible", FNewtonCradle.class);
            shadows.setDisplayName("Schatten");

            PropertyDescriptor impact = new PropertyDescriptor("impactEffects", FNewtonCradle.class);
            impact.setDisplayName("Aufprall-Effekte");
            impact.setShortDescription("Glow-Blitz und Ripple bei Kollisionen");

            PropertyDescriptor energy = new PropertyDescriptor("energyMeterVisible", FNewtonCradle.class);
            energy.setDisplayName("Energie-Anzeige");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FNewtonCradle.class);
            animated.setDisplayName("Animiert");

            return new PropertyDescriptor[] {
                preset, ballCount, gravity, damping, restitution,
                ballShine, rigVisible, shadows, impact, energy, animated
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
