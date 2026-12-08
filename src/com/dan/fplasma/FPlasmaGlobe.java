package com.dan.fplasma;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.*;

/**
 * FPlasmaGlobe — interaktive Plasmakugel im F-Style (Laboratory Dark Look).
 * <p>
 * Zeigt eine gläserne Kugel mit animierten Plasma-Blitzen, die vom leuchtenden
 * Kern zur Kugelwand zucken. Bewegt man die Maus über die Kugel, werden die
 * Blitze zum Cursor angezogen — wie bei einer echten Plasmakugel.
 * <p>
 * Alle Grafiken sind programmatisch gemalt (keine PNG-Assets).
 * Zielkompatibilität: Java 8 ({@code --release 8}).
 *
 * @author com.dan
 */
public class FPlasmaGlobe extends JComponent {

    // ── Farben (F-Style-Identität) ──────────────────────────────────────
    private static final Color TURQUOISE     = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE_RED      = new Color(0x8B, 0x00, 0x24);
    private static final Color GLASS_RIM     = new Color(140, 200, 255, 150);
    private static final Color GLASS_BODY    = new Color(180, 220, 255, 30);
    private static final Color GLASS_SHINE   = new Color(255, 255, 255, 120);
    private static final Color DARK_INTERIOR = new Color(0x08, 0x0A, 0x12);

    // ── Bean-Properties ─────────────────────────────────────────────────
    private Color boltColorPrimary   = TURQUOISE;
    private Color boltColorSecondary = WINE_RED;
    private Color coreColor          = new Color(0xCC, 0xEE, 0xFF);
    private int   boltCount          = 6;
    private int   branchDepth        = 3;
    private float boltWidth          = 2.2f;
    private float coreRadius         = 0.08f;       // Anteil am Kugeldurchmesser
    private float glowIntensity      = 1.0f;        // 0..2
    private boolean animated         = true;
    private boolean mouseAttract     = true;
    private float attractStrength    = 0.55f;       // 0..1, wie stark Maus anzieht
    private float rimStrokeWidth     = 2.4f;
    private float boltSpeed          = 0.12f;       // Regenerationsgeschwindigkeit

    // ── Internes ────────────────────────────────────────────────────────
    private final Random rng = new Random();
    private final List<Bolt> bolts = new ArrayList<Bolt>();
    private final List<Spark> sparks = new ArrayList<Spark>();
    private Timer timer;

    private float mouseAngle   = Float.NaN;         // NaN = Maus nicht über Kugel
    private float mouseRadius  = 1.0f;              // normiert, 0 = Zentrum, 1 = Rand
    private long  tickCount    = 0;

    // Für den pulsierenden Kern
    private float corePulse    = 0f;
    private float corePulseTarget = 1f;

    // ── Konstruktoren ───────────────────────────────────────────────────

    /** Erstellt eine FPlasmaGlobe mit Standard-Einstellungen. */
    public FPlasmaGlobe() {
        setOpaque(false);
        setPreferredSize(new Dimension(300, 300));
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateMousePosition(e.getX(), e.getY());
            }
            @Override
            public void mouseDragged(MouseEvent e) {
                updateMousePosition(e.getX(), e.getY());
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                mouseAngle = Float.NaN;
            }
        });

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        timer.setCoalesce(true);

        initBolts();
        if (animated) {
            timer.start();
        }
    }

    // ── Mouse-Tracking ──────────────────────────────────────────────────

    private void updateMousePosition(int mx, int my) {
        if (!mouseAttract) return;
        float cx = getWidth()  / 2f;
        float cy = getHeight() / 2f;
        float r  = globeRadius();
        float dx = mx - cx;
        float dy = my - cy;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist < r * 1.1f) {   // leicht außerhalb noch aktiv
            mouseAngle  = (float) Math.atan2(dy, dx);
            mouseRadius = Math.min(dist / r, 1.0f);
        } else {
            mouseAngle = Float.NaN;
        }
    }

    // ── Blitz-Generierung ───────────────────────────────────────────────

    private void initBolts() {
        bolts.clear();
        for (int i = 0; i < boltCount; i++) {
            bolts.add(createBolt());
        }
    }

    private Bolt createBolt() {
        float angle;
        float reach;
        if (!Float.isNaN(mouseAngle) && rng.nextFloat() < attractStrength) {
            // Zum Cursor hingezogen, mit leichter Streuung
            angle = mouseAngle + (rng.nextFloat() - 0.5f) * 0.6f;
            reach = 0.75f + rng.nextFloat() * 0.23f;
        } else {
            angle = (float) (rng.nextFloat() * Math.PI * 2);
            reach = 0.55f + rng.nextFloat() * 0.40f;
        }
        Bolt b = new Bolt();
        b.angle = angle;
        b.reach = reach;
        b.life = 1.0f;
        b.decay = 0.02f + rng.nextFloat() * 0.03f;
        b.phase = rng.nextFloat() * 6.28f;
        b.seed = rng.nextLong();
        b.branchSeed = rng.nextLong();
        return b;
    }

    // ── Animations-Tick ─────────────────────────────────────────────────

    private void tick() {
        tickCount++;

        // Kern pulsieren
        corePulse += (corePulseTarget - corePulse) * 0.08f;
        if (Math.abs(corePulse - corePulseTarget) < 0.01f) {
            corePulseTarget = 0.6f + rng.nextFloat() * 0.4f;
        }

        // Bolts aktualisieren
        Iterator<Bolt> it = bolts.iterator();
        while (it.hasNext()) {
            Bolt b = it.next();
            b.life -= b.decay;
            b.phase += 0.15f;
            if (b.life <= 0) {
                it.remove();
            }
        }

        // Neue Bolts spawnen
        while (bolts.size() < boltCount) {
            bolts.add(createBolt());
        }

        // Gelegentlich Funken
        if (rng.nextFloat() < 0.3f && sparks.size() < 20) {
            sparks.add(createSpark());
        }
        Iterator<Spark> sit = sparks.iterator();
        while (sit.hasNext()) {
            Spark s = sit.next();
            s.life -= 0.04f;
            s.x += s.vx;
            s.y += s.vy;
            s.vy += 0.04f; // leichte Gravitation
            if (s.life <= 0) sit.remove();
        }

        repaint();
    }

    private Spark createSpark() {
        float r = globeRadius() * 0.85f;
        float angle = (float) (rng.nextFloat() * Math.PI * 2);
        Spark s = new Spark();
        s.x = (float) (Math.cos(angle) * r * (0.5f + rng.nextFloat() * 0.4f));
        s.y = (float) (Math.sin(angle) * r * (0.5f + rng.nextFloat() * 0.4f));
        s.vx = (rng.nextFloat() - 0.5f) * 1.2f;
        s.vy = (rng.nextFloat() - 0.5f) * 1.2f;
        s.life = 0.5f + rng.nextFloat() * 0.5f;
        s.size = 1.5f + rng.nextFloat() * 2f;
        return s;
    }

    // ── Painting ────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,        RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,           RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,      RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,       RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        float cx = getWidth()  / 2f;
        float cy = getHeight() / 2f;
        float r  = globeRadius();

        drawOuterGlow(g2, cx, cy, r);
        drawGlobeInterior(g2, cx, cy, r);
        drawBolts(g2, cx, cy, r);
        drawSparks(g2, cx, cy, r);
        drawCoreGlow(g2, cx, cy, r);
        drawGlassOverlay(g2, cx, cy, r);
        drawRim(g2, cx, cy, r);
        drawShine(g2, cx, cy, r);
        drawBase(g2, cx, cy, r);

        g2.dispose();
    }

    private float globeRadius() {
        return Math.min(getWidth(), getHeight()) / 2f - 16;
    }

    // Schicht 1: Äußerer Glow (Schein um die Kugel)
    private void drawOuterGlow(Graphics2D g2, float cx, float cy, float r) {
        int layers = 5;
        for (int i = layers; i >= 1; i--) {
            float expand = i * 4f * glowIntensity;
            int alpha = (int) (15 * glowIntensity * corePulse);
            if (alpha < 1) continue;
            Color c = new Color(
                boltColorPrimary.getRed(),
                boltColorPrimary.getGreen(),
                boltColorPrimary.getBlue(),
                Math.min(255, alpha)
            );
            g2.setColor(c);
            g2.fill(new Ellipse2D.Float(cx - r - expand, cy - r - expand,
                    (r + expand) * 2, (r + expand) * 2));
        }
    }

    // Schicht 2: Dunkles Kugelinneres
    private void drawGlobeInterior(Graphics2D g2, float cx, float cy, float r) {
        Ellipse2D globe = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        // Radialer Gradient: Kern leuchtet, Rand dunkel
        float coreR = r * coreRadius * 2;
        RadialGradientPaint rgp = new RadialGradientPaint(
            cx, cy, r,
            new float[]  { 0f,   coreR / r,  0.35f,  1.0f },
            new Color[]  {
                withAlpha(coreColor, (int)(60 * corePulse)),
                withAlpha(coreColor, (int)(25 * corePulse)),
                new Color(0x0C, 0x0E, 0x18, 200),
                DARK_INTERIOR
            }
        );
        g2.setPaint(rgp);
        g2.fill(globe);
    }

    // Schicht 3: Plasma-Blitze
    private void drawBolts(Graphics2D g2, float cx, float cy, float r) {
        Shape oldClip = g2.getClip();
        g2.setClip(new Ellipse2D.Float(cx - r + 2, cy - r + 2, (r - 2) * 2, (r - 2) * 2));

        for (Bolt bolt : bolts) {
            drawSingleBolt(g2, cx, cy, r, bolt, 0);
        }

        g2.setClip(oldClip);
    }

    private void drawSingleBolt(Graphics2D g2, float cx, float cy, float r,
                                 Bolt bolt, int depth) {
        float coreR = r * coreRadius;
        float endDist = r * bolt.reach;

        float startX = cx + (float) Math.cos(bolt.angle) * coreR;
        float startY = cy + (float) Math.sin(bolt.angle) * coreR;
        float endX   = cx + (float) Math.cos(bolt.angle) * endDist;
        float endY   = cy + (float) Math.sin(bolt.angle) * endDist;

        // Midpoint-Displacement-Pfad generieren
        List<float[]> points = generateBoltPath(startX, startY, endX, endY,
                bolt.seed + depth * 7919L, bolt.phase, depth);

        // Glow (breiter, transparent)
        int glowAlpha = (int)(40 * bolt.life * glowIntensity);
        if (depth == 0) {
            float glowW = (boltWidth + 6f) / (depth + 1);
            g2.setStroke(new BasicStroke(glowW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(boltColorPrimary, Math.min(255, glowAlpha)));
            drawPath(g2, points);

            // Mittlerer Glow
            g2.setStroke(new BasicStroke(glowW * 0.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(boltColorPrimary, Math.min(255, glowAlpha * 2)));
            drawPath(g2, points);
        }

        // Kern-Linie
        float w = boltWidth / (depth + 1);
        g2.setStroke(new BasicStroke(Math.max(0.6f, w), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Farbverlauf entlang des Blitzes: Kern→Rand = Weiß→Primary→Secondary
        float alphaF = bolt.life;
        Color lineColor;
        if (depth == 0) {
            lineColor = withAlpha(Color.WHITE, (int)(220 * alphaF));
        } else {
            lineColor = withAlpha(boltColorPrimary, (int)(180 * alphaF));
        }
        g2.setColor(lineColor);
        drawPath(g2, points);

        // Äste (Branches)
        if (depth < branchDepth) {
            Random branchRng = new Random(bolt.branchSeed + depth * 31L + tickCount / 4);
            int branches = 1 + branchRng.nextInt(2);
            for (int b = 0; b < branches; b++) {
                int splitIdx = points.size() / 3 + branchRng.nextInt(Math.max(1, points.size() / 3));
                if (splitIdx >= points.size()) continue;
                float[] splitPt = points.get(splitIdx);

                float branchAngle = bolt.angle + (branchRng.nextFloat() - 0.5f) * 1.5f;
                float branchLen = (endDist - coreR) * (0.2f + branchRng.nextFloat() * 0.3f) / (depth + 1);

                Bolt branch = new Bolt();
                branch.angle = branchAngle;
                branch.reach = bolt.reach;
                branch.life = bolt.life * 0.7f;
                branch.phase = bolt.phase + branchRng.nextFloat() * 2f;
                branch.seed = bolt.seed + b * 999L + tickCount / 3;
                branch.branchSeed = bolt.branchSeed + b * 777L;

                float bEndX = splitPt[0] + (float) Math.cos(branchAngle) * branchLen;
                float bEndY = splitPt[1] + (float) Math.sin(branchAngle) * branchLen;

                List<float[]> branchPts = generateBoltPath(
                    splitPt[0], splitPt[1], bEndX, bEndY,
                    branch.seed, branch.phase, depth + 1);

                float bw = Math.max(0.4f, w * 0.5f);
                g2.setStroke(new BasicStroke(bw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(withAlpha(boltColorPrimary, (int)(120 * alphaF / (depth + 1))));
                drawPath(g2, branchPts);
            }
        }
    }

    /** Midpoint-Displacement-Algorithmus für natürlich wirkende Blitze. */
    private List<float[]> generateBoltPath(float x1, float y1, float x2, float y2,
                                            long seed, float phase, int depth) {
        List<float[]> pts = new ArrayList<float[]>();
        int segments = 12 / (depth + 1);
        if (segments < 4) segments = 4;
        Random lr = new Random(seed + (long)(phase * 3));

        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        float perpX = -dy / len;
        float perpY =  dx / len;

        for (int i = 0; i <= segments; i++) {
            float t = (float) i / segments;
            float bx = x1 + dx * t;
            float by = y1 + dy * t;
            if (i > 0 && i < segments) {
                // Displacement nimmt zur Mitte hin zu (Bogen-Verteilung)
                float envelope = (float) Math.sin(t * Math.PI);
                float disp = (lr.nextFloat() - 0.5f) * len * 0.18f * envelope / (depth + 1);
                // Zeitliche Variation für Flackern
                float flicker = (float) Math.sin(phase * 3 + t * 7) * len * 0.04f;
                bx += perpX * (disp + flicker);
                by += perpY * (disp + flicker);
            }
            pts.add(new float[]{ bx, by });
        }
        return pts;
    }

    private void drawPath(Graphics2D g2, List<float[]> points) {
        if (points.size() < 2) return;
        Path2D path = new Path2D.Float();
        float[] first = points.get(0);
        path.moveTo(first[0], first[1]);
        // Quadratische Kurven für Glätte
        for (int i = 1; i < points.size() - 1; i++) {
            float[] cur  = points.get(i);
            float[] next = points.get(i + 1);
            float cpx = cur[0];
            float cpy = cur[1];
            float ex  = (cur[0] + next[0]) / 2f;
            float ey  = (cur[1] + next[1]) / 2f;
            path.quadTo(cpx, cpy, ex, ey);
        }
        float[] last = points.get(points.size() - 1);
        path.lineTo(last[0], last[1]);
        g2.draw(path);
    }

    // Schicht 3b: Funken
    private void drawSparks(Graphics2D g2, float cx, float cy, float r) {
        Shape oldClip = g2.getClip();
        g2.setClip(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        for (Spark s : sparks) {
            int alpha = (int)(200 * s.life * glowIntensity);
            if (alpha < 1) continue;
            g2.setColor(withAlpha(coreColor, Math.min(255, alpha)));
            float sx = cx + s.x;
            float sy = cy + s.y;
            g2.fill(new Ellipse2D.Float(sx - s.size / 2, sy - s.size / 2, s.size, s.size));
        }
        g2.setClip(oldClip);
    }

    // Schicht 4: Kern-Glow (strahlender Mittelpunkt)
    private void drawCoreGlow(Graphics2D g2, float cx, float cy, float r) {
        float coreR = r * coreRadius;
        float glowR = coreR * (3f + corePulse * 2f) * glowIntensity;

        // Äußerer Kern-Schein
        RadialGradientPaint rgp = new RadialGradientPaint(
            cx, cy, glowR,
            new float[]  { 0f,  0.3f,  0.7f,  1.0f },
            new Color[] {
                withAlpha(coreColor, (int)(180 * corePulse)),
                withAlpha(boltColorPrimary, (int)(80 * corePulse)),
                withAlpha(boltColorPrimary, (int)(20 * corePulse)),
                withAlpha(boltColorPrimary, 0)
            }
        );
        g2.setPaint(rgp);
        g2.fill(new Ellipse2D.Float(cx - glowR, cy - glowR, glowR * 2, glowR * 2));

        // Harter Kern
        RadialGradientPaint core = new RadialGradientPaint(
            cx, cy, coreR,
            new float[] { 0f, 0.5f, 1.0f },
            new Color[] {
                Color.WHITE,
                withAlpha(coreColor, 230),
                withAlpha(boltColorPrimary, 100)
            }
        );
        g2.setPaint(core);
        g2.fill(new Ellipse2D.Float(cx - coreR, cy - coreR, coreR * 2, coreR * 2));
    }

    // Schicht 5: Glas-Overlay (halbtransparente Kugel-Füllung)
    private void drawGlassOverlay(Graphics2D g2, float cx, float cy, float r) {
        Ellipse2D globe = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(GLASS_BODY);
        g2.fill(globe);
    }

    // Schicht 6: Glasrand
    private void drawRim(Graphics2D g2, float cx, float cy, float r) {
        Ellipse2D globe = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(GLASS_RIM);
        g2.draw(globe);
    }

    // Schicht 7: Glanz-Highlight (oben links)
    private void drawShine(Graphics2D g2, float cx, float cy, float r) {
        // Großer Glanzstreifen oben links
        Shape oldClip = g2.getClip();
        Ellipse2D globe = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        g2.setClip(globe);

        float shineX = cx - r * 0.45f;
        float shineY = cy - r * 0.55f;
        float shineW = r * 0.7f;
        float shineH = r * 0.5f;

        Ellipse2D shineShape = new Ellipse2D.Float(shineX, shineY, shineW, shineH);

        // Rotation für natürlicheren Look
        AffineTransform old = g2.getTransform();
        g2.rotate(Math.toRadians(-30), shineX + shineW / 2, shineY + shineH / 2);

        RadialGradientPaint shine = new RadialGradientPaint(
            shineX + shineW * 0.4f, shineY + shineH * 0.4f,
            shineW * 0.6f,
            new float[] { 0f, 0.5f, 1.0f },
            new Color[] {
                new Color(255, 255, 255, 90),
                new Color(255, 255, 255, 40),
                new Color(255, 255, 255, 0)
            }
        );
        g2.setPaint(shine);
        g2.fill(shineShape);

        g2.setTransform(old);

        // Kleiner Glanzpunkt
        float dotR = r * 0.06f;
        float dotX = cx - r * 0.3f;
        float dotY = cy - r * 0.35f;
        RadialGradientPaint dot = new RadialGradientPaint(
            dotX, dotY, dotR,
            new float[] { 0f, 1.0f },
            new Color[] {
                new Color(255, 255, 255, 180),
                new Color(255, 255, 255, 0)
            }
        );
        g2.setPaint(dot);
        g2.fill(new Ellipse2D.Float(dotX - dotR, dotY - dotR, dotR * 2, dotR * 2));

        g2.setClip(oldClip);
    }

    // Schicht 8: Standfuß / Sockel
    private void drawBase(Graphics2D g2, float cx, float cy, float r) {
        float baseW = r * 0.7f;
        float baseH = r * 0.16f;
        float baseY = cy + r - baseH * 0.3f;

        // Schatten unter dem Sockel
        for (int i = 3; i >= 0; i--) {
            int alpha = 12 + i * 10;
            g2.setColor(new Color(0, 0, 0, alpha));
            float expand = i * 3f;
            g2.fill(new RoundRectangle2D.Float(
                cx - baseW / 2 - expand, baseY + 2 - expand / 2,
                baseW + expand * 2, baseH + expand, 8, 8));
        }

        // Sockel-Körper
        RoundRectangle2D base = new RoundRectangle2D.Float(
            cx - baseW / 2, baseY, baseW, baseH, 10, 10);
        GradientPaint basePaint = new GradientPaint(
            cx - baseW / 2, baseY, new Color(0x1A, 0x1E, 0x28),
            cx - baseW / 2, baseY + baseH, new Color(0x0E, 0x10, 0x16));
        g2.setPaint(basePaint);
        g2.fill(base);

        // Rim auf dem Sockel
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(withAlpha(GLASS_RIM, 80));
        g2.draw(base);

        // Oberkante Akzentlinie (Türkis)
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(withAlpha(boltColorPrimary, (int)(50 + 30 * corePulse)));
        g2.draw(new Line2D.Float(cx - baseW / 2 + 6, baseY + 1, cx + baseW / 2 - 6, baseY + 1));
    }

    // ── Hilfsmethoden ───────────────────────────────────────────────────

    private static Color withAlpha(Color c, int alpha) {
        alpha = Math.max(0, Math.min(255, alpha));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    // ── JavaBean-Getter/Setter ──────────────────────────────────────────

    public Color getBoltColorPrimary()              { return boltColorPrimary; }
    public void setBoltColorPrimary(Color c)        { boltColorPrimary = c; repaint(); }

    public Color getBoltColorSecondary()             { return boltColorSecondary; }
    public void setBoltColorSecondary(Color c)       { boltColorSecondary = c; repaint(); }

    public Color getCoreColor()                      { return coreColor; }
    public void setCoreColor(Color c)                { coreColor = c; repaint(); }

    public int getBoltCount()                        { return boltCount; }
    public void setBoltCount(int n)                  { boltCount = Math.max(1, Math.min(20, n)); initBolts(); repaint(); }

    public int getBranchDepth()                      { return branchDepth; }
    public void setBranchDepth(int d)                { branchDepth = Math.max(0, Math.min(5, d)); repaint(); }

    public float getBoltWidth()                      { return boltWidth; }
    public void setBoltWidth(float w)                { boltWidth = Math.max(0.5f, Math.min(6f, w)); repaint(); }

    public float getCoreRadius()                     { return coreRadius; }
    public void setCoreRadius(float r)               { coreRadius = Math.max(0.02f, Math.min(0.25f, r)); repaint(); }

    public float getGlowIntensity()                  { return glowIntensity; }
    public void setGlowIntensity(float v)            { glowIntensity = Math.max(0f, Math.min(2f, v)); repaint(); }

    public boolean isAnimated()                      { return animated; }
    public void setAnimated(boolean b) {
        animated = b;
        if (b) { if (!timer.isRunning()) timer.start(); }
        else   { timer.stop(); }
    }

    public boolean isMouseAttract()                  { return mouseAttract; }
    public void setMouseAttract(boolean b)           { mouseAttract = b; }

    public float getAttractStrength()                { return attractStrength; }
    public void setAttractStrength(float v)          { attractStrength = Math.max(0f, Math.min(1f, v)); }

    public float getRimStrokeWidth()                 { return rimStrokeWidth; }
    public void setRimStrokeWidth(float w)           { rimStrokeWidth = w; repaint(); }

    public float getBoltSpeed()                      { return boltSpeed; }
    public void setBoltSpeed(float s)                { boltSpeed = Math.max(0.01f, Math.min(0.5f, s)); }

    // ── Innere Klassen ──────────────────────────────────────────────────

    /** Ein einzelner Plasma-Blitz. */
    private static class Bolt {
        float angle;        // Richtung vom Zentrum
        float reach;        // 0..1, wie weit der Blitz zur Wand reicht
        float life;         // 1.0 → 0.0 (Lebensdauer)
        float decay;        // Abbau pro Tick
        float phase;        // Zeitphase für Flackern
        long  seed;         // Seed für deterministische Pfadgenerierung
        long  branchSeed;   // Seed für Äste
    }

    /** Ein kleiner leuchtender Funke. */
    private static class Spark {
        float x, y;         // relativ zum Zentrum
        float vx, vy;       // Geschwindigkeit
        float life;         // 1.0 → 0.0
        float size;
    }
}
