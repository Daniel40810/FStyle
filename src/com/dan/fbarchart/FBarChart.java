package com.dan.fbarchart;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

/**
 * FBarChart – Glas-BarChart im ReagenzglasBar-Stil.
 *
 * Features:
 *  - Beliebig viele Datasets (Gruppen-Balken nebeneinander)
 *  - Sequenziell animiertes Einfahren (Balken für Balken, Dataset für Dataset)
 *  - Custom Glas-Popup bei Hover (Kategorie + Dataset + Wert)
 *  - FScrollBar bei Overflow
 *  - Farbige Glas-Legende (FBarChartLegend)
 *  - setModel() für Datensatz-Wechsel (z.B. via FComboBox)
 *
 * Verwendung:
 *   FBarChart chart = new FBarChart();
 *   chart.setModel(myModel);
 */
public class FBarChart extends JPanel {

    // ── Public style properties ──────────────────────────────────────────────
    public Color  backgroundDark    = new Color(14, 16, 28);
    public Color  glassRim          = new Color(140, 200, 255, 80);
    public Color  gridColor         = new Color(255, 255, 255, 18);
    public Color  axisColor         = new Color(180, 200, 255, 90);
    public Color  labelColor        = new Color(160, 185, 220, 200);
    public Color  valueLabelColor   = new Color(220, 235, 255, 200);
    public Font   axisFont          = new Font("SansSerif", Font.PLAIN, 10);
    public Font   valueFont         = new Font("SansSerif", Font.BOLD,  10);

    public float  barArcRatio       = 0.25f;   // Rundung 0..1
    public float  groupSpacing      = 0.35f;   // Lücke zwischen Gruppen 0..1
    public float  barSpacing        = 0.08f;   // Lücke zwischen Balken in Gruppe
    public boolean showGrid         = true;
    public boolean showValues       = true;
    public boolean animated         = true;
    public float  animationSpeed    = 0.08f;   // Easing 0.01..0.3
    public float  overshootFactor   = 0.12f;
    public int    scrollStepPx      = 40;
    public int    yGridLines        = 5;
    public int    leftMargin        = 52;
    public int    rightMargin       = 12;
    public int    topMargin         = 20;
    public int    bottomMargin      = 36;

    // ── Internal state ───────────────────────────────────────────────────────
    private FBarChartModel model;

    // Per-bar animation: displayFill[dataset][category]
    private float[][]  displayFill;
    private float[][]  targetFill;
    private boolean    inOvershoot   = false;
    private int        animSeqDs     = 0;   // which dataset is currently animating
    private int        animSeqCat    = 0;   // which category within that dataset

    private Timer      animTimer;
    private final FBarChartPopup popup = new FBarChartPopup();

    // Scrolling
    private int        scrollOffsetX = 0;

    // Hit-test cache (rebuilt every paint)
    private final List<BarHit> hitBoxes = new ArrayList<>();

    private static class BarHit {
        Rectangle rect;
        int dsIndex, catIndex;
        BarHit(Rectangle r, int d, int c) { rect=r; dsIndex=d; catIndex=c; }
    }

    // ── Constructor ──────────────────────────────────────────────────────────
    public FBarChart() {
        setOpaque(true);
        setBackground(backgroundDark);
        setPreferredSize(new Dimension(600, 380));

        // Mouse hover for popup
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)  { handleHover(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e) { popup.hide(); repaint(); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                scrollOffsetX -= (int)(e.getPreciseWheelRotation() * scrollStepPx);
                clampScroll();
                repaint();
            }
        };
        addMouseMotionListener(ma);
        addMouseListener(ma);
        addMouseWheelListener(ma);

        // Master animation timer (16 ms)
        animTimer = new Timer(16, e -> {
            boolean repaintNeeded = false;
            if (animated && displayFill != null) repaintNeeded |= tickAnimation();
            repaintNeeded |= popup.tick();
            if (repaintNeeded) repaint();
        });
        animTimer.start();
    }

    // ── Model ────────────────────────────────────────────────────────────────
    public FBarChartModel getModel() { return model; }

    public void setModel(FBarChartModel model) {
        this.model = model;
        scrollOffsetX = 0;
        rebuildAnimArrays();
        repaint();
    }

    private void rebuildAnimArrays() {
        if (model == null) { displayFill = null; targetFill = null; return; }
        int dsCount  = model.getDatasets().size();
        int catCount = model.getCategoryNames().length;
        displayFill  = new float[dsCount][catCount];
        targetFill   = new float[dsCount][catCount];
        // all bars start at 0, animate sequentially
        animSeqDs  = 0;
        animSeqCat = 0;
        if (animated) {
            // targets start at 0 – sequential trigger sets them
            triggerNextBar();
        } else {
            for (int d = 0; d < dsCount; d++)
                for (int c = 0; c < catCount; c++) {
                    targetFill[d][c]  = 1f;
                    displayFill[d][c] = 1f;
                }
        }
    }

    private void triggerNextBar() {
        if (model == null || displayFill == null) return;
        int dsCount  = model.getDatasets().size();
        int catCount = model.getCategoryNames().length;
        if (animSeqDs < dsCount && animSeqCat < catCount) {
            targetFill[animSeqDs][animSeqCat] = 1f + overshootFactor;
            inOvershoot = true;
        }
    }

    private boolean tickAnimation() {
        if (model == null || displayFill == null) return false;
        int dsCount  = model.getDatasets().size();
        int catCount = model.getCategoryNames().length;
        boolean changed = false;

        // Advance all bars that have been triggered (target > 0)
        for (int d = 0; d < dsCount; d++) {
            for (int c = 0; c < catCount; c++) {
                float t = targetFill[d][c];
                if (t == 0f) continue;
                float cur = displayFill[d][c];
                float next = cur + (t - cur) * animationSpeed;
                if (Math.abs(next - t) < 0.004f) next = t;
                if (next != cur) { displayFill[d][c] = next; changed = true; }

                // When overshoot bar reaches target → settle to 1.0 and trigger next
                if (next >= t && t > 1.0f) {
                    targetFill[d][c] = 1.0f;  // settle phase
                }
                // When settled bar is done → trigger next bar in sequence
                boolean isCurrentSeq = (d == animSeqDs && c == animSeqCat);
                if (isCurrentSeq && Math.abs(next - 1.0f) < 0.005f && targetFill[d][c] == 1.0f) {
                    displayFill[d][c] = 1.0f;
                    // advance sequence
                    animSeqCat++;
                    if (animSeqCat >= catCount) { animSeqCat = 0; animSeqDs++; }
                    triggerNextBar();
                }
            }
        }
        return changed;
    }

    // ── Scrolling ────────────────────────────────────────────────────────────
    private void clampScroll() {
        int maxScroll = Math.max(0, computeContentWidth() - (getWidth() - leftMargin - rightMargin));
        scrollOffsetX = Math.max(0, Math.min(scrollOffsetX, maxScroll));
    }

    private int computeContentWidth() {
        if (model == null) return 0;
        int cats = model.getCategoryNames().length;
        int ds   = model.getDatasets().size();
        if (cats == 0 || ds == 0) return 0;
        int availW = getWidth() - leftMargin - rightMargin;
        // Same formula as paint – estimate group width
        float catW = availW / (float) cats;
        return (int)(catW * cats);
    }

    // ── Painting ─────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,    RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        int W = getWidth(), H = getHeight();

        // Background
        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, W, H);

        // Glass rim border
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(0, 0, W - 1, H - 1);

        // Subtle inner glow top
        g2.setPaint(new GradientPaint(0, 0, new Color(100, 160, 255, 18), 0, H / 3, new Color(0,0,0,0)));
        g2.fillRect(0, 0, W, H / 3);

        if (model == null || model.getDatasets().isEmpty()) {
            g2.setColor(labelColor);
            g2.setFont(axisFont);
            String msg = "Kein Modell gesetzt – chart.setModel(model) aufrufen";
            int tw = g2.getFontMetrics().stringWidth(msg);
            g2.drawString(msg, (W - tw) / 2, H / 2);
            g2.dispose();
            return;
        }

        int chartX = leftMargin;
        int chartY = topMargin;
        int chartW = W - leftMargin - rightMargin;
        int chartH = H - topMargin - bottomMargin;

        paintGrid(g2, chartX, chartY, chartW, chartH);
        paintBars(g2, chartX, chartY, chartW, chartH);
        paintAxes(g2, chartX, chartY, chartW, chartH);
        paintScrollIndicator(g2, chartX, chartY + chartH + 4, chartW);

        // Popup on top
        popup.paint(g2, W, H);

        g2.dispose();
    }

    private void paintGrid(Graphics2D g2, int cx, int cy, int cw, int ch) {
        if (!showGrid) return;
        double maxVal = model.getMaxValue();
        g2.setColor(gridColor);
        g2.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{4, 4}, 0));
        for (int i = 0; i <= yGridLines; i++) {
            int gy = cy + ch - (int)(ch * i / (double) yGridLines);
            g2.drawLine(cx, gy, cx + cw, gy);
            // Y axis label
            double labelVal = maxVal * i / yGridLines;
            String lbl = formatValue(labelVal);
            g2.setFont(axisFont);
            g2.setColor(labelColor);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(lbl, cx - fm.stringWidth(lbl) - 4, gy + fm.getAscent() / 2 - 1);
            g2.setColor(gridColor);
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintBars(Graphics2D g2, int cx, int cy, int cw, int ch) {
        List<FBarChartDataset> datasets = model.getDatasets();
        String[] cats = model.getCategoryNames();
        int catCount = cats.length;
        int dsCount  = datasets.size();
        if (catCount == 0 || dsCount == 0) return;

        double maxVal = model.getMaxValue();
        float catW    = cw / (float) catCount;
        float groupW  = catW * (1f - groupSpacing);
        float barW    = (groupW - barSpacing * (dsCount - 1)) / dsCount;

        hitBoxes.clear();

        // Clip to chart area (hide scrolled content)
        Shape oldClip = g2.getClip();
        g2.setClip(cx, cy, cw, ch + bottomMargin);

        for (int c = 0; c < catCount; c++) {
            float groupX = cx + c * catW + catW * groupSpacing / 2f - scrollOffsetX;

            // Category label
            g2.setFont(axisFont);
            g2.setColor(labelColor);
            FontMetrics fm = g2.getFontMetrics();
            String catLabel = cats[c];
            int lx = (int)(groupX + groupW / 2) - fm.stringWidth(catLabel) / 2;
            g2.drawString(catLabel, lx, cy + ch + fm.getAscent() + 4);

            for (int d = 0; d < dsCount; d++) {
                FBarChartDataset ds = datasets.get(d);
                float fill = (displayFill != null && d < displayFill.length && c < displayFill[d].length)
                        ? Math.min(displayFill[d][c], 1.0f) : 1f;

                double rawVal = ds.getValue(c);
                int barH  = (int)(ch * (rawVal / maxVal) * fill);
                int barX  = (int)(groupX + d * (barW + barSpacing));
                int barY  = cy + ch - barH;
                int arc   = Math.max(2, (int)(barW * barArcRatio));

                if (barH < 2) continue;

                paintSingleBar(g2, barX, barY, (int)barW, barH, arc, ds.getColor());

                // Value label – outside (above bar) wenn Platz da, sonst innen oben
                if (showValues && fill >= 0.95f) {
                    g2.setFont(valueFont);
                    String vLabel = formatValue(rawVal);
                    FontMetrics vfm = g2.getFontMetrics();
                    int vlx = barX + ((int)barW - vfm.stringWidth(vLabel)) / 2;
                    int outsideY = barY - 3;
                    boolean fitsOutside = outsideY - vfm.getHeight() >= cy;
                    if (fitsOutside) {
                        // Außen oberhalb – normale Textfarbe
                        g2.setColor(valueLabelColor);
                        g2.drawString(vLabel, vlx, outsideY);
                    } else if (barH >= vfm.getHeight() + 6) {
                        // Innen oben – weißlich damit auf dem Balken lesbar
                        g2.setColor(new Color(255, 255, 255, 210));
                        g2.drawString(vLabel, vlx, barY + vfm.getAscent() + 4);
                    }
                    // Wenn Balken zu klein und kein Platz außen: kein Label (kein Abschneiden)
                }

                // Hit box (screen coords)
                hitBoxes.add(new BarHit(new Rectangle(barX, barY, (int)barW, barH), d, c));
            }
        }

        g2.setClip(oldClip);
    }

    private void paintSingleBar(Graphics2D g2, int bx, int by, int bw, int bh, int arc,
                                 Color base) {
        // 1. Shadow
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillRoundRect(bx + 2, by + 3, bw, bh, arc, arc);

        // 2. Gradient body
        Color light = base.brighter();
        Color dark  = blend(base, Color.BLACK, 0.45f);
        g2.setPaint(new GradientPaint(bx, by, light, bx, by + bh, dark));
        g2.fillRoundRect(bx, by, bw, bh, arc, arc);

        // 3. Highlight shine stripe (left third, top 55%)
        int shineW = Math.max(2, bw / 4);
        g2.setColor(new Color(255, 255, 255, 55));
        g2.fillRoundRect(bx + 2, by + 2, shineW, (int)(bh * 0.55), arc, arc);

        // 4. Glass rim
        g2.setColor(new Color(140, 200, 255, 90));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawRoundRect(bx, by, bw - 1, bh - 1, arc, arc);

        // 5. Top edge highlight
        g2.setColor(new Color(255, 255, 255, 100));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(bx + arc / 2, by + 1, bx + bw - arc / 2, by + 1);
    }

    private void paintAxes(Graphics2D g2, int cx, int cy, int cw, int ch) {
        g2.setColor(axisColor);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(cx, cy, cx, cy + ch);           // Y axis
        g2.drawLine(cx, cy + ch, cx + cw, cy + ch); // X axis
    }

    private void paintScrollIndicator(Graphics2D g2, int cx, int iy, int cw) {
        int total = computeContentWidth();
        if (total <= cw) return;
        // Thin scroll track
        g2.setColor(new Color(255,255,255,18));
        g2.fillRoundRect(cx, iy + bottomMargin - 8, cw, 4, 2, 2);
        float ratio   = cw / (float) total;
        float thumbW  = Math.max(20, cw * ratio);
        float thumbX  = cx + scrollOffsetX / (float)(total - cw) * (cw - thumbW);
        g2.setPaint(new GradientPaint(thumbX, iy, new Color(0x00B5AD, false),
                thumbX + thumbW, iy, new Color(0x8B0024, false)));
        g2.fillRoundRect((int)thumbX, iy + bottomMargin - 8, (int)thumbW, 4, 2, 2);
    }

    // ── Hover ────────────────────────────────────────────────────────────────
    private void handleHover(int mx, int my) {
        for (BarHit hit : hitBoxes) {
            if (hit.rect.contains(mx, my)) {
                FBarChartDataset ds = model.getDatasets().get(hit.dsIndex);
                String cat = model.getCategoryNames()[hit.catIndex];
                popup.show(hit.rect.x + hit.rect.width / 2, hit.rect.y - 4,
                        ds.getName(), cat, ds.getValue(hit.catIndex), ds.getColor());
                repaint();
                return;
            }
        }
        popup.hide();
        repaint();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private static Color blend(Color a, Color b, float t) {
        int r = (int)(a.getRed()   + (b.getRed()   - a.getRed())   * t);
        int gr= (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl= (int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t);
        return new Color(clamp(r), clamp(gr), clamp(bl));
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static String formatValue(double v) {
        if (v == (long) v) return String.valueOf((long) v);
        return String.format("%.1f", v);
    }

    // ── JavaBean accessors ───────────────────────────────────────────────────
    public boolean isAnimated()                { return animated; }
    public void    setAnimated(boolean b)      { animated = b; if (!b && animTimer.isRunning()) animTimer.stop(); else if (b && !animTimer.isRunning()) animTimer.start(); }

    public Color  getBackgroundDark()          { return backgroundDark; }
    public void   setBackgroundDark(Color c)   { backgroundDark = c; repaint(); }

    public Color  getGlassRim()                { return glassRim; }
    public void   setGlassRim(Color c)         { glassRim = c; repaint(); }

    public Color  getGridColor()               { return gridColor; }
    public void   setGridColor(Color c)        { gridColor = c; repaint(); }

    public Color  getLabelColor()              { return labelColor; }
    public void   setLabelColor(Color c)       { labelColor = c; repaint(); }

    public boolean isShowGrid()                { return showGrid; }
    public void    setShowGrid(boolean b)      { showGrid = b; repaint(); }

    public boolean isShowValues()              { return showValues; }
    public void    setShowValues(boolean b)    { showValues = b; repaint(); }

    public float  getBarArcRatio()             { return barArcRatio; }
    public void   setBarArcRatio(float v)      { barArcRatio = Math.max(0f, Math.min(1f, v)); repaint(); }

    public float  getGroupSpacing()            { return groupSpacing; }
    public void   setGroupSpacing(float v)     { groupSpacing = Math.max(0f, Math.min(0.9f, v)); repaint(); }

    public float  getAnimationSpeed()          { return animationSpeed; }
    public void   setAnimationSpeed(float v)   { animationSpeed = Math.max(0.01f, Math.min(0.3f, v)); }

    public float  getOvershootFactor()         { return overshootFactor; }
    public void   setOvershootFactor(float v)  { overshootFactor = Math.max(0f, Math.min(0.3f, v)); }

    /** Farb-Schema propagieren (analog zu FTree). */
    public void setColorScheme(Color top, Color bottom) {
        // Wird primär von der Demo genutzt – hier als Tint auf backgroundDark
        backgroundDark = blend(top, Color.BLACK, 0.88f);
        glassRim       = new Color(top.getRed(), top.getGreen(), top.getBlue(), 80);
        repaint();
    }
}
