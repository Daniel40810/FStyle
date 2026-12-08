package com.dan.forbitfield;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

import com.dan.fstyle.FColors;

/**
 * Zentrale Animations- und Malmaschine fuer {@link FOrbitField}.
 *
 * <p>Bietet die volle F-Orbit-Choreographie: rotierender Orbit-Ring, glaenzender
 * Planet-Cursor mit Kometenspur, flimmerndes Sternenfeld, orbitales
 * Floating-Label, weiche Landing-Pulse bei jedem getippten Zeichen, driftende
 * Debris-Partikel beim Loeschen, Puls-/Shake-Effekte fuer Validierungs-Status
 * und einen kreisenden Planeten als Lade-Indikator.</p>
 *
 * <p>Alle Animationen laufen ueber <b>einen einzigen</b> {@link Timer} und
 * folgen dem F-Stil-Idiom {@code progress += (target - progress) * speed} mit
 * Settle-Schwelle. Der Timer stoppt automatisch, sobald alles zur Ruhe gekommen
 * ist &ndash; keine CPU-Last im Leerlauf.</p>
 *
 * @author com.dan
 */
final class FOrbitAnimator {

    // =========================================================================
    //  Konstanten
    // =========================================================================
    private static final int    TIMER_MS         = 16;      // ~60 FPS
    private static final double EASE_HOVER       = 0.18;
    private static final double EASE_FOCUS       = 0.16;
    private static final double EASE_LABEL       = 0.16;
    private static final double EASE_PULSE       = 0.10;
    private static final double SETTLE_THRESHOLD = 0.004;

    private static final int    DEFAULT_STAR_COUNT = 10;
    private static final float  DEFAULT_ORBIT_ROT  = 0.010f; // rad/frame

    // =========================================================================
    //  Referenz auf die Komponente
    // =========================================================================
    private final JTextComponent comp;
    private final Random rng = new Random(0xF001B17);

    // =========================================================================
    //  Farben (mit Settern in FOrbitField gespiegelt)
    // =========================================================================
    private Color glassBody       = new Color(10, 14, 24, 180);
    private Color glassRim        = new Color(140, 200, 255, 90);
    private Color orbitColor      = new Color(0x00, 0xB5, 0xAD);
    private Color planetColor     = new Color(0xC8, 0xF5, 0xF0);
    private Color planetGlowColor = new Color(0x00, 0xE5, 0xD5);
    private Color starColor       = new Color(0xE8, 0xF4, 0xFF);
    private Color debrisColor     = new Color(0x00, 0xB5, 0xAD);
    private Color textColor       = new Color(0xF0, 0xF6, 0xFF);
    private Color placeholderColor = new Color(180, 198, 220, 140);
    private Color labelColor      = new Color(0x8C, 0xE9, 0xE0);
    private Color selectionColor  = new Color(0x00, 0xB5, 0xAD, 90);

    // =========================================================================
    //  Geometrie
    // =========================================================================
    private int   arc              = 18;
    private float rimStrokeWidth   = 1.6f;
    private float orbitStrokeWidth = 1.8f;
    private int   horizontalPadding = 18;
    private int   padTop           = 24;
    private int   padBottom        = 14;
    private float labelFontScale   = 0.72f;

    // =========================================================================
    //  Feature-Flags
    // =========================================================================
    private boolean animated        = true;
    private boolean enableStars     = true;
    private boolean enableTrail     = true;
    private boolean enableParticles = true;
    private int     starCount       = DEFAULT_STAR_COUNT;
    private float   orbitRotationSpeed = DEFAULT_ORBIT_ROT;
    private String  labelText       = "";

    // =========================================================================
    //  Zustand
    // =========================================================================
    private FOrbitFieldState state = FOrbitFieldState.DEFAULT;

    private boolean hovered = false;
    private boolean focused = false;

    private double hoverProgress = 0.0;
    private double focusProgress = 0.0;
    private double labelProgress = 0.0;
    private double pulsePhase    = 0.0;   // 0..2pi
    private double placeholderBreath = 0.0; // 0..2pi
    private double focusFlashRadius = 0.0;  // wird bei Fokus auf 1 gesetzt und ebbt ab
    private double loadingAngle   = 0.0;   // rad
    private float  orbitAngle     = 0f;    // rad
    private float  shakeAmplitude = 0f;    // px, faellt exponentiell
    private long   shakeTick      = 0;

    /** Vorherige Caret-Position (Pixel) &ndash; fuer Trail-Spawn. */
    private Point lastCaretPixel = null;

    /** Zeitpunkt (frame count) der letzten Tastatureingabe &ndash; steuert Cursor-Blink. */
    private long lastTypedFrame = -9999L;
    private long frameCount = 0L;

    /** Aktive Partikel (Sterne, Debris, Trail). */
    private final List<FOrbitParticle> particles = new ArrayList<FOrbitParticle>();

    /** Frisch gelandete Zeichen &ndash; kleine Landing-Pulse. */
    private final List<LandingPulse> landings = new ArrayList<LandingPulse>();

    private final Timer timer;
    private boolean starsSeeded = false;

    // =========================================================================
    //  Innere Datenklassen
    // =========================================================================
    private static final class LandingPulse {
        float x, y;
        float radius;
        float maxRadius;
        float alpha;
    }

    // =========================================================================
    //  Konstruktor / Installation
    // =========================================================================
    FOrbitAnimator(JTextComponent component) {
        this.comp = component;
        this.timer = new Timer(TIMER_MS, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        timer.setRepeats(true);
        install();
    }

    private void install() {
        comp.setOpaque(false);
        comp.setDoubleBuffered(true);
        comp.setForeground(textColor);
        // Standard-Caret verstecken - wir malen unseren eigenen Planeten.
        comp.setCaretColor(new Color(0, 0, 0, 0));
        comp.setSelectionColor(selectionColor);
        comp.setSelectedTextColor(new Color(0xF8, 0xFC, 0xFF));

        comp.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                focused = true;
                focusFlashRadius = 0.0;   // Ring startet gleich neu
                triggerFocusFlash();
                ensureRunning();
            }
            @Override public void focusLost(FocusEvent e) {
                focused = false;
                ensureRunning();
            }
        });

        comp.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  ensureRunning(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; ensureRunning(); }
        });

        comp.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) { hovered = true; }
        });

        comp.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(final DocumentEvent e) {
                lastTypedFrame = frameCount;
                final int off = e.getOffset();
                final int len = e.getLength();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override public void run() { spawnLandings(off, len); }
                });
                ensureRunning();
            }
            @Override public void removeUpdate(final DocumentEvent e) {
                lastTypedFrame = frameCount;
                final int off = e.getOffset();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override public void run() { spawnDebris(off); }
                });
                ensureRunning();
            }
            @Override public void changedUpdate(DocumentEvent e) { /* keine Attribut-Aenderung */ }
        });

        labelProgress = labelTarget();
        comp.repaint();
    }

    // =========================================================================
    //  Animations-Loop
    // =========================================================================
    private boolean hasContent() {
        return comp.getDocument() != null && comp.getDocument().getLength() > 0;
    }
    private double labelTarget() { return (focused || hasContent()) ? 1.0 : 0.0; }

    private void ensureRunning() {
        if (!animated) {
            hoverProgress = hovered ? 1.0 : 0.0;
            focusProgress = focused ? 1.0 : 0.0;
            labelProgress = labelTarget();
            particles.clear();
            landings.clear();
            focusFlashRadius = 0.0;
            comp.repaint();
            return;
        }
        if (!timer.isRunning()) timer.start();
    }

    private void tick() {
        frameCount++;

        // 1) Basis-Easings.
        double hTarget = hovered ? 1.0 : 0.0;
        double fTarget = focused ? 1.0 : 0.0;
        double lTarget = labelTarget();
        hoverProgress += (hTarget - hoverProgress) * EASE_HOVER;
        focusProgress += (fTarget - focusProgress) * EASE_FOCUS;
        labelProgress += (lTarget - labelProgress) * EASE_LABEL;

        // 2) Kontinuierliche Phasen.
        pulsePhase        += 0.06 * state.getPulseMultiplier();
        if (pulsePhase > Math.PI * 2) pulsePhase -= Math.PI * 2;
        placeholderBreath += 0.035;
        if (placeholderBreath > Math.PI * 2) placeholderBreath -= Math.PI * 2;

        orbitAngle += orbitRotationSpeed * (0.4f + 0.6f * (float) focusProgress);
        if (orbitAngle > Math.PI * 2) orbitAngle -= (float) (Math.PI * 2);

        if (state == FOrbitFieldState.LOADING) {
            loadingAngle += 0.16;
            if (loadingAngle > Math.PI * 2) loadingAngle -= Math.PI * 2;
        }

        // 3) Focus-Flash abklingen.
        if (focusFlashRadius > 0.0) {
            focusFlashRadius += (1.05 - focusFlashRadius) * 0.10;
            if (focusFlashRadius > 1.0) focusFlashRadius = 1.0;
        }

        // 4) Shake exponentiell abklingen.
        if (shakeAmplitude > 0.05f) {
            shakeAmplitude *= 0.82f;
            shakeTick++;
        } else {
            shakeAmplitude = 0f;
        }

        // 5) Sterne einmalig seeden.
        if (enableStars && !starsSeeded && comp.getWidth() > 0 && comp.getHeight() > 0) {
            seedStars();
            starsSeeded = true;
        }

        // 6) Trail-Spawn: Caret-Bewegung erzeugt Kometenspur.
        if (enableTrail && focused) {
            Point p = caretPixel();
            if (p != null) {
                if (lastCaretPixel != null && !p.equals(lastCaretPixel)) {
                    spawnTrail(lastCaretPixel, p);
                }
                lastCaretPixel = p;
            }
        }

        // 7) Partikel updaten.
        for (Iterator<FOrbitParticle> it = particles.iterator(); it.hasNext(); ) {
            FOrbitParticle p = it.next();
            switch (p.kind) {
                case STAR:
                    p.phase += p.twinkleSpeed;
                    p.alpha = p.baseAlpha
                            * (0.55f + 0.45f * (float) Math.sin(p.phase));
                    break;
                case DEBRIS:
                    p.x += p.vx;
                    p.y += p.vy;
                    p.vy -= 0.06f;              // sanft nach oben driften
                    p.vx *= 0.96f;
                    p.life -= 0.028f;
                    p.alpha = Math.max(0f, p.life);
                    if (p.life <= 0f) it.remove();
                    break;
                case TRAIL:
                    p.life -= 0.10f;
                    p.alpha = Math.max(0f, p.life);
                    p.radius *= 0.94f;
                    if (p.life <= 0f) it.remove();
                    break;
                default:
                    break;
            }
        }

        // 8) Landing-Pulse updaten.
        for (Iterator<LandingPulse> it = landings.iterator(); it.hasNext(); ) {
            LandingPulse lp = it.next();
            lp.radius += (lp.maxRadius - lp.radius) * 0.22f;
            lp.alpha  -= 0.06f;
            if (lp.alpha <= 0f) it.remove();
        }

        // 9) Ruhezustand ? Timer stoppen.
        boolean settled =
                Math.abs(hTarget - hoverProgress) < SETTLE_THRESHOLD &&
                Math.abs(fTarget - focusProgress) < SETTLE_THRESHOLD &&
                Math.abs(lTarget - labelProgress) < SETTLE_THRESHOLD &&
                landings.isEmpty() &&
                shakeAmplitude <= 0f &&
                state == FOrbitFieldState.DEFAULT &&
                !focused &&
                !hovered;
        if (settled) {
            hoverProgress = hTarget;
            focusProgress = fTarget;
            labelProgress = lTarget;
            timer.stop();
        }
        comp.repaint();
    }

    // =========================================================================
    //  Partikel-Spawner
    // =========================================================================
    private void seedStars() {
        int w = comp.getWidth();
        int h = comp.getHeight();
        for (int i = 0; i < starCount; i++) {
            FOrbitParticle s = new FOrbitParticle();
            s.kind = FOrbitParticle.Kind.STAR;
            s.x = 6 + rng.nextFloat() * (w - 12);
            s.y = 4 + rng.nextFloat() * (h - 8);
            s.radius = 0.5f + rng.nextFloat() * 1.3f;
            s.baseAlpha = 0.15f + rng.nextFloat() * 0.35f;
            s.alpha = s.baseAlpha;
            s.phase = rng.nextFloat() * (float) Math.PI * 2f;
            s.twinkleSpeed = 0.02f + rng.nextFloat() * 0.05f;
            particles.add(s);
        }
    }

    private void spawnLandings(int offset, int length) {
        if (!enableParticles || !animated) return;
        for (int i = 0; i < length; i++) {
            Point p = viewPixel(offset + i);
            if (p == null) continue;
            LandingPulse lp = new LandingPulse();
            lp.x = p.x;
            lp.y = p.y + comp.getFontMetrics(comp.getFont()).getHeight() / 2f - 2f;
            lp.radius = 1f;
            lp.maxRadius = 14f;
            lp.alpha = 0.85f;
            landings.add(lp);
        }
    }

    private void spawnDebris(int offset) {
        if (!enableParticles || !animated) return;
        Point p = viewPixel(offset);
        if (p == null) return;
        float cx = p.x;
        float cy = p.y + comp.getFontMetrics(comp.getFont()).getHeight() / 2f - 2f;
        int n = 5 + rng.nextInt(3);
        for (int i = 0; i < n; i++) {
            FOrbitParticle d = new FOrbitParticle();
            d.kind = FOrbitParticle.Kind.DEBRIS;
            d.x = cx;
            d.y = cy;
            double a = -Math.PI + rng.nextDouble() * Math.PI;   // nach oben-außen
            float speed = 0.6f + rng.nextFloat() * 1.6f;
            d.vx = (float) Math.cos(a) * speed;
            d.vy = (float) Math.sin(a) * speed;
            d.radius = 1.2f + rng.nextFloat() * 1.4f;
            d.life = 1f;
            d.alpha = 0.8f;
            particles.add(d);
        }
    }

    private void spawnTrail(Point from, Point to) {
        int steps = Math.max(1, (int) (Math.hypot(to.x - from.x, to.y - from.y) / 4f));
        FontMetrics fm = comp.getFontMetrics(comp.getFont());
        int cy = fm.getHeight() / 2 - 2;
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            FOrbitParticle tp = new FOrbitParticle();
            tp.kind = FOrbitParticle.Kind.TRAIL;
            tp.x = from.x + (to.x - from.x) * t;
            tp.y = from.y + (to.y - from.y) * t + cy;
            tp.radius = 2.2f;
            tp.life = 0.5f + t * 0.4f;
            tp.alpha = tp.life;
            particles.add(tp);
        }
    }

    private void triggerFocusFlash() {
        focusFlashRadius = 0.001;
    }

    // =========================================================================
    //  Caret-Pixelposition
    // =========================================================================
    private Point caretPixel() {
        return viewPixel(comp.getCaretPosition());
    }

    private Point viewPixel(int pos) {
        try {
            Rectangle r = comp.modelToView(pos);
            if (r == null) return null;
            return new Point(r.x, r.y);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // =========================================================================
    //  Public API (wird von FOrbitField delegiert)
    // =========================================================================
    void setState(FOrbitFieldState s) {
        if (s == null) s = FOrbitFieldState.DEFAULT;
        FOrbitFieldState old = this.state;
        this.state = s;
        if (s.isShake() && old != s) shakeAmplitude = 6f;
        if (s == FOrbitFieldState.LOADING) loadingAngle = 0.0;
        ensureRunning();
    }
    FOrbitFieldState getState() { return state; }

    /** Erzwingt einen kurzen Shake unabhaengig vom Status. */
    void shake() {
        shakeAmplitude = 6f;
        ensureRunning();
    }

    /** Shake-Offset in x (fuer die eigentliche Paint-Verschiebung). */
    float shakeDx() {
        if (shakeAmplitude <= 0f) return 0f;
        return (float) (Math.sin(shakeTick * 1.9) * shakeAmplitude);
    }

    // =========================================================================
    //  Painting
    // =========================================================================

    /** Malt den transparenten Kosmos-Koerper + Sterne (vor dem Text). */
    void paintBackground(Graphics2D g2, int w, int h) {
        Object oldAA = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Shape body = new RoundRectangle2D.Float(2f, 2f, w - 4f, h - 4f, arc, arc);

        // Kosmos-Fuellung: leichter radialer Verlauf, dunkler an den Raendern.
        float cx = w / 2f;
        float cy = h / 2f;
        Color inner = FColors.lighten(glassBody, 0.10f);
        Color outer = glassBody;
        try {
            RadialGradientPaint rgp = new RadialGradientPaint(
                    cx, cy, Math.max(w, h) / 1.6f,
                    new float[] { 0f, 1f },
                    new Color[] { inner, outer });
            g2.setPaint(rgp);
        } catch (IllegalArgumentException iae) {
            g2.setPaint(outer);
        }
        g2.fill(body);

        // Sterne (auf den Koerper geclippt).
        if (enableStars) {
            Shape oldClip = g2.getClip();
            g2.clip(body);
            for (FOrbitParticle p : particles) {
                if (p.kind != FOrbitParticle.Kind.STAR) continue;
                g2.setColor(FColors.withAlpha(starColor, p.alpha));
                float r = p.radius;
                g2.fill(new Ellipse2D.Float(p.x - r, p.y - r, r * 2f, r * 2f));
            }
            g2.setClip(oldClip);
        }

        if (oldAA != null) g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    /**
     * Malt alles ueber dem Text: Landing-Pulse, Debris, Trail, Planet-Cursor,
     * Orbit-Ring, Glasrand, Focus-Flash und das schwebende Label.
     */
    void paintOverlay(Graphics2D g2, int w, int h) {
        Object oldAA = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);

        Shape body = new RoundRectangle2D.Float(2f, 2f, w - 4f, h - 4f, arc, arc);

        // --- 1) Innen-Overlays (auf Body geclippt) -------------------------
        Shape oldClip = g2.getClip();
        g2.clip(body);

        // Landing-Pulse: konzentrische Ringe an der Landing-Position.
        for (LandingPulse lp : landings) {
            float a = Math.max(0f, lp.alpha);
            g2.setColor(FColors.withAlpha(orbitColor, a * 0.75f));
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new Ellipse2D.Float(lp.x - lp.radius, lp.y - lp.radius,
                    lp.radius * 2f, lp.radius * 2f));
        }

        // Debris.
        for (FOrbitParticle p : particles) {
            if (p.kind != FOrbitParticle.Kind.DEBRIS) continue;
            g2.setColor(FColors.withAlpha(debrisColor, p.alpha));
            float r = p.radius;
            g2.fill(new Ellipse2D.Float(p.x - r, p.y - r, r * 2f, r * 2f));
        }

        // Trail-Partikel (weiches Glow).
        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        for (FOrbitParticle p : particles) {
            if (p.kind != FOrbitParticle.Kind.TRAIL) continue;
            float r = p.radius;
            g2.setColor(FColors.withAlpha(planetGlowColor, p.alpha * 0.55f));
            g2.fill(new Ellipse2D.Float(p.x - r, p.y - r, r * 2f, r * 2f));
        }
        g2.setComposite(oldComp);

        // Planet-Cursor (nur wenn Fokus).
        if (focused) {
            Point p = caretPixel();
            if (p != null) {
                FontMetrics fm = comp.getFontMetrics(comp.getFont());
                float py = p.y + fm.getHeight() / 2f - 2f;
                float px = p.x;

                // Blink: 0.6s an, 0.4s aus &ndash; wird bei Tippen zurueckgesetzt.
                long sinceType = frameCount - lastTypedFrame;
                boolean visible = true;
                if (sinceType > 12) {
                    long phase = ((frameCount) / 30) % 2;
                    visible = (phase == 0);
                }
                if (visible) {
                    // Halo.
                    for (int i = 3; i >= 1; i--) {
                        float rr = 3f + i * 2.2f;
                        int a = (int) (60 * (1f - i / 4f));
                        g2.setColor(FColors.withAlpha(planetGlowColor, a));
                        g2.fill(new Ellipse2D.Float(px - rr, py - rr, rr * 2f, rr * 2f));
                    }
                    // Kern.
                    g2.setColor(planetColor);
                    g2.fill(new Ellipse2D.Float(px - 2.4f, py - 2.4f, 4.8f, 4.8f));
                    // Kleines Highlight.
                    g2.setColor(new Color(255, 255, 255, 220));
                    g2.fill(new Ellipse2D.Float(px - 1.2f, py - 1.4f, 1.6f, 1.6f));
                }
            }
        }

        g2.setClip(oldClip);

        // --- 2) Orbit-Ring um den Koerper ----------------------------------
        paintOrbitRing(g2, w, h);

        // --- 3) Glasrand ---------------------------------------------------
        double lift = Math.max(hoverProgress, focusProgress);
        Color rim = FColors.blend(glassRim, orbitColor, (float) (0.5 * lift));
        g2.setColor(rim);
        g2.setStroke(new BasicStroke(rimStrokeWidth + (float) (0.6 * lift)));
        g2.draw(new RoundRectangle2D.Float(2f, 2f, w - 4f, h - 4f, arc, arc));

        // --- 4) Focus-Flash (expandiert einmalig beim Fokus) ---------------
        if (focusFlashRadius > 0.0 && focusFlashRadius < 1.0) {
            float rr = (float) (focusFlashRadius * Math.max(w, h) * 0.9f);
            float alpha = (float) (0.35 * (1.0 - focusFlashRadius));
            g2.setColor(FColors.withAlpha(orbitColor, alpha));
            g2.setStroke(new BasicStroke(2.4f * (1f - (float) focusFlashRadius)));
            g2.draw(new Ellipse2D.Float(w / 2f - rr, h / 2f - rr, rr * 2f, rr * 2f));
        }

        // --- 5) Floating-Label ---------------------------------------------
        paintFloatingLabel(g2, w, h);

        if (oldAA != null) g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
    }

    private void paintOrbitRing(Graphics2D g2, int w, int h) {
        double lift = Math.max(hoverProgress, focusProgress);
        if (lift < 0.02 && state == FOrbitFieldState.DEFAULT) return;

        // Ring-Farbe folgt dem Status; im DEFAULT-Zustand mischt sie mit dem Lift.
        Color base = state.getColor();
        float pulse = 0.6f + 0.4f * (float) Math.sin(pulsePhase);
        int alphaBase = (int) (110 * Math.max(lift, state == FOrbitFieldState.DEFAULT ? 0.0 : 0.6));
        alphaBase = Math.min(200, (int) (alphaBase * pulse));
        Color ring = FColors.withAlpha(base, Math.max(30, alphaBase));

        Stroke oldStroke = g2.getStroke();
        // Gestrichelter Ring &ndash; wirkt wie eine Umlaufbahn.
        float dashPhase = Math.abs((orbitAngle * 24f) % 20f);
        g2.setStroke(new BasicStroke(orbitStrokeWidth + (float) (0.8 * lift),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[] { 7f, 6f }, dashPhase));
        g2.setColor(ring);
        float pad = 4.5f;
        g2.draw(new RoundRectangle2D.Float(pad, pad, w - 2 * pad, h - 2 * pad,
                arc + 4, arc + 4));

        // Fuer LOADING einen kreisenden hellen Planet-Punkt entlang des Rings.
        if (state == FOrbitFieldState.LOADING) {
            float rx = (w - 2 * pad) / 2f;
            float ry = (h - 2 * pad) / 2f;
            float cx = w / 2f;
            float cy = h / 2f;
            float px = cx + rx * (float) Math.cos(loadingAngle);
            float py = cy + ry * (float) Math.sin(loadingAngle);
            for (int i = 4; i >= 1; i--) {
                float rr = 3f + i * 2.0f;
                int a = 60 - i * 10;
                g2.setColor(FColors.withAlpha(base, Math.max(0, a)));
                g2.fill(new Ellipse2D.Float(px - rr, py - rr, rr * 2f, rr * 2f));
            }
            g2.setColor(planetColor);
            g2.fill(new Ellipse2D.Float(px - 3f, py - 3f, 6f, 6f));
        }

        g2.setStroke(oldStroke);
    }

    private void paintFloatingLabel(Graphics2D g2, int w, int h) {
        String txt = labelText;
        if (txt == null || txt.length() == 0) return;

        float p = (float) clamp(labelProgress, 0.0, 1.0);
        Font base = comp.getFont();
        float restSize = base.getSize2D();
        float floatSize = restSize * labelFontScale;
        Font labelFont = base.deriveFont(lerp(restSize, floatSize, p));
        g2.setFont(labelFont);
        FontMetrics fm = g2.getFontMetrics(labelFont);

        // Kleine gekrummte Bahn: Label wandert nach oben und leicht rechts (Bogen).
        int restCenterY = (padTop + (h - padBottom)) / 2;
        int floatCenterY = padTop / 2 + 2;
        float centerY = lerp(restCenterY, floatCenterY, p);

        float arcOffset = (float) Math.sin(p * Math.PI) * 4f; // Bogen-Wanderung
        float baseline = centerY + (fm.getAscent() - fm.getDescent()) / 2f + arcOffset * 0.2f;

        // Placeholder-Atmung (Alpha).
        float breath = (float) (0.55 + 0.20 * Math.sin(placeholderBreath));

        Color start = FColors.scaleAlpha(placeholderColor, breath);
        Color end   = labelColor;
        g2.setColor(FColors.blend(start, end, p));

        float x = horizontalPadding + arcOffset * (1f - p);
        g2.drawString(txt, x, baseline);
    }

    // =========================================================================
    //  Utility
    // =========================================================================
    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    // =========================================================================
    //  Getter / Setter (an FOrbitField gespiegelt)
    // =========================================================================
    Color getGlassBody() { return glassBody; }
    void  setGlassBody(Color c) { this.glassBody = c; comp.repaint(); }
    Color getGlassRim() { return glassRim; }
    void  setGlassRim(Color c) { this.glassRim = c; comp.repaint(); }
    Color getOrbitColor() { return orbitColor; }
    void  setOrbitColor(Color c) { this.orbitColor = c; comp.repaint(); }
    Color getPlanetColor() { return planetColor; }
    void  setPlanetColor(Color c) { this.planetColor = c; comp.repaint(); }
    Color getPlanetGlowColor() { return planetGlowColor; }
    void  setPlanetGlowColor(Color c) { this.planetGlowColor = c; comp.repaint(); }
    Color getStarColor() { return starColor; }
    void  setStarColor(Color c) { this.starColor = c; comp.repaint(); }
    Color getDebrisColor() { return debrisColor; }
    void  setDebrisColor(Color c) { this.debrisColor = c; comp.repaint(); }
    Color getTextColor() { return textColor; }
    void  setTextColor(Color c) { this.textColor = c; comp.setForeground(c); comp.repaint(); }
    Color getPlaceholderColor() { return placeholderColor; }
    void  setPlaceholderColor(Color c) { this.placeholderColor = c; comp.repaint(); }
    Color getLabelColor() { return labelColor; }
    void  setLabelColor(Color c) { this.labelColor = c; comp.repaint(); }
    Color getSelectionColor() { return selectionColor; }
    void  setSelectionColor(Color c) { this.selectionColor = c; comp.setSelectionColor(c); comp.repaint(); }

    int   getArc() { return arc; }
    void  setArc(int arc) { this.arc = Math.max(0, arc); comp.repaint(); }
    float getRimStrokeWidth() { return rimStrokeWidth; }
    void  setRimStrokeWidth(float w) { this.rimStrokeWidth = Math.max(0.5f, w); comp.repaint(); }
    float getOrbitStrokeWidth() { return orbitStrokeWidth; }
    void  setOrbitStrokeWidth(float w) { this.orbitStrokeWidth = Math.max(0.5f, w); comp.repaint(); }
    int   getHorizontalPadding() { return horizontalPadding; }
    void  setHorizontalPadding(int p) { this.horizontalPadding = Math.max(0, p); comp.revalidate(); comp.repaint(); }
    int   getPadTop() { return padTop; }
    void  setPadTop(int p) { this.padTop = Math.max(0, p); comp.revalidate(); comp.repaint(); }
    int   getPadBottom() { return padBottom; }
    void  setPadBottom(int p) { this.padBottom = Math.max(0, p); comp.revalidate(); comp.repaint(); }
    float getLabelFontScale() { return labelFontScale; }
    void  setLabelFontScale(float s) { this.labelFontScale = Math.max(0.4f, Math.min(1f, s)); comp.repaint(); }

    boolean isAnimated() { return animated; }
    void    setAnimated(boolean animated) { this.animated = animated; ensureRunning(); }
    boolean isStarsEnabled() { return enableStars; }
    void    setStarsEnabled(boolean b) {
        this.enableStars = b;
        if (!b) {
            for (Iterator<FOrbitParticle> it = particles.iterator(); it.hasNext(); ) {
                if (it.next().kind == FOrbitParticle.Kind.STAR) it.remove();
            }
            starsSeeded = false;
        } else {
            starsSeeded = false; // wird beim naechsten Tick neu geseedet
            ensureRunning();
        }
        comp.repaint();
    }
    boolean isTrailEnabled() { return enableTrail; }
    void    setTrailEnabled(boolean b) { this.enableTrail = b; }
    boolean isParticlesEnabled() { return enableParticles; }
    void    setParticlesEnabled(boolean b) { this.enableParticles = b; }
    int     getStarCount() { return starCount; }
    void    setStarCount(int n) {
        this.starCount = Math.max(0, n);
        // Sterne neu seeden.
        for (Iterator<FOrbitParticle> it = particles.iterator(); it.hasNext(); ) {
            if (it.next().kind == FOrbitParticle.Kind.STAR) it.remove();
        }
        starsSeeded = false;
        ensureRunning();
    }
    float getOrbitRotationSpeed() { return orbitRotationSpeed; }
    void  setOrbitRotationSpeed(float s) { this.orbitRotationSpeed = s; }

    String getLabelText() { return labelText == null ? "" : labelText; }
    void   setLabelText(String s) { this.labelText = s == null ? "" : s; comp.repaint(); }

    /** Fuer Insets-Border verwendet. */
    int getTopInset()    { return padTop; }
    int getBottomInset() { return padBottom; }
    int getSideInset()   { return horizontalPadding; }
}
