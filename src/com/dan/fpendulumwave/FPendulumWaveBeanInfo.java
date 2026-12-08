package com.dan.fpendulumwave;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * BeanInfo für {@link FPendulumWave} — gemaltes Palette-Icon + Property-Descriptors.
 * <p>
 * Das Icon zeigt einen Aufhängebalken und mehrere Pendel unterschiedlicher
 * Länge, deren Kugeln auf einer Sinus-Kurve liegen (die charakteristische
 * „Schlangen"-Phase der Welle). Komplett programmatisch, kein PNG-Asset.
 *
 * @author com.dan
 */
public class FPendulumWaveBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED  = new Color(0x8B, 0x00, 0x24);
    private static final Color GLASS_RIM = new Color(140, 200, 255, 150);
    private static final Color RIG       = new Color(0x24, 0x2E, 0x3C);
    private static final Color STRING    = new Color(160, 210, 245, 180);

    @Override
    public Image getIcon(int kind) {
        int sz = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float d = sz;
        float barY = d * 0.14f;
        float barH = Math.max(1.5f, d * 0.08f);
        float left = d * 0.08f, right = d * 0.92f;

        // Aufhängebalken
        RoundRectangle2D bar = new RoundRectangle2D.Float(
                left, barY, right - left, barH, barH * 0.5f, barH * 0.5f);
        g2.setPaint(new GradientPaint(0, barY, RIG.brighter(), 0, barY + barH, RIG));
        g2.fill(bar);
        g2.setStroke(new BasicStroke(Math.max(0.5f, d * 0.025f)));
        g2.setColor(GLASS_RIM);
        g2.draw(bar);

        // Pendel: Kugeln liegen auf einer Sinus-Welle (Schlangen-Phase)
        int count = sz == 16 ? 5 : 7;
        float pivotY = barY + barH;
        float usable = d * 0.62f;                 // vertikaler Spielraum
        float ballR = Math.max(1.2f, d * (sz == 16 ? 0.075f : 0.065f));

        for (int i = 0; i < count; i++) {
            float fx = count > 1 ? i / (float) (count - 1) : 0.5f;
            float px = left + barH * 0.5f + fx * (right - left - barH);
            // Sinus-Auslenkung -> Länge variiert wie in der Schlangen-Phase
            float len = pivotY + d * 0.14f + (0.5f + 0.5f * (float) Math.sin(fx * Math.PI * 2)) * usable * 0.5f;
            float bx = px;
            float by = len;

            // Faden
            g2.setStroke(new BasicStroke(Math.max(0.4f, d * 0.018f)));
            g2.setColor(STRING);
            g2.draw(new Line2D.Float(px, pivotY, bx, by));

            // Kugel mit Türkis→Weinrot-Verlauf über die Reihe
            Color c = blend(TURQUOISE, WINE_RED, fx);
            Ellipse2D ball = new Ellipse2D.Float(bx - ballR, by - ballR, ballR * 2, ballR * 2);
            RadialGradientPaint body = new RadialGradientPaint(
                new Point2D.Float(bx, by), ballR,
                new Point2D.Float(bx - ballR * 0.34f, by - ballR * 0.38f),
                new float[]{ 0f, 0.5f, 1f },
                new Color[]{ lighten(c, 0.7f), c, darken(c, 0.6f) },
                MultipleGradientPaint.CycleMethod.NO_CYCLE);
            g2.setPaint(body);
            g2.fill(ball);
            g2.setStroke(new BasicStroke(Math.max(0.4f, d * 0.022f)));
            g2.setColor(GLASS_RIM);
            g2.draw(ball);

            // Glanzpunkt
            float hr = ballR * 0.34f;
            g2.setColor(new Color(255, 255, 255, 200));
            g2.fill(new Ellipse2D.Float(bx - ballR * 0.42f - hr / 2,
                    by - ballR * 0.42f - hr / 2, hr, hr));
        }

        g2.dispose();
        return img;
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
            Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
            Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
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
            PropertyDescriptor preset = new PropertyDescriptor("preset", FPendulumWave.class);
            preset.setDisplayName("Farbschema");
            preset.setShortDescription("Komplette Kugel-, Faden- und Gestellpalette");

            PropertyDescriptor count = new PropertyDescriptor("pendulumCount", FPendulumWave.class);
            count.setDisplayName("Pendel-Anzahl");
            count.setShortDescription("Anzahl der Pendel (2-40)");

            PropertyDescriptor cycle = new PropertyDescriptor("cycleSeconds", FPendulumWave.class);
            cycle.setDisplayName("Zykluszeit (s)");
            cycle.setShortDescription("Nach dieser Zeit sind alle Pendel wieder synchron");

            PropertyDescriptor base = new PropertyDescriptor("baseOscillations", FPendulumWave.class);
            base.setDisplayName("Grundschwingungen");
            base.setShortDescription("Schwingungen des langsamsten Pendels je Zyklus");

            PropertyDescriptor amp = new PropertyDescriptor("amplitudeDeg", FPendulumWave.class);
            amp.setDisplayName("Auslenkung (°)");

            PropertyDescriptor timeScale = new PropertyDescriptor("timeScale", FPendulumWave.class);
            timeScale.setDisplayName("Zeitraffer");
            timeScale.setShortDescription("1.0 = Echtzeit, >1 schneller");

            PropertyDescriptor shine = new PropertyDescriptor("ballShine", FPendulumWave.class);
            shine.setDisplayName("Glanzstärke");

            PropertyDescriptor strings = new PropertyDescriptor("stringsVisible", FPendulumWave.class);
            strings.setDisplayName("Fäden sichtbar");

            PropertyDescriptor glow = new PropertyDescriptor("glowTrails", FPendulumWave.class);
            glow.setDisplayName("Puls-Glow");
            glow.setShortDescription("Leuchten beim Durchschwingen durch die Ruhelage");

            PropertyDescriptor phase = new PropertyDescriptor("phaseLabelVisible", FPendulumWave.class);
            phase.setDisplayName("Zyklus-Anzeige");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FPendulumWave.class);
            animated.setDisplayName("Animiert");

            return new PropertyDescriptor[] {
                preset, count, cycle, base, amp, timeScale,
                shine, strings, glow, phase, animated
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
