package com.dan.fmaptiles;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.PropertyDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Metadaten für {@link FMapTileSelector}: gemaltes Icon
 * (kein PNG-Asset) + benannte Property-Beschreibungen für das Property-Sheet.
 */
public class FMapTileSelectorBeanInfo extends SimpleBeanInfo {

    @Override
    public java.awt.Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        return paintIcon(dim);
    }

    private java.awt.Image paintIcon(int dim) {
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Hintergrund: dunkles Glas
            g2.setColor(new Color(0x12, 0x14, 0x1E));
            g2.fillRoundRect(0, 0, dim, dim, dim / 4, dim / 4);

            // 2x2-Kachelraster
            int pad = Math.max(2, dim / 8);
            int gap = Math.max(1, dim / 16);
            int cell = (dim - 2 * pad - gap) / 2;

            Color[][] fills = {
                { new Color(0x00, 0xB5, 0xAD, 220), new Color(0x8B, 0x00, 0x24, 160) },
                { new Color(140, 200, 255, 60), new Color(0x3A, 0x6B, 0x4A, 160) }
            };

            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 2; c++) {
                    int x = pad + c * (cell + gap);
                    int y = pad + r * (cell + gap);
                    RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, cell, cell,
                            Math.max(1, dim / 10), Math.max(1, dim / 10));
                    g2.setColor(fills[r][c]);
                    g2.fill(shape);
                    g2.setColor(new Color(140, 200, 255, 150));
                    g2.draw(shape);
                }
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor selectMode = new PropertyDescriptor("selectMode", FMapTileSelector.class);
            selectMode.setDisplayName("Auswahlmodus");
            selectMode.setShortDescription("Rechteck-Auswahl (Drag) oder Einzel-Umschalten je Kachel");

            PropertyDescriptor cellSize = new PropertyDescriptor("cellSize", FMapTileSelector.class);
            cellSize.setDisplayName("Zellgröße");

            PropertyDescriptor showCoordLabels = new PropertyDescriptor("showCoordLabels", FMapTileSelector.class);
            showCoordLabels.setDisplayName("Koordinaten anzeigen");

            PropertyDescriptor animated = new PropertyDescriptor("animated", FMapTileSelector.class);
            animated.setDisplayName("Animiert (Hover/Puls)");

            return new PropertyDescriptor[] { selectMode, cellSize, showCoordLabels, animated };
        } catch (IntrospectionException e) {
            return new PropertyDescriptor[0];
        }
    }
}
