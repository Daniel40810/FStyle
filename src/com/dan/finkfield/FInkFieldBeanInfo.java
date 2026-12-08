package com.dan.finkfield;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.beans.BeanDescriptor;
import java.beans.SimpleBeanInfo;

/**
 * BeanInfo fuer {@link FInkField}. Das Palette-Icon wird programmatisch gemalt
 * (kein externes Bild): Glaskoerper mit hellblauem Rand, der Rand ab der
 * Caret-Mitte im Weinrot&rarr;Tuerkis-Verlauf eingefaerbt, leuchtender Caret
 * und drei aufsteigende Tintenpartikel.
 *
 * @author com.dan
 */
public class FInkFieldBeanInfo extends SimpleBeanInfo {

    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(FInkField.class);
        bd.setDisplayName("FInkField");
        bd.setShortDescription("Textfeld, bei dem der Fokus als Tinte ins Glas laeuft "
                + "(Fuellung ab Cursorposition, Caret-Leuchtspur, Fehler-Aufwallen, "
                + "zerfallender Platzhalter).");
        return bd;
    }

    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            float top = size * 0.34f;
            float h = size * 0.40f;
            float arc = size / 3.2f;
            float stroke = Math.max(1f, size / 14f);
            float cx = size * 0.46f;

            // 1) Glaskoerper (fast transparent, mit Glanzstreifen links).
            g2.setColor(new Color(180, 220, 255, 46));
            g2.fillRoundRect(1, Math.round(top), size - 3, Math.round(h),
                    Math.round(arc), Math.round(arc));
            g2.setColor(new Color(255, 255, 255, 110));
            g2.fillRect(3, Math.round(top) + 2, Math.max(1, size / 11), Math.round(h) - 4);

            // 2) Ungefuellter Grundrand.
            g2.setColor(new Color(140, 200, 255, 120));
            g2.setStroke(new BasicStroke(stroke));
            g2.drawRoundRect(1, Math.round(top), size - 3, Math.round(h) - 1,
                    Math.round(arc), Math.round(arc));

            // 3) Tintenrand: von der Caret-Mitte aus eingelaufen (Wein -> Tuerkis).
            g2.setClip(Math.round(cx - size * 0.40f), 0, Math.round(size * 0.80f), size);
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(0x8B, 0x00, 0x24),
                    size, 0, new Color(0x00, 0xB5, 0xAD)));
            g2.setStroke(new BasicStroke(stroke * 1.7f));
            g2.drawRoundRect(1, Math.round(top), size - 3, Math.round(h) - 1,
                    Math.round(arc), Math.round(arc));
            g2.setClip(null);

            // 4) Fluessigkeitslinie am unteren Feldrand.
            g2.setPaint(new GradientPaint(
                    0, 0, new Color(0x8B, 0x00, 0x24),
                    size, 0, new Color(0x00, 0xB5, 0xAD)));
            float lineH = Math.max(1f, size / 12f);
            g2.fillRoundRect(3, Math.round(top + h - lineH - 1),
                    size - 7, Math.round(lineH), Math.round(lineH), Math.round(lineH));

            // 5) Caret mit Leuchtspur nach links.
            float caretTop = top + h * 0.22f;
            float caretH = h * 0.56f;
            g2.setColor(new Color(0x60, 0xFF, 0xF2, 70));
            g2.fillRect(Math.round(cx - size * 0.16f), Math.round(caretTop),
                    Math.round(size * 0.16f), Math.round(caretH));
            g2.setColor(new Color(0xE0, 0xFA, 0xF8));
            g2.setStroke(new BasicStroke(Math.max(1f, size / 13f)));
            g2.drawLine(Math.round(cx), Math.round(caretTop),
                    Math.round(cx), Math.round(caretTop + caretH));

            // 6) Aufsteigende Tintenpartikel ueber dem Feld.
            g2.setColor(new Color(0x9F, 0xD8, 0xE8, 210));
            float d1 = Math.max(1.4f, size / 9f);
            g2.fillOval(Math.round(size * 0.60f), Math.round(top - size * 0.20f),
                    Math.round(d1), Math.round(d1));
            g2.setColor(new Color(0x9F, 0xD8, 0xE8, 150));
            float d2 = Math.max(1f, size / 12f);
            g2.fillOval(Math.round(size * 0.74f), Math.round(top - size * 0.30f),
                    Math.round(d2), Math.round(d2));
            g2.setColor(new Color(0x9F, 0xD8, 0xE8, 95));
            float d3 = Math.max(1f, size / 16f);
            g2.fillOval(Math.round(size * 0.86f), Math.round(top - size * 0.16f),
                    Math.round(d3), Math.round(d3));
        } finally {
            g2.dispose();
        }
        return img;
    }
}
