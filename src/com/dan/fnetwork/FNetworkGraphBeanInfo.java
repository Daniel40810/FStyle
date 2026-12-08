package com.dan.fnetwork;

import com.dan.ficons.FIconPaint;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-BeanInfo fuer {@link FNetworkGraph}.
 *
 * <p>Malt das Icon programmatisch (kein PNG-Asset): drei Knoten, durch Linien
 * verbunden, Tuerkis-&rarr;Weinrot-Fuellung, Glasrand &mdash; passend zum
 * ReagenzglasBar-Look.</p>
 */
public class FNetworkGraphBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == ICON_COLOR_32x32 || kind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);
            paintGlyph(g2, dim);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paintGlyph(Graphics2D g2, int dim) {
        float d = dim;
        // Drei Knotenpositionen: oben-links, oben-rechts, unten-mitte.
        float x1 = d * 0.22f, y1 = d * 0.28f;
        float x2 = d * 0.78f, y2 = d * 0.30f;
        float x3 = d * 0.50f, y3 = d * 0.78f;
        float r = d * 0.14f;

        // Kanten zuerst (unter den Knoten)
        g2.setPaint(FIconPaint.liquidDiagonal(0, 0, d, d));
        g2.setStroke(new java.awt.BasicStroke(Math.max(1f, d * 0.05f)));
        g2.draw(new Line2D.Float(x1, y1, x2, y2));
        g2.draw(new Line2D.Float(x1, y1, x3, y3));
        g2.draw(new Line2D.Float(x2, y2, x3, y3));

        // Knoten
        paintNode(g2, x1, y1, r, FIconPaint.TURQUOISE);
        paintNode(g2, x2, y2, r * 0.85f, FIconPaint.TURQUOISE);
        paintNode(g2, x3, y3, r * 1.1f, FIconPaint.WINE_RED);
    }

    private void paintNode(Graphics2D g2, float cx, float cy, float r, Color fill) {
        Ellipse2D circle = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setPaint(fill);
        g2.fill(circle);
        FIconPaint.rim(g2, circle, Math.max(1f, r * 0.18f));
    }
}
