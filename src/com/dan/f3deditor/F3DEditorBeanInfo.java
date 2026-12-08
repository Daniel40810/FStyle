package com.dan.f3deditor;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * Gemaltes Palette-Icon fuer {@link F3DEditor} (Laboratory-Dark-Farbschema:
 * Tuerkis-Wein-Gradient wie bei den uebrigen F-Komponenten). Keine externen
 * Bild-Assets - Icon wird zur Laufzeit auf ein BufferedImage gemalt.
 */
public class F3DEditorBeanInfo extends SimpleBeanInfo {

    private static final Class<F3DEditor> BEAN = F3DEditor.class;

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
            Color glassRim = new Color(140, 200, 255, 160);

            float cx = s * 0.32f;
            float cy = s * 0.72f;

            // Kleine Achsen-Andeutung, wie im echten F3DEditor-Canvas
            g.setStroke(new BasicStroke(Math.max(1f, s / 16f)));
            g.setColor(new Color(235, 90, 90));
            g.draw(new Line2D.Float(cx, cy, s * 0.9f, cy - s * 0.05f));
            g.setColor(new Color(120, 220, 140));
            g.draw(new Line2D.Float(cx, cy, cx - s * 0.15f, s * 0.08f));
            g.setColor(new Color(100, 160, 235));
            g.draw(new Line2D.Float(cx, cy, cx + s * 0.35f, s * 0.15f));

            // Dreieck als Mesh-Andeutung, Tuerkis->Wein-Gradient
            GeneralPath tri = new GeneralPath();
            tri.moveTo(cx, cy);
            tri.lineTo(s * 0.85f, s * 0.35f);
            tri.lineTo(s * 0.55f, s * 0.85f);
            tri.closePath();
            g.setPaint(new GradientPaint(cx, cy, teal, s * 0.85f, s * 0.35f, wine));
            g.fill(tri);
            g.setColor(glassRim);
            g.setStroke(new BasicStroke(Math.max(1f, s / 20f)));
            g.draw(tri);

            // Vertex-Punkte an den Dreiecksecken
            float r = Math.max(1f, s / 12f);
            g.setColor(teal);
            g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            g.fill(new Ellipse2D.Float(s * 0.85f - r, s * 0.35f - r, r * 2, r * 2));
            g.fill(new Ellipse2D.Float(s * 0.55f - r, s * 0.85f - r, r * 2, r * 2));
        } finally {
            g.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = pd("model", "Datenmodell (Vertices+Mesh) - i.d.R. programmatisch gesetzt, nicht ueber das Property-Sheet");
            model.setHidden(true);
            return new PropertyDescriptor[]{
                    model,
                    pd("renderMode", "Darstellung: POINTS / WIREFRAME / SOLID"),
                    pd("meshGenerator", "Triangulations-Strategie (Default: DelaunayMeshGenerator)")
            };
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
