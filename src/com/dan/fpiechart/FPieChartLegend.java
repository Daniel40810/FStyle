package com.dan.fpiechart;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Glas-Legende fuer FPieChart.
 * Identischer Stil wie FBarChartLegend: eine Glas-Kapsel pro Slice.
 */
public class FPieChartLegend extends JPanel {

    private FPieChartModel model;

    public Color legendBackground = new Color(20, 22, 35, 200);
    public Color rimColor         = new Color(140, 200, 255, 120);
    public Color textColor        = new Color(200, 220, 255, 230);
    public Font  legendFont       = new Font("SansSerif", Font.PLAIN, 11);
    public int   capsuleArc       = 10;
    public int   capsulePadH      = 8;
    public int   capsulePadV      = 4;
    public int   gap              = 6;
    public int   padding          = 8;
    public boolean showPercent    = true;

    public FPieChartLegend() {
        setOpaque(false);
        setPreferredSize(new Dimension(0, 36));
    }

    public void setModel(FPieChartModel model) { this.model = model; repaint(); }

    public boolean isShowPercent()           { return showPercent; }
    public void    setShowPercent(boolean b) { showPercent = b; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        if (model == null) return;
        List<FPieChartSlice> slices = model.getSlices();
        if (slices.isEmpty()) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        g2.setColor(legendBackground);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        g2.setColor(rimColor);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 12, 12);

        g2.setFont(legendFont);
        FontMetrics fm = g2.getFontMetrics();
        double total = model.getTotal();

        int x  = padding;
        int cy = getHeight() / 2;

        for (FPieChartSlice sl : slices) {
            String label = showPercent
                    ? sl.getName() + String.format("  %.1f%%", sl.getValue() / total * 100)
                    : sl.getName();
            int textW = fm.stringWidth(label);
            int swatchW = 12;
            int capW = capsulePadH + swatchW + 4 + textW + capsulePadH;
            int capH = fm.getHeight() + capsulePadV * 2;
            int cy2  = cy - capH / 2;

            Color base = sl.getColor();
            g2.setPaint(new GradientPaint(x, cy2, base, x, cy2 + capH, base.darker().darker()));
            g2.fillRoundRect(x, cy2, capW, capH, capsuleArc, capsuleArc);

            g2.setColor(rimColor);
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(x, cy2, capW-1, capH-1, capsuleArc, capsuleArc);

            g2.setColor(new Color(255, 255, 255, 55));
            g2.fillRoundRect(x+2, cy2+2, capW-4, capH/2-2, capsuleArc-2, capsuleArc-2);

            int sx = x + capsulePadH;
            int sy = cy - swatchW / 2;
            g2.setColor(new Color(255,255,255,180));
            g2.fillOval(sx, sy, swatchW, swatchW);
            g2.setColor(base.brighter());
            g2.fillOval(sx+2, sy+2, swatchW-4, swatchW-4);

            g2.setColor(textColor);
            g2.drawString(label, sx + swatchW + 4, cy2 + capsulePadV + fm.getAscent());

            x += capW + gap;
        }
        g2.dispose();
    }
}
