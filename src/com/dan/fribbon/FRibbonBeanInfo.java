package com.dan.fribbon;

import com.dan.ficons.FIconPaint;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer die NetBeans-Palette. Malt ein kompaktes Symbol (drei Icon-Gruppen +
 * Trenner) im Tuerkis-Wein-Glas-Look, ganz ohne externe Bild-Assets.
 */
public class FRibbonBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        FIconPaint.hints(g2);

        float pad = dim * 0.08f;
        float w = dim - 2 * pad;
        float h = dim - 2 * pad;
        RoundRectangle2D.Float body = new RoundRectangle2D.Float(pad, pad, w, h, dim * 0.16f, dim * 0.16f);
        g2.setPaint(FIconPaint.liquid(pad, pad, w, h));
        g2.fill(body);
        FIconPaint.rim(g2, body, Math.max(1f, dim * 0.05f));

        // Drei kleine Quadrate = Icon-Gruppen, ein Strich dazwischen = Trenner
        float boxSize = dim * 0.18f;
        float y = dim * 0.42f;
        float[] xs = {dim * 0.20f, dim * 0.42f, dim * 0.68f};
        for (float x : xs) {
            RoundRectangle2D.Float box = new RoundRectangle2D.Float(x, y, boxSize, boxSize, boxSize * 0.3f, boxSize * 0.3f);
            g2.setColor(FIconPaint.INK);
            g2.fill(box);
        }
        float dividerX = dim * 0.58f;
        g2.setColor(FIconPaint.alpha(FIconPaint.INK, 140));
        g2.setStroke(new BasicStroke(Math.max(1f, dim * 0.04f)));
        g2.drawLine((int) dividerX, (int) (dim * 0.36f), (int) dividerX, (int) (dim * 0.70f));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = new PropertyDescriptor("model", FRibbon.class);
            model.setDisplayName("Model");
            model.setShortDescription("Datenmodell mit Gruppen und Actions");
            model.setExpert(true);

            PropertyDescriptor density = new PropertyDescriptor("density", FRibbon.class);
            density.setDisplayName("Dichte");
            density.setShortDescription("Icon-Groesse und Abstaende (COMPACT/NORMAL/COMFORTABLE)");

            PropertyDescriptor showGroupLabels = new PropertyDescriptor("showGroupLabels", FRibbon.class);
            showGroupLabels.setDisplayName("Gruppenbeschriftung");
            showGroupLabels.setShortDescription("Zeigt die Gruppennamen unter den Icons");

            PropertyDescriptor arc = new PropertyDescriptor("arc", FRibbon.class);
            arc.setDisplayName("Eckenradius");

            PropertyDescriptor actionStyler = new PropertyDescriptor("actionStyler", FRibbon.class);
            actionStyler.setDisplayName("Icon-Styler");
            actionStyler.setExpert(true);

            return new PropertyDescriptor[]{model, density, showGroupLabels, arc, actionStyler};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
