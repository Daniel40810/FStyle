package com.dan.fscatterchart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * <b>FScatterChart</b> &mdash; Streudiagramm im F-Stil: Punkte aus je einer
 * x- und einer y-Zahl auf einer Glasfläche.
 *
 * <p>Beide Achsen teilen sich selbst in runde Schritte ein und reichen ins
 * Negative, wenn die Daten es tun; die Nulllinien sind dann hervorgehoben.
 * Mehrere Reihen tragen eigene Farben und stehen in einer Legende, in der ein
 * Klick eine Reihe aus- und wieder einblendet. Auf Wunsch zieht das Diagramm
 * je Reihe die Ausgleichsgerade ({@link #setShowTrendLine(boolean)}).</p>
 *
 * <p>Beim Laden wachsen die Punkte von links nach rechts ins Bild. Die Maus
 * hebt den nächsten Punkt hervor und zeigt seine Werte; ein Klick wählt ihn:
 * Ein Fadenkreuz führt dann zu beiden Achsen, an denen seine Werte stehen.
 * Klicks meldet ein {@link FScatterChartListener},
 * {@link #setSelectedPoint(int, int)} setzt die Auswahl von außen.</p>
 *
 * <pre>{@code
 * FScatterChart chart = new FScatterChart();
 * chart.setTitle("Badegäste gegen Wassertemperatur");
 * chart.setModel(DefaultFScatterChartModel.sample());
 * chart.setShowTrendLine(true);
 * }</pre>
 *
 * <p>Farben und Schrift kommen aus dem {@link FTheme} und folgen einem
 * Themenwechsel; jede Farbe lässt sich einzeln festlegen. Die Animation
 * treibt ein einziger 16-ms-Timer, der steht, sobald nichts mehr läuft.</p>
 *
 * @author com.dan
 */
public class FScatterChart extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Farben weiterer Reihen nach den beiden des Themas. */
    private static final int[] MORE = {0xE8A33D, 0x4CC38A, 0xB48EE8, 0x7FC3DF, 0xE5566B, 0xC9B07A};

    // ---- Stil; null heißt: aus dem Thema
    private Color panelColorTop;
    private Color panelColorBottom;
    private Color gridColor;
    private Color textColor;
    private Color axisTextColor;
    private int arc = 22;

    // ---- Darstellung
    private String title = "";
    private String valueFormat = "#,##0.##";
    private boolean showGrid = true;
    private boolean showLegend = true;
    private boolean showTooltip = true;
    private boolean showTrendLine;
    private boolean animated = true;
    private double animationSpeed = 0.085;
    private float pointRadius = 5f;
    private FScatterMarker marker = FScatterMarker.DOT;

    // ---- Zustand
    private final DecimalFormat format = new DecimalFormat("#,##0.##");
    private transient FScatterChartModel model = new DefaultFScatterChartModel();
    private final BitSet hidden = new BitSet();
    private double reveal = 1.0;
    private int hoverSeries = -1;
    private int hoverIndex = -1;
    private double hoverAlpha;
    private int selectedSeries = -1;
    private int selectedIndex = -1;
    private double selectProgress = 1.0;
    private transient Rectangle2D plot;
    private double xMin;
    private double xMax = 1;
    private double xStep = 0.2;
    private double yMin;
    private double yMax = 1;
    private double yStep = 0.2;
    private final transient List<Rectangle2D> legendBounds = new ArrayList<Rectangle2D>();
    private final transient List<FScatterChartListener> listeners = new ArrayList<FScatterChartListener>();
    private final Timer timer;

    private final transient PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            onModelChanged();
        }
    };

    private final transient FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            repaint();
        }
    };

    public FScatterChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(560, 360));
        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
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
                setHover(-1, -1);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        model.addPropertyChangeListener(modelListener);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        replayReveal();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        FTheme.getInstance().removeThemeListener(themeListener);
        super.removeNotify();
    }

    // ================================================================== Model

    public FScatterChartModel getModel() {
        return model;
    }

    public void setModel(FScatterChartModel next) {
        if (next == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        model.removePropertyChangeListener(modelListener);
        model = next;
        model.addPropertyChangeListener(modelListener);
        hidden.clear();
        onModelChanged();
    }

    private void onModelChanged() {
        selectedSeries = -1;
        selectedIndex = -1;
        hoverSeries = -1;
        hoverIndex = -1;
        hoverAlpha = 0;
        replayReveal();
    }

    /** Lässt die Punkte noch einmal ins Bild wachsen. */
    public void replayReveal() {
        if (animated && isDisplayable()) {
            reveal = 0.0;
            ensureRunning();
        } else {
            // ohne Fenster läuft kein Timer: Die Punkte stehen sofort da
            reveal = 1.0;
        }
        repaint();
    }

    /**
     * Beendet das Einfahren sofort: Alle Punkte stehen da. Gedacht für den
     * Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        reveal = 1.0;
        selectProgress = 1.0;
        repaint();
    }

    // ================================================================== Animation

    private void ensureRunning() {
        if (animated && isDisplayable() && !timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean busy = false;
        if (reveal < 1.0) {
            reveal += Math.max(0.01, (1.0 - reveal) * animationSpeed + 0.004);
            if (reveal >= 0.999) {
                reveal = 1.0;
            } else {
                busy = true;
            }
        }
        double hoverTarget = hoverIndex >= 0 ? 1.0 : 0.0;
        if (Math.abs(hoverAlpha - hoverTarget) > 0.01) {
            hoverAlpha += (hoverTarget - hoverAlpha) * 0.25;
            busy = true;
        } else {
            hoverAlpha = hoverTarget;
        }
        if (selectProgress < 1.0) {
            selectProgress += (1.0 - selectProgress) * 0.16 + 0.004;
            if (selectProgress >= 0.999) {
                selectProgress = 1.0;
            } else {
                busy = true;
            }
        }
        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    // ================================================================== Maus

    private boolean visible(int series) {
        return !hidden.get(series);
    }

    private double px(double x) {
        return plot.getX() + (x - xMin) / (xMax - xMin) * plot.getWidth();
    }

    private double py(double y) {
        return plot.getY() + plot.getHeight() - (y - yMin) / (yMax - yMin) * plot.getHeight();
    }

    /** Der Punkt unter der Maus als {Reihe, Index} oder {@code null}. */
    private int[] pointAt(int mx, int my) {
        if (plot == null) {
            return null;
        }
        double reach = effectiveRadius() + 5;
        double best = reach * reach;
        int[] hit = null;
        for (int s = 0; s < model.getSeriesCount(); s++) {
            if (!visible(s)) {
                continue;
            }
            for (int i = 0; i < model.getPointCount(s); i++) {
                double dx = px(model.getX(s, i)) - mx;
                double dy = py(model.getY(s, i)) - my;
                double d = dx * dx + dy * dy;
                if (d <= best) {
                    best = d;
                    hit = new int[] {s, i};
                }
            }
        }
        return hit;
    }

    private void handleHover(int mx, int my) {
        int[] hit = pointAt(mx, my);
        if (hit == null) {
            setHover(-1, -1);
        } else {
            setHover(hit[0], hit[1]);
        }
    }

    private void setHover(int series, int index) {
        if (series == hoverSeries && index == hoverIndex) {
            return;
        }
        if (index >= 0) {
            hoverSeries = series;
            hoverIndex = index;
        } else {
            // der Tooltip blendet an seinem letzten Punkt aus
            hoverIndex = -1;
        }
        if (animated && isDisplayable()) {
            ensureRunning();
        } else {
            hoverAlpha = index >= 0 ? 1.0 : 0.0;
        }
        repaint();
        for (FScatterChartListener l : new ArrayList<FScatterChartListener>(listeners)) {
            l.pointHovered(this, index >= 0 ? series : -1, index);
        }
    }

    private int legendAt(int mx, int my) {
        for (int i = 0; i < legendBounds.size(); i++) {
            if (legendBounds.get(i).contains(mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private void handleClick(int mx, int my) {
        int chip = legendAt(mx, my);
        if (chip >= 0) {
            boolean dropsSelection = chip == selectedSeries && !hidden.get(chip);
            setSeriesVisible(chip, hidden.get(chip));
            if (dropsSelection) {
                // der gewählte Punkt ist mit seiner Reihe verschwunden: Das erfahren auch die Zuhörer
                for (FScatterChartListener l : new ArrayList<FScatterChartListener>(listeners)) {
                    l.pointSelected(this, -1, -1);
                }
            }
            return;
        }
        int[] hit = pointAt(mx, my);
        select(hit == null ? -1 : hit[0], hit == null ? -1 : hit[1]);
        for (FScatterChartListener l : new ArrayList<FScatterChartListener>(listeners)) {
            l.pointSelected(this, selectedSeries, selectedIndex);
        }
    }

    private void select(int series, int index) {
        boolean ok = series >= 0 && series < model.getSeriesCount() && index >= 0 && index < model.getPointCount(series);
        int s = ok ? series : -1;
        int i = ok ? index : -1;
        if (s == selectedSeries && i == selectedIndex) {
            return;
        }
        selectedSeries = s;
        selectedIndex = i;
        if (animated && isDisplayable() && i >= 0) {
            selectProgress = 0.0;
            ensureRunning();
        } else {
            selectProgress = 1.0;
        }
        repaint();
    }

    // ================================================================== Auswahl

    /** Reihe des gewählten Punkts oder -1. */
    public int getSelectedSeries() {
        return selectedSeries;
    }

    /** Index des gewählten Punkts in seiner Reihe oder -1. */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    /**
     * Wählt einen Punkt; ungültige Angaben heben die Auswahl auf. Die Zuhörer
     * erfahren davon nichts: Sie hören nur auf Klicks.
     */
    public void setSelectedPoint(int series, int index) {
        select(series, index);
    }

    public void clearSelection() {
        select(-1, -1);
    }

    public void addFScatterChartListener(FScatterChartListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeFScatterChartListener(FScatterChartListener l) {
        listeners.remove(l);
    }

    /** {@code true}: Die Reihe gibt es und sie ist nicht ausgeblendet. */
    public boolean isSeriesVisible(int series) {
        return series >= 0 && series < model.getSeriesCount() && !hidden.get(series);
    }

    /** Blendet eine Reihe aus oder ein; ein Klick auf ihre Legende tut dasselbe. */
    public void setSeriesVisible(int series, boolean visible) {
        if (series < 0 || series >= model.getSeriesCount()) {
            return;
        }
        hidden.set(series, !visible);
        if (!visible && series == selectedSeries) {
            select(-1, -1);
        }
        replayReveal();
    }

    /**
     * Wo ein Punkt in der Komponente liegt (Stand der letzten Zeichnung) oder
     * {@code null}, solange noch nichts gezeichnet ist.
     */
    public Point getPointLocation(int series, int index) {
        if (plot == null || series < 0 || series >= model.getSeriesCount() || index < 0
                || index >= model.getPointCount(series)) {
            return null;
        }
        return new Point((int) Math.round(px(model.getX(series, index))), (int) Math.round(py(model.getY(series, index))));
    }

    /**
     * Wo der Eintrag einer Reihe in der Legende liegt (Stand der letzten
     * Zeichnung) oder {@code null}, wenn die Legende nicht gezeichnet ist.
     */
    public java.awt.Rectangle getLegendBounds(int series) {
        return series >= 0 && series < legendBounds.size() ? legendBounds.get(series).getBounds() : null;
    }

    /** Test-Hook: derselbe Weg wie ein Mausklick. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    // ================================================================== Achsen

    private static double niceNumber(double range, boolean round) {
        double exp = Math.floor(Math.log10(range));
        double f = range / Math.pow(10, exp);
        double nf;
        if (round) {
            nf = f < 1.5 ? 1 : f < 3 ? 2 : f < 7 ? 5 : 10;
        } else {
            nf = f <= 1 ? 1 : f <= 2 ? 2 : f <= 5 ? 5 : 10;
        }
        return nf * Math.pow(10, exp);
    }

    /** Runde Achse um einen Wertebereich: {Anfang, Ende, Schritt}. */
    static double[] niceAxis(double min, double max, int ticks) {
        double lo = min;
        double hi = max;
        if (Double.isNaN(lo) || Double.isNaN(hi) || lo > hi) {
            lo = 0;
            hi = 1;
        }
        if (hi - lo < 1e-12 * Math.max(1, Math.abs(hi))) {
            double pad = lo == 0 ? 1 : Math.abs(lo) * 0.1;
            lo -= pad;
            hi += pad;
        }
        double range = niceNumber(hi - lo, false);
        double step = niceNumber(range / Math.max(2, ticks - 1), true);
        return new double[] {Math.floor(lo / step) * step, Math.ceil(hi / step) * step, step};
    }

    private void computeAxes(int xTicks, int yTicks) {
        double x0 = Double.POSITIVE_INFINITY;
        double x1 = Double.NEGATIVE_INFINITY;
        double y0 = Double.POSITIVE_INFINITY;
        double y1 = Double.NEGATIVE_INFINITY;
        for (int s = 0; s < model.getSeriesCount(); s++) {
            if (!visible(s)) {
                continue;
            }
            for (int i = 0; i < model.getPointCount(s); i++) {
                double x = model.getX(s, i);
                double y = model.getY(s, i);
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                y0 = Math.min(y0, y);
                y1 = Math.max(y1, y);
            }
        }
        double[] ax = niceAxis(x0, x1, xTicks);
        double[] ay = niceAxis(y0, y1, yTicks);
        xMin = ax[0];
        xMax = ax[1];
        xStep = ax[2];
        yMin = ay[0];
        yMax = ay[1];
        yStep = ay[2];
    }

    private int totalVisiblePoints() {
        int n = 0;
        for (int s = 0; s < model.getSeriesCount(); s++) {
            if (visible(s)) {
                n += model.getPointCount(s);
            }
        }
        return n;
    }

    /** Dichte Wolken bekommen kleinere Punkte, damit sie nicht zu einer Fläche verlaufen. */
    private double effectiveRadius() {
        int n = totalVisiblePoints();
        return pointRadius * (n > 2500 ? 0.55 : n > 900 ? 0.72 : n > 300 ? 0.86 : 1.0);
    }

    // ================================================================== Farben

    private Color seriesColor(int series) {
        Color c = model.getSeriesColor(series);
        if (c != null) {
            return c;
        }
        FTheme t = FTheme.getInstance();
        if (series == 0) {
            return t.getPrimary();
        }
        if (series == 1) {
            return t.getAccent();
        }
        return new Color(MORE[(series - 2) % MORE.length]);
    }

    private Color text() {
        return textColor != null ? textColor : FTheme.getInstance().getText();
    }

    private Color axisText() {
        return axisTextColor != null ? axisTextColor : FTheme.getInstance().getTextMuted();
    }

    private Color grid() {
        return gridColor != null ? gridColor : FColors.withAlpha(FTheme.getInstance().getGlassRim(), 30);
    }

    private Color rim() {
        return FTheme.getInstance().getGlassRim();
    }

    private Font baseFont() {
        return isFontSet() ? getFont() : FTheme.getInstance().getFont(FFontRole.CAPTION);
    }

    // ================================================================== Zeichnen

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
            paintPanel(g2, w, h);

            Font font = baseFont();
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            Font titleFont = font.deriveFont(Font.BOLD, font.getSize2D() + 2f);
            int pad = 16;
            int y = pad;
            if (!title.isEmpty()) {
                g2.setFont(titleFont);
                g2.setColor(text());
                g2.drawString(title, pad + 2, y + g2.getFontMetrics().getAscent());
                y += g2.getFontMetrics().getHeight() + 4;
                g2.setFont(font);
            }
            y = paintLegend(g2, fm, pad, y, w);

            String xTitle = model.getXTitle() == null ? "" : model.getXTitle();
            String yTitle = model.getYTitle() == null ? "" : model.getYTitle();
            int bottom = pad + fm.getHeight() + 6 + (xTitle.isEmpty() ? 0 : fm.getHeight() + 2);
            int plotH = Math.max(20, h - y - 6 - bottom);
            computeAxes(Math.max(3, (w - 2 * pad) / 90), Math.max(3, plotH / 48));
            int labelW = 0;
            for (double v = yMin; v <= yMax + yStep * 0.5; v += yStep) {
                labelW = Math.max(labelW, fm.stringWidth(format.format(clean(v, yStep))));
            }
            int left = pad + labelW + 10 + (yTitle.isEmpty() ? 0 : fm.getHeight() + 4);
            plot = new Rectangle2D.Double(left, y + 6, Math.max(20, w - left - pad - 6), plotH);

            paintGrid(g2, fm, xTitle, yTitle);
            Shape oldClip = g2.getClip();
            g2.clip(new Rectangle2D.Double(plot.getX() - 12, plot.getY() - 12, plot.getWidth() + 24, plot.getHeight() + 24));
            if (showTrendLine) {
                paintTrendLines(g2);
            }
            paintPoints(g2);
            g2.setClip(oldClip);
            paintSelection(g2, fm);
            paintHover(g2, fm);
            if (totalVisiblePoints() == 0) {
                String msg = model.getSeriesCount() == 0 ? "Keine Punkte" : "Alle Reihen sind ausgeblendet";
                g2.setColor(axisText());
                g2.drawString(msg, (int) (plot.getCenterX() - fm.stringWidth(msg) / 2.0), (int) plot.getCenterY());
            }
        } finally {
            g2.dispose();
        }
    }

    /** Nimmt einem Achsenwert die Rundungsreste der Schrittfolge (0.30000000000000004 wird 0.3). */
    private static double clean(double v, double step) {
        return Math.abs(v) < step * 1e-9 ? 0 : Math.round(v / step) * step;
    }

    private void paintPanel(Graphics2D g2, int w, int h) {
        FTheme t = FTheme.getInstance();
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 10 + (5 - i) * 8));
            g2.fill(new RoundRectangle2D.Double(i, i + 2, w - i * 2, h - i * 2 - 2, arc, arc));
        }
        RoundRectangle2D body = new RoundRectangle2D.Double(2, 2, w - 4, h - 4, arc, arc);
        g2.setPaint(new GradientPaint(0, 0, panelColorTop != null ? panelColorTop : t.getSurface(), 0, h,
                panelColorBottom != null ? panelColorBottom : t.getBackground()));
        g2.fill(body);
        g2.setColor(FColors.withAlpha(rim(), 150));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new RoundRectangle2D.Double(2, 2, w - 5, h - 5, arc, arc));
        Shape oldClip = g2.getClip();
        g2.clip(body);
        g2.setPaint(new GradientPaint(0, 2, new Color(255, 255, 255, 26), 0, h / 4f, new Color(255, 255, 255, 0)));
        g2.fillRect(2, 2, w - 4, h / 4);
        g2.setClip(oldClip);
    }

    private int paintLegend(Graphics2D g2, FontMetrics fm, int pad, int top, int w) {
        legendBounds.clear();
        int n = model.getSeriesCount();
        if (!showLegend || n < 2) {
            return top;
        }
        int x = pad + 2;
        int y = top;
        int rowH = fm.getHeight() + 6;
        for (int s = 0; s < n; s++) {
            String name = model.getSeriesName(s);
            int chip = 16 + fm.stringWidth(name) + 14;
            if (x + chip > w - pad && x > pad + 2) {
                x = pad + 2;
                y += rowH;
            }
            Color c = seriesColor(s);
            boolean on = visible(s);
            g2.setColor(on ? c : FColors.withAlpha(c, 70));
            if (on) {
                g2.fill(new Ellipse2D.Double(x, y + fm.getHeight() / 2.0 - 4.5, 9, 9));
            } else {
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Ellipse2D.Double(x, y + fm.getHeight() / 2.0 - 4.5, 9, 9));
            }
            g2.setColor(on ? text() : FColors.withAlpha(text(), 110));
            g2.drawString(name, x + 15, y + fm.getAscent());
            legendBounds.add(new Rectangle2D.Double(x - 2, y, chip - 6, fm.getHeight()));
            x += chip;
        }
        return y + rowH;
    }

    private void paintGrid(Graphics2D g2, FontMetrics fm, String xTitle, String yTitle) {
        double bottom = plot.getY() + plot.getHeight();
        double right = plot.getX() + plot.getWidth();
        g2.setStroke(new BasicStroke(1f));
        for (double v = yMin; v <= yMax + yStep * 0.5; v += yStep) {
            double value = clean(v, yStep);
            int yy = (int) Math.round(py(value));
            boolean zero = value == 0 && yMin < 0;
            if (showGrid || zero) {
                g2.setColor(zero ? FColors.withAlpha(rim(), 150) : grid());
                g2.drawLine((int) plot.getX(), yy, (int) right, yy);
            }
            String label = format.format(value);
            g2.setColor(axisText());
            g2.drawString(label, (int) plot.getX() - fm.stringWidth(label) - 8, yy + fm.getAscent() / 2 - 2);
        }
        int lastRight = Integer.MIN_VALUE;
        for (double v = xMin; v <= xMax + xStep * 0.5; v += xStep) {
            double value = clean(v, xStep);
            int xx = (int) Math.round(px(value));
            boolean zero = value == 0 && xMin < 0;
            if (showGrid || zero) {
                g2.setColor(zero ? FColors.withAlpha(rim(), 150) : grid());
                g2.drawLine(xx, (int) plot.getY(), xx, (int) bottom);
            }
            String label = format.format(value);
            int lx = xx - fm.stringWidth(label) / 2;
            if (lx > lastRight + 6) {
                g2.setColor(axisText());
                g2.drawString(label, lx, (int) bottom + fm.getAscent() + 5);
                lastRight = lx + fm.stringWidth(label);
            }
        }
        g2.setColor(FColors.withAlpha(rim(), 110));
        g2.draw(new Line2D.Double(plot.getX(), plot.getY(), plot.getX(), bottom));
        g2.draw(new Line2D.Double(plot.getX(), bottom, right, bottom));
        g2.setColor(text());
        if (!xTitle.isEmpty()) {
            g2.drawString(xTitle, (int) (plot.getCenterX() - fm.stringWidth(xTitle) / 2.0),
                    (int) bottom + fm.getHeight() + fm.getAscent() + 6);
        }
        if (!yTitle.isEmpty()) {
            AffineTransform old = g2.getTransform();
            g2.rotate(-Math.PI / 2, 16 + fm.getAscent(), plot.getCenterY());
            g2.drawString(yTitle, (int) (16 + fm.getAscent() - fm.stringWidth(yTitle) / 2.0), (int) plot.getCenterY());
            g2.setTransform(old);
        }
    }

    private void paintTrendLines(Graphics2D g2) {
        for (int s = 0; s < model.getSeriesCount(); s++) {
            int n = model.getPointCount(s);
            if (!visible(s) || n < 2) {
                continue;
            }
            double sx = 0;
            double sy = 0;
            double sxx = 0;
            double sxy = 0;
            for (int i = 0; i < n; i++) {
                double x = model.getX(s, i);
                double y = model.getY(s, i);
                sx += x;
                sy += y;
                sxx += x * x;
                sxy += x * y;
            }
            double det = n * sxx - sx * sx;
            if (Math.abs(det) < 1e-12) {
                continue;   // alle Punkte über derselben Stelle: keine Gerade
            }
            double slope = (n * sxy - sx * sy) / det;
            double offset = (sy - slope * sx) / n;
            double end = xMin + (xMax - xMin) * Math.min(1.0, reveal);
            g2.setColor(FColors.withAlpha(seriesColor(s), 170));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[] {7, 6}, 0));
            g2.draw(new Line2D.Double(px(xMin), py(offset + slope * xMin), px(end), py(offset + slope * end)));
        }
    }

    private static double easeOutBack(double t) {
        double c = 1.70158;
        double u = t - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    private void paintPoints(Graphics2D g2) {
        double r = effectiveRadius();
        boolean halo = totalVisiblePoints() <= 300;
        double span = xMax - xMin;
        for (int s = 0; s < model.getSeriesCount(); s++) {
            if (!visible(s)) {
                continue;
            }
            Color c = seriesColor(s);
            Color soft = FColors.withAlpha(c, 46);
            Color body = FColors.withAlpha(c, 225);
            for (int i = 0; i < model.getPointCount(s); i++) {
                double x = model.getX(s, i);
                double fx = span <= 0 ? 0 : (x - xMin) / span;
                // von links nach rechts ins Bild wachsen
                double local = reveal >= 1.0 ? 1.0 : Math.max(0, Math.min(1, reveal * 1.7 - fx * 0.7));
                if (local <= 0) {
                    continue;
                }
                double rr = r * (reveal >= 1.0 ? 1.0 : Math.max(0.05, easeOutBack(local)));
                paintMarker(g2, px(x), py(model.getY(s, i)), rr, body, halo ? soft : null);
            }
        }
    }

    private void paintMarker(Graphics2D g2, double cx, double cy, double r, Color body, Color halo) {
        if (halo != null) {
            g2.setColor(halo);
            g2.fill(new Ellipse2D.Double(cx - r * 1.9, cy - r * 1.9, r * 3.8, r * 3.8));
        }
        g2.setColor(body);
        switch (marker) {
            case RING:
                g2.setStroke(new BasicStroke((float) Math.max(1.2, r * 0.36)));
                g2.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                break;
            case DIAMOND:
                Path2D.Double p = new Path2D.Double();
                p.moveTo(cx, cy - r * 1.2);
                p.lineTo(cx + r * 1.2, cy);
                p.lineTo(cx, cy + r * 1.2);
                p.lineTo(cx - r * 1.2, cy);
                p.closePath();
                g2.fill(p);
                break;
            default:
                g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                if (r >= 3) {
                    g2.setColor(new Color(255, 255, 255, 120));
                    g2.fill(new Ellipse2D.Double(cx - r * 0.5, cy - r * 0.6, r * 0.6, r * 0.6));
                }
                break;
        }
    }

    private void chip(Graphics2D g2, FontMetrics fm, String text, double cx, double cy, Color color) {
        int tw = fm.stringWidth(text);
        RoundRectangle2D box = new RoundRectangle2D.Double(cx - tw / 2.0 - 6, cy - fm.getHeight() / 2.0 - 1, tw + 12,
                fm.getHeight() + 2, 9, 9);
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getBackground(), 235));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(color, 210));
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(box);
        g2.setColor(text());
        g2.drawString(text, (int) (cx - tw / 2.0), (int) (cy + fm.getAscent() / 2.0 - 1));
    }

    /** Fadenkreuz des gewählten Punkts: Linien zu beiden Achsen, dort seine Werte. */
    private void paintSelection(Graphics2D g2, FontMetrics fm) {
        if (selectedIndex < 0 || selectedSeries >= model.getSeriesCount() || !visible(selectedSeries)
                || selectedIndex >= model.getPointCount(selectedSeries)) {
            return;
        }
        double x = model.getX(selectedSeries, selectedIndex);
        double y = model.getY(selectedSeries, selectedIndex);
        double cx = px(x);
        double cy = py(y);
        double bottom = plot.getY() + plot.getHeight();
        Color c = seriesColor(selectedSeries);
        float a = (float) Math.min(1.0, selectProgress);
        g2.setColor(FColors.withAlpha(c, (int) (170 * a)));
        g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 0, new float[] {4, 4}, 0));
        g2.draw(new Line2D.Double(plot.getX(), cy, cx, cy));
        g2.draw(new Line2D.Double(cx, cy, cx, bottom));
        double r = effectiveRadius();
        // der Ring zieht sich beim Wählen von außen auf den Punkt zusammen
        double ring = r + 5 + (1 - selectProgress) * 16;
        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(FColors.withAlpha(c, (int) (255 * a)));
        g2.draw(new Ellipse2D.Double(cx - ring, cy - ring, ring * 2, ring * 2));
        g2.setColor(FColors.withAlpha(Color.WHITE, (int) (230 * a)));
        g2.fill(new Ellipse2D.Double(cx - r * 0.45, cy - r * 0.45, r * 0.9, r * 0.9));
        chip(g2, fm, format.format(x), Math.max(plot.getX() + 20, Math.min(plot.getX() + plot.getWidth() - 20, cx)),
                bottom + fm.getHeight() / 2.0 + 5, c);
        chip(g2, fm, format.format(y), plot.getX() - fm.stringWidth(format.format(y)) / 2.0 - 9, cy, c);
    }

    private void paintHover(Graphics2D g2, FontMetrics fm) {
        if (hoverSeries < 0 || hoverAlpha < 0.02 || hoverSeries >= model.getSeriesCount() || !visible(hoverSeries)) {
            return;
        }
        int idx = hoverIndex >= 0 ? hoverIndex : -1;
        if (idx < 0 || idx >= model.getPointCount(hoverSeries)) {
            return;
        }
        float a = (float) Math.max(0, Math.min(1, hoverAlpha));
        double x = model.getX(hoverSeries, idx);
        double y = model.getY(hoverSeries, idx);
        double cx = px(x);
        double cy = py(y);
        Color c = seriesColor(hoverSeries);
        double r = effectiveRadius() + 3;
        g2.setColor(FColors.withAlpha(c, (int) (70 * a)));
        g2.fill(new Ellipse2D.Double(cx - r * 2, cy - r * 2, r * 4, r * 4));
        g2.setColor(FColors.withAlpha(c, (int) (255 * a)));
        g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        if (!showTooltip) {
            return;
        }
        String head = model.getLabel(hoverSeries, idx);
        if (head == null || head.isEmpty()) {
            head = model.getSeriesName(hoverSeries);
        } else if (model.getSeriesCount() > 1) {
            head = head + "  ·  " + model.getSeriesName(hoverSeries);
        }
        String xt = model.getXTitle() == null || model.getXTitle().isEmpty() ? "x" : model.getXTitle();
        String yt = model.getYTitle() == null || model.getYTitle().isEmpty() ? "y" : model.getYTitle();
        String[] names = {xt, yt};
        String[] values = {format.format(x), format.format(y)};
        Font bold = g2.getFont().deriveFont(Font.BOLD);
        FontMetrics bfm = g2.getFontMetrics(bold);
        int padBox = 9;
        int rowH = fm.getHeight() + 2;
        int contentW = bfm.stringWidth(head);
        for (int i = 0; i < 2; i++) {
            contentW = Math.max(contentW, fm.stringWidth(names[i] + "    " + values[i]));
        }
        int boxW = contentW + padBox * 2;
        int boxH = bfm.getHeight() + 4 + 2 * rowH + padBox * 2 - 2;
        double bx = cx + 14;
        if (bx + boxW > getWidth() - 6) {
            bx = cx - 14 - boxW;   // rechts kein Platz: auf die andere Seite des Punkts
        }
        double by = Math.max(6, Math.min(getHeight() - boxH - 6, cy - boxH / 2.0));
        RoundRectangle2D box = new RoundRectangle2D.Double(Math.max(6, bx), by, boxW, boxH, 12, 12);
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getBackground(), (int) (240 * a)));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(rim(), (int) (190 * a)));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(box);
        int tx = (int) box.getX() + padBox;
        int ty = (int) by + padBox;
        Font plain = g2.getFont();
        g2.setFont(bold);
        g2.setColor(FColors.withAlpha(text(), (int) (255 * a)));
        g2.drawString(head, tx, ty + bfm.getAscent());
        g2.setFont(plain);
        ty += bfm.getHeight() + 4;
        for (int i = 0; i < 2; i++) {
            g2.setColor(FColors.withAlpha(axisText(), (int) (255 * a)));
            g2.drawString(names[i], tx, ty + i * rowH + fm.getAscent());
            g2.setColor(FColors.withAlpha(text(), (int) (255 * a)));
            g2.drawString(values[i], tx + contentW - fm.stringWidth(values[i]), ty + i * rowH + fm.getAscent());
        }
    }

    // ================================================================== Bean-Properties

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? "" : title;
        repaint();
    }

    public String getValueFormat() {
        return valueFormat;
    }

    /** Muster für {@link DecimalFormat}, mit dem Achsen und Tooltip ihre Zahlen schreiben. */
    public void setValueFormat(String valueFormat) {
        if (valueFormat != null && !valueFormat.isEmpty()) {
            this.valueFormat = valueFormat;
            format.applyPattern(valueFormat);
            repaint();
        }
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        repaint();
    }

    public boolean isShowLegend() {
        return showLegend;
    }

    public void setShowLegend(boolean showLegend) {
        this.showLegend = showLegend;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
        repaint();
    }

    public boolean isShowTrendLine() {
        return showTrendLine;
    }

    /** Zieht je sichtbarer Reihe die Ausgleichsgerade (kleinste Quadrate). */
    public void setShowTrendLine(boolean showTrendLine) {
        this.showTrendLine = showTrendLine;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            timer.stop();
            reveal = 1.0;
            selectProgress = 1.0;
            hoverAlpha = hoverIndex >= 0 ? 1.0 : 0.0;
            repaint();
        }
    }

    public double getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(double animationSpeed) {
        this.animationSpeed = Math.max(0.02, Math.min(0.5, animationSpeed));
    }

    public float getPointRadius() {
        return pointRadius;
    }

    public void setPointRadius(float pointRadius) {
        this.pointRadius = Math.max(1.5f, Math.min(16f, pointRadius));
        repaint();
    }

    public FScatterMarker getMarker() {
        return marker;
    }

    public void setMarker(FScatterMarker marker) {
        this.marker = marker == null ? FScatterMarker.DOT : marker;
        repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = Math.max(0, arc);
        repaint();
    }

    /** Obere Farbe der Glasfläche; {@code null}: aus dem Thema. */
    public Color getPanelColorTop() {
        return panelColorTop;
    }

    public void setPanelColorTop(Color c) {
        panelColorTop = c;
        repaint();
    }

    /** Untere Farbe der Glasfläche; {@code null}: aus dem Thema. */
    public Color getPanelColorBottom() {
        return panelColorBottom;
    }

    public void setPanelColorBottom(Color c) {
        panelColorBottom = c;
        repaint();
    }

    public Color getGridColor() {
        return gridColor;
    }

    public void setGridColor(Color c) {
        gridColor = c;
        repaint();
    }

    public Color getTextColor() {
        return textColor;
    }

    public void setTextColor(Color c) {
        textColor = c;
        repaint();
    }

    public Color getAxisTextColor() {
        return axisTextColor;
    }

    public void setAxisTextColor(Color c) {
        axisTextColor = c;
        repaint();
    }
}
