package com.dan.fchromatograph;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Detail-Overlay für eine angezeigte Bande.
 *
 * <p>Wird direkt auf die Zeichenfläche des {@link FChromatograph} gemalt &mdash;
 * kein {@code JWindow}, damit weder Fokus noch Z-Order flackern. Die Box klemmt
 * sich selbst an den Komponentenrand und klappt auf die andere Seite der
 * Fundstelle, wenn rechts kein Platz mehr ist.</p>
 *
 * @author com.dan
 */
public class FBandPopup {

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

    public FBandPopup() { }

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
     * @param accent    Farbe des Farbtupfers links neben dem Titel
     * @param alpha     Deckkraft 0..1 für das Einblenden
     * @param titleFont Schrift der Überschrift
     * @param lineFont  Schrift der Textzeilen
     */
    public void paint(Graphics2D g2, double anchorX, double anchorY,
                      int compW, int compH, String title, String[] lines,
                      Color accent, float alpha, Font titleFont, Font lineFont) {

        if (alpha <= 0.01f || title == null) return;

        FontMetrics tfm = g2.getFontMetrics(titleFont);
        FontMetrics lfm = g2.getFontMetrics(lineFont);

        int titleW = tfm.stringWidth(title) + swatchSize + 6;
        int textW  = 0;
        int count  = 0;
        if (lines != null) {
            for (int i = 0; i < lines.length; i++) {
                if (lines[i] == null) continue;
                textW = Math.max(textW, lfm.stringWidth(lines[i]));
                count++;
            }
        }

        int w = Math.max(titleW, textW) + padX * 2;
        int h = padY * 2 + tfm.getHeight()
                + (count > 0 ? titleGap + count * lfm.getHeight() + (count - 1) * lineGap : 0);

        // rechts vom Anker, sonst links; vertikal zentriert und eingeklemmt
        double x = anchorX + anchorGap;
        if (x + w > compW - 4) x = anchorX - anchorGap - w;
        if (x < 4) x = Math.min(4, compW - w - 4);
        double y = anchorY - h / 2.0;
        if (y < 4) y = 4;
        if (y + h > compH - 4) y = compH - h - 4;

        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                Math.max(0f, Math.min(1f, alpha))));

        // Verbindungspunkt an der Fundstelle
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 200));
        g2.fill(new Ellipse2D.Double(anchorX - 2.5, anchorY - 2.5, 5, 5));
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 110));
        double cx = (x > anchorX) ? x : x + w;
        g2.draw(new Line2D.Double(anchorX, anchorY, cx, anchorY));

        // Schatten
        for (int i = 3; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), shadowColor.getAlpha() / (i + 1)));
            g2.fill(new RoundRectangle2D.Double(x + i, y + i + 1, w, h, arc, arc));
        }

        Shape box = new RoundRectangle2D.Double(x, y, w, h, arc, arc);
        g2.setPaint(new GradientPaint(0, (float) y, background,
                                      0, (float) (y + h), backgroundLo));
        g2.fill(box);

        // Glanzkante oben
        Shape ocl = g2.getClip();
        g2.clip(box);
        g2.setColor(highlight);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Double(x + arc * 0.6, y + 0.8, x + w - arc * 0.6, y + 0.8));
        g2.setClip(ocl);

        g2.setColor(rimColor);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(box);

        // Titelzeile mit Farbtupfer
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

        // Textzeilen
        if (count > 0) {
            g2.setFont(lineFont);
            double ly = ty + titleGap + lfm.getAscent();
            for (int i = 0; i < lines.length; i++) {
                if (lines[i] == null) continue;
                g2.setColor(i == 0 ? textColor : mutedColor);
                g2.drawString(lines[i], (float) tx, (float) ly);
                ly += lfm.getHeight() + lineGap;
            }
        }

        g2.setComposite(oc);
    }
}
