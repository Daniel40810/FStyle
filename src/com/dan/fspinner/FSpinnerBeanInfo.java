package com.dan.fspinner;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo für {@link FSpinner} — NetBeans-Palette-Kompatibilität.
 * Icons werden in 16×16 und 32×32 programmatisch gemalt (kein PNG-Asset).
 *
 * @author com.dan
 */
public class FSpinnerBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int size = (kind == BeanInfo.ICON_COLOR_32x32 || kind == BeanInfo.ICON_MONO_32x32) ? 32 : 16;
        return paintIcon(size);
    }

    private Image paintIcon(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int p  = Math.max(1, s / 10);
            int bw = Math.max(4, s / 4);

            RoundRectangle2D body = new RoundRectangle2D.Float(p, p, s - 2*p, s - 2*p, s / 5f, s / 5f);

            // Türkis → Weinrot
            g2.setPaint(new GradientPaint(0, p, new Color(0x00, 0xB5, 0xAD),
                                          0, s - p, new Color(0x8B, 0x00, 0x24)));
            g2.fill(body);

            // Glasfüllung
            g2.setColor(new Color(180, 220, 255, 35));
            g2.fill(body);

            // Glanzstreifen links
            int stripe = Math.max(2, s / 6);
            Shape clip = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(p, 0, new Color(255, 255, 255, 80),
                                          p + stripe, 0, new Color(255, 255, 255, 0)));
            g2.fillRect(p, p, stripe, s - 2*p);
            g2.setClip(clip);

            // Glasrand
            g2.setStroke(new BasicStroke(Math.max(0.8f, s / 14f)));
            g2.setColor(new Color(140, 200, 255, 160));
            g2.draw(body);

            // Trennlinie Editor / Buttonspalte
            int bx = s - p - bw;
            g2.setColor(new Color(140, 200, 255, 110));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawLine(bx, p + 1, bx, s - p - 1);

            // Pfeile
            int mx = bx + bw / 2;
            int aw = Math.max(2, bw / 3);
            int ah = Math.max(1, (s - 2*p) / 10);
            g2.setColor(new Color(0xCF, 0xE9, 0xF2));
            g2.setStroke(new BasicStroke(Math.max(0.8f, s / 18f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int up = p + (s - 2*p) / 4;
            g2.drawPolyline(new int[]{ mx - aw, mx, mx + aw },
                            new int[]{ up + ah, up - ah, up + ah }, 3);
            int dn = p + 3*(s - 2*p) / 4;
            g2.drawPolyline(new int[]{ mx - aw, mx, mx + aw },
                            new int[]{ dn - ah, dn + ah, dn - ah }, 3);

            // Akzent-Balken
            int barH = Math.max(1, s / 12);
            g2.setPaint(new GradientPaint(p + 2, 0, new Color(0x8B, 0x00, 0x24),
                                          bx - 2, 0, new Color(0x00, 0xB5, 0xAD)));
            g2.fillRoundRect(p + 2, s - p - barH - 1, bx - p - 2, barH, barH, barH);

        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[] {
                pd("liquidColorTop",    "Flüssigkeit oben (Türkis)"),
                pd("liquidColorBottom", "Flüssigkeit unten (Weinrot)"),
                pd("glassRim",          "Glasrand-Farbe"),
                pd("glassBody",         "Glasfüllung-Farbe"),
                pd("glassHighlight",    "Glanzstreifen-Farbe"),
                pd("rippleColor",       "Ripple-Farbe"),
                pd("textColor",         "Textfarbe im Editor"),
                pd("buttonIconColor",   "Pfeil-Icon-Farbe"),
                pd("variant",           "Variante (STANDARD/COMPACT/MINIMAL)"),
                pd("arc",               "Eckenradius"),
                pd("padX",              "Innenabstand horizontal"),
                pd("padY",              "Innenabstand vertikal"),
                pd("accentHeight",      "Höhe des Akzent-Balkens"),
                pd("bgAlpha",           "Glasfüllung Deckkraft (0–255)"),
                pd("rimStrokeWidth",    "Glasrand-Linienstärke"),
                pd("hoverEnabled",      "Hover-Effekt aktiv"),
                pd("rippleEnabled",     "Ripple-Effekt aktiv"),
                pd("accentVisible",     "Akzent-Balken sichtbar"),
                pd("animated",          "Shimmer-Animation aktiv"),
                pd("hoverEaseIn",       "Hover-Einblend-Geschwindigkeit"),
                pd("hoverEaseOut",      "Hover-Ausblend-Geschwindigkeit"),
                pd("rippleSpeed",       "Ripple-Ausbreitungs-Geschwindigkeit"),
                pd("rippleFade",        "Ripple-Verblass-Rate"),
            };
        } catch (IntrospectionException e) {
            return super.getPropertyDescriptors();
        }
    }

    private static PropertyDescriptor pd(String name, String desc) throws IntrospectionException {
        PropertyDescriptor pd = new PropertyDescriptor(name, FSpinner.class);
        pd.setDisplayName(name);
        pd.setShortDescription(desc);
        return pd;
    }
}
