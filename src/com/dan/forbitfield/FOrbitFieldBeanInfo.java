package com.dan.forbitfield;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer {@link FOrbitField}. Zeichnet das Palette-Icon programmatisch:
 * Ein dunkler Kosmos-Body mit rotierendem Tuerkis-Orbit, gefuellter Planet-
 * Cursor und kleinem Sternenpunkt &ndash; im Look der Live-Komponente.
 *
 * @author com.dan
 */
public class FOrbitFieldBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            float arc  = size / 3.5f;
            float top  = size * 0.30f;
            float h    = size * 0.42f;
            float leftX = 1.5f;
            float rightX = size - 3f;

            // Kosmos-Body.
            g2.setColor(new Color(10, 14, 24, 220));
            g2.fillRoundRect(Math.round(leftX), Math.round(top),
                    Math.round(rightX - leftX), Math.round(h),
                    Math.round(arc), Math.round(arc));

            // Ein paar Sterne im Body.
            g2.setColor(new Color(0xE8, 0xF4, 0xFF, 180));
            g2.fillOval(size / 4, Math.round(top + 3), 1, 1);
            g2.fillOval(size / 2, Math.round(top + h / 2 - 1), 1, 1);
            g2.fillOval((int) (size * 0.72), Math.round(top + 2), 1, 1);

            // Orbit-Ring (gestrichelt) um den Body.
            g2.setColor(new Color(0x00, 0xB5, 0xAD, 220));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 20f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10f, new float[] { Math.max(2f, size / 10f), Math.max(2f, size / 12f) }, 0f));
            float pad = Math.max(1f, size / 24f);
            g2.drawRoundRect(Math.round(leftX - pad), Math.round(top - pad),
                    Math.round(rightX - leftX + 2 * pad), Math.round(h + 2 * pad),
                    Math.round(arc + pad * 2), Math.round(arc + pad * 2));

            // Planet-Cursor (Halo + Kern).
            float cx = size / 2f - size / 8f;
            float cy = top + h / 2f;
            g2.setColor(new Color(0x00, 0xE5, 0xD5, 120));
            g2.fillOval(Math.round(cx - size / 8f), Math.round(cy - size / 8f),
                    Math.round(size / 4f), Math.round(size / 4f));
            g2.setColor(new Color(0xC8, 0xF5, 0xF0));
            g2.fillOval(Math.round(cx - size / 16f), Math.round(cy - size / 16f),
                    Math.round(size / 8f), Math.round(size / 8f));

            // Floating-Label-Strich oben links.
            g2.setColor(new Color(0x8C, 0xE9, 0xE0));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 16f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int labelY = Math.round(top) - Math.max(2, size / 9);
            g2.drawLine(Math.round(leftX + 1), labelY,
                    Math.round(leftX + size / 3f), labelY);
        } finally {
            g2.dispose();
        }
        return img;
    }
}
