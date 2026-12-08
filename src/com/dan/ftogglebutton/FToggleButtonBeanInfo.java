package com.dan.ftogglebutton;

import com.dan.ficons.FIconPaint;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten fuer {@link FToggleButton}: gemaltes
 * 16x16/32x32 Icon (Kapsel-Schalter in ON-Pose, Daumen rechts) und benannte
 * Property-Descriptoren fuer die wichtigsten Bean-Properties.
 */
public class FToggleButtonBeanInfo extends SimpleBeanInfo {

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
        float trackH = dim - 2 * padY;
        float trackW = dim - dim * 0.12f;
        float trackX = (dim - trackW) / 2f;
        float trackY = padY;
        float arc = trackH;

        Shape track = new RoundRectangle2D.Float(trackX, trackY, trackW, trackH, arc, arc);
        g2.setColor(FIconPaint.alpha(FIconPaint.TURQUOISE, 210));
        g2.fill(track);
        FIconPaint.rim(g2, track, Math.max(1f, dim * 0.04f));

        float thumbR = trackH / 2f - dim * 0.03f;
        float thumbX = trackX + trackW - thumbR - dim * 0.05f;
        float thumbY = trackY + trackH / 2f;
        Shape thumb = new Ellipse2D.Float(thumbX - thumbR, thumbY - thumbR, thumbR * 2, thumbR * 2);
        g2.setColor(FIconPaint.INK);
        g2.fill(thumb);
        FIconPaint.rim(g2, thumb, Math.max(0.8f, dim * 0.025f));

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor selected = new PropertyDescriptor("selected", FToggleButton.class);
            selected.setDisplayName("Ausgewaehlt");
            selected.setShortDescription("Kurzweg auf Zustand ON/OFF.");

            PropertyDescriptor state = new PropertyDescriptor("state", FToggleButton.class);
            state.setDisplayName("Zustand");

            PropertyDescriptor tristate = new PropertyDescriptor("tristate", FToggleButton.class);
            tristate.setDisplayName("Tristate erlaubt");
            tristate.setShortDescription("Erlaubt den dritten Zustand INDETERMINATE beim Umschalten.");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FToggleButton.class);
            animated.setDisplayName("Animiert");

            PropertyDescriptor onColor = new PropertyDescriptor("onColor", FToggleButton.class);
            onColor.setDisplayName("Farbe Ein");

            PropertyDescriptor offColor = new PropertyDescriptor("offColor", FToggleButton.class);
            offColor.setDisplayName("Farbe Aus");

            PropertyDescriptor glowColor = new PropertyDescriptor("glowColor", FToggleButton.class);
            glowColor.setDisplayName("Glow-Farbe");

            return new PropertyDescriptor[] {
                    selected, state, tristate, animated, onColor, offColor, glowColor
            };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }
}
