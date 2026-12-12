package com.dan.fcurvelinechart;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

/**
 * Glatte Kurven-Liniendiagramm-Komponente im ReagenzglasBar-Stil
 * (Laboratory Dark Look).
 *
 * <p>Zeichnet eine oder mehrere Datenreihen als weiche Catmull-Rom-Splines mit
 * horizontalem Farbverlauf-Strich, optionaler Flaechenfuellung, Glas-Panel,
 * Glas-Legende und Glas-Tooltip beim Ueberfahren. Die Kurven fahren beim Laden
 * mit Overshoot-Easing ein (ein einzelner 16&nbsp;ms-{@link Timer}).</p>
 *
 * <p>Ein Klick in die Zeichenflaeche waehlt eine Kategorie: eine stehende
 * Markierung mit Punkten auf jeder sichtbaren Kurve. Klicks meldet ein
 * {@link FCurveLineChartListener}; {@link #setSelectedCategory(int)} setzt die
 * Auswahl von aussen.</p>
 *
 * <p>Daten kommen ausschliesslich ueber {@link #setModel(FCurveLineChartModel)}.
 * Fuer den Schnelleinstieg eignet sich {@link DefaultCurveLineChartModel}.</p>
 *
 * <pre>{@code
 * DefaultCurveLineChartModel m = new DefaultCurveLineChartModel();
 * m.setCategories("Jan","Feb","Mar","Apr","Mai","Jun");
 * m.addSeries("Umsatz", new double[]{500,600,200,480,350,450});
 * m.addSeries("Kosten", new double[]{ 50,300, 50,700,540,800});
 *
 * FCurveLineChart chart = new FCurveLineChart();
 * chart.setTitle("Monatsuebersicht");
 * chart.setModel(m);
 * }</pre>
 */
public class FCurveLineChart extends JPanel {

    // ---- Farb-/Stil-Identitaet (oeffentlich fuer Palette-Zugriff) ----
    public Color panelColorTop = new Color(0x1B, 0x20, 0x2E);
    public Color panelColorBottom = new Color(0x12, 0x14, 0x1E);
    public Color glassBodyColor = new Color(180, 220, 255, 22);
    public Color glassRimColor = new Color(140, 200, 255, 150);
    public Color glassHighlight = new Color(255, 255, 255, 70);
    public Color gridColor = new Color(140, 200, 255, 26);
    public Color textColor = new Color(0xE5, 0xE5, 0xE5);
    public Color axisTextColor = new Color(150, 165, 185);
    public Color titleColor = new Color(0xE5, 0xE5, 0xE5);

    // ---- Animation ----
    public boolean animated = true;
    public double animationSpeed = 0.085;   // 0.02 .. 0.5
    public double overshootFactor = 0.10;   // 0.0 .. 0.30

    // ---- Geometrie / Darstellung ----
    public int arc = 22;
    public float strokeWidth = 4f;          // 1 .. 12
    public boolean showLegend = true;
    public boolean showGrid = true;
    public boolean showTooltip = true;
    public boolean showDots = true;
    /** Reihen ohne negative Werte: die weiche Kurve schwingt nicht unter die Nulllinie. */
    public boolean clampToZero = true;
    // vorgegebener Bereich, den die Achse mindestens umfasst (NaN: nur die Werte zählen)
    private double rangeMin = Double.NaN;
    private double rangeMax = Double.NaN;
    public int gridLineCount = 5;           // entspricht NiceScale maxTicks

    private String title = "";
    private String valueFormat = "#,##0.##";

    // ---- intern ----
    private final DecimalFormat format = new DecimalFormat("#,##0.##");
    private FCurveLineChartModel model;
    private final ChangeListener modelListener = new ChangeListener() {
        @Override
        public void stateChanged(ChangeEvent e) {
            onModelChanged();
        }
    };

    private final Timer timer;

    // Reveal-Phasen (Overshoot + Settle) – analog ReagenzglasBar
    private enum Phase { IDLE, RISE, SETTLE }
    private Phase phase = Phase.IDLE;
    private double revealProgress = 1.0;     // 0..(1+overshoot)
    private double revealTarget = 1.0;

    // Hover
    private int hoverIndex = -1;
    private double hoverAlpha = 0.0;
    private double hoverAlphaTarget = 0.0;
    private double displayHoverX = 0.0;
    private double targetHoverX = 0.0;

    // Auswahl: Index der gewaehlten Kategorie, -1 = keine
    private int selectedCategory = -1;
    private final List<FCurveLineChartListener> listeners = new ArrayList<FCurveLineChartListener>();

    // Legenden-Trefferflaechen (pro Paint neu berechnet)
    private final List<Rectangle2D> legendBounds = new ArrayList<Rectangle2D>();

    public FCurveLineChart() {
        setOpaque(false);
        setForeground(axisTextColor);
        setFont(new Font("Segoe UI", Font.PLAIN, 12));
        setPreferredSize(new Dimension(560, 320));
        format.applyPattern(valueFormat);

        timer = new Timer(16, new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                tick();
            }
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                handleHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setHover(-1);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                handleLegendClick(e.getX(), e.getY());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        };
        addMouseMotionListener(ma);
        addMouseListener(ma);
    }

    // =====================================================================
    //  Public API
    // =====================================================================

    public void setModel(FCurveLineChartModel model) {
        if (this.model != null) {
            this.model.removeChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addChangeListener(modelListener);
        }
        selectedCategory = -1;
        startReveal();
    }

    public FCurveLineChartModel getModel() {
        return model;
    }

    /** Startet die Einfahr-Animation von vorne (bzw. setzt sie ohne Animation). */
    public void startReveal() {
        setHover(-1);
        if (animated) {
            revealProgress = 0.0;
            revealTarget = Math.min(1.0 + clampOvershoot(), 1.0 + 0.30);
            phase = Phase.RISE;
            ensureRunning();
        } else {
            revealProgress = 1.0;
            phase = Phase.IDLE;
        }
        repaint();
    }

    /**
     * Beendet das Einfahren sofort: Die Kurven stehen in voller Hoehe. Gedacht
     * fuer den Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        revealProgress = 1.0;
        phase = Phase.IDLE;
        repaint();
    }

    private void onModelChanged() {
        startReveal();
    }

    // =====================================================================
    //  Animation
    // =====================================================================

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean busy = false;

        // --- Reveal (RISE -> Overshoot -> SETTLE -> IDLE) ---
        if (phase == Phase.RISE) {
            revealProgress += (revealTarget - revealProgress) * Math.max(0.02, animationSpeed);
            if (Math.abs(revealProgress - revealTarget) < 0.004) {
                phase = Phase.SETTLE;
                revealTarget = 1.0;
            }
            busy = true;
        } else if (phase == Phase.SETTLE) {
            revealProgress += (revealTarget - revealProgress) * Math.max(0.02, animationSpeed) * 1.35;
            if (Math.abs(revealProgress - 1.0) < 0.004) {
                revealProgress = 1.0;
                phase = Phase.IDLE;
            }
            busy = true;
        }

        // --- Hover-Fade + Marker-Slide ---
        if (Math.abs(hoverAlpha - hoverAlphaTarget) > 0.01) {
            hoverAlpha += (hoverAlphaTarget - hoverAlpha) * 0.20;
            busy = true;
        } else {
            hoverAlpha = hoverAlphaTarget;
        }
        if (Math.abs(displayHoverX - targetHoverX) > 0.5) {
            displayHoverX += (targetHoverX - displayHoverX) * 0.30;
            busy = true;
        } else {
            displayHoverX = targetHoverX;
        }

        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    private void setHover(int index) {
        if (index != hoverIndex) {
            hoverIndex = index;
        }
        hoverAlphaTarget = (index >= 0 && showTooltip) ? 1.0 : 0.0;
        if (animated) {
            ensureRunning();
        } else {
            hoverAlpha = hoverAlphaTarget;
            repaint();
        }
    }

    // =====================================================================
    //  Maus-Interaktion
    // =====================================================================

    private void handleHover(int mx, int my) {
        Rectangle2D plot = currentPlotRect;
        int n = categoryCount();
        if (plot == null || n <= 0 || !plot.contains(mx, my)) {
            setHover(-1);
            return;
        }
        double perX = plot.getWidth() / n;
        int idx = (int) ((mx - plot.getX()) / perX);
        if (idx < 0) {
            idx = 0;
        }
        if (idx > n - 1) {
            idx = n - 1;
        }
        targetHoverX = plot.getX() + perX * idx + perX / 2.0;
        if (hoverIndex < 0) {
            displayHoverX = targetHoverX;
        }
        setHover(idx);
    }

    private boolean onLegend(int mx, int my) {
        for (int i = 0; i < legendBounds.size(); i++) {
            if (legendBounds.get(i).contains(mx, my)) {
                return true;
            }
        }
        return false;
    }

    private void handleClick(int mx, int my) {
        if (model == null || onLegend(mx, my)) {
            return;
        }
        Rectangle2D plot = currentPlotRect;
        int n = categoryCount();
        int idx = -1;   // ein Klick neben die Zeichenflaeche hebt die Auswahl auf
        if (plot != null && n > 0 && mx >= plot.getX() && mx <= plot.getX() + plot.getWidth()
                && my >= plot.getY() && my <= plot.getY() + plot.getHeight() + getFont().getSize() + 14) {
            double perX = plot.getWidth() / n;
            idx = Math.max(0, Math.min(n - 1, (int) ((mx - plot.getX()) / perX)));
        }
        selectedCategory = idx;
        repaint();
        for (FCurveLineChartListener l : new ArrayList<FCurveLineChartListener>(listeners)) {
            l.categorySelected(this, idx);
        }
    }

    private void handleLegendClick(int mx, int my) {
        if (model == null || !showLegend) {
            return;
        }
        List<FCurveSeries> series = model.getSeriesList();
        for (int i = 0; i < legendBounds.size() && i < series.size(); i++) {
            if (legendBounds.get(i).contains(mx, my)) {
                FCurveSeries s = series.get(i);
                s.setVisible(!s.isVisible());
                startReveal();
                return;
            }
        }
    }

    // =====================================================================
    //  Painting
    // =====================================================================

    private Rectangle2D currentPlotRect; // fuer Hit-Tests
    private double axisBase;             // unteres Ende der Werteachse (0 oder darunter)
    private double axisTop;              // oberes Ende der Werteachse
    private double zeroY;                // Bildhoehe der Nulllinie

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            paintGlassPanel(g2, w, h);

            // ---- Insets / Layout ----
            Font baseFont = getFont();
            g2.setFont(baseFont);
            FontMetrics fm = g2.getFontMetrics();

            Font titleFont = baseFont.deriveFont(Font.BOLD, baseFont.getSize2D() + 3f);
            int titleH = (title != null && !title.isEmpty())
                    ? g2.getFontMetrics(titleFont).getHeight() + 6 : 0;

            int legendRows = measureLegendRows(g2, fm, w);
            int legendH = (showLegend && legendRows > 0) ? legendRows * (fm.getHeight() + 6) + 4 : 0;

            int padOuter = 18;
            int topInset = padOuter + titleH + legendH;
            int valueLabelW = measureValueLabelWidth(g2, fm);
            int leftInset = padOuter + valueLabelW + 8;
            int bottomInset = padOuter + fm.getHeight() + 4;
            int rightInset = padOuter;

            Rectangle2D plot = new Rectangle2D.Double(
                    leftInset, topInset,
                    Math.max(10, w - leftInset - rightInset),
                    Math.max(10, h - topInset - bottomInset));
            currentPlotRect = plot;

            // ---- Achsen-Skala ----
            double[] axis = axis();
            axisBase = axis[0];
            double axisRange = axis[1] * axis[2];
            axisTop = axisBase + axisRange;
            // die Nulllinie: Von ihr aus wachsen die Kurven, nach oben wie nach unten
            zeroY = plot.getY() + plot.getHeight() + (axisBase / axisRange) * plot.getHeight();

            if (showGrid) {
                drawGrid(g2, fm, plot, axis);
            }
            drawCategoryLabels(g2, fm, plot);

            // ---- Kurven ----
            if (model != null) {
                List<String> cats = model.getCategories();
                List<FCurveSeries> series = model.getSeriesList();
                int n = cats.size();
                double drawFraction = Math.min(1.0, revealProgress);
                double heightScale = revealProgress;
                for (int s = 0; s < series.size(); s++) {
                    FCurveSeries cs = series.get(s);
                    if (!cs.isVisible()) {
                        continue;
                    }
                    drawSeries(g2, plot, cs, n, axisRange, drawFraction, heightScale);
                }
                drawSelection(g2, plot, series, n, axisRange);
                // Hover oben drauf
                drawHover(g2, fm, plot, series, n, axisRange);
            }

            // ---- Titel + Legende ----
            drawTitleAndLegend(g2, fm, titleFont, w, padOuter);

        } finally {
            g2.dispose();
        }
    }

    private void paintGlassPanel(Graphics2D g2, int w, int h) {
        // Schatten (mehrschichtig)
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 10 + (5 - i) * 8));
            g2.fill(new RoundRectangle2D.Double(i, i + 2, w - i * 2, h - i * 2 - 2, arc, arc));
        }
        // Koerper-Verlauf
        RoundRectangle2D body = new RoundRectangle2D.Double(2, 2, w - 4, h - 4, arc, arc);
        g2.setPaint(new GradientPaint(0, 0, panelColorTop, 0, h, panelColorBottom));
        g2.fill(body);
        // Glas-Fuellung (fast transparent)
        g2.setColor(glassBodyColor);
        g2.fill(body);
        // Rim
        g2.setColor(glassRimColor);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new RoundRectangle2D.Double(2, 2, w - 5, h - 5, arc, arc));
        // Glanz oben
        Area clip = new Area(body);
        g2.setClip(clip);
        g2.setPaint(new GradientPaint(0, 2, glassHighlight, 0, h / 3f, new Color(255, 255, 255, 0)));
        g2.fillRect(2, 2, w - 4, h / 3);
        g2.setClip(null);
    }

    private void drawGrid(Graphics2D g2, FontMetrics fm, Rectangle2D plot, double[] axis) {
        int ticks = (int) axis[2];
        double axisRange = axis[1] * axis[2];
        double bottom = plot.getY() + plot.getHeight();
        g2.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= ticks; i++) {
            double frac = (double) i / ticks;
            int y = (int) (bottom - frac * plot.getHeight());
            g2.setColor(gridColor);
            g2.drawLine((int) plot.getX(), y, (int) (plot.getX() + plot.getWidth()), y);
            // Wert-Beschriftung links
            double value = axis[0] + i * axis[1];
            if (Math.abs(value) < axis[1] * 1e-9) {
                value = 0;
                if (axis[0] < 0) {
                    // unter null gibt es Werte: die Nulllinie hervorheben
                    g2.setColor(withAlpha(glassRimColor, 150));
                    g2.drawLine((int) plot.getX(), y, (int) (plot.getX() + plot.getWidth()), y);
                }
            }
            String text = format.format(value);
            g2.setColor(axisTextColor);
            int tw = fm.stringWidth(text);
            g2.drawString(text, (int) plot.getX() - tw - 8, y + fm.getAscent() / 2 - 2);
        }
    }

    private void drawCategoryLabels(Graphics2D g2, FontMetrics fm, Rectangle2D plot) {
        if (model == null) {
            return;
        }
        List<String> cats = model.getCategories();
        int n = cats.size();
        if (n <= 0) {
            return;
        }
        double perX = plot.getWidth() / n;
        int y = (int) (plot.getY() + plot.getHeight()) + fm.getAscent() + 4;
        // Bei vielen Kategorien nur jede k-te beschriften, damit sich nichts ueberschreibt
        int widest = 0;
        for (int i = 0; i < n; i++) {
            String text = cats.get(i);
            widest = Math.max(widest, text == null ? 0 : fm.stringWidth(text));
        }
        int step = Math.max(1, (int) Math.ceil((widest + 12) / Math.max(1.0, perX)));
        int sel = selectedCategory < n ? selectedCategory : -1;
        Font plain = g2.getFont();
        for (int i = 0; i < n; i++) {
            boolean isSelected = i == sel;
            // die gewaehlte Kategorie steht immer da; ihre Nachbarn machen ihr Platz
            if (!isSelected && (i % step != 0 || (sel >= 0 && Math.abs(i - sel) < step))) {
                continue;
            }
            String text = cats.get(i);
            if (text == null) {
                text = "";
            }
            g2.setFont(isSelected ? plain.deriveFont(Font.BOLD) : plain);
            g2.setColor(isSelected ? textColor : axisTextColor);
            double cx = plot.getX() + perX * i + perX / 2.0;
            int tw = g2.getFontMetrics().stringWidth(text);
            double left = Math.max(2, Math.min(getWidth() - tw - 2, cx - tw / 2.0));
            g2.drawString(text, (int) left, y);
        }
        g2.setFont(plain);
    }

    /** Stehende Markierung der gewaehlten Kategorie: Linie und ein Punkt je sichtbarer Kurve. */
    private void drawSelection(Graphics2D g2, Rectangle2D plot, List<FCurveSeries> series,
                               int n, double axisRange) {
        if (selectedCategory < 0 || selectedCategory >= n) {
            return;
        }
        double perX = plot.getWidth() / n;
        double gx = plot.getX() + perX * selectedCategory + perX / 2.0;
        double bottom = plot.getY() + plot.getHeight();
        double bandW = Math.max(6.0, Math.min(perX, 46.0));
        g2.setPaint(new GradientPaint(0, (float) plot.getY(), withAlpha(glassRimColor, 0),
                0, (float) bottom, withAlpha(glassRimColor, 46)));
        g2.fill(new Rectangle2D.Double(gx - bandW / 2.0, plot.getY(), bandW, plot.getHeight()));
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(withAlpha(glassRimColor, 190));
        g2.drawLine((int) gx, (int) plot.getY(), (int) gx, (int) bottom);
        for (int s = 0; s < series.size(); s++) {
            FCurveSeries cs = series.get(s);
            if (!cs.isVisible()) {
                continue;
            }
            double[] vals = cs.getValues();
            double v = (selectedCategory < vals.length) ? vals[selectedCategory] : 0;
            double y = zeroY - (v / axisRange) * plot.getHeight() * revealProgress;
            Color cc = cs.getColorStart();
            g2.setColor(withAlpha(cc, 70));
            g2.fill(new Ellipse2D.Double(gx - 10, y - 10, 20, 20));
            g2.setColor(panelColorBottom);
            g2.fill(new Ellipse2D.Double(gx - 6, y - 6, 12, 12));
            g2.setColor(cc);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new Ellipse2D.Double(gx - 6, y - 6, 12, 12));
        }
    }

    private void drawSeries(Graphics2D g2, Rectangle2D plot, FCurveSeries cs,
                            int n, double axisRange, double drawFraction, double heightScale) {
        if (n < 2) {
            return; // Spline braucht mindestens 2 Kategorien
        }
        SplinePoint[] points = buildPoints(plot, cs, n, axisRange, heightScale);
        List<SplinePoint> list = Spline.createSpline((float) drawFraction, points);
        if (list.isEmpty()) {
            return;
        }
        if (clampToZero && !hasNegative(cs)) {
            // Zaehlungen und Mengen: das Ueberschwingen des Splines endet an der Nulllinie
            for (SplinePoint p : list) {
                p.y = Math.min(p.y, zeroY);
            }
        }
        Path2D.Double path = new Path2D.Double();
        boolean first = true;
        for (SplinePoint p : list) {
            if (first) {
                path.moveTo(p.x, p.y);
                first = false;
            } else {
                path.lineTo(p.x, p.y);
            }
        }

        float sw = clamp(strokeWidth, 1f, 12f);
        GradientPaint grad = new GradientPaint(
                (float) plot.getX(), 0, cs.getColorStart(),
                (float) (plot.getX() + plot.getWidth()), 0, cs.getColorEnd());

        // Flaechenfuellung
        if (cs.isFillArea()) {
            SplinePoint f = list.get(0);
            SplinePoint l = list.get(list.size() - 1);
            double base = zeroY;
            Path2D.Double area = new Path2D.Double(path);
            area.lineTo(l.x, base);
            area.lineTo(f.x, base);
            area.closePath();
            Color c0 = withAlpha(cs.getColorStart(), 55);
            Color c1 = withAlpha(cs.getColorStart(), 0);
            g2.setPaint(new GradientPaint(0, (float) plot.getY(), c0, 0, (float) base, c1));
            g2.fill(area);
        }

        // Strich
        g2.setPaint(grad);
        g2.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);
    }

    private SplinePoint[] buildPoints(Rectangle2D plot, FCurveSeries cs,
                                      int n, double axisRange, double heightScale) {
        SplinePoint[] points = new SplinePoint[n + 2];
        double perX = plot.getWidth() / n;
        double bottom = plot.getY() + plot.getHeight();
        double[] values = cs.getValues();
        for (int i = 0; i < n; i++) {
            double v = (i < values.length) ? values[i] : 0;
            double x = plot.getX() + perX * i + perX / 2.0;
            double y = zeroY - (v / axisRange) * plot.getHeight() * heightScale;
            points[i + 1] = new SplinePoint(x, y);
        }
        points[0] = points[1].copy();
        points[n + 1] = points[n].copy();
        return points;
    }

    private void drawHover(Graphics2D g2, FontMetrics fm, Rectangle2D plot,
                           List<FCurveSeries> series, int n, double axisRange) {
        if (hoverIndex < 0 && hoverAlpha < 0.02) {
            return;
        }
        if (hoverIndex < 0 || n < 1) {
            return;
        }
        float a = (float) clamp((float) hoverAlpha, 0f, 1f);
        double bottom = plot.getY() + plot.getHeight();
        double gx = displayHoverX;

        // Vertikale Fuehrungslinie
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(withAlpha(glassRimColor, (int) (90 * a)));
        g2.drawLine((int) gx, (int) plot.getY(), (int) gx, (int) bottom);

        // Marker je sichtbarer Serie + Tooltip-Zeilen sammeln
        List<String> rowNames = new ArrayList<String>();
        List<String> rowValues = new ArrayList<String>();
        List<Color> rowColors = new ArrayList<Color>();
        for (int s = 0; s < series.size(); s++) {
            FCurveSeries cs = series.get(s);
            if (!cs.isVisible()) {
                continue;
            }
            double[] vals = cs.getValues();
            double v = (hoverIndex < vals.length) ? vals[hoverIndex] : 0;
            double y = zeroY - (v / axisRange) * plot.getHeight() * revealProgress;
            if (showDots) {
                Color cc = cs.getColorStart();
                g2.setColor(withAlpha(cc, (int) (60 * a)));
                g2.fill(new Ellipse2D.Double(gx - 11, y - 11, 22, 22));
                g2.setColor(withAlpha(cc, (int) (255 * a)));
                g2.fill(new Ellipse2D.Double(gx - 5, y - 5, 10, 10));
                g2.setColor(withAlpha(Color.WHITE, (int) (220 * a)));
                g2.fill(new Ellipse2D.Double(gx - 2, y - 2, 4, 4));
            }
            rowNames.add(cs.getName());
            rowValues.add(format.format(v));
            rowColors.add(cs.getColorStart());
        }
        if (a < 0.02 || rowNames.isEmpty()) {
            return;
        }

        // ---- Glas-Tooltip ----
        String catLabel = "";
        if (model != null && hoverIndex < model.getCategories().size()) {
            catLabel = model.getCategories().get(hoverIndex);
        }
        Font tipTitleFont = getFont().deriveFont(Font.BOLD);
        FontMetrics tfm = g2.getFontMetrics(tipTitleFont);
        int pad = 9;
        int rowH = fm.getHeight() + 2;
        int swatch = 9;
        int titleLineH = tfm.getHeight() + 4;

        int contentW = tfm.stringWidth(catLabel);
        for (int i = 0; i < rowNames.size(); i++) {
            int rw = swatch + 6 + fm.stringWidth(rowNames.get(i) + "   " + rowValues.get(i));
            if (rw > contentW) {
                contentW = rw;
            }
        }
        int boxW = contentW + pad * 2;
        int boxH = titleLineH + rowNames.size() * rowH + pad * 2 - 2;

        double bx = gx - boxW / 2.0;
        double by = plot.getY() + 8;
        if (bx < plot.getX() + 2) {
            bx = plot.getX() + 2;
        }
        if (bx + boxW > plot.getX() + plot.getWidth() - 2) {
            bx = plot.getX() + plot.getWidth() - 2 - boxW;
        }

        RoundRectangle2D box = new RoundRectangle2D.Double(bx, by, boxW, boxH, 12, 12);
        g2.setColor(withAlpha(new Color(0x10, 0x14, 0x1E), (int) (235 * a)));
        g2.fill(box);
        g2.setColor(withAlpha(glassBodyColor, (int) (255 * a)));
        g2.fill(box);
        g2.setColor(withAlpha(glassRimColor, (int) (180 * a)));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(box);

        // Titel (Kategorie)
        g2.setFont(tipTitleFont);
        g2.setColor(withAlpha(textColor, (int) (255 * a)));
        g2.drawString(catLabel, (int) (bx + pad), (int) (by + pad + tfm.getAscent()));

        // Zeilen
        g2.setFont(getFont());
        int ry = (int) (by + pad + titleLineH);
        for (int i = 0; i < rowNames.size(); i++) {
            int cy = ry + i * rowH;
            g2.setColor(withAlpha(rowColors.get(i), (int) (255 * a)));
            g2.fill(new RoundRectangle2D.Double(bx + pad, cy + 3, swatch, swatch, 3, 3));
            g2.setColor(withAlpha(axisTextColor, (int) (255 * a)));
            g2.drawString(rowNames.get(i), (int) (bx + pad + swatch + 6), cy + fm.getAscent());
            String val = rowValues.get(i);
            int vw = fm.stringWidth(val);
            g2.setColor(withAlpha(textColor, (int) (255 * a)));
            g2.drawString(val, (int) (bx + boxW - pad - vw), cy + fm.getAscent());
        }
    }

    private void drawTitleAndLegend(Graphics2D g2, FontMetrics fm, Font titleFont,
                                    int w, int padOuter) {
        int y = padOuter;
        if (title != null && !title.isEmpty()) {
            g2.setFont(titleFont);
            FontMetrics tfm = g2.getFontMetrics();
            g2.setColor(titleColor);
            g2.drawString(title, padOuter + 4, y + tfm.getAscent());
            y += tfm.getHeight() + 6;
        }
        legendBounds.clear();
        if (!showLegend || model == null) {
            return;
        }
        List<FCurveSeries> series = model.getSeriesList();
        if (series.isEmpty()) {
            return;
        }
        g2.setFont(getFont());
        int x = padOuter + 4;
        int rowH = fm.getHeight() + 6;
        int swW = 20, swH = 9;
        int maxX = w - padOuter;
        for (int i = 0; i < series.size(); i++) {
            FCurveSeries cs = series.get(i);
            int tw = fm.stringWidth(cs.getName());
            int chipW = swW + 7 + tw + 16;
            if (x + chipW > maxX && x > padOuter + 4) {
                x = padOuter + 4;
                y += rowH;
            }
            int cy = y;
            // Swatch (Gradient)
            int swY = cy + (fm.getHeight() - swH) / 2;
            g2.setPaint(new GradientPaint(x, swY, cs.getColorStart(), x + swW, swY, cs.getColorEnd()));
            float alpha = cs.isVisible() ? 1f : 0.3f;
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
            g2.fill(new RoundRectangle2D.Double(x, swY, swW, swH, swH, swH));
            // Name
            g2.setColor(cs.isVisible() ? textColor : withAlpha(textColor, 110));
            g2.drawString(cs.getName(), x + swW + 7, cy + fm.getAscent());
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 1f));

            legendBounds.add(new Rectangle2D.Double(x, cy, chipW - 8, fm.getHeight()));
            x += chipW;
        }
    }

    // =====================================================================
    //  Mess-Helfer
    // =====================================================================

    private int measureLegendRows(Graphics2D g2, FontMetrics fm, int w) {
        if (!showLegend || model == null) {
            return 0;
        }
        List<FCurveSeries> series = model.getSeriesList();
        if (series.isEmpty()) {
            return 0;
        }
        int padOuter = 18;
        int x = padOuter + 4;
        int rows = 1;
        int swW = 20;
        int maxX = w - padOuter;
        for (int i = 0; i < series.size(); i++) {
            int tw = fm.stringWidth(series.get(i).getName());
            int chipW = swW + 7 + tw + 16;
            if (x + chipW > maxX && x > padOuter + 4) {
                x = padOuter + 4;
                rows++;
            }
            x += chipW;
        }
        return rows;
    }

    private int measureValueLabelWidth(Graphics2D g2, FontMetrics fm) {
        double[] axis = axis();
        int width = 0;
        for (int i = 0; i <= (int) axis[2]; i++) {
            double value = axis[0] + i * axis[1];
            int tw = fm.stringWidth(format.format(value));
            if (tw > width) {
                width = tw;
            }
        }
        return width;
    }

    /**
     * Die Werteachse: {Anfang, Schritt, Zahl der Schritte}. Ohne negative
     * Werte beginnt sie bei null wie bisher; mit negativen reicht sie in
     * runden Schritten so weit unter null wie nötig.
     */
    private double[] axis() {
        double max = globalMaxValue();
        double min = 0;
        if (!Double.isNaN(rangeMin)) {
            min = Math.min(min, rangeMin);
        }
        if (!Double.isNaN(rangeMax)) {
            max = Math.max(max, rangeMax);
        }
        if (model != null) {
            for (FCurveSeries s : model.getSeriesList()) {
                if (!s.isVisible()) {
                    continue;
                }
                for (double v : s.getValues()) {
                    if (v < min) {
                        min = v;
                    }
                }
            }
        }
        NiceScale scale = new NiceScale(min, max <= min ? min + 1 : max);
        scale.setMaxTicks(Math.max(2, gridLineCount));
        double step = scale.getTickSpacing();
        if (step <= 0) {
            step = 1;
        }
        double base = min < 0 ? Math.floor(min / step) * step : 0;
        int needed = (int) Math.ceil((Math.max(max, 0) - base) / step - 1e-9);
        int ticks = min < 0 ? Math.max(1, needed) : Math.max(scale.getMaxTicks(), needed);
        return new double[] {base, step, ticks};
    }

    private double globalMaxValue() {
        if (model == null) {
            return 0;
        }
        double max = 0;
        for (FCurveSeries s : model.getSeriesList()) {
            if (s.isVisible() && s.getMaxValue() > max) {
                max = s.getMaxValue();
            }
        }
        return max;
    }

    private int categoryCount() {
        return (model == null) ? 0 : model.getCategories().size();
    }

    // =====================================================================
    //  Utility
    // =====================================================================

    private double clampOvershoot() {
        return Math.max(0.0, Math.min(0.30, overshootFactor));
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Color withAlpha(Color c, int alpha) {
        if (alpha < 0) {
            alpha = 0;
        }
        if (alpha > 255) {
            alpha = 255;
        }
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    // =====================================================================
    //  Auswahl
    // =====================================================================

    /** Index der gewaehlten Kategorie oder -1. */
    public int getSelectedCategory() {
        return selectedCategory;
    }

    /**
     * Waehlt eine Kategorie; -1 hebt die Auswahl auf. Die Zuhoerer erfahren
     * davon nichts: Sie hoeren nur auf Klicks, damit sich gekoppelte Ansichten
     * nicht gegenseitig aufschaukeln.
     */
    public void setSelectedCategory(int index) {
        int next = (index >= 0 && index < categoryCount()) ? index : -1;
        if (next != selectedCategory) {
            selectedCategory = next;
            repaint();
        }
    }

    public void addFCurveLineChartListener(FCurveLineChartListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeFCurveLineChartListener(FCurveLineChartListener l) {
        listeners.remove(l);
    }

    /**
     * Die Mitte einer Kategorie in der Zeichenflaeche (Stand der letzten
     * Zeichnung) oder {@code null}, solange noch nichts gezeichnet ist.
     */
    public java.awt.Point getCategoryCenter(int index) {
        Rectangle2D plot = currentPlotRect;
        int n = categoryCount();
        if (plot == null || index < 0 || index >= n) {
            return null;
        }
        double perX = plot.getWidth() / n;
        return new java.awt.Point((int) (plot.getX() + perX * index + perX / 2.0),
                (int) (plot.getY() + plot.getHeight() / 2.0));
    }

    /**
     * Bildhoehe der Nulllinie aus der letzten Zeichnung oder -1, solange noch
     * nichts gezeichnet ist. Ohne negative Werte ist sie der untere Rand der
     * Zeichenflaeche.
     */
    public int getZeroLineY() {
        return currentPlotRect == null ? -1 : (int) Math.round(zeroY);
    }

    /**
     * Ein Bereich, den die Werteachse mindestens umfasst, auch wenn die Werte
     * ihn nicht erreichen: Mehrere Diagramme mit demselben Bereich bekommen
     * dieselbe Achse und lassen sich vergleichen. {@code NaN} hebt eine Grenze auf.
     */
    public void setAxisRange(double min, double max) {
        rangeMin = min;
        rangeMax = max;
        repaint();
    }

    /** Untere Grenze des vorgegebenen Bereichs oder {@code NaN}. */
    public double getAxisRangeMinimum() {
        return rangeMin;
    }

    /** Obere Grenze des vorgegebenen Bereichs oder {@code NaN}. */
    public double getAxisRangeMaximum() {
        return rangeMax;
    }

    /** Unteres Ende der Werteachse aus der letzten Zeichnung: 0 oder, bei negativen Werten, darunter. */
    public double getAxisMinimum() {
        return axisBase;
    }

    /** Oberes Ende der Werteachse aus der letzten Zeichnung. */
    public double getAxisMaximum() {
        return axisTop;
    }

    /** Test-Hook: derselbe Weg wie ein Mausklick. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    // =====================================================================
    //  JavaBean-Properties
    // =====================================================================

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = (title == null) ? "" : title;
        revalidate();
        repaint();
    }

    public String getValueFormat() {
        return valueFormat;
    }

    public void setValueFormat(String valueFormat) {
        if (valueFormat != null && !valueFormat.isEmpty()) {
            this.valueFormat = valueFormat;
            format.applyPattern(valueFormat);
            repaint();
        }
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            revealProgress = 1.0;
            phase = Phase.IDLE;
            hoverAlpha = hoverAlphaTarget;
            repaint();
        }
    }

    public double getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(double animationSpeed) {
        this.animationSpeed = Math.max(0.02, Math.min(0.5, animationSpeed));
    }

    public double getOvershootFactor() {
        return overshootFactor;
    }

    public void setOvershootFactor(double overshootFactor) {
        this.overshootFactor = Math.max(0.0, Math.min(0.30, overshootFactor));
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = Math.max(0, arc);
        repaint();
    }

    public float getStrokeWidth() {
        return strokeWidth;
    }

    public void setStrokeWidth(float strokeWidth) {
        this.strokeWidth = clamp(strokeWidth, 1f, 12f);
        repaint();
    }

    public boolean isShowLegend() {
        return showLegend;
    }

    public void setShowLegend(boolean showLegend) {
        this.showLegend = showLegend;
        revalidate();
        repaint();
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
    }

    public boolean isShowDots() {
        return showDots;
    }

    public boolean isClampToZero() {
        return clampToZero;
    }

    public void setClampToZero(boolean clampToZero) {
        this.clampToZero = clampToZero;
        repaint();
    }

    private static boolean hasNegative(FCurveSeries cs) {
        for (double v : cs.getValues()) {
            if (v < 0) {
                return true;
            }
        }
        return false;
    }

    public void setShowDots(boolean showDots) {
        this.showDots = showDots;
        repaint();
    }

    public int getGridLineCount() {
        return gridLineCount;
    }

    public void setGridLineCount(int gridLineCount) {
        this.gridLineCount = Math.max(2, gridLineCount);
        repaint();
    }

    public Color getPanelColorTop() {
        return panelColorTop;
    }

    public void setPanelColorTop(Color c) {
        if (c != null) {
            this.panelColorTop = c;
            repaint();
        }
    }

    public Color getPanelColorBottom() {
        return panelColorBottom;
    }

    public void setPanelColorBottom(Color c) {
        if (c != null) {
            this.panelColorBottom = c;
            repaint();
        }
    }

    public Color getGlassRimColor() {
        return glassRimColor;
    }

    public void setGlassRimColor(Color c) {
        if (c != null) {
            this.glassRimColor = c;
            repaint();
        }
    }

    public Color getGlassBodyColor() {
        return glassBodyColor;
    }

    public void setGlassBodyColor(Color c) {
        if (c != null) {
            this.glassBodyColor = c;
            repaint();
        }
    }

    public Color getGridColor() {
        return gridColor;
    }

    public void setGridColor(Color c) {
        if (c != null) {
            this.gridColor = c;
            repaint();
        }
    }

    public Color getTextColor() {
        return textColor;
    }

    public void setTextColor(Color c) {
        if (c != null) {
            this.textColor = c;
            repaint();
        }
    }

    public Color getAxisTextColor() {
        return axisTextColor;
    }

    public void setAxisTextColor(Color c) {
        if (c != null) {
            this.axisTextColor = c;
            repaint();
        }
    }

    public Color getTitleColor() {
        return titleColor;
    }

    public void setTitleColor(Color c) {
        if (c != null) {
            this.titleColor = c;
            repaint();
        }
    }

    // =====================================================================
    //  Nested: Catmull-Rom Spline  (portiert aus raven.spline, dependency-frei)
    // =====================================================================

    /** Einzelner Spline-Stuetzpunkt in Pixelkoordinaten. */
    static final class SplinePoint {
        double x, y;

        SplinePoint(double x, double y) {
            this.x = x;
            this.y = y;
        }

        SplinePoint copy() {
            return new SplinePoint(x, y);
        }
    }

    /**
     * Catmull-Rom-Interpolation. Erzeugt eine durch alle Stuetzpunkte laufende
     * weiche Kurve. {@code f} (0..1) steuert, wie weit die Kurve gezeichnet wird
     * (horizontaler Einfahr-Effekt).
     */
    static final class Spline {
        private SplinePoint[] points;

        static List<SplinePoint> createSpline(float f, SplinePoint[] point) {
            Spline sp = new Spline();
            sp.points = point;
            List<SplinePoint> list = new ArrayList<SplinePoint>();
            float end = (point.length - 3.0f) * f;
            for (float t = 0f; t < end; t += 0.01f) {
                list.add(sp.getSpline(t));
            }
            return list;
        }

        SplinePoint getSpline(float t) {
            int p1 = (int) t + 1;
            int p2 = p1 + 1;
            int p3 = p2 + 1;
            int p0 = p1 - 1;
            t = t - (int) t;
            float tt = t * t;
            float ttt = tt * t;
            float q1 = -ttt + 2.0f * tt - t;
            float q2 = 3.0f * ttt - 5.0f * tt + 2.0f;
            float q3 = -3.0f * ttt + 4.0f * tt + t;
            float q4 = ttt - tt;
            double tx = 0.5 * (points[p0].x * q1 + points[p1].x * q2 + points[p2].x * q3 + points[p3].x * q4);
            double ty = 0.5 * (points[p0].y * q1 + points[p1].y * q2 + points[p2].y * q3 + points[p3].y * q4);
            return new SplinePoint(tx, ty);
        }
    }

    // =====================================================================
    //  Nested: NiceScale  (portiert aus raven.chart.blankchart, dependency-frei)
    // =====================================================================

    /** Berechnet "schoene" Achsen-Tick-Abstaende fuer einen Wertebereich. */
    static final class NiceScale {
        private double min, max;
        private int maxTicks = 10;
        private double tickSpacing, niceMin, niceMax;

        NiceScale(double min, double max) {
            this.min = min;
            this.max = max;
            calculate();
        }

        private void calculate() {
            double range = niceNum(max - min, false);
            tickSpacing = niceNum(range / Math.max(1, (maxTicks - 1)), true);
            niceMin = Math.floor(min / tickSpacing) * tickSpacing;
            niceMax = Math.ceil(max / tickSpacing) * tickSpacing;
        }

        private double niceNum(double range, boolean round) {
            if (range <= 0) {
                return 1;
            }
            double exponent = Math.floor(Math.log10(range));
            double fraction = range / Math.pow(10, exponent);
            double nf;
            if (round) {
                if (fraction < 1.5) {
                    nf = 1;
                } else if (fraction < 3) {
                    nf = 2;
                } else if (fraction < 7) {
                    nf = 5;
                } else {
                    nf = 10;
                }
            } else {
                if (fraction <= 1) {
                    nf = 1;
                } else if (fraction <= 2) {
                    nf = 2;
                } else if (fraction <= 5) {
                    nf = 5;
                } else {
                    nf = 10;
                }
            }
            return nf * Math.pow(10, exponent);
        }

        void setMaxTicks(int t) {
            this.maxTicks = t;
            calculate();
        }

        int getMaxTicks() {
            return maxTicks;
        }

        double getTickSpacing() {
            return tickSpacing;
        }

        double getNiceMin() {
            return niceMin;
        }

        double getNiceMax() {
            return niceMax;
        }
    }
}
