package com.dan.fbarchart;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Leichtgewichtiger Glas-Popup für Hover-Werte im FBarChart.
 * Kein echter JWindow – wird direkt auf dem Chart-Panel gezeichnet (Overlay-Technik).
 * FBarChart ruft paintPopup() im paintComponent-Durchlauf ganz am Ende auf.
 */
class FBarChartPopup {

    // Position und Inhalt
    private int   x, y;
    private String datasetName;
    private String categoryName;
    private double value;
    private Color  barColor;
    private boolean visible = false;

    // Fade-Animation
    private float  alpha       = 0f;
    private float  targetAlpha = 0f;
    private static final float FADE_SPEED = 0.12f;

    // Maße
    private static final int ARC     = 12;
    private static final int PAD_H   = 12;
    private static final int PAD_V   = 8;
    private static final int ARROW_H = 7;

    private final Font titleFont = new Font("SansSerif", Font.BOLD,  11);
    private final Font valueFont = new Font("SansSerif", Font.PLAIN, 11);

    void show(int x, int y, String datasetName, String categoryName,
              double value, Color barColor) {
        this.x            = x;
        this.y            = y;
        this.datasetName  = datasetName;
        this.categoryName = categoryName;
        this.value        = value;
        this.barColor     = barColor;
        this.visible      = true;
        this.targetAlpha  = 1f;
    }

    void hide() {
        targetAlpha = 0f;
        if (alpha < 0.02f) visible = false;
    }

    /** Easing-Schritt – von FBarChart-Timer aufgerufen. Gibt true zurück wenn repaint nötig. */
    boolean tick() {
        float old = alpha;
        alpha += (targetAlpha - alpha) * FADE_SPEED;
        if (Math.abs(alpha - targetAlpha) < 0.005f) {
            alpha = targetAlpha;
            if (targetAlpha == 0f) visible = false;
        }
        return Math.abs(alpha - old) > 0.002f;
    }

    boolean isVisible() { return visible || alpha > 0.01f; }

    /** Zeichnet den Popup auf dem übergebenen Graphics2D-Kontext des Charts. */
    void paint(Graphics2D g2, int panelWidth, int panelHeight) {
        if (alpha < 0.01f) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        FontMetrics fmT = g.getFontMetrics(titleFont);
        FontMetrics fmV = g.getFontMetrics(valueFont);

        String line1 = datasetName + "  ·  " + categoryName;
        String line2 = String.format("%.2f", value);

        int w = Math.max(fmT.stringWidth(line1), fmV.stringWidth(line2)) + PAD_H * 2;
        int h = PAD_V + fmT.getHeight() + 2 + fmV.getHeight() + PAD_V + ARROW_H;

        // Clamp to panel bounds
        int px = x - w / 2;
        int py = y - h;
        px = Math.max(4, Math.min(px, panelWidth  - w - 4));
        py = Math.max(4, py);

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        // Shadow
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(px + 3, py + 4, w, h - ARROW_H, ARC, ARC);

        // Body gradient
        Color top  = new Color(28, 32, 55, 230);
        Color bot  = new Color(16, 18, 34, 245);
        g.setPaint(new GradientPaint(px, py, top, px, py + h, bot));
        g.fillRoundRect(px, py, w, h - ARROW_H, ARC, ARC);

        // Color accent bar on left side
        g.setColor(barColor != null ? barColor : new Color(0x00B5AD));
        g.fillRoundRect(px, py, 4, h - ARROW_H, ARC, ARC);
        g.fillRect(px, py + ARC / 2, 4, h - ARROW_H - ARC);

        // Glass rim
        g.setStroke(new BasicStroke(0.9f));
        g.setColor(new Color(140, 200, 255, 120));
        g.drawRoundRect(px, py, w - 1, h - ARROW_H - 1, ARC, ARC);

        // Highlight shine
        g.setColor(new Color(255, 255, 255, 35));
        g.fillRoundRect(px + 2, py + 2, w - 4, (h - ARROW_H) / 2 - 2, ARC - 2, ARC - 2);

        // Arrow tip
        int ax = px + w / 2;
        int ay = py + h - ARROW_H;
        Polygon arrow = new Polygon(
            new int[]{ ax - 7, ax + 7, ax },
            new int[]{ ay,     ay,     ay + ARROW_H }, 3);
        g.setColor(bot);
        g.fillPolygon(arrow);
        g.setColor(new Color(140, 200, 255, 80));
        g.setStroke(new BasicStroke(0.8f));
        g.drawLine(ax - 7, ay, ax, ay + ARROW_H);
        g.drawLine(ax + 7, ay, ax, ay + ARROW_H);

        // Text – line 1 (title)
        g.setFont(titleFont);
        g.setColor(new Color(180, 210, 255, 220));
        g.drawString(line1, px + PAD_H, py + PAD_V + fmT.getAscent());

        // Text – line 2 (value, larger + colored)
        g.setFont(valueFont);
        g.setColor(barColor != null ? barColor.brighter() : new Color(0x00E8E0));
        g.drawString(line2, px + PAD_H,
                py + PAD_V + fmT.getHeight() + 2 + fmV.getAscent());

        g.dispose();
    }
}
