package com.dan.flinechart;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Glas-Legende fuer FLineChart – identischer Stil wie FBarChartLegend / FPieChartLegend.
 */
public class FLineChartLegend extends JPanel {

    private FLineChartModel model;

    public Color legendBackground = new Color(20, 22, 35, 200);
    public Color rimColor         = new Color(140, 200, 255, 120);
    public Color textColor        = new Color(200, 220, 255, 230);
    public Font  legendFont       = new Font("SansSerif", Font.PLAIN, 11);
    public int   capsuleArc       = 10;
    public int   capsulePadH      = 8;
    public int   capsulePadV      = 4;
    public int   gap              = 6;
    public int   padding          = 8;

    public FLineChartLegend() {
        setOpaque(false);
        setPreferredSize(new Dimension(0, 36));
    }

    public void setModel(FLineChartModel model) { this.model = model; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        if (model == null) return;
        List<FLineChartSeries> series = model.getSeries();
        if (series.isEmpty()) return;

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
        int x  = padding;
        int cy = getHeight() / 2;

        for (FLineChartSeries s : series) {
            String label = s.getName();
            int swatchW = 20; // Liniensymbol statt Dot
            int capW    = capsulePadH + swatchW + 4 + fm.stringWidth(label) + capsulePadH;
            int capH    = fm.getHeight() + capsulePadV * 2;
            int cy2     = cy - capH / 2;

            Color base = s.getColor();
            g2.setPaint(new GradientPaint(x, cy2, base, x, cy2+capH, base.darker().darker()));
            g2.fillRoundRect(x, cy2, capW, capH, capsuleArc, capsuleArc);

            g2.setColor(rimColor);
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(x, cy2, capW-1, capH-1, capsuleArc, capsuleArc);

            g2.setColor(new Color(255,255,255,55));
            g2.fillRoundRect(x+2, cy2+2, capW-4, capH/2-2, capsuleArc-2, capsuleArc-2);

            // Liniensymbol mit Punkt in der Mitte
            int sx  = x + capsulePadH;
            int lcy = cy;
            g2.setColor(new Color(255,255,255,200));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(sx, lcy, sx+swatchW, lcy);
            g2.setColor(base.brighter());
            g2.fillOval(sx+swatchW/2-3, lcy-3, 6, 6);
            g2.setColor(new Color(255,255,255,200));
            g2.fillOval(sx+swatchW/2-1, lcy-1, 2, 2);

            g2.setColor(textColor);
            g2.setFont(legendFont);
            g2.drawString(label, sx+swatchW+4, cy2+capsulePadV+fm.getAscent());

            x += capW + gap;
        }
        g2.dispose();
    }
}
