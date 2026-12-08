package com.dan.flavalamp;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * BeanInfo for {@link FLavaLamp}.
 * Provides programmatically painted palette icons (16×16, 32×32)
 * depicting a miniature lava lamp with blobs.
 */
public class FLavaLampBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintIcon(g2, dim);
        g2.dispose();
        return img;
    }

    private void paintIcon(Graphics2D g2, int dim) {
        float d = dim;
        float pad = d * 0.08f;

        // Lamp body outline (elongated shape)
        float bodyX = pad + d * 0.22f;
        float bodyW = d * 0.48f;
        float capH = d * 0.12f;
        float baseH = d * 0.12f;
        float bodyY = pad + capH;
        float bodyH = d - 2 * pad - capH - baseH;

        // Cap
        RoundRectangle2D cap = new RoundRectangle2D.Float(
            bodyX + bodyW * 0.15f, pad,
            bodyW * 0.7f, capH + 2,
            4, 4
        );
        g2.setColor(new Color(0x33, 0x36, 0x44));
        g2.fill(cap);

        // Base
        RoundRectangle2D base = new RoundRectangle2D.Float(
            bodyX - bodyW * 0.05f, bodyY + bodyH - 2,
            bodyW * 1.1f, baseH + 2,
            4, 4
        );
        g2.setColor(new Color(0x2A, 0x2D, 0x3A));
        g2.fill(base);

        // Glass body
        RoundRectangle2D glass = new RoundRectangle2D.Float(
            bodyX, bodyY, bodyW, bodyH, bodyW * 0.4f, bodyW * 0.3f
        );
        g2.setColor(new Color(180, 220, 255, 35));
        g2.fill(glass);

        // Blobs (liquid gradient fill)
        Shape oldClip = g2.getClip();
        g2.setClip(glass);

        GradientPaint liq = new GradientPaint(
            0, bodyY, new Color(0x00, 0xB5, 0xAD),
            0, bodyY + bodyH, new Color(0x8B, 0x00, 0x24)
        );
        g2.setPaint(liq);

        // Draw 3 blobs
        float blobR = bodyW * 0.28f;
        g2.fillOval((int)(bodyX + bodyW * 0.2f), (int)(bodyY + bodyH * 0.55f),
                    (int)(blobR * 1.6f), (int)(blobR * 1.8f));
        g2.fillOval((int)(bodyX + bodyW * 0.35f), (int)(bodyY + bodyH * 0.2f),
                    (int)(blobR * 1.3f), (int)(blobR * 1.4f));
        g2.fillOval((int)(bodyX + bodyW * 0.15f), (int)(bodyY + bodyH * 0.75f),
                    (int)(blobR), (int)(blobR * 1.1f));

        g2.setClip(oldClip);

        // Glass rim
        g2.setColor(new Color(140, 200, 255, 150));
        g2.setStroke(new BasicStroke(Math.max(1f, d * 0.04f)));
        g2.draw(glass);

        // Shine
        g2.setColor(new Color(255, 255, 255, 90));
        float shineX = bodyX + bodyW * 0.15f;
        g2.drawLine((int)shineX, (int)(bodyY + 3), (int)shineX, (int)(bodyY + bodyH - 3));
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor liquidTop = new PropertyDescriptor("liquidColorTop", FLavaLamp.class);
            liquidTop.setDisplayName("Flüssigkeit oben");
            liquidTop.setShortDescription("Farbe der kühleren Blob-Oberfläche");

            PropertyDescriptor liquidBot = new PropertyDescriptor("liquidColorBottom", FLavaLamp.class);
            liquidBot.setDisplayName("Flüssigkeit unten");
            liquidBot.setShortDescription("Farbe der heißen Blob-Basis");

            PropertyDescriptor blobs = new PropertyDescriptor("blobCount", FLavaLamp.class);
            blobs.setDisplayName("Blob-Anzahl");
            blobs.setShortDescription("Anzahl Wachsblasen (2–15)");

            PropertyDescriptor anim = new PropertyDescriptor("animated", FLavaLamp.class);
            anim.setDisplayName("Animiert");

            PropertyDescriptor heatGlow = new PropertyDescriptor("heatGlowEnabled", FLavaLamp.class);
            heatGlow.setDisplayName("Wärmeleuchten");
            heatGlow.setShortDescription("Bodenleuchten an/aus");

            PropertyDescriptor viscosity = new PropertyDescriptor("viscosity", FLavaLamp.class);
            viscosity.setDisplayName("Viskosität");
            viscosity.setShortDescription("Zähigkeit (0.8–0.999)");

            PropertyDescriptor attract = new PropertyDescriptor("attractionStrength", FLavaLamp.class);
            attract.setDisplayName("Maus-Anziehung");
            attract.setShortDescription("Stärke der Maus-Anziehung (0–0.5)");

            return new PropertyDescriptor[]{ liquidTop, liquidBot, blobs, anim, heatGlow, viscosity, attract };
        } catch (IntrospectionException e) {
            return null;
        }
    }
}
