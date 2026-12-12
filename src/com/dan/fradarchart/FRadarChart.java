package com.dan.fradarchart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * FRadarChart — Spin-/Radar-Diagramm im F-Style (Laboratory Dark).
 *
 * <p>Multi-dimensionale Datenserien als Polygone auf N Achsen-Strahlen,
 * mit polygonalen Grid-Ringen, integrierter klickbarer Legende und
 * Glas-Popup beim Hovern.</p>
 *
 * <p>Animationen (ein einziger 16-ms-Timer):</p>
 * <ul>
 *   <li><b>Intro-Sweep</b> — Polygone wachsen vom Zentrum mit Overshoot
 *       (~600 ms, gestaffelt pro Serie)</li>
 *   <li><b>Morphing</b> — Wert-Aenderungen gleiten kontinuierlich</li>
 *   <li><b>Hover-Wobble</b> — gehoverte Serie pulsiert radial + Glow</li>
 *   <li><b>Toggle-Fade</b> — Serien blenden weich ein/aus (Legende-Klick)</li>
 * </ul>
 *
 * F-Style / com.dan — Java 8, NetBeans-Palette-tauglich.
 */
public class FRadarChart extends JPanel {

    private static final long serialVersionUID = 1L;

    // ------------------------------------------------------------------
    // Daten
    // ------------------------------------------------------------------

    private FRadarChartModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            syncAnimationState(false);
            revalidate();
            repaint();
            ensureRunning();
        }
    };

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    private boolean showGrid = true;
    private int gridRingCount = 5;
    private boolean showAxisLabels = true;
    private boolean legendVisible = true;
    private boolean glowEnabled = true;
    private boolean animated = true;
    private boolean introEnabled = true;
    private boolean morphEnabled = true;
    private int introDurationMs = 600;
    private int introStaggerMs = 90;
    private float seriesStrokeWidth = 2.0f;
    private int fillAlpha = 70;
    private float axisLabelDistance = 1.14f;
    private float wobbleAmplitude = 0.030f;
    private float gridStrokeWidth = 0.8f;

    /** null = Farbe folgt dem FTheme. */
    private Color chartBackground = null;
    private Color gridColor = null;
    private Color labelColor = null;
    private Color glowColor = null;

    // ------------------------------------------------------------------
    // Animations-Zustand (nicht Bean)
    // ------------------------------------------------------------------

    private final Timer timer;

    /** Angezeigte (geanimte) normierte Werte je Serie. */
    private final List<float[]> displayValues = new ArrayList<float[]>();
    /** Ziel-Werte (normiert) je Serie. */
    private final List<float[]> targetValues = new ArrayList<float[]>();
    /** Intro-Fortschritt je Serie: 0..1 (zeitbasiert, easeOutBack). */
    private final List<Float> introProgress = new ArrayList<Float>();
    /** Sichtbarkeits-Fortschritt je Serie: 0..1 (Toggle-Fade). */
    private final List<Float> visProgress = new ArrayList<Float>();
    /** Hover-Fortschritt je Serie: 0..1 (Glow/Wobble-Blend). */
    private final List<Float> hoverProgress = new ArrayList<Float>();

    private long introStartNanos = -1L;
    private boolean introRunning = false;

    private double wobblePhase = 0.0;
    private int hoverSeriesIndex = -1;
    private Point mousePos = null;
    private boolean mouseInside = false;

    /** Gewaehlte Achse oder -1. */
    private int selectedDimension = -1;
    private boolean showRingValues = false;
    private float axisLabelSpace = 34f;
    private final List<FRadarChartListener> chartListeners = new ArrayList<FRadarChartListener>();

    /** Legende: Hit-Rechtecke je Serie (im paint befuellt). */
    private final List<Rectangle> legendHitRects = new ArrayList<Rectangle>();

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            repaint();
        }
    };

    private static final int LEGEND_HEIGHT = 34;

    // ------------------------------------------------------------------
    // Konstruktion
    // ------------------------------------------------------------------

    /** No-arg Konstruktor (NetBeans-GUI-Builder) — mit Demo-Model. */
    public FRadarChart() {
        this(createDemoModel());
    }

    public FRadarChart(FRadarChartModel model) {
        setOpaque(false);
        setPreferredSize(new java.awt.Dimension(420, 380));

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                animationTick();
            }
        });
        timer.setCoalesce(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mousePos = e.getPoint();
                mouseInside = true;
                updateHover(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseInside = false;
                mousePos = null;
                setHoverIndex(-1);
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        setModel(model);
    }

    /** Kleines Demo-Model, damit die Komponente im GUI-Builder sofort etwas zeigt. */
    private static FRadarChartModel createDemoModel() {
        DefaultFRadarChartModel m = new DefaultFRadarChartModel(
                FRadarDimension.of("Tempo", 0, 100),
                FRadarDimension.of("Praezision", 0, 100),
                FRadarDimension.of("Stabilitaet", 0, 100),
                FRadarDimension.of("Effizienz", 0, 100),
                FRadarDimension.of("Komfort", 0, 100),
                FRadarDimension.of("Wartung", 0, 100));
        m.addSeries(FRadarSeries.of("System A", FIconPaint.TURQUOISE, 85, 70, 92, 64, 78, 55));
        m.addSeries(FRadarSeries.of("System B", FIconPaint.WINE_RED, 58, 88, 61, 90, 52, 80));
        return m;
    }

    // ------------------------------------------------------------------
    // Model-API
    // ------------------------------------------------------------------

    public FRadarChartModel getModel() {
        return model;
    }

    public void setModel(FRadarChartModel newModel) {
        if (model != null) {
            model.removePropertyChangeListener(modelListener);
        }
        model = (newModel != null) ? newModel : new DefaultFRadarChartModel();
        model.addPropertyChangeListener(modelListener);
        syncAnimationState(true);
        if (introEnabled && animated) {
            restartIntroAnimation();
        }
        repaint();
    }

    /** Startet den Intro-Sweep erneut (z. B. nach Sichtbarwerden eines Tabs). */
    public void restartIntroAnimation() {
        introStartNanos = System.nanoTime();
        introRunning = true;
        for (int i = 0; i < introProgress.size(); i++) {
            introProgress.set(i, Float.valueOf(0f));
        }
        ensureRunning();
        repaint();
    }

    /** Sichtbarkeit einer Serie umschalten (Index) — mit Toggle-Fade. */
    public void toggleSeries(int index) {
        List<FRadarSeries> list = model.getSeries();
        if (index < 0 || index >= list.size()) {
            return;
        }
        FRadarSeries s = list.get(index);
        s.setVisible(!s.isVisible());
        ensureRunning();
        repaint();
    }

    /** Sichtbarkeit einer Serie umschalten (Name, case-insensitiv). */
    public void toggleSeries(String name) {
        List<FRadarSeries> list = model.getSeries();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getName().equalsIgnoreCase(name)) {
                toggleSeries(i);
                return;
            }
        }
    }

    // ------------------------------------------------------------------
    // Auswahl einer Achse
    // ------------------------------------------------------------------

    private void handleClick(int x, int y) {
        int li = legendIndexAt(new Point(x, y));
        if (li >= 0) {
            toggleSeries(li);
            return;
        }
        selectedDimension = dimensionAt(x, y);
        repaint();
        for (FRadarChartListener l : new ArrayList<FRadarChartListener>(chartListeners)) {
            l.dimensionSelected(this, selectedDimension);
        }
    }

    /** Die Achse, zu der ein Punkt der Flaeche gehoert (die naechste im Winkel), oder -1 ausserhalb des Netzes. */
    private int dimensionAt(int x, int y) {
        int dims = model.getDimensionCount();
        if (dims < 3) {
            return -1;
        }
        double dx = x - centerX();
        double dy = y - centerY();
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < 6 || dist > plotRadius() * 1.32f) {
            return -1;
        }
        double a = normAngle(Math.atan2(dy, dx) + Math.PI / 2.0);
        int d = (int) Math.round(a / (Math.PI * 2.0) * dims);
        return ((d % dims) + dims) % dims;
    }

    /** Die gewaehlte Achse oder -1. */
    public int getSelectedDimension() {
        return selectedDimension < model.getDimensionCount() ? selectedDimension : -1;
    }

    /** Markiert eine Achse (oder hebt mit -1 die Markierung auf), ohne die Zuhoerer zu rufen. */
    public void setSelectedDimension(int dimension) {
        int next = dimension >= 0 && dimension < model.getDimensionCount() ? dimension : -1;
        if (next != selectedDimension) {
            selectedDimension = next;
            repaint();
        }
    }

    public void addFRadarChartListener(FRadarChartListener l) {
        if (l != null && !chartListeners.contains(l)) {
            chartListeners.add(l);
        }
    }

    public void removeFRadarChartListener(FRadarChartListener l) {
        chartListeners.remove(l);
    }

    /**
     * Das aeussere Ende einer Achse in der Komponente oder {@code null},
     * wenn es die Achse nicht gibt.
     */
    public Point getDimensionPoint(int dimension) {
        int dims = model.getDimensionCount();
        if (dims < 3 || dimension < 0 || dimension >= dims) {
            return null;
        }
        double a = axisAngle(dimension, dims);
        float r = plotRadius();
        return new Point(Math.round(centerX() + (float) (r * Math.cos(a))), Math.round(centerY() + (float) (r * Math.sin(a))));
    }

    /** Test-Hook: derselbe Weg wie ein Mausklick. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    /**
     * Beendet Intro, Morphing und Ein-/Ausblenden sofort. Gedacht fuer den
     * Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        introRunning = false;
        List<FRadarSeries> list = model.getSeries();
        for (int i = 0; i < introProgress.size(); i++) {
            introProgress.set(i, Float.valueOf(1f));
            if (i < list.size()) {
                visProgress.set(i, Float.valueOf(list.get(i).isVisible() ? 1f : 0f));
            }
            float[] disp = displayValues.get(i);
            float[] tgt = targetValues.get(i);
            System.arraycopy(tgt, 0, disp, 0, Math.min(tgt.length, disp.length));
        }
        repaint();
    }

    /** Aktuell gehoverte Serie oder null. */
    public FRadarSeries getHoveredSeries() {
        List<FRadarSeries> list = model.getSeries();
        return (hoverSeriesIndex >= 0 && hoverSeriesIndex < list.size())
                ? list.get(hoverSeriesIndex) : null;
    }

    // ------------------------------------------------------------------
    // Animations-Zustand synchronisieren
    // ------------------------------------------------------------------

    /**
     * Gleicht die Animations-Listen an das Model an.
     *
     * @param hardReset true = Display-Werte auf 0 (fuer Intro),
     *                  false = bestehende Display-Werte behalten (Morph)
     */
    private void syncAnimationState(boolean hardReset) {
        int dims = model.getDimensionCount();
        List<FRadarSeries> list = model.getSeries();
        int n = list.size();

        while (displayValues.size() > n) {
            displayValues.remove(displayValues.size() - 1);
            targetValues.remove(targetValues.size() - 1);
            introProgress.remove(introProgress.size() - 1);
            visProgress.remove(visProgress.size() - 1);
            hoverProgress.remove(hoverProgress.size() - 1);
        }
        while (displayValues.size() < n) {
            displayValues.add(new float[dims]);
            targetValues.add(new float[dims]);
            introProgress.add(Float.valueOf(introRunning ? 0f : 1f));
            visProgress.add(Float.valueOf(1f));
            hoverProgress.add(Float.valueOf(0f));
        }

        List<FRadarDimension> dl = model.getDimensions();
        for (int i = 0; i < n; i++) {
            FRadarSeries s = list.get(i);
            float[] tgt = targetValues.get(i);
            float[] disp = displayValues.get(i);
            if (tgt.length != dims) {
                tgt = new float[dims];
                targetValues.set(i, tgt);
            }
            if (disp.length != dims) {
                float[] nd = new float[dims];
                System.arraycopy(disp, 0, nd, 0, Math.min(disp.length, dims));
                disp = nd;
                displayValues.set(i, disp);
            }
            for (int d = 0; d < dims; d++) {
                tgt[d] = dl.get(d).normalize(s.valueAt(d));
                if (hardReset || !morphEnabled || !animated) {
                    disp[d] = tgt[d];
                }
            }
        }
        if (hardReset && introEnabled && animated) {
            // Intro startet bei Skalierung 0 — displayValues bleiben = target,
            // die Skalierung uebernimmt der Intro-Faktor.
            for (int i = 0; i < introProgress.size(); i++) {
                introProgress.set(i, Float.valueOf(0f));
            }
        }
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        }
    }

    private void animationTick() {
        boolean busy = false;
        double settle = FTheme.getInstance().getAnimationConfig().settleThreshold;

        // 1) Intro-Sweep (zeitbasiert, gestaffelt, easeOutBack)
        if (introRunning) {
            long elapsedMs = (System.nanoTime() - introStartNanos) / 1000000L;
            boolean allDone = true;
            for (int i = 0; i < introProgress.size(); i++) {
                float t = (elapsedMs - (long) i * introStaggerMs) / (float) introDurationMs;
                t = Math.max(0f, Math.min(1f, t));
                introProgress.set(i, Float.valueOf(t));
                if (t < 1f) {
                    allDone = false;
                }
            }
            if (allDone) {
                introRunning = false;
            } else {
                busy = true;
            }
        }

        // 2) Morphing der Werte
        for (int i = 0; i < displayValues.size(); i++) {
            float[] disp = displayValues.get(i);
            float[] tgt = targetValues.get(i);
            for (int d = 0; d < disp.length && d < tgt.length; d++) {
                float diff = tgt[d] - disp[d];
                if (Math.abs(diff) > settle) {
                    disp[d] += diff * 0.16f;
                    busy = true;
                } else {
                    disp[d] = tgt[d];
                }
            }
        }

        // 3) Toggle-Fade (Sichtbarkeit)
        List<FRadarSeries> list = model.getSeries();
        for (int i = 0; i < visProgress.size() && i < list.size(); i++) {
            float target = list.get(i).isVisible() ? 1f : 0f;
            float v = visProgress.get(i).floatValue();
            float diff = target - v;
            if (Math.abs(diff) > settle) {
                visProgress.set(i, Float.valueOf(v + diff * 0.14f));
                busy = true;
            } else if (v != target) {
                visProgress.set(i, Float.valueOf(target));
            }
        }

        // 4) Hover-Blend + Wobble
        boolean anyHover = false;
        for (int i = 0; i < hoverProgress.size(); i++) {
            float target = (i == hoverSeriesIndex) ? 1f : 0f;
            float v = hoverProgress.get(i).floatValue();
            float diff = target - v;
            if (Math.abs(diff) > settle) {
                double speed = (diff > 0)
                        ? FTheme.getInstance().getAnimationConfig().hoverEaseIn
                        : FTheme.getInstance().getAnimationConfig().hoverEaseOut;
                hoverProgress.set(i, Float.valueOf(v + diff * (float) speed));
                busy = true;
            } else if (v != target) {
                hoverProgress.set(i, Float.valueOf(target));
            }
            if (hoverProgress.get(i).floatValue() > 0.01f) {
                anyHover = true;
            }
        }
        if (anyHover) {
            wobblePhase += 0.09;
            busy = true; // solange gehovert wird, pulsiert die Serie
        }

        if (busy) {
            repaint();
        } else {
            timer.stop();
        }
    }

    /** easeOutBack — Overshoot-Kurve fuer den Intro-Sweep. */
    private float easeOutBack(float t) {
        float overshoot = (float) FTheme.getInstance().getAnimationConfig().overshoot;
        float c1 = 1.70158f * (0.6f + overshoot * 4f);
        float c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    // ------------------------------------------------------------------
    // Hover
    // ------------------------------------------------------------------

    private void updateHover(Point p) {
        // Legende zuerst (Hand-Cursor)
        if (legendIndexAt(p) >= 0) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setHoverIndex(-1);
            repaint();
            return;
        }
        setCursor(Cursor.getDefaultCursor());

        int found = -1;
        List<FRadarSeries> list = model.getSeries();
        // Oberste (zuletzt gezeichnete) Serie zuerst treffen
        for (int i = list.size() - 1; i >= 0; i--) {
            if (!list.get(i).isVisible()) {
                continue;
            }
            Path2D poly = buildSeriesPolygon(i, false);
            if (poly != null && poly.contains(p)) {
                found = i;
                break;
            }
        }
        setHoverIndex(found);
        repaint();
    }

    private void setHoverIndex(int idx) {
        if (idx != hoverSeriesIndex) {
            hoverSeriesIndex = idx;
            ensureRunning();
        }
    }

    private int legendIndexAt(Point p) {
        if (!legendVisible) {
            return -1;
        }
        synchronized (legendHitRects) {
            for (int i = 0; i < legendHitRects.size(); i++) {
                if (legendHitRects.get(i).contains(p)) {
                    return i;
                }
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Geometrie
    // ------------------------------------------------------------------

    private float centerX() {
        return getWidth() * 0.5f;
    }

    private float centerY() {
        int legendH = legendVisible ? LEGEND_HEIGHT : 0;
        return (getHeight() - legendH) * 0.5f;
    }

    private float plotRadius() {
        int legendH = legendVisible ? LEGEND_HEIGHT : 0;
        float labelSpace = showAxisLabels ? axisLabelSpace : 12f;
        float r = Math.min(getWidth(), getHeight() - legendH) * 0.5f - labelSpace - 10f;
        return Math.max(20f, r);
    }

    /** Winkel der Achse d (12-Uhr-Start, im Uhrzeigersinn). */
    private double axisAngle(int d, int dims) {
        return -Math.PI / 2.0 + (Math.PI * 2.0 * d) / dims;
    }

    private Point2D.Float vertexOf(int seriesIndex, int d, boolean withWobble) {
        int dims = model.getDimensionCount();
        float cx = centerX(), cy = centerY(), r = plotRadius();
        float[] disp = displayValues.get(seriesIndex);
        float val = (d < disp.length) ? disp[d] : 0f;

        float scale = 1f;
        float ip = introProgress.get(seriesIndex).floatValue();
        if (ip < 1f) {
            scale = Math.max(0f, easeOutBack(ip));
        }
        if (withWobble) {
            float hp = hoverProgress.get(seriesIndex).floatValue();
            if (hp > 0.01f) {
                scale *= 1f + (float) Math.sin(wobblePhase + d * 0.9) * wobbleAmplitude * hp;
            }
        }
        double a = axisAngle(d, dims);
        float rr = r * val * scale;
        return new Point2D.Float(
                cx + (float) (rr * Math.cos(a)),
                cy + (float) (rr * Math.sin(a)));
    }

    /** Polygon einer Serie im aktuellen Animations-Zustand. */
    private Path2D buildSeriesPolygon(int seriesIndex, boolean withWobble) {
        int dims = model.getDimensionCount();
        if (dims < 3 || seriesIndex >= displayValues.size()) {
            return null;
        }
        Path2D.Float poly = new Path2D.Float();
        for (int d = 0; d < dims; d++) {
            Point2D.Float v = vertexOf(seriesIndex, d, withWobble);
            if (d == 0) {
                poly.moveTo(v.x, v.y);
            } else {
                poly.lineTo(v.x, v.y);
            }
        }
        poly.closePath();
        return poly;
    }

    // ------------------------------------------------------------------
    // Effektive Farben (null = Theme)
    // ------------------------------------------------------------------

    private Color effChartBackground() {
        return (chartBackground != null) ? chartBackground
                : FTheme.getInstance().getSurface();
    }

    private Color effGridColor() {
        return (gridColor != null) ? gridColor
                : FColors.withAlpha(FTheme.getInstance().getGlassRim(), 70);
    }

    private Color effLabelColor() {
        return (labelColor != null) ? labelColor : FTheme.getInstance().getText();
    }

    private Color effGlowColor() {
        return (glowColor != null) ? glowColor : FTheme.getInstance().getPrimary();
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        FIconPaint.hints(g2);
        try {
            paintPanelBackground(g2);
            int dims = model.getDimensionCount();
            if (dims >= 3) {
                if (showGrid) {
                    paintGrid(g2, dims);
                }
                if (showAxisLabels) {
                    paintAxisLabels(g2, dims);
                }
                paintSeries(g2);
                paintSelection(g2, dims);
                if (legendVisible) {
                    paintLegend(g2);
                }
                paintHoverPopup(g2);
            } else {
                paintEmptyHint(g2);
                if (legendVisible) {
                    paintLegend(g2);
                }
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintPanelBackground(Graphics2D g2) {
        FTheme theme = FTheme.getInstance();
        int arc = theme.getGeometryConfig().arc;
        RoundRectangle2D panel = new RoundRectangle2D.Float(
                1.5f, 1.5f, getWidth() - 3f, getHeight() - 3f, arc, arc);

        // Schatten
        g2.setColor(FColors.withAlpha(theme.getShadow(), 50));
        g2.fill(new RoundRectangle2D.Float(3.5f, 4.5f, getWidth() - 3f, getHeight() - 3f, arc, arc));

        // Dunkle Flaeche
        g2.setColor(effChartBackground());
        g2.fill(panel);

        // Glas-Rim
        g2.setColor(theme.getGlassRim());
        g2.setStroke(new BasicStroke(theme.getGeometryConfig().rimStrokeWidth));
        g2.draw(panel);

        // Dezenter Glanz oben
        Shape oldClip = g2.getClip();
        g2.clip(panel);
        g2.setPaint(new GradientPaint(0, 0,
                FColors.withAlpha(theme.getGlassHighlight(), 26),
                0, getHeight() * 0.28f,
                FColors.withAlpha(theme.getGlassHighlight(), 0)));
        g2.fillRect(0, 0, getWidth(), (int) (getHeight() * 0.3f));
        g2.setClip(oldClip);
    }

    private void paintGrid(Graphics2D g2, int dims) {
        float cx = centerX(), cy = centerY(), r = plotRadius();
        g2.setColor(effGridColor());
        g2.setStroke(new BasicStroke(gridStrokeWidth));

        // Polygonale Ringe (Spinnennetz)
        int rings = Math.max(1, gridRingCount);
        for (int ring = 1; ring <= rings; ring++) {
            float rr = r * ring / rings;
            Path2D.Float p = new Path2D.Float();
            for (int d = 0; d < dims; d++) {
                double a = axisAngle(d, dims);
                float x = cx + (float) (rr * Math.cos(a));
                float y = cy + (float) (rr * Math.sin(a));
                if (d == 0) {
                    p.moveTo(x, y);
                } else {
                    p.lineTo(x, y);
                }
            }
            p.closePath();
            g2.draw(p);
        }

        // Achsen-Strahlen
        g2.setColor(FColors.withAlpha(FIconPaint.INK, 55));
        for (int d = 0; d < dims; d++) {
            double a = axisAngle(d, dims);
            g2.drawLine((int) cx, (int) cy,
                    (int) (cx + r * Math.cos(a)),
                    (int) (cy + r * Math.sin(a)));
        }

        // Zentrum
        g2.setColor(FColors.withAlpha(FIconPaint.INK, 90));
        g2.fill(new Ellipse2D.Float(cx - 2f, cy - 2f, 4f, 4f));

        // Werte der Ringe an der ersten Achse (nur sinnvoll, wenn alle Achsen dieselbe Skala haben)
        if (showRingValues && model.getDimensionCount() > 0) {
            FRadarDimension first = model.getDimensions().get(0);
            g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(effLabelColor(), 150));
            for (int ring = 1; ring <= rings; ring++) {
                float v = first.getMinValue() + (first.getMaxValue() - first.getMinValue()) * ring / rings;
                String t = formatValue(v);
                g2.drawString(t, cx + 4f, cy - r * ring / rings + fm.getAscent() * 0.5f - 1f);
            }
        }
    }

    private void paintAxisLabels(Graphics2D g2, int dims) {
        float cx = centerX(), cy = centerY(), r = plotRadius() * axisLabelDistance;
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        g2.setColor(effLabelColor());
        FontMetrics fm = g2.getFontMetrics();
        List<FRadarDimension> dl = model.getDimensions();

        java.awt.Font plain = g2.getFont();
        for (int d = 0; d < dims; d++) {
            double a = axisAngle(d, dims);
            String label = dl.get(d).getLabel();
            float x = cx + (float) (r * Math.cos(a));
            float y = cy + (float) (r * Math.sin(a));
            boolean chosen = d == selectedDimension;
            g2.setFont(chosen ? plain.deriveFont(java.awt.Font.BOLD) : plain);
            g2.setColor(chosen ? FTheme.getInstance().getText() : effLabelColor());
            fm = g2.getFontMetrics();
            // so viel Platz ist bis zum Rand: rechts ab x, links bis x, oben und unten die doppelte kleinere Seite
            double cosA = Math.cos(a);
            float room = cosA > 0.25 ? getWidth() - x - 4f : cosA < -0.25 ? x - 4f : 2f * Math.min(x, getWidth() - x) - 8f;
            label = fitLabel(label, fm, Math.max(12f, room));
            int w = fm.stringWidth(label);

            // horizontale Ausrichtung je nach Seite
            float tx;
            double cos = Math.cos(a);
            if (cos > 0.25) {
                tx = x;                      // rechts: linksbuendig
            } else if (cos < -0.25) {
                tx = x - w;                  // links: rechtsbuendig
            } else {
                tx = x - w * 0.5f;           // oben/unten: zentriert
            }
            float ty = y + fm.getAscent() * 0.4f;
            g2.drawString(label, tx, ty);
        }
    }

    private static String fitLabel(String text, FontMetrics fm, float maxWidth) {
        String t = text == null ? "" : text;
        if (fm.stringWidth(t) <= maxWidth) {
            return t;
        }
        int n = t.length();
        while (n > 1 && fm.stringWidth(t.substring(0, n) + "\u2026") > maxWidth) {
            n--;
        }
        return t.substring(0, n) + "\u2026";
    }

    /** Die gewaehlte Achse: ein heller Strahl, je sichtbarer Serie ein Punkt mit ihrem Wert. */
    private void paintSelection(Graphics2D g2, int dims) {
        int d = getSelectedDimension();
        if (d < 0) {
            return;
        }
        float cx = centerX(), cy = centerY(), r = plotRadius();
        double a = axisAngle(d, dims);
        Color ink = FTheme.getInstance().getText();
        g2.setColor(FColors.withAlpha(ink, 170));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new java.awt.geom.Line2D.Float(cx, cy, cx + (float) (r * Math.cos(a)), cy + (float) (r * Math.sin(a))));
        List<FRadarSeries> list = model.getSeries();
        java.awt.Font bold = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(java.awt.Font.BOLD);
        java.awt.Font plain = FTheme.getInstance().getFont(FFontRole.CAPTION);
        List<Integer> shown = new ArrayList<Integer>();
        for (int i = 0; i < list.size() && i < displayValues.size(); i++) {
            FRadarSeries s = list.get(i);
            if (!s.isVisible()) {
                continue;
            }
            shown.add(Integer.valueOf(i));
            Point2D.Float v = vertexOf(i, d, false);
            g2.setColor(FColors.withAlpha(Color.BLACK, 120));
            g2.fill(new Ellipse2D.Float(v.x - 6f, v.y - 6f, 12f, 12f));
            g2.setColor(s.getColor());
            g2.fill(new Ellipse2D.Float(v.x - 4.5f, v.y - 4.5f, 9f, 9f));
            g2.setColor(ink);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new Ellipse2D.Float(v.x - 4.5f, v.y - 4.5f, 9f, 9f));
        }
        if (shown.isEmpty()) {
            return;
        }
        // eine kleine Tafel am Ende der Achse: ihr Name, darunter je Serie der Wert
        FontMetrics bfm = g2.getFontMetrics(bold);
        FontMetrics pfm = g2.getFontMetrics(plain);
        String head = model.getDimensions().get(d).getLabel();
        int maxW = Math.max(110, (int) (getWidth() * 0.46f));
        int nameW = 0;
        int valueW = 0;
        String[] values = new String[shown.size()];
        for (int k = 0; k < values.length; k++) {
            FRadarSeries s = list.get(shown.get(k).intValue());
            values[k] = formatValue(s.valueAt(d));
            nameW = Math.max(nameW, pfm.stringWidth(s.getName()));
            valueW = Math.max(valueW, bfm.stringWidth(values[k]));
        }
        boolean named = list.size() > 1;
        int inner = Math.min(maxW - 20, Math.max(bfm.stringWidth(head), (named ? 14 + nameW + 14 : 0) + valueW));
        int w = inner + 20;
        int lineH = pfm.getHeight() + 1;
        int h = 8 + bfm.getHeight() + values.length * lineH + 7;
        float ex = cx + (float) (r * Math.cos(a));
        float ey = cy + (float) (r * Math.sin(a));
        float px = Math.cos(a) >= 0 ? ex - w - 14f : ex + 14f;
        float py = Math.sin(a) >= 0 ? ey - h - 12f : ey + 12f;
        px = Math.max(4f, Math.min(getWidth() - w - 4f, px));
        py = Math.max(4f, Math.min(getHeight() - h - 4f, py));
        java.awt.geom.RoundRectangle2D.Float box = new java.awt.geom.RoundRectangle2D.Float(px, py, w, h, 12f, 12f);
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getBackground(), 232));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 170));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(box);
        g2.setFont(bold);
        g2.setColor(ink);
        g2.drawString(fitLabel(head, bfm, inner), px + 10f, py + 6f + bfm.getAscent());
        float ty = py + 8f + bfm.getHeight();
        for (int k = 0; k < values.length; k++) {
            FRadarSeries s = list.get(shown.get(k).intValue());
            float base = ty + k * lineH + pfm.getAscent();
            if (named) {
                g2.setColor(s.getColor());
                g2.fill(new Ellipse2D.Float(px + 10f, base - 8f, 8f, 8f));
                g2.setFont(plain);
                g2.setColor(effLabelColor());
                g2.drawString(fitLabel(s.getName(), pfm, inner - 14 - 14 - valueW), px + 24f, base);
            }
            g2.setFont(bold);
            g2.setColor(ink);
            g2.drawString(values[k], px + 10f + inner - bfm.stringWidth(values[k]), base);
        }
    }

    private void paintSeries(Graphics2D g2) {
        List<FRadarSeries> list = model.getSeries();
        int dims = model.getDimensionCount();
        float cx = centerX(), cy = centerY(), r = plotRadius();

        for (int i = 0; i < list.size() && i < displayValues.size(); i++) {
            FRadarSeries s = list.get(i);
            float vis = visProgress.get(i).floatValue();
            if (vis <= 0.005f) {
                continue;
            }
            float hp = hoverProgress.get(i).floatValue();
            Path2D poly = buildSeriesPolygon(i, true);
            if (poly == null) {
                continue;
            }

            Composite oldComp = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, vis));

            // Glow hinter dem Polygon (nur bei Hover)
            if (glowEnabled && hp > 0.01f) {
                Color glow = effGlowColor();
                Stroke oldStroke = g2.getStroke();
                int layers = 5;
                for (int l = layers; l >= 1; l--) {
                    float alpha = (110f / layers) * (layers - l + 1) / layers * hp;
                    g2.setColor(FColors.withAlpha(glow, (int) alpha));
                    g2.setStroke(new BasicStroke(seriesStrokeWidth + l * 2.4f,
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(poly);
                }
                g2.setStroke(oldStroke);
            }

            // Fuellung: Serienfarbe oben -> abgedunkelt unten (Liquid-Idiom)
            Color base = s.getColor();
            Color top = FColors.withAlpha(base, fillAlpha);
            Color bottom = FColors.withAlpha(FColors.darken(base, 0.45f), fillAlpha);
            g2.setPaint(new GradientPaint(cx, cy - r, top, cx, cy + r, bottom));
            g2.fill(poly);

            // Glanz-Streifen im oberen Polygon-Drittel
            Shape oldClip = g2.getClip();
            g2.clip(poly);
            g2.setPaint(new GradientPaint(
                    cx, cy - r, FColors.withAlpha(Color.WHITE, (int) (46 * vis)),
                    cx, cy - r * 0.25f, FColors.withAlpha(Color.WHITE, 0)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setClip(oldClip);

            // Rand
            g2.setColor(FColors.withAlpha(base, 235));
            g2.setStroke(new BasicStroke(seriesStrokeWidth + hp * 0.8f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(poly);

            // Vertex-Punkte (staerker bei Hover)
            float dotR = 2.6f + hp * 1.6f;
            for (int d = 0; d < dims; d++) {
                Point2D.Float v = vertexOf(i, d, true);
                g2.setColor(effChartBackground());
                g2.fill(new Ellipse2D.Float(v.x - dotR, v.y - dotR, dotR * 2, dotR * 2));
                g2.setColor(base);
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new Ellipse2D.Float(v.x - dotR, v.y - dotR, dotR * 2, dotR * 2));
                if (hp > 0.3f) {
                    g2.setColor(FColors.withAlpha(Color.WHITE, (int) (150 * hp)));
                    g2.fill(new Ellipse2D.Float(v.x - dotR * 0.4f, v.y - dotR * 0.4f,
                            dotR * 0.8f, dotR * 0.8f));
                }
            }

            g2.setComposite(oldComp);
        }
    }

    private void paintLegend(Graphics2D g2) {
        List<FRadarSeries> list = model.getSeries();
        synchronized (legendHitRects) {
            legendHitRects.clear();
        }
        if (list.isEmpty()) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        g2.setFont(theme.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        int y = getHeight() - LEGEND_HEIGHT;
        int dot = 9, gapInner = 6, gapEntry = 18;

        // Gesamtbreite fuer Zentrierung
        int total = 0;
        for (FRadarSeries s : list) {
            total += dot + gapInner + fm.stringWidth(s.getName()) + gapEntry;
        }
        total -= gapEntry;
        int x = Math.max(10, (getWidth() - total) / 2);
        int cy = y + LEGEND_HEIGHT / 2;

        // Trennlinie
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), 55));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawLine(14, y, getWidth() - 14, y);

        for (int i = 0; i < list.size(); i++) {
            FRadarSeries s = list.get(i);
            boolean on = s.isVisible();
            int w = dot + gapInner + fm.stringWidth(s.getName());

            Rectangle hit = new Rectangle(x - 4, y + 4, w + 8, LEGEND_HEIGHT - 8);
            synchronized (legendHitRects) {
                legendHitRects.add(hit);
            }

            // Farbpunkt: gefuellt = sichtbar, hohl = versteckt
            Ellipse2D.Float dotShape = new Ellipse2D.Float(
                    x, cy - dot / 2f, dot, dot);
            if (on) {
                g2.setColor(s.getColor());
                g2.fill(dotShape);
                g2.setColor(FColors.withAlpha(Color.WHITE, 90));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(dotShape);
            } else {
                g2.setColor(FColors.withAlpha(s.getColor(), 120));
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(dotShape);
            }

            g2.setColor(on ? theme.getText() : theme.getTextMuted());
            g2.drawString(s.getName(), x + dot + gapInner,
                    cy + fm.getAscent() / 2f - 1.5f);

            x += w + gapEntry;
        }
    }

    /** Glas-Popup: Serienname + Wert der naechstliegenden Achse. */
    private void paintHoverPopup(Graphics2D g2) {
        if (hoverSeriesIndex < 0 || !mouseInside || mousePos == null) {
            return;
        }
        List<FRadarSeries> list = model.getSeries();
        if (hoverSeriesIndex >= list.size()) {
            return;
        }
        FRadarSeries s = list.get(hoverSeriesIndex);
        float hp = hoverProgress.get(hoverSeriesIndex).floatValue();
        if (hp < 0.15f) {
            return;
        }

        // Naechste Achse aus dem Maus-Winkel
        int dims = model.getDimensionCount();
        double ma = Math.atan2(mousePos.y - centerY(), mousePos.x - centerX());
        int nearest = 0;
        double best = Double.MAX_VALUE;
        for (int d = 0; d < dims; d++) {
            double diff = Math.abs(normAngle(ma - axisAngle(d, dims)));
            if (diff < best) {
                best = diff;
                nearest = d;
            }
        }
        FRadarDimension dim = model.getDimensions().get(nearest);
        String line1 = s.getName();
        String line2 = dim.getLabel() + ": " + formatValue(s.valueAt(nearest))
                + (dim.getUnit() != null ? " " + dim.getUnit() : "");

        FTheme theme = FTheme.getInstance();
        Font f1 = theme.getFont(FFontRole.BUTTON);
        Font f2 = theme.getFont(FFontRole.CAPTION);
        g2.setFont(f1);
        int w1 = g2.getFontMetrics().stringWidth(line1);
        g2.setFont(f2);
        int w2 = g2.getFontMetrics().stringWidth(line2);
        int pw = Math.max(w1, w2) + 22;
        int ph = 44;

        int px = mousePos.x + 14;
        int py = mousePos.y - ph - 8;
        if (px + pw > getWidth() - 6) {
            px = mousePos.x - pw - 14;
        }
        if (py < 6) {
            py = mousePos.y + 18;
        }

        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, hp * 1.4f)));

        RoundRectangle2D card = new RoundRectangle2D.Float(px, py, pw, ph, 12, 12);
        g2.setColor(FColors.withAlpha(theme.getShadow(), 90));
        g2.fill(new RoundRectangle2D.Float(px + 2, py + 3, pw, ph, 12, 12));
        g2.setColor(FColors.withAlpha(theme.getSurface(), 235));
        g2.fill(card);
        g2.setColor(FColors.withAlpha(theme.getGlassBody(), 60));
        g2.fill(card);
        g2.setColor(theme.getGlassRim());
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(card);

        // Farbmarker der Serie
        g2.setColor(s.getColor());
        g2.fill(new Ellipse2D.Float(px + 10, py + 10, 8, 8));

        g2.setFont(f1);
        g2.setColor(theme.getText());
        g2.drawString(line1, px + 24, py + 18);
        g2.setFont(f2);
        g2.setColor(theme.getTextMuted());
        g2.drawString(line2, px + 11, py + 34);

        g2.setComposite(oldComp);
    }

    private void paintEmptyHint(Graphics2D g2) {
        FTheme theme = FTheme.getInstance();
        g2.setFont(theme.getFont(FFontRole.LABEL));
        g2.setColor(theme.getTextMuted());
        String msg = "FRadarChart: mindestens 3 Dimensionen noetig";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2f,
                getHeight() / 2f);
    }

    private static double normAngle(double a) {
        while (a > Math.PI) {
            a -= Math.PI * 2;
        }
        while (a < -Math.PI) {
            a += Math.PI * 2;
        }
        return a;
    }

    private static String formatValue(float v) {
        if (v == Math.floor(v) && !Float.isInfinite(v)) {
            return String.valueOf((long) v);
        }
        return String.format(java.util.Locale.GERMANY, "%.1f", v);
    }

    // ------------------------------------------------------------------
    // Lifecycle — Theme-Binding
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        if (introEnabled && animated) {
            restartIntroAnimation();
        }
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        timer.stop();
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Bean-Properties (Getter/Setter)
    // ------------------------------------------------------------------

    public boolean isShowGrid() { return showGrid; }
    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        repaint();
    }

    public int getGridRingCount() { return gridRingCount; }
    public void setGridRingCount(int gridRingCount) {
        this.gridRingCount = Math.max(1, Math.min(12, gridRingCount));
        repaint();
    }

    public boolean isShowAxisLabels() { return showAxisLabels; }
    public void setShowAxisLabels(boolean showAxisLabels) {
        this.showAxisLabels = showAxisLabels;
        repaint();
    }

    /** So viel Rand (in Bildpunkten) bleibt um das Netz fuer die Namen der Achsen; mehr Rand, kleineres Netz, laengere Namen. */
    public float getAxisLabelSpace() { return axisLabelSpace; }
    public void setAxisLabelSpace(float axisLabelSpace) {
        this.axisLabelSpace = Math.max(12f, Math.min(200f, axisLabelSpace));
        repaint();
    }

    /** {@code true}: An der ersten Achse stehen die Werte der Ringe. */
    public boolean isShowRingValues() { return showRingValues; }
    public void setShowRingValues(boolean showRingValues) {
        this.showRingValues = showRingValues;
        repaint();
    }

    public boolean isLegendVisible() { return legendVisible; }
    public void setLegendVisible(boolean legendVisible) {
        this.legendVisible = legendVisible;
        revalidate();
        repaint();
    }

    public boolean isGlowEnabled() { return glowEnabled; }
    public void setGlowEnabled(boolean glowEnabled) {
        this.glowEnabled = glowEnabled;
        repaint();
    }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            timer.stop();
            introRunning = false;
            for (int i = 0; i < introProgress.size(); i++) {
                introProgress.set(i, Float.valueOf(1f));
            }
            syncAnimationState(false);
            // Display sofort auf Ziel
            for (int i = 0; i < displayValues.size(); i++) {
                System.arraycopy(targetValues.get(i), 0, displayValues.get(i), 0,
                        Math.min(targetValues.get(i).length, displayValues.get(i).length));
            }
        }
        repaint();
    }

    public boolean isIntroEnabled() { return introEnabled; }
    public void setIntroEnabled(boolean introEnabled) {
        this.introEnabled = introEnabled;
    }

    public boolean isMorphEnabled() { return morphEnabled; }
    public void setMorphEnabled(boolean morphEnabled) {
        this.morphEnabled = morphEnabled;
    }

    public int getIntroDurationMs() { return introDurationMs; }
    public void setIntroDurationMs(int introDurationMs) {
        this.introDurationMs = Math.max(100, introDurationMs);
    }

    public int getIntroStaggerMs() { return introStaggerMs; }
    public void setIntroStaggerMs(int introStaggerMs) {
        this.introStaggerMs = Math.max(0, introStaggerMs);
    }

    public float getSeriesStrokeWidth() { return seriesStrokeWidth; }
    public void setSeriesStrokeWidth(float seriesStrokeWidth) {
        this.seriesStrokeWidth = Math.max(0.5f, seriesStrokeWidth);
        repaint();
    }

    public int getFillAlpha() { return fillAlpha; }
    public void setFillAlpha(int fillAlpha) {
        this.fillAlpha = Math.max(0, Math.min(255, fillAlpha));
        repaint();
    }

    public float getAxisLabelDistance() { return axisLabelDistance; }
    public void setAxisLabelDistance(float axisLabelDistance) {
        this.axisLabelDistance = Math.max(1.0f, Math.min(1.6f, axisLabelDistance));
        repaint();
    }

    public float getWobbleAmplitude() { return wobbleAmplitude; }
    public void setWobbleAmplitude(float wobbleAmplitude) {
        this.wobbleAmplitude = Math.max(0f, Math.min(0.15f, wobbleAmplitude));
    }

    public float getGridStrokeWidth() { return gridStrokeWidth; }
    public void setGridStrokeWidth(float gridStrokeWidth) {
        this.gridStrokeWidth = Math.max(0.3f, gridStrokeWidth);
        repaint();
    }

    public Color getChartBackground() { return chartBackground; }
    /** null = folgt dem FTheme (surface). */
    public void setChartBackground(Color chartBackground) {
        this.chartBackground = chartBackground;
        repaint();
    }

    public Color getGridColor() { return gridColor; }
    /** null = folgt dem FTheme (glassRim). */
    public void setGridColor(Color gridColor) {
        this.gridColor = gridColor;
        repaint();
    }

    public Color getLabelColor() { return labelColor; }
    /** null = folgt dem FTheme (text). */
    public void setLabelColor(Color labelColor) {
        this.labelColor = labelColor;
        repaint();
    }

    public Color getGlowColor() { return glowColor; }
    /** null = folgt dem FTheme (primary). */
    public void setGlowColor(Color glowColor) {
        this.glowColor = glowColor;
        repaint();
    }
}
