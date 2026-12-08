package com.dan.fbubblechamber;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FFontRole;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.*;
import java.util.List;

/**
 * FBubbleChamber — Blasendiagramm-Komponente mit elastischer Kollisionsphysik.
 *
 * <h3>Physik-Features:</h3>
 * <ul>
 *   <li>Elastische Impulse bei Blasen-Kollisionen (Restitutionskoeffizient)</li>
 *   <li>Gravitations-Attraktoren pro Kategorie oder global (nach {@link FBubbleLayout})</li>
 *   <li>Hover-Abstoßungsfeld: Nachbar-Blasen weichen dem Zeiger aus</li>
 *   <li>Drag-to-Scatter: gezogene Blase erhält Impuls, schiebt andere weg</li>
 *   <li>Wertewechsel = Radius-Animation (Blase wächst/schrumpft, schubst Nachbarn)</li>
 * </ul>
 *
 * <h3>Glasoptik (7 Schichten):</h3>
 * Schatten → Flüssigkeitsfüllung → Glasrand → Linker Glanzstreifen →
 * Spiegelreflexion (oben-links) → Innerer Schatten rechts → Mündungsring
 *
 * <h3>Detail-Popup:</h3>
 * Klick klappt eine Glas-Detailkarte mit Label, Wert und Detail-Text auf
 * (AnimationSpeed einstellbar). Zweiter Klick oder Klick außerhalb schließt.
 */
public class FBubbleChamber extends JPanel {

    // =========================================================
    //  Innere Hilfsklassen
    // =========================================================

    /** Physik-Zustand einer einzelnen Blase. */
    private static final class BubbleState {
        double x, y;          // Position (Mittelpunkt)
        double vx, vy;        // Geschwindigkeit px/frame
        double radius;         // aktueller Render-Radius (animiert)
        double targetRadius;   // Ziel-Radius aus Datenwert
        double glowAlpha;      // Hover-Glow 0..1
        double popupScale;     // Detailkarte 0..1 (closed→open)
        boolean popupOpen;     // Detailkarte sichtbar?
        boolean hovered;
        boolean dragging;
        double dragOffX, dragOffY;

        // Trail (Drag-Spur)
        final Deque<float[]> trail = new ArrayDeque<>(); // {x,y,age}
    }

    /** Attraktor-Position für Gravitation. */
    private static final class Attractor {
        double x, y;
        String category; // null = global
        Attractor(double x, double y, String cat) {
            this.x = x; this.y = y; this.category = cat;
        }
    }

    // =========================================================
    //  Felder
    // =========================================================

    private FBubbleChamberModel model;
    private final List<BubbleState>  states    = new ArrayList<>();
    private final List<Attractor>    attractors = new ArrayList<>();
    private final List<FBubbleChamberListener> listeners = new ArrayList<>();

    private final PropertyChangeListener modelListener;
    private final FTheme.ThemeListener   themeListener;

    // Physics params
    private double gravity          = 0.018;
    private double restitution      = 0.55;
    private double damping          = 0.90;
    private double hoverRepel       = 0.32;
    private double hoverRepelRadius = 2.2;
    private int    minRadius        = 22;
    private int    maxRadius        = 72;

    // Rendering params
    private Color   backgroundColor = new Color(0x12141E);
    private float   rimWidth        = 2.2f;
    private int     rimAlpha        = 165;
    private int     bodyAlpha       = 38;
    private int     shineAlpha      = 110;
    private int     shadowLayers    = 4;
    private double  popupSpeed      = 0.18;
    private FBubbleLayout layout    = FBubbleLayout.FREE;
    private boolean labelInside     = true;
    private boolean valueLabel      = true;
    private boolean trailEnabled    = true;

    // Interaction
    private int hoveredIdx  = -1;
    private int popupIdx    = -1;   // welche Blase hat offene Detailkarte
    private int dragIdx     = -1;
    private int lastMouseX, lastMouseY;

    // Timer
    private final Timer physicsTimer;

    // Cached theme colors
    private Color themePrimary;
    private Color themeAccent;
    private Color themeText;
    private Color themeTextMuted;
    private Color themeGlassRim;
    private Color themeGlassBody;
    private Color themeGlassHighlight;

    private static final Random RNG = new Random();

    // =========================================================
    //  Konstruktoren
    // =========================================================

    public FBubbleChamber() {
        this(new DefaultFBubbleChamberModel());
    }

    public FBubbleChamber(FBubbleChamberModel model) {
        setOpaque(false);
        setPreferredSize(new Dimension(600, 420));

        modelListener = evt -> {
            String prop = evt.getPropertyName();
            if ("items".equals(prop)) {
                rebuildStates();
                rebuildAttractors();
                ensureRunning();
            } else if ("value".equals(prop)) {
                recalcTargetRadii();
                ensureRunning();
            }
            repaint();
        };

        themeListener = t -> syncTheme(t);

        physicsTimer = new Timer(16, e -> tick());
        physicsTimer.setCoalesce(true);

        setupMouse();
        setModel(model);
    }

    // =========================================================
    //  Model-Bindung
    // =========================================================

    public void setModel(FBubbleChamberModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (m != null) m.addPropertyChangeListener(modelListener);
        rebuildStates();
        rebuildAttractors();
        repaint();
    }

    public FBubbleChamberModel getModel() { return model; }

    private void rebuildStates() {
        states.clear();
        popupIdx  = -1;
        hoveredIdx = -1;
        dragIdx   = -1;
        if (model == null) return;

        int n = model.getItemCount();
        for (int i = 0; i < n; i++) {
            BubbleState st = new BubbleState();
            // Zufällige Startposition innerhalb der Komponente
            double r = computeTargetRadius(model.getItem(i));
            st.radius       = r;
            st.targetRadius = r;
            st.x = r + RNG.nextDouble() * Math.max(1, getWidth()  - 2 * r);
            st.y = r + RNG.nextDouble() * Math.max(1, getHeight() - 2 * r);
            // Leichte Initialgeschwindigkeit → sofort bewegen
            st.vx = (RNG.nextDouble() - 0.5) * 3.0;
            st.vy = (RNG.nextDouble() - 0.5) * 3.0;
            states.add(st);
        }
    }

    private void recalcTargetRadii() {
        if (model == null) return;
        for (int i = 0; i < states.size() && i < model.getItemCount(); i++) {
            states.get(i).targetRadius = computeTargetRadius(model.getItem(i));
        }
    }

    private double computeTargetRadius(FBubbleItem item) {
        double maxVal = model.getMaxValue();
        double minVal = model.getMinValue();
        double range  = maxVal - minVal;
        double t = (range <= 0) ? 1.0 : (item.getValue() - minVal) / range;
        t = Math.max(0.0, Math.min(1.0, t));
        // Fläche proportional → Radius aus Fläche = sqrt(t)
        double rt = Math.sqrt(t);
        return minRadius + rt * (maxRadius - minRadius);
    }

    private void rebuildAttractors() {
        attractors.clear();
        if (model == null) return;

        switch (layout) {
            case FREE:
                attractors.add(new Attractor(getWidth() / 2.0, getHeight() / 2.0, null));
                break;
            case CLUSTER:
                buildClusterAttractors();
                break;
            case RING:
                buildRingAttractors();
                break;
            case GRID:
                buildGridAttractors();
                break;
        }
    }

    private void buildClusterAttractors() {
        // Sammle Kategorien
        Set<String> cats = new LinkedHashSet<>();
        for (int i = 0; i < model.getItemCount(); i++) {
            String c = model.getItem(i).getCategory();
            cats.add(c != null ? c : "__default__");
        }
        if (cats.size() <= 1) {
            attractors.add(new Attractor(getWidth() / 2.0, getHeight() / 2.0, null));
            return;
        }
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        double r  = Math.min(cx, cy) * 0.55;
        int    k  = 0;
        for (String cat : cats) {
            double angle = 2 * Math.PI * k / cats.size() - Math.PI / 2;
            attractors.add(new Attractor(
                cx + r * Math.cos(angle),
                cy + r * Math.sin(angle),
                cat.equals("__default__") ? null : cat
            ));
            k++;
        }
    }

    private void buildRingAttractors() {
        int n = Math.max(3, model.getItemCount());
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        double r  = Math.min(cx, cy) * 0.58;
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            attractors.add(new Attractor(cx + r * Math.cos(angle), cy + r * Math.sin(angle), null));
        }
    }

    private void buildGridAttractors() {
        int n  = Math.max(1, model.getItemCount());
        int cols = (int)Math.ceil(Math.sqrt(n));
        int rows = (int)Math.ceil((double)n / cols);
        double cellW = getWidth()  / (double)(cols + 1);
        double cellH = getHeight() / (double)(rows + 1);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                attractors.add(new Attractor(
                    cellW * (c + 1), cellH * (r + 1), null));
            }
        }
    }

    // =========================================================
    //  Physics Tick
    // =========================================================

    private void tick() {
        int n = states.size();
        if (n == 0) { physicsTimer.stop(); return; }

        // 1) Radius-Animation (wächst/schrumpft Richtung targetRadius)
        for (BubbleState st : states) {
            double dr = st.targetRadius - st.radius;
            st.radius += dr * 0.12;
            // Popup-Scale
            if (st.popupOpen) {
                st.popupScale += (1.0 - st.popupScale) * popupSpeed;
                if (st.popupScale > 0.995) st.popupScale = 1.0;
            } else {
                st.popupScale += (0.0 - st.popupScale) * (popupSpeed * 1.5);
                if (st.popupScale < 0.004) st.popupScale = 0.0;
            }
            // Glow-Alpha
            double glowTarget = st.hovered ? 1.0 : 0.0;
            st.glowAlpha += (glowTarget - st.glowAlpha) * 0.16;
        }

        // 2) Gravitation zu Attraktoren
        for (int i = 0; i < n; i++) {
            BubbleState st = states.get(i);
            if (st.dragging) continue;
            FBubbleItem item = model.getItem(i);

            Attractor att = findAttractor(item);
            if (att != null) {
                double dx = att.x - st.x;
                double dy = att.y - st.y;
                double dist = Math.sqrt(dx*dx + dy*dy);
                if (dist > 1.0) {
                    st.vx += dx / dist * gravity * dist * 0.04;
                    st.vy += dy / dist * gravity * dist * 0.04;
                }
            }
        }

        // 3) Hover-Abstoßungsfeld (Maus-Position stößt Blasen ab)
        if (hoveredIdx >= 0 && hoverRepel > 0) {
            double mx = lastMouseX;
            double my = lastMouseY;
            for (int i = 0; i < n; i++) {
                if (i == hoveredIdx) continue;
                BubbleState st = states.get(i);
                if (st.dragging) continue;
                double dx   = st.x - mx;
                double dy   = st.y - my;
                double dist = Math.sqrt(dx*dx + dy*dy);
                double repR = states.get(hoveredIdx).radius * hoverRepelRadius;
                if (dist < repR && dist > 0.5) {
                    double force = hoverRepel * (repR - dist) / repR;
                    st.vx += dx / dist * force;
                    st.vy += dy / dist * force;
                }
            }
        }

        // 4) Elastische Kollisionen zwischen Blasen
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                BubbleState a = states.get(i);
                BubbleState b = states.get(j);
                double dx  = b.x - a.x;
                double dy  = b.y - a.y;
                double dist = Math.sqrt(dx*dx + dy*dy);
                double minD = a.radius + b.radius;
                if (dist < minD && dist > 0.01) {
                    // Trennungs-Impuls
                    double nx   = dx / dist;
                    double ny   = dy / dist;
                    double overlap = minD - dist;
                    // Positionen auseinanderschieben
                    double push = overlap * 0.5;
                    a.x -= nx * push;
                    a.y -= ny * push;
                    b.x += nx * push;
                    b.y += ny * push;
                    // Geschwindigkeits-Austausch (gleiche Masse ~ r²)
                    double mA    = a.radius * a.radius;
                    double mB    = b.radius * b.radius;
                    double mSum  = mA + mB;
                    double dvx   = a.vx - b.vx;
                    double dvy   = a.vy - b.vy;
                    double dot   = dvx * nx + dvy * ny;
                    if (dot < 0) { // Annäherung
                        double imp = restitution * 2 * dot / mSum;
                        a.vx -= imp * mB * nx;
                        a.vy -= imp * mB * ny;
                        b.vx += imp * mA * nx;
                        b.vy += imp * mA * ny;
                    }
                }
            }
        }

        // 5) Dämpfung + Wand-Kollision + Position integrieren
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        for (BubbleState st : states) {
            if (!st.dragging) {
                st.vx *= damping;
                st.vy *= damping;
                st.x  += st.vx;
                st.y  += st.vy;
            }
            // Wand
            double r = st.radius;
            if (st.x - r < 0)     { st.x = r;     st.vx =  Math.abs(st.vx) * restitution; }
            if (st.x + r > w)     { st.x = w - r;  st.vx = -Math.abs(st.vx) * restitution; }
            if (st.y - r < 0)     { st.y = r;     st.vy =  Math.abs(st.vy) * restitution; }
            if (st.y + r > h)     { st.y = h - r;  st.vy = -Math.abs(st.vy) * restitution; }

            // Trail update
            if (trailEnabled && st.dragging) {
                st.trail.addFirst(new float[]{(float)st.x, (float)st.y, 1.0f});
                if (st.trail.size() > 18) st.trail.removeLast();
            } else if (!st.dragging && !st.trail.isEmpty()) {
                // Fade trail
                Iterator<float[]> it = st.trail.iterator();
                while (it.hasNext()) {
                    float[] p = it.next();
                    p[2] -= 0.06f;
                    if (p[2] <= 0) it.remove();
                }
            }
        }

        // Idle-Stop: wenn alles ruhig und kein Popup animiert
        if (isAllSettled()) physicsTimer.stop();

        repaint();
    }

    private boolean isAllSettled() {
        for (BubbleState st : states) {
            if (Math.abs(st.vx) > 0.08 || Math.abs(st.vy) > 0.08) return false;
            if (Math.abs(st.radius - st.targetRadius) > 0.5) return false;
            if (st.popupOpen && st.popupScale < 0.99) return false;
            if (!st.popupOpen && st.popupScale > 0.01) return false;
            if (Math.abs(st.glowAlpha - (st.hovered ? 1.0 : 0.0)) > 0.02) return false;
        }
        return true;
    }

    private Attractor findAttractor(FBubbleItem item) {
        if (attractors.isEmpty()) return null;
        if (layout == FBubbleLayout.FREE || layout == FBubbleLayout.RING) {
            // Nächsten Attraktor finden
            Attractor nearest = null;
            double best = Double.MAX_VALUE;
            for (Attractor a : attractors) {
                // Im Ring: Attraktoren sind indexed, Item-Index % n bestimmt den Attraktor
                nearest = attractors.get(0);
                break;
            }
            return nearest;
        }
        if (layout == FBubbleLayout.CLUSTER) {
            String cat = item.getCategory();
            // Suche Attraktor für diese Kategorie
            for (Attractor a : attractors) {
                if (cat == null && a.category == null) return a;
                if (cat != null && cat.equals(a.category)) return a;
            }
            // Fallback: erster Attraktor
            return attractors.isEmpty() ? null : attractors.get(0);
        }
        if (layout == FBubbleLayout.GRID || layout == FBubbleLayout.RING) {
            // Blasen-Index bestimmt Attraktor
            for (int i = 0; i < model.getItemCount(); i++) {
                if (model.getItem(i) == item) {
                    return attractors.get(i % attractors.size());
                }
            }
        }
        return attractors.isEmpty() ? null : attractors.get(0);
    }

    private void ensureRunning() {
        if (!physicsTimer.isRunning()) physicsTimer.start();
    }

    // =========================================================
    //  Maus-Interaktion
    // =========================================================

    private void setupMouse() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                lastMouseX = e.getX(); lastMouseY = e.getY();
                updateHover(e.getX(), e.getY());
            }
            @Override public void mouseDragged(MouseEvent e) {
                lastMouseX = e.getX(); lastMouseY = e.getY();
                if (dragIdx >= 0) {
                    BubbleState st = states.get(dragIdx);
                    double newX = e.getX() - st.dragOffX;
                    double newY = e.getY() - st.dragOffY;
                    double r = st.radius;
                    newX = Math.max(r, Math.min(getWidth()  - r, newX));
                    newY = Math.max(r, Math.min(getHeight() - r, newY));
                    st.vx = (newX - st.x) * 0.8;
                    st.vy = (newY - st.y) * 0.8;
                    st.x  = newX;
                    st.y  = newY;
                    ensureRunning();
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int hit = hitTest(e.getX(), e.getY());
                if (hit >= 0) {
                    BubbleState st = states.get(hit);
                    dragIdx = hit;
                    st.dragging   = true;
                    st.dragOffX   = e.getX() - st.x;
                    st.dragOffY   = e.getY() - st.y;
                    st.trail.clear();
                    ensureRunning();
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (dragIdx >= 0) {
                    BubbleState st = states.get(dragIdx);
                    st.dragging = false;
                    // Hurl-Impuls beibehalten (vx/vy wurden schon gesetzt)
                    dragIdx = -1;
                    ensureRunning();
                }
            }
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    int hit = hitTest(e.getX(), e.getY());
                    if (hit >= 0) {
                        togglePopup(hit);
                    } else if (popupIdx >= 0) {
                        closePopup();
                    }
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                setHovered(-1);
            }
        });
    }

    private void updateHover(int mx, int my) {
        int hit = hitTest(mx, my);
        setHovered(hit);
    }

    private void setHovered(int idx) {
        if (idx == hoveredIdx) return;
        if (hoveredIdx >= 0 && hoveredIdx < states.size()) {
            states.get(hoveredIdx).hovered = false;
        }
        hoveredIdx = idx;
        if (idx >= 0 && idx < states.size()) {
            states.get(idx).hovered = true;
        }
        setCursor(idx >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                           : Cursor.getDefaultCursor());
        ensureRunning();
        if (model != null) {
            FBubbleItem item = (idx >= 0 && idx < model.getItemCount()) ? model.getItem(idx) : null;
            for (FBubbleChamberListener l : listeners) l.bubbleHovered(item, idx);
        }
    }

    private int hitTest(int mx, int my) {
        // Rückwärts iterieren → obere Blasen zuerst getroffen
        for (int i = states.size() - 1; i >= 0; i--) {
            BubbleState st = states.get(i);
            double dx = mx - st.x;
            double dy = my - st.y;
            if (dx*dx + dy*dy <= st.radius * st.radius) return i;
        }
        return -1;
    }

    private void togglePopup(int idx) {
        if (popupIdx == idx) {
            closePopup();
            return;
        }
        // Anderen schließen
        if (popupIdx >= 0 && popupIdx < states.size()) {
            states.get(popupIdx).popupOpen = false;
        }
        popupIdx = idx;
        states.get(idx).popupOpen = true;
        ensureRunning();
        if (model != null && idx < model.getItemCount()) {
            FBubbleItem item = model.getItem(idx);
            for (FBubbleChamberListener l : listeners) l.bubbleClicked(item, idx);
        }
    }

    private void closePopup() {
        if (popupIdx >= 0 && popupIdx < states.size()) {
            states.get(popupIdx).popupOpen = false;
        }
        popupIdx = -1;
        ensureRunning();
    }

    // =========================================================
    //  Painting
    // =========================================================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g2.clipRect(0, 0, getWidth(), getHeight());

            // Hintergrund
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, getWidth(), getHeight());

            if (model == null || states.isEmpty()) return;

            // Attraktoren-Debug (optional, nur wenn sehr wenige Blasen)
            // paintAttractors(g2);

            // Trails
            if (trailEnabled) paintTrails(g2);

            // Blasen (normaler Zustand ohne offenen Popup)
            for (int i = 0; i < states.size(); i++) {
                if (i != popupIdx) paintBubble(g2, i);
            }

            // Popup-Blase zuletzt (liegt oben)
            if (popupIdx >= 0 && popupIdx < states.size()) {
                paintBubble(g2, popupIdx);
                if (states.get(popupIdx).popupScale > 0.01) {
                    paintPopup(g2, popupIdx);
                }
            }

        } finally {
            g2.dispose();
        }
    }

    private void paintTrails(Graphics2D g2) {
        for (BubbleState st : states) {
            if (st.trail.isEmpty()) continue;
            float[] prev = null;
            for (float[] p : st.trail) {
                if (prev != null) {
                    float alpha = p[2] * 0.4f;
                    g2.setColor(FColors.withAlpha(themePrimary, (int)(alpha * 180)));
                    g2.setStroke(new BasicStroke(p[2] * 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine((int)prev[0], (int)prev[1], (int)p[0], (int)p[1]);
                }
                prev = p;
            }
        }
    }

    private void paintBubble(Graphics2D g2, int idx) {
        if (idx >= states.size() || idx >= model.getItemCount()) return;
        BubbleState st   = states.get(idx);
        FBubbleItem item = model.getItem(idx);
        double      r    = st.radius;
        double      cx   = st.x;
        double      cy   = st.y;
        int         ir   = (int) r;
        int         ix   = (int)(cx - r);
        int         iy   = (int)(cy - r);
        int         id   = ir * 2;

        // Farbe bestimmen
        Color liquidTop, liquidBot;
        if (item.getColor() != null) {
            liquidTop = item.getColor();
            liquidBot = FColors.darken(item.getColor(), 0.35f);
        } else {
            // Kategorien erhalten verschiedene Farben aus einem Preset-Zyklus
            liquidTop = categoryColor(item.getCategory(), idx);
            liquidBot = FColors.darken(liquidTop, 0.38f);
        }

        // 1) Schatten (mehrere überlagerte gefüllte Ellipsen)
        for (int k = 1; k <= shadowLayers; k++) {
            int alpha = 10 + k * 10;
            g2.setColor(new Color(0, 0, 0, Math.min(alpha, 70)));
            g2.fillOval(ix + k, iy + k, id, id);
        }

        // 2) Flüssigkeits-Füllung (Radialer GradientPaint: Mitte heller → Rand dunkler)
        // Verwende linearen Gradient diagonal (günstiger als RadialGradient bei 60fps)
        GradientPaint liqGrad = new GradientPaint(
            ix,    iy,    FColors.lighten(liquidTop, 0.22f),
            ix+id, iy+id, liquidBot);
        g2.setPaint(liqGrad);
        g2.fillOval(ix, iy, id, id);

        // 3) Glas-Body (halbtransparenter blauer Überzug)
        g2.setColor(FColors.withAlpha(themeGlassBody, bodyAlpha));
        g2.fillOval(ix, iy, id, id);

        // 4) Glas-Rand
        Color rimCol = FColors.withAlpha(themeGlassRim, rimAlpha);
        g2.setColor(rimCol);
        g2.setStroke(new BasicStroke(rimWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(ix, iy, id, id);

        // 5) Linker Glanzstreifen (obere linke Viertelkreis-Fläche)
        Shape savedClip = g2.getClip();
        g2.setClip(new Ellipse2D.Double(ix, iy, id, id));
        int glowW = (int)(r * 0.5);
        int glowH = (int)(r * 0.55);
        GradientPaint shine = new GradientPaint(
            ix + (int)(r*0.12f), iy + (int)(r*0.12f), FColors.withAlpha(themeGlassHighlight, shineAlpha),
            ix + glowW, iy + glowH, new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fillOval(ix + (int)(r*0.10), iy + (int)(r*0.10), glowW, glowH);

        // 6) Innere Reflexion (kleine helle Ellipse oben links)
        g2.setColor(new Color(255, 255, 255, 55));
        int sr = Math.max(2, (int)(r * 0.22));
        g2.fillOval((int)(cx - r*0.45) - sr/2, (int)(cy - r*0.55) - sr/4, sr, sr/2);

        g2.setClip(savedClip);

        // 7) Hover-Glow (Area-Ring außen)
        if (st.glowAlpha > 0.01) {
            int glowAlphaInt = (int)(st.glowAlpha * 90);
            int glowR = (int)(r + 6);
            g2.setColor(FColors.withAlpha(themeGlassRim, glowAlphaInt));
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval((int)(cx - glowR), (int)(cy - glowR), glowR*2, glowR*2);

            // Zweite Glow-Schicht (Primärfarbe)
            g2.setColor(FColors.withAlpha(themePrimary, glowAlphaInt / 2));
            g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval((int)(cx-glowR-3), (int)(cy-glowR-3), (glowR+3)*2, (glowR+3)*2);
        }

        // 8) Text in der Blase
        if (labelInside && r > 16) {
            paintBubbleLabel(g2, item, cx, cy, r);
        }
    }

    private void paintBubbleLabel(Graphics2D g2, FBubbleItem item, double cx, double cy, double r) {
        FTheme t    = FTheme.getInstance();
        Font nameFont = t.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD,
            Math.max(9f, (float)(r * 0.28)));
        g2.setFont(nameFont);
        FontMetrics fm = g2.getFontMetrics();

        String name = item.getLabel();
        int nw      = fm.stringWidth(name);

        // Schatten
        g2.setColor(new Color(0, 0, 0, 120));
        g2.drawString(name, (int)(cx - nw / 2.0) + 1, (int)(cy + fm.getAscent() / 2.0) + 1);

        // Text
        g2.setColor(new Color(255, 255, 255, 220));
        g2.drawString(name, (int)(cx - nw / 2.0), (int)(cy + fm.getAscent() / 2.0));

        // Wert unter dem Label (wenn Blase groß genug)
        if (valueLabel && r > 30) {
            Font valFont = t.getFont(FFontRole.CAPTION).deriveFont(Math.max(8f, (float)(r * 0.20)));
            g2.setFont(valFont);
            FontMetrics vfm = g2.getFontMetrics();
            String valStr   = formatValue(item.getValue());
            int    vw       = vfm.stringWidth(valStr);
            int    labelH   = fm.getHeight();
            g2.setColor(new Color(255, 255, 255, 150));
            g2.drawString(valStr, (int)(cx - vw / 2.0), (int)(cy + fm.getAscent() / 2.0 + labelH * 0.85));
        }
    }

    /** Detailkarte — glasmorphe Karte, skaliert aus der Blase heraus. */
    private void paintPopup(Graphics2D g2, int idx) {
        if (idx >= states.size() || idx >= model.getItemCount()) return;
        BubbleState st   = states.get(idx);
        FBubbleItem item = model.getItem(idx);
        double      sc   = st.popupScale; // 0..1

        int cardW = 180;
        int cardH = 110;
        // Position: rechts der Blase, falls Platz vorhanden
        int cardX = (int)(st.x + st.radius + 10);
        int cardY = (int)(st.y - cardH / 2.0);
        // Rand-Clamp
        int pw = getWidth(); int ph = getHeight();
        if (cardX + cardW > pw - 8) cardX = (int)(st.x - st.radius - cardW - 10);
        if (cardY < 8)              cardY = 8;
        if (cardY + cardH > ph - 8) cardY = ph - cardH - 8;

        // Scale-Transform aus Blasen-Mitte
        AffineTransform saved = g2.getTransform();
        double pivX = st.x;
        double pivY = st.y;
        g2.translate(pivX, pivY);
        g2.scale(sc, sc);
        g2.translate(-pivX, -pivY);

        float alpha = (float)sc;

        // Schatten der Karte
        g2.setColor(new Color(0, 0, 0, (int)(60 * alpha)));
        g2.fillRoundRect(cardX + 3, cardY + 4, cardW, cardH, 14, 14);

        // Glasmorphe Karte
        g2.setColor(FColors.withAlpha(backgroundColor, (int)(220 * alpha)));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 14, 14);

        g2.setColor(FColors.withAlpha(themeGlassRim, (int)(140 * alpha)));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(cardX, cardY, cardW, cardH, 14, 14);

        // Farbstreifen links (Kategorie-Farbe)
        Color barColor = item.getColor() != null ? item.getColor() : themePrimary;
        g2.setColor(FColors.withAlpha(barColor, (int)(200 * alpha)));
        g2.fillRoundRect(cardX, cardY, 5, cardH, 4, 4);

        // Glanz oben
        GradientPaint shine = new GradientPaint(
            cardX, cardY, FColors.withAlpha(themeGlassHighlight, (int)(55*alpha)),
            cardX, cardY + cardH/3, new Color(255,255,255,0));
        g2.setPaint(shine);
        g2.fillRoundRect(cardX, cardY, cardW, cardH/3, 14, 14);

        // Text
        FTheme theme = FTheme.getInstance();
        int tx = cardX + 14;
        int ty = cardY + 22;

        g2.setFont(theme.getFont(FFontRole.BUTTON));
        g2.setColor(FColors.withAlpha(themeText, (int)(230 * alpha)));
        g2.drawString(item.getLabel(), tx, ty);

        g2.setFont(theme.getFont(FFontRole.CAPTION));
        g2.setColor(FColors.withAlpha(themeTextMuted, (int)(180 * alpha)));
        if (item.getCategory() != null && !item.getCategory().isEmpty()) {
            g2.drawString(item.getCategory(), tx, ty + 16);
            ty += 16;
        }

        // Wert
        g2.setFont(theme.getFont(FFontRole.TITLE));
        g2.setColor(FColors.withAlpha(barColor, (int)(220 * alpha)));
        g2.drawString(formatValue(item.getValue()), tx, ty + 28);

        // Linie
        g2.setColor(FColors.withAlpha(themeGlassRim, (int)(80 * alpha)));
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawLine(tx, ty + 36, cardX + cardW - 14, ty + 36);

        // Detail-Text
        if (item.getDetail() != null && !item.getDetail().isEmpty()) {
            g2.setFont(theme.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.withAlpha(themeTextMuted, (int)(160 * alpha)));
            // Einfacher Text-Wrap
            drawWrappedText(g2, item.getDetail(), tx, ty + 52, cardW - 20);
        }

        g2.setTransform(saved);
    }

    /** Einfacher manueller Text-Wrap ohne HTML-Renderer. */
    private void drawWrappedText(Graphics2D g2, String text, int x, int y, int maxW) {
        FontMetrics fm   = g2.getFontMetrics();
        String[]    words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int lineY = y;
        for (String word : words) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g2.drawString(line.toString(), x, lineY);
                lineY += fm.getHeight();
                line = new StringBuilder(word);
                if (lineY > y + fm.getHeight() * 2) break; // max 2 Zeilen
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) g2.drawString(line.toString(), x, lineY);
    }

    // =========================================================
    //  Farb-Utilities
    // =========================================================

    private static final Color[] CATEGORY_PALETTE = {
        new Color(0x00B5AD), // Türkis
        new Color(0xFF6B6B), // Korall
        new Color(0xFFD166), // Gelb
        new Color(0x06D6A0), // Mint
        new Color(0x9B59B6), // Lila
        new Color(0xE67E22), // Orange
        new Color(0x3498DB), // Blau
        new Color(0xE91E63), // Pink
    };

    /** Liefert eine stabile Farbe aus der Palette, basierend auf Kategorie-Hash oder Index. */
    private Color categoryColor(String category, int fallbackIdx) {
        if (category != null && !category.isEmpty()) {
            int hash = Math.abs(category.hashCode());
            return CATEGORY_PALETTE[hash % CATEGORY_PALETTE.length];
        }
        return CATEGORY_PALETTE[fallbackIdx % CATEGORY_PALETTE.length];
    }

    private String formatValue(double v) {
        if (v == Math.floor(v) && !Double.isInfinite(v)) return String.valueOf((long)v);
        return String.format("%.1f", v);
    }

    // =========================================================
    //  Theme
    // =========================================================

    private void syncTheme(FTheme t) {
        backgroundColor    = t.getBackground();
        themePrimary       = t.getPrimary();
        themeAccent        = t.getAccent();
        themeText          = t.getText();
        themeTextMuted     = t.getTextMuted();
        themeGlassRim      = t.getGlassRim();
        themeGlassBody     = t.getGlassBody();
        themeGlassHighlight= t.getGlassHighlight();
        repaint();
    }

    @Override public void addNotify() {
        super.addNotify();
        FTheme theme = FTheme.getInstance();
        theme.addThemeListener(themeListener);
        syncTheme(theme);
        rebuildAttractors();
        ensureRunning();
    }

    @Override public void removeNotify() {
        super.removeNotify();
        FTheme.getInstance().removeThemeListener(themeListener);
        physicsTimer.stop();
    }

    /** Für Headless-Tests: Theme-Farben manuell laden. */
    public void syncThemeForTest() {
        syncTheme(FTheme.getInstance());
    }

    // =========================================================
    //  Listener
    // =========================================================

    public void addBubbleChamberListener(FBubbleChamberListener l) {
        if (l != null) listeners.add(l);
    }
    public void removeBubbleChamberListener(FBubbleChamberListener l) {
        listeners.remove(l);
    }

    // =========================================================
    //  Test-Hooks
    // =========================================================

    /** Simuliert einen Klick auf Blase {@code idx} (für Headless-Tests). */
    public void simulateClickForTest(int idx) {
        if (idx >= 0 && idx < states.size()) {
            togglePopup(idx);
        }
    }

    /** Lässt den Timer N Ticks laufen (für Headless-Tests). */
    public void advanceForTest(int ticks) {
        for (int i = 0; i < ticks; i++) tick();
    }

    // =========================================================
    //  JavaBean-Properties
    // =========================================================

    public Color getBackgroundColor()              { return backgroundColor; }
    public void  setBackgroundColor(Color c)       { backgroundColor = c; repaint(); }

    public int  getMinRadius()                     { return minRadius; }
    public void setMinRadius(int r)                { minRadius = Math.max(8, r); recalcTargetRadii(); ensureRunning(); }

    public int  getMaxRadius()                     { return maxRadius; }
    public void setMaxRadius(int r)                { maxRadius = Math.max(minRadius + 1, r); recalcTargetRadii(); ensureRunning(); }

    public double getGravity()                     { return gravity; }
    public void   setGravity(double g)             { gravity = g; }

    public double getRestitution()                 { return restitution; }
    public void   setRestitution(double r)         { restitution = Math.max(0.0, Math.min(1.0, r)); }

    public double getDamping()                     { return damping; }
    public void   setDamping(double d)             { damping = Math.max(0.5, Math.min(0.99, d)); }

    public double getHoverRepel()                  { return hoverRepel; }
    public void   setHoverRepel(double r)          { hoverRepel = r; }

    public double getHoverRepelRadius()            { return hoverRepelRadius; }
    public void   setHoverRepelRadius(double r)    { hoverRepelRadius = r; }

    public float  getRimWidth()                    { return rimWidth; }
    public void   setRimWidth(float w)             { rimWidth = w; repaint(); }

    public int    getRimAlpha()                    { return rimAlpha; }
    public void   setRimAlpha(int a)               { rimAlpha = a; repaint(); }

    public int    getBodyAlpha()                   { return bodyAlpha; }
    public void   setBodyAlpha(int a)              { bodyAlpha = a; repaint(); }

    public int    getShineAlpha()                  { return shineAlpha; }
    public void   setShineAlpha(int a)             { shineAlpha = a; repaint(); }

    public int    getShadowLayers()                { return shadowLayers; }
    public void   setShadowLayers(int n)           { shadowLayers = Math.max(1, n); repaint(); }

    public double getPopupSpeed()                  { return popupSpeed; }
    public void   setPopupSpeed(double s)          { popupSpeed = Math.max(0.02, Math.min(0.5, s)); }

    public FBubbleLayout getBubbleLayout()               { return layout; }
    public void          setBubbleLayout(FBubbleLayout l){ layout = l; rebuildAttractors(); ensureRunning(); }

    public boolean isLabelInside()                 { return labelInside; }
    public void    setLabelInside(boolean b)       { labelInside = b; repaint(); }

    public boolean isValueLabel()                  { return valueLabel; }
    public void    setValueLabel(boolean b)        { valueLabel = b; repaint(); }

    public boolean isTrailEnabled()                { return trailEnabled; }
    public void    setTrailEnabled(boolean b)      { trailEnabled = b; }
}
