package com.dan.forbitmenu;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Radiales Orbit-Menü im F-Stil (ReagenzglasBar / Laboratory Dark).
 *
 * <p>Ein Klick auf den Glas-Kern lässt die Satelliten auf Kreisbahnen nach außen
 * schwärmen: jeder Satellit läuft über eine eigene <b>Federsimulation</b> mit
 * Überschwingen, gestaffeltem Start und einem Winkel-Vorlauf, der die Bewegung
 * spiralförmig macht. Im offenen Zustand rotiert die Bahn träge weiter; beim
 * Schließen fallen die Satelliten mit nachziehendem Leuchtschweif in den Kern
 * zurück.</p>
 *
 * <p>Items mit Kindern öffnen beim Anklicken die nächste Ebene (Drill-Down);
 * ein Klick auf den Kern führt eine Ebene zurück bzw. schließt das Menü.</p>
 *
 * <pre>{@code
 * DefaultFOrbitMenuModel m = new DefaultFOrbitMenuModel();
 * m.add("Suchen", FIconType.SEARCH);
 * FOrbitItem geo = m.add("Geo", FIconType.GEO);
 * geo.child("Standort", FIconType.LOCATION);
 *
 * FOrbitMenu menu = new FOrbitMenu();
 * menu.setModel(m);
 * FOrbitMenuStyler.playful().apply(menu);
 * menu.addOrbitMenuListener(new FOrbitMenuListener.Adapter() {
 *     public void itemSelected(FOrbitMenu src, FOrbitItem it) {
 *         System.out.println(it.getLabel());
 *     }
 * });
 * }</pre>
 *
 * @author com.dan
 */
public class FOrbitMenu extends JComponent {

    // ================================================================= Farben

    private Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD);
    private Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    private Color coreColorTop      = new Color(0x14, 0xD8, 0xCB);
    private Color coreColorBottom   = new Color(0x5E, 0x00, 0x1B);
    private Color glassRim          = new Color(140, 200, 255, 160);
    private Color glassBody         = new Color(180, 220, 255, 35);
    private Color glassHighlight    = new Color(255, 255, 255, 110);
    private Color shadowColor       = new Color(0, 0, 0, 90);
    private Color glowColor         = new Color(0x00, 0xB5, 0xAD, 120);
    private Color rippleColor       = new Color(200, 240, 255, 200);
    private Color connectorColor    = new Color(150, 225, 255, 90);
    private Color orbitRingColor    = new Color(140, 200, 255, 45);
    private Color textColor         = new Color(0xCF, 0xE9, 0xF2);
    private Color badgeColor        = new Color(0xB3, 0x00, 0x1B);
    private Color badgeTextColor    = new Color(0xFF, 0xF2, 0xF5);
    private Color veilColor         = new Color(0x08, 0x0C, 0x14, 150);

    // ============================================================= Geometrie

    private int   coreRadius       = 30;
    private int   satelliteRadius  = 23;
    private int   orbitRadius      = 108;
    private int   innerOrbitRadius = 68;
    private float rimStrokeWidth   = 1.6f;
    private int   labelArc         = 14;
    private int   labelGap         = 10;

    // ============================================================= Animation

    private double springStiffness = 0.115;
    private double springDamping   = 0.255;
    private int    staggerFrames   = 3;
    private double swirlAngle      = 1.15;
    private double orbitSpeed      = 0.0032;
    private double hoverEaseIn     = 0.20;
    private double hoverEaseOut    = 0.14;
    private int    trailLength     = 14;
    private int    particleCount   = 26;

    // ================================================================= Flags

    private boolean animated          = true;
    private boolean trailsVisible     = true;
    private boolean particlesVisible  = true;
    private boolean orbitRingVisible  = true;
    private boolean connectorsVisible = true;
    private boolean labelsVisible     = true;
    private boolean veilVisible       = false;
    private boolean closeOnSelect     = true;

    private FOrbitLayout layout = FOrbitLayout.RING;

    // ================================================================= Daten

    private FOrbitMenuModel model;
    private FOrbitItem currentParent;                       // null = Wurzelebene
    private final List<FOrbitItem> path = new ArrayList<FOrbitItem>();
    private FOrbitItem selectedItem;

    private final CopyOnWriteArrayList<FOrbitMenuListener> listeners =
            new CopyOnWriteArrayList<FOrbitMenuListener>();

    // ================================================================ Zustand

    private FOrbitState state = FOrbitState.COLLAPSED;
    private final List<Sat> sats = new ArrayList<Sat>();
    private final List<Particle> particles = new ArrayList<Particle>();
    private final List<Ripple> ripples = new ArrayList<Ripple>();

    private double orbitAngle;          // globale Bahnrotation
    private double corePulse;           // Atmen des Kerns (Phase)
    private double coreHover;           // 0..1
    private double corePress;           // 0..1
    private double coreSpin;            // Rotation des Runenrings
    private double openness;            // 0..1, weiches Maß für Schleier/Ring

    private Sat hoverSat;
    private Sat pressSat;

    private FOrbitItem pendingParent;   // Ziel des laufenden Ebenenwechsels
    private boolean pendingIsBack;

    private Point centerPoint;          // null = Komponentenmitte
    private Timer timer;

    private final Random rnd = new Random(20260729L);
    private final ModelBridge bridge = new ModelBridge();

    // ================================================================ Aufbau

    public FOrbitMenu() {
        setOpaque(false);
        setFocusable(true);
        setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
        setModel(DefaultFOrbitMenuModel.sample());
        installInput();
    }

    public FOrbitMenu(FOrbitMenuModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e)  { updateHover(-9999, -9999); }

            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                pressSat = satAt(e.getX(), e.getY());
                if (pressSat == null && overCore(e.getX(), e.getY())) {
                    corePress = 1.0;
                }
                ensureRunning();
                repaint();
            }

            @Override public void mouseReleased(MouseEvent e) {
                Sat s = satAt(e.getX(), e.getY());
                boolean core = overCore(e.getX(), e.getY());
                if (pressSat != null && pressSat == s) {
                    activate(s);
                } else if (core && pressSat == null) {
                    coreClicked();
                }
                pressSat = null;
                ensureRunning();
                repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_ESCAPE:
                        if (state.isActive()) close();
                        break;
                    case KeyEvent.VK_SPACE:
                    case KeyEvent.VK_ENTER:
                        if (hoverSat != null) activate(hoverSat); else coreClicked();
                        break;
                    case KeyEvent.VK_RIGHT:
                    case KeyEvent.VK_DOWN:
                        cycleHover(1);
                        break;
                    case KeyEvent.VK_LEFT:
                    case KeyEvent.VK_UP:
                        cycleHover(-1);
                        break;
                    default:
                        break;
                }
            }
        });

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (state.isActive() || needsAnimation()) ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FOrbitMenuModel getModel() { return model; }

    public void setModel(FOrbitMenuModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        path.clear();
        currentParent = null;
        rebuildSatellites();
        revalidate();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            rebuildSatellites();
            revalidate();
            repaint();
        }
    }

    /** Baut die Satelliten der aktuellen Ebene neu auf (Zustand bleibt erhalten). */
    private void rebuildSatellites() {
        double keep = state == FOrbitState.COLLAPSED ? 0.0 : 1.0;
        hoverSat = null;      // alte Referenzen zeigen sonst auf entfernte Satelliten
        pressSat = null;
        sats.clear();
        if (model == null) return;
        List<FOrbitItem> items = model.getChildren(currentParent);
        int n = items.size();
        for (int i = 0; i < n; i++) {
            Sat s = new Sat(items.get(i));
            s.target = keep;
            s.pos = keep;
            sats.add(s);
        }
        layoutSatellites();
    }

    /** Verteilt Winkel und Bahnradien gemäß {@link #layout}. */
    private void layoutSatellites() {
        int n = sats.size();
        if (n == 0) return;

        double start = layout.startAngle();
        double sweep = layout.sweepAngle();
        boolean closed = layout.isClosed();
        int inner = 0;
        if (layout == FOrbitLayout.DOUBLE_RING) {
            inner = n > 4 ? (n + 1) / 2 : 0;
        }

        for (int i = 0; i < n; i++) {
            Sat s = sats.get(i);
            double t;
            if (layout == FOrbitLayout.DOUBLE_RING && inner > 0) {
                boolean isInner = i < inner;
                int cnt = isInner ? inner : n - inner;
                int idx = isInner ? i : i - inner;
                t = cnt == 0 ? 0 : (double) idx / cnt;
                s.baseAngle = start + t * Math.PI * 2.0 + (isInner ? Math.PI / Math.max(1, cnt) : 0.0);
                s.orbitFactor = isInner ? 0.0 : 1.0;
            } else if (layout == FOrbitLayout.SPIRAL) {
                t = n == 1 ? 0 : (double) i / n;
                s.baseAngle = start + t * Math.PI * 2.4;
                s.orbitFactor = 0.35 + 0.65 * t;
            } else {
                int div = closed ? n : Math.max(1, n - 1);
                t = (double) i / div;
                s.baseAngle = start + t * sweep;
                s.orbitFactor = 1.0;
            }
        }
    }

    private double orbitRadiusOf(Sat s) {
        if (layout == FOrbitLayout.DOUBLE_RING) {
            return s.orbitFactor <= 0.0 ? innerOrbitRadius : orbitRadius;
        }
        if (layout == FOrbitLayout.SPIRAL) {
            return innerOrbitRadius + (orbitRadius - innerOrbitRadius) * s.orbitFactor;
        }
        return orbitRadius;
    }

    // ============================================================= Steuerung

    /** Öffnet das Menü (Satelliten schwärmen aus). */
    public void open() {
        if (state == FOrbitState.EXPANDING || state == FOrbitState.OPEN) return;
        state = FOrbitState.EXPANDING;
        int n = sats.size();
        for (int i = 0; i < n; i++) {
            Sat s = sats.get(i);
            s.target = 1.0;
            s.delay = i * staggerFrames;
            s.clearTrail();
        }
        spawnBurst();
        addRipple(centerX(), centerY(), coreRadius * 0.9, orbitRadius * 1.15, rippleColor);
        fireMenuOpened();
        ensureRunning();
        repaint();
    }

    /** Schließt das Menü (Satelliten fallen in den Kern zurück). */
    public void close() {
        if (state == FOrbitState.COLLAPSED || state == FOrbitState.COLLAPSING) return;
        state = FOrbitState.COLLAPSING;
        int n = sats.size();
        for (int i = 0; i < n; i++) {
            Sat s = sats.get(n - 1 - i);
            s.target = 0.0;
            s.delay = i * Math.max(1, staggerFrames - 1);
        }
        hoverSat = null;
        fireMenuClosed();
        ensureRunning();
        repaint();
    }

    /** Öffnet bzw. schließt das Menü. */
    public void toggle() {
        if (state.isActive()) close(); else open();
    }

    public boolean isOpen() {
        return state == FOrbitState.OPEN || state == FOrbitState.EXPANDING;
    }

    /** Springt zur Wurzelebene zurück (ohne zu schließen). */
    public void goToRoot() {
        if (currentParent == null) return;
        path.clear();
        startDrill(null, true);
    }

    /** Eine Ebene zurück. */
    public void goBack() {
        if (currentParent == null) return;
        FOrbitItem target = null;
        if (!path.isEmpty()) {
            path.remove(path.size() - 1);
            target = path.isEmpty() ? null : path.get(path.size() - 1);
        }
        startDrill(target, true);
    }

    /** Tiefe der aktuell gezeigten Ebene (0 = Wurzel). */
    public int getDepth() { return path.size(); }

    /** Das Item, dessen Kinder gerade gezeigt werden, oder {@code null}. */
    public FOrbitItem getCurrentParent() { return currentParent; }

    /** Zuletzt ausgewähltes Blatt-Item. */
    public FOrbitItem getSelectedItem() { return selectedItem; }

    private void coreClicked() {
        corePress = 1.0;
        if (!state.isActive()) {
            open();
        } else if (currentParent != null) {
            goBack();
        } else {
            close();
        }
    }

    private void activate(Sat s) {
        if (s == null || !s.item.isEnabled()) return;
        s.flash = 1.0;
        addRipple(s.cx, s.cy, satelliteRadius * 0.6, satelliteRadius * 4.2,
                  tintOf(s.item, liquidColorTop));
        spawnSparks(s.cx, s.cy, tintOf(s.item, liquidColorTop));

        if (!s.item.isLeaf()) {
            path.add(s.item);
            startDrill(s.item, false);
            return;
        }
        selectedItem = s.item;
        fireItemSelected(s.item);
        if (closeOnSelect) close();
        ensureRunning();
    }

    private void startDrill(FOrbitItem target, boolean back) {
        pendingParent = target;
        pendingIsBack = back;
        state = FOrbitState.DRILLING;
        int n = sats.size();
        for (int i = 0; i < n; i++) {
            Sat s = sats.get(i);
            s.target = 0.0;
            s.delay = (back ? i : n - 1 - i) * Math.max(1, staggerFrames - 1);
        }
        hoverSat = null;
        coreSpinBoost();
        ensureRunning();
        repaint();
    }

    private void coreSpinBoost() {
        coreSpinVel = pendingIsBack ? -0.34 : 0.34;
    }

    private double coreSpinVel;

    private void finishDrill() {
        currentParent = pendingParent;
        pendingParent = null;
        rebuildSatellites();
        for (Sat s : sats) { s.pos = 0.0; s.vel = 0.0; }
        state = FOrbitState.EXPANDING;
        int n = sats.size();
        for (int i = 0; i < n; i++) {
            Sat s = sats.get(i);
            s.target = 1.0;
            s.delay = i * staggerFrames;
            s.clearTrail();
        }
        spawnBurst();
        addRipple(centerX(), centerY(), coreRadius * 0.9, orbitRadius * 1.1, rippleColor);
        fireLevelChanged(currentParent, path.size());
    }

    // ============================================================== Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (!particles.isEmpty() || !ripples.isEmpty()) return true;
        if (Math.abs(coreHover) > 0.002 || corePress > 0.002) return true;
        if (Math.abs(coreSpinVel) > 0.001) return true;
        if (state != FOrbitState.COLLAPSED && state != FOrbitState.OPEN) return true;
        if (state == FOrbitState.OPEN && (orbitSpeed != 0.0 || animated)) return true;
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);
            if (Math.abs(s.target - s.pos) > 0.002 || Math.abs(s.vel) > 0.002) return true;
            if (s.hover > 0.002 || s.flash > 0.002 || s.press > 0.002) return true;
        }
        return false;
    }

    private void tick() {
        boolean moving = false;

        // --- Kern ---
        corePulse += 0.045;
        coreSpin += coreSpinVel + (state == FOrbitState.OPEN ? 0.004 : 0.0012);
        coreSpinVel *= 0.90;
        if (Math.abs(coreSpinVel) < 0.0008) coreSpinVel = 0.0;

        double coreHoverTarget = (hoverSat == null && mouseOverCore) ? 1.0 : 0.0;
        coreHover = ease(coreHover, coreHoverTarget, hoverEaseIn, hoverEaseOut);
        corePress = ease(corePress, 0.0, hoverEaseOut, hoverEaseOut * 1.4);

        // --- Bahnrotation ---
        if (animated && state != FOrbitState.COLLAPSED) {
            orbitAngle += orbitSpeed;
            if (orbitAngle > Math.PI * 2) orbitAngle -= Math.PI * 2;
        }

        // --- Satelliten: Federsimulation ---
        double maxPos = 0.0;
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);

            if (s.delay > 0) {
                s.delay--;
            } else {
                double acc = (s.target - s.pos) * springStiffness - s.vel * springDamping;
                s.vel += acc;
                s.pos += s.vel;
                if (Math.abs(s.target - s.pos) < 0.0015 && Math.abs(s.vel) < 0.0015) {
                    s.pos = s.target;
                    s.vel = 0.0;
                } else {
                    moving = true;
                }
            }

            double ht = (s == hoverSat) ? 1.0 : 0.0;
            s.hover = ease(s.hover, ht, hoverEaseIn, hoverEaseOut);
            s.press = ease(s.press, s == pressSat ? 1.0 : 0.0, 0.30, 0.20);
            if (s.flash > 0.0) {
                s.flash -= 0.055;
                if (s.flash < 0.0) s.flash = 0.0;
            }

            updateSatPosition(s);
            if (trailsVisible && (Math.abs(s.vel) > 0.004 || orbitSpeed != 0.0)) {
                s.pushTrail(s.cx, s.cy);
            } else if (s.trailCount > 0 && s.pos == s.target && orbitSpeed == 0.0) {
                s.trailCount--;
            }
            if (s.pos > maxPos) maxPos = s.pos;
        }

        openness += (Math.min(1.0, maxPos) - openness) * 0.20;
        if (Math.abs(openness - Math.min(1.0, maxPos)) < 0.003) openness = Math.min(1.0, maxPos);

        // --- Phasenwechsel ---
        if (!moving) {
            if (state == FOrbitState.EXPANDING) {
                state = FOrbitState.OPEN;
            } else if (state == FOrbitState.COLLAPSING) {
                state = FOrbitState.COLLAPSED;
                for (Sat s : sats) s.clearTrail();
            } else if (state == FOrbitState.DRILLING) {
                finishDrill();
            }
        }

        updateParticles();
        updateRipples();

        repaint();
        if (!needsAnimation()) timer.stop();
    }

    private void updateSatPosition(Sat s) {
        double p = s.pos;
        double lag = (1.0 - clamp(p, 0.0, 1.0)) * swirlAngle;
        double ang = s.baseAngle + orbitAngle - lag;
        double r = orbitRadiusOf(s) * p;
        s.angle = ang;
        s.cx = centerX() + Math.cos(ang) * r;
        s.cy = centerY() + Math.sin(ang) * r;
        s.scale = 0.30 + 0.70 * clamp(p, 0.0, 1.35)
                + 0.16 * s.hover - 0.10 * s.press + 0.22 * s.flash;
        s.alpha = clamp(p * 1.9, 0.0, 1.0);
    }

    private static double ease(double cur, double target, double in, double out) {
        double speed = target > cur ? in : out;
        double next = cur + (target - cur) * speed;
        if (Math.abs(target - next) < 0.004) next = target;
        return next;
    }

    // ============================================================== Partikel

    private void spawnBurst() {
        if (!particlesVisible) return;
        for (int i = 0; i < particleCount; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double v = 1.6 + rnd.nextDouble() * 3.4;
            Particle p = new Particle();
            p.x = centerX() + Math.cos(a) * coreRadius * 0.7;
            p.y = centerY() + Math.sin(a) * coreRadius * 0.7;
            p.vx = Math.cos(a) * v;
            p.vy = Math.sin(a) * v;
            p.life = 1.0;
            p.decay = 0.018 + rnd.nextDouble() * 0.022;
            p.size = 1.2f + rnd.nextFloat() * 2.6f;
            p.color = rnd.nextBoolean() ? liquidColorTop : glassHighlight;
            particles.add(p);
        }
    }

    private void spawnSparks(double x, double y, Color c) {
        if (!particlesVisible) return;
        int n = Math.max(8, particleCount / 2);
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double v = 1.0 + rnd.nextDouble() * 2.6;
            Particle p = new Particle();
            p.x = x; p.y = y;
            p.vx = Math.cos(a) * v;
            p.vy = Math.sin(a) * v;
            p.life = 1.0;
            p.decay = 0.030 + rnd.nextDouble() * 0.030;
            p.size = 1.0f + rnd.nextFloat() * 2.2f;
            p.color = c;
            particles.add(p);
        }
    }

    private void updateParticles() {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= 0.945;
            p.vy *= 0.945;
            p.life -= p.decay;
            if (p.life <= 0.0) particles.remove(i);
        }
    }

    private void addRipple(double x, double y, double r0, double r1, Color c) {
        Ripple r = new Ripple();
        r.x = x; r.y = y; r.r = r0; r.rMax = r1; r.color = c; r.life = 1.0;
        ripples.add(r);
    }

    private void updateRipples() {
        for (int i = ripples.size() - 1; i >= 0; i--) {
            Ripple r = ripples.get(i);
            r.r += (r.rMax - r.r) * 0.13;
            r.life -= 0.030;
            if (r.life <= 0.0 || r.r > r.rMax - 0.5) ripples.remove(i);
        }
    }

    // ================================================================ Treffer

    private boolean mouseOverCore;

    private void updateHover(int mx, int my) {
        Sat s = satAt(mx, my);
        boolean core = overCore(mx, my);
        if (s != hoverSat || core != mouseOverCore) {
            hoverSat = s;
            mouseOverCore = core;
            setCursor(java.awt.Cursor.getPredefinedCursor(
                    (s != null || core) ? java.awt.Cursor.HAND_CURSOR
                                        : java.awt.Cursor.DEFAULT_CURSOR));
            ensureRunning();
            repaint();
        }
    }

    private Sat satAt(int mx, int my) {
        if (!state.isActive()) return null;
        Sat best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);
            if (s.alpha < 0.35 || !s.item.isEnabled()) continue;
            double rr = satelliteRadius * s.scale + 3;
            double dx = mx - s.cx, dy = my - s.cy;
            double d = dx * dx + dy * dy;
            if (d <= rr * rr && d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    private boolean overCore(int mx, int my) {
        double dx = mx - centerX(), dy = my - centerY();
        double rr = coreRadius + 4;
        return dx * dx + dy * dy <= rr * rr;
    }

    private void cycleHover(int dir) {
        if (sats.isEmpty() || !state.isActive()) return;
        int idx = hoverSat == null ? -1 : sats.indexOf(hoverSat);
        idx = (idx + dir + sats.size() * 2) % sats.size();
        hoverSat = sats.get(idx);
        ensureRunning();
        repaint();
    }

    // ================================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);

            double cx = centerX(), cy = centerY();

            paintVeil(g2, cx, cy);
            paintOrbitRings(g2, cx, cy);
            paintConnectors(g2, cx, cy);
            paintTrails(g2);
            paintSatellites(g2);
            paintCore(g2, cx, cy);
            paintLabels(g2);
            paintParticles(g2);
            paintRipples(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintVeil(Graphics2D g2, double cx, double cy) {
        if (!veilVisible || openness <= 0.01) return;
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, (float) clamp(openness, 0, 1)));
        g2.setColor(veilColor);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setComposite(oc);

        // Aufhellung rund um den Kern
        float rad = (float) Math.max(20.0, (orbitRadius + satelliteRadius) * 1.5);
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx, cy), rad,
                new float[]{0f, 1f},
                new Color[]{FColors.withAlpha(glowColor, (float) (0.20 * openness)),
                            FColors.withAlpha(glowColor, 0f)}));
        g2.fill(new Ellipse2D.Double(cx - rad, cy - rad, rad * 2, rad * 2));
    }

    private void paintOrbitRings(Graphics2D g2, double cx, double cy) {
        if (!orbitRingVisible || openness <= 0.02) return;
        Stroke os = g2.getStroke();
        float a = (float) clamp(openness, 0, 1);

        drawOrbitRing(g2, cx, cy, orbitRadius, a, orbitAngle);
        if (layout == FOrbitLayout.DOUBLE_RING) {
            drawOrbitRing(g2, cx, cy, innerOrbitRadius, a * 0.8f, -orbitAngle * 1.4);
        }
        g2.setStroke(os);
    }

    private void drawOrbitRing(Graphics2D g2, double cx, double cy,
                               double r, float alpha, double phase) {
        double rr = r * clamp(openness, 0, 1);
        // gestrichelter, mitdrehender Ring
        // ACHTUNG: BasicStroke wirft bei negativer dash_phase — daher abs().
        float[] dash = {6f, 10f};
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, dash, (float) Math.abs(phase * 90.0)));
        g2.setColor(FColors.withAlpha(orbitRingColor, alpha));
        g2.draw(new Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));

        // heller Lichtbogen, der umläuft
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double arc = new Path2D.Double();
        int seg = 24;
        double span = Math.PI * 0.42;
        for (int i = 0; i <= seg; i++) {
            double t = (double) i / seg;
            double ang = phase * 2.4 + t * span;
            double x = cx + Math.cos(ang) * rr;
            double y = cy + Math.sin(ang) * rr;
            if (i == 0) arc.moveTo(x, y); else arc.lineTo(x, y);
        }
        g2.setColor(FColors.withAlpha(glassRim, alpha * 0.55f));
        g2.draw(arc);
    }

    private void paintConnectors(Graphics2D g2, double cx, double cy) {
        if (!connectorsVisible) return;
        Stroke os = g2.getStroke();
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);
            if (s.alpha <= 0.05) continue;
            float a = (float) (s.alpha * (0.55 + 0.45 * s.hover));
            g2.setStroke(new BasicStroke(1.0f + 0.9f * (float) s.hover,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(connectorColor, a * 0.75f));
            g2.draw(new Line2D.Double(cx, cy, s.cx, s.cy));

            // Energie-Impuls, der nach außen läuft
            double t = ((corePulse * 0.11) + i * 0.17) % 1.0;
            double px = cx + (s.cx - cx) * t;
            double py = cy + (s.cy - cy) * t;
            double pr = 2.2 + 1.8 * s.hover;
            g2.setColor(FColors.withAlpha(rippleColor, (float) (a * (1.0 - t) * 0.9)));
            g2.fill(new Ellipse2D.Double(px - pr, py - pr, pr * 2, pr * 2));
        }
        g2.setStroke(os);
    }

    private void paintTrails(Graphics2D g2) {
        if (!trailsVisible) return;
        Stroke os = g2.getStroke();
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);
            if (s.trailCount < 2) continue;
            Color c = tintOf(s.item, liquidColorTop);
            for (int k = 1; k < s.trailCount; k++) {
                int i0 = s.trailIndex(k - 1);
                int i1 = s.trailIndex(k);
                float f = 1f - (float) k / s.trailCount;
                g2.setStroke(new BasicStroke(Math.max(0.6f, satelliteRadius * 0.55f * f),
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(FColors.withAlpha(c, f * f * 0.34f * (float) s.alpha));
                g2.draw(new Line2D.Double(s.trailX[i0], s.trailY[i0],
                                          s.trailX[i1], s.trailY[i1]));
            }
        }
        g2.setStroke(os);
    }

    private void paintSatellites(Graphics2D g2) {
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);
            if (s.alpha <= 0.02) continue;
            double r = satelliteRadius * s.scale;
            if (r < 0.6) continue;

            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) clamp(s.alpha, 0, 1)));

            Color top = tintOf(s.item, liquidColorTop);
            Color bot = s.item.getTint() != null
                    ? FColors.darken(s.item.getTint(), 0.45f) : liquidColorBottom;
            if (!s.item.isEnabled()) {
                top = desaturate(top);
                bot = desaturate(bot);
            }

            double glow = 0.35 + 0.65 * s.hover + 0.8 * s.flash;
            paintOrb(g2, s.cx, s.cy, r, top, bot, glow);

            // Ring für Items mit Kindern (angedeutete Untermenge)
            if (!s.item.isLeaf()) {
                Stroke ost = g2.getStroke();
                g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND, 10f, new float[]{3f, 4f},
                        (float) Math.abs(orbitAngle * 40 + i * 3)));
                g2.setColor(FColors.withAlpha(glassRim, 0.75f));
                double rr = r + 4.5;
                g2.draw(new Ellipse2D.Double(s.cx - rr, s.cy - rr, rr * 2, rr * 2));
                g2.setStroke(ost);
            }

            // Symbol
            FIcon icon = s.item.getIcon();
            if (icon != null) {
                int dim = (int) Math.round(r * 1.15);
                if (dim >= 4) {
                    paintGlyph(g2, icon, s.cx, s.cy, dim,
                            (float) clamp(s.alpha * (s.item.isEnabled() ? 1.0 : 0.45), 0, 1));
                }
            }

            paintBadge(g2, s, r);
            g2.setComposite(oc);
        }
    }

    private void paintBadge(Graphics2D g2, Sat s, double r) {
        int cnt = s.item.getBadgeCount();
        if (cnt <= 0 || s.alpha < 0.6) return;
        String txt = cnt > 99 ? "99+" : Integer.toString(cnt);
        Font f = getFont().deriveFont(Font.BOLD, (float) Math.max(8.0, r * 0.42));
        FontMetrics fm = g2.getFontMetrics(f);
        int tw = fm.stringWidth(txt);
        double pad = Math.max(3.0, r * 0.16);
        double bw = Math.max(tw + pad * 2, fm.getHeight() * 0.86);
        double bh = fm.getHeight() * 0.86;
        double bx = s.cx + r * 0.62 - bw / 2;
        double by = s.cy - r * 0.72 - bh / 2;

        Shape pill = new RoundRectangle2D.Double(bx, by, bw, bh, bh, bh);
        g2.setColor(FColors.withAlpha(shadowColor, 0.55f));
        g2.fill(new RoundRectangle2D.Double(bx, by + 1.5, bw, bh, bh, bh));
        g2.setColor(badgeColor);
        g2.fill(pill);
        g2.setColor(FColors.withAlpha(glassHighlight, 0.55f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(pill);

        g2.setFont(f);
        g2.setColor(badgeTextColor);
        g2.drawString(txt, (float) (bx + (bw - tw) / 2),
                (float) (by + bh / 2 + fm.getAscent() * 0.38));
    }

    private void paintCore(Graphics2D g2, double cx, double cy) {
        double breathe = 1.0 + 0.035 * Math.sin(corePulse * 0.9);
        double r = coreRadius * breathe * (1.0 + 0.10 * coreHover - 0.08 * corePress);

        double glow = 0.5 + 0.5 * coreHover + 0.35 * openness;
        paintOrb(g2, cx, cy, r, coreColorTop, coreColorBottom, glow);

        // Runenring: kurze Striche, die sich mitdrehen
        Stroke os = g2.getStroke();
        int ticks = 16;
        for (int i = 0; i < ticks; i++) {
            double a = coreSpin + i * (Math.PI * 2 / ticks);
            double r0 = r + 5.5, r1 = r + 5.5 + (i % 4 == 0 ? 6.0 : 3.0);
            float al = (float) (0.30 + 0.45 * openness + 0.25 * coreHover);
            g2.setStroke(new BasicStroke(i % 4 == 0 ? 1.8f : 1.0f, BasicStroke.CAP_ROUND, 0));
            g2.setColor(FColors.withAlpha(glassRim, clampF(al * (i % 4 == 0 ? 1f : 0.6f), 0f, 1f)));
            g2.draw(new Line2D.Double(cx + Math.cos(a) * r0, cy + Math.sin(a) * r0,
                                      cx + Math.cos(a) * r1, cy + Math.sin(a) * r1));
        }
        g2.setStroke(os);

        // Symbol im Kern: Ebenen-Icon, sonst Menü/Zurück
        FIcon icon;
        if (currentParent != null) {
            icon = currentParent.getIcon() != null ? currentParent.getIcon() : FIconType.MENU;
        } else if (model != null && model.getRootItem() != null
                && model.getRootItem().getIcon() != null) {
            icon = model.getRootItem().getIcon();
        } else {
            icon = FIconType.MENU;
        }
        int dim = (int) Math.round(r * 1.05);
        if (dim >= 4) {
            // beim Öffnen dreht sich das Kern-Symbol leicht mit
            Graphics2D gi = (Graphics2D) g2.create();
            gi.rotate(coreSpin * 0.20, cx, cy);
            paintGlyph(gi, icon, cx, cy, dim, 1f);
            gi.dispose();
        }

        // Tiefen-Punkte (Breadcrumb) unter dem Kern
        int depth = path.size();
        if (depth > 0) {
            double bx = cx - (depth - 1) * 4.0;
            for (int i = 0; i < depth; i++) {
                double d = 2.6;
                g2.setColor(FColors.withAlpha(glassRim, i == depth - 1 ? 0.95f : 0.45f));
                g2.fill(new Ellipse2D.Double(bx + i * 8.0 - d, cy + r + 9 - d, d * 2, d * 2));
            }
        }
    }

    private void paintLabels(Graphics2D g2) {
        if (!labelsVisible) return;
        for (int i = 0; i < sats.size(); i++) {
            Sat s = sats.get(i);
            if (s.hover <= 0.02) continue;
            String txt = s.item.getTooltip();
            if (txt == null || txt.length() == 0) continue;

            Font f = getFont();
            FontMetrics fm = g2.getFontMetrics(f);
            int tw = fm.stringWidth(txt);
            int th = fm.getHeight();
            double pad = 9;
            double bw = tw + pad * 2;
            double bh = th + pad * 0.55;

            // nach außen versetzt, am Rand eingeklemmt
            double dist = satelliteRadius * s.scale + labelGap + bh / 2;
            double lx = s.cx + Math.cos(s.angle) * dist - bw / 2;
            double ly = s.cy + Math.sin(s.angle) * dist - bh / 2;
            lx = clamp(lx, 2, Math.max(2, getWidth() - bw - 2));
            ly = clamp(ly, 2, Math.max(2, getHeight() - bh - 2));

            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) clamp(s.hover, 0, 1)));

            Shape pill = new RoundRectangle2D.Double(lx, ly, bw, bh, labelArc, labelArc);
            g2.setColor(FColors.withAlpha(shadowColor, 0.75f));
            g2.fill(new RoundRectangle2D.Double(lx, ly + 2.5, bw, bh, labelArc, labelArc));
            g2.setColor(glassBody);
            g2.fill(pill);
            g2.setPaint(new java.awt.GradientPaint(
                    (float) lx, (float) ly, FColors.withAlpha(glassHighlight, 0.30f),
                    (float) lx, (float) (ly + bh), FColors.withAlpha(glassHighlight, 0f)));
            g2.fill(pill);
            g2.setStroke(new BasicStroke(rimStrokeWidth * 0.8f));
            g2.setColor(glassRim);
            g2.draw(pill);

            g2.setFont(f);
            g2.setColor(textColor);
            g2.drawString(txt, (float) (lx + pad),
                    (float) (ly + bh / 2 + fm.getAscent() * 0.38));
            g2.setComposite(oc);
        }
    }

    private void paintParticles(Graphics2D g2) {
        if (!particlesVisible) return;
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            float a = (float) clamp(p.life, 0, 1);
            double sz = p.size * (0.5 + p.life);
            g2.setColor(FColors.withAlpha(p.color, a * 0.85f));
            g2.fill(new Ellipse2D.Double(p.x - sz, p.y - sz, sz * 2, sz * 2));
        }
    }

    private void paintRipples(Graphics2D g2) {
        Stroke os = g2.getStroke();
        for (int i = 0; i < ripples.size(); i++) {
            Ripple r = ripples.get(i);
            float a = (float) clamp(r.life, 0, 1);
            g2.setStroke(new BasicStroke(Math.max(0.8f, 3.2f * a)));
            g2.setColor(FColors.withAlpha(r.color, a * 0.55f));
            g2.draw(new Ellipse2D.Double(r.x - r.r, r.y - r.r, r.r * 2, r.r * 2));
        }
        g2.setStroke(os);
    }

    // ------------------------------------------------------------ Mal-Helfer

    /** Malt eine Glaskugel mit Schatten, Flüssigkeitsverlauf, Rim und Glanz. */
    private void paintOrb(Graphics2D g2, double cx, double cy, double r,
                          Color top, Color bottom, double glowStrength) {
        if (r <= 0.5) return;

        // Glow
        if (glowStrength > 0.02) {
            float gr = (float) (r * (2.0 + glowStrength));
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(cx, cy), gr,
                    new float[]{0.30f, 1f},
                    new Color[]{FColors.withAlpha(glowColor,
                                    clampF((float) (0.55 * glowStrength), 0f, 1f)),
                                FColors.withAlpha(glowColor, 0f)}));
            g2.fill(new Ellipse2D.Double(cx - gr, cy - gr, gr * 2, gr * 2));
        }

        // Schatten
        g2.setColor(shadowColor);
        g2.fill(new Ellipse2D.Double(cx - r, cy - r + r * 0.14, r * 2, r * 2));

        Shape orb = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);

        // Flüssigkeitsverlauf
        g2.setPaint(new java.awt.GradientPaint(
                (float) cx, (float) (cy - r), top,
                (float) cx, (float) (cy + r), bottom));
        g2.fill(orb);

        // Glaskörper
        g2.setColor(glassBody);
        g2.fill(orb);

        // Glanz oben links
        Shape oc = g2.getClip();
        g2.clip(orb);
        Paint shine = new RadialGradientPaint(
                new Point2D.Double(cx - r * 0.38, cy - r * 0.46), (float) (r * 1.05),
                new float[]{0f, 1f},
                new Color[]{FColors.withAlpha(glassHighlight, 0.95f),
                            FColors.withAlpha(glassHighlight, 0f)});
        g2.setPaint(shine);
        g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 1.35));

        // Bodenreflex
        g2.setPaint(new java.awt.GradientPaint(
                (float) cx, (float) (cy + r * 0.35), FColors.withAlpha(glassHighlight, 0f),
                (float) cx, (float) (cy + r), FColors.withAlpha(glassHighlight, 0.28f)));
        g2.fill(orb);
        g2.setClip(oc);

        // Rim
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(glassRim);
        g2.draw(orb);
        g2.setStroke(os);
    }

    private void paintGlyph(Graphics2D g2, FIcon icon, double cx, double cy,
                            int dim, float alpha) {
        Graphics2D gi = (Graphics2D) g2.create();
        try {
            gi.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            gi.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            gi.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, clampF(alpha, 0f, 1f)));
            gi.translate(cx - dim / 2.0, cy - dim / 2.0);
            icon.paintGlyph(gi, dim);
        } finally {
            gi.dispose();
        }
    }

    private Color tintOf(FOrbitItem item, Color fallback) {
        return item != null && item.getTint() != null ? item.getTint() : fallback;
    }

    private static Color desaturate(Color c) {
        int gray = (int) (c.getRed() * 0.299 + c.getGreen() * 0.587 + c.getBlue() * 0.114);
        return new Color(gray, gray, gray, c.getAlpha());
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float clampF(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // =============================================================== Geometrie

    private double centerX() {
        return centerPoint != null ? centerPoint.x : getWidth() / 2.0;
    }

    private double centerY() {
        return centerPoint != null ? centerPoint.y : getHeight() / 2.0;
    }

    /** Mittelpunkt des Kerns; {@code null} = Komponentenmitte. */
    public Point getCenterPoint() { return centerPoint; }

    public void setCenterPoint(Point p) {
        this.centerPoint = p == null ? null : new Point(p);
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int r = orbitRadius + satelliteRadius + 28;
        return new Dimension(r * 2, r * 2);
    }

    @Override
    public Dimension getMinimumSize() {
        int r = coreRadius + satelliteRadius + 8;
        return new Dimension(r * 2, r * 2);
    }

    // ================================================================ Listener

    public void addOrbitMenuListener(FOrbitMenuListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeOrbitMenuListener(FOrbitMenuListener l) {
        listeners.remove(l);
    }

    private void fireItemSelected(FOrbitItem it) {
        for (FOrbitMenuListener l : listeners) l.itemSelected(this, it);
    }

    private void fireMenuOpened() {
        for (FOrbitMenuListener l : listeners) l.menuOpened(this);
    }

    private void fireMenuClosed() {
        for (FOrbitMenuListener l : listeners) l.menuClosed(this);
    }

    private void fireLevelChanged(FOrbitItem parent, int depth) {
        for (FOrbitMenuListener l : listeners) l.levelChanged(this, parent, depth);
    }

    // ============================================================== Properties

    public FOrbitState getState() { return state; }

    /**
     * Verteilungsmodus der Satelliten.
     *
     * <p>Heißt bewusst nicht {@code setLayout} &mdash; das kollidiert mit
     * {@link java.awt.Container#setLayout(java.awt.LayoutManager)}.</p>
     */
    public FOrbitLayout getOrbitLayout() { return layout; }

    public void setOrbitLayout(FOrbitLayout l) {
        if (l == null) return;
        this.layout = l;
        layoutSatellites();
        repaint();
    }

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { this.liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { this.liquidColorBottom = c; repaint(); }

    public Color getCoreColorTop() { return coreColorTop; }
    public void setCoreColorTop(Color c) { this.coreColorTop = c; repaint(); }

    public Color getCoreColorBottom() { return coreColorBottom; }
    public void setCoreColorBottom(Color c) { this.coreColorBottom = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { this.glowColor = c; repaint(); }

    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { this.rippleColor = c; repaint(); }

    public Color getConnectorColor() { return connectorColor; }
    public void setConnectorColor(Color c) { this.connectorColor = c; repaint(); }

    public Color getOrbitRingColor() { return orbitRingColor; }
    public void setOrbitRingColor(Color c) { this.orbitRingColor = c; repaint(); }

    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) { this.textColor = c; repaint(); }

    public Color getBadgeColor() { return badgeColor; }
    public void setBadgeColor(Color c) { this.badgeColor = c; repaint(); }

    public Color getBadgeTextColor() { return badgeTextColor; }
    public void setBadgeTextColor(Color c) { this.badgeTextColor = c; repaint(); }

    public Color getVeilColor() { return veilColor; }
    public void setVeilColor(Color c) { this.veilColor = c; repaint(); }

    public int getCoreRadius() { return coreRadius; }
    public void setCoreRadius(int r) { this.coreRadius = Math.max(6, r); revalidate(); repaint(); }

    public int getSatelliteRadius() { return satelliteRadius; }
    public void setSatelliteRadius(int r) { this.satelliteRadius = Math.max(4, r); revalidate(); repaint(); }

    public int getOrbitRadius() { return orbitRadius; }
    public void setOrbitRadius(int r) { this.orbitRadius = Math.max(10, r); revalidate(); repaint(); }

    public int getInnerOrbitRadius() { return innerOrbitRadius; }
    public void setInnerOrbitRadius(int r) { this.innerOrbitRadius = Math.max(8, r); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float w) { this.rimStrokeWidth = w; repaint(); }

    public int getLabelArc() { return labelArc; }
    public void setLabelArc(int a) { this.labelArc = Math.max(0, a); repaint(); }

    public int getLabelGap() { return labelGap; }
    public void setLabelGap(int g) { this.labelGap = g; repaint(); }

    public double getSpringStiffness() { return springStiffness; }
    public void setSpringStiffness(double v) { this.springStiffness = clamp(v, 0.005, 1.0); }

    public double getSpringDamping() { return springDamping; }
    public void setSpringDamping(double v) { this.springDamping = clamp(v, 0.01, 1.6); }

    public int getStaggerFrames() { return staggerFrames; }
    public void setStaggerFrames(int v) { this.staggerFrames = Math.max(0, v); }

    public double getSwirlAngle() { return swirlAngle; }
    public void setSwirlAngle(double v) { this.swirlAngle = v; }

    public double getOrbitSpeed() { return orbitSpeed; }
    public void setOrbitSpeed(double v) { this.orbitSpeed = v; ensureRunning(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = clamp(v, 0.01, 1.0); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = clamp(v, 0.01, 1.0); }

    public int getTrailLength() { return trailLength; }
    public void setTrailLength(int v) {
        this.trailLength = Math.max(0, Math.min(64, v));
        for (Sat s : sats) s.resizeTrail(this.trailLength);
        repaint();
    }

    public int getParticleCount() { return particleCount; }
    public void setParticleCount(int v) { this.particleCount = Math.max(0, Math.min(200, v)); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (b) ensureRunning();
        repaint();
    }

    public boolean isTrailsVisible() { return trailsVisible; }
    public void setTrailsVisible(boolean b) { this.trailsVisible = b; repaint(); }

    public boolean isParticlesVisible() { return particlesVisible; }
    public void setParticlesVisible(boolean b) { this.particlesVisible = b; repaint(); }

    public boolean isOrbitRingVisible() { return orbitRingVisible; }
    public void setOrbitRingVisible(boolean b) { this.orbitRingVisible = b; repaint(); }

    public boolean isConnectorsVisible() { return connectorsVisible; }
    public void setConnectorsVisible(boolean b) { this.connectorsVisible = b; repaint(); }

    public boolean isLabelsVisible() { return labelsVisible; }
    public void setLabelsVisible(boolean b) { this.labelsVisible = b; repaint(); }

    public boolean isVeilVisible() { return veilVisible; }
    public void setVeilVisible(boolean b) { this.veilVisible = b; repaint(); }

    public boolean isCloseOnSelect() { return closeOnSelect; }
    public void setCloseOnSelect(boolean b) { this.closeOnSelect = b; }

    // ============================================================ innere Typen

    /** Laufzeit-Zustand eines Satelliten (nicht Teil der öffentlichen API). */
    private class Sat {
        final FOrbitItem item;
        double baseAngle;
        double orbitFactor = 1.0;

        double pos, vel, target;
        int    delay;
        double hover, press, flash;

        double cx, cy, angle, scale, alpha;

        double[] trailX, trailY;
        int trailHead, trailCount;

        Sat(FOrbitItem item) {
            this.item = item;
            resizeTrail(trailLength);
        }

        void resizeTrail(int len) {
            int n = Math.max(2, len);
            trailX = new double[n];
            trailY = new double[n];
            trailHead = 0;
            trailCount = 0;
        }

        void pushTrail(double x, double y) {
            if (trailX.length == 0) return;
            trailHead = (trailHead + 1) % trailX.length;
            trailX[trailHead] = x;
            trailY[trailHead] = y;
            if (trailCount < trailX.length) trailCount++;
        }

        /** {@code k=0} = jüngster Punkt. */
        int trailIndex(int k) {
            int n = trailX.length;
            return ((trailHead - k) % n + n) % n;
        }

        void clearTrail() { trailCount = 0; }
    }

    private static class Particle {
        double x, y, vx, vy, life, decay;
        float size;
        Color color;
    }

    private static class Ripple {
        double x, y, r, rMax, life;
        Color color;
    }
}
