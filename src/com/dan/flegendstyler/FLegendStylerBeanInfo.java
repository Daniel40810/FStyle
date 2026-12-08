package com.dan.flegendstyler;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.SimpleBeanInfo;

/** NetBeans-Palette-Icon: gemalte Farbgruppen-Swatches, kein PNG-Asset. */
public class FLegendStylerBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        return new BeanDescriptor(FLegendStyler.class);
    }

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == ICON_MONO_16x16 || kind == ICON_COLOR_16x16) ? 16 : 32;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintGlyph(g2, dim);
        g2.dispose();
        return img;
    }

    private void paintGlyph(Graphics2D g2, int dim) {
        float d = dim;
        g2.setColor(new Color(0x12141E));
        g2.fillRoundRect(0, 0, dim, dim, (int) (d * 0.2f), (int) (d * 0.2f));

        Color[] swatches = {new Color(0x00B5AD), new Color(0x8B0024), new Color(0x1FB05A), new Color(0xE8B32C)};
        float size = d * 0.32f;
        float pad = d * 0.1f;
        float x = pad, y = pad;
        for (int i = 0; i < swatches.length; i++) {
            g2.setColor(swatches[i]);
            g2.fillRoundRect((int) x, (int) y, (int) size, (int) size, (int) (size * 0.3f), (int) (size * 0.3f));
            x += size + pad * 0.4f;
            if (i == 1) {
                x = pad;
                y += size + pad * 0.4f;
            }
        }
    }
}
