package com.dan.f3deditor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Gemaltes Palette-Icon fuer {@link FPointInputPanel} (Fadenkreuz-Symbol,
 * Tuerkis-Wein-Gradient). Keine externen Bild-Assets.
 */
public class FPointInputPanelBeanInfo extends SimpleBeanInfo {

    private static final Class<FPointInputPanel> BEAN = FPointInputPanel.class;

    @Override
    public Image getIcon(int kind) {
        switch (kind) {
            case ICON_COLOR_16x16:
            case ICON_MONO_16x16:
                return paint(16);
            case ICON_COLOR_32x32:
            case ICON_MONO_32x32:
                return paint(32);
            default:
                return null;
        }
    }

    private Image paint(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color teal = new Color(0, 181, 173);
            Color wine = new Color(139, 0, 36);

            float cx = s * 0.5f;
            float cy = s * 0.5f;
            float r = s * 0.32f;

            g.setPaint(new GradientPaint(cx - r, cy - r, teal, cx + r, cy + r, wine));
            g.setStroke(new BasicStroke(Math.max(1.2f, s / 12f)));
            g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));

            float cross = r * 0.6f;
            g.draw(new Line2D.Float(cx - cross, cy, cx + cross, cy));
            g.draw(new Line2D.Float(cx, cy - cross, cx, cy + cross));

            float dot = Math.max(1f, s / 14f);
            g.setColor(teal);
            g.fill(new Ellipse2D.Float(cx - dot, cy - dot, dot * 2, dot * 2));
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = pd("model", "Datenmodell (Vertices) - i.d.R. programmatisch an denselben F3DEditor gebunden");
            model.setHidden(true);
            return new PropertyDescriptor[]{model};
        } catch (IntrospectionException ex) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, BEAN);
        d.setShortDescription(desc);
        return d;
    }
}
