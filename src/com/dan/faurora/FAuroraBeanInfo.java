package com.dan.faurora;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * BeanInfo für {@link FAurora} — gemaltes Palette-Icon + Property-Descriptors.
 * Das Icon zeigt eine Miniatur-Aurora (Himmel, zwei Vorhänge, Sterne, Horizont)
 * — komplett programmatisch, kein PNG-Asset.
 *
 * @author com.dan
 */
public class FAuroraBeanInfo extends SimpleBeanInfo {

    private static final Color SKY_TOP   = new Color(0x12, 0x14, 0x1E);
    private static final Color SKY_HOR   = new Color(0x1A, 0x2A, 0x38);
    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED  = new Color(0x8B, 0x00, 0x24);
    private static final Color STAR      = new Color(0xEA, 0xFB, 0xFF);

    @Override
    public Image getIcon(int kind) {
        int sz = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float r = sz * 0.16f;   // Eckenradius

        // Himmel (abgerundetes Rechteck als Clip)
        RoundRectangle2D frame = new RoundRectangle2D.Float(0.5f, 0.5f, sz - 1, sz - 1, r, r);
        g2.setClip(frame);
        GradientPaint sky = new GradientPaint(0, 0, SKY_TOP, 0, sz * 0.9f, SKY_HOR);
        g2.setPaint(sky);
        g2.fillRect(0, 0, sz, sz);

        // ein paar Sterne
        g2.setColor(STAR);
        int[][] starPos = sz == 16
            ? new int[][]{ {3,3},{7,2},{11,4},{13,2},{5,5} }
            : new int[][]{ {5,5},{12,3},{20,6},{26,4},{9,8},{23,10},{16,3} };
        for (int[] p : starPos) {
            float s = sz == 16 ? 0.9f : 1.4f;
            g2.fill(new Ellipse2D.Float(p[0], p[1], s, s));
        }

        // Vorhang 1 (Türkis) — geschwungenes Band
        drawMiniCurtain(g2, sz, 0.30f, TURQUOISE, 0f);
        // Vorhang 2 (Weinrot) — versetzt
        drawMiniCurtain(g2, sz, 0.62f, WINE_RED, 0.6f);

        // Horizontschimmer unten
        GradientPaint glow = new GradientPaint(
            0, sz * 0.7f, new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 0),
            0, sz,        new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 90));
        g2.setPaint(glow);
        g2.fillRect(0, (int) (sz * 0.7f), sz, sz);

        g2.setClip(null);

        // Glasrand
        g2.setStroke(new BasicStroke(Math.max(1f, sz * 0.05f)));
        g2.setColor(new Color(140, 200, 255, 150));
        g2.draw(frame);

        g2.dispose();
        return img;
    }

    /** Malt ein einzelnes geschwungenes Mini-Vorhangband. */
    private void drawMiniCurtain(Graphics2D g2, int sz, float centerXFrac, Color c, float phase) {
        float cx = sz * centerXFrac;
        float w = sz * 0.22f;
        float top = sz * 0.18f;
        float h = sz * 0.55f;

        Path2D path = new Path2D.Float();
        int steps = 10;
        // linke Kante
        for (int i = 0; i <= steps; i++) {
            float v = (float) i / steps;
            float y = top + v * h;
            float sway = (float) Math.sin(v * 3 + phase) * sz * 0.06f;
            float x = cx + sway - w / 2;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        // rechte Kante zurück
        for (int i = steps; i >= 0; i--) {
            float v = (float) i / steps;
            float y = top + v * h;
            float sway = (float) Math.sin(v * 3 + phase) * sz * 0.06f;
            float x = cx + sway + w / 2;
            path.lineTo(x, y);
        }
        path.closePath();

        LinearGradientPaint lgp = new LinearGradientPaint(
            new Point2D.Float(0, top), new Point2D.Float(0, top + h),
            new float[]{ 0f, 0.4f, 1f },
            new Color[]{
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 180),
                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)
            });
        g2.setPaint(lgp);
        g2.fill(path);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor preset = new PropertyDescriptor("preset", FAurora.class);
            preset.setDisplayName("Farbschema");
            preset.setShortDescription("Komplette Himmels- und Vorhang-Palette");

            PropertyDescriptor bandCount = new PropertyDescriptor("bandCount", FAurora.class);
            bandCount.setDisplayName("Vorhang-Anzahl");
            bandCount.setShortDescription("Anzahl der Lichtvorhänge (1-8)");

            PropertyDescriptor starCount = new PropertyDescriptor("starCount", FAurora.class);
            starCount.setDisplayName("Sterne");
            starCount.setShortDescription("Anzahl Hintergrundsterne (0-400)");

            PropertyDescriptor intensity = new PropertyDescriptor("intensity", FAurora.class);
            intensity.setDisplayName("Leuchtkraft");

            PropertyDescriptor weaveSpeed = new PropertyDescriptor("weaveSpeed", FAurora.class);
            weaveSpeed.setDisplayName("Wehgeschwindigkeit");

            PropertyDescriptor windResponse = new PropertyDescriptor("windResponse", FAurora.class);
            windResponse.setDisplayName("Wind-Reaktion");
            windResponse.setShortDescription("Stärke der Reaktion auf Mausbewegung");

            PropertyDescriptor reflection = new PropertyDescriptor("reflectionEnabled", FAurora.class);
            reflection.setDisplayName("Spiegelung");

            PropertyDescriptor shooting = new PropertyDescriptor("shootingStars", FAurora.class);
            shooting.setDisplayName("Sternschnuppen");

            PropertyDescriptor horizonGlow = new PropertyDescriptor("horizonGlow", FAurora.class);
            horizonGlow.setDisplayName("Horizontschimmer");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FAurora.class);
            animated.setDisplayName("Animiert");

            return new PropertyDescriptor[] {
                preset, bandCount, starCount, intensity, weaveSpeed,
                windResponse, reflection, shooting, horizonGlow, animated
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
