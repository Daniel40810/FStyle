package com.dan.fbubblechart;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * BeanInfo for {@link FGravityBubbleChart}.
 * Paints palette icons (16×16, 32×32) showing three clustered glass bubbles.
 */
public class FGravityBubbleChartBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paint(g2, dim);
        g2.dispose();
        return img;
    }

    private void paint(Graphics2D g2, int d) {
        // dark rounded background
        g2.setColor(new Color(0x12, 0x14, 0x1E));
        g2.fill(new RoundRectangle2D.Float(0, 0, d, d, d * 0.25f, d * 0.25f));

        // three bubbles: turquoise (big), wine (mid), amber (small)
        bubble(g2, d * 0.38f, d * 0.60f, d * 0.30f,
               new Color(0x00, 0xB5, 0xAD), new Color(0x00, 0x5A, 0x66));
        bubble(g2, d * 0.68f, d * 0.38f, d * 0.22f,
               new Color(0xC4, 0x1E, 0x4A), new Color(0x60, 0x00, 0x1A));
        bubble(g2, d * 0.72f, d * 0.72f, d * 0.15f,
               new Color(0xFF, 0xB0, 0x30), new Color(0x8B, 0x50, 0x00));
    }

    private void bubble(Graphics2D g2, float cx, float cy, float r, Color top, Color bottom) {
        Ellipse2D.Float body = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setPaint(new GradientPaint(cx, cy - r, top, cx, cy + r, bottom));
        g2.fill(body);
        // depth
        g2.setPaint(new RadialGradientPaint(
            new Point2D.Float(cx - r * 0.3f, cy - r * 0.35f), r * 1.3f,
            new float[]{0f, 0.6f, 1f},
            new Color[]{ new Color(255,255,255,70), new Color(255,255,255,0), new Color(0,0,0,80) }));
        g2.fill(body);
        // rim
        g2.setColor(new Color(180, 225, 255, 150));
        g2.setStroke(new BasicStroke(Math.max(0.8f, r * 0.08f)));
        g2.draw(body);
        // glint
        float gr = r * 0.22f;
        g2.setColor(new Color(255, 255, 255, 210));
        g2.fill(new Ellipse2D.Float(cx - r * 0.34f - gr, cy - r * 0.40f - gr, gr * 2, gr * 2));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor cluster = pd("clusterStrength", "Cluster-Stärke", "Anziehung gleicher Gruppen");
            PropertyDescriptor repuls  = pd("repulsion", "Abstoßung", "Kollisions-Abstoßung");
            PropertyDescriptor damp    = pd("damping", "Dämpfung", "Geschwindigkeitsabbau (0.7–0.995)");
            PropertyDescriptor jit     = pd("jitter", "Zittern", "Brownsche Bewegung");
            PropertyDescriptor mouseA  = pd("mouseAttraction", "Maus-Anziehung", "Gravitationsbrunnen bei Hover");
            PropertyDescriptor minR    = pd("minRadius", "Min-Radius", "Kleinste Blase (px)");
            PropertyDescriptor maxR    = pd("maxRadius", "Max-Radius", "Größte Blase (px)");
            PropertyDescriptor part    = pd("particlesPerBubble", "Partikel/Blase", "Innere Partikel je Blase");
            PropertyDescriptor labels  = pd("showLabels", "Labels zeigen", null);
            PropertyDescriptor particles = pd("showParticles", "Partikel zeigen", null);
            PropertyDescriptor clusterOn = pd("clusterAttraction", "Cluster aktiv", null);
            PropertyDescriptor anim    = pd("animated", "Animiert", null);
            return new PropertyDescriptor[]{
                cluster, repuls, damp, jit, mouseA, minR, maxR, part,
                labels, particles, clusterOn, anim
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }

    private PropertyDescriptor pd(String prop, String display, String desc) throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(prop, FGravityBubbleChart.class);
        d.setDisplayName(display);
        if (desc != null) d.setShortDescription(desc);
        return d;
    }
}
