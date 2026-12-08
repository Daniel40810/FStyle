package com.dan.fbadge;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten für {@link FBadge}. Icon vollständig
 * programmatisch gemalt: kleine Weinrot-Notification-Blase mit weißer "5"
 * vor einem dezenten Glas-Quadrat.
 */
public class FBadgeBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        return paintIcon(dim);
    }

    private BufferedImage paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float d = dim;
            Color turquoise = new Color(0x00, 0xB5, 0xAD);
            Color wine = new Color(0x8B, 0x00, 0x24);
            Color rim = new Color(140, 200, 255, 170);

            // Dezenter Glas-Hintergrund (repräsentiert einen Host-Button/Label)
            g2.setColor(new Color(turquoise.getRed(), turquoise.getGreen(), turquoise.getBlue(), 40));
            g2.fillRoundRect((int) (d * 0.06f), (int) (d * 0.22f),
                    (int) (d * 0.66f), (int) (d * 0.60f), (int) (d * 0.18f), (int) (d * 0.18f));
            g2.setColor(rim);
            g2.drawRoundRect((int) (d * 0.06f), (int) (d * 0.22f),
                    (int) (d * 0.66f), (int) (d * 0.60f), (int) (d * 0.18f), (int) (d * 0.18f));

            // Notification-Blase oben rechts
            float bd = d * 0.52f;
            float bx = d - bd - d * 0.02f;
            float by = d * 0.02f;
            Ellipse2D.Float bubble = new Ellipse2D.Float(bx, by, bd, bd);
            g2.setColor(new Color(0, 0, 0, 70));
            g2.fill(new Ellipse2D.Float(bx + d * 0.01f, by + d * 0.03f, bd, bd));
            g2.setColor(wine);
            g2.fill(bubble);
            g2.setColor(new Color(255, 255, 255, 130));
            g2.drawOval((int) bx, (int) by, (int) bd, (int) bd);

            g2.setColor(Color.WHITE);
            Font f = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(7, (int) (bd * 0.62f)));
            g2.setFont(f);
            FontMetrics fm = g2.getFontMetrics();
            String txt = "5";
            int tx = (int) (bx + (bd - fm.stringWidth(txt)) / 2f);
            int ty = (int) (by + (bd + fm.getAscent() - fm.getDescent()) / 2f);
            g2.drawString(txt, tx, ty);
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor value = new PropertyDescriptor("value", FBadge.class);
            value.setDisplayName("Wert");
            value.setShortDescription("Angezeigter Text/Zahl (STATUS ignoriert dies)");

            PropertyDescriptor variant = new PropertyDescriptor("variant", FBadge.class);
            variant.setDisplayName("Variante");
            variant.setShortDescription("NOTIFICATION, STATUS, LABEL oder TAG");

            PropertyDescriptor badgeSize = new PropertyDescriptor(
                    "badgeSize", FBadge.class, "getBadgeSize", "setBadgeSize");
            badgeSize.setDisplayName("Gr\u00F6\u00DFe");

            PropertyDescriptor status = new PropertyDescriptor("status", FBadge.class);
            status.setDisplayName("Status");
            status.setShortDescription("Nur bei Variante STATUS relevant");

            PropertyDescriptor icon = new PropertyDescriptor("icon", FBadge.class);
            icon.setDisplayName("Icon");

            PropertyDescriptor position = new PropertyDescriptor("position", FBadge.class);
            position.setDisplayName("Andock-Position");
            position.setShortDescription("Anker-Ecke f\u00FCr attachTo(...)");

            PropertyDescriptor pulse = new PropertyDescriptor("pulseOnChange", FBadge.class);
            pulse.setDisplayName("Bounce bei \u00C4nderung");

            PropertyDescriptor fade = new PropertyDescriptor("fadeOnVisibilityChange", FBadge.class);
            fade.setDisplayName("Fade bei Sichtbarkeit");

            PropertyDescriptor themeAware = new PropertyDescriptor("themeAware", FBadge.class);
            themeAware.setDisplayName("Theme-gebunden");

            return new PropertyDescriptor[]{
                    value, variant, badgeSize, status, icon, position, pulse, fade, themeAware
            };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
