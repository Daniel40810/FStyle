package com.dan.fdetailpanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FDetailPanel}: gemaltes Palette-Icon
 * (Hauptkarte mit Akzent-Swatch + zwei Feldkarten) und benannte Properties.
 */
public class FDetailPanelBeanInfo extends SimpleBeanInfo {

    private static final Color TURQUOISE = new Color(0x00B5AD);
    private static final Color WINE = new Color(0x8B0024);
    private static final Color RIM = new Color(140, 200, 255, 160);
    private static final Color GLASS = new Color(180, 220, 255, 45);
    private static final Color SHINE = new Color(255, 255, 255, 120);

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == ICON_COLOR_32x32 || kind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float d = dim;
            float pad = d * 0.06f;
            float w = d - 2 * pad;

            // Hauptkarte oben
            float hh = d * 0.40f;
            RoundRectangle2D head = new RoundRectangle2D.Float(pad, pad, w, hh, d * 0.16f, d * 0.16f);
            g2.setPaint(new GradientPaint(pad, pad, TURQUOISE, pad, pad + hh, WINE));
            g2.fill(head);
            g2.setColor(SHINE);
            g2.fillRect((int) pad + 1, (int) pad + 1, (int) w - 2, (int) (hh * 0.35f));
            g2.setColor(RIM);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.05f)));
            g2.draw(head);
            // Akzent-Swatch rechts auf der Hauptkarte
            float sw = hh * 0.55f;
            Ellipse2D dot = new Ellipse2D.Float(pad + w - sw - d * 0.08f, pad + (hh - sw) / 2f, sw, sw);
            g2.setColor(Color.WHITE);
            g2.fill(dot);

            // Zwei Feldkarten darunter
            float rh = d * 0.18f;
            float gap = d * 0.06f;
            for (int i = 0; i < 2; i++) {
                float y = pad + hh + gap + i * (rh + gap);
                RoundRectangle2D row = new RoundRectangle2D.Float(pad, y, w, rh, d * 0.1f, d * 0.1f);
                g2.setColor(GLASS);
                g2.fill(row);
                g2.setColor(RIM);
                g2.draw(row);
                // Mini-Wertbalken
                g2.setPaint(new GradientPaint(pad, y, TURQUOISE, pad + w, y, WINE));
                g2.fillRoundRect((int) (pad + w * 0.45f), (int) (y + rh * 0.28f),
                        (int) (w * (i == 0 ? 0.42f : 0.3f)), Math.max(1, (int) (rh * 0.44f)),
                        (int) (d * 0.06f), (int) (d * 0.06f));
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor model = new PropertyDescriptor("model", FDetailPanel.class);
            model.setDisplayName("Detail-Modell");
            model.setShortDescription("FDetailModel mit Titel, Akzentfarbe und Feldern");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FDetailPanel.class);
            animated.setDisplayName("Animiert");
            animated.setShortDescription("Slide-In, Puls und Glow aktiv");

            PropertyDescriptor intro = new PropertyDescriptor("introEnabled", FDetailPanel.class);
            intro.setDisplayName("Intro (Slide-In)");

            PropertyDescriptor footer = new PropertyDescriptor("showFooter", FDetailPanel.class);
            footer.setDisplayName("Speichern-Leiste");

            PropertyDescriptor top = new PropertyDescriptor("liquidTop", FDetailPanel.class);
            top.setDisplayName("Liquid-Farbe oben");

            PropertyDescriptor bottom = new PropertyDescriptor("liquidBottom", FDetailPanel.class);
            bottom.setDisplayName("Liquid-Farbe unten");

            PropertyDescriptor rowH = new PropertyDescriptor("rowHeight", FDetailPanel.class);
            rowH.setDisplayName("Zeilenhöhe");

            return new PropertyDescriptor[]{model, animated, intro, footer, top, bottom, rowH};
        } catch (IntrospectionException ex) {
            return null;
        }
    }
}
