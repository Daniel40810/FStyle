package com.dan.fwizard;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Palette-Icon für {@link FWizard}: drei Punkte, verbunden durch eine
 * Fortschrittslinie (erste zwei erledigt, dritter offen). Programmatisch
 * gemalt im Türkis→Weinrot-Verlauf der ReagenzglasBar-Identität.
 */
public class FWizardBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            paint(g2, dim);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paint(Graphics2D g2, int dim) {
        float d = dim;
        Color primary = new Color(0x00, 0xB5, 0xAD);
        Color muted = new Color(0xEA, 0xFB, 0xFF, 110);

        float y = d * 0.42f;
        float r = d * 0.1f;
        float margin = d * 0.16f;
        float[] cx = {margin, d / 2f, d - margin};

        g2.setStroke(new BasicStroke(Math.max(1f, d * 0.07f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(muted);
        g2.drawLine(Math.round(cx[0]), Math.round(y), Math.round(cx[2]), Math.round(y));
        g2.setColor(primary);
        g2.drawLine(Math.round(cx[0]), Math.round(y), Math.round(cx[1]), Math.round(y));

        for (int i = 0; i < 3; i++) {
            boolean done = i < 2;
            if (done) {
                g2.setColor(primary);
                g2.fillOval(Math.round(cx[i] - r), Math.round(y - r), Math.round(2 * r), Math.round(2 * r));
            } else {
                g2.setColor(new Color(0x12, 0x14, 0x1E));
                g2.fillOval(Math.round(cx[i] - r), Math.round(y - r), Math.round(2 * r), Math.round(2 * r));
                g2.setColor(muted);
                g2.setStroke(new BasicStroke(Math.max(1f, d * 0.04f)));
                g2.drawOval(Math.round(cx[i] - r), Math.round(y - r), Math.round(2 * r), Math.round(2 * r));
            }
        }
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = new PropertyDescriptor("model", FWizard.class);
            model.setDisplayName("Model");
            model.setShortDescription("Schritt-Sequenz und Navigationszustand");

            PropertyDescriptor indicatorStyle = new PropertyDescriptor("indicatorStyle", FWizard.class);
            indicatorStyle.setDisplayName("Indikator-Stil");
            indicatorStyle.setShortDescription("DOTS oder NUMBERED");

            PropertyDescriptor showTitles = new PropertyDescriptor("showStepTitles", FWizard.class);
            showTitles.setDisplayName("Schritt-Titel anzeigen");
            showTitles.setShortDescription("Titel unter jedem Indikator-Punkt");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FWizard.class);
            animated.setDisplayName("Animiert");
            animated.setShortDescription("Slide-Transition und Fortschrittsbalken animiert vs. sofort");

            return new PropertyDescriptor[]{model, indicatorStyle, showTitles, animated};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
