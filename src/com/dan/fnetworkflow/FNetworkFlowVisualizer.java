package com.dan.fnetworkflow;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Animierte Straßen-Verkehrs-Visualisierung für OGP-Straßendaten:
 * echte Straßen-Polylinien (statt gerader Kanten wie in {@code FNetworkGraph}),
 * Klassen-abhängige Strichbreite, Stau-Farbverlauf und entlangfahrende
 * Fahrzeug-Marker, deren Tempo vom aktuellen Auslastungsgrad abhängt.
 *
 * Eigenständige Komponente im F-Style ({@code com.dan.fnetworkflow}),
 * nutzt bewusst dasselbe Pan/Zoom-Idiom (lon/lat + Pixel-Skala) wie
 * {@code com.dan.fnetwork.FNetworkGraph}, aber mit Mehrpunkt-Geometrie
 * statt Start/Ziel-Geraden.
 */
public class FNetworkFlowVisualizer extends JComponent implements FTheme.ThemeListener {

    // -- Farben (Bean-Properties, Theme-gebunden über FNetworkFlowStyler) -----
    public Color backgroundDark = new Color(0x12141E);
    public Color glassRim = new Color(140, 200, 255, 90);
    public Color labelColor = new Color(0xEAFBFF);
    public Color mutedColor = new Color(0x8FA3B8);
    public Color hoverGlowColor = new Color(0x00B5AD);
    public Color selectedGlowColor = new Color(0x8B0024);
    public Color flowLowColor = new Color(0x1FB05A);   // frei
    public Color flowMidColor = new Color(0xE8B32C);   // zäh
    public Color flowHighColor = new Color(0xD8323C);  // Stau
    public Color vehicleColor = new Color(0xEAFBFF);

    // -- Bean-Properties -------------------------------------------------------
    private boolean showLabels = true;
    private double labelZoomThreshold = 4000.0;
    private boolean showLegend = true;
    private boolean showVehicles = true;
    private boolean showHoverPopup = true;
    private boolean animated = true;
    private float widthScale = 1.0f;
    private int maxVehiclesPerSegment = 6;
    private double vehicleSpeedFactor = 1.0;

    private FNetworkFlowModel model;
    private final PropertyChangeListener modelListener = evt -> repaint();

    // -- View-Transform (Web-Mercator-freie, lineare lon/lat-Projektion) -------
    private double centerLon = 10.0;
    private double centerLat = 54.0;
    private double scale = 4000.0; // Pixel pro Grad
    private double minScale = 50.0;
    private double maxScale = 200000.0;

    private Point dragStart;
    private double dragStartCenterLon;
    private double dragStartCenterLat;
    private boolean dragging;

    // -- Animation ---------------------------------------------------------
    private final Timer timer;
    private final Map<Long, double[]> cumulativeLengths = new HashMap<>();
    private final Map<Long, List<Float>> vehiclePositions = new HashMap<>();
    private final Random random = new Random(7);

    private FRoadSegment hoverSegment;
    private FRoadSegment selectedSegment;
    private Point lastMousePoint;

    private final List<FNetworkFlowListener> listeners = new CopyOnWriteArrayList<>();

    public FNetworkFlowVisualizer() {
        setOpaque(true);
        setDoubleBuffered(true);
        setPreferredSize(new java.awt.Dimension(640, 420));
        installMouseHandlers();
        timer = new Timer(16, e -> tick());
        applyTheme(FTheme.getInstance());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(this);
        timer.stop();
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        applyTheme(theme);
        repaint();
    }

    private void applyTheme(FTheme t) {
        backgroundDark = t.getBackground();
        glassRim = FColors.withAlpha(t.getGlassRim(), 90);
        labelColor = t.getText();
        mutedColor = t.getTextMuted();
        hoverGlowColor = t.getPrimary();
        selectedGlowColor = t.getAccent();
        vehicleColor = t.getText();
    }

    // -- Modell --------------------------------------------------------------

    public FNetworkFlowModel getModel() {
        return model;
    }

    public void setModel(FNetworkFlowModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
        }
        cumulativeLengths.clear();
        vehiclePositions.clear();
        hoverSegment = null;
        selectedSegment = null;
        rebuildGeometryCache();
        repaint();
    }

    private void rebuildGeometryCache() {
        cumulativeLengths.clear();
        if (model == null) {
            return;
        }
        for (FRoadSegment seg : model.getSegments()) {
            List<Point2D.Double> wp = seg.getWaypoints();
            double[] cum = new double[wp.size()];
            for (int i = 1; i < wp.size(); i++) {
                cum[i] = cum[i - 1] + FRoadSegment.haversineMeters(wp.get(i - 1), wp.get(i));
            }
            cumulativeLengths.put(seg.getId(), cum);
        }
    }

    // -- Ansicht ---------------------------------------------------------------

    public void setView(double lon, double lat, double s) {
        this.centerLon = lon;
        this.centerLat = lat;
        this.scale = clampScale(s);
        repaint();
    }

    public double getCenterLon() {
        return centerLon;
    }

    public double getCenterLat() {
        return centerLat;
    }

    public double getMapScale() {
        return scale;
    }

    public void setMinScale(double v) {
        this.minScale = v;
    }

    public void setMaxScale(double v) {
        this.maxScale = v;
    }

    private double clampScale(double s) {
        return Math.max(minScale, Math.min(maxScale, s));
    }

    /** Zentriert und skaliert die Ansicht so, dass alle Segmente sichtbar sind. */
    public void zoomToFit() {
        if (model == null || model.getSegmentCount() == 0 || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        double minLon = Double.MAX_VALUE, maxLon = -Double.MAX_VALUE;
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        for (FRoadSegment seg : model.getSegments()) {
            for (Point2D.Double p : seg.getWaypoints()) {
                minLon = Math.min(minLon, p.x);
                maxLon = Math.max(maxLon, p.x);
                minLat = Math.min(minLat, p.y);
                maxLat = Math.max(maxLat, p.y);
            }
        }
        double spanLon = Math.max(1e-6, maxLon - minLon);
        double spanLat = Math.max(1e-6, maxLat - minLat);
        double sx = (getWidth() * 0.86) / spanLon;
        double sy = (getHeight() * 0.86) / spanLat;
        setView((minLon + maxLon) / 2.0, (minLat + maxLat) / 2.0, Math.min(sx, sy));
    }

    public double toScreenX(double lon) {
        return getWidth() / 2.0 + (lon - centerLon) * scale;
    }

    public double toScreenY(double lat) {
        return getHeight() / 2.0 - (lat - centerLat) * scale;
    }

    // -- Maus ------------------------------------------------------------------

    private void installMouseHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = e.getPoint();
                dragStartCenterLon = centerLon;
                dragStartCenterLat = centerLat;
                dragging = false;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!dragging) {
                    FRoadSegment seg = findSegmentAt(e.getPoint());
                    setSelectedSegment(seg);
                    fireSegmentClicked(seg);
                }
                dragStart = null;
                dragging = false;
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lastMousePoint = null;
                if (hoverSegment != null) {
                    hoverSegment = null;
                    fireSegmentHovered(null);
                    repaint();
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart == null) {
                    return;
                }
                double dx = e.getX() - dragStart.x;
                double dy = e.getY() - dragStart.y;
                if (Math.abs(dx) > 2 || Math.abs(dy) > 2) {
                    dragging = true;
                }
                centerLon = dragStartCenterLon - dx / scale;
                centerLat = dragStartCenterLat + dy / scale;
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                lastMousePoint = e.getPoint();
                FRoadSegment seg = findSegmentAt(e.getPoint());
                if (seg != hoverSegment) {
                    hoverSegment = seg;
                    fireSegmentHovered(seg);
                }
                repaint();
            }
        });
        MouseWheelListener wl = new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = Math.pow(1.12, -e.getPreciseWheelRotation());
                zoomAt(e.getPoint(), scale * factor);
            }
        };
        addMouseWheelListener(wl);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void zoomAt(Point p, double newScale) {
        double lonBefore = centerLon + (p.x - getWidth() / 2.0) / scale;
        double latBefore = centerLat - (p.y - getHeight() / 2.0) / scale;
        scale = clampScale(newScale);
        centerLon = lonBefore - (p.x - getWidth() / 2.0) / scale;
        centerLat = latBefore + (p.y - getHeight() / 2.0) / scale;
        repaint();
    }

    private FRoadSegment findSegmentAt(Point p) {
        if (model == null) {
            return null;
        }
        FRoadSegment best = null;
        double bestDist = 8.0; // Treffer-Toleranz in Pixel
        for (FRoadSegment seg : model.getSegments()) {
            List<Point2D.Double> wp = seg.getWaypoints();
            double prevX = toScreenX(wp.get(0).x);
            double prevY = toScreenY(wp.get(0).y);
            for (int i = 1; i < wp.size(); i++) {
                double x = toScreenX(wp.get(i).x);
                double y = toScreenY(wp.get(i).y);
                double d = distanceToSegment(p.x, p.y, prevX, prevY, x, y);
                if (d < bestDist) {
                    bestDist = d;
                    best = seg;
                }
                prevX = x;
                prevY = y;
            }
        }
        return best;
    }

    private static double distanceToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 <= 1e-9 ? 0 : ((px - ax) * dx + (py - ay) * dy) / len2;
        t = Math.max(0, Math.min(1, t));
        double cx = ax + t * dx, cy = ay + t * dy;
        return Point2D.distance(px, py, cx, cy);
    }

    public FRoadSegment getSelectedSegment() {
        return selectedSegment;
    }

    public void setSelectedSegment(FRoadSegment seg) {
        this.selectedSegment = seg;
        repaint();
    }

    // -- Bean-Properties ---------------------------------------------------------

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean v) {
        this.showLabels = v;
        repaint();
    }

    public double getLabelZoomThreshold() {
        return labelZoomThreshold;
    }

    public void setLabelZoomThreshold(double v) {
        this.labelZoomThreshold = v;
    }

    public boolean isShowLegend() {
        return showLegend;
    }

    public void setShowLegend(boolean v) {
        this.showLegend = v;
        repaint();
    }

    public boolean isShowVehicles() {
        return showVehicles;
    }

    public void setShowVehicles(boolean v) {
        this.showVehicles = v;
        repaint();
    }

    public boolean isShowHoverPopup() {
        return showHoverPopup;
    }

    public void setShowHoverPopup(boolean v) {
        this.showHoverPopup = v;
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean v) {
        this.animated = v;
        ensureRunning();
    }

    public float getWidthScale() {
        return widthScale;
    }

    public void setWidthScale(float v) {
        this.widthScale = v;
        repaint();
    }

    public int getMaxVehiclesPerSegment() {
        return maxVehiclesPerSegment;
    }

    public void setMaxVehiclesPerSegment(int v) {
        this.maxVehiclesPerSegment = Math.max(0, v);
    }

    public double getVehicleSpeedFactor() {
        return vehicleSpeedFactor;
    }

    public void setVehicleSpeedFactor(double v) {
        this.vehicleSpeedFactor = Math.max(0.05, v);
    }

    // -- Listener ----------------------------------------------------------------

    public void addNetworkFlowListener(FNetworkFlowListener l) {
        listeners.add(l);
    }

    public void removeNetworkFlowListener(FNetworkFlowListener l) {
        listeners.remove(l);
    }

    private void fireSegmentClicked(FRoadSegment seg) {
        for (FNetworkFlowListener l : listeners) {
            l.segmentClicked(seg);
        }
    }

    private void fireSegmentHovered(FRoadSegment seg) {
        for (FNetworkFlowListener l : listeners) {
            l.segmentHovered(seg);
        }
    }

    // -- Animation -----------------------------------------------------------------

    private void ensureRunning() {
        if (animated && isDisplayable()) {
            if (!timer.isRunning()) {
                timer.start();
            }
        } else {
            timer.stop();
        }
    }

    private void tick() {
        if (model != null && showVehicles) {
            for (FRoadSegment seg : model.getSegments()) {
                advanceVehicles(seg);
            }
        }
        repaint();
    }

    private void advanceVehicles(FRoadSegment seg) {
        double congestion = Math.min(1.4, seg.getCongestion());
        int desired = congestion <= 0.001 ? 0
                : (int) Math.ceil(Math.min(1.0, congestion) * maxVehiclesPerSegment);
        List<Float> positions = vehiclePositions.computeIfAbsent(seg.getId(), k -> new ArrayList<>());
        while (positions.size() < desired) {
            positions.add(random.nextFloat());
        }
        while (positions.size() > desired) {
            positions.remove(positions.size() - 1);
        }
        // Tempo sinkt mit der Stau-Stärke; nie ganz zum Stillstand (Stop-and-Go-Anmutung).
        double speedKmh = seg.getRoadClass().getFreeFlowSpeedKmh() * (1.0 - Math.min(0.85, congestion * 0.85));
        double lengthM = Math.max(1.0, seg.getLengthMeters());
        double metersPerFrame = (speedKmh * 1000.0 / 3600.0) * (timer.getDelay() / 1000.0) * vehicleSpeedFactor;
        float step = (float) (metersPerFrame / lengthM);
        for (int i = 0; i < positions.size(); i++) {
            float t = positions.get(i) + step;
            if (t > 1f) {
                t -= 1f; // an den Streckenanfang zurücksetzen (Nachschub-Fahrzeug)
            }
            positions.set(i, t);
        }
    }

    /** Punkt entlang der Segment-Polylinie bei Fortschritt t ∈ [0..1] (lon/lat). */
    private Point2D.Double pointAt(FRoadSegment seg, float t) {
        List<Point2D.Double> wp = seg.getWaypoints();
        double[] cum = cumulativeLengths.get(seg.getId());
        if (cum == null || cum.length != wp.size()) {
            rebuildGeometryCache();
            cum = cumulativeLengths.get(seg.getId());
        }
        double target = t * cum[cum.length - 1];
        int idx = 1;
        while (idx < cum.length - 1 && cum[idx] < target) {
            idx++;
        }
        double segLen = Math.max(1e-9, cum[idx] - cum[idx - 1]);
        double localT = (target - cum[idx - 1]) / segLen;
        Point2D.Double a = wp.get(idx - 1);
        Point2D.Double b = wp.get(idx);
        return new Point2D.Double(a.x + (b.x - a.x) * localT, a.y + (b.y - a.y) * localT);
    }

    // -- Rendering ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setColor(backgroundDark);
        g2.fillRect(0, 0, getWidth(), getHeight());

        if (model != null) {
            paintSegments(g2);
            if (showVehicles) {
                paintVehicles(g2);
            }
            if (showLabels && scale >= labelZoomThreshold) {
                paintLabels(g2);
            }
        }
        if (showLegend) {
            paintLegend(g2);
        }
        if (showHoverPopup && hoverSegment != null && lastMousePoint != null) {
            paintHoverPopup(g2);
        }
        g2.dispose();
    }

    private Color congestionColor(double congestion) {
        double c = Math.max(0, Math.min(1.0, congestion));
        if (c <= 0.5) {
            return FColors.blend(flowLowColor, flowMidColor, (float) (c / 0.5));
        }
        return FColors.blend(flowMidColor, flowHighColor, (float) ((c - 0.5) / 0.5));
    }

    private void paintSegments(Graphics2D g2) {
        for (FRoadSegment seg : model.getSegments()) {
            List<Point2D.Double> wp = seg.getWaypoints();
            Path2D.Double path = new Path2D.Double();
            path.moveTo(toScreenX(wp.get(0).x), toScreenY(wp.get(0).y));
            for (int i = 1; i < wp.size(); i++) {
                path.lineTo(toScreenX(wp.get(i).x), toScreenY(wp.get(i).y));
            }
            float widthPx = (float) Math.max(1.5, seg.getRoadClass().getBaseWidth() * widthScale);
            boolean isSelected = seg == selectedSegment;
            boolean isHover = seg == hoverSegment;

            if (isSelected || isHover) {
                g2.setColor(FColors.withAlpha(isSelected ? selectedGlowColor : hoverGlowColor, 90));
                g2.setStroke(new BasicStroke(widthPx + 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(path);
            }

            g2.setColor(FColors.withAlpha(glassRim, 130));
            g2.setStroke(new BasicStroke(widthPx + 1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);

            g2.setColor(congestionColor(seg.getCongestion()));
            g2.setStroke(new BasicStroke(widthPx, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);

            if (seg.isOneWay()) {
                paintDirectionArrow(g2, seg, widthPx);
            }
        }
    }

    private void paintDirectionArrow(Graphics2D g2, FRoadSegment seg, float roadWidthPx) {
        Point2D.Double mid = pointAt(seg, 0.5f);
        Point2D.Double ahead = pointAt(seg, Math.min(1f, 0.5f + 0.02f));
        double x1 = toScreenX(mid.x), y1 = toScreenY(mid.y);
        double x2 = toScreenX(ahead.x), y2 = toScreenY(ahead.y);
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double size = Math.max(5, roadWidthPx * 1.1);
        Path2D.Double arrow = new Path2D.Double();
        arrow.moveTo(x1 + Math.cos(angle) * size, y1 + Math.sin(angle) * size);
        arrow.lineTo(x1 + Math.cos(angle + 2.5) * size * 0.6, y1 + Math.sin(angle + 2.5) * size * 0.6);
        arrow.lineTo(x1 + Math.cos(angle - 2.5) * size * 0.6, y1 + Math.sin(angle - 2.5) * size * 0.6);
        arrow.closePath();
        g2.setColor(labelColor);
        g2.fill(arrow);
    }

    private void paintVehicles(Graphics2D g2) {
        for (FRoadSegment seg : model.getSegments()) {
            List<Float> positions = vehiclePositions.get(seg.getId());
            if (positions == null) {
                continue;
            }
            for (float t : positions) {
                Point2D.Double p = pointAt(seg, t);
                double x = toScreenX(p.x);
                double y = toScreenY(p.y);
                if (x < -20 || x > getWidth() + 20 || y < -20 || y > getHeight() + 20) {
                    continue;
                }
                g2.setColor(FColors.withAlpha(vehicleColor, 70));
                g2.fill(new Ellipse2D.Double(x - 4.5, y - 4.5, 9, 9));
                g2.setColor(vehicleColor);
                g2.fill(new Ellipse2D.Double(x - 2.2, y - 2.2, 4.4, 4.4));
            }
        }
    }

    private void paintLabels(Graphics2D g2) {
        g2.setFont(getFont() != null ? getFont().deriveFont(Font.PLAIN, 11f) : new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        for (FRoadSegment seg : model.getSegments()) {
            if (seg.getName() == null || seg.getName().isEmpty()) {
                continue;
            }
            Point2D.Double mid = pointAt(seg, 0.5f);
            double x = toScreenX(mid.x);
            double y = toScreenY(mid.y);
            if (x < 0 || x > getWidth() || y < 0 || y > getHeight()) {
                continue;
            }
            int w = fm.stringWidth(seg.getName());
            g2.setColor(FColors.withAlpha(backgroundDark, 190));
            g2.fillRoundRect((int) x - w / 2 - 4, (int) y - 18, w + 8, 15, 6, 6);
            g2.setColor(labelColor);
            g2.drawString(seg.getName(), (int) x - w / 2, (int) y - 7);
        }
    }

    private void paintLegend(Graphics2D g2) {
        int x = 14, y = getHeight() - 44, w = 160, h = 12;
        g2.setColor(FColors.withAlpha(backgroundDark, 200));
        g2.fillRoundRect(x - 8, y - 20, w + 16, h + 34, 10, 10);
        for (int i = 0; i < w; i++) {
            double t = i / (double) w;
            g2.setColor(congestionColor(t));
            g2.drawLine(x + i, y, x + i, y + h);
        }
        g2.setColor(FColors.withAlpha(glassRim, 160));
        g2.drawRoundRect(x, y, w, h, 4, 4);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.setColor(mutedColor);
        g2.drawString("frei", x, y - 5);
        g2.drawString("Stau", x + w - 24, y - 5);
        g2.setColor(labelColor);
        g2.drawString("Verkehrsfluss", x, y + h + 14);
    }

    private void paintHoverPopup(Graphics2D g2) {
        FRoadSegment seg = hoverSegment;
        int px = lastMousePoint.x + 14, py = lastMousePoint.y + 10;
        String line1 = (seg.getName() == null || seg.getName().isEmpty() ? "Straße" : seg.getName())
                + " (" + seg.getRoadClass().getLabel() + ")";
        String line2 = "Auslastung: " + Math.round(Math.min(999, seg.getCongestion() * 100)) + " %";
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        int w = Math.max(fm.stringWidth(line1), fm.stringWidth(line2)) + 16;
        int h = 36;
        g2.setColor(FColors.withAlpha(backgroundDark, 235));
        g2.fillRoundRect(px, py, w, h, 8, 8);
        g2.setColor(FColors.withAlpha(glassRim, 160));
        g2.drawRoundRect(px, py, w, h, 8, 8);
        g2.setColor(labelColor);
        g2.drawString(line1, px + 8, py + 15);
        g2.setColor(congestionColor(seg.getCongestion()));
        g2.drawString(line2, px + 8, py + 29);
    }
}
