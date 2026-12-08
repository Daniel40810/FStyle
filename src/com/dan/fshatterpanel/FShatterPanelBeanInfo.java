package com.dan.fshatterpanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer {@link FShatterPanel}. Das Palette-Icon wird programmatisch
 * gemalt (kein externes Bild): eine Glasflaeche, die in fuenf Voronoi-artige
 * Scherben zerfaellt, mit Weinrot&rarr;Tuerkis-Kanten und einem versetzten
 * Splitter, der bereits wegfliegt.
 *
 * @author com.dan
 */
public class FShatterPanelBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FShatterPanel.class);
        bd.setDisplayName("FShatterPanel");
        bd.setShortDescription("Panel, das beim Umschalten in Glasscherben zerspringt "
                + "(Voronoi-Zerlegung, Gravitation und Rotation) und umgekehrt mit "
                + "Sprungfeder wieder zusammenheilt.");
        return bd;
    }

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float s = size;
            float stroke = Math.max(0.9f, size / 20f);
            GradientPaint edge = new GradientPaint(
                    0, 0, new Color(0x00, 0xB5, 0xAD),
                    s, s, new Color(0x8B, 0x00, 0x24));

            // Vier Scherben, die zusammen die Flaeche fuellen (mit Bruchfugen).
            Path2D.Float a = poly(new float[] { 0.06f, 0.52f, 0.40f, 0.06f },
                                  new float[] { 0.10f, 0.10f, 0.50f, 0.62f }, s);
            Path2D.Float b = poly(new float[] { 0.56f, 0.92f, 0.92f, 0.62f, 0.44f },
                                  new float[] { 0.10f, 0.10f, 0.46f, 0.58f, 0.50f }, s);
            Path2D.Float c = poly(new float[] { 0.06f, 0.40f, 0.46f, 0.28f, 0.06f },
                                  new float[] { 0.68f, 0.56f, 0.74f, 0.90f, 0.90f }, s);
            Path2D.Float d = poly(new float[] { 0.52f, 0.90f, 0.90f, 0.34f },
                                  new float[] { 0.78f, 0.52f, 0.90f, 0.90f }, s);

            Path2D.Float[] shards = { a, b, c, d };
            int[] fills = { 54, 40, 46, 34 };
            for (int i = 0; i < shards.length; i++) {
                g2.setColor(new Color(180, 220, 255, fills[i]));
                g2.fill(shards[i]);
                g2.setPaint(edge);
                g2.setStroke(new BasicStroke(stroke));
                g2.draw(shards[i]);
            }

            // Ein Splitter, der bereits wegfliegt: verschoben, gedreht, blasser.
            Graphics2D fg = (Graphics2D) g2.create();
            try {
                fg.translate(s * 0.74f, s * 0.20f);
                fg.rotate(0.55);
                fg.translate(-s * 0.74f, -s * 0.20f);
                Path2D.Float fly = poly(new float[] { 0.62f, 0.86f, 0.80f },
                                        new float[] { 0.02f, 0.06f, 0.26f }, s);
                fg.setColor(new Color(180, 220, 255, 70));
                fg.fill(fly);
                fg.setPaint(edge);
                fg.setStroke(new BasicStroke(stroke));
                fg.draw(fly);
            } finally {
                fg.dispose();
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    /** Baut ein Polygon aus relativen Koordinaten (0..1). */
    private static Path2D.Float poly(float[] xs, float[] ys, float size) {
        Path2D.Float p = new Path2D.Float(Path2D.WIND_NON_ZERO, xs.length + 1);
        p.moveTo(xs[0] * size, ys[0] * size);
        for (int i = 1; i < xs.length; i++) {
            p.lineTo(xs[i] * size, ys[i] * size);
        }
        p.closePath();
        return p;
    }
}
