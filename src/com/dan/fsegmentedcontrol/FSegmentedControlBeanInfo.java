package com.dan.fsegmentedcontrol;

import com.dan.ficons.FIconPaint;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten fuer {@link FSegmentedControl}: gemaltes
 * 16x16/32x32 Icon (Drei-Segment-Kapsel mit aktivem mittlerem Pill) und
 * benannte Property-Descriptoren fuer die wichtigsten Bean-Properties.
 */
public class FSegmentedControlBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        if (kind != BeanInfo.ICON_COLOR_16x16 && kind != BeanInfo.ICON_COLOR_32x32
                && kind != BeanInfo.ICON_MONO_16x16 && kind != BeanInfo.ICON_MONO_32x32) {
            return null;
        }
        int dim = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;

        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();

        FIconPaint.hints(g2);

        float padY = dim * 0.28f;
        float w = dim - dim * 0.12f;
        float x0 = (dim - w) / 2f;
        float h = dim - 2 * padY;
        float arc = h;

        Shape capsule = new RoundRectangle2D.Float(x0, padY, w, h, arc, arc);
        g2.setColor(FIconPaint.alpha(FIconPaint.GLASS_BODY, 255));
        g2.fill(capsule);
        FIconPaint.rim(g2, capsule, Math.max(1f, dim * 0.04f));

        // Aktives Pill in der Mitte (3 Segmente angedeutet)
        float segW = w / 3f;
        float pillPad = Math.max(0.6f, dim * 0.03f);
        Shape pill = new RoundRectangle2D.Float(
                x0 + segW + pillPad, padY + pillPad, segW - 2 * pillPad, h - 2 * pillPad,
                Math.max(1f, arc - 2), Math.max(1f, arc - 2));
        g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, 220));
        g2.fill(pill);
        FIconPaint.rim(g2, pill, Math.max(0.8f, dim * 0.025f));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor selectedIndex = new PropertyDescriptor("selectedIndex", FSegmentedControl.class);
            selectedIndex.setDisplayName("Ausgewaehlter Index");

            PropertyDescriptor items = new PropertyDescriptor("items", FSegmentedControl.class);
            items.setDisplayName("Segmente");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FSegmentedControl.class);
            animated.setDisplayName("Animiert");

            PropertyDescriptor selectedColor = new PropertyDescriptor("selectedColor", FSegmentedControl.class);
            selectedColor.setDisplayName("Farbe aktives Segment");

            PropertyDescriptor unselectedColor = new PropertyDescriptor("unselectedColor", FSegmentedControl.class);
            unselectedColor.setDisplayName("Textfarbe inaktiv");

            PropertyDescriptor glowColor = new PropertyDescriptor("glowColor", FSegmentedControl.class);
            glowColor.setDisplayName("Glow-Farbe");

            PropertyDescriptor borderRadius = new PropertyDescriptor("borderRadius", FSegmentedControl.class);
            borderRadius.setDisplayName("Eckenradius");

            PropertyDescriptor segmentHeight = new PropertyDescriptor("segmentHeight", FSegmentedControl.class);
            segmentHeight.setDisplayName("Segment-Hoehe");

            return new PropertyDescriptor[] {
                    selectedIndex, items, animated, selectedColor, unselectedColor, glowColor,
                    borderRadius, segmentHeight
            };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }
}
