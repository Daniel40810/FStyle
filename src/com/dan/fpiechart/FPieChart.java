package com.dan.fpiechart;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.List;

/**
 * FPieChart - Glas-Donut-Chart im ReagenzglasBar-Stil.
 *
 * Features:
 *  - Donut-Form mit konfigurierbarer Lochgroesse (innerRadiusRatio)
 *  - Sequenziell animiertes Einfahren: Segmente erscheinen eines nach dem anderen
 *  - Hover: Segment explodiert leicht nach aussen + Glas-Popup
 *  - Glas-Rim, Shine-Stripe, Schatten pro Segment
 *  - Zentrum: Titel + Gesamt-Summe
 *  - setModel() fuer Datensatz-Wechsel
 */
public class FPieChart extends JPanel {

    // ── Public style properties ──────────────────────────────────────────────
    public Color   backgroundDark   = new Color(14, 16, 28);
    public Color   glassRim         = new Color(140, 200, 255, 80);
    public Color   centerTextColor  = new Color(200, 220, 255, 220);
    public Color   centerSubColor   = new Color(140, 170, 220, 160);
    public Font    centerTitleFont  = new Font("SansSerif", Font.BOLD,  15);
    public Font    centerSubFont    = new Font("SansSerif", Font.PLAIN, 11);
    public Font    sliceLabelFont   = new Font("SansSerif", Font.BOLD,  11);
    public Color   sliceLabelColor  = new Color(230, 240, 255, 230);

    public float   innerRadiusRatio = 0.42f;  // 0 = Pie, 0.42 = Donut
    public float   explodeOffset    = 10f;    // Pixel Aussenverschiebung bei Hover
    public float   gapAngle         = 1.2f;   // Grad Luft zwischen Segmenten
    public boolean showSliceLabels  = true;   // Prozent-Label auf Segment
    public boolean animated         = true;
    public float   animationSpeed   = 0.07f;
    public float   overshootFactor  = 0.08f;

    // ── Internal state ───────────────────────────────────────────────────────
    private FPieChartModel model;

    // Per-slice animation [0..1+overshoot]
    private float[] displayFill;
    private float[] targetFill;
    private int     animSeq = 0;          // aktuell animierender Slice-Index

    // Hover
    private int     hoveredSlice  = -1;
    private float[] hoverOffset;          // aktueller Explode-Abstand in Px

    private final FPieChartPopup popup = new FPieChartPopup();
    private Timer animTimer;

    // Hit-cache: pro Slice der Arc (rebuilt per paint)
    private Arc2D.Double[] sliceArcs;
    private double[]       sliceAngles;   // Start-Winkel jedes Slice
    private double[]       sliceSweeps;   // Sweep-Winkel jedes Slice (ungekuerzt)

    // ── Constructor ──────────────────────────────────────────────────────────
    public FPieChart() {
        setOpaque(true);
        setBackground(backgroundDark);
        setPreferredSize(new Dimension(480, 380));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)  { handleHover(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e) { hoveredSlice = -1; popup.hide(); repaint(); }
        };
        addMouseMotionListener(ma);
        addMouseListener(ma);

        animTimer = new Timer(16, e -> {
            boolean dirty = false;
            if (animated && displayFill != null) dirty |= tickAnimation();
            dirty |= tickHover();
            dirty |= popup.tick();
            if (dirty) repaint();
        });
        animTimer.start();
    }

    // ── Model ────────────────────────────────────────────────────────────────
    public FPieChartModel getModel() { return model; }

    public void setModel(FPieChartModel model) {
        this.model = model;
        rebuildArrays();
        repaint();
    }

    private void rebuildArrays() {
        if (model == null) { displayFill = null; targetFill = null; hoverOffset = null; return; }
        int n = model.getSlices().size();
        displayFill  = new float[n];
        targetFill   = new float[n];
        hoverOffset  = new float[n];
        sliceArcs    = new Arc2D.Double[n];
        sliceAngles  = new double[n];
        sliceSweeps  = new double[n];
        animSeq = 0;
        if (animated) {
            triggerNext();
        } else {
            for (int i = 0; i < n; i++) { displayFill[i] = 1f; targetFill[i] = 1f; }
        }
    }

    private void triggerNext() {
        if (displayFill == null || animSeq >= displayFill.length) return;
        targetFill[animSeq] = 1f + overshootFactor;
    }

    // ── Animation ────────────────────────────────────────────────────────────
    private boolean tickAnimation() {
        if (displayFill == null) return false;
        boolean changed = false;
        int n = displayFill.length;
        for (int i = 0; i < n; i++) {
            if (targetFill[i] == 0f) continue;
            float cur  = displayFill[i];
            float tgt  = targetFill[i];
            float next = cur + (tgt - cur) * animationSpeed;
            if (Math.abs(next - tgt) < 0.004f) next = tgt;
            if (next != cur) { displayFill[i] = next; changed = true; }

            // Overshoot erreicht -> settle
            if (next >= tgt && tgt > 1.0f) targetFill[i] = 1.0f;

            // Fully settled -> trigger next
            if (i == animSeq && Math.abs(next - 1.0f) < 0.005f && targetFill[i] == 1.0f) {
                displayFill[i] = 1.0f;
                animSeq++;
                triggerNext();
            }
        }
        return changed;
    }

    private boolean tickHover() {
        if (hoverOffset == null) return false;
        boolean changed = false;
        for (int i = 0; i < hoverOffset.length; i++) {
            float target = (i == hoveredSlice) ? explodeOffset : 0f;
            float cur    = hoverOffset[i];
            float next   = cur + (target - cur) * 0.15f;
            if (Math.abs(next - target) < 0.3f) next = target;
            if (next != cur) { hoverOffset[i] = next; changed = true; }
        }
        return changed;
    }

    // ── Painting ─────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        int W = getWidth(), H = getHeight();

        // Background
        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, W, H);

        // Outer glass rim
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(0, 0, W-1, H-1);

        // Inner top glow
        g2.setPaint(new GradientPaint(0,0, new Color(100,160,255,18), 0, H/3, new Color(0,0,0,0)));
        g2.fillRect(0, 0, W, H/3);

        if (model == null || model.getSlices().isEmpty()) {
            g2.setColor(centerSubColor);
            g2.setFont(centerSubFont);
            String msg = "Kein Modell – chart.setModel(model) aufrufen";
            g2.drawString(msg, (W - g2.getFontMetrics().stringWidth(msg))/2, H/2);
            g2.dispose(); return;
        }

        paintPie(g2, W, H);
        popup.paint(g2, W, H);
        g2.dispose();
    }

    private void paintPie(Graphics2D g2, int W, int H) {
        List<FPieChartSlice> slices = model.getSlices();
        int n = slices.size();
        double total = model.getTotal();

        // Chart area
        int pad    = 36;
        int size   = Math.min(W, H) - pad * 2;
        int cx     = W / 2;
        int cy     = H / 2;
        double r   = size / 2.0;
        double ri  = r * innerRadiusRatio;

        // Precompute angles
        double startAngle = -90.0;
        for (int i = 0; i < n; i++) {
            double pct    = slices.get(i).getValue() / total;
            double fill   = (displayFill != null && i < displayFill.length)
                            ? Math.min(displayFill[i], 1.0) : 1.0;
            double sweep  = pct * 360.0;
            sliceAngles[i] = startAngle;
            sliceSweeps[i] = sweep;
            startAngle += sweep * fill + gapAngle;
        }

        // Draw slices (back to front – hovered last)
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n; i++) {
                if (pass == 0 && i == hoveredSlice) continue;
                if (pass == 1 && i != hoveredSlice) continue;

                double fill  = (displayFill != null && i < displayFill.length)
                               ? Math.min(displayFill[i], 1.0) : 1.0;
                if (fill < 0.005) continue;

                double sweep = sliceSweeps[i] * fill;
                double mid   = Math.toRadians(sliceAngles[i] + sweep / 2.0);

                // Explode offset
                float ex = (hoverOffset != null && i < hoverOffset.length) ? hoverOffset[i] : 0f;
                int ox = (int)(Math.cos(mid) * ex);
                int oy = (int)(Math.sin(mid) * ex);

                Color base = slices.get(i).getColor();
                paintSlice(g2, cx+ox, cy+oy, r, ri,
                           sliceAngles[i], sweep, base, i == hoveredSlice);

                // Slice label
                if (showSliceLabels && fill >= 0.98 && sweep > 14) {
                    double labelR = (r + ri) / 2.0;
                    int lx = (int)(cx + ox + Math.cos(mid) * labelR);
                    int ly = (int)(cy + oy + Math.sin(mid) * labelR);
                    String pct = String.format("%.1f%%", slices.get(i).getValue() / total * 100);
                    g2.setFont(sliceLabelFont);
                    FontMetrics fm = g2.getFontMetrics();
                    int tw = fm.stringWidth(pct);
                    // Text shadow
                    g2.setColor(new Color(0,0,0,140));
                    g2.drawString(pct, lx - tw/2 + 1, ly + fm.getAscent()/2 + 1);
                    g2.setColor(sliceLabelColor);
                    g2.drawString(pct, lx - tw/2, ly + fm.getAscent()/2);
                }

                if (sliceArcs != null && i < sliceArcs.length) {
                    sliceArcs[i] = new Arc2D.Double(cx-r+ox, cy-r+oy,
                            r*2, r*2, -sliceAngles[i] - sweep, sweep,
                            Arc2D.PIE);
                }
            }
        }

        paintCenter(g2, cx, cy, ri);
    }

    private void paintSlice(Graphics2D g2, int cx, int cy, double r, double ri,
                             double startDeg, double sweepDeg, Color base, boolean hovered) {
        // We paint as a full pie arc then punch the hole via Area subtraction
        Arc2D.Double outer = new Arc2D.Double(cx-r, cy-r, r*2, r*2,
                                              -startDeg, -sweepDeg, Arc2D.PIE);

        // 1. Shadow
        Graphics2D sg = (Graphics2D) g2.create();
        sg.translate(3, 4);
        sg.setColor(new Color(0,0,0,70));
        sg.fill(outer);
        sg.dispose();

        // 2. Gradient fill (outer arc as pie, will be masked by donut hole)
        Area donut = new Area(outer);
        if (ri > 1) {
            Ellipse2D.Double hole = new Ellipse2D.Double(cx-ri, cy-ri, ri*2, ri*2);
            donut.subtract(new Area(hole));
        }

        Color light = hovered ? base.brighter() : blend(base, Color.WHITE, 0.15f);
        Color dark  = blend(base, Color.BLACK, 0.45f);
        // Gradient along the arc's midpoint angle
        double mid   = Math.toRadians(startDeg + sweepDeg/2.0);
        double gx1   = cx - Math.cos(mid) * r * 0.5;
        double gy1   = cy - Math.sin(mid) * r * 0.5;
        double gx2   = cx + Math.cos(mid) * r * 0.5;
        double gy2   = cy + Math.sin(mid) * r * 0.5;
        g2.setPaint(new GradientPaint((float)gx1,(float)gy1, light,
                                      (float)gx2,(float)gy2, dark));
        g2.fill(donut);

        // 3. Shine stripe – inner arc edge band
        if (ri > 1 && sweepDeg > 5) {
            double shineR = ri + (r - ri) * 0.28;
            Area shineArea = new Area(outer);
            shineArea.subtract(new Area(
                new Ellipse2D.Double(cx-shineR, cy-shineR, shineR*2, shineR*2)));
            shineArea.subtract(new Area(new Ellipse2D.Double(cx-ri, cy-ri, ri*2, ri*2)));
            g2.setColor(new Color(255,255,255, hovered ? 55 : 38));
            g2.fill(shineArea);
        }

        // 4. Rim (outer edge)
        g2.setColor(new Color(140, 200, 255, hovered ? 140 : 80));
        g2.setStroke(new BasicStroke(hovered ? 1.4f : 0.9f));
        g2.draw(donut);
    }

    private void paintCenter(Graphics2D g2, int cx, int cy, double ri) {
        if (ri < 10) return;
        int r = (int) ri;

        // Center disc background
        g2.setPaint(new GradientPaint(cx-r, cy-r, new Color(22,26,45,240),
                                      cx+r, cy+r, new Color(12,14,26,240)));
        g2.fillOval(cx-r, cy-r, r*2, r*2);

        // Center glass rim
        g2.setColor(new Color(140,200,255,60));
        g2.setStroke(new BasicStroke(1f));
        g2.drawOval(cx-r, cy-r, r*2, r*2);

        // Center shine
        g2.setColor(new Color(255,255,255,22));
        g2.fillArc(cx-r+2, cy-r+2, r*2-4, r*2-4, 20, 150);

        if (model == null) return;
        // Title
        g2.setFont(centerTitleFont);
        g2.setColor(centerTextColor);
        String title = model.getTitle();
        FontMetrics fmT = g2.getFontMetrics();
        int tw = fmT.stringWidth(title);
        if (tw < r * 1.6) g2.drawString(title, cx - tw/2, cy - 2);

        // Total
        g2.setFont(centerSubFont);
        g2.setColor(centerSubColor);
        String sub = formatValue(model.getTotal());
        FontMetrics fmS = g2.getFontMetrics();
        int sw = fmS.stringWidth(sub);
        if (sw < r * 1.6) g2.drawString(sub, cx - sw/2, cy + fmS.getAscent() + 2);
    }

    // ── Hover hit-test ────────────────────────────────────────────────────────
    private void handleHover(int mx, int my) {
        if (model == null || sliceArcs == null) return;
        List<FPieChartSlice> slices = model.getSlices();
        double total = model.getTotal();
        int W = getWidth(), H = getHeight();
        int cx = W/2, cy = H/2;

        int hit = -1;
        for (int i = 0; i < sliceArcs.length; i++) {
            if (sliceArcs[i] != null && sliceArcs[i].contains(mx, my)) { hit = i; break; }
        }
        if (hit != hoveredSlice) {
            hoveredSlice = hit;
            if (hit >= 0 && hit < slices.size()) {
                FPieChartSlice sl = slices.get(hit);
                double pct = sl.getValue() / total * 100;
                double fill = (displayFill != null && hit < displayFill.length)
                              ? Math.min(displayFill[hit], 1.0) : 1.0;
                double mid = Math.toRadians(sliceAngles[hit] + sliceSweeps[hit] * fill / 2.0);
                double r   = Math.min(W, H) / 2.0 - 36;
                double ri  = r * innerRadiusRatio;
                double lr  = (r * 0.85);
                int px = (int)(cx + Math.cos(mid) * lr);
                int py = (int)(cy + Math.sin(mid) * lr);
                popup.show(px, py, sl.getName(), sl.getValue(), pct, sl.getColor());
            } else {
                popup.hide();
            }
            repaint();
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private static Color blend(Color a, Color b, float t) {
        return new Color(
            clamp((int)(a.getRed()   + (b.getRed()   - a.getRed())   * t)),
            clamp((int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t)),
            clamp((int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t)));
    }
    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static String formatValue(double v) {
        if (v == (long)v) return String.valueOf((long)v);
        return String.format("%.1f", v);
    }

    // ── JavaBean accessors ────────────────────────────────────────────────────
    public boolean isAnimated()               { return animated; }
    public void    setAnimated(boolean b)     { animated = b; if (!b && animTimer.isRunning()) animTimer.stop(); else if (b && !animTimer.isRunning()) animTimer.start(); }

    public float  getInnerRadiusRatio()       { return innerRadiusRatio; }
    public void   setInnerRadiusRatio(float v){ innerRadiusRatio = Math.max(0f, Math.min(0.85f, v)); repaint(); }

    public float  getExplodeOffset()          { return explodeOffset; }
    public void   setExplodeOffset(float v)   { explodeOffset = Math.max(0f, v); }

    public float  getGapAngle()               { return gapAngle; }
    public void   setGapAngle(float v)        { gapAngle = Math.max(0f, Math.min(5f, v)); repaint(); }

    public boolean isShowSliceLabels()        { return showSliceLabels; }
    public void    setShowSliceLabels(boolean b){ showSliceLabels = b; repaint(); }

    public float  getAnimationSpeed()         { return animationSpeed; }
    public void   setAnimationSpeed(float v)  { animationSpeed = Math.max(0.01f, Math.min(0.3f, v)); }

    public Color  getBackgroundDark()         { return backgroundDark; }
    public void   setBackgroundDark(Color c)  { backgroundDark = c; repaint(); }

    public Color  getCenterTextColor()        { return centerTextColor; }
    public void   setCenterTextColor(Color c) { centerTextColor = c; repaint(); }

    public void setColorScheme(Color top, Color bottom) {
        backgroundDark = blend(top, Color.BLACK, 0.88f);
        glassRim       = new Color(top.getRed(), top.getGreen(), top.getBlue(), 80);
        repaint();
    }
}
