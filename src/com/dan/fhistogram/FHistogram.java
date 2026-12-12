package com.dan.fhistogram;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * <b>FHistogram</b> &mdash; Häufigkeitsverteilung im F-Stil: aneinandergrenzende
 * Flüssigkeitssäulen, eine je Klasse.
 *
 * <p>Die Säulen stehen ohne Lücke auf der Werteachse, so breit wie ihre
 * Klasse; ungleich breite Klassen sind erlaubt. Ihre Höhe ist die Zahl der
 * Werte oder deren Anteil ({@link FHistogramScale}). Marken des Models
 * (Mittelwert, Median, ein Grenzwert) stehen als gestrichelte Linien mit
 * Fähnchen im Bild; auf Wunsch läuft die Summenkurve darüber
 * ({@link #setShowCumulative(boolean)}), abzulesen an der rechten Achse.</p>
 *
 * <p>Beim Laden steigen die Säulen von links nach rechts und schwingen kurz
 * über. Die Maus hebt eine Klasse hervor und nennt Grenzen, Anzahl und Anteil;
 * ein Klick wählt sie, die übrigen treten dann zurück. Klicks meldet ein
 * {@link FHistogramListener}, {@link #setSelectedBin(int)} setzt die Auswahl
 * von außen.</p>
 *
 * <pre>{@code
 * FHistogram h = new FHistogram();
 * h.setTitle("Wassertemperatur im Juli");
 * h.setModel(DefaultFHistogramModel.ofValues(values, 0, true));
 * h.setShowCumulative(true);
 * }</pre>
 *
 * <p>Farben und Schrift kommen aus dem {@link FTheme} und folgen einem
 * Themenwechsel. Die Animation treibt ein einziger 16-ms-Timer, der steht,
 * sobald nichts mehr läuft.</p>
 *
 * @author com.dan
 */
public class FHistogram extends JPanel {

    private static final long serialVersionUID = 1L;

    // ---- Stil; null heißt: aus dem Thema
    private Color liquidColorTop;
    private Color liquidColorBottom;
    private Color panelColorTop;
    private Color panelColorBottom;
    private int arc = 22;

    // ---- Darstellung
    private String title = "";
    private String valueFormat = "#,##0.##";
    private FHistogramScale scale = FHistogramScale.COUNT;
    private boolean showGrid = true;
    private boolean showValues = true;
    private boolean showMarkers = true;
    private boolean showCumulative;
    private boolean showTooltip = true;
    private boolean animated = true;
    private double animationSpeed = 0.085;
    private float unselectedAlpha = 0.5f;

    // ---- Zustand
    private final DecimalFormat format = new DecimalFormat("#,##0.##");
    private final DecimalFormat percent = new DecimalFormat("0.#");
    private transient FHistogramModel model = new DefaultFHistogramModel();
    private double reveal = 1.0;
    private int hoverBin = -1;
    private int shownHover = -1;
    private double hoverAlpha;
    private int selectedBin = -1;
    private transient Rectangle2D plot;
    private double yTop = 1;
    private double yStep = 0.2;
    private final transient List<Rectangle> binBoxes = new ArrayList<Rectangle>();
    private final transient List<FHistogramListener> listeners = new ArrayList<FHistogramListener>();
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

    public FHistogram() {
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
                setHover(binAt(e.getX(), e.getY()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setHover(-1);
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

    public FHistogramModel getModel() {
        return model;
    }

    public void setModel(FHistogramModel next) {
        if (next == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        model.removePropertyChangeListener(modelListener);
        model = next;
        model.addPropertyChangeListener(modelListener);
        onModelChanged();
    }

    private void onModelChanged() {
        selectedBin = -1;
        hoverBin = -1;
        shownHover = -1;
        hoverAlpha = 0;
        binBoxes.clear();
        replayReveal();
    }

    /** Lässt die Säulen noch einmal steigen. */
    public void replayReveal() {
        if (animated && isDisplayable()) {
            reveal = 0.0;
            ensureRunning();
        } else {
            // ohne Fenster läuft kein Timer: Die Säulen stehen sofort da
            reveal = 1.0;
        }
        repaint();
    }

    /**
     * Beendet das Einfahren sofort: Alle Säulen stehen in voller Höhe. Gedacht
     * für den Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        reveal = 1.0;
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
            reveal += Math.max(0.008, (1.0 - reveal) * animationSpeed + 0.004);
            if (reveal >= 0.999) {
                reveal = 1.0;
            } else {
                busy = true;
            }
        }
        double target = hoverBin >= 0 ? 1.0 : 0.0;
        if (Math.abs(hoverAlpha - target) > 0.01) {
            hoverAlpha += (target - hoverAlpha) * 0.25;
            busy = true;
        } else {
            hoverAlpha = target;
        }
        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    // ================================================================== Maus und Auswahl

    private int binAt(int mx, int my) {
        for (int i = 0; i < binBoxes.size(); i++) {
            if (binBoxes.get(i).contains(mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private void setHover(int bin) {
        if (bin == hoverBin) {
            return;
        }
        hoverBin = bin;
        if (bin >= 0) {
            shownHover = bin;   // der Tooltip blendet an seiner letzten Klasse aus
        }
        if (animated && isDisplayable()) {
            ensureRunning();
        } else {
            hoverAlpha = bin >= 0 ? 1.0 : 0.0;
        }
        repaint();
        for (FHistogramListener l : new ArrayList<FHistogramListener>(listeners)) {
            l.binHovered(this, bin);
        }
    }

    private void handleClick(int mx, int my) {
        selectedBin = binAt(mx, my);   // ein Klick ins Leere hebt die Auswahl auf
        repaint();
        for (FHistogramListener l : new ArrayList<FHistogramListener>(listeners)) {
            l.binSelected(this, selectedBin);
        }
    }

    /** Index der gewählten Klasse oder -1. */
    public int getSelectedBin() {
        return selectedBin;
    }

    /**
     * Wählt eine Klasse; -1 hebt die Auswahl auf. Die Zuhörer erfahren davon
     * nichts: Sie hören nur auf Klicks.
     */
    public void setSelectedBin(int bin) {
        int next = bin >= 0 && bin < model.getBinCount() ? bin : -1;
        if (next != selectedBin) {
            selectedBin = next;
            repaint();
        }
    }

    public void addFHistogramListener(FHistogramListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeFHistogramListener(FHistogramListener l) {
        listeners.remove(l);
    }

    /**
     * Fläche einer Klasse aus der letzten Zeichnung (die ganze Spalte, nicht
     * nur die Säule) oder {@code null}, solange noch nichts gezeichnet ist.
     */
    public Rectangle getBinBounds(int bin) {
        return bin >= 0 && bin < binBoxes.size() ? new Rectangle(binBoxes.get(bin)) : null;
    }

    /** Test-Hook: derselbe Weg wie ein Mausklick. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    // ================================================================== Rechnen

    private double total() {
        double t = 0;
        for (int i = 0; i < model.getBinCount(); i++) {
            t += Math.max(0, model.getCount(i));
        }
        return t;
    }

    /** Die Höhe einer Säule in der gewählten Skala. */
    private double height(int bin, double total) {
        double c = Math.max(0, model.getCount(bin));
        return scale == FHistogramScale.SHARE ? (total <= 0 ? 0 : c / total * 100.0) : c;
    }

    private boolean wholeCounts(int n) {
        for (int i = 0; i < n; i++) {
            double c = model.getCount(i);
            if (c != Math.rint(c)) {
                return false;
            }
        }
        return true;
    }

    private static double niceStep(double max, int ticks) {
        double raw = max / Math.max(1, ticks);
        double pow = Math.pow(10, Math.floor(Math.log10(raw)));
        double f = raw / pow;
        return (f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10) * pow;
    }

    private static double easeOutBack(double t) {
        double c = 1.70158;
        double u = t - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    private double px(double value) {
        int n = model.getBinCount();
        double lo = model.getLowerBound(0);
        double hi = model.getUpperBound(n - 1);
        return plot.getX() + (hi <= lo ? 0.5 : (value - lo) / (hi - lo)) * plot.getWidth();
    }

    // ================================================================== Farben

    private Color top() {
        return liquidColorTop != null ? liquidColorTop : FTheme.getInstance().getPrimary();
    }

    private Color bottom() {
        return liquidColorBottom != null ? liquidColorBottom : FTheme.getInstance().getAccent();
    }

    private Color text() {
        return FTheme.getInstance().getText();
    }

    private Color muted() {
        return FTheme.getInstance().getTextMuted();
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
            int pad = 16;
            int y = pad;
            if (!title.isEmpty()) {
                g2.setFont(font.deriveFont(Font.BOLD, font.getSize2D() + 2f));
                g2.setColor(text());
                g2.drawString(title, pad + 2, y + g2.getFontMetrics().getAscent());
                y += g2.getFontMetrics().getHeight() + 4;
                g2.setFont(font);
            }
            int n = model.getBinCount();
            binBoxes.clear();
            if (n == 0) {
                plot = null;
                String msg = "Keine Werte";
                g2.setColor(muted());
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                return;
            }
            double total = total();
            double max = 0;
            for (int i = 0; i < n; i++) {
                max = Math.max(max, height(i, total));
            }
            String valueTitle = model.getValueTitle() == null ? "" : model.getValueTitle();
            boolean markers = showMarkers && model.getMarkerCount() > 0;
            int topRoom = (markers ? fm.getHeight() + 8 : 6) + (showValues ? fm.getHeight() : 0);
            int bottomRoom = pad + fm.getHeight() + 6 + (valueTitle.isEmpty() ? 0 : fm.getHeight() + 2);
            int plotH = Math.max(20, h - y - topRoom - bottomRoom);
            yStep = niceStep(max <= 0 ? 1 : max, Math.max(2, plotH / 46));
            if (scale == FHistogramScale.COUNT && wholeCounts(n)) {
                // gezählt wird in ganzen Stücken: keine halben Striche an der Achse
                yStep = yStep < 1 ? 1 : yStep == 2.5 ? 5 : yStep;
            }
            yTop = Math.max(yStep, Math.ceil((max <= 0 ? 1 : max) / yStep - 1e-9) * yStep);
            int labelW = 0;
            for (double v = 0; v <= yTop + yStep * 0.5; v += yStep) {
                labelW = Math.max(labelW, fm.stringWidth(yLabel(v)));
            }
            int left = pad + labelW + 10;
            int right = pad + 4 + (showCumulative ? fm.stringWidth("100 %") + 8 : 0);
            plot = new Rectangle2D.Double(left, y + topRoom, Math.max(20, w - left - right), plotH);

            paintGrid(g2, fm, valueTitle);
            paintBars(g2, fm, total);
            if (showCumulative) {
                paintCumulative(g2, fm, total);
            }
            if (markers) {
                paintMarkers(g2, fm);
            }
            paintHover(g2, fm, total);
        } finally {
            g2.dispose();
        }
    }

    private String yLabel(double v) {
        double clean = Math.abs(v) < yStep * 1e-9 ? 0 : Math.round(v / yStep) * yStep;
        return scale == FHistogramScale.SHARE ? percent.format(clean) + " %" : format.format(clean);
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

    private void paintGrid(Graphics2D g2, FontMetrics fm, String valueTitle) {
        double base = plot.getY() + plot.getHeight();
        double right = plot.getX() + plot.getWidth();
        g2.setStroke(new BasicStroke(1f));
        for (double v = 0; v <= yTop + yStep * 0.5; v += yStep) {
            int yy = (int) Math.round(base - v / yTop * plot.getHeight());
            if (showGrid) {
                g2.setColor(FColors.withAlpha(rim(), 30));
                g2.drawLine((int) plot.getX(), yy, (int) right, yy);
            }
            String label = yLabel(v);
            g2.setColor(muted());
            g2.drawString(label, (int) plot.getX() - fm.stringWidth(label) - 8, yy + fm.getAscent() / 2 - 2);
        }
        // Grenzen der Klassen an der Werteachse, ausgedünnt, wo sie sich überschrieben
        int n = model.getBinCount();
        int lastRight = Integer.MIN_VALUE;
        for (int i = 0; i <= n; i++) {
            double value = i < n ? model.getLowerBound(i) : model.getUpperBound(n - 1);
            String label = format.format(value);
            int xx = (int) Math.round(px(value));
            int lx = Math.max(4, Math.min(getWidth() - fm.stringWidth(label) - 4, xx - fm.stringWidth(label) / 2));
            if (lx > lastRight + 8) {
                g2.setColor(FColors.withAlpha(rim(), 110));
                g2.drawLine(xx, (int) base, xx, (int) base + 4);
                g2.setColor(muted());
                g2.drawString(label, lx, (int) base + fm.getAscent() + 6);
                lastRight = lx + fm.stringWidth(label);
            }
        }
        g2.setColor(FColors.withAlpha(rim(), 110));
        g2.draw(new Line2D.Double(plot.getX(), plot.getY(), plot.getX(), base));
        g2.draw(new Line2D.Double(plot.getX(), base, right, base));
        if (!valueTitle.isEmpty()) {
            g2.setColor(text());
            g2.drawString(valueTitle, (int) (plot.getCenterX() - fm.stringWidth(valueTitle) / 2.0),
                    (int) base + fm.getHeight() + fm.getAscent() + 7);
        }
    }

    private void paintBars(Graphics2D g2, FontMetrics fm, double total) {
        int n = model.getBinCount();
        double base = plot.getY() + plot.getHeight();
        Composite solid = g2.getComposite();
        Composite faded = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.05f, Math.min(1f, unselectedAlpha)));
        int selected = selectedBin < n ? selectedBin : -1;
        Color top = top();
        Color bottom = bottom();
        for (int i = 0; i < n; i++) {
            double x0 = px(model.getLowerBound(i));
            double x1 = px(model.getUpperBound(i));
            binBoxes.add(new Rectangle((int) Math.floor(x0), (int) plot.getY(), Math.max(1, (int) Math.ceil(x1 - x0)),
                    (int) plot.getHeight() + fm.getHeight() + 8));
            double value = height(i, total);
            // von links nach rechts steigen, mit kurzem Überschwingen
            double local = reveal >= 1.0 ? 1.0 : Math.max(0, Math.min(1, reveal * 1.6 - (double) i / n * 0.6));
            double grow = reveal >= 1.0 ? 1.0 : Math.max(0, easeOutBack(local));
            double bh = value / yTop * plot.getHeight() * grow;
            double gap = x1 - x0 > 6 ? 1.0 : 0.0;
            double bx = x0 + gap;
            double bw = Math.max(1, x1 - x0 - 2 * gap);
            boolean isSelected = i == selected;
            boolean hot = i == hoverBin || isSelected;
            g2.setComposite(selected >= 0 && !isSelected ? faded : solid);
            if (bh >= 1) {
                paintColumn(g2, bx, base - bh, bw, bh, top, bottom, hot, value / yTop);
            }
            if (isSelected) {
                g2.setColor(FColors.withAlpha(top, 60));
                g2.fill(new Rectangle2D.Double(x0, plot.getY(), x1 - x0, plot.getHeight() - bh));
                g2.setColor(FColors.withAlpha(top, 230));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Line2D.Double(x0 + 1, base + 1, x1 - 1, base + 1));
            }
            if (showValues && local >= 0.98 && value > 0) {
                String label = scale == FHistogramScale.SHARE ? percent.format(value) + " %" : format.format(value);
                if (fm.stringWidth(label) <= x1 - x0 + 2 || isSelected) {
                    g2.setColor(isSelected ? text() : muted());
                    g2.drawString(label, (int) ((x0 + x1) / 2 - fm.stringWidth(label) / 2.0), (int) (base - bh) - 4);
                }
            }
        }
        g2.setComposite(solid);
    }

    /** Eine Flüssigkeitssäule: oben die helle Farbe, zum Boden hin die dunkle, links der Glanz des Glases. */
    private void paintColumn(Graphics2D g2, double x, double y, double w, double h, Color top, Color bottom, boolean hot,
                             double level) {
        double base = y + h;
        // die Farbe folgt der Füllhöhe: Eine niedrige Säule bleibt in der Bodenfarbe
        Color head = FColors.blend(bottom, top, (float) Math.max(0, Math.min(1, 0.25 + level * 0.75)));
        if (hot) {
            head = FColors.lighten(head, 0.18f);
        }
        float r = (float) Math.min(8, w / 3);
        Shape body = new RoundRectangle2D.Double(x, y, w, h + r, r, r);
        Shape oldClip = g2.getClip();
        g2.clip(new Rectangle2D.Double(x - 1, y - 1, w + 2, h + 1));
        g2.setPaint(new GradientPaint(0, (float) y, FColors.withAlpha(head, 235), 0, (float) base,
                FColors.withAlpha(FColors.darken(bottom, 0.25f), 215)));
        g2.fill(body);
        if (w >= 7) {
            g2.setColor(new Color(255, 255, 255, hot ? 60 : 38));
            g2.fill(new RoundRectangle2D.Double(x + Math.max(1.5, w * 0.10), y + 3, Math.max(1.5, w * 0.16), Math.max(0, h - 6), 3, 3));
        }
        g2.setColor(FColors.withAlpha(FColors.lighten(head, 0.35f), hot ? 230 : 150));
        g2.setStroke(new BasicStroke(hot ? 1.5f : 1f));
        g2.draw(body);
        g2.setClip(oldClip);
        if (w >= 10 && h >= 6) {
            // der Spiegel der Flüssigkeit
            g2.setColor(new Color(255, 255, 255, hot ? 110 : 70));
            g2.fill(new Ellipse2D.Double(x + w * 0.14, y + 1, w * 0.72, Math.min(4, h * 0.2)));
        }
    }

    private void paintCumulative(Graphics2D g2, FontMetrics fm, double total) {
        int n = model.getBinCount();
        if (total <= 0) {
            return;
        }
        double base = plot.getY() + plot.getHeight();
        double right = plot.getX() + plot.getWidth();
        Color c = text();
        g2.setColor(muted());
        for (int p = 0; p <= 100; p += 25) {
            String label = p + " %";
            g2.drawString(label, (int) right + 8, (int) (base - p / 100.0 * plot.getHeight()) + fm.getAscent() / 2 - 2);
        }
        Path2D.Double path = new Path2D.Double();
        path.moveTo(px(model.getLowerBound(0)), base);
        double sum = 0;
        double shown = Math.min(1.0, reveal);
        List<double[]> dots = new ArrayList<double[]>();
        for (int i = 0; i < n; i++) {
            if ((double) (i + 1) / n > shown + 1e-9) {
                break;
            }
            sum += Math.max(0, model.getCount(i));
            double x = px(model.getUpperBound(i));
            double y = base - sum / total * plot.getHeight();
            path.lineTo(x, y);
            dots.add(new double[] {x, y});
        }
        g2.setColor(FColors.withAlpha(c, 200));
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);
        if (n <= 40) {
            for (double[] d : dots) {
                g2.setColor(FTheme.getInstance().getBackground());
                g2.fill(new Ellipse2D.Double(d[0] - 3, d[1] - 3, 6, 6));
                g2.setColor(FColors.withAlpha(c, 220));
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(new Ellipse2D.Double(d[0] - 3, d[1] - 3, 6, 6));
            }
        }
    }

    private void paintMarkers(Graphics2D g2, FontMetrics fm) {
        int n = model.getBinCount();
        double lo = model.getLowerBound(0);
        double hi = model.getUpperBound(n - 1);
        double base = plot.getY() + plot.getHeight();
        double lastRight = Double.NEGATIVE_INFINITY;
        for (int m = 0; m < model.getMarkerCount(); m++) {
            double value = model.getMarkerValue(m);
            if (Double.isNaN(value) || value < lo || value > hi) {
                continue;
            }
            double x = px(value);
            g2.setColor(FColors.withAlpha(text(), 190));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 0, new float[] {5, 4}, 0));
            g2.draw(new Line2D.Double(x, plot.getY() - 2, x, base));
            String label = model.getMarkerLabel(m) + " " + format.format(value);
            int tw = fm.stringWidth(label);
            double fx = Math.max(6, Math.min(getWidth() - tw - 18, x - tw / 2.0 - 6));
            if (fx < lastRight + 6) {
                continue;   // zwei Marken dicht beieinander: Die zweite behält ihre Linie, verliert das Fähnchen
            }
            RoundRectangle2D flag = new RoundRectangle2D.Double(fx, plot.getY() - fm.getHeight() - (showValues ? fm.getHeight() : 0) - 5,
                    tw + 12, fm.getHeight() + 2, 9, 9);
            g2.setColor(FColors.withAlpha(FTheme.getInstance().getBackground(), 235));
            g2.fill(flag);
            g2.setColor(FColors.withAlpha(rim(), 200));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(flag);
            g2.setColor(text());
            g2.drawString(label, (int) fx + 6, (int) flag.getY() + fm.getAscent() + 1);
            lastRight = fx + tw + 12;
        }
    }

    private void paintHover(Graphics2D g2, FontMetrics fm, double total) {
        int bin = hoverBin >= 0 ? hoverBin : shownHover;
        if (!showTooltip || bin < 0 || bin >= model.getBinCount() || hoverAlpha < 0.02 || bin >= binBoxes.size()) {
            return;
        }
        float a = (float) Math.max(0, Math.min(1, hoverAlpha));
        double c = Math.max(0, model.getCount(bin));
        String head = format.format(model.getLowerBound(bin)) + " bis " + format.format(model.getUpperBound(bin));
        String[] names = {"Anzahl", "Anteil"};
        String[] values = {format.format(c), percent.format(total <= 0 ? 0 : c / total * 100.0) + " %"};
        Font plain = g2.getFont();
        Font bold = plain.deriveFont(Font.BOLD);
        FontMetrics bfm = g2.getFontMetrics(bold);
        int padBox = 9;
        int rowH = fm.getHeight() + 2;
        int contentW = bfm.stringWidth(head);
        for (int i = 0; i < 2; i++) {
            contentW = Math.max(contentW, fm.stringWidth(names[i] + "    " + values[i]));
        }
        int boxW = contentW + padBox * 2;
        int boxH = bfm.getHeight() + 4 + 2 * rowH + padBox * 2 - 2;
        Rectangle col = binBoxes.get(bin);
        double bx = Math.max(6, Math.min(getWidth() - boxW - 6, col.getCenterX() - boxW / 2.0));
        double by = Math.max(6, plot.getY() + 6);
        RoundRectangle2D box = new RoundRectangle2D.Double(bx, by, boxW, boxH, 12, 12);
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getBackground(), (int) (240 * a)));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(rim(), (int) (190 * a)));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(box);
        int tx = (int) bx + padBox;
        int ty = (int) by + padBox;
        g2.setFont(bold);
        g2.setColor(FColors.withAlpha(text(), (int) (255 * a)));
        g2.drawString(head, tx, ty + bfm.getAscent());
        g2.setFont(plain);
        ty += bfm.getHeight() + 4;
        for (int i = 0; i < 2; i++) {
            g2.setColor(FColors.withAlpha(muted(), (int) (255 * a)));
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

    public FHistogramScale getScale() {
        return scale;
    }

    public void setScale(FHistogramScale scale) {
        this.scale = scale == null ? FHistogramScale.COUNT : scale;
        repaint();
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        repaint();
    }

    public boolean isShowValues() {
        return showValues;
    }

    /** Schreibt die Höhe über jede Säule, soweit die Zahl in ihre Breite passt. */
    public void setShowValues(boolean showValues) {
        this.showValues = showValues;
        repaint();
    }

    public boolean isShowMarkers() {
        return showMarkers;
    }

    public void setShowMarkers(boolean showMarkers) {
        this.showMarkers = showMarkers;
        repaint();
    }

    public boolean isShowCumulative() {
        return showCumulative;
    }

    /** Legt die Summenkurve über die Säulen; ihre Achse von 0 bis 100 % steht rechts. */
    public void setShowCumulative(boolean showCumulative) {
        this.showCumulative = showCumulative;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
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
            hoverAlpha = hoverBin >= 0 ? 1.0 : 0.0;
            repaint();
        }
    }

    public double getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(double animationSpeed) {
        this.animationSpeed = Math.max(0.02, Math.min(0.5, animationSpeed));
    }

    public float getUnselectedAlpha() {
        return unselectedAlpha;
    }

    /** Deckkraft der nicht gewählten Säulen, solange eine Klasse gewählt ist (0..1). */
    public void setUnselectedAlpha(float unselectedAlpha) {
        this.unselectedAlpha = Math.max(0.05f, Math.min(1f, unselectedAlpha));
        repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = Math.max(0, arc);
        repaint();
    }

    /** Farbe der Flüssigkeit an der Oberfläche; {@code null}: die Primärfarbe des Themas. */
    public Color getLiquidColorTop() {
        return liquidColorTop;
    }

    public void setLiquidColorTop(Color c) {
        liquidColorTop = c;
        repaint();
    }

    /** Farbe der Flüssigkeit am Boden; {@code null}: die Akzentfarbe des Themas. */
    public Color getLiquidColorBottom() {
        return liquidColorBottom;
    }

    public void setLiquidColorBottom(Color c) {
        liquidColorBottom = c;
        repaint();
    }

    public Color getPanelColorTop() {
        return panelColorTop;
    }

    public void setPanelColorTop(Color c) {
        panelColorTop = c;
        repaint();
    }

    public Color getPanelColorBottom() {
        return panelColorBottom;
    }

    public void setPanelColorBottom(Color c) {
        panelColorBottom = c;
        repaint();
    }
}
