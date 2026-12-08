package com.dan.fkompass;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

import com.dan.ficons.FIconPaint;

/**
 * NetBeans-Palette-BeanInfo für {@link FKompass}: gemalte 16x16/32x32-Icons,
 * keine externen Bild-Assets.
 */
public class FKompassBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int dim = (iconKind == BeanInfo.ICON_COLOR_32x32 || iconKind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            FIconPaint.hints(g2);
            paintIcon(g2, dim);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paintIcon(Graphics2D g2, int dim) {
        float pad = dim * 0.09f;
        float d = dim - 2 * pad;

        Shape ring = new Ellipse2D.Float(pad, pad, d, d);
        g2.setPaint(FIconPaint.liquid(pad, pad, d, d));
        g2.fill(ring);
        FIconPaint.rim(g2, ring, Math.max(1f, dim * 0.06f));

        float cx = dim / 2f;
        float cy = dim / 2f;
        float len = d * 0.36f;

        Path2D.Float north = new Path2D.Float();
        north.moveTo(cx, cy - len);
        north.lineTo(cx + dim * 0.09f, cy);
        north.lineTo(cx - dim * 0.09f, cy);
        north.closePath();
        g2.setColor(FIconPaint.WINE_RED);
        g2.fill(north);

        Path2D.Float south = new Path2D.Float();
        south.moveTo(cx, cy + len * 0.7f);
        south.lineTo(cx + dim * 0.07f, cy);
        south.lineTo(cx - dim * 0.07f, cy);
        south.closePath();
        g2.setColor(FIconPaint.INK);
        g2.fill(south);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = new PropertyDescriptor("model", FKompass.class);
            model.setDisplayName("Model");
            model.setShortDescription("Datenquelle: Heading, Kamerarotation, Position");

            PropertyDescriptor northUp = new PropertyDescriptor("northUp", FKompass.class);
            northUp.setDisplayName("Norden oben");
            northUp.setShortDescription("true = Rose fix / Nadel dreht, false = Rose dreht mit Kamera / Nadel fix oben");

            PropertyDescriptor showRose = new PropertyDescriptor("showRose", FKompass.class);
            showRose.setDisplayName("Rose anzeigen");

            PropertyDescriptor showCoordinates = new PropertyDescriptor("showCoordinates", FKompass.class);
            showCoordinates.setDisplayName("Koordinaten anzeigen");

            PropertyDescriptor coordinateFormat = new PropertyDescriptor("coordinateFormat", FKompass.class);
            coordinateFormat.setDisplayName("Koordinatenformat");

            PropertyDescriptor roseDetail = new PropertyDescriptor("roseDetail", FKompass.class);
            roseDetail.setDisplayName("Rosen-Detailgrad");

            PropertyDescriptor diameter = new PropertyDescriptor("diameter", FKompass.class);
            diameter.setDisplayName("Durchmesser");

            PropertyDescriptor needleNorthColor = new PropertyDescriptor("needleNorthColor", FKompass.class);
            needleNorthColor.setDisplayName("Nadelfarbe Nord");

            PropertyDescriptor needleSouthColor = new PropertyDescriptor("needleSouthColor", FKompass.class);
            needleSouthColor.setDisplayName("Nadelfarbe Süd");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FKompass.class);
            animated.setDisplayName("Animiert");

            return new PropertyDescriptor[] {
                    model, northUp, showRose, showCoordinates,
                    coordinateFormat, roseDetail, diameter,
                    needleNorthColor, needleSouthColor, animated
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
