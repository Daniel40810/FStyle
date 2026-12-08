package com.dan.fproductpanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FProductPanel}. Liefert ein programmatisch gemaltes
 * Palette-Icon (16×16 und 32×32) sowie kategorisierte Property-Beschreibungen
 * für die NetBeans-Eigenschaftstabelle.
 *
 * @author ReagenzglasBar / com.dan
 */
public class FProductPanelBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float s = size / 16f;
            // dunkle Glaskarte
            g2.setPaint(new GradientPaint(0, 0, new Color(0x1E, 0x20, 0x32),
                    0, size, new Color(0x12, 0x13, 0x1C)));
            RoundRectangle2D card = new RoundRectangle2D.Float(
                    1.5f * s, 1f * s, size - 3f * s, size - 2f * s, 5f * s, 5f * s);
            g2.fill(card);

            // Akzentstreifen links (türkis→weinrot)
            java.awt.Shape oldClip = g2.getClip();
            g2.clip(card);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x00, 0xB5, 0xAD),
                    0, size, new Color(0x8B, 0x00, 0x24)));
            g2.fillRect((int) (1.5f * s), 0, Math.max(1, (int) (1.6f * s)), size);
            g2.setClip(oldClip);

            // Preisbalken (heller Strich oben)
            g2.setColor(new Color(0xF0, 0xF2, 0xF5));
            g2.fillRoundRect((int) (5f * s), (int) (3.5f * s),
                    (int) (7f * s), Math.max(1, (int) (2.2f * s)),
                    (int) (1.2f * s), (int) (1.2f * s));

            // zwei Feature-Zeilen mit Häkchen
            g2.setStroke(new BasicStroke(Math.max(1f, 1.3f * s),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 2; i++) {
                float ry = (8.0f + i * 3.2f) * s;
                // Häkchen
                g2.setColor(new Color(0x00, 0xB5, 0xAD));
                Path2D.Float check = new Path2D.Float();
                check.moveTo(4.6f * s, ry);
                check.lineTo(5.6f * s, ry + 1.1f * s);
                check.lineTo(7.2f * s, ry - 1.2f * s);
                g2.draw(check);
                // Textlinie
                g2.setColor(new Color(0x8A, 0x8E, 0x9C));
                g2.fillRoundRect((int) (8.5f * s), (int) (ry - 0.6f * s),
                        (int) (4f * s), Math.max(1, (int) (1.2f * s)),
                        (int) s, (int) s);
            }

            // Glasrand
            g2.setColor(new Color(140, 200, 255, 70));
            g2.setStroke(new BasicStroke(Math.max(1f, 0.9f * s)));
            g2.draw(card);
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor[] p = {
                prop("accentColorTop", "Akzentfarbe oben (Türkis)"),
                prop("accentColorBottom", "Akzentfarbe unten (Weinrot)"),
                prop("cardColorTop", "Kartenfarbe oben"),
                prop("cardColorBottom", "Kartenfarbe unten"),
                prop("glassRim", "Glasrand-Farbe"),
                prop("shineColor", "Shine-/Glanzfarbe"),
                prop("textColor", "Haupttextfarbe"),
                prop("subTextColor", "Sekundärtextfarbe"),
                prop("checkColor", "Häkchen-Farbe"),
                prop("crossColor", "Kreuz-Farbe"),
                prop("dividerColor", "Trennlinien-Farbe"),
                prop("arc", "Eckenradius"),
                prop("accentBarWidth", "Breite Akzentstreifen"),
                prop("margin", "Außenrand (Glow/Schatten)"),
                prop("animated", "Animationen aktiv"),
                prop("animationSpeed", "Hover-Easing-Geschwindigkeit"),
                prop("overshootFactor", "Reveal-Overshoot (0..0.3)")
            };
            return p;
        } catch (IntrospectionException e) {
            return super.getPropertyDescriptors();
        }
    }

    private PropertyDescriptor prop(String name, String desc) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FProductPanel.class);
        pd.setShortDescription(desc);
        return pd;
    }

    @Override
    public BeanInfo[] getAdditionalBeanInfo() {
        return null;
    }
}
