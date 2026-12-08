package com.dan.fpiechart;

import java.awt.*;

/**
 * Glas-Popup fuer FPieChart Hover-Anzeige.
 * Identisches Overlay-Prinzip wie FBarChartPopup.
 */
class FPieChartPopup {

    private int    x, y;
    private String sliceName;
    private double value;
    private double percent;
    private Color  sliceColor;

    private float  alpha      = 0f;
    private float  targetAlpha = 0f;
    private static final float FADE_SPEED = 0.13f;

    private static final int ARC    = 12;
    private static final int PAD_H  = 12;
    private static final int PAD_V  = 8;
    private static final int ARROW  = 7;

    private final Font titleFont = new Font("SansSerif", Font.BOLD,  11);
    private final Font valueFont = new Font("SansSerif", Font.PLAIN, 11);

    void show(int x, int y, String name, double value, double percent, Color color) {
        this.x          = x;
        this.y          = y;
        this.sliceName  = name;
        this.value      = value;
        this.percent    = percent;
        this.sliceColor = color;
        this.targetAlpha = 1f;
    }

    void hide() {
        targetAlpha = 0f;
    }

    boolean tick() {
        float old = alpha;
        alpha += (targetAlpha - alpha) * FADE_SPEED;
        if (Math.abs(alpha - targetAlpha) < 0.005f) alpha = targetAlpha;
        return Math.abs(alpha - old) > 0.002f;
    }

    boolean isVisible() { return alpha > 0.01f; }

    void paint(Graphics2D g2, int panelW, int panelH) {
        if (alpha < 0.01f) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        FontMetrics fmT = g.getFontMetrics(titleFont);
        FontMetrics fmV = g.getFontMetrics(valueFont);

        String line1 = sliceName;
        String line2 = String.format("%.2f  (%.1f%%)", value, percent);

        int w = Math.max(fmT.stringWidth(line1), fmV.stringWidth(line2)) + PAD_H * 2 + 6;
        int h = PAD_V + fmT.getHeight() + 2 + fmV.getHeight() + PAD_V + ARROW;

        int px = x - w / 2;
        int py = y - h - 4;
        px = Math.max(4, Math.min(px, panelW - w - 4));
        py = Math.max(4, py);

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        // Shadow
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(px + 3, py + 4, w, h - ARROW, ARC, ARC);

        // Body
        g.setPaint(new GradientPaint(px, py, new Color(28, 32, 55, 235),
                                     px, py + h, new Color(16, 18, 34, 248)));
        g.fillRoundRect(px, py, w, h - ARROW, ARC, ARC);

        // Color accent bar left
        Color ac = sliceColor != null ? sliceColor : new Color(0x00B5AD);
        g.setColor(ac);
        g.fillRoundRect(px, py, 4, h - ARROW, ARC, ARC);
        g.fillRect(px, py + ARC / 2, 4, h - ARROW - ARC);

        // Rim
        g.setStroke(new BasicStroke(0.9f));
        g.setColor(new Color(140, 200, 255, 120));
        g.drawRoundRect(px, py, w - 1, h - ARROW - 1, ARC, ARC);

        // Shine
        g.setColor(new Color(255, 255, 255, 30));
        g.fillRoundRect(px + 2, py + 2, w - 4, (h - ARROW) / 2 - 2, ARC - 2, ARC - 2);

        // Arrow
        int ax = px + w / 2;
        int ay = py + h - ARROW;
        Polygon arr = new Polygon(new int[]{ax-7, ax+7, ax}, new int[]{ay, ay, ay+ARROW}, 3);
        g.setColor(new Color(16, 18, 34, 248));
        g.fillPolygon(arr);
        g.setColor(new Color(140, 200, 255, 70));
        g.setStroke(new BasicStroke(0.8f));
        g.drawLine(ax-7, ay, ax, ay+ARROW);
        g.drawLine(ax+7, ay, ax, ay+ARROW);

        // Text line 1
        g.setFont(titleFont);
        g.setColor(new Color(180, 210, 255, 220));
        g.drawString(line1, px + PAD_H, py + PAD_V + fmT.getAscent());

        // Text line 2
        g.setFont(valueFont);
        g.setColor(ac.brighter());
        g.drawString(line2, px + PAD_H, py + PAD_V + fmT.getHeight() + 2 + fmV.getAscent());

        g.dispose();
    }
}
