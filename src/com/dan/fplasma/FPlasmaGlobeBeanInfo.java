package com.dan.fplasma;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * BeanInfo für {@link FPlasmaGlobe} — gemaltes Palette-Icon + Property-Descriptors.
 * Kein PNG-Asset, alles programmatisch im F-Style-Look.
 *
 * @author com.dan
 */
public class FPlasmaGlobeBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED  = new Color(0x8B, 0x00, 0x24);
    private static final Color GLASS_RIM = new Color(140, 200, 255, 150);

    @Override
    public Image getIcon(int kind) {
        int sz = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float pad = sz * 0.1f;
        float d = sz - 2 * pad;
        float cx = sz / 2f;
        float cy = sz / 2f;
        float r = d / 2f;

        // Glas-Hintergrund
        Ellipse2D globe = new Ellipse2D.Float(pad, pad, d, d);
        RadialGradientPaint bg = new RadialGradientPaint(
            cx, cy, r,
            new float[]{ 0f, 0.4f, 1.0f },
            new Color[]{
                new Color(0x1A, 0x2A, 0x3A),
                new Color(0x0C, 0x0E, 0x18),
                new Color(0x08, 0x0A, 0x12)
            }
        );
        g2.setPaint(bg);
        g2.fill(globe);

        // Kern-Glow
        float coreR = r * 0.15f;
        RadialGradientPaint core = new RadialGradientPaint(
            cx, cy, coreR * 3,
            new float[]{ 0f, 0.4f, 1.0f },
            new Color[]{
                new Color(255, 255, 255, 200),
                new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 80),
                new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 0)
            }
        );
        g2.setPaint(core);
        g2.fill(new Ellipse2D.Float(cx - coreR * 3, cy - coreR * 3, coreR * 6, coreR * 6));

        // Harter Kern
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Float(cx - coreR, cy - coreR, coreR * 2, coreR * 2));

        // Blitz-Andeutung (2-3 Striche)
        g2.setClip(globe);
        float sw = Math.max(0.8f, sz * 0.06f);
        g2.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(TURQUOISE.getRed(), TURQUOISE.getGreen(), TURQUOISE.getBlue(), 200));
        // Blitz 1 (oben rechts)
        Path2D b1 = new Path2D.Float();
        b1.moveTo(cx, cy);
        b1.lineTo(cx + r * 0.3f, cy - r * 0.4f);
        b1.lineTo(cx + r * 0.5f, cy - r * 0.7f);
        g2.draw(b1);
        // Blitz 2 (unten links)
        Path2D b2 = new Path2D.Float();
        b2.moveTo(cx, cy);
        b2.lineTo(cx - r * 0.35f, cy + r * 0.3f);
        b2.lineTo(cx - r * 0.6f, cy + r * 0.6f);
        g2.draw(b2);
        // Blitz 3 (links oben, Weinrot)
        g2.setColor(new Color(WINE_RED.getRed(), WINE_RED.getGreen(), WINE_RED.getBlue(), 150));
        Path2D b3 = new Path2D.Float();
        b3.moveTo(cx, cy);
        b3.lineTo(cx - r * 0.45f, cy - r * 0.25f);
        b3.lineTo(cx - r * 0.7f, cy - r * 0.4f);
        g2.draw(b3);

        g2.setClip(null);

        // Glasrand
        g2.setStroke(new BasicStroke(Math.max(1f, sz * 0.055f)));
        g2.setColor(GLASS_RIM);
        g2.draw(globe);

        // Glanz
        float shW = r * 0.4f;
        float shH = r * 0.25f;
        float shX = cx - r * 0.4f;
        float shY = cy - r * 0.5f;
        g2.setColor(new Color(255, 255, 255, 60));
        g2.fill(new Ellipse2D.Float(shX, shY, shW, shH));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor boltColorPrimary = new PropertyDescriptor("boltColorPrimary", FPlasmaGlobe.class);
            boltColorPrimary.setDisplayName("Blitz-Primärfarbe");
            boltColorPrimary.setShortDescription("Primärfarbe der Plasma-Blitze");

            PropertyDescriptor boltColorSecondary = new PropertyDescriptor("boltColorSecondary", FPlasmaGlobe.class);
            boltColorSecondary.setDisplayName("Blitz-Sekundärfarbe");

            PropertyDescriptor coreColor = new PropertyDescriptor("coreColor", FPlasmaGlobe.class);
            coreColor.setDisplayName("Kern-Farbe");

            PropertyDescriptor boltCount = new PropertyDescriptor("boltCount", FPlasmaGlobe.class);
            boltCount.setDisplayName("Blitz-Anzahl");
            boltCount.setShortDescription("Anzahl gleichzeitiger Plasma-Blitze (1-20)");

            PropertyDescriptor branchDepth = new PropertyDescriptor("branchDepth", FPlasmaGlobe.class);
            branchDepth.setDisplayName("Verzweigungs-Tiefe");
            branchDepth.setShortDescription("Rekursionstiefe der Blitz-Äste (0-5)");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FPlasmaGlobe.class);
            animated.setDisplayName("Animiert");

            PropertyDescriptor mouseAttract = new PropertyDescriptor("mouseAttract", FPlasmaGlobe.class);
            mouseAttract.setDisplayName("Maus-Anziehung");
            mouseAttract.setShortDescription("Blitze folgen dem Maus-Cursor");

            PropertyDescriptor glowIntensity = new PropertyDescriptor("glowIntensity", FPlasmaGlobe.class);
            glowIntensity.setDisplayName("Glow-Intensität");

            return new PropertyDescriptor[] {
                boltColorPrimary, boltColorSecondary, coreColor,
                boltCount, branchDepth, animated, mouseAttract, glowIntensity
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
