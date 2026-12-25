package com.dan.flinechart;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.List;

/**
 * FLineChart – Glas-Liniendiagramm im ReagenzglasBar-Stil.
 *
 * Features:
 *  - Beliebig viele Series (FLineChartSeries)
 *  - Bezier-geglättete Kurven mit transparentem Flächen-Gradient darunter
 *  - Animation: Linien fahren von links nach rechts ein (Reveal-Masken-Technik)
 *  - Glas-Dots an jedem Datenpunkt (grösser + leuchtend bei Hover)
 *  - Vertikaler Crosshair mit Snap zur nächsten Kategorie
 *  - Glas-Popup mit allen Series-Werten für die gehoverte Kategorie
 *  - Y-Grid, X-Labels, Y-Achsenbeschriftung
 *  - setModel() für Datensatz-Wechsel
 */
public class FLineChart extends JPanel {

    // ── Public style properties ───────────────────────────────────────────────
    public Color   backgroundDark   = new Color(14, 16, 28);
    public Color   glassRim         = new Color(140, 200, 255, 80);
    public Color   gridColor        = new Color(255, 255, 255, 18);
    public Color   axisColor        = new Color(180, 200, 255, 90);
    public Color   labelColor       = new Color(160, 185, 220, 200);
    public Color   crosshairColor   = new Color(140, 200, 255, 120);
    public Font    axisFont         = new Font("SansSerif", Font.PLAIN, 10);
    public Font    valueFont        = new Font("SansSerif", Font.BOLD,  10);

    public float   lineStroke       = 2.2f;   // Linienstaerke
    public int     dotRadius        = 4;       // Punkt-Radius
    public int     dotHoverRadius   = 7;       // Punkt-Radius bei Hover
    public boolean showDots         = true;
    public boolean showArea         = true;    // Flächen-Gradient unter Kurve
    public boolean showGrid         = true;
    public boolean bezier           = true;    // Bezier-Glättung (false = gerade Linien)
    public float   bezierTension    = 0.35f;   // 0=kantig .. 0.5=sehr weich
    public boolean animated         = true;
    public float   animationSpeed   = 0.045f;  // Reveal-Geschwindigkeit
    public int     yGridLines       = 5;
    public int     leftMargin       = 54;
    public int     rightMargin      = 16;
    public int     topMargin        = 18;
    public int     bottomMargin     = 36;

    // ── Internal state ────────────────────────────────────────────────────────
    private FLineChartModel model;

    // Reveal animation: 0..1 = welcher Anteil der X-Achse schon gezeichnet ist
    private float revealProgress = 0f;
    private Timer animTimer;

    // Hover / Crosshair
    private int   hoveredCatIndex = -1;
    private int   mouseX          = -1;

    // Dot hover: per series, per category – Radius-Animation
    private float[][] dotGlow;  // [series][cat] current glow radius

    private final FLineChartPopup popup = new FLineChartPopup();

    // Screen-koordinaten der Punkte – rebuild per paint
    private int[][] ptX, ptY;   // [series][cat]

    // ── Constructor ───────────────────────────────────────────────────────────
    public FLineChart() {
        setOpaque(true);
        setBackground(backgroundDark);
        setPreferredSize(new Dimension(640, 380));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)  { handleHover(e.getX()); mouseX = e.getX(); repaint(); }
            @Override public void mouseExited(MouseEvent e) { hoveredCatIndex = -1; mouseX = -1; popup.hide(); repaint(); }
        };
        addMouseMotionListener(ma);
        addMouseListener(ma);

        animTimer = new Timer(16, e -> {
            boolean dirty = false;
            if (animated && revealProgress < 1f) {
                revealProgress = Math.min(1f, revealProgress + animationSpeed);
                dirty = true;
            }
            dirty |= tickDotGlow();
            dirty |= popup.tick();
            if (dirty) repaint();
        });
        animTimer.start();
    }

    // ── Model ─────────────────────────────────────────────────────────────────
    public FLineChartModel getModel() { return model; }

    public void setModel(FLineChartModel model) {
        this.model         = model;
        revealProgress     = animated ? 0f : 1f;
        hoveredCatIndex    = -1;
        popup.hide();
        rebuildDotGlow();
        repaint();
    }

    private void rebuildDotGlow() {
        if (model == null) { dotGlow = null; return; }
        int ns = model.getSeries().size();
        int nc = model.getCategoryNames().length;
        dotGlow = new float[ns][nc];
        ptX     = new int[ns][nc];
        ptY     = new int[ns][nc];
    }

    // ── Animation ─────────────────────────────────────────────────────────────
    private boolean tickDotGlow() {
        if (dotGlow == null) return false;
        boolean changed = false;
        List<FLineChartSeries> series = model.getSeries();
        int nc = model.getCategoryNames().length;
        for (int s = 0; s < dotGlow.length; s++) {
            for (int c = 0; c < dotGlow[s].length; c++) {
                float target = (c == hoveredCatIndex) ? 1f : 0f;
                float cur    = dotGlow[s][c];
                float next   = cur + (target - cur) * 0.18f;
                if (Math.abs(next - target) < 0.01f) next = target;
                if (next != cur) { dotGlow[s][c] = next; changed = true; }
            }
        }
        return changed;
    }

    // ── Painting ──────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,    RenderingHints.VALUE_STROKE_PURE);

        int W = getWidth(), H = getHeight();

        // Background
        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, W, H);

        // Outer glass rim
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(0, 0, W-1, H-1);

        // Top glow
        g2.setPaint(new GradientPaint(0,0, new Color(100,160,255,18), 0, H/3, new Color(0,0,0,0)));
        g2.fillRect(0, 0, W, H/3);

        if (model == null || model.getSeries().isEmpty()) {
            g2.setColor(labelColor);
            g2.setFont(axisFont);
            String msg = "Kein Modell – chart.setModel(model) aufrufen";
            g2.drawString(msg, (W - g2.getFontMetrics().stringWidth(msg))/2, H/2);
            g2.dispose(); return;
        }

        int chartX = leftMargin;
        int chartY = topMargin;
        int chartW = W - leftMargin - rightMargin;
        int chartH = H - topMargin - bottomMargin;

        computePoints(chartX, chartY, chartW, chartH);
        paintGrid(g2, chartX, chartY, chartW, chartH);
        paintCrosshair(g2, chartX, chartY, chartW, chartH);
        paintSeries(g2, chartX, chartY, chartW, chartH);
        paintAxes(g2, chartX, chartY, chartW, chartH);
        paintXLabels(g2, chartX, chartY, chartW, chartH);

        popup.paint(g2, W, H);
        g2.dispose();
    }

    /** Berechnet Bildschirmkoordinaten aller Datenpunkte. */
    private void computePoints(int cx, int cy, int cw, int ch) {
        List<FLineChartSeries> series = model.getSeries();
        String[] cats = model.getCategoryNames();
        int nc = cats.length;
        if (nc == 0) return;

        double minV = model.getMinValue();
        double maxV = model.getMaxValue();
        double range = maxV - minV;
        if (range == 0) range = 1;

        for (int s = 0; s < series.size(); s++) {
            if (ptX.length <= s) break;
            for (int c = 0; c < nc; c++) {
                if (ptX[s].length <= c) break;
                double t  = (nc == 1) ? 0.5 : (double)c / (nc - 1);
                ptX[s][c] = cx + (int)(t * cw);
                double norm = (series.get(s).getValue(c) - minV) / range;
                ptY[s][c] = cy + ch - (int)(norm * ch);
            }
        }
    }

    private void paintGrid(Graphics2D g2, int cx, int cy, int cw, int ch) {
        if (!showGrid) return;
        double minV  = model.getMinValue();
        double maxV  = model.getMaxValue();
        g2.setColor(gridColor);
        g2.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{4,4}, 0));
        for (int i = 0; i <= yGridLines; i++) {
            int gy = cy + ch - (int)(ch * i / (double)yGridLines);
            g2.drawLine(cx, gy, cx+cw, gy);
            double val = minV + (maxV - minV) * i / yGridLines;
            String lbl = formatVal(val);
            g2.setFont(axisFont);
            g2.setColor(labelColor);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(lbl, cx - fm.stringWidth(lbl) - 4, gy + fm.getAscent()/2 - 1);
            g2.setColor(gridColor);
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintCrosshair(Graphics2D g2, int cx, int cy, int cw, int ch) {
        if (hoveredCatIndex < 0 || ptX == null || ptX.length == 0) return;
        int xpos = ptX[0][hoveredCatIndex];
        g2.setColor(crosshairColor);
        g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{4,3}, 0));
        g2.drawLine(xpos, cy, xpos, cy+ch);
    }

    private void paintSeries(Graphics2D g2, int cx, int cy, int cw, int ch) {
        List<FLineChartSeries> series = model.getSeries();
        int nc = model.getCategoryNames().length;
        if (nc == 0) return;

        // Reveal clip mask; narrows the given clip, never replaces it (scroll panes)
        Shape oldClip = g2.getClip();
        int revealX = cx + (int)(cw * revealProgress);
        g2.clipRect(cx, 0, revealX - cx, getHeight());

        for (int s = 0; s < series.size(); s++) {
            if (s >= ptX.length) break;
            FLineChartSeries ser = series.get(s);
            Color base = ser.getColor();

            // Area fill
            if (showArea && nc > 1) paintAreaFill(g2, s, nc, cx, cy, cw, ch, base);

            // Line
            paintLine(g2, s, nc, base);
        }

        g2.setClip(oldClip);

        // Dots – drawn after clip so they're always fully visible when revealed
        if (showDots) {
            for (int s = 0; s < series.size(); s++) {
                if (s >= ptX.length) break;
                Color base = series.get(s).getColor();
                for (int c = 0; c < nc; c++) {
                    if (c >= ptX[s].length) break;
                    // Only draw if this point has been revealed
                    if (ptX[s][c] > revealX + dotRadius) continue;
                    float glow = (dotGlow != null && s < dotGlow.length && c < dotGlow[s].length)
                                 ? dotGlow[s][c] : 0f;
                    paintDot(g2, ptX[s][c], ptY[s][c], base, glow);
                }
            }
        }
    }

    private void paintAreaFill(Graphics2D g2, int s, int nc,
                                int cx, int cy, int cw, int ch, Color base) {
        Path2D area = buildPath(s, nc, true, cy+ch);
        if (area == null) return;

        Paint saved = g2.getPaint();
        // Gradient: series color at top (transparent), nearly invisible at bottom
        g2.setPaint(new GradientPaint(
            cx, cy,         new Color(base.getRed(), base.getGreen(), base.getBlue(), 55),
            cx, cy+ch,      new Color(base.getRed(), base.getGreen(), base.getBlue(), 4)));
        g2.fill(area);
        g2.setPaint(saved);
    }

    private void paintLine(Graphics2D g2, int s, int nc, Color base) {
        Path2D line = buildPath(s, nc, false, 0);
        if (line == null) return;

        // Glow layer
        g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 55));
        g2.setStroke(new BasicStroke(lineStroke + 3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);

        // Main line
        g2.setColor(base);
        g2.setStroke(new BasicStroke(lineStroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);

        // Highlight (thin, brighter, slightly offset up)
        g2.setColor(new Color(Math.min(255, base.getRed()+60),
                              Math.min(255, base.getGreen()+60),
                              Math.min(255, base.getBlue()+60), 90));
        g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
    }

    /**
     * Baut den Pfad fuer eine Series.
     * @param closeToBottom true = Flaechen-Polygon (unten geschlossen), false = offene Linie
     */
    private Path2D buildPath(int s, int nc, boolean closeToBottom, int bottomY) {
        if (nc < 1 || ptX.length <= s || ptX[s].length < nc) return null;
        Path2D path = new Path2D.Double();

        if (closeToBottom) path.moveTo(ptX[s][0], bottomY);

        if (bezier && nc > 2) {
            // Catmull-Rom -> Bezier
            if (closeToBottom) path.lineTo(ptX[s][0], ptY[s][0]);
            else               path.moveTo(ptX[s][0], ptY[s][0]);

            for (int c = 0; c < nc-1; c++) {
                int x0 = (c > 0)    ? ptX[s][c-1] : ptX[s][c];
                int y0 = (c > 0)    ? ptY[s][c-1] : ptY[s][c];
                int x1 = ptX[s][c];   int y1 = ptY[s][c];
                int x2 = ptX[s][c+1]; int y2 = ptY[s][c+1];
                int x3 = (c+2 < nc) ? ptX[s][c+2] : ptX[s][c+1];
                int y3 = (c+2 < nc) ? ptY[s][c+2] : ptY[s][c+1];

                float t  = bezierTension;
                float cp1x = x1 + (x2-x0)*t;
                float cp1y = y1 + (y2-y0)*t;
                float cp2x = x2 - (x3-x1)*t;
                float cp2y = y2 - (y3-y1)*t;
                path.curveTo(cp1x, cp1y, cp2x, cp2y, x2, y2);
            }
        } else {
            if (closeToBottom) path.lineTo(ptX[s][0], ptY[s][0]);
            else               path.moveTo(ptX[s][0], ptY[s][0]);
            for (int c = 1; c < nc; c++) path.lineTo(ptX[s][c], ptY[s][c]);
        }

        if (closeToBottom) {
            path.lineTo(ptX[s][nc-1], bottomY);
            path.closePath();
        }
        return path;
    }

    private void paintDot(Graphics2D g2, int x, int y, Color base, float glow) {
        int r  = dotRadius;
        int rh = dotHoverRadius;
        int cur = r + (int)((rh - r) * glow);

        // Glow halo wenn hovered
        if (glow > 0.02f) {
            int halo = cur + 4;
            g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(),
                                  (int)(60 * glow)));
            g2.fillOval(x - halo, y - halo, halo*2, halo*2);
        }

        // Shadow
        g2.setColor(new Color(0,0,0,80));
        g2.fillOval(x-cur+1, y-cur+2, cur*2, cur*2);

        // Body – gradient
        Color light = blend(base, Color.WHITE, 0.3f);
        Color dark  = blend(base, Color.BLACK, 0.4f);
        g2.setPaint(new RadialGradientPaint(
            new Point2D.Float(x - cur*0.2f, y - cur*0.2f),
            cur,
            new float[]{0f, 1f},
            new Color[]{light, dark}));
        g2.fillOval(x-cur, y-cur, cur*2, cur*2);

        // Rim
        g2.setColor(new Color(140,200,255, glow > 0.5f ? 160 : 100));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawOval(x-cur, y-cur, cur*2, cur*2);

        // Shine
        g2.setColor(new Color(255,255,255,130));
        int sh = Math.max(1, cur/2);
        g2.fillOval(x-sh, y-cur+1, sh, sh);
    }

    private void paintAxes(Graphics2D g2, int cx, int cy, int cw, int ch) {
        g2.setColor(axisColor);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(cx, cy, cx, cy+ch);
        g2.drawLine(cx, cy+ch, cx+cw, cy+ch);
    }

    private void paintXLabels(Graphics2D g2, int cx, int cy, int cw, int ch) {
        String[] cats = model.getCategoryNames();
        int nc = cats.length;
        if (nc == 0 || ptX.length == 0) return;
        g2.setFont(axisFont);
        g2.setColor(labelColor);
        FontMetrics fm = g2.getFontMetrics();
        for (int c = 0; c < nc; c++) {
            if (c >= ptX[0].length) break;
            String lbl = cats[c];
            int lx = ptX[0][c] - fm.stringWidth(lbl)/2;
            g2.setColor(c == hoveredCatIndex
                ? new Color(140, 200, 255, 230)
                : labelColor);
            g2.drawString(lbl, lx, cy+ch+fm.getAscent()+4);
        }
    }

    // ── Hover / Hit-test ──────────────────────────────────────────────────────
    private void handleHover(int mx) {
        if (model == null || ptX == null || ptX.length == 0) return;
        String[] cats = model.getCategoryNames();
        int nc = cats.length;
        if (nc == 0) return;

        // Snap zur nächsten Kategorie
        int best = -1;
        int bestDist = Integer.MAX_VALUE;
        for (int c = 0; c < nc && c < ptX[0].length; c++) {
            int d = Math.abs(ptX[0][c] - mx);
            if (d < bestDist) { bestDist = d; best = c; }
        }

        int snapThreshold = (getWidth() - leftMargin - rightMargin) / Math.max(1, nc-1) / 2 + 20;
        if (bestDist > snapThreshold) best = -1;

        if (best != hoveredCatIndex) {
            hoveredCatIndex = best;
            if (best >= 0) {
                List<FLineChartSeries> series = model.getSeries();
                int ns = series.size();
                String[] names  = new String[ns];
                double[] values = new double[ns];
                Color[]  colors = new Color[ns];
                for (int s = 0; s < ns; s++) {
                    names[s]  = series.get(s).getName();
                    values[s] = series.get(s).getValue(best);
                    colors[s] = series.get(s).getColor();
                }
                // Popup over crosshair position
                int popX = ptX[0][best];
                int popY = topMargin + 10;
                // Use min Y of all series at this category as anchor
                for (int s = 0; s < ns && s < ptY.length; s++) {
                    if (best < ptY[s].length) popY = Math.max(popY, Math.min(popY, ptY[s][best]));
                }
                if (ns > 0 && best < ptY[0].length) popY = ptY[0][best];
                popup.show(popX, popY - 8, cats[best], names, values, colors);
            } else {
                popup.hide();
            }
            repaint();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private static Color blend(Color a, Color b, float t) {
        return new Color(
            clamp((int)(a.getRed()   + (b.getRed()   - a.getRed())   * t)),
            clamp((int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t)),
            clamp((int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t)));
    }
    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static String formatVal(double v) {
        if (v == (long)v) return String.valueOf((long)v);
        return String.format("%.1f", v);
    }

    // ── JavaBean accessors ────────────────────────────────────────────────────
    public boolean isAnimated()               { return animated; }
    public void    setAnimated(boolean b)     {
        animated = b;
        if (!b) { revealProgress = 1f; if (animTimer.isRunning()) animTimer.stop(); }
        else if (!animTimer.isRunning()) animTimer.start();
    }

    public boolean isBezier()                 { return bezier; }
    public void    setBezier(boolean b)       { bezier = b; repaint(); }

    public float  getBezierTension()          { return bezierTension; }
    public void   setBezierTension(float v)   { bezierTension = Math.max(0f, Math.min(0.5f, v)); repaint(); }

    public boolean isShowArea()               { return showArea; }
    public void    setShowArea(boolean b)     { showArea = b; repaint(); }

    public boolean isShowDots()               { return showDots; }
    public void    setShowDots(boolean b)     { showDots = b; repaint(); }

    public boolean isShowGrid()               { return showGrid; }
    public void    setShowGrid(boolean b)     { showGrid = b; repaint(); }

    public float  getLineStroke()             { return lineStroke; }
    public void   setLineStroke(float v)      { lineStroke = Math.max(0.5f, v); repaint(); }

    public float  getAnimationSpeed()         { return animationSpeed; }
    public void   setAnimationSpeed(float v)  { animationSpeed = Math.max(0.005f, Math.min(0.2f, v)); }

    public Color  getBackgroundDark()         { return backgroundDark; }
    public void   setBackgroundDark(Color c)  { backgroundDark = c; repaint(); }

    public Color  getGlassRim()               { return glassRim; }
    public void   setGlassRim(Color c)        { glassRim = c; repaint(); }

    public Color  getCrosshairColor()         { return crosshairColor; }
    public void   setCrosshairColor(Color c)  { crosshairColor = c; repaint(); }

    public void setColorScheme(Color top, Color bottom) {
        backgroundDark = blend(top, Color.BLACK, 0.88f);
        glassRim       = new Color(top.getRed(), top.getGreen(), top.getBlue(), 80);
        repaint();
    }
}
