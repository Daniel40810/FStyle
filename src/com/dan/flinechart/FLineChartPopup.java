package com.dan.flinechart;

import java.awt.*;

/**
 * Glas-Popup fuer FLineChart Crosshair-Hover.
 * Zeigt alle Series-Werte fuer die aktuell angesteuerte X-Kategorie.
 */
class FLineChartPopup {

    private int      x, y;
    private String   categoryName;
    private String[] seriesNames;
    private double[] values;
    private Color[]  colors;

    private float alpha      = 0f;
    private float targetAlpha = 0f;
    private static final float FADE = 0.13f;

    private static final int ARC   = 12;
    private static final int PAD_H = 12;
    private static final int PAD_V = 8;
    private static final int ARROW = 7;
    private static final int LINE_GAP = 3;

    private final Font titleFont = new Font("SansSerif", Font.BOLD,  11);
    private final Font valueFont = new Font("SansSerif", Font.PLAIN, 11);

    void show(int x, int y, String catName,
              String[] seriesNames, double[] values, Color[] colors) {
        this.x            = x;
        this.y            = y;
        this.categoryName = catName;
        this.seriesNames  = seriesNames;
        this.values       = values;
        this.colors       = colors;
        this.targetAlpha  = 1f;
    }

    void hide()          { targetAlpha = 0f; }
    boolean isVisible()  { return alpha > 0.01f; }

    boolean tick() {
        float old = alpha;
        alpha += (targetAlpha - alpha) * FADE;
        if (Math.abs(alpha - targetAlpha) < 0.005f) alpha = targetAlpha;
        return Math.abs(alpha - old) > 0.002f;
    }

    void paint(Graphics2D g2, int panelW, int panelH) {
        if (alpha < 0.01f || seriesNames == null) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        FontMetrics fmT = g.getFontMetrics(titleFont);
        FontMetrics fmV = g.getFontMetrics(valueFont);

        // Measure content
        int contentW = fmT.stringWidth(categoryName);
        for (int i = 0; i < seriesNames.length; i++) {
            String row = seriesNames[i] + ": " + formatVal(values[i]);
            contentW = Math.max(contentW, fmV.stringWidth(row) + 14);
        }
        int w  = contentW + PAD_H * 2;
        int h  = PAD_V + fmT.getHeight() + LINE_GAP
               + seriesNames.length * (fmV.getHeight() + LINE_GAP)
               + PAD_V + ARROW;

        int px = x - w / 2;
        int py = y - h - 6;
        px = Math.max(4, Math.min(px, panelW - w - 4));
        py = Math.max(4, py);

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        // Shadow
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(px+3, py+4, w, h-ARROW, ARC, ARC);

        // Body
        g.setPaint(new GradientPaint(px, py, new Color(28,32,55,238),
                                     px, py+h, new Color(14,16,30,248)));
        g.fillRoundRect(px, py, w, h-ARROW, ARC, ARC);

        // Rim
        g.setColor(new Color(140,200,255,120));
        g.setStroke(new BasicStroke(0.9f));
        g.drawRoundRect(px, py, w-1, h-ARROW-1, ARC, ARC);

        // Shine
        g.setColor(new Color(255,255,255,28));
        g.fillRoundRect(px+2, py+2, w-4, (h-ARROW)/2-2, ARC-2, ARC-2);

        // Arrow
        int ax = px+w/2;
        int ay = py+h-ARROW;
        Polygon arr = new Polygon(new int[]{ax-7,ax+7,ax}, new int[]{ay,ay,ay+ARROW}, 3);
        g.setColor(new Color(14,16,30,248));
        g.fillPolygon(arr);
        g.setColor(new Color(140,200,255,70));
        g.setStroke(new BasicStroke(0.7f));
        g.drawLine(ax-7,ay,ax,ay+ARROW);
        g.drawLine(ax+7,ay,ax,ay+ARROW);

        // Title – category name
        g.setFont(titleFont);
        g.setColor(new Color(180,210,255,220));
        g.drawString(categoryName, px+PAD_H, py+PAD_V+fmT.getAscent());

        // Separator line
        int sepY = py+PAD_V+fmT.getHeight()+LINE_GAP-2;
        g.setColor(new Color(140,200,255,40));
        g.drawLine(px+PAD_H, sepY, px+w-PAD_H, sepY);

        // Series rows
        int rowY = sepY + LINE_GAP + fmV.getAscent();
        for (int i = 0; i < seriesNames.length; i++) {
            Color sc = (colors != null && i < colors.length) ? colors[i] : new Color(0x00B5AD);
            // Dot
            g.setColor(sc);
            g.fillOval(px+PAD_H, rowY-7, 7, 7);
            g.setColor(new Color(255,255,255,120));
            g.fillOval(px+PAD_H+1, rowY-6, 3, 3);
            // Label + value
            g.setFont(valueFont);
            g.setColor(new Color(180,205,240,200));
            g.drawString(seriesNames[i] + ":", px+PAD_H+11, rowY);
            g.setColor(sc.brighter());
            String val = formatVal(values[i]);
            g.drawString(val, px+w-PAD_H-fmV.stringWidth(val), rowY);
            rowY += fmV.getHeight() + LINE_GAP;
        }

        g.dispose();
    }

    private static String formatVal(double v) {
        if (v == (long)v) return String.valueOf((long)v);
        return String.format("%.2f", v);
    }
}
