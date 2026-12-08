package com.dan.floadingspinner;

import com.dan.ficons.FIconPaint;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/** NetBeans-Palette-Metadaten fuer {@link FLoadingSpinner}: gemalte Icons + Property-Beschriftung. */
public class FLoadingSpinnerBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        return new BeanDescriptor(FLoadingSpinner.class);
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{
                    pd("variant", "Variante", "Animations-Motiv (Glasring, Punkte, Puls, Welle)"),
                    pd("diameter", "Durchmesser", "Groesse des Spinners in Pixel"),
                    pd("speed", "Geschwindigkeit", "Rotations-/Phasengeschwindigkeit pro Frame"),
                    pd("animating", "Animiert", "Ob die Animation laeuft"),
                    pd("glowEnabled", "Glow aktiv", "Aeussere Leucht-Aura anzeigen"),
                    pd("glowIntensity", "Glow-Intensitaet", "Deckkraft der Glow-Aura (0..1)")
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }

    private PropertyDescriptor pd(String name, String display, String desc) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, FLoadingSpinner.class);
        d.setDisplayName(display);
        d.setShortDescription(desc);
        return d;
    }

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == ICON_COLOR_16x16 || kind == ICON_MONO_16x16) ? 16 : 32;
        return paintIcon(dim);
    }

    private Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float cx = dim / 2f, cy = dim / 2f;
            float strokeW = Math.max(1.5f, dim * 0.14f);
            float r = dim / 2f - strokeW / 2f - 1f;

            g2.setStroke(new java.awt.BasicStroke(strokeW,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g2.setColor(FIconPaint.alpha(FIconPaint.GLASS_RIM, 90));
            g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));

            Arc2D.Float arc = new Arc2D.Float(cx - r, cy - r, r * 2, r * 2, 35f, 270f, Arc2D.OPEN);
            g2.setPaint(FIconPaint.liquid(cx - r, cy - r, r * 2, r * 2));
            g2.draw(arc);
        } finally {
            g2.dispose();
        }
        return img;
    }
}
