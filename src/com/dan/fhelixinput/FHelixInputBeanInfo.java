package com.dan.fhelixinput;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

public class FHelixInputBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FHelixInput.class);
        bd.setDisplayName("FHelixInput");
        bd.setShortDescription("DNA-Doppelhelix-Eingabeformular im F-Style");
        return bd;
    }

    @Override
    public Image getIcon(int kind) {
        int size = (kind == ICON_COLOR_16x16 || kind == ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float s = size;
        Color turquoise = new Color(0x00, 0xB5, 0xAD);
        Color wine = new Color(0x8B, 0x00, 0x24);
        Color green = new Color(0x00, 0xCC, 0x66);

        // Hintergrund
        g2.setColor(new Color(0x12, 0x14, 0x1E));
        g2.fillRoundRect(0, 0, size, size, (int) (s * 0.25), (int) (s * 0.25));

        float cx = s * 0.5f;
        float radius = s * 0.28f;

        // Helix-Stränge + Brücken (5 Stufen)
        int steps = 5;
        float yStep = s / (steps + 1);

        for (int i = 0; i < steps; i++) {
            float y = yStep * (i + 1);
            double angle = i * Math.PI * 0.4;
            float lx = cx + (float) Math.cos(angle) * radius;
            float rx = cx - (float) Math.cos(angle) * radius;

            // Brücke
            boolean completed = (i < 3);
            Color bondC = completed ? new Color(green.getRed(), green.getGreen(),
                    green.getBlue(), 160) : new Color(wine.getRed(), wine.getGreen(),
                    wine.getBlue(), 80);
            g2.setColor(bondC);
            g2.setStroke(new BasicStroke(Math.max(0.8f, s * 0.03f)));
            g2.draw(new Line2D.Float(lx, y, rx, y));

            // Knoten
            float nr = s * 0.06f;
            g2.setColor(turquoise);
            g2.fill(new Ellipse2D.Float(lx - nr, y - nr, nr * 2, nr * 2));
            g2.setColor(wine);
            g2.fill(new Ellipse2D.Float(rx - nr, y - nr, nr * 2, nr * 2));
        }

        // Strang-Linien
        g2.setStroke(new BasicStroke(Math.max(0.6f, s * 0.025f)));
        for (int i = 0; i < steps - 1; i++) {
            float y1 = yStep * (i + 1), y2 = yStep * (i + 2);
            double a1 = i * Math.PI * 0.4, a2 = (i + 1) * Math.PI * 0.4;
            g2.setColor(new Color(turquoise.getRed(), turquoise.getGreen(),
                    turquoise.getBlue(), 100));
            g2.draw(new Line2D.Float(cx + (float) Math.cos(a1) * radius, y1,
                    cx + (float) Math.cos(a2) * radius, y2));
            g2.setColor(new Color(wine.getRed(), wine.getGreen(), wine.getBlue(), 100));
            g2.draw(new Line2D.Float(cx - (float) Math.cos(a1) * radius, y1,
                    cx - (float) Math.cos(a2) * radius, y2));
        }

        g2.dispose();
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor sa = new PropertyDescriptor("strandColorA", FHelixInput.class);
            sa.setDisplayName("Strang A (Türkis)");
            PropertyDescriptor sb = new PropertyDescriptor("strandColorB", FHelixInput.class);
            sb.setDisplayName("Strang B (Weinrot)");
            PropertyDescriptor bc = new PropertyDescriptor("bondCompleted", FHelixInput.class);
            bc.setDisplayName("Bond-Farbe (fertig)");
            PropertyDescriptor hr = new PropertyDescriptor("helixRadius", FHelixInput.class);
            hr.setDisplayName("Helix-Radius");
            PropertyDescriptor vs = new PropertyDescriptor("verticalSpacing", FHelixInput.class);
            vs.setDisplayName("Vertikaler Abstand");
            vs.setExpert(true);
            PropertyDescriptor tw = new PropertyDescriptor("twistPerField", FHelixInput.class);
            tw.setDisplayName("Twist pro Feld (rad)");
            tw.setExpert(true);
            PropertyDescriptor ar = new PropertyDescriptor("autoRotateSpeed", FHelixInput.class);
            ar.setDisplayName("Auto-Rotation");
            ar.setExpert(true);
            return new PropertyDescriptor[]{sa, sb, bc, hr, vs, tw, ar};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
