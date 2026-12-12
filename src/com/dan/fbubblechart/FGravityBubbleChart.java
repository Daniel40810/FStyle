package com.dan.fbubblechart;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.*;

/**
 * FGravityBubbleChart — a physics-driven bubble chart.
 * <p>
 * Each {@link FBubbleEntry} becomes a floating glass bubble whose radius
 * encodes its value. Bubbles repel on contact (elastic collision), drift
 * with light damping, and same-group bubbles attract into organic clusters
 * (force-directed). Mouse hover creates a gravity well; drag creates a
 * shockwave that pushes bubbles away; hovering a bubble reveals a glass
 * detail popup painted on the canvas.
 * </p>
 * <p>
 * Part of the F-Style (ReagenzglasBar / Laboratory Dark) component library.
 * Renders exclusively from an {@link FGravityBubbleChartModel}.
 * </p>
 *
 * @author com.dan
 */
public class FGravityBubbleChart extends JPanel {

    // ── Defaults ─────────────────────────────────────────────────
    private static final int PREF_W = 720;
    private static final int PREF_H = 480;

    // ── Model ────────────────────────────────────────────────────
    private FGravityBubbleChartModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent evt) {
            syncBubbles();
            ensureRunning();
        }
    };

    // ── Physics tuning (bean properties) ─────────────────────────
    private float clusterStrength   = 0.010f;  // same-group attraction
    private float repulsion         = 0.9f;    // collision push
    private float centerGravity     = 0.0016f; // pull toward center
    private float damping           = 0.94f;   // velocity decay
    private float jitter            = 0.03f;   // brownian motion
    private float mouseAttraction   = 0.05f;   // hover gravity well
    private int   minRadius         = 22;
    private int   maxRadius         = 74;
    private int   particlesPerBubble= 6;
    private boolean showLabels      = true;
    private boolean showParticles   = true;
    private boolean clusterAttraction = true;
    private boolean animated        = true;

    // ── Colors ───────────────────────────────────────────────────
    private Color backgroundFill = new Color(0x10, 0x12, 0x1C);
    private Color glassRim       = new Color(180, 225, 255, 150);
    private Color labelColor     = new Color(0xEA, 0xFB, 0xFF);

    // ── State ────────────────────────────────────────────────────
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final Map<FBubbleEntry, Bubble> byEntry = new IdentityHashMap<FBubbleEntry, Bubble>();
    private final Random rng = new Random(42);
    private Timer timer;

    private int mouseX = -1, mouseY = -1;
    private boolean mouseInside = false;
    private boolean dragging = false;
    private int lastDragX, lastDragY;
    private Bubble hovered = null;
    private long tickCount = 0;

    // ── Auswahl ──────────────────────────────────────────────────
    private int[] selected = new int[0];          // Indizes der gewählten Einträge im Model
    private float unselectedAlpha = 0.42f;        // so blass stehen die übrigen neben einer Auswahl
    private int pressX, pressY;
    private final List<FGravityBubbleChartListener> listeners = new ArrayList<FGravityBubbleChartListener>();

    // ════════════════════════════════════════════════════════════
    //  CONSTRUCTION
    // ════════════════════════════════════════════════════════════

    public FGravityBubbleChart() {
        this(new DefaultFGravityBubbleChartModel());
    }

    public FGravityBubbleChart(FGravityBubbleChartModel model) {
        setOpaque(true);
        setBackground(backgroundFill);
        setPreferredSize(new Dimension(PREF_W, PREF_H));
        setModel(model);
        initTimer();
        initMouse();
    }

    public void setModel(FGravityBubbleChartModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(modelListener);
        syncBubbles();
        ensureRunning();
        repaint();
    }

    public FGravityBubbleChartModel getModel() { return model; }

    private void initTimer() {
        timer = new Timer(16, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                tick();
                repaint();
            }
        });
        timer.setCoalesce(true);
        if (animated) timer.start();
    }

    private void initMouse() {
        MouseAdapter ma = new MouseAdapter() {
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
                updateHover();
                ensureRunning();
            }
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastDragX;
                int dy = e.getY() - lastDragY;
                applyShockwave(e.getX(), e.getY(), dx, dy);
                lastDragX = e.getX(); lastDragY = e.getY();
                mouseX = e.getX(); mouseY = e.getY();
                ensureRunning();
            }
            public void mousePressed(MouseEvent e) {
                dragging = true;
                lastDragX = e.getX(); lastDragY = e.getY();
                pressX = e.getX(); pressY = e.getY();
            }
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                // ein Klick ist ein Loslassen fast an derselben Stelle; alles andere war ein Stoß
                if (Math.abs(e.getX() - pressX) <= 3 && Math.abs(e.getY() - pressY) <= 3) {
                    handleClick(e.getX(), e.getY());
                }
            }
            public void mouseEntered(MouseEvent e) { mouseInside = true; ensureRunning(); }
            public void mouseExited(MouseEvent e) {
                mouseInside = false; mouseX = -1; mouseY = -1; hovered = null;
            }
        };
        addMouseMotionListener(ma);
        addMouseListener(ma);
    }

    private void ensureRunning() {
        if (animated && timer != null && !timer.isRunning()) timer.start();
    }

    // ════════════════════════════════════════════════════════════
    //  AUSWAHL
    // ════════════════════════════════════════════════════════════

    private Bubble bubbleAt(int x, int y) {
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            if (b.imploding) continue;
            float dx = x - b.x, dy = y - b.y;
            if (dx * dx + dy * dy <= b.radius * b.radius) return b;
        }
        return null;
    }

    private int indexOf(Bubble b) {
        if (b == null || model == null) return -1;
        List<FBubbleEntry> entries = model.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i) == b.entry) return i;
        }
        return -1;
    }

    private Bubble bubbleOf(int index) {
        if (model == null || index < 0 || index >= model.getEntryCount()) return null;
        return byEntry.get(model.getEntry(index));
    }

    private void handleClick(int x, int y) {
        int hit = indexOf(bubbleAt(x, y));
        selected = hit < 0 ? new int[0] : new int[] { hit };
        repaint();
        for (FGravityBubbleChartListener l : new ArrayList<FGravityBubbleChartListener>(listeners)) {
            l.bubbleSelected(this, hit);
        }
    }

    private boolean isSelected(Bubble b) {
        if (selected.length == 0) return false;
        int i = indexOf(b);
        for (int s : selected) {
            if (s == i) return true;
        }
        return false;
    }

    /** Der erste gewählte Eintrag oder -1. */
    public int getSelectedIndex() {
        return selected.length == 0 ? -1 : selected[0];
    }

    /** Alle gewählten Einträge (Indizes im Model). */
    public int[] getSelectedIndices() {
        return selected.clone();
    }

    /**
     * Hebt Blasen hervor (ohne Angabe: keine), ohne die Zuhörer zu rufen.
     * Mehrere zugleich sind möglich, etwa alle Blasen einer Zeile.
     */
    public void setSelectedIndices(int... indices) {
        int n = model == null ? 0 : model.getEntryCount();
        int[] keep = new int[indices == null ? 0 : indices.length];
        int len = 0;
        for (int i = 0; indices != null && i < indices.length; i++) {
            if (indices[i] >= 0 && indices[i] < n) keep[len++] = indices[i];
        }
        selected = java.util.Arrays.copyOf(keep, len);
        repaint();
    }

    public void addFGravityBubbleChartListener(FGravityBubbleChartListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public void removeFGravityBubbleChartListener(FGravityBubbleChartListener l) {
        listeners.remove(l);
    }

    /** Wo die Blase eines Eintrags gerade schwebt, oder {@code null}, wenn es sie (noch) nicht gibt. */
    public Point getBubbleCenter(int index) {
        Bubble b = bubbleOf(index);
        return b == null ? null : new Point(Math.round(b.x), Math.round(b.y));
    }

    /** Der Radius, den die Blase eines Eintrags gerade hat; 0, wenn es sie nicht gibt. */
    public float getBubbleRadius(int index) {
        Bubble b = bubbleOf(index);
        return b == null ? 0f : b.radius;
    }

    /** Test-Hook: derselbe Weg wie ein Mausklick. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    /**
     * Beendet das Aufblasen sofort und lässt die Blasen sich setzen: Alle
     * stehen in voller Größe, die Physik läuft ein paar hundert Schritte
     * vor. Gedacht für den Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext();) {
            Bubble b = it.next();
            if (b.imploding) {
                byEntry.remove(b.entry);
                it.remove();
                continue;
            }
            b.spawnProgress = 1f;
            b.radius = b.targetRadius;
        }
        boolean wasInside = mouseInside;
        mouseInside = false;
        boolean running = timer != null && timer.isRunning();
        for (int i = 0; i < 360; i++) tick();
        mouseInside = wasInside;
        if (running && timer != null && !timer.isRunning()) timer.start();
        repaint();
    }

    // ════════════════════════════════════════════════════════════
    //  BUBBLE SYNC (model → physics objects)
    // ════════════════════════════════════════════════════════════

    private void syncBubbles() {
        if (model == null) return;
        int w = getWidth() > 0 ? getWidth() : PREF_W;
        int h = getHeight() > 0 ? getHeight() : PREF_H;

        // Mark all existing as candidates for removal
        for (Bubble b : bubbles) b.stillPresent = false;

        double maxVal = model.getMaxValue();
        List<FBubbleEntry> entries = model.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            FBubbleEntry entry = entries.get(i);
            Bubble b = byEntry.get(entry);
            if (b == null) {
                // New bubble — spawn near center with a small "pop"
                b = new Bubble(entry);
                b.x = w / 2f + (rng.nextFloat() - 0.5f) * w * 0.3f;
                b.y = h / 2f + (rng.nextFloat() - 0.5f) * h * 0.3f;
                b.vx = (rng.nextFloat() - 0.5f) * 3f;
                b.vy = (rng.nextFloat() - 0.5f) * 3f;
                b.spawnProgress = 0f;
                initParticles(b);
                bubbles.add(b);
                byEntry.put(entry, b);
            }
            b.stillPresent = true;
            b.imploding = false;
            // Target radius from value
            double norm = maxVal > 0 ? entry.getValue() / maxVal : 0.5;
            norm = Math.sqrt(Math.max(0, Math.min(1, norm))); // area-proportional feel
            b.targetRadius = (float)(minRadius + (maxRadius - minRadius) * norm);
        }

        // Any bubble whose entry vanished → implode
        for (Bubble b : bubbles) {
            if (!b.stillPresent) b.imploding = true;
        }
    }

    private void initParticles(Bubble b) {
        b.particles.clear();
        int n = particlesPerBubble;
        for (int i = 0; i < n; i++) {
            Particle p = new Particle();
            p.angle = rng.nextFloat() * (float)(Math.PI * 2);
            p.dist = rng.nextFloat();
            p.speed = 0.005f + rng.nextFloat() * 0.02f;
            p.size = 1.2f + rng.nextFloat() * 2.2f;
            p.phase = rng.nextFloat() * (float)(Math.PI * 2);
            b.particles.add(p);
        }
    }

    // ════════════════════════════════════════════════════════════
    //  PHYSICS
    // ════════════════════════════════════════════════════════════

    private void tick() {
        tickCount++;
        int w = getWidth(), h = getHeight();
        if (w < 20 || h < 20) return;

        boolean anyMoving = false;

        // 1. Spawn / implode animation
        Iterator<Bubble> it = bubbles.iterator();
        while (it.hasNext()) {
            Bubble b = it.next();
            if (b.imploding) {
                b.spawnProgress -= 0.06f;
                if (b.spawnProgress <= 0f) {
                    byEntry.remove(b.entry);
                    it.remove();
                    continue;
                }
                anyMoving = true;
            } else if (b.spawnProgress < 1f) {
                b.spawnProgress += (1f - b.spawnProgress) * 0.12f + 0.01f;
                if (b.spawnProgress > 0.999f) b.spawnProgress = 1f;
                else anyMoving = true;
            }
            // Radius easing
            float dr = b.targetRadius - b.radius;
            if (Math.abs(dr) > 0.1f) { b.radius += dr * 0.1f; anyMoving = true; }
            else b.radius = b.targetRadius;
        }

        // 2. Forces
        float cx = w / 2f, cy = h / 2f;
        for (Bubble b : bubbles) {
            if (b.imploding) continue;

            // Center gravity (keeps cluster on screen)
            b.vx += (cx - b.x) * centerGravity;
            b.vy += (cy - b.y) * centerGravity;

            // Brownian jitter
            b.vx += (rng.nextFloat() - 0.5f) * jitter;
            b.vy += (rng.nextFloat() - 0.5f) * jitter;

            // Mouse gravity well (hover attracts)
            if (mouseInside && !dragging && mouseX >= 0) {
                float dx = mouseX - b.x, dy = mouseY - b.y;
                float dist = (float)Math.sqrt(dx * dx + dy * dy) + 1f;
                if (dist < 260f) {
                    float f = mouseAttraction * (1f - dist / 260f);
                    b.vx += (dx / dist) * f;
                    b.vy += (dy / dist) * f;
                }
            }
        }

        // 3. Cluster attraction (same group) + pairwise collision
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble a = bubbles.get(i);
            if (a.imploding) continue;
            for (int j = i + 1; j < bubbles.size(); j++) {
                Bubble b = bubbles.get(j);
                if (b.imploding) continue;

                float dx = b.x - a.x, dy = b.y - a.y;
                float dist = (float)Math.sqrt(dx * dx + dy * dy);
                if (dist < 0.001f) { dx = 0.1f; dy = 0.1f; dist = 0.14f; }
                float nx = dx / dist, ny = dy / dist;
                float sumR = a.radius + b.radius;

                // Same-group spring attraction toward comfortable spacing
                if (clusterAttraction && a.entry.groupKey().equals(b.entry.groupKey())) {
                    float rest = sumR * 1.15f;
                    float stretch = dist - rest;
                    float f = clusterStrength * stretch * 0.02f;
                    a.vx += nx * f; a.vy += ny * f;
                    b.vx -= nx * f; b.vy -= ny * f;
                }

                // Collision — elastic-ish separation
                float overlap = sumR - dist;
                if (overlap > 0) {
                    float push = overlap * 0.5f * repulsion;
                    // Positional correction (weighted by radius = "mass")
                    float ma = b.radius / sumR;   // a moves proportional to b's size
                    float mb = a.radius / sumR;
                    a.x -= nx * push * ma; a.y -= ny * push * ma;
                    b.x += nx * push * mb; b.y += ny * push * mb;
                    // Velocity exchange along normal (impulse)
                    float rvx = b.vx - a.vx, rvy = b.vy - a.vy;
                    float vn = rvx * nx + rvy * ny;
                    if (vn < 0) {
                        float imp = -(1.4f) * vn / 2f;
                        a.vx -= nx * imp; a.vy -= ny * imp;
                        b.vx += nx * imp; b.vy += ny * imp;
                    }
                    anyMoving = true;
                }
            }
        }

        // 4. Integrate + walls + damping
        for (Bubble b : bubbles) {
            if (b.imploding) continue;
            b.vx *= damping;
            b.vy *= damping;
            // clamp velocity
            float maxV = 14f;
            float sp = (float)Math.sqrt(b.vx*b.vx + b.vy*b.vy);
            if (sp > maxV) { b.vx = b.vx / sp * maxV; b.vy = b.vy / sp * maxV; }

            b.x += b.vx;
            b.y += b.vy;

            float r = b.radius;
            if (b.x < r)     { b.x = r;     b.vx = Math.abs(b.vx) * 0.6f; }
            if (b.x > w - r) { b.x = w - r; b.vx = -Math.abs(b.vx) * 0.6f; }
            if (b.y < r)     { b.y = r;     b.vy = Math.abs(b.vy) * 0.6f; }
            if (b.y > h - r) { b.y = h - r; b.vy = -Math.abs(b.vy) * 0.6f; }

            if (Math.abs(b.vx) > 0.05f || Math.abs(b.vy) > 0.05f) anyMoving = true;

            // Particles drift inside
            if (showParticles) {
                for (Particle p : b.particles) {
                    p.angle += p.speed;
                    p.phase += 0.04f;
                    p.dist += (float)Math.sin(p.phase) * 0.003f;
                    if (p.dist > 0.92f) p.dist = 0.92f;
                    if (p.dist < 0.05f) p.dist = 0.05f;
                }
            }
        }

        // Keep animating if mouse present (hover well / particles); else settle
        if (!anyMoving && !mouseInside && !dragging) {
            boolean particlesActive = showParticles && !bubbles.isEmpty();
            if (!particlesActive) timer.stop();
        }
    }

    private void applyShockwave(int px, int py, int dvx, int dvy) {
        for (Bubble b : bubbles) {
            if (b.imploding) continue;
            float dx = b.x - px, dy = b.y - py;
            float dist = (float)Math.sqrt(dx * dx + dy * dy) + 1f;
            if (dist < 140f) {
                float f = (1f - dist / 140f) * 2.2f;
                b.vx += (dx / dist) * f + dvx * 0.10f;
                b.vy += (dy / dist) * f + dvy * 0.10f;
            }
        }
    }

    private void updateHover() {
        hovered = null;
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            if (b.imploding) continue;
            float dx = mouseX - b.x, dy = mouseY - b.y;
            if (dx * dx + dy * dy <= b.radius * b.radius) {
                hovered = b;
                break;
            }
        }
    }

    // ════════════════════════════════════════════════════════════
    //  PAINTING
    // ════════════════════════════════════════════════════════════

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth(), h = getHeight();

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        // Background vignette
        paintBackground(g2, w, h);

        // Mouse gravity-well indicator
        if (mouseInside && !dragging && mouseX >= 0 && hovered == null) {
            paintGravityWell(g2);
        }

        // Bubbles (draw imploding last isn't needed; draw all)
        for (Bubble b : bubbles) {
            paintBubble(g2, b);
        }

        // Hover popup on top
        if (hovered != null && !hovered.imploding) {
            paintPopup(g2, hovered, w, h);
        }

        g2.dispose();
    }

    private void paintBackground(Graphics2D g2, int w, int h) {
        g2.setColor(backgroundFill);
        g2.fillRect(0, 0, w, h);
        RadialGradientPaint vign = new RadialGradientPaint(
            new Point(w / 2, h / 2), Math.max(w, h) * 0.7f,
            new float[]{0f, 1f},
            new Color[]{ new Color(0x1A, 0x1E, 0x2C, 0), new Color(0, 0, 0, 90) }
        );
        g2.setPaint(vign);
        g2.fillRect(0, 0, w, h);
    }

    private void paintGravityWell(Graphics2D g2) {
        float pulse = 0.6f + 0.4f * (float)Math.sin(tickCount * 0.08);
        for (int ring = 3; ring >= 1; ring--) {
            int rad = 22 + ring * 16;
            int alpha = (int)(18 * pulse);
            g2.setColor(new Color(0x00, 0xB5, 0xAD, alpha));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(mouseX - rad, mouseY - rad, rad * 2, rad * 2);
        }
    }

    private void paintBubble(Graphics2D g2, Bubble b) {
        float prog = clamp01(b.spawnProgress);
        if (prog <= 0.001f) return;

        // Ease spawn: overshoot then settle
        float scale = b.imploding ? prog : easeOutBack(prog);
        float r = b.radius * scale;
        if (r < 1f) return;

        float bx = b.x, by = b.y;
        Color top = b.entry.resolveTop();
        Color bottom = b.entry.resolveBottom();

        boolean isHover = (b == hovered);
        boolean isChosen = isSelected(b);
        Composite beforeBubble = g2.getComposite();
        if (selected.length > 0 && !isChosen && !isHover) {
            // neben einer Auswahl treten die übrigen zurück
            g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0.05f, Math.min(1f, unselectedAlpha))));
        }

        // 1. Soft outer glow
        float glowAlpha = (isHover ? 0.55f : 0.28f) * prog;
        float glowR = r * (isHover ? 1.55f : 1.32f);
        RadialGradientPaint glow = new RadialGradientPaint(
            new Point2D.Float(bx, by), glowR,
            new float[]{0f, 0.6f, 1f},
            new Color[]{
                withAlpha(top, (int)(90 * glowAlpha)),
                withAlpha(top, (int)(40 * glowAlpha)),
                withAlpha(top, 0)
            }
        );
        Composite oldC = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, glowAlpha + 0.35f)));
        g2.setPaint(glow);
        g2.fill(new Ellipse2D.Float(bx - glowR, by - glowR, glowR * 2, glowR * 2));
        g2.setComposite(oldC);

        Ellipse2D.Float body = new Ellipse2D.Float(bx - r, by - r, r * 2, r * 2);

        // 2. Liquid gradient fill (vertical top→bottom)
        GradientPaint liquid = new GradientPaint(
            bx, by - r, top,
            bx, by + r, bottom
        );
        g2.setPaint(liquid);
        g2.fill(body);

        // 3. Radial depth shading (darker at edges → 3D sphere)
        RadialGradientPaint depth = new RadialGradientPaint(
            new Point2D.Float(bx - r * 0.3f, by - r * 0.35f), r * 1.35f,
            new float[]{0f, 0.55f, 1f},
            new Color[]{
                new Color(255, 255, 255, 60),
                new Color(255, 255, 255, 0),
                new Color(0, 0, 0, 90)
            }
        );
        g2.setPaint(depth);
        g2.fill(body);

        // 4. Inner particles (clipped to bubble)
        if (showParticles && r > 14) {
            Shape oldClip = g2.getClip();
            g2.setClip(body);
            for (Particle p : b.particles) {
                float px = bx + (float)Math.cos(p.angle) * p.dist * r * 0.85f;
                float py = by + (float)Math.sin(p.angle) * p.dist * r * 0.85f;
                float pr = p.size * scale;
                float twinkle = 0.5f + 0.5f * (float)Math.sin(p.phase);
                g2.setColor(new Color(255, 255, 255, (int)(110 * twinkle * prog)));
                g2.fill(new Ellipse2D.Float(px - pr, py - pr, pr * 2, pr * 2));
            }
            g2.setClip(oldClip);
        }

        // 5. Glass rim
        g2.setColor(withAlpha(glassRim, (int)(glassRim.getAlpha() * prog)));
        g2.setStroke(new BasicStroke(Math.max(1f, r * 0.035f)));
        g2.draw(body);

        // 6. Specular highlight (top-left shine)
        float hlR = r * 0.42f;
        float hlX = bx - r * 0.34f;
        float hlY = by - r * 0.40f;
        RadialGradientPaint shine = new RadialGradientPaint(
            new Point2D.Float(hlX, hlY), hlR,
            new float[]{0f, 1f},
            new Color[]{ new Color(255, 255, 255, (int)(180 * prog)), new Color(255, 255, 255, 0) }
        );
        g2.setPaint(shine);
        g2.fill(new Ellipse2D.Float(hlX - hlR, hlY - hlR, hlR * 2, hlR * 2));

        // Tiny crisp glint
        float glR = r * 0.10f;
        g2.setColor(new Color(255, 255, 255, (int)(220 * prog)));
        g2.fill(new Ellipse2D.Float(hlX - glR, hlY - glR, glR * 2, glR * 2));

        // 7. Label (if big enough)
        if (showLabels && r > 26 && !b.imploding) {
            paintLabel(g2, b, bx, by, r, prog);
        }

        // 8. Auswahl: ein heller Ring mit etwas Abstand
        if (isChosen) {
            float rr = r + Math.max(3f, r * 0.10f);
            g2.setColor(new Color(255, 255, 255, (int)(235 * prog)));
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new Ellipse2D.Float(bx - rr, by - rr, rr * 2, rr * 2));
            g2.setColor(withAlpha(top, (int)(150 * prog)));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new Ellipse2D.Float(bx - rr - 3f, by - rr - 3f, rr * 2 + 6f, rr * 2 + 6f));
        }
        g2.setComposite(beforeBubble);
    }

    private void paintLabel(Graphics2D g2, Bubble b, float bx, float by, float r, float prog) {
        String label = b.entry.getLabel();
        Font base = getFont() != null ? getFont() : new Font("Segoe UI", Font.PLAIN, 12);
        float fontSize = Math.max(10f, Math.min(18f, r * 0.30f));
        Font f = base.deriveFont(Font.BOLD, fontSize);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(label);

        // Truncate if too wide
        String draw = label;
        if (tw > r * 1.8f) {
            while (draw.length() > 1 && fm.stringWidth(draw + "…") > r * 1.8f) {
                draw = draw.substring(0, draw.length() - 1);
            }
            draw = draw + "…";
            tw = fm.stringWidth(draw);
        }

        int tx = (int)(bx - tw / 2f);
        int ty = (int)(by + fontSize * 0.34f);

        // Value line
        String valStr = formatValue(b.entry.getValue());
        Font vf = base.deriveFont(Font.PLAIN, Math.max(9f, fontSize * 0.72f));

        int alpha = (int)(255 * prog);
        // Text shadow
        g2.setColor(new Color(0, 0, 0, (int)(150 * prog)));
        g2.drawString(draw, tx + 1, ty + 1);
        // Text
        g2.setColor(withAlpha(labelColor, alpha));
        g2.drawString(draw, tx, ty);

        if (r > 40) {
            g2.setFont(vf);
            FontMetrics vfm = g2.getFontMetrics();
            int vw = vfm.stringWidth(valStr);
            int vx = (int)(bx - vw / 2f);
            int vy = (int)(ty + fontSize * 0.95f);
            g2.setColor(new Color(0, 0, 0, (int)(120 * prog)));
            g2.drawString(valStr, vx + 1, vy + 1);
            g2.setColor(new Color(255, 255, 255, (int)(190 * prog)));
            g2.drawString(valStr, vx, vy);
        }
    }

    private void paintPopup(Graphics2D g2, Bubble b, int w, int h) {
        String title = b.entry.getLabel();
        String line1 = "Wert: " + formatValue(b.entry.getValue());
        String line2 = b.entry.getGroup() != null ? b.entry.getGroup()
                     : b.entry.getCategory() != null
                     ? "Kategorie: " + b.entry.getCategory().getLabel()
                     : "Freie Farbe";

        Font tf = new Font("Segoe UI", Font.BOLD, 13);
        Font bf = new Font("Segoe UI", Font.PLAIN, 12);
        g2.setFont(tf);
        FontMetrics tfm = g2.getFontMetrics();
        g2.setFont(bf);
        FontMetrics bfm = g2.getFontMetrics();

        int padX = 12, padY = 9, gap = 4;
        int contentW = Math.max(tfm.stringWidth(title),
                       Math.max(bfm.stringWidth(line1), bfm.stringWidth(line2)));
        int boxW = contentW + padX * 2;
        int boxH = tfm.getHeight() + bfm.getHeight() * 2 + gap * 2 + padY * 2;

        int bx = (int)(b.x + b.radius * 0.7f);
        int by = (int)(b.y - b.radius * 0.7f - boxH);
        // Clamp to bounds
        if (bx + boxW > w - 6) bx = w - 6 - boxW;
        if (bx < 6) bx = 6;
        if (by < 6) by = (int)(b.y + b.radius * 0.7f);
        if (by + boxH > h - 6) by = h - 6 - boxH;

        // Shadow
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 12 + i * 6));
            g2.fill(new RoundRectangle2D.Float(bx - i, by + i, boxW, boxH, 14, 14));
        }
        // Glass body
        RoundRectangle2D box = new RoundRectangle2D.Float(bx, by, boxW, boxH, 14, 14);
        g2.setColor(new Color(0x18, 0x1D, 0x2A, 235));
        g2.fill(box);
        // Accent stripe = category color
        g2.setColor(b.entry.resolveTop());
        g2.fill(new RoundRectangle2D.Float(bx, by, 4, boxH, 4, 4));
        // Rim
        g2.setColor(withAlpha(glassRim, 120));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(box);
        // Top shine
        Shape oldClip = g2.getClip();
        g2.setClip(box);
        g2.setPaint(new GradientPaint(bx, by, new Color(255,255,255,30), bx, by + boxH * 0.5f, new Color(255,255,255,0)));
        g2.fillRect(bx, by, boxW, boxH / 2);
        g2.setClip(oldClip);

        // Text
        int tx = bx + padX;
        int ty = by + padY + tfm.getAscent();
        g2.setFont(tf);
        g2.setColor(labelColor);
        g2.drawString(title, tx, ty);
        g2.setFont(bf);
        g2.setColor(new Color(0xB8, 0xC6, 0xD6));
        ty += gap + bfm.getHeight();
        g2.drawString(line1, tx, ty);
        ty += gap + bfm.getHeight();
        g2.drawString(line2, tx, ty);
    }

    // ── helpers ──────────────────────────────────────────────────

    private static String formatValue(double v) {
        if (v == Math.floor(v) && !Double.isInfinite(v)) return String.valueOf((long) v);
        return String.format("%.1f", v);
    }

    private static Color withAlpha(Color c, int a) {
        a = Math.max(0, Math.min(255, a));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static float easeOutBack(float t) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        float p = t - 1f;
        return 1f + c3 * p * p * p + c1 * p * p;
    }

    // ════════════════════════════════════════════════════════════
    //  BEAN PROPERTIES
    // ════════════════════════════════════════════════════════════

    public float getClusterStrength() { return clusterStrength; }
    public void setClusterStrength(float v) { clusterStrength = Math.max(0, Math.min(0.1f, v)); ensureRunning(); }

    public float getRepulsion() { return repulsion; }
    public void setRepulsion(float v) { repulsion = Math.max(0.1f, Math.min(2f, v)); }

    public float getCenterGravity() { return centerGravity; }
    public void setCenterGravity(float v) { centerGravity = Math.max(0, Math.min(0.02f, v)); ensureRunning(); }

    public float getDamping() { return damping; }
    public void setDamping(float v) { damping = Math.max(0.7f, Math.min(0.995f, v)); }

    public float getJitter() { return jitter; }
    public void setJitter(float v) { jitter = Math.max(0, Math.min(0.5f, v)); }

    public float getMouseAttraction() { return mouseAttraction; }
    public void setMouseAttraction(float v) { mouseAttraction = Math.max(0, Math.min(0.4f, v)); }

    public int getMinRadius() { return minRadius; }
    public void setMinRadius(int v) { minRadius = Math.max(6, Math.min(v, maxRadius - 4)); syncBubbles(); ensureRunning(); }

    public int getMaxRadius() { return maxRadius; }
    public void setMaxRadius(int v) { maxRadius = Math.max(minRadius + 4, Math.min(200, v)); syncBubbles(); ensureRunning(); }

    public int getParticlesPerBubble() { return particlesPerBubble; }
    public void setParticlesPerBubble(int v) {
        particlesPerBubble = Math.max(0, Math.min(30, v));
        for (Bubble b : bubbles) initParticles(b);
        repaint();
    }

    /** So blass (0.05 bis 1) stehen die nicht gewählten Blasen neben einer Auswahl. */
    public float getUnselectedAlpha() { return unselectedAlpha; }
    public void setUnselectedAlpha(float v) { unselectedAlpha = Math.max(0.05f, Math.min(1f, v)); repaint(); }

    public boolean isShowLabels() { return showLabels; }
    public void setShowLabels(boolean b) { showLabels = b; repaint(); }

    public boolean isShowParticles() { return showParticles; }
    public void setShowParticles(boolean b) { showParticles = b; ensureRunning(); repaint(); }

    public boolean isClusterAttraction() { return clusterAttraction; }
    public void setClusterAttraction(boolean b) { clusterAttraction = b; ensureRunning(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) ensureRunning();
        else if (timer != null) timer.stop();
    }

    public Color getBackgroundFill() { return backgroundFill; }
    public void setBackgroundFill(Color c) { backgroundFill = c; setBackground(c); repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { glassRim = c; repaint(); }

    public Color getLabelColor() { return labelColor; }
    public void setLabelColor(Color c) { labelColor = c; repaint(); }

    // ════════════════════════════════════════════════════════════
    //  LIFECYCLE
    // ════════════════════════════════════════════════════════════

    @Override
    public void addNotify() {
        super.addNotify();
        syncBubbles();
        if (animated) ensureRunning();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        if (timer != null) timer.stop();
    }

    // ════════════════════════════════════════════════════════════
    //  INNER CLASSES
    // ════════════════════════════════════════════════════════════

    private static class Bubble {
        final FBubbleEntry entry;
        float x, y, vx, vy;
        float radius = 4f;
        float targetRadius = 30f;
        float spawnProgress = 0f;   // 0..1 grow-in, decreases when imploding
        boolean imploding = false;
        boolean stillPresent = true;
        final List<Particle> particles = new ArrayList<Particle>();
        Bubble(FBubbleEntry e) { this.entry = e; }
    }

    private static class Particle {
        float angle;   // orbital angle
        float dist;    // 0..1 fraction of radius
        float speed;   // angular speed
        float size;    // px
        float phase;   // twinkle / radial bob
    }
}
