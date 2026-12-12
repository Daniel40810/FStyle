package com.dan.fnetwork;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Knoten-Kanten-Diagramm im F-Style (ReagenzglasBar / Laboratory Dark).
 *
 * <p>Architektonisch eng an {@code com.dan.fgeochart.FGeoChart} angelehnt:
 * Model-getrieben, Pan/Zoom per Maus, ein einziger 16-ms-{@link Timer} treibt
 * alle Animationen, Theme-Bindung ueber {@link FTheme.ThemeListener} in
 * {@link #addNotify()}/{@link #removeNotify()}.</p>
 *
 * <p><b>Koordinatensystem:</b> Knotenpositionen ({@code lon}/{@code lat}) werden
 * linear auf Bildschirmkoordinaten abgebildet ({@link #toScreenX(double)} /
 * {@link #toScreenY(double)}). Die Komponente selbst kennt keine Kartenprojektion
 * &mdash; wer echte Geo-Koordinaten zeigen will, projiziert sie vorab (z. B. mit
 * {@code com.dan.fgeochart.FGeoProjection}) und speichert die projizierten Werte
 * in {@link FNetworkNode}. So bleibt die Komponente gleichermassen fuer
 * geographische Netze und fuer Force-Directed-Layouts in beliebigen Einheiten
 * nutzbar.</p>
 *
 * <p><b>Animationen (alle ueber denselben Timer, siehe Klassendoku der
 * einzelnen Felder):</b></p>
 * <ul>
 *   <li>Hover-Glow auf Knoten (easeIn/easeOut, wie {@code FGeoChart})</li>
 *   <li>Auswahl-Puls-Ring auf dem selektierten Knoten (kontinuierlich)</li>
 *   <li>Fluss-Welle entlang Kanten mit {@code flow > 0} (wandernde Sinus-Helligkeit)</li>
 *   <li>Routen-Hervorhebung: laufender Dash-Offset, danach Fade-out</li>
 *   <li>Sanftes Pan/Zoom-Einschwingen bei programmatischen Sprüngen
 *       ({@link #panTo(double, double)} / {@link #zoomTo(double)})</li>
 * </ul>
 */
public class FNetworkGraph extends JComponent implements FTheme.ThemeListener {

    // -----------------------------------------------------------------
    // Theme-gebundene Farben (public Felder, wie FGeoChart) — werden von
    // applyTheme() gesetzt, sind aber danach frei ueberschreibbar (bis zum
    // naechsten Theme-Wechsel).
    // -----------------------------------------------------------------

    public Color backgroundDark;
    public Color edgeColor;
    public Color nodeColor;
    public Color glassRim;
    public Color labelColor;
    public Color mutedColor;
    public Color hoverGlowColor;
    public Color selectedGlowColor;
    public Color routeColor;
    public Color flowLowColor;
    public Color flowHighColor;

    // -----------------------------------------------------------------
    // Model
    // -----------------------------------------------------------------

    private FNetworkGraphModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            String prop = evt.getPropertyName();
            if ("nodes".equals(prop) || "data".equals(prop)) {
                recomputeValueRange();
                rebuildSpatialIndex();
            }
            ensureRunning();
            revalidate();
            repaint();
        }
    };

    private double minNodeValue;
    private double maxNodeValue;

    /** Per Kategorie-Name uebersteuerte Knotenfarbe (Fallback: {@link #nodeColor}). */
    private final Map<String, Color> categoryColors = new LinkedHashMap<String, Color>();

    // -----------------------------------------------------------------
    // Grid-Bucket-Spatial-Index (statisch, Welt-Koordinaten) — Grundlage
    // fuer Viewport-Culling bei grossen Netzen. Wird nur bei Knoten-
    // Aenderungen neu aufgebaut, nicht pro Frame.
    // -----------------------------------------------------------------

    private static final int SPATIAL_GRID_DIVISIONS = 32;
    private FNetworkSpatialIndex spatialIndex;
    private double viewportMarginPx = 40.0;

    /** Letzter sichtbarer Knotenbestand (fuer Picking zwischen Frames). */
    private List<FNetworkNode> lastVisibleNodes = java.util.Collections.emptyList();

    // -----------------------------------------------------------------
    // LOD-Clustering (dynamisch, Bildschirm-Koordinaten) — bei hoher
    // Knotendichte auf dem Bildschirm (unabhaengig vom Zoom-Level an sich)
    // werden benachbarte Knoten zu einer pulsierenden Cluster-Bubble
    // zusammengefasst, statt einzeln ueberlappend gemalt zu werden.
    // -----------------------------------------------------------------

    private boolean clusteringEnabled = true;
    private double clusterCellPx = 30.0;
    private double clusterPulseSpeed = 0.05;
    private double clusterPulseTime;
    private Map<Long, NodeCluster> lastClusters = java.util.Collections.emptyMap();
    private boolean lastHasMultiClusters;
    private Long hoverClusterKey;

    /** Eine Bildschirm-Cluster-Zelle mit &gt;= 1 Mitgliedern. */
    private static final class NodeCluster {
        long key;
        double sx;
        double sy;
        int count;
        final List<FNetworkNode> members = new ArrayList<FNetworkNode>();
    }

    // -----------------------------------------------------------------
    // View-Zustand (Pan/Zoom)
    // -----------------------------------------------------------------

    private double centerLon;
    private double centerLat;
    private double scale;        // Pixel pro Einheit
    private double minScale = 2.0;
    private double maxScale = 800.0;

    /** Ziel fuer sanftes Pan-Einschwingen; {@code null} = keine Pan-Animation aktiv. */
    private Double panTargetLon;
    private Double panTargetLat;
    private double panEase = 0.15;

    /** Ziel fuer sanftes Zoom-Einschwingen; {@code null} = keine Zoom-Animation aktiv. */
    private Double zoomTargetScale;
    private double zoomEase = 0.18;

    private Point dragStart;
    private double dragStartCenterLon;
    private double dragStartCenterLat;
    private boolean dragging;

    // -----------------------------------------------------------------
    // Darstellung / Geometrie
    // -----------------------------------------------------------------

    private int nodeRadius = 7;
    private int nodeRadiusMax = 10;
    private boolean sizeByValue = false;
    private float edgeStrokeWidth = 1.6f;

    private boolean showLabels = false;
    private double labelZoomThreshold = 60.0;

    private boolean showHoverPopup = true;

    // -----------------------------------------------------------------
    // Animation
    // -----------------------------------------------------------------

    private boolean animated = true;
    private double hoverEaseIn = 0.18;
    private double hoverEaseOut = 0.14;
    private double pulseSpeed = 0.06;
    private double flowSpeed = 0.05;
    private double waveCycles = 2.0;

    private double routeDashSpeed = 0.6;
    private int routeHoldFrames = 140;
    private double routeFadeSpeed = 0.04;

    private final Timer timer;

    private float hoverProgress;
    private FNetworkNode hoverNode;

    private FNetworkNode selectedNode;
    private double pulseTime;
    private float selectedPulse;

    private double flowOffset;

    private List<FNetworkEdge> routeEdges;
    private double routeDashOffset;
    private float routeAlpha;
    private boolean routeAnimating;
    private int routeElapsedFrames;

    private Point lastMousePoint;

    // -----------------------------------------------------------------
    // Listener
    // -----------------------------------------------------------------

    private final List<FNetworkGraphListener> listeners = new ArrayList<FNetworkGraphListener>();

    // -----------------------------------------------------------------
    // Konstruktor
    // -----------------------------------------------------------------

    public FNetworkGraph() {
        setOpaque(false);
        setPreferredSize(new Dimension(520, 380));
        setFocusable(true);

        centerLon = 0.0;
        centerLat = 0.0;
        scale = 40.0;

        // Defaults sofort setzen (nicht erst in addNotify), damit Headless-
        // Smoke-Tests, die paint() ohne Peer/addNotify aufrufen, funktionieren.
        applyTheme(FTheme.getInstance());

        timer = new Timer(16, null);
        timer.setRepeats(true);
        timer.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                tick();
            }
        });

        installMouseHandlers();
    }

    private void installMouseHandlers() {
        MouseAdapter clickDrag = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                dragStart = e.getPoint();
                dragStartCenterLon = centerLon;
                dragStartCenterLat = centerLat;
                dragging = false;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!dragging) {
                    clickAt(e.getPoint());
                }
                dragging = false;
                dragStart = null;
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lastMousePoint = null;
                hoverClusterKey = null;
                if (hoverNode != null) {
                    hoverNode = null;
                    ensureRunning();
                    fireNodeHovered(null);
                }
                repaint();
            }
        };

        MouseMotionAdapter moveDrag = new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart == null) {
                    return;
                }
                int dx = e.getX() - dragStart.x;
                int dy = e.getY() - dragStart.y;
                if (!dragging && (Math.abs(dx) > 3 || Math.abs(dy) > 3)) {
                    dragging = true;
                }
                if (dragging) {
                    // Programmatisches Pan-Ziel verwerfen — der Nutzer uebernimmt.
                    panTargetLon = null;
                    panTargetLat = null;
                    centerLon = dragStartCenterLon - dx / scale;
                    centerLat = dragStartCenterLat + dy / scale;
                    repaint();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                lastMousePoint = e.getPoint();
                NodeCluster hitCluster = findClusterAt(e.getPoint());
                if (hitCluster != null) {
                    if (hoverNode != null) {
                        hoverNode = null;
                        fireNodeHovered(null);
                    }
                    Long key = hitCluster.key;
                    if (hoverClusterKey == null || hoverClusterKey.longValue() != key.longValue()) {
                        hoverClusterKey = key;
                        ensureRunning();
                    }
                } else {
                    hoverClusterKey = null;
                    FNetworkNode hit = findNodeAt(e.getPoint());
                    if (hit != hoverNode) {
                        hoverNode = hit;
                        ensureRunning();
                        fireNodeHovered(hit);
                    }
                }
                if (showHoverPopup) {
                    repaint();
                }
            }
        };

        MouseWheelListener wheel = new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = Math.pow(1.1, -e.getWheelRotation());
                zoomAt(e.getPoint(), factor);
            }
        };

        addMouseListener(clickDrag);
        addMouseMotionListener(moveDrag);
        addMouseWheelListener(wheel);
    }

    // -----------------------------------------------------------------
    // Theme-Bindung
    // -----------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
        applyTheme(FTheme.getInstance());
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(this);
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        applyTheme(theme);
        repaint();
    }

    private void applyTheme(FTheme theme) {
        backgroundDark = theme.getBackground();
        edgeColor = FColors.withAlpha(theme.getTextMuted(), 150);
        nodeColor = theme.getPrimary();
        glassRim = theme.getGlassRim();
        labelColor = theme.getText();
        mutedColor = theme.getTextMuted();
        hoverGlowColor = theme.getGlow();
        selectedGlowColor = theme.getAccent();
        routeColor = theme.getAccent();
        flowLowColor = theme.getPrimary();
        flowHighColor = theme.getAccent();
    }

    // -----------------------------------------------------------------
    // Model
    // -----------------------------------------------------------------

    public FNetworkGraphModel getModel() {
        return model;
    }

    public void setModel(FNetworkGraphModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        hoverNode = null;
        selectedNode = null;
        hoverClusterKey = null;
        routeEdges = null;
        routeAnimating = false;
        recomputeValueRange();
        rebuildSpatialIndex();
        ensureRunning();
        revalidate();
        repaint();
    }

    private void rebuildSpatialIndex() {
        if (model == null || model.getNodeCount() == 0) {
            spatialIndex = null;
            return;
        }
        spatialIndex = new FNetworkSpatialIndex(model.getNodes(), SPATIAL_GRID_DIVISIONS);
    }

    /**
     * Liefert die im aktuellen Viewport (plus {@link #viewportMarginPx} Rand)
     * sichtbaren Knoten mittels {@link #spatialIndex}. Ohne Index (leeres
     * Model) oder ohne Groesse (noch nicht layoutet) wird die volle
     * Knotenliste zurueckgegeben.
     */
    private List<FNetworkNode> visibleNodes() {
        if (model == null) {
            return java.util.Collections.emptyList();
        }
        if (spatialIndex == null || getWidth() <= 0 || getHeight() <= 0) {
            return model.getNodes();
        }
        double marginUnits = viewportMarginPx / scale;
        double minLon = toLon(0) - marginUnits;
        double maxLon = toLon(getWidth()) + marginUnits;
        double minLat = toLat(getHeight()) - marginUnits;
        double maxLat = toLat(0) + marginUnits;
        return spatialIndex.query(minLon, minLat, maxLon, maxLat);
    }

    private long clusterKeyOf(double sx, double sy) {
        long cx = (long) Math.floor(sx / clusterCellPx);
        long cy = (long) Math.floor(sy / clusterCellPx);
        return (cx << 32) ^ (cy & 0xffffffffL);
    }

    /** Gruppiert sichtbare Knoten nach Bildschirm-Zelle ({@link #clusterCellPx}). */
    private Map<Long, NodeCluster> buildClusters(List<FNetworkNode> visible) {
        Map<Long, NodeCluster> map = new LinkedHashMap<Long, NodeCluster>();
        for (int i = 0; i < visible.size(); i++) {
            FNetworkNode n = visible.get(i);
            double sx = toScreenX(n.getLon());
            double sy = toScreenY(n.getLat());
            long key = clusterKeyOf(sx, sy);
            NodeCluster nc = map.get(key);
            if (nc == null) {
                nc = new NodeCluster();
                nc.key = key;
                map.put(key, nc);
            }
            nc.members.add(n);
            nc.count++;
            nc.sx += sx;
            nc.sy += sy;
        }
        boolean hasMulti = false;
        for (NodeCluster nc : map.values()) {
            nc.sx /= nc.count;
            nc.sy /= nc.count;
            if (nc.count > 1) {
                hasMulti = true;
            }
        }
        lastHasMultiClusters = hasMulti;
        return map;
    }

    private double clusterRadius(NodeCluster nc) {
        double base = nodeRadius + 4;
        double extra = Math.min(nodeRadiusMax * 1.8, Math.sqrt(nc.count) * 3.0);
        return base + extra;
    }

    /** Grobe AABB-Sichtbarkeitspruefung einer Kante gegen den Komponentenbereich. */
    private boolean segmentMaybeVisible(double x1, double y1, double x2, double y2) {
        double margin = viewportMarginPx;
        double minX = Math.min(x1, x2) - margin;
        double maxX = Math.max(x1, x2) + margin;
        double minY = Math.min(y1, y2) - margin;
        double maxY = Math.max(y1, y2) + margin;
        return maxX >= 0 && minX <= getWidth() && maxY >= 0 && minY <= getHeight();
    }

    private void recomputeValueRange() {
        minNodeValue = 0;
        maxNodeValue = 0;
        if (model == null) {
            return;
        }
        List<FNetworkNode> nodes = model.getNodes();
        if (nodes.isEmpty()) {
            return;
        }
        double lo = Double.POSITIVE_INFINITY;
        double hi = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < nodes.size(); i++) {
            double v = nodes.get(i).getValue();
            if (v < lo) {
                lo = v;
            }
            if (v > hi) {
                hi = v;
            }
        }
        minNodeValue = lo;
        maxNodeValue = hi;
    }

    // -----------------------------------------------------------------
    // Kategorie-Farben
    // -----------------------------------------------------------------

    public void setCategoryColor(String category, Color color) {
        categoryColors.put(category, color);
        repaint();
    }

    public Color getCategoryColor(String category) {
        return categoryColors.get(category);
    }

    private Color resolveNodeColor(FNetworkNode n) {
        if (n.getCategory() != null) {
            Color c = categoryColors.get(n.getCategory());
            if (c != null) {
                return c;
            }
        }
        return nodeColor;
    }

    // -----------------------------------------------------------------
    // View-API (Pan/Zoom)
    // -----------------------------------------------------------------

    /** Setzt die Ansicht sofort, ohne Animation. */
    public void setView(double centerLon, double centerLat, double scale) {
        this.centerLon = centerLon;
        this.centerLat = centerLat;
        this.scale = clampScale(scale);
        panTargetLon = null;
        panTargetLat = null;
        zoomTargetScale = null;
        repaint();
    }

    /**
     * Schwenkt sanft zu einer neuen Mitte (Easing-Idiom der Bibliothek:
     * {@code progress += (target-progress) * speed}, siehe {@link #panEase}).
     * Kein fixer Duration-Parameter &mdash; konsistent mit dem
     * geschwindigkeitsbasierten Easing aller anderen F-Komponenten.
     */
    public void panTo(double lon, double lat) {
        panTargetLon = lon;
        panTargetLat = lat;
        ensureRunning();
    }

    /** Zoomt sanft auf die angegebene Skala (Pixel pro Einheit), geklemmt auf [minScale, maxScale]. */
    public void zoomTo(double scale) {
        zoomTargetScale = clampScale(scale);
        ensureRunning();
    }

    /** Berechnet die Bounding-Box aller Knoten und zoomt/schwenkt darauf (mit Rand). */
    public void zoomToFit() {
        if (model == null || model.getNodeCount() == 0) {
            return;
        }
        List<FNetworkNode> nodes = model.getNodes();
        double minLon = Double.POSITIVE_INFINITY, maxLon = Double.NEGATIVE_INFINITY;
        double minLat = Double.POSITIVE_INFINITY, maxLat = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < nodes.size(); i++) {
            FNetworkNode n = nodes.get(i);
            minLon = Math.min(minLon, n.getLon());
            maxLon = Math.max(maxLon, n.getLon());
            minLat = Math.min(minLat, n.getLat());
            maxLat = Math.max(maxLat, n.getLat());
        }
        double spanLon = Math.max(1e-6, maxLon - minLon);
        double spanLat = Math.max(1e-6, maxLat - minLat);
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        double sx = (w * 0.8) / spanLon;
        double sy = (h * 0.8) / spanLat;
        double target = Math.min(sx, sy);

        // Zoom-Grenzen an die tatsaechliche Datenausdehnung anpassen (nur
        // erweitern, nie einschraenken) — "auf Netz zoomen" muss unabhaengig
        // von der verwendeten Koordinaten-Einheit (Lon/Lat-Grad auf
        // Strassenblock-Ebene, Meter, Force-Directed-Einheiten...) immer
        // tatsaechlich passen, statt an einer fuer andere Massstaebe
        // konfigurierten minScale/maxScale zu scheitern (siehe FGeoChart-
        // Konvention: deren 2..800 sind fuer Land-/Kontinent-Ausschnitte
        // gedacht, nicht fuer hyperlokale Netzgraphen mit 0.01..0.1 Grad
        // Ausdehnung).
        if (target > maxScale) {
            maxScale = target * 1.2;
        }
        if (target < minScale) {
            minScale = target * 0.8;
        }

        panTo((minLon + maxLon) / 2.0, (minLat + maxLat) / 2.0);
        zoomTo(target);
    }

    public double getCenterLon() {
        return centerLon;
    }

    public double getCenterLat() {
        return centerLat;
    }

    public double getGraphScale() {
        return scale;
    }

    public double getMinScale() {
        return minScale;
    }

    public void setMinScale(double minScale) {
        this.minScale = minScale;
    }

    public double getMaxScale() {
        return maxScale;
    }

    public void setMaxScale(double maxScale) {
        this.maxScale = maxScale;
    }

    private double clampScale(double s) {
        return Math.max(minScale, Math.min(maxScale, s));
    }

    private void zoomAt(Point p, double factor) {
        double lon = toLon(p.x);
        double lat = toLat(p.y);
        zoomTargetScale = null; // sofortiger Wheel-Zoom uebersteuert laufende Ziel-Animation
        scale = clampScale(scale * factor);
        centerLon = lon - (p.x - getWidth() / 2.0) / scale;
        centerLat = lat + (p.y - getHeight() / 2.0) / scale;
        repaint();
    }

    // --- Koordinaten-Transformation (public, wie FGeoChart) ---------------

    public double toScreenX(double lon) {
        return getWidth() / 2.0 + (lon - centerLon) * scale;
    }

    public double toScreenY(double lat) {
        return getHeight() / 2.0 - (lat - centerLat) * scale;
    }

    public double toLon(double screenX) {
        return centerLon + (screenX - getWidth() / 2.0) / scale;
    }

    public double toLat(double screenY) {
        return centerLat - (screenY - getHeight() / 2.0) / scale;
    }

    // -----------------------------------------------------------------
    // Selektion / Routing / Fluss (oeffentliche Interaktions-API)
    // -----------------------------------------------------------------

    public FNetworkNode getSelectedNode() {
        return selectedNode;
    }

    private void clickAt(java.awt.Point p) {
        FNetworkNode hit = findNodeAt(p);
        if (hit != null) {
            FNetworkNode old = selectedNode;
            selectedNode = hit;
            pulseTime = 0;
            selectedPulse = 0f;
            ensureRunning();
            fireSelectionChanged(old, hit);
            fireNodeClicked(hit);
            repaint();
        }
    }

    /** F&uuml;r Tests: ein Klick an dieser Stelle, wie mit der Maus (ohne Ziehen). */
    public void simulateClickForTest(int x, int y) {
        clickAt(new java.awt.Point(x, y));
    }

    public void selectNode(FNetworkNode node) {
        FNetworkNode old = selectedNode;
        selectedNode = node;
        pulseTime = 0;
        selectedPulse = 0f;
        ensureRunning();
        fireSelectionChanged(old, node);
        repaint();
    }

    /**
     * Startet die Routen-Hervorhebung: laufender Dash-Marsch entlang der
     * Kanten, nach {@link #routeHoldFrames} Frames automatisches Fade-out.
     * {@code null} oder leere Liste loescht eine laufende Hervorhebung sofort.
     */
    public void animateRoute(List<FNetworkEdge> path) {
        if (path == null || path.isEmpty()) {
            routeEdges = null;
            routeAnimating = false;
            repaint();
            return;
        }
        routeEdges = new ArrayList<FNetworkEdge>(path);
        routeDashOffset = 0;
        routeAlpha = 1f;
        routeElapsedFrames = 0;
        routeAnimating = true;
        ensureRunning();
        repaint();
    }

    /** Bricht eine laufende Routen-Animation sofort ab (keine Fade-out-Phase). */
    public void stopAnimation() {
        if (routeAnimating) {
            List<FNetworkEdge> finished = routeEdges;
            routeAnimating = false;
            routeEdges = null;
            fireRouteAnimationFinished(finished);
            repaint();
        }
    }

    public boolean isAnimating() {
        return timer.isRunning();
    }

    /**
     * Setzt die normierte Auslastung ({@code 0..1}, wird intern geklemmt) einer
     * Kante und stoesst bei Bedarf die Fluss-Wellen-Animation an.
     */
    public void setEdgeFlow(FNetworkEdge edge, double flow01) {
        if (edge == null) {
            return;
        }
        edge.setFlow(flow01);
        ensureRunning();
        repaint();
    }

    // -----------------------------------------------------------------
    // Bean-Properties
    // -----------------------------------------------------------------

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            timer.stop();
        }
        repaint();
    }

    public boolean isSizeByValue() {
        return sizeByValue;
    }

    public void setSizeByValue(boolean sizeByValue) {
        this.sizeByValue = sizeByValue;
        repaint();
    }

    public int getNodeRadius() {
        return nodeRadius;
    }

    public void setNodeRadius(int nodeRadius) {
        this.nodeRadius = nodeRadius;
        repaint();
    }

    public int getNodeRadiusMax() {
        return nodeRadiusMax;
    }

    public void setNodeRadiusMax(int nodeRadiusMax) {
        this.nodeRadiusMax = nodeRadiusMax;
        repaint();
    }

    public float getEdgeStrokeWidth() {
        return edgeStrokeWidth;
    }

    public void setEdgeStrokeWidth(float edgeStrokeWidth) {
        this.edgeStrokeWidth = edgeStrokeWidth;
        repaint();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        repaint();
    }

    public double getLabelZoomThreshold() {
        return labelZoomThreshold;
    }

    public void setLabelZoomThreshold(double labelZoomThreshold) {
        this.labelZoomThreshold = labelZoomThreshold;
        repaint();
    }

    public boolean isShowHoverPopup() {
        return showHoverPopup;
    }

    public void setShowHoverPopup(boolean showHoverPopup) {
        this.showHoverPopup = showHoverPopup;
        repaint();
    }

    public boolean isClusteringEnabled() {
        return clusteringEnabled;
    }

    public void setClusteringEnabled(boolean clusteringEnabled) {
        this.clusteringEnabled = clusteringEnabled;
        repaint();
    }

    public double getClusterCellPx() {
        return clusterCellPx;
    }

    public void setClusterCellPx(double clusterCellPx) {
        this.clusterCellPx = clusterCellPx;
        repaint();
    }

    public double getViewportMarginPx() {
        return viewportMarginPx;
    }

    public void setViewportMarginPx(double viewportMarginPx) {
        this.viewportMarginPx = viewportMarginPx;
        repaint();
    }

    public double getFlowSpeed() {
        return flowSpeed;
    }

    public void setFlowSpeed(double flowSpeed) {
        this.flowSpeed = flowSpeed;
    }

    public double getHoverEaseIn() {
        return hoverEaseIn;
    }

    public void setHoverEaseIn(double hoverEaseIn) {
        this.hoverEaseIn = hoverEaseIn;
    }

    public double getHoverEaseOut() {
        return hoverEaseOut;
    }

    public void setHoverEaseOut(double hoverEaseOut) {
        this.hoverEaseOut = hoverEaseOut;
    }

    public double getPulseSpeed() {
        return pulseSpeed;
    }

    public void setPulseSpeed(double pulseSpeed) {
        this.pulseSpeed = pulseSpeed;
    }

    public Color getBackgroundDark() {
        return backgroundDark;
    }

    public void setBackgroundDark(Color backgroundDark) {
        this.backgroundDark = backgroundDark;
        repaint();
    }

    public Color getEdgeColor() {
        return edgeColor;
    }

    public void setEdgeColor(Color edgeColor) {
        this.edgeColor = edgeColor;
        repaint();
    }

    public Color getNodeColor() {
        return nodeColor;
    }

    public void setNodeColor(Color nodeColor) {
        this.nodeColor = nodeColor;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color glassRim) {
        this.glassRim = glassRim;
        repaint();
    }

    public Color getLabelColor() {
        return labelColor;
    }

    public void setLabelColor(Color labelColor) {
        this.labelColor = labelColor;
        repaint();
    }

    public Color getMutedColor() {
        return mutedColor;
    }

    public void setMutedColor(Color mutedColor) {
        this.mutedColor = mutedColor;
        repaint();
    }

    public Color getHoverGlowColor() {
        return hoverGlowColor;
    }

    public void setHoverGlowColor(Color hoverGlowColor) {
        this.hoverGlowColor = hoverGlowColor;
        repaint();
    }

    public Color getSelectedGlowColor() {
        return selectedGlowColor;
    }

    public void setSelectedGlowColor(Color selectedGlowColor) {
        this.selectedGlowColor = selectedGlowColor;
        repaint();
    }

    public Color getRouteColor() {
        return routeColor;
    }

    public void setRouteColor(Color routeColor) {
        this.routeColor = routeColor;
        repaint();
    }

    public Color getFlowLowColor() {
        return flowLowColor;
    }

    public void setFlowLowColor(Color flowLowColor) {
        this.flowLowColor = flowLowColor;
        repaint();
    }

    public Color getFlowHighColor() {
        return flowHighColor;
    }

    public void setFlowHighColor(Color flowHighColor) {
        this.flowHighColor = flowHighColor;
        repaint();
    }

    // -----------------------------------------------------------------
    // Listener
    // -----------------------------------------------------------------

    public void addNetworkGraphListener(FNetworkGraphListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeNetworkGraphListener(FNetworkGraphListener l) {
        listeners.remove(l);
    }

    private void fireNodeClicked(FNetworkNode n) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).nodeClicked(n);
        }
    }

    private void fireNodeHovered(FNetworkNode n) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).nodeHovered(n);
        }
    }

    private void fireSelectionChanged(FNetworkNode oldNode, FNetworkNode newNode) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).selectionChanged(oldNode, newNode);
        }
    }

    private void fireRouteAnimationFinished(List<FNetworkEdge> route) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).routeAnimationFinished(route);
        }
    }

    // -----------------------------------------------------------------
    // Picking (Node-Hit-Test)
    // -----------------------------------------------------------------

    /**
     * Sucht den naechstgelegenen Einzelknoten unter {@code p}. Iteriert nur
     * ueber den zuletzt gemalten sichtbaren Bestand ({@link #lastVisibleNodes},
     * durch Viewport-Culling bereits vorgefiltert) statt ueber alle Knoten.
     * Knoten, die aktuell Teil einer Cluster-Bubble sind (visuell verschmolzen,
     * nicht einzeln dargestellt), werden hier bewusst nicht gefunden &mdash;
     * dafuer ist {@link #findClusterAt(Point)} zustaendig.
     */
    private FNetworkNode findNodeAt(Point p) {
        if (model == null || p == null) {
            return null;
        }
        List<FNetworkNode> nodes = lastVisibleNodes;
        FNetworkNode best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (int i = 0; i < nodes.size(); i++) {
            FNetworkNode n = nodes.get(i);
            double sx = toScreenX(n.getLon());
            double sy = toScreenY(n.getLat());
            if (clusteringEnabled) {
                NodeCluster nc = lastClusters.get(clusterKeyOf(sx, sy));
                if (nc != null && nc.count > 1) {
                    continue; // Teil einer Bubble -> nicht einzeln anklickbar
                }
            }
            double r = nodeDisplayRadius(n) + 4;
            double d = p.distance(sx, sy);
            if (d <= r && d < bestDist) {
                bestDist = d;
                best = n;
            }
        }
        return best;
    }

    /** Sucht die Cluster-Bubble unter {@code p} (nur Bubbles mit &gt; 1 Mitglied). */
    private NodeCluster findClusterAt(Point p) {
        if (!clusteringEnabled || p == null || lastClusters.isEmpty()) {
            return null;
        }
        for (NodeCluster nc : lastClusters.values()) {
            if (nc.count <= 1) {
                continue;
            }
            double r = clusterRadius(nc);
            if (p.distance(nc.sx, nc.sy) <= r) {
                return nc;
            }
        }
        return null;
    }

    private double nodeDisplayRadius(FNetworkNode n) {
        if (!sizeByValue || maxNodeValue <= minNodeValue) {
            return nodeRadius;
        }
        double t = (n.getValue() - minNodeValue) / (maxNodeValue - minNodeValue);
        t = Math.max(0.0, Math.min(1.0, t));
        return nodeRadius + t * nodeRadiusMax;
    }

    // -----------------------------------------------------------------
    // Animations-Timer (einziger 16-ms-Timer, wie in Abschnitt 4 des Skills)
    // -----------------------------------------------------------------

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean more = false;

        // 1) Hover-Glow-Easing
        double targetHover = (hoverNode != null) ? 1.0 : 0.0;
        double ease = (hoverProgress < targetHover) ? hoverEaseIn : hoverEaseOut;
        hoverProgress += (targetHover - hoverProgress) * ease;
        if (Math.abs(targetHover - hoverProgress) < 0.004) {
            hoverProgress = (float) targetHover;
        } else {
            more = true;
        }

        // 2) Auswahl-Puls (kontinuierlich solange etwas selektiert ist)
        if (selectedNode != null) {
            pulseTime += pulseSpeed;
            selectedPulse = (float) (0.5 + 0.5 * Math.sin(pulseTime));
            more = true;
        }

        // 3) Fluss-Welle (kontinuierlich solange mind. eine Kante Fluss > 0 hat)
        boolean anyFlow = false;
        if (model != null) {
            List<FNetworkEdge> edges = model.getEdges();
            for (int i = 0; i < edges.size(); i++) {
                if (edges.get(i).getFlow() > 0.001) {
                    anyFlow = true;
                    break;
                }
            }
        }
        if (anyFlow) {
            flowOffset += flowSpeed;
            more = true;
        }

        // 3b) Cluster-Idle-Wave (kontinuierlich solange mind. eine Bubble sichtbar ist)
        if (clusteringEnabled && lastHasMultiClusters) {
            clusterPulseTime += clusterPulseSpeed;
            more = true;
        }

        // 4) Routen-Animation: Dash-Marsch, nach Haltezeit Fade-out
        if (routeAnimating && routeEdges != null) {
            routeDashOffset += routeDashSpeed;
            routeElapsedFrames++;
            if (routeElapsedFrames > routeHoldFrames) {
                routeAlpha += (0f - routeAlpha) * routeFadeSpeed;
                if (routeAlpha < 0.02f) {
                    routeAlpha = 0f;
                    routeAnimating = false;
                    List<FNetworkEdge> finished = routeEdges;
                    routeEdges = null;
                    fireRouteAnimationFinished(finished);
                }
            }
            more = true;
        }

        // 5) Pan-Easing
        if (panTargetLon != null) {
            centerLon += (panTargetLon - centerLon) * panEase;
            centerLat += (panTargetLat - centerLat) * panEase;
            if (Math.abs(panTargetLon - centerLon) < 1e-4 && Math.abs(panTargetLat - centerLat) < 1e-4) {
                centerLon = panTargetLon;
                centerLat = panTargetLat;
                panTargetLon = null;
                panTargetLat = null;
            } else {
                more = true;
            }
        }

        // 6) Zoom-Easing
        if (zoomTargetScale != null) {
            scale += (zoomTargetScale - scale) * zoomEase;
            if (Math.abs(zoomTargetScale - scale) < 0.01) {
                scale = zoomTargetScale;
                zoomTargetScale = null;
            } else {
                more = true;
            }
        }

        repaint();
        if (!more) {
            timer.stop();
        }
    }

    // -----------------------------------------------------------------
    // Painting
    // -----------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g2.setColor(backgroundDark);
            g2.fillRect(0, 0, getWidth(), getHeight());

            if (model != null) {
                // 1) Viewport-Culling: nur Knoten im (Rand-erweiterten) Sichtbereich.
                List<FNetworkNode> visible = visibleNodes();
                // 2) LOD-Clustering: dichte Bildschirm-Zellen zu Bubbles gruppieren.
                lastClusters = clusteringEnabled ? buildClusters(visible) : java.util.Collections.<Long, NodeCluster>emptyMap();
                lastVisibleNodes = visible;

                paintEdges(g2);
                if (routeEdges != null) {
                    paintRoute(g2);
                }
                paintNodes(g2, visible);
                if (showLabels && scale >= labelZoomThreshold) {
                    paintLabels(g2, visible);
                }
            }
            paintHoverPopup(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintEdges(Graphics2D g2) {
        List<FNetworkEdge> edges = model.getEdges();
        for (int i = 0; i < edges.size(); i++) {
            FNetworkEdge e = edges.get(i);
            double x1 = toScreenX(e.getFrom().getLon());
            double y1 = toScreenY(e.getFrom().getLat());
            double x2 = toScreenX(e.getTo().getLon());
            double y2 = toScreenY(e.getTo().getLat());

            if (clusteringEnabled) {
                long k1 = clusterKeyOf(x1, y1);
                long k2 = clusterKeyOf(x2, y2);
                if (k1 == k2) {
                    continue; // beide Enden in derselben Bubble -> Kante verschwindet intern
                }
                NodeCluster c1 = lastClusters.get(k1);
                NodeCluster c2 = lastClusters.get(k2);
                if (c1 != null && c1.count > 1) {
                    x1 = c1.sx;
                    y1 = c1.sy;
                }
                if (c2 != null && c2.count > 1) {
                    x2 = c2.sx;
                    y2 = c2.sy;
                }
            }

            // Viewport-Culling der Kante (Bounding-Box-Test in Bildschirmkoordinaten).
            if (!segmentMaybeVisible(x1, y1, x2, y2)) {
                continue;
            }

            g2.setStroke(new BasicStroke(edgeStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(edgeColor);
            g2.draw(new Line2D.Double(x1, y1, x2, y2));

            if (e.getFlow() > 0.001) {
                paintFlowWave(g2, x1, y1, x2, y2, e.getFlow());
            }
        }
    }

    private void paintFlowWave(Graphics2D g2, double x1, double y1, double x2, double y2, double flow) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        int segments = (int) Math.max(6, Math.min(40, length / 10.0));
        Color flowColor = FColors.blend(flowLowColor, flowHighColor, (float) flow);
        g2.setStroke(new BasicStroke(edgeStrokeWidth + 1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        for (int i = 0; i < segments; i++) {
            double t0 = i / (double) segments;
            double t1 = (i + 1) / (double) segments;
            double phase = t0 * waveCycles * 2 * Math.PI - flowOffset;
            double bright = 0.30 + 0.70 * (0.5 + 0.5 * Math.sin(phase));
            int alpha = (int) Math.round(bright * 220 * flow);
            if (alpha <= 4) {
                continue;
            }
            g2.setColor(FColors.withAlpha(flowColor, Math.min(255, alpha)));
            g2.draw(new Line2D.Double(x1 + dx * t0, y1 + dy * t0, x1 + dx * t1, y1 + dy * t1));
        }
    }

    private void paintRoute(Graphics2D g2) {
        if (routeAlpha <= 0.01f) {
            return;
        }
        int alpha = (int) (routeAlpha * 255);
        Color c = FColors.withAlpha(routeColor, Math.min(255, Math.max(0, alpha)));
        float phase = (float) (routeDashOffset % 18.0);
        BasicStroke dashed = new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[]{10f, 8f}, phase);
        g2.setStroke(dashed);
        g2.setColor(c);
        for (int i = 0; i < routeEdges.size(); i++) {
            FNetworkEdge e = routeEdges.get(i);
            double x1 = toScreenX(e.getFrom().getLon());
            double y1 = toScreenY(e.getFrom().getLat());
            double x2 = toScreenX(e.getTo().getLon());
            double y2 = toScreenY(e.getTo().getLat());
            g2.draw(new Line2D.Double(x1, y1, x2, y2));
        }
    }

    private void paintNodes(Graphics2D g2, List<FNetworkNode> visible) {
        if (clusteringEnabled) {
            for (NodeCluster nc : lastClusters.values()) {
                if (nc.count > 1) {
                    paintClusterBubble(g2, nc);
                } else {
                    paintSingleNode(g2, nc.members.get(0));
                }
            }
        } else {
            for (int i = 0; i < visible.size(); i++) {
                paintSingleNode(g2, visible.get(i));
            }
        }
    }

    private void paintSingleNode(Graphics2D g2, FNetworkNode n) {
        double cx = toScreenX(n.getLon());
        double cy = toScreenY(n.getLat());
        double r = nodeDisplayRadius(n);

        if (n == hoverNode && hoverProgress > 0.01f) {
            paintGlow(g2, cx, cy, r, hoverGlowColor, hoverProgress);
        }

        Ellipse2D circle = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(resolveNodeColor(n));
        g2.fill(circle);
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(circle);

        if (n == selectedNode) {
            double ringR = r + 8;
            g2.setStroke(new BasicStroke(2.5f));
            g2.setColor(FColors.withAlpha(selectedGlowColor, (int) (220 * selectedPulse)));
            g2.draw(new Ellipse2D.Double(cx - ringR, cy - ringR, ringR * 2, ringR * 2));
        }
    }

    /**
     * Malt eine Cluster-Bubble mit kontinuierlicher Idle-Wave (Puls-Glow, der
     * unabhaengig von Hover/Selektion dauerhaft laeuft, solange die Bubble
     * sichtbar ist) und einer zentrierten Mitgliederzahl.
     */
    private void paintClusterBubble(Graphics2D g2, NodeCluster nc) {
        double r = clusterRadius(nc);
        // Phasenoffset aus dem Zell-Schluessel, damit nicht alle Bubbles synchron pulsieren.
        double phase = clusterPulseTime + (Math.abs(nc.key) % 628) / 100.0;
        float glowStrength = (float) (0.35 + 0.35 * Math.sin(phase));
        boolean isHovered = hoverClusterKey != null && hoverClusterKey.longValue() == nc.key;

        paintGlow(g2, nc.sx, nc.sy, r, hoverGlowColor, isHovered ? Math.max(glowStrength, 0.8f) : glowStrength);

        Ellipse2D circle = new Ellipse2D.Double(nc.sx - r, nc.sy - r, r * 2, r * 2);
        g2.setColor(FColors.blend(nodeColor, mutedColor, 0.20f));
        g2.fill(circle);
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(circle);

        String label = String.valueOf(nc.count);
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(labelColor);
        g2.drawString(label, (float) (nc.sx - fm.stringWidth(label) / 2.0),
                (float) (nc.sy + fm.getAscent() / 2.0 - 2));
    }

    private void paintGlow(Graphics2D g2, double cx, double cy, double baseRadius, Color glow, float strength) {
        int layers = 5;
        for (int i = layers; i >= 1; i--) {
            float f = i / (float) layers;
            double r = baseRadius + 4 + f * 10;
            int alpha = (int) (60 * strength * (1.2f - f));
            if (alpha <= 0) {
                continue;
            }
            g2.setColor(FColors.withAlpha(glow, Math.min(255, alpha)));
            g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        }
    }

    private void paintLabels(Graphics2D g2, List<FNetworkNode> visible) {
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        g2.setColor(labelColor);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < visible.size(); i++) {
            FNetworkNode n = visible.get(i);
            if (clusteringEnabled) {
                double sx = toScreenX(n.getLon());
                double sy = toScreenY(n.getLat());
                NodeCluster nc = lastClusters.get(clusterKeyOf(sx, sy));
                if (nc != null && nc.count > 1) {
                    continue; // Cluster-Mitglieder werden nicht einzeln beschriftet
                }
            }
            double cx = toScreenX(n.getLon());
            double cy = toScreenY(n.getLat());
            double r = nodeDisplayRadius(n);
            g2.drawString(n.getName(), (float) (cx - fm.stringWidth(n.getName()) / 2.0), (float) (cy - r - 6));
        }
    }

    private void paintHoverPopup(Graphics2D g2) {
        if (!showHoverPopup || lastMousePoint == null) {
            return;
        }
        String text;
        if (hoverClusterKey != null) {
            NodeCluster nc = lastClusters.get(hoverClusterKey.longValue());
            if (nc == null) {
                return;
            }
            text = nc.count + " Knoten (Cluster)";
        } else if (hoverNode != null) {
            text = hoverNode.getName() + "  (" + fmt(hoverNode.getValue()) + ")";
        } else {
            return;
        }
        g2.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text) + 16;
        int th = fm.getHeight() + 10;
        int px = lastMousePoint.x + 14;
        int py = lastMousePoint.y - th - 10;
        if (px + tw > getWidth()) {
            px = getWidth() - tw - 4;
        }
        if (py < 0) {
            py = lastMousePoint.y + 18;
        }
        RoundRectangle2D box = new RoundRectangle2D.Double(px, py, tw, th, 10, 10);
        g2.setColor(FColors.withAlpha(backgroundDark, 235));
        g2.fill(box);
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(box);
        g2.setColor(labelColor);
        g2.drawString(text, px + 8, py + th - 7);
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
