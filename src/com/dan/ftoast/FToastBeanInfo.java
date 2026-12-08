package com.dan.ftoast;

import java.awt.BasicStroke;
import java.awt.Color;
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
 * NetBeans-Palette-Metadaten für {@link FToast}. Icon vollständig
 * programmatisch gemalt: kleine Glaskarte mit grünem Akzentstreifen und
 * Häkchen-Glyphe (SUCCESS-Vorschau).
 */
public class FToastBeanInfo extends SimpleBeanInfo {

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
            Color cardBg = new Color(0x16, 0x1A, 0x24);
            Color accent = new Color(0x00, 0xC8, 0x53);
            Color rim = new Color(140, 200, 255, 170);

            RoundRectangle2D.Float card = new RoundRectangle2D.Float(
                    d * 0.06f, d * 0.16f, d * 0.88f, d * 0.68f, d * 0.16f, d * 0.16f);
            g2.setColor(new Color(0, 0, 0, 70));
            g2.fill(new RoundRectangle2D.Float(
                    d * 0.07f, d * 0.20f, d * 0.88f, d * 0.68f, d * 0.16f, d * 0.16f));
            g2.setColor(cardBg);
            g2.fill(card);
            g2.setColor(rim);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.04f)));
            g2.draw(card);

            // Akzentstreifen links
            java.awt.Shape oldClip = g2.getClip();
            g2.clip(card);
            g2.setColor(accent);
            g2.fillRect((int) (d * 0.06f), (int) (d * 0.16f), Math.max(1, (int) (d * 0.07f)), (int) (d * 0.68f));
            g2.setClip(oldClip);

            // Icon-Kreis mit Häkchen
            float cd = d * 0.34f;
            float cx = d * 0.22f;
            float cy = d * 0.33f;
            g2.setColor(accent);
            g2.fillOval((int) cx, (int) cy, (int) cd, (int) cd);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(Math.max(1f, d * 0.045f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D.Float check = new Path2D.Float();
            check.moveTo(cx + cd * 0.22f, cy + cd * 0.52f);
            check.lineTo(cx + cd * 0.42f, cy + cd * 0.72f);
            check.lineTo(cx + cd * 0.80f, cy + cd * 0.28f);
            g2.draw(check);

            // Textzeilen-Andeutung
            g2.setColor(new Color(210, 220, 226, 220));
            float lineX = cx + cd + d * 0.06f;
            float lineW = d * 0.30f;
            g2.fillRoundRect((int) lineX, (int) (d * 0.38f), (int) lineW, Math.max(1, (int) (d * 0.06f)),
                    (int) (d * 0.03f), (int) (d * 0.03f));
            g2.fillRoundRect((int) lineX, (int) (d * 0.50f), (int) (lineW * 0.7f), Math.max(1, (int) (d * 0.06f)),
                    (int) (d * 0.03f), (int) (d * 0.03f));
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor type = new PropertyDescriptor("type", FToast.class);
            type.setDisplayName("Typ");
            type.setShortDescription("INFO, SUCCESS, WARNING oder ERROR");

            PropertyDescriptor message = new PropertyDescriptor("message", FToast.class);
            message.setDisplayName("Nachricht");

            PropertyDescriptor duration = new PropertyDescriptor("duration", FToast.class);
            duration.setDisplayName("Anzeigedauer");

            PropertyDescriptor dismissible = new PropertyDescriptor("dismissible", FToast.class);
            dismissible.setDisplayName("Schlie\u00DFbar");

            PropertyDescriptor pauseOnHover = new PropertyDescriptor("pauseOnHover", FToast.class);
            pauseOnHover.setDisplayName("Pause bei Hover");

            PropertyDescriptor themeAware = new PropertyDescriptor("themeAware", FToast.class);
            themeAware.setDisplayName("Theme-gebunden");

            return new PropertyDescriptor[]{type, message, duration, dismissible, pauseOnHover, themeAware};
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
