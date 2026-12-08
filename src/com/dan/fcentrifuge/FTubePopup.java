package com.dan.fcentrifuge;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Detail-Overlay für einen Becher.
 *
 * <p>Wird direkt auf die Zeichenfläche des {@link FCentrifuge} gemalt &mdash;
 * kein {@code JWindow}, damit weder Fokus noch Z-Order flackern.</p>
 *
 * @author com.dan
 */
public class FTubePopup {

    // ---- Aussehen ---------------------------------------------------------

    public Color background   = new Color(0x0E, 0x16, 0x20, 242);
    public Color backgroundLo = new Color(0x08, 0x0E, 0x16, 242);
    public Color rimColor     = new Color(140, 200, 255, 150);
    public Color titleColor   = new Color(0xEA, 0xFB, 0xFF);
    public Color textColor    = new Color(0xC8, 0xD8, 0xE6);
    public Color mutedColor   = new Color(0x8F, 0xA9, 0xB6);
    public Color shadowColor  = new Color(0, 0, 0, 120);
    public Color highlight    = new Color(255, 255, 255, 90);

    public int arc        = 12;
    public int padX       = 12;
    public int padY       = 9;
    public int titleGap   = 5;
    public int lineGap    = 3;
    public int swatchSize = 9;
    public int anchorGap  = 16;

    public FTubePopup() { }

    /**
     * Malt die Box.
     *
     * @param g2        Zielkontext (wird nicht dauerhaft verändert)
     * @param anchorX   x der Fundstelle
     * @param anchorY   y der Fundstelle
     * @param compW     Breite der Komponente (Klemmgrenze)
     * @param compH     Höhe der Komponente (Klemmgrenze)
     * @param title     Überschrift
     * @param lines     Textzeilen, {@code null}-Einträge werden übersprungen
     * @param swatches  Farbtupfer je Zeile, darf {@code null} sein
     * @param accent    Farbe des Tupfers neben dem Titel
     * @param alpha     Deckkraft 0..1
     * @param titleFont Schrift der Überschrift
     * @param lineFont  Schrift der Textzeilen
     */
    public void paint(Graphics2D g2, double anchorX, double anchorY,
                      int compW, int compH, String title, String[] lines,
                      Color[] swatches, Color accent, float alpha,
                      Font titleFont, Font lineFont) {

        if (alpha <= 0.01f || title == null) return;

        FontMetrics tfm = g2.getFontMetrics(titleFont);
        FontMetrics lfm = g2.getFontMetrics(lineFont);

        int titleW = tfm.stringWidth(title) + swatchSize + 6;
        int textW  = 0;
        int count  = 0;
        if (lines != null) {
            for (int i = 0; i < lines.length; i++) {
                if (lines[i] == null) continue;
                textW = Math.max(textW, lfm.stringWidth(lines[i]) + swatchSize + 6);
                count++;
            }
        }

        int w = Math.max(titleW, textW) + padX * 2;
        int h = padY * 2 + tfm.getHeight()
                + (count > 0 ? titleGap + count * lfm.getHeight() + (count - 1) * lineGap : 0);

        double x = anchorX + anchorGap;
        if (x + w > compW - 4) x = anchorX - anchorGap - w;
        if (x < 4) x = Math.min(4, compW - w - 4);
        double y = anchorY - h / 2.0;
        if (y < 4) y = 4;
        if (y + h > compH - 4) y = compH - h - 4;

        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                Math.max(0f, Math.min(1f, alpha))));

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 120));
        double cx = (x > anchorX) ? x : x + w;
        g2.draw(new Line2D.Double(anchorX, anchorY, cx, anchorY));

        for (int i = 3; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), shadowColor.getAlpha() / (i + 1)));
            g2.fill(new RoundRectangle2D.Double(x + i, y + i + 1, w, h, arc, arc));
        }

        Shape box = new RoundRectangle2D.Double(x, y, w, h, arc, arc);
        g2.setPaint(new GradientPaint(0, (float) y, background,
                                      0, (float) (y + h), backgroundLo));
        g2.fill(box);

        Shape ocl = g2.getClip();
        g2.clip(box);
        g2.setColor(highlight);
        g2.draw(new Line2D.Double(x + arc * 0.6, y + 0.8, x + w - arc * 0.6, y + 0.8));
        g2.setClip(ocl);

        g2.setColor(rimColor);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(box);

        double tx = x + padX;
        double ty = y + padY + tfm.getAscent();
        g2.setColor(accent);
        g2.fill(new RoundRectangle2D.Double(tx, ty - swatchSize + 1,
                swatchSize, swatchSize, 3, 3));
        g2.setColor(new Color(255, 255, 255, 70));
        g2.draw(new RoundRectangle2D.Double(tx, ty - swatchSize + 1,
                swatchSize, swatchSize, 3, 3));

        g2.setFont(titleFont);
        g2.setColor(titleColor);
        g2.drawString(title, (float) (tx + swatchSize + 6), (float) ty);

        if (count > 0) {
            g2.setFont(lineFont);
            double ly = ty + titleGap + lfm.getAscent();
            for (int i = 0; i < lines.length; i++) {
                if (lines[i] == null) continue;
                Color sw = (swatches != null && i < swatches.length) ? swatches[i] : null;
                if (sw != null) {
                    g2.setColor(sw);
                    g2.fill(new RoundRectangle2D.Double(tx, ly - lfm.getAscent() + 1,
                            swatchSize, swatchSize * 0.8, 2, 2));
                }
                g2.setColor(i == 0 ? textColor : mutedColor);
                g2.drawString(lines[i], (float) (tx + swatchSize + 6), (float) ly);
                ly += lfm.getHeight() + lineGap;
            }
        }

        g2.setComposite(oc);
    }
}
