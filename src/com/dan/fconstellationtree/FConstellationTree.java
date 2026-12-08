package com.dan.fconstellationtree;

import com.dan.ficons.FIcon;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Baum- und Graph-Darstellung als <b>Sternenkarte</b> im F-Stil.
 *
 * <p>Knoten sind pulsierende Lichtpunkte, Hierarchiekanten sind Energiebahnen,
 * auf denen Impulse nach außen laufen. Die Lage entsteht aus einer
 * Federsimulation: ein blattgewichtetes Radiallayout dient als <b>Ruhelage</b>
 * der Ankerfedern, dazu kommen Kantenfedern zum Elternstern und eine lokale
 * Abstoßung gegen Überlappung. Beim Aufklappen werden die Kinder mit einem
 * Impuls nach außen geworfen und pendeln sich ein; beim Zuklappen fallen sie in
 * den Elternstern zurück.</p>
 *
 * <p>Hinter allem liegt ein Sternenfeld, das beim Schwenken langsamer mitläuft
 * (Parallaxe). Gerendert wird in zwei additiven Durchgängen über einen
 * {@link FGlowBuffer}: erst der Hintergrund, dann &mdash; nach den Bahnen
 * &mdash; die Sterne und Impulse im Vordergrund.</p>
 *
 * <pre>{@code
 * FConstellationTree t = new FConstellationTree(DefaultFConstellationTreeModel.sample());
 * FConstellationTreeStyler.deepSpace().apply(t);
 * t.addConstellationTreeListener(new FConstellationTreeListener.Adapter() {
 *     public void starSelected(FConstellationTree src, FStarNode n) {
 *         System.out.println(n == null ? "—" : n.getLabel());
 *     }
 * });
 * }</pre>
 *
 * @author com.dan
 */
public class FConstellationTree extends JComponent {

    // ================================================================= Farben

    private Color spaceColor      = new Color(0x08, 0x0B, 0x14);
    private Color starCoreColor   = new Color(0xEA, 0xFB, 0xFF);
    private Color starInnerColor  = new Color(0x14, 0xD8, 0xCB);
    private Color starOuterColor  = new Color(0x8B, 0x00, 0x24);
    private Color edgeColor       = new Color(150, 225, 255, 90);
    private Color pulseColor      = new Color(0xEA, 0xFB, 0xFF);
    private Color linkColor       = new Color(0xE8, 0xA3, 0x1C, 110);
    private Color selectionColor  = new Color(0x00, 0xB5, 0xAD);
    private Color backgroundStarColor = new Color(190, 220, 255);
    private Color labelColor      = new Color(0xCF, 0xE9, 0xF2);
    private Color labelBackground = new Color(180, 220, 255, 35);
    private Color glassRim        = new Color(140, 200, 255, 160);
    private Color glassHighlight  = new Color(255, 255, 255, 110);
    private Color shadowColor     = new Color(0, 0, 0, 110);
    private Color badgeColor      = new Color(0xB3, 0x00, 0x1B);
    private Color badgeTextColor  = new Color(0xFF, 0xF2, 0xF5);

    // ============================================================= Geometrie

    private double ringGap        = 130.0;
    private double baseStarRadius = 9.0;
    private double depthFalloff   = 0.16;
    private double edgeBow        = 0.13;
    private double glowSpread     = 3.6;
    private double glowIntensity  = 0.62;
    private int    labelArc       = 12;
    private float  rimStrokeWidth = 1.4f;

    // =============================================================== Physik

    private double anchorStiffness = 0.020;
    private double linkStiffness   = 0.012;
    private double repulsion       = 900.0;
    private double repulsionRadius = 110.0;
    private double damping         = 0.860;
    private double spawnImpulse    = 7.0;
    private double fadeSpeed       = 0.070;
    private double spiralTwist     = 0.34;
    private int    repulsionMaxNodes = 400;

    // =============================================================== Kamera

    private double camX, camY, zoom = 1.0;
    private double camTargetX, camTargetY, zoomTarget = 1.0;
    private double cameraEase = 0.18;
    private double minZoom = 0.15;
    private double maxZoom = 4.0;

    // ============================================================ Sternenfeld

    private int    starfieldCount = 320;
    private double parallaxMin    = 0.15;
    private double parallaxMax    = 0.65;
    private double[] bgX, bgY, bgPar, bgMag, bgPhase;

    // ============================================================== Impulse

    private double pulseSpeed  = 0.0055;
    private int    pulsesPerEdge = 2;

    // ================================================================= Flags

    private boolean animated       = true;
    private boolean starfieldVisible = true;
    private boolean linksVisible   = true;
    private boolean edgesVisible   = true;
    private boolean pulsesVisible  = true;
    private boolean iconsVisible   = true;
    private boolean badgesVisible  = true;
    private boolean selectionPathVisible = true;

    private FStarLayout  starLayout  = FStarLayout.RADIAL;
    private FLabelPolicy labelPolicy = FLabelPolicy.HOVER_AND_ZOOM;
    private double labelZoomThreshold = 1.25;

    // ================================================================= Daten

    private FConstellationTreeModel model;
    private FStarNode selected;
    private FStarNode hovered;

    private final CopyOnWriteArrayList<FConstellationTreeListener> listeners =
            new CopyOnWriteArrayList<FConstellationTreeListener>();

    // ================================================================ Zustand

    private final Map<FStarNode, NodeState> states =
            new LinkedHashMap<FStarNode, NodeState>();
    private final List<NodeState> order = new ArrayList<NodeState>();

    private final FGlowBuffer glow = new FGlowBuffer();
    private final Random rnd = new Random(20260729L);

    private int frame;
    private boolean layoutDirty = true;
    private Point dragStart;

    private Timer timer;
    private final ModelBridge bridge = new ModelBridge();

    // ================================================================ Aufbau

    public FConstellationTree() {
        setOpaque(true);
        setFocusable(true);
        setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
        seedStarfield();
        installInput();
        setModel(DefaultFConstellationTreeModel.sample());
    }

    public FConstellationTree(FConstellationTreeModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                FStarNode n = nodeAt(e.getX(), e.getY());
                if (n != null) {
                    dragStart = null;
                    handleClick(n, e.getClickCount());
                } else {
                    dragStart = e.getPoint();
                    setSelectedStar(null);
                }
            }

            @Override public void mouseDragged(MouseEvent e) {
                if (dragStart == null) return;
                double dx = (e.getX() - dragStart.x) / Math.max(0.01, zoom);
                double dy = (e.getY() - dragStart.y) / Math.max(0.01, zoom);
                camTargetX -= dx;
                camTargetY -= dy;
                camX -= dx;
                camY -= dy;
                dragStart = e.getPoint();
                fireCameraChanged();
                ensureRunning();
                repaint();
            }

            @Override public void mouseReleased(MouseEvent e) {
                dragStart = null;
            }

            @Override public void mouseMoved(MouseEvent e) {
                FStarNode n = nodeAt(e.getX(), e.getY());
                if (n != hovered) {
                    hovered = n;
                    setCursor(Cursor.getPredefinedCursor(
                            n != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    ensureRunning();
                    repaint();
                }
            }

            @Override public void mouseExited(MouseEvent e) {
                if (hovered != null) { hovered = null; repaint(); }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                zoomAt(e.getX(), e.getY(), Math.pow(1.12, -e.getWheelRotation()));
            }
        });

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FConstellationTreeModel getModel() { return model; }

    public void setModel(FConstellationTreeModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        states.clear();
        order.clear();
        selected = null;
        hovered = null;
        layoutDirty = true;
        ensureRunning();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            layoutDirty = true;
            ensureRunning();
            repaint();
        }
    }

    // ============================================================== Auswahl

    public FStarNode getSelectedStar() { return selected; }

    public void setSelectedStar(FStarNode n) {
        if (n == selected) return;
        selected = n;
        fireStarSelected(n);
        ensureRunning();
        repaint();
    }

    private void handleClick(FStarNode n, int clicks) {
        if (!n.isEnabled()) return;
        setSelectedStar(n);
        if (clicks >= 2) {
            focusOn(n);
            return;
        }
        if (!n.isLeaf()) toggleExpanded(n);
    }

    /** Klappt einen Stern auf oder zu und stößt die Neuberechnung an. */
    public void toggleExpanded(FStarNode n) {
        if (n == null || n.isLeaf()) return;
        setExpanded(n, !n.isExpanded());
    }

    public void setExpanded(FStarNode n, boolean expand) {
        if (n == null || n.isLeaf() || n.isExpanded() == expand) return;
        n.setExpanded(expand);
        layoutDirty = true;
        if (expand) fireStarExpanded(n); else fireStarCollapsed(n);
        ensureRunning();
        repaint();
    }

    /** Klappt den gesamten Baum auf. */
    public void expandAll() {
        if (model == null || model.getRoot() == null) return;
        setExpandedRecursive(model.getRoot(), true);
        layoutDirty = true;
        ensureRunning();
        repaint();
    }

    /** Klappt alles bis auf die Wurzel zu. */
    public void collapseAll() {
        if (model == null || model.getRoot() == null) return;
        setExpandedRecursive(model.getRoot(), false);
        model.getRoot().setExpanded(true);
        layoutDirty = true;
        ensureRunning();
        repaint();
    }

    private void setExpandedRecursive(FStarNode n, boolean v) {
        if (!n.isLeaf()) n.setExpanded(v);
        for (int i = 0; i < n.getChildCount(); i++) {
            setExpandedRecursive(n.getChildren().get(i), v);
        }
    }

    // =============================================================== Kamera

    /** Fährt die Kamera weich auf einen Stern. */
    public void focusOn(FStarNode n) {
        NodeState s = states.get(n);
        if (s == null) return;
        camTargetX = s.x;
        camTargetY = s.y;
        ensureRunning();
    }

    /** Legt die Kamera so, dass die gesamte Karte sichtbar ist. */
    public void fitToView() {
        if (order.isEmpty() || getWidth() <= 0 || getHeight() <= 0) return;
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            if (s.dying) continue;
            if (s.x < minX) minX = s.x;
            if (s.y < minY) minY = s.y;
            if (s.x > maxX) maxX = s.x;
            if (s.y > maxY) maxY = s.y;
        }
        if (minX > maxX) return;
        double pad = 90;
        double w = Math.max(1, maxX - minX + pad * 2);
        double h = Math.max(1, maxY - minY + pad * 2);
        camTargetX = (minX + maxX) / 2.0;
        camTargetY = (minY + maxY) / 2.0;
        zoomTarget = clamp(Math.min(getWidth() / w, getHeight() / h), minZoom, maxZoom);
        ensureRunning();
    }

    /** Zoomt um {@code factor} und hält dabei den Punkt unter (mx,my) fest. */
    public void zoomAt(int mx, int my, double factor) {
        double old = zoomTarget;
        zoomTarget = clamp(zoomTarget * factor, minZoom, maxZoom);
        if (zoomTarget == old) return;
        // Weltpunkt unter dem Cursor vor und nach dem Zoom gleich halten
        double wx = (mx - getWidth() / 2.0) / zoom + camX;
        double wy = (my - getHeight() / 2.0) / zoom + camY;
        camTargetX = wx - (mx - getWidth() / 2.0) / zoomTarget;
        camTargetY = wy - (my - getHeight() / 2.0) / zoomTarget;
        fireCameraChanged();
        ensureRunning();
    }

    public double getZoom() { return zoom; }
    public void setZoom(double z) {
        zoomTarget = clamp(z, minZoom, maxZoom);
        ensureRunning();
    }

    public double getCameraX() { return camX; }
    public double getCameraY() { return camY; }

    public void setCamera(double x, double y) {
        camTargetX = x;
        camTargetY = y;
        ensureRunning();
    }

    private double sx(double wx) { return (wx - camX) * zoom + getWidth() / 2.0; }
    private double sy(double wy) { return (wy - camY) * zoom + getHeight() / 2.0; }

    // ============================================================== Layout

    /** Baut Zustände und Ruhelagen neu auf; bestehende Sterne behalten ihre Lage. */
    private void rebuildLayout() {
        layoutDirty = false;
        if (model == null || model.getRoot() == null) {
            for (NodeState s : states.values()) s.dying = true;
            return;
        }

        for (NodeState s : states.values()) s.dying = true;

        FStarNode root = model.getRoot();
        NodeState rs = ensureState(root, null);
        rs.dying = false;
        rs.depth = 0;
        rs.restX = 0;
        rs.restY = 0;

        assignWedges(root, 0, Math.PI * 2, 0);

        order.clear();
        order.addAll(states.values());
    }

    private void assignWedges(FStarNode n, double a0, double a1, int depth) {
        if (!n.isExpanded() || n.isLeaf()) return;

        List<FStarNode> kids = n.getChildren();
        int total = 0;
        int[] weights = new int[kids.size()];
        for (int i = 0; i < kids.size(); i++) {
            weights[i] = leafWeight(kids.get(i));
            total += weights[i];
        }
        if (total <= 0) return;

        NodeState ps = states.get(n);
        double a = a0;
        for (int i = 0; i < kids.size(); i++) {
            FStarNode k = kids.get(i);
            double span = (a1 - a0) * weights[i] / total;
            double mid = a + span / 2.0;
            double ang = mid + (starLayout == FStarLayout.SPIRAL
                    ? (depth + 1) * spiralTwist : 0.0);
            double r = (depth + 1) * ringGap;

            NodeState ks = ensureState(k, ps);
            ks.dying = false;
            ks.depth = depth + 1;
            ks.restX = Math.cos(ang) * r;
            ks.restY = Math.sin(ang) * r;

            assignWedges(k, a, a + span, depth + 1);
            a += span;
        }
    }

    /** Anzahl sichtbarer Blätter im Teilbaum, mindestens 1. */
    private int leafWeight(FStarNode n) {
        if (n.isLeaf() || !n.isExpanded()) return 1;
        int sum = 0;
        for (int i = 0; i < n.getChildCount(); i++) {
            sum += leafWeight(n.getChildren().get(i));
        }
        return Math.max(1, sum);
    }

    private NodeState ensureState(FStarNode n, NodeState parent) {
        NodeState s = states.get(n);
        if (s != null) {
            s.parent = parent;
            return s;
        }
        s = new NodeState(n);
        s.parent = parent;
        if (parent != null) {
            // am Elternstern geboren und nach außen geworfen
            double a = rnd.nextDouble() * Math.PI * 2;
            s.x = parent.x + Math.cos(a) * 4.0;
            s.y = parent.y + Math.sin(a) * 4.0;
            double ox = parent.x, oy = parent.y;
            double len = Math.sqrt(ox * ox + oy * oy);
            double dirX = len < 1e-6 ? Math.cos(a) : ox / len;
            double dirY = len < 1e-6 ? Math.sin(a) : oy / len;
            s.vx = dirX * spawnImpulse + (rnd.nextDouble() - 0.5) * 2.0;
            s.vy = dirY * spawnImpulse + (rnd.nextDouble() - 0.5) * 2.0;
            s.alpha = 0.0;
        } else {
            s.alpha = 1.0;
        }
        s.phase = rnd.nextDouble() * Math.PI * 2;
        states.put(n, s);
        return s;
    }

    // ============================================================== Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (animated) return true;      // Impulse und Funkeln laufen dauerhaft
        if (Math.abs(camTargetX - camX) > 0.3) return true;
        if (Math.abs(camTargetY - camY) > 0.3) return true;
        if (Math.abs(zoomTarget - zoom) > 0.002) return true;
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            if (Math.abs(s.vx) > 0.05 || Math.abs(s.vy) > 0.05) return true;
            if (s.dying || s.alpha < 0.99) return true;
        }
        return false;
    }

    private void tick() {
        frame++;
        if (layoutDirty) rebuildLayout();

        // --- Kamera ---
        camX += (camTargetX - camX) * cameraEase;
        camY += (camTargetY - camY) * cameraEase;
        zoom += (zoomTarget - zoom) * cameraEase;
        if (Math.abs(zoomTarget - zoom) < 0.0008) zoom = zoomTarget;

        // --- Kräfte ---
        int n = order.size();
        for (int i = 0; i < n; i++) {
            NodeState s = order.get(i);
            s.ax = 0;
            s.ay = 0;
        }

        for (int i = 0; i < n; i++) {
            NodeState s = order.get(i);

            if (s.dying) {
                // in den Elternstern zurückfallen
                if (s.parent != null) {
                    s.ax += (s.parent.x - s.x) * 0.16;
                    s.ay += (s.parent.y - s.y) * 0.16;
                }
            } else if (starLayout.hasAnchors()) {
                s.ax += (s.restX - s.x) * anchorStiffness;
                s.ay += (s.restY - s.y) * anchorStiffness;
            }

            NodeState p = s.parent;
            if (p != null && !s.dying) {
                double dx = p.x - s.x, dy = p.y - s.y;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d > 1e-4) {
                    double f = (d - ringGap) * linkStiffness;
                    s.ax += dx / d * f;
                    s.ay += dy / d * f;
                }
            }
        }

        // --- Abstoßung: O(n²), daher nur bis zu einer Obergrenze ---
        if (n <= repulsionMaxNodes && repulsion > 0) {
            double rr2 = repulsionRadius * repulsionRadius;
            for (int i = 0; i < n; i++) {
                NodeState a = order.get(i);
                if (a.dying) continue;
                for (int j = i + 1; j < n; j++) {
                    NodeState b = order.get(j);
                    if (b.dying) continue;
                    double dx = a.x - b.x, dy = a.y - b.y;
                    double d2 = dx * dx + dy * dy;
                    if (d2 > rr2 || d2 < 1e-4) continue;
                    double d = Math.sqrt(d2);
                    double f = repulsion / d2;
                    double fx = dx / d * f, fy = dy / d * f;
                    a.ax += fx; a.ay += fy;
                    b.ax -= fx; b.ay -= fy;
                }
            }
        }

        // --- Integration ---
        for (int i = n - 1; i >= 0; i--) {
            NodeState s = order.get(i);
            s.vx = (s.vx + s.ax) * damping;
            s.vy = (s.vy + s.ay) * damping;
            s.x += s.vx;
            s.y += s.vy;

            double at = s.dying ? 0.0 : 1.0;
            s.alpha += (at - s.alpha) * (s.dying ? fadeSpeed * 2.2 : fadeSpeed * 1.6);
            if (s.dying && s.alpha < 0.02) {
                states.remove(s.node);
                order.remove(i);
                continue;
            }
            if (!s.dying && Math.abs(1.0 - s.alpha) < 0.01) s.alpha = 1.0;

            s.hover += ((s.node == hovered ? 1.0 : 0.0) - s.hover) * 0.20;
            s.sel   += ((s.node == selected ? 1.0 : 0.0) - s.sel) * 0.18;
        }

        repaint();
        if (!needsAnimation()) timer.stop();
    }

    // =============================================================== Treffer

    /** Der Stern unter (mx,my) oder {@code null}. */
    public FStarNode nodeAt(int mx, int my) {
        FStarNode best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            if (s.dying || s.alpha < 0.35 || !s.node.isEnabled()) continue;
            double px = sx(s.x), py = sy(s.y);
            double r = screenRadius(s) + 6;
            double dx = mx - px, dy = my - py;
            double d2 = dx * dx + dy * dy;
            if (d2 <= r * r && d2 < bestD) { bestD = d2; best = s.node; }
        }
        return best;
    }

    private double screenRadius(NodeState s) {
        double w = baseStarRadius * (0.55 + 0.85 * s.node.getMagnitude())
                / (1.0 + s.depth * depthFalloff);
        return clamp(w * zoom * (1.0 + 0.25 * s.hover + 0.15 * s.sel), 1.5, 80.0);
    }

    // ============================================================ Sternenfeld

    private void seedStarfield() {
        int n = Math.max(0, starfieldCount);
        bgX = new double[n];
        bgY = new double[n];
        bgPar = new double[n];
        bgMag = new double[n];
        bgPhase = new double[n];
        for (int i = 0; i < n; i++) {
            bgX[i] = rnd.nextDouble();
            bgY[i] = rnd.nextDouble();
            bgPar[i] = parallaxMin + rnd.nextDouble() * (parallaxMax - parallaxMin);
            bgMag[i] = 0.15 + rnd.nextDouble() * 0.85;
            bgPhase[i] = rnd.nextDouble() * Math.PI * 2;
        }
    }

    // ================================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (layoutDirty) rebuildLayout();

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(spaceColor);
            g2.fillRect(0, 0, w, h);

            glow.resize(w, h);

            // Durchgang 1: Sternenfeld mit Parallaxe
            if (starfieldVisible) {
                glow.clear();
                paintStarfield();
                glow.drawTo(g2);
            }

            // Bahnen als Kurven — Striche gehören nicht in den Punkt-Puffer
            if (edgesVisible) paintEdges(g2);
            if (linksVisible) paintLinks(g2);
            if (selectionPathVisible) paintSelectionPath(g2);

            // Durchgang 2: Sterne und Impulse im Vordergrund
            glow.clear();
            paintStarGlow();
            if (pulsesVisible) paintPulseGlow();
            glow.drawTo(g2);

            paintStarDecoration(g2);
            paintLabels(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintStarfield() {
        int w = glow.getWidth(), h = glow.getHeight();
        int cr = backgroundStarColor.getRed();
        int cg = backgroundStarColor.getGreen();
        int cb = backgroundStarColor.getBlue();

        for (int i = 0; i < bgX.length; i++) {
            double par = bgPar[i];
            // Wrapping in Bildschirmkoordinaten: das Feld ist dadurch unendlich
            double px = mod(bgX[i] * w - camX * zoom * par, w);
            double py = mod(bgY[i] * h - camY * zoom * par, h);

            double twinkle = 0.72 + 0.28 * Math.sin(frame * 0.035 + bgPhase[i]);
            double m = bgMag[i] * twinkle;
            double r = 0.7 + 1.9 * m * par;
            glow.addDisc(px, py, r * 2.6, cr, cg, cb, 0.10 * m);
            glow.addDisc(px, py, r, cr, cg, cb, 0.55 * m);
        }
    }

    private void paintStarGlow() {
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            if (s.alpha < 0.02) continue;

            double px = sx(s.x), py = sy(s.y);
            double r = screenRadius(s);
            if (px < -120 || py < -120 || px > getWidth() + 120 || py > getHeight() + 120) {
                continue;
            }

            double pulse = 0.86 + 0.14 * Math.sin(frame * 0.05 + s.phase);
            double a = s.alpha * pulse;

            Color inner = starColor(s);
            Color core = starCoreColor;

            glow.addDisc(px, py, r * glowSpread, inner.getRed(), inner.getGreen(),
                    inner.getBlue(), glowIntensity * a * 0.16);
            glow.addDisc(px, py, r * 1.6, inner.getRed(), inner.getGreen(),
                    inner.getBlue(), glowIntensity * a * 0.55);
            glow.addDisc(px, py, r * 0.55, core.getRed(), core.getGreen(),
                    core.getBlue(), Math.min(1.0, glowIntensity * a * 1.5));
        }
    }

    private void paintPulseGlow() {
        int cr = pulseColor.getRed(), cg = pulseColor.getGreen(), cb = pulseColor.getBlue();
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            NodeState p = s.parent;
            if (p == null || s.alpha < 0.15) continue;

            for (int k = 0; k < pulsesPerEdge; k++) {
                double t = mod(frame * pulseSpeed + k / (double) pulsesPerEdge
                        + s.phase * 0.15, 1.0);
                double[] pt = edgePoint(p, s, t);
                double fade = Math.sin(t * Math.PI);          // an den Enden aus
                double r = 2.0 + 1.6 * zoom * (0.4 + 0.6 * s.node.getMagnitude());
                glow.addDisc(pt[0], pt[1], r * 3.0, cr, cg, cb,
                        0.10 * fade * s.alpha);
                glow.addDisc(pt[0], pt[1], r, cr, cg, cb, 0.65 * fade * s.alpha);
            }
        }
    }

    /** Punkt auf der gebogenen Kante bei Parameter {@code t} (Bildschirmkoordinaten). */
    private double[] edgePoint(NodeState from, NodeState to, double t) {
        double x0 = sx(from.x), y0 = sy(from.y);
        double x1 = sx(to.x), y1 = sy(to.y);
        double dx = x1 - x0, dy = y1 - y0;
        double cxp = (x0 + x1) / 2.0 - dy * edgeBow;
        double cyp = (y0 + y1) / 2.0 + dx * edgeBow;
        double mt = 1 - t;
        return new double[]{
                mt * mt * x0 + 2 * mt * t * cxp + t * t * x1,
                mt * mt * y0 + 2 * mt * t * cyp + t * t * y1
        };
    }

    private Shape edgeCurve(NodeState from, NodeState to) {
        double x0 = sx(from.x), y0 = sy(from.y);
        double x1 = sx(to.x), y1 = sy(to.y);
        double dx = x1 - x0, dy = y1 - y0;
        return new QuadCurve2D.Double(x0, y0,
                (x0 + x1) / 2.0 - dy * edgeBow, (y0 + y1) / 2.0 + dx * edgeBow,
                x1, y1);
    }

    private void paintEdges(Graphics2D g2) {
        Stroke os = g2.getStroke();
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            NodeState p = s.parent;
            if (p == null || s.alpha < 0.02) continue;

            float a = (float) clamp(s.alpha * (0.55 + 0.45 * Math.max(s.hover, s.sel)), 0, 1);
            float wdt = (float) clamp((0.9 + 1.4 * s.node.getMagnitude()) * zoom * 0.8, 0.5, 5.0);

            g2.setStroke(new BasicStroke(wdt * 2.6f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(edgeColor, a * 0.18f));
            g2.draw(edgeCurve(p, s));

            g2.setStroke(new BasicStroke(wdt, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(edgeColor, a));
            g2.draw(edgeCurve(p, s));
        }
        g2.setStroke(os);
    }

    private void paintLinks(Graphics2D g2) {
        if (model == null) return;
        Stroke os = g2.getStroke();
        float[] dash = {5f, 7f};
        for (int i = 0; i < model.getLinks().size(); i++) {
            FStarLink l = model.getLinks().get(i);
            if (!l.isValid()) continue;
            NodeState a = states.get(l.getFrom());
            NodeState b = states.get(l.getTo());
            if (a == null || b == null || a.dying || b.dying) continue;

            float alpha = (float) clamp(Math.min(a.alpha, b.alpha) * (0.35 + 0.65 * l.getStrength()), 0, 1);
            Color c = l.getColor() != null ? l.getColor() : linkColor;

            g2.setStroke(new BasicStroke((float) clamp(0.8 + l.getStrength() * 1.6, 0.5, 3.0),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash,
                    (float) Math.abs(frame * 0.6)));
            g2.setColor(FColors.withAlpha(c, alpha));
            g2.draw(edgeCurve(a, b));
        }
        g2.setStroke(os);
    }

    private void paintSelectionPath(Graphics2D g2) {
        if (selected == null) return;
        Stroke os = g2.getStroke();
        NodeState s = states.get(selected);
        while (s != null && s.parent != null) {
            g2.setStroke(new BasicStroke((float) clamp(3.4 * zoom, 1.2, 8.0),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(selectionColor, 0.22f));
            g2.draw(edgeCurve(s.parent, s));

            g2.setStroke(new BasicStroke((float) clamp(1.5 * zoom, 0.8, 3.5),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(selectionColor, 0.85f));
            g2.draw(edgeCurve(s.parent, s));
            s = s.parent;
        }
        g2.setStroke(os);
    }

    private void paintStarDecoration(Graphics2D g2) {
        Stroke os = g2.getStroke();
        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            if (s.alpha < 0.15) continue;
            double px = sx(s.x), py = sy(s.y);
            double r = screenRadius(s);
            if (px < -80 || py < -80 || px > getWidth() + 80 || py > getHeight() + 80) {
                continue;
            }

            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) clamp(s.alpha, 0, 1)));

            // Auswahlring
            if (s.sel > 0.02) {
                double rr = r + 6 + 3 * Math.sin(frame * 0.08);
                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(FColors.withAlpha(selectionColor, (float) (s.sel * 0.9)));
                g2.draw(new Ellipse2D.Double(px - rr, py - rr, rr * 2, rr * 2));
            }

            // Ring für zugeklappte Sterne mit Kindern: "hier steckt noch was"
            if (!s.node.isLeaf() && !s.node.isExpanded()) {
                double rr = r + 4.5;
                g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND, 10f, new float[]{3f, 4f},
                        (float) Math.abs(frame * 0.35 + i * 3)));
                g2.setColor(FColors.withAlpha(glassRim, 0.8f));
                g2.draw(new Ellipse2D.Double(px - rr, py - rr, rr * 2, rr * 2));
            }

            // Symbol nur, wenn genug Platz ist
            FIcon icon = s.node.getIcon();
            if (iconsVisible && icon != null && r >= 9.0) {
                int dim = (int) Math.round(r * 1.15);
                paintGlyph(g2, icon, px, py, dim, (float) clamp(s.alpha * 0.85, 0, 1));
            }

            if (badgesVisible && s.node.getBadgeCount() > 0 && r >= 6.0) {
                paintBadge(g2, px + r * 0.85, py - r * 0.85, s.node.getBadgeCount());
            }

            g2.setComposite(oc);
        }
        g2.setStroke(os);
    }

    private void paintBadge(Graphics2D g2, double x, double y, int count) {
        String txt = count > 99 ? "99+" : Integer.toString(count);
        Font f = getFont().deriveFont(Font.BOLD, 10f);
        FontMetrics fm = g2.getFontMetrics(f);
        double h = fm.getHeight() * 0.82;
        double w = Math.max(fm.stringWidth(txt) + 8, h);

        Shape pill = new RoundRectangle2D.Double(x - w / 2, y - h / 2, w, h, h, h);
        g2.setColor(FColors.withAlpha(shadowColor, 0.6f));
        g2.fill(new RoundRectangle2D.Double(x - w / 2, y - h / 2 + 1.2, w, h, h, h));
        g2.setColor(badgeColor);
        g2.fill(pill);
        g2.setColor(FColors.withAlpha(glassHighlight, 0.5f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(pill);
        g2.setFont(f);
        g2.setColor(badgeTextColor);
        g2.drawString(txt, (float) (x - fm.stringWidth(txt) / 2.0),
                (float) (y + fm.getAscent() * 0.34));
    }

    private void paintLabels(Graphics2D g2) {
        if (labelPolicy == FLabelPolicy.NEVER) return;
        boolean allByZoom = labelPolicy == FLabelPolicy.ALWAYS
                || (labelPolicy == FLabelPolicy.HOVER_AND_ZOOM && zoom >= labelZoomThreshold);

        FontMetrics fm = g2.getFontMetrics(getFont());
        g2.setFont(getFont());

        for (int i = 0; i < order.size(); i++) {
            NodeState s = order.get(i);
            if (s.alpha < 0.25) continue;

            boolean focused = s.node == hovered || s.node == selected;
            if (!allByZoom && !focused) continue;

            String txt = focused ? s.node.getTooltip() : s.node.getLabel();
            if (txt == null || txt.length() == 0) continue;

            double px = sx(s.x), py = sy(s.y);
            double r = screenRadius(s);
            if (px < -160 || py < -80 || px > getWidth() + 160 || py > getHeight() + 80) {
                continue;
            }

            double pad = 7;
            double bw = fm.stringWidth(txt) + pad * 2;
            double bh = fm.getHeight() * 0.92;
            double bx = px - bw / 2;
            double by = py + r + 7;

            bx = clamp(bx, 2, Math.max(2, getWidth() - bw - 2));
            by = clamp(by, 2, Math.max(2, getHeight() - bh - 2));

            float a = (float) clamp(s.alpha * (focused ? 1.0 : 0.72), 0, 1);
            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));

            if (focused) {
                Shape pill = new RoundRectangle2D.Double(bx, by, bw, bh, labelArc, labelArc);
                g2.setColor(FColors.withAlpha(shadowColor, 0.8f));
                g2.fill(new RoundRectangle2D.Double(bx, by + 2, bw, bh, labelArc, labelArc));
                g2.setColor(labelBackground);
                g2.fill(pill);
                g2.setStroke(new BasicStroke(rimStrokeWidth));
                g2.setColor(glassRim);
                g2.draw(pill);
            }

            g2.setColor(focused ? labelColor : FColors.withAlpha(labelColor, 0.80f));
            g2.drawString(txt, (float) (bx + pad),
                    (float) (by + bh / 2 + fm.getAscent() * 0.36));
            g2.setComposite(oc);
        }
    }

    private void paintGlyph(Graphics2D g2, FIcon icon, double cx, double cy,
                            int dim, float alpha) {
        if (icon == null || dim < 4) return;
        Graphics2D gi = (Graphics2D) g2.create();
        try {
            gi.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            gi.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    clampF(alpha, 0f, 1f)));
            gi.translate(cx - dim / 2.0, cy - dim / 2.0);
            icon.paintGlyph(gi, dim);
        } finally {
            gi.dispose();
        }
    }

    /** Sternfarbe: Eigenfarbe, sonst nach Tiefe von innen nach außen gemischt. */
    private Color starColor(NodeState s) {
        if (s.node.getTint() != null) return s.node.getTint();
        double t = clamp(s.depth / 4.0, 0, 1);
        return FColors.blend(starInnerColor, starOuterColor, (float) t);
    }

    private static double mod(double v, double m) {
        if (m <= 0) return 0;
        double r = v % m;
        return r < 0 ? r + m : r;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float clampF(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // =============================================================== Maße

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        return new Dimension(640, 480);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(160, 120);
    }

    // ================================================================ Listener

    public void addConstellationTreeListener(FConstellationTreeListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeConstellationTreeListener(FConstellationTreeListener l) {
        listeners.remove(l);
    }

    private void fireStarSelected(FStarNode n) {
        for (FConstellationTreeListener l : listeners) l.starSelected(this, n);
    }

    private void fireStarExpanded(FStarNode n) {
        for (FConstellationTreeListener l : listeners) l.starExpanded(this, n);
    }

    private void fireStarCollapsed(FStarNode n) {
        for (FConstellationTreeListener l : listeners) l.starCollapsed(this, n);
    }

    private void fireCameraChanged() {
        for (FConstellationTreeListener l : listeners) l.cameraChanged(this, camX, camY, zoom);
    }

    // ============================================================== Properties

    public FStarLayout getStarLayout() { return starLayout; }
    public void setStarLayout(FStarLayout l) {
        if (l == null) return;
        this.starLayout = l;
        layoutDirty = true;
        ensureRunning();
        repaint();
    }

    public FLabelPolicy getLabelPolicy() { return labelPolicy; }
    public void setLabelPolicy(FLabelPolicy p) {
        if (p != null) { this.labelPolicy = p; repaint(); }
    }

    public double getLabelZoomThreshold() { return labelZoomThreshold; }
    public void setLabelZoomThreshold(double v) {
        this.labelZoomThreshold = clamp(v, 0.05, 10.0);
        repaint();
    }

    public Color getSpaceColor() { return spaceColor; }
    public void setSpaceColor(Color c) { this.spaceColor = c; repaint(); }

    public Color getStarCoreColor() { return starCoreColor; }
    public void setStarCoreColor(Color c) { this.starCoreColor = c; repaint(); }

    public Color getStarInnerColor() { return starInnerColor; }
    public void setStarInnerColor(Color c) { this.starInnerColor = c; repaint(); }

    public Color getStarOuterColor() { return starOuterColor; }
    public void setStarOuterColor(Color c) { this.starOuterColor = c; repaint(); }

    public Color getEdgeColor() { return edgeColor; }
    public void setEdgeColor(Color c) { this.edgeColor = c; repaint(); }

    public Color getPulseColor() { return pulseColor; }
    public void setPulseColor(Color c) { this.pulseColor = c; repaint(); }

    public Color getLinkColor() { return linkColor; }
    public void setLinkColor(Color c) { this.linkColor = c; repaint(); }

    public Color getSelectionColor() { return selectionColor; }
    public void setSelectionColor(Color c) { this.selectionColor = c; repaint(); }

    public Color getBackgroundStarColor() { return backgroundStarColor; }
    public void setBackgroundStarColor(Color c) { this.backgroundStarColor = c; repaint(); }

    public Color getLabelColor() { return labelColor; }
    public void setLabelColor(Color c) { this.labelColor = c; repaint(); }

    public Color getLabelBackground() { return labelBackground; }
    public void setLabelBackground(Color c) { this.labelBackground = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getBadgeColor() { return badgeColor; }
    public void setBadgeColor(Color c) { this.badgeColor = c; repaint(); }

    public Color getBadgeTextColor() { return badgeTextColor; }
    public void setBadgeTextColor(Color c) { this.badgeTextColor = c; repaint(); }

    /** Abstand zweier Ebenen in Weltkoordinaten. */
    public double getRingGap() { return ringGap; }
    public void setRingGap(double v) {
        this.ringGap = clamp(v, 20, 800);
        layoutDirty = true;
        ensureRunning();
    }

    public double getBaseStarRadius() { return baseStarRadius; }
    public void setBaseStarRadius(double v) { this.baseStarRadius = clamp(v, 1, 60); repaint(); }

    /** Wie stark Sterne mit zunehmender Tiefe schrumpfen. */
    public double getDepthFalloff() { return depthFalloff; }
    public void setDepthFalloff(double v) { this.depthFalloff = clamp(v, 0, 1); repaint(); }

    public double getEdgeBow() { return edgeBow; }
    public void setEdgeBow(double v) { this.edgeBow = clamp(v, -0.6, 0.6); repaint(); }

    public double getGlowSpread() { return glowSpread; }
    public void setGlowSpread(double v) { this.glowSpread = clamp(v, 1.0, 10.0); repaint(); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) { this.glowIntensity = clamp(v, 0.0, 1.0); repaint(); }

    public int getLabelArc() { return labelArc; }
    public void setLabelArc(int v) { this.labelArc = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = v; repaint(); }

    public double getAnchorStiffness() { return anchorStiffness; }
    public void setAnchorStiffness(double v) { this.anchorStiffness = clamp(v, 0.0, 0.5); }

    public double getLinkStiffness() { return linkStiffness; }
    public void setLinkStiffness(double v) { this.linkStiffness = clamp(v, 0.0, 0.5); }

    public double getRepulsion() { return repulsion; }
    public void setRepulsion(double v) { this.repulsion = clamp(v, 0.0, 20000.0); }

    public double getRepulsionRadius() { return repulsionRadius; }
    public void setRepulsionRadius(double v) { this.repulsionRadius = clamp(v, 0.0, 1000.0); }

    public double getDamping() { return damping; }
    public void setDamping(double v) { this.damping = clamp(v, 0.30, 0.995); }

    public double getSpawnImpulse() { return spawnImpulse; }
    public void setSpawnImpulse(double v) { this.spawnImpulse = clamp(v, 0.0, 60.0); }

    public double getFadeSpeed() { return fadeSpeed; }
    public void setFadeSpeed(double v) { this.fadeSpeed = clamp(v, 0.005, 1.0); }

    public double getSpiralTwist() { return spiralTwist; }
    public void setSpiralTwist(double v) {
        this.spiralTwist = clamp(v, -2.0, 2.0);
        layoutDirty = true;
        ensureRunning();
    }

    /**
     * Obergrenze, bis zu der die Abstoßung berechnet wird. Sie ist quadratisch
     * in der Knotenzahl und wird darüber abgeschaltet, damit große Karten nicht
     * einbrechen.
     */
    public int getRepulsionMaxNodes() { return repulsionMaxNodes; }
    public void setRepulsionMaxNodes(int v) { this.repulsionMaxNodes = Math.max(0, v); }

    public double getCameraEase() { return cameraEase; }
    public void setCameraEase(double v) { this.cameraEase = clamp(v, 0.01, 1.0); }

    public double getMinZoom() { return minZoom; }
    public void setMinZoom(double v) { this.minZoom = clamp(v, 0.01, 1.0); }

    public double getMaxZoom() { return maxZoom; }
    public void setMaxZoom(double v) { this.maxZoom = clamp(v, 1.0, 40.0); }

    public int getStarfieldCount() { return starfieldCount; }
    public void setStarfieldCount(int v) {
        int n = Math.max(0, Math.min(5000, v));
        if (n == starfieldCount) return;
        this.starfieldCount = n;
        seedStarfield();
        repaint();
    }

    public double getParallaxMin() { return parallaxMin; }
    public void setParallaxMin(double v) { this.parallaxMin = clamp(v, 0, 1); seedStarfield(); repaint(); }

    public double getParallaxMax() { return parallaxMax; }
    public void setParallaxMax(double v) { this.parallaxMax = clamp(v, 0, 1); seedStarfield(); repaint(); }

    public double getPulseSpeed() { return pulseSpeed; }
    public void setPulseSpeed(double v) { this.pulseSpeed = clamp(v, 0.0, 0.1); }

    public int getPulsesPerEdge() { return pulsesPerEdge; }
    public void setPulsesPerEdge(int v) { this.pulsesPerEdge = Math.max(0, Math.min(8, v)); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (b) ensureRunning();
        repaint();
    }

    public boolean isStarfieldVisible() { return starfieldVisible; }
    public void setStarfieldVisible(boolean b) { this.starfieldVisible = b; repaint(); }

    public boolean isLinksVisible() { return linksVisible; }
    public void setLinksVisible(boolean b) { this.linksVisible = b; repaint(); }

    public boolean isEdgesVisible() { return edgesVisible; }
    public void setEdgesVisible(boolean b) { this.edgesVisible = b; repaint(); }

    public boolean isPulsesVisible() { return pulsesVisible; }
    public void setPulsesVisible(boolean b) { this.pulsesVisible = b; repaint(); }

    public boolean isIconsVisible() { return iconsVisible; }
    public void setIconsVisible(boolean b) { this.iconsVisible = b; repaint(); }

    public boolean isBadgesVisible() { return badgesVisible; }
    public void setBadgesVisible(boolean b) { this.badgesVisible = b; repaint(); }

    public boolean isSelectionPathVisible() { return selectionPathVisible; }
    public void setSelectionPathVisible(boolean b) { this.selectionPathVisible = b; repaint(); }

    // ============================================================ innere Typen

    /** Laufzeit-Zustand eines Sterns (nicht Teil der öffentlichen API). */
    private static class NodeState {
        final FStarNode node;
        NodeState parent;

        double x, y, vx, vy, ax, ay;
        double restX, restY;
        int depth;

        double alpha, hover, sel, phase;
        boolean dying;

        NodeState(FStarNode node) {
            this.node = node;
        }
    }
}
