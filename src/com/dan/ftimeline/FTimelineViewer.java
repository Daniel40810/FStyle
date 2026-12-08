package com.dan.ftimeline;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeListener;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.*;
import javax.swing.*;
import javax.swing.Timer;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

/**
 * Horizontale Zeitachse mit Ereignissen — für Projekt-Historie (Meilensteine, Releases,
 * Vorfälle) und GIS-temporale Daten (Gültigkeitszeiträume, z. B. CA_GEOM_COLOR
 * valid_from/valid_to).
 *
 * <ul>
 *   <li><b>Zeitpunkt-Ereignisse</b> werden als Pin oberhalb der Achse gemalt; liegen mehrere
 *       bei aktueller Zoomstufe zu dicht beieinander, bündelt die Komponente sie automatisch
 *       zu einem Cluster-Badge — anklicken zoomt dort hinein.</li>
 *   <li><b>Zeitraum-Ereignisse</b> (Perioden/Ären) werden als Balken unterhalb der Achse in
 *       überlappungsfreien Lanes gemalt (Greedy-Interval-Scheduling).</li>
 *   <li><b>Mausrad</b> zoomt zentriert auf den Cursor, <b>Ziehen auf leerer Fläche</b> schwenkt,
 *       <b>Doppelklick auf leere Fläche</b> setzt auf "alles einpassen" zurück.</li>
 * </ul>
 */
public class FTimelineViewer extends JComponent implements FTheme.ThemeListener {

    private enum TickUnit { DAY, WEEK, MONTH, YEAR }

    private static final double MIN_PPD = 0.05;
    private static final double MAX_PPD = 220;
    private static final int CLUSTER_PX = 20;
    private static final int MARKER_R = 6;
    private static final int CLUSTER_R = 10;

    // ---- Theme-Farben ---------------------------------------------------------------------
    public Color backgroundDark;
    public Color axisColor;
    public Color gridColor;
    public Color labelColor;
    public Color mutedColor;
    public Color todayColor;
    public Color glassRim;
    public Color selectionColor;
    public Font headerFont;
    public Font labelFont;

    // ---- Geometrie --------------------------------------------------------------------------
    private int headerHeight = 30;
    private int axisMarginTop = 34;
    private int laneHeight = 26;
    private int lanePad = 5;
    private int leftMargin = 12;

    // ---- Daten ------------------------------------------------------------------------------
    private FTimelineModel model;
    private final PropertyChangeListener modelListener = evt -> { startReveal(); repaint(); };

    // ---- View-Zustand (Zoom/Pan) --------------------------------------------------------------
    private double pixelsPerDay = 6;
    private double viewStartEpochDay;

    private boolean showToday = true;
    private boolean showLegend = true;
    private boolean animated = true;
    private LocalDate todayDate = LocalDate.now();

    // ---- Interaktion ------------------------------------------------------------------------
    private boolean panning = false;
    private int panLastX;
    private boolean didPan = false;
    private Object hoverTarget;      // FTimelineEvent ODER List<FTimelineEvent> (Cluster)
    private Point hoverPoint;
    private FTimelineEvent selectedEvent;

    private float revealProgress = 1f;
    private float hoverProgress = 0f;
    private final Timer timer = new Timer(16, e -> tick());

    private final List<FTimelineViewerListener> listeners = new ArrayList<>();

    public FTimelineViewer() {
        setOpaque(true);
        setFocusable(true);
        setPreferredSize(new Dimension(700, 220));
        applyTheme(FTheme.getInstance());
        viewStartEpochDay = LocalDate.now().minusMonths(1).toEpochDay();

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { handlePress(e); }
            @Override public void mouseDragged(MouseEvent e) { handleDrag(e); }
            @Override public void mouseReleased(MouseEvent e) { handleRelease(e); }
            @Override public void mouseMoved(MouseEvent e) { handleMove(e); }
            @Override public void mouseExited(MouseEvent e) { hoverTarget = null; hoverPoint = null; ensureRunning(); repaint(); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e); }
            @Override public void mouseWheelMoved(MouseWheelEvent e) { handleWheel(e); }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    @Override public void addNotify() { super.addNotify(); FTheme.getInstance().addThemeListener(this); }
    @Override public void removeNotify() { FTheme.getInstance().removeThemeListener(this); super.removeNotify(); }
    @Override public void themeChanged(FTheme theme) { applyTheme(theme); repaint(); }

    private void applyTheme(FTheme t) {
        backgroundDark = t.getBackground();
        axisColor = t.getGlassRim();
        gridColor = FColors.withAlpha(t.getGlassRim(), 35);
        labelColor = t.getText();
        mutedColor = t.getTextMuted();
        todayColor = t.getAccent();
        glassRim = t.getGlassRim();
        selectionColor = t.getPrimary();
        headerFont = t.getFont(FFontRole.LABEL);
        labelFont = t.getFont(FFontRole.BODY);
    }

    // ======================================================================================
    // Listener-API
    // ======================================================================================

    public void addFTimelineViewerListener(FTimelineViewerListener l) { listeners.add(l); }
    public void removeFTimelineViewerListener(FTimelineViewerListener l) { listeners.remove(l); }

    private void fireSelected(FTimelineEvent e) { for (FTimelineViewerListener l : listeners) l.eventSelected(e); }
    private void fireDeselected() { for (FTimelineViewerListener l : listeners) l.eventDeselected(); }
    private void fireRangeChanged() {
        LocalDate s = visibleStart(), en = visibleEnd();
        for (FTimelineViewerListener l : listeners) l.visibleRangeChanged(s, en);
    }

    // ======================================================================================
    // Bean-Properties
    // ======================================================================================

    public FTimelineModel getModel() { return model; }
    public void setModel(FTimelineModel model) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        if (this.model != null) this.model.addPropertyChangeListener(modelListener);
        selectedEvent = null;
        if (model != null) fitToRange();
        startReveal();
        repaint();
    }

    public double getPixelsPerDay() { return pixelsPerDay; }
    public void setPixelsPerDay(double ppd) { pixelsPerDay = clampPpd(ppd); repaint(); }

    public int getLaneHeight() { return laneHeight; }
    public void setLaneHeight(int h) { laneHeight = Math.max(14, h); revalidate(); repaint(); }

    public boolean isShowToday() { return showToday; }
    public void setShowToday(boolean b) { showToday = b; repaint(); }

    public boolean isShowLegend() { return showLegend; }
    public void setShowLegend(boolean b) { showLegend = b; repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { animated = b; if (!b) revealProgress = 1f; }

    public LocalDate getTodayDate() { return todayDate; }
    public void setTodayDate(LocalDate d) { todayDate = d; repaint(); }

    public Color getBackgroundDark() { return backgroundDark; }
    public void setBackgroundDark(Color c) { backgroundDark = c; repaint(); }

    public Color getAxisColor() { return axisColor; }
    public void setAxisColor(Color c) { axisColor = c; repaint(); }

    public FTimelineEvent getSelectedEvent() { return selectedEvent; }

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int lanes = model == null ? 2 : Math.max(1, countPeriodLanes());
        int h = headerHeight + axisMarginTop + lanes * laneHeight + 24;
        return new Dimension(720, Math.max(180, h));
    }

    // ======================================================================================
    // Öffentliche Navigations-API (auch für externe Synchronisation nützlich, z. B. mit
    // FSpatialMapViewer.setColorAdminModel()-Referenzdatum)
    // ======================================================================================

    /** Zentriert den sichtbaren Ausschnitt auf das gegebene Datum, ohne die Zoomstufe zu ändern. */
    public void centerOn(LocalDate date) {
        double visibleDays = Math.max(1, (getWidth() - 2 * leftMargin) / pixelsPerDay);
        viewStartEpochDay = date.toEpochDay() - visibleDays / 2.0;
        repaint();
        fireRangeChanged();
    }

    /** Zoomt/schwenkt so, dass der gesamte Modellbereich sichtbar ist. */
    public void fitToRange() {
        if (model == null) return;
        LocalDate rs = model.getRangeStart(), re = model.getRangeEnd();
        long totalDays = Math.max(1, re.toEpochDay() - rs.toEpochDay());
        int w = Math.max(200, getWidth() - 2 * leftMargin);
        // 6% Gesamt-Padding (3% je Seite), damit Start/Ende nicht exakt am Rand kleben
        pixelsPerDay = clampPpd(w / (totalDays * 1.06));
        viewStartEpochDay = rs.toEpochDay() - totalDays * 0.03;
        repaint();
        fireRangeChanged();
    }

    public LocalDate visibleStart() { return LocalDate.ofEpochDay((long) Math.floor(xToEpochDay(0))); }
    public LocalDate visibleEnd() { return LocalDate.ofEpochDay((long) Math.ceil(xToEpochDay(getWidth()))); }

    private double clampPpd(double v) { return Math.max(MIN_PPD, Math.min(MAX_PPD, v)); }

    // ======================================================================================
    // Layout-Mathematik
    // ======================================================================================

    private double dateToX(LocalDate d) { return leftMargin + (d.toEpochDay() - viewStartEpochDay) * pixelsPerDay; }
    private double xToEpochDay(double x) { return viewStartEpochDay + (x - leftMargin) / pixelsPerDay; }
    private LocalDate xToDate(double x) { return LocalDate.ofEpochDay(Math.round(xToEpochDay(x))); }

    private int axisY() { return headerHeight + axisMarginTop; }

    /** Weist Perioden-Ereignisse via Greedy-Interval-Scheduling überlappungsfreien Lanes zu. */
    private Map<FTimelineEvent, Integer> assignLanes(List<FTimelineEvent> periods) {
        Map<FTimelineEvent, Integer> lanes = new LinkedHashMap<>();
        List<Long> laneEnd = new ArrayList<>();
        List<FTimelineEvent> sorted = new ArrayList<>(periods);
        sorted.sort(Comparator.comparing(FTimelineEvent::getDate));
        for (FTimelineEvent e : sorted) {
            long start = e.getDate().toEpochDay();
            long end = e.getEndDate().toEpochDay();
            int lane = -1;
            for (int i = 0; i < laneEnd.size(); i++) {
                if (laneEnd.get(i) < start) { lane = i; break; }
            }
            if (lane == -1) { lane = laneEnd.size(); laneEnd.add(end); }
            else laneEnd.set(lane, end);
            lanes.put(e, lane);
        }
        return lanes;
    }

    private int countPeriodLanes() {
        if (model == null) return 0;
        List<FTimelineEvent> periods = new ArrayList<>();
        for (FTimelineEvent e : model.getEvents()) if (e.isPeriod()) periods.add(e);
        return assignLanes(periods).values().stream().mapToInt(i -> i + 1).max().orElse(0);
    }

    /** Bündelt Zeitpunkt-Ereignisse, deren X-Position bei aktueller Zoomstufe zu dicht beieinanderliegt. */
    private List<List<FTimelineEvent>> clusterPointEvents(List<FTimelineEvent> points) {
        List<FTimelineEvent> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparing(FTimelineEvent::getDate));
        List<List<FTimelineEvent>> clusters = new ArrayList<>();
        List<FTimelineEvent> current = null;
        double clusterAnchorX = Double.NEGATIVE_INFINITY;
        for (FTimelineEvent e : sorted) {
            double x = dateToX(e.getDate());
            if (current != null && x - clusterAnchorX < CLUSTER_PX) {
                current.add(e);
            } else {
                current = new ArrayList<>();
                current.add(e);
                clusters.add(current);
                clusterAnchorX = x;
            }
        }
        return clusters;
    }

    private double clusterX(List<FTimelineEvent> cluster) {
        double sum = 0;
        for (FTimelineEvent e : cluster) sum += dateToX(e.getDate());
        return sum / cluster.size();
    }

    // ======================================================================================
    // Maus-Interaktion
    // ======================================================================================

    private void handlePress(MouseEvent e) {
        requestFocusInWindow();
        didPan = false;
        Object hit = hitTest(e.getPoint());
        if (hit == null) {
            panning = true;
            panLastX = e.getX();
        }
    }

    private void handleDrag(MouseEvent e) {
        if (!panning) return;
        int dx = e.getX() - panLastX;
        if (Math.abs(dx) > 1) didPan = true;
        viewStartEpochDay -= dx / pixelsPerDay;
        panLastX = e.getX();
        repaint();
    }

    private void handleRelease(MouseEvent e) {
        if (panning) {
            panning = false;
            if (didPan) fireRangeChanged();
        }
    }

    private void handleMove(MouseEvent e) {
        hoverTarget = hitTest(e.getPoint());
        hoverPoint = e.getPoint();
        ensureRunning();
        repaint();
    }

    @SuppressWarnings("unchecked")
    private void handleClick(MouseEvent e) {
        if (e.getClickCount() == 2) {
            Object hit = hitTest(e.getPoint());
            if (hit == null) fitToRange();
            return;
        }
        if (didPan) return; // Klick am Ende eines Pans nicht als Auswahl werten
        Object hit = hitTest(e.getPoint());
        if (hit instanceof FTimelineEvent) {
            selectedEvent = (FTimelineEvent) hit;
            fireSelected(selectedEvent);
        } else if (hit instanceof List) {
            List<FTimelineEvent> cluster = (List<FTimelineEvent>) hit;
            double cx = clusterX(cluster);
            LocalDate anchor = xToDate(cx);
            pixelsPerDay = clampPpd(pixelsPerDay * 3.0);
            centerOn(anchor);
        } else {
            if (selectedEvent != null) { selectedEvent = null; fireDeselected(); }
        }
        repaint();
    }

    private void handleWheel(MouseWheelEvent e) {
        double factor = e.getWheelRotation() < 0 ? 1.15 : 1.0 / 1.15;
        double anchorEpochDay = xToEpochDay(e.getX());
        pixelsPerDay = clampPpd(pixelsPerDay * factor);
        viewStartEpochDay = anchorEpochDay - (e.getX() - leftMargin) / pixelsPerDay;
        repaint();
        fireRangeChanged();
    }

    /** Liefert FTimelineEvent (Einzeltreffer) oder List&lt;FTimelineEvent&gt; (Cluster) oder null. */
    private Object hitTest(Point p) {
        if (model == null) return null;
        List<FTimelineEvent> points = new ArrayList<>();
        List<FTimelineEvent> periods = new ArrayList<>();
        for (FTimelineEvent ev : model.getEvents()) (ev.isPeriod() ? periods : points).add(ev);

        for (List<FTimelineEvent> cluster : clusterPointEvents(points)) {
            double x = clusterX(cluster);
            double y = axisY() - 16;
            double r = cluster.size() > 1 ? CLUSTER_R : MARKER_R;
            if (p.distance(x, y) <= r + 3) return cluster.size() > 1 ? cluster : cluster.get(0);
        }
        Map<FTimelineEvent, Integer> lanes = assignLanes(periods);
        for (Map.Entry<FTimelineEvent, Integer> en : lanes.entrySet()) {
            Rectangle2D b = periodBounds(en.getKey(), en.getValue());
            if (b.contains(p)) return en.getKey();
        }
        return null;
    }

    private Rectangle2D periodBounds(FTimelineEvent e, int lane) {
        double x1 = dateToX(e.getDate());
        double x2 = dateToX(e.getEndDate());
        double y = axisY() + 6 + lane * laneHeight;
        return new Rectangle2D.Double(x1, y, Math.max(4, x2 - x1), laneHeight - lanePad);
    }

    // ======================================================================================
    // Animation
    // ======================================================================================

    private void startReveal() { if (animated) revealProgress = 0f; else revealProgress = 1f; ensureRunning(); }
    private void ensureRunning() { if (!timer.isRunning()) timer.start(); }

    private void tick() {
        boolean moving = false;
        if (revealProgress < 1f) { revealProgress += (1f - revealProgress) * 0.22f + 0.02f; if (revealProgress > 0.999f) revealProgress = 1f; else moving = true; }
        float targetHover = hoverTarget != null ? 1f : 0f;
        if (Math.abs(targetHover - hoverProgress) > 0.004f) { hoverProgress += (targetHover - hoverProgress) * 0.25f; moving = true; } else hoverProgress = targetHover;
        repaint();
        if (!moving) timer.stop();
    }

    // ======================================================================================
    // Painting
    // ======================================================================================

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, w, h);

        if (model == null || model.getEventCount() == 0) {
            paintEmpty(g2, w, h);
            g2.dispose();
            return;
        }

        paintHeader(g2, w);
        paintAxis(g2, w, h);
        if (showToday) paintToday(g2, h);

        List<FTimelineEvent> points = new ArrayList<>();
        List<FTimelineEvent> periods = new ArrayList<>();
        for (FTimelineEvent ev : model.getEvents()) (ev.isPeriod() ? periods : points).add(ev);

        paintPeriods(g2, periods);
        paintPointClusters(g2, points);
        if (showLegend) paintLegend(g2, w);

        if (hoverTarget != null && hoverPoint != null) paintHoverPopup(g2, w, h);

        g2.dispose();
    }

    private void paintEmpty(Graphics2D g2, int w, int h) {
        g2.setColor(mutedColor);
        g2.setFont(labelFont);
        String msg = "Kein Model gesetzt";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
    }

    private TickUnit pickTickUnit() {
        if (pixelsPerDay >= 18) return TickUnit.DAY;
        if (pixelsPerDay >= 3) return TickUnit.WEEK;
        if (pixelsPerDay >= 0.6) return TickUnit.MONTH;
        return TickUnit.YEAR;
    }

    private LocalDate alignDown(LocalDate d, TickUnit unit) {
        switch (unit) {
            case WEEK: return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH: return d.withDayOfMonth(1);
            case YEAR: return d.withDayOfYear(1);
            default: return d;
        }
    }

    private LocalDate advance(LocalDate d, TickUnit unit) {
        switch (unit) {
            case WEEK: return d.plusWeeks(1);
            case MONTH: return d.plusMonths(1);
            case YEAR: return d.plusYears(1);
            default: return d.plusDays(1);
        }
    }

    private String tickLabel(LocalDate d, TickUnit unit) {
        switch (unit) {
            case WEEK: return "KW" + d.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear());
            case MONTH: return d.getMonth().toString().substring(0, 3) + (d.getMonthValue() == 1 ? " " + d.getYear() : "");
            case YEAR: return String.valueOf(d.getYear());
            default: return String.valueOf(d.getDayOfMonth());
        }
    }

    private void paintHeader(Graphics2D g2, int w) {
        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, w, headerHeight);
        TickUnit unit = pickTickUnit();
        LocalDate cursor = alignDown(xToDate(0), unit);
        g2.setFont(headerFont);
        int guard = 0;
        while (dateToX(cursor) < w && guard++ < 2000) {
            double x = dateToX(cursor);
            if (x >= -60) {
                g2.setColor(gridColor);
                g2.draw(new Line2D.Double(x, headerHeight, x, getHeight()));
                g2.setColor(labelColor);
                g2.drawString(tickLabel(cursor, unit), (float) x + 3, headerHeight - 9);
            }
            cursor = advance(cursor, unit);
        }
        g2.setColor(glassRim);
        g2.draw(new Line2D.Double(0, headerHeight, w, headerHeight));
    }

    private void paintAxis(Graphics2D g2, int w, int h) {
        int y = axisY();
        g2.setColor(axisColor);
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(new Line2D.Double(0, y, w, y));
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintToday(Graphics2D g2, int h) {
        if (todayDate.isBefore(visibleStart()) || todayDate.isAfter(visibleEnd())) return;
        double x = dateToX(todayDate);
        g2.setColor(todayColor);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 4f}, 0f));
        g2.draw(new Line2D.Double(x, headerHeight, x, h));
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintPeriods(Graphics2D g2, List<FTimelineEvent> periods) {
        Map<FTimelineEvent, Integer> lanes = assignLanes(periods);
        for (Map.Entry<FTimelineEvent, Integer> en : lanes.entrySet()) {
            FTimelineEvent ev = en.getKey();
            Rectangle2D b = periodBounds(ev, en.getValue());
            Rectangle2D rb = new Rectangle2D.Double(b.getX(), b.getY(), b.getWidth() * revealProgress, b.getHeight());
            boolean selected = ev == selectedEvent;
            Color top = ev.getColorOverride() != null ? FColors.lighten(ev.getColorOverride(), 0.15f) : ev.getCategory().getTop();
            Color bottom = ev.getColorOverride() != null ? ev.getColorOverride() : ev.getCategory().getBottom();
            RoundRectangle2D shape = new RoundRectangle2D.Double(rb.getX(), rb.getY(), rb.getWidth(), rb.getHeight(), 8, 8);

            g2.setColor(FColors.withAlpha(Color.BLACK, 60));
            g2.fill(new RoundRectangle2D.Double(rb.getX() + 1.5, rb.getY() + 2, rb.getWidth(), rb.getHeight(), 8, 8));

            g2.setPaint(new GradientPaint(0, (float) rb.getY(), top, 0, (float) rb.getMaxY(), bottom));
            g2.fill(shape);

            g2.setColor(selected ? selectionColor : glassRim);
            g2.setStroke(new BasicStroke(selected ? 2f : 1.2f));
            g2.draw(shape);
            g2.setStroke(new BasicStroke(1f));

            if (rb.getWidth() > 24) {
                g2.setFont(labelFont.deriveFont(Font.PLAIN, 11f));
                g2.setColor(Color.WHITE);
                String txt = clip(g2, ev.getLabel(), (int) rb.getWidth() - 8);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(txt, (float) (rb.getX() + 5), (float) (rb.getY() + (rb.getHeight() + fm.getAscent() * 0.6) / 2));
            }
        }
    }

    private void paintPointClusters(Graphics2D g2, List<FTimelineEvent> points) {
        int y = axisY() - 16;
        for (List<FTimelineEvent> cluster : clusterPointEvents(points)) {
            double x = clusterX(cluster);
            boolean selected = cluster.size() == 1 && cluster.get(0) == selectedEvent;
            g2.setColor(axisColor);
            g2.draw(new Line2D.Double(x, y + (cluster.size() > 1 ? CLUSTER_R : MARKER_R), x, axisY()));

            if (cluster.size() == 1) {
                FTimelineEvent ev = cluster.get(0);
                Color top = ev.getColorOverride() != null ? FColors.lighten(ev.getColorOverride(), 0.15f) : ev.getCategory().getTop();
                Color bottom = ev.getColorOverride() != null ? ev.getColorOverride() : ev.getCategory().getBottom();
                paintMarkerShape(g2, ev.getCategory(), x, y, MARKER_R, top, bottom, selected);
            } else {
                g2.setColor(FColors.withAlpha(Color.BLACK, 70));
                g2.fill(new Ellipse2D.Double(x - CLUSTER_R, y - CLUSTER_R, CLUSTER_R * 2, CLUSTER_R * 2));
                g2.setPaint(new GradientPaint(0, (float) (y - CLUSTER_R), mutedColor, 0, (float) (y + CLUSTER_R), FColors.darken(mutedColor, 0.3f)));
                g2.fill(new Ellipse2D.Double(x - CLUSTER_R, y - CLUSTER_R, CLUSTER_R * 2, CLUSTER_R * 2));
                g2.setColor(glassRim);
                g2.draw(new Ellipse2D.Double(x - CLUSTER_R, y - CLUSTER_R, CLUSTER_R * 2, CLUSTER_R * 2));
                g2.setColor(Color.WHITE);
                g2.setFont(labelFont.deriveFont(Font.BOLD, 10f));
                String n = String.valueOf(cluster.size());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(n, (float) (x - fm.stringWidth(n) / 2.0), (float) (y + fm.getAscent() / 2.0 - 1));
            }
        }
    }

    private void paintMarkerShape(Graphics2D g2, FEventCategory cat, double x, double y, double r, Color top, Color bottom, boolean selected) {
        g2.setColor(FColors.withAlpha(Color.BLACK, 70));
        Shape shadow = cat == FEventCategory.MILESTONE ? diamond(x + 1, y + 1.5, r) : new Ellipse2D.Double(x - r + 1, y - r + 1.5, r * 2, r * 2);
        g2.fill(shadow);

        Shape shape = cat == FEventCategory.MILESTONE ? diamond(x, y, r) : new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
        g2.setPaint(new GradientPaint(0, (float) (y - r), top, 0, (float) (y + r), bottom));
        g2.fill(shape);
        g2.setColor(selected ? selectionColor : glassRim);
        g2.setStroke(new BasicStroke(selected ? 2.2f : 1.3f));
        g2.draw(shape);
        g2.setStroke(new BasicStroke(1f));
    }

    private Shape diamond(double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx, cy - r); p.lineTo(cx + r, cy); p.lineTo(cx, cy + r); p.lineTo(cx - r, cy); p.closePath();
        return p;
    }

    private void paintLegend(Graphics2D g2, int w) {
        FEventCategory[] cats = FEventCategory.values();
        g2.setFont(labelFont.deriveFont(Font.PLAIN, 11f));
        FontMetrics fm = g2.getFontMetrics();
        int pad = 8, dot = 9, gap = 14;
        int totalW = pad;
        for (FEventCategory c : cats) totalW += dot + 4 + fm.stringWidth(c.getLabel()) + gap;
        int x = w - totalW - 6;
        int y = 6;
        g2.setColor(FColors.withAlpha(Color.BLACK, 140));
        g2.fill(new RoundRectangle2D.Double(x - pad / 2.0, y - 3, totalW, headerHeight - 6, 8, 8));
        int cx = x;
        for (FEventCategory c : cats) {
            g2.setPaint(new GradientPaint(0, y, c.getTop(), 0, y + dot, c.getBottom()));
            g2.fill(new Ellipse2D.Double(cx, y + 2, dot, dot));
            g2.setColor(mutedColor);
            g2.drawString(c.getLabel(), cx + dot + 4, y + dot + 1);
            cx += dot + 4 + fm.stringWidth(c.getLabel()) + gap;
        }
    }

    private void paintHoverPopup(Graphics2D g2, int w, int h) {
        String l1, l2, l3 = null;
        int count;
        if (hoverTarget instanceof FTimelineEvent) {
            FTimelineEvent ev = (FTimelineEvent) hoverTarget;
            l1 = ev.getLabel();
            l2 = ev.isPeriod() ? ev.getDate() + " → " + ev.getEndDate() + " (" + ev.getDurationDays() + "T)" : ev.getDate().toString();
            l3 = ev.getCategory().getLabel() + (ev.getDescription() != null ? "  ·  " + ev.getDescription() : "");
            count = 1;
        } else {
            @SuppressWarnings("unchecked") List<FTimelineEvent> cluster = (List<FTimelineEvent>) hoverTarget;
            count = cluster.size();
            l1 = count + " Ereignisse (klicken zum Hineinzoomen)";
            List<String> names = new ArrayList<>();
            for (int i = 0; i < Math.min(3, cluster.size()); i++) names.add(cluster.get(i).getLabel());
            l2 = String.join(", ", names) + (cluster.size() > 3 ? ", …" : "");
        }
        g2.setFont(labelFont);
        FontMetrics fm = g2.getFontMetrics();
        int lines = l3 != null ? 3 : 2;
        int pw = Math.max(fm.stringWidth(l1), fm.stringWidth(l2)) + 20;
        int ph = lines * fm.getHeight() + 14;
        int px = Math.min(hoverPoint.x + 14, w - pw - 4);
        int py = Math.max(4, hoverPoint.y - ph - 10);

        float a = hoverProgress;
        g2.setColor(FColors.withAlpha(Color.BLACK, (int) (200 * a)));
        RoundRectangle2D box = new RoundRectangle2D.Double(px, py, pw, ph, 10, 10);
        g2.fill(box);
        g2.setColor(FColors.withAlpha(glassRim, (int) (255 * a)));
        g2.draw(box);

        g2.setColor(FColors.withAlpha(Color.WHITE, (int) (255 * a)));
        int ty = py + fm.getAscent() + 6;
        g2.drawString(l1, px + 10, ty);
        g2.setColor(FColors.withAlpha(mutedColor, (int) (255 * a)));
        g2.drawString(l2, px + 10, ty + fm.getHeight());
        if (l3 != null) g2.drawString(l3, px + 10, ty + 2 * fm.getHeight());
    }

    private String clip(Graphics2D g2, String s, int maxWidth) {
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(s) <= maxWidth) return s;
        String out = s;
        while (out.length() > 1 && fm.stringWidth(out + "…") > maxWidth) out = out.substring(0, out.length() - 1);
        return out + "…";
    }
}
