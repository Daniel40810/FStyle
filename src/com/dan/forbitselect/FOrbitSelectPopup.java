package com.dan.forbitselect;

import com.dan.ficons.FIcon;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Das Orbital-Overlay der {@link FOrbitSelect}.
 *
 * <p>Hängt sich in die {@link JLayeredPane} des Fensters (kein {@code JWindow},
 * daher kein Fokus- oder Z-Order-Flackern), füllt sie vollständig aus und malt
 * Schleier, Bahnen, Elektronen, Bloom und Beschriftungs-Chips selbst.</p>
 *
 * <p>Alle Bewegungen laufen über <b>einen</b> 16&nbsp;ms-Timer. Der Phasenautomat
 * folgt {@link FOrbitPhase}; die Expansion nutzt eine Feder mit Überschwingen,
 * alle übrigen Übergänge das F-Stil-Easing
 * {@code progress += (target - progress) * speed}.</p>
 *
 * <p>Paketprivat &mdash; Instanzen entstehen ausschließlich über
 * {@link FOrbitSelect#openOrbit()}.</p>
 *
 * @author com.dan
 */
class FOrbitSelectPopup extends JComponent {

    private static final long serialVersionUID = 1L;

    /** Zusatzrand um die äußerste Bahn (Partikel, Schweife, Chips). */
    private static final int PAD = 46;

    private final FOrbitSelect owner;

    private JLayeredPane host;
    private Timer timer;
    private FOrbitPhase phase = FOrbitPhase.COLLAPSED;

    // ---- Animationszustand ----
    private double expand;          // 0..1, mit Überschwingen
    private double expandVel;
    private double veil;            // 0..1
    private double veilTarget = 1.0;

    private double captureProg;     // 0..1
    private int    captureIndex = -1;
    private double flash;           // 1 -> 0

    private int hoverIndex = -1;

    // ---- Elementzustand (Länge == Elementanzahl) ----
    private double[] angle    = new double[0];
    private double[] hoverAmt = new double[0];
    private double[] px       = new double[0];
    private double[] py       = new double[0];
    private double[] depth    = new double[0];
    private double[] scale    = new double[0];
    private double[] alpha    = new double[0];
    private boolean[] match   = new boolean[0];

    private String filter = "";

    // ---- Geometrie ----
    private int cx, cy, radius;

    private transient FGlowBuffer glow;

    FOrbitSelectPopup(FOrbitSelect owner) {
        this.owner = owner;
        setOpaque(false);
        setFocusable(true);
        setDoubleBuffered(true);
        installHandlers();
    }

    // ============================================================ Lebenszyklus

    /** Hängt das Overlay ein und startet die Expansion. {@code false} bei fehlendem RootPane. */
    boolean attach() {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return false;

        host = root.getLayeredPane();
        host.add(this, JLayeredPane.POPUP_LAYER);
        setBounds(0, 0, host.getWidth(), host.getHeight());

        initElements();
        computeCenter();

        phase      = FOrbitPhase.EXPANDING;
        expand     = 0.02;
        expandVel  = 0.0;
        veil       = 0.0;
        veilTarget = 1.0;
        flash      = 0.0;
        captureProg = 0.0;
        captureIndex = -1;
        hoverIndex = -1;
        filter = "";

        requestFocusInWindow();
        startTimer();
        host.repaint();
        return true;
    }

    /** Leitet das Zurückkollabieren ein (Abbruch ohne Auswahl). */
    void beginClose() {
        if (phase == FOrbitPhase.COLLAPSING || phase == FOrbitPhase.COLLAPSED) return;
        phase = FOrbitPhase.COLLAPSING;
        veilTarget = 0.0;
        ensureRunning();
    }

    /** Sofortiges Aushängen ohne Animation. */
    void detachNow() {
        if (timer != null) timer.stop();
        phase = FOrbitPhase.COLLAPSED;
        if (host != null) {
            Rectangle r = getBounds();
            host.remove(this);
            host.repaint(r);
            host = null;
        }
        glow = null;
        owner.popupDetached(this);
    }

    boolean isLive() { return phase != FOrbitPhase.COLLAPSED && host != null; }

    FOrbitPhase getPhase() { return phase; }

    /** Zeichnet nur den Orbitbereich neu (bzw. alles, wenn der Schleier animiert). */
    void repaintOrbit() {
        if (host == null) return;
        if (phase == FOrbitPhase.EXPANDING || phase == FOrbitPhase.COLLAPSING) {
            repaint();
        } else {
            int r = radius + PAD;
            repaint(cx - r, cy - r, 2 * r, 2 * r);
        }
    }

    // ============================================================ Timer

    private void startTimer() {
        int interval = FTheme.getInstance().getAnimationConfig().timerIntervalMs;
        timer = new Timer(interval, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
        timer.setCoalesce(true);
        timer.start();
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) timer.start();
    }

    private void tick() {
        double thr = FTheme.getInstance().getAnimationConfig().settleThreshold;
        double dt  = Math.max(0.008, FTheme.getInstance().getAnimationConfig().timerIntervalMs / 1000.0);

        // ---- Schleier ----
        veil += (veilTarget - veil) * 0.20;
        if (Math.abs(veilTarget - veil) < thr) veil = veilTarget;

        // ---- Phasen ----
        switch (phase) {
            case EXPANDING: {
                // Feder mit Überschwingen: k = Steifigkeit, d = Dämpfung
                expandVel += (1.0 - expand) * 0.070 - expandVel * 0.215;
                expand    += expandVel;
                if (Math.abs(1.0 - expand) < thr && Math.abs(expandVel) < thr) {
                    expand = 1.0;
                    expandVel = 0.0;
                    phase = FOrbitPhase.ORBITING;
                }
                break;
            }
            case CAPTURING: {
                captureProg += (1.05 - captureProg) * 0.115;
                if (captureProg >= 0.985) {
                    captureProg = 1.0;
                    if (flash <= 0.0) {
                        flash = 1.0;
                        owner.commitSelection(captureIndex);
                    }
                }
                if (flash > 0.0) {
                    flash -= 0.055;
                    if (flash <= 0.0) {
                        flash = 0.0;
                        phase = FOrbitPhase.COLLAPSING;
                        veilTarget = 0.0;
                    }
                }
                break;
            }
            case COLLAPSING: {
                expand += (0.0 - expand) * 0.26;
                if (expand < 0.015 && veil < 0.02) {
                    detachNow();
                    return;
                }
                break;
            }
            default:
                break;
        }

        // ---- Rotation + Hover-Easing ----
        boolean spin = owner.isAnimated()
                    && (phase == FOrbitPhase.EXPANDING || phase == FOrbitPhase.ORBITING);
        FOrbitSelectModel m = owner.getModel();
        if (m != null) {
            for (int i = 0; i < angle.length && i < m.getElementCount(); i++) {
                double target = (i == hoverIndex && match[i]) ? 1.0 : 0.0;
                hoverAmt[i] += (target - hoverAmt[i]) * (target > hoverAmt[i] ? 0.22 : 0.15);
                if (Math.abs(target - hoverAmt[i]) < thr) hoverAmt[i] = target;

                if (spin) {
                    FOrbitShell s = shellFor(m, i);
                    // Beim Überfliegen bremst das Elektron fast bis zum Stillstand ab
                    double brake = 1.0 - 0.86 * hoverAmt[i];
                    angle[i] += dt * s.getSignedSpeed() * owner.getSpinFactor() * brake;
                }
            }
        }

        repaintOrbit();
        if (phase == FOrbitPhase.EXPANDING || phase == FOrbitPhase.COLLAPSING) repaint();
    }

    // ============================================================ Layout

    private void initElements() {
        FOrbitSelectModel m = owner.getModel();
        int n = m == null ? 0 : m.getElementCount();

        angle    = new double[n];
        hoverAmt = new double[n];
        px       = new double[n];
        py       = new double[n];
        depth    = new double[n];
        scale    = new double[n];
        alpha    = new double[n];
        match    = new boolean[n];

        if (m == null) return;

        // Elemente je Schale zählen, dann gleichmäßig verteilen
        int shellCount = Math.max(1, m.getShellCount());
        int[] perShell = new int[shellCount];
        for (int i = 0; i < n; i++) perShell[shellIndex(m, i)]++;

        int[] seen = new int[shellCount];
        for (int i = 0; i < n; i++) {
            int si = shellIndex(m, i);
            FOrbitShell s = m.getShell(si);
            int k = seen[si]++;
            int cnt = Math.max(1, perShell[si]);
            angle[i] = s.getPhase() + 2.0 * Math.PI * k / cnt;
            match[i] = true;
        }
    }

    private int shellIndex(FOrbitSelectModel m, int i) {
        FOrbitElement e = m.getElement(i);
        int si = e == null ? 0 : e.getShell();
        int max = Math.max(1, m.getShellCount()) - 1;
        return si < 0 ? 0 : (si > max ? max : si);
    }

    private FOrbitShell shellFor(FOrbitSelectModel m, int i) {
        return m.getShell(shellIndex(m, i));
    }

    private void computeCenter() {
        Point p;
        try {
            p = SwingUtilities.convertPoint(owner, owner.getWidth() / 2,
                                                   owner.getHeight() / 2, this);
        } catch (RuntimeException ex) {
            p = new Point(getWidth() / 2, getHeight() / 2);
        }

        int avail = Math.max(40, Math.min(getWidth(), getHeight()) / 2 - PAD);
        radius = Math.min(owner.getOrbitRadius(), avail);

        int lim = radius + PAD;
        cx = getWidth()  > 2 * lim ? clamp(p.x, lim, getWidth()  - lim) : getWidth()  / 2;
        cy = getHeight() > 2 * lim ? clamp(p.y, lim, getHeight() - lim) : getHeight() / 2;
    }

    /** Berechnet Position, Tiefe, Skalierung und Deckkraft aller Elemente. */
    private void layoutElements(FOrbitSelectModel m) {
        int n = Math.min(angle.length, m.getElementCount());
        String needle = filter.toLowerCase();

        for (int i = 0; i < n; i++) {
            FOrbitElement e = m.getElement(i);
            FOrbitShell   s = shellFor(m, i);
            match[i] = e != null && e.matches(needle);

            double rx = radius * s.getRadiusFactor() * expand;
            double a  = angle[i];

            // Einfang: Spiralbahn nach innen, die übrigen driften nach außen und verblassen
            double aMul = 1.0;
            double sMul = 1.0;
            double fade = 1.0;
            if (phase == FOrbitPhase.CAPTURING) {
                double t = captureProg;
                if (i == captureIndex) {
                    aMul = Math.pow(1.0 - t, 1.7);
                    a   += t * 7.0;
                    sMul = 1.0 + 1.15 * Math.sin(t * Math.PI);
                } else {
                    aMul = 1.0 + 0.42 * t;
                    fade = Math.max(0.0, 1.0 - t * 1.35);
                }
            }
            rx *= aMul;

            double ry = rx * (1.0 - s.getSquash());
            double lx = rx * Math.cos(a);
            double ly = ry * Math.sin(a);
            double d  = Math.sin(a);                       // -1 = hinten, +1 = vorne

            double inc = s.getInclination();
            double ci = Math.cos(inc), si2 = Math.sin(inc);
            px[i] = cx + lx * ci - ly * si2;
            py[i] = cy + lx * si2 + ly * ci;

            depth[i] = d;
            double front = (d + 1.0) * 0.5;                // 0..1
            double mass  = e == null ? 1.0 : e.getMass();
            scale[i] = (0.66 + 0.34 * front) * mass * sMul * (1.0 + 0.35 * hoverAmt[i]);

            double base = 0.42 + 0.58 * front;
            if (!match[i]) base *= 0.16;
            if (e != null && !e.isEnabled()) base *= 0.35;
            alpha[i] = clamp01(base * expand * fade);
        }
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        FOrbitSelectModel m = owner.getModel();
        if (m == null || m.getElementCount() == 0) return;

        computeCenter();
        if (angle.length != m.getElementCount()) initElements();
        layoutElements(m);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            paintVeil(g2);
            paintTracks(g2, m, false);          // hintere Bahnhälften
            paintBloom(g2, m);
            paintParticles(g2, m, true);        // Elemente hinter dem Kern
            paintNucleus(g2, m);
            paintTracks(g2, m, true);           // vordere Bahnhälften
            paintParticles(g2, m, false);       // Elemente vor dem Kern
            paintChips(g2, m);
            paintFlash(g2);
            paintHint(g2, m);
        } finally {
            g2.dispose();
        }
    }

    private void paintVeil(Graphics2D g2) {
        if (veil <= 0.005) return;
        Color v = owner.getVeilColor();
        g2.setColor(FColors.withAlpha(v, (float) (owner.getVeilAlpha() * veil)));
        g2.fillRect(0, 0, getWidth(), getHeight());

        // Sanfter Lichthof um das Zentrum, damit die Bahnen nicht im Schwarz absaufen
        float r = Math.max(24f, radius * 1.5f);
        try {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), r,
                    new float[] { 0f, 1f },
                    new Color[] {
                        FColors.withAlpha(owner.getGlowColor(), (float) (0.10 * veil)),
                        FColors.withAlpha(owner.getGlowColor(), 0f)
                    }));
            g2.fillRect(Math.round(cx - r), Math.round(cy - r),
                        Math.round(2 * r), Math.round(2 * r));
        } catch (IllegalArgumentException ignore) {
            // Radius 0 bei degenerierter Geometrie – Lichthof entfällt
        }
    }

    private void paintTracks(Graphics2D g2, FOrbitSelectModel m, boolean front) {
        if (expand < 0.02) return;
        int shells = Math.max(1, m.getShellCount());
        g2.setStroke(new BasicStroke(owner.getTrackStroke(), BasicStroke.CAP_ROUND,
                                     BasicStroke.JOIN_ROUND));

        for (int si = 0; si < shells; si++) {
            FOrbitShell s = m.getShell(si);
            double rx = radius * s.getRadiusFactor() * expand;
            if (phase == FOrbitPhase.CAPTURING) rx *= Math.max(0.0, 1.0 - captureProg);
            if (rx < 3) continue;
            double ry = rx * (1.0 - s.getSquash());

            Color base = s.getTrackColor() != null ? s.getTrackColor() : owner.getTrackColor();
            float a = (float) (owner.getTrackAlpha() * expand * (front ? 1.0 : 0.34));
            if (phase == FOrbitPhase.CAPTURING) a *= (float) Math.max(0.0, 1.0 - captureProg);
            if (a <= 0.004f) continue;

            Graphics2D t = (Graphics2D) g2.create();
            t.translate(cx, cy);
            t.rotate(s.getInclination());
            t.setColor(FColors.withAlpha(base, a));
            // Java2D-Winkel laufen gegen den Uhrzeigersinn: 0..180 ist die obere = hintere Hälfte
            t.draw(new Arc2D.Double(-rx, -ry, 2 * rx, 2 * ry,
                                    front ? 180 : 0, 180, Arc2D.OPEN));
            t.dispose();
        }
    }

    private void paintBloom(Graphics2D g2, FOrbitSelectModel m) {
        if (!owner.isBloomEnabled() || owner.getBloomAlpha() <= 0.01f || expand < 0.05) return;

        int lim = radius + PAD;
        int bx = cx - lim, by = cy - lim, bw = 2 * lim, bh = 2 * lim;
        if (bw < 4 || bh < 4) return;

        if (glow == null) glow = new FGlowBuffer(bw, bh);
        else glow.resize(bw, bh);
        glow.clear();

        int n = Math.min(px.length, m.getElementCount());
        for (int i = 0; i < n; i++) {
            if (alpha[i] < 0.03) continue;
            Color c = colorOf(m, i);
            double r = owner.getParticleRadius() * scale[i] * (2.5 + 1.4 * hoverAmt[i]);
            glow.addDisc(px[i] - bx, py[i] - by, r,
                         c.getRed(), c.getGreen(), c.getBlue(),
                         0.20 * alpha[i] + 0.30 * hoverAmt[i]);
        }

        if (owner.isNucleusVisible() && owner.getNucleusRadius() > 0) {
            Color c = owner.getNucleusColor();
            glow.addDisc(cx - bx, cy - by, owner.getNucleusRadius() * 2.4 * expand,
                         c.getRed(), c.getGreen(), c.getBlue(), 0.30 * expand);
        }
        if (flash > 0.0) {
            Color c = owner.getCaptureColor();
            glow.addDisc(cx - bx, cy - by, owner.getNucleusRadius() * (2.0 + 7.0 * (1.0 - flash)),
                         c.getRed(), c.getGreen(), c.getBlue(), 0.85 * flash);
        }

        java.awt.Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                clamp01((float) (owner.getBloomAlpha() * expand))));
        g2.translate(bx, by);
        glow.drawTo(g2);
        g2.translate(-bx, -by);
        g2.setComposite(old);
    }

    private void paintParticles(Graphics2D g2, FOrbitSelectModel m, boolean back) {
        int n = Math.min(px.length, m.getElementCount());
        // Innerhalb der Hälfte von hinten nach vorne zeichnen (einfache Einfügesortierung)
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = Integer.valueOf(i);
        java.util.Arrays.sort(order, new java.util.Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                return Double.compare(depth[a.intValue()], depth[b.intValue()]);
            }
        });

        for (int oi = 0; oi < n; oi++) {
            int i = order[oi].intValue();
            boolean isBack = depth[i] < 0;
            if (isBack != back) continue;
            if (alpha[i] < 0.02) continue;
            paintParticle(g2, m, i);
        }
    }

    private void paintParticle(Graphics2D g2, FOrbitSelectModel m, int i) {
        FOrbitElement e = m.getElement(i);
        Color c = colorOf(m, i);
        double r = Math.max(1.0, owner.getParticleRadius() * scale[i]);
        float  a = (float) alpha[i];

        // ---- Kometenschweif entlang der Bahn ----
        if (owner.isTrailsVisible() && owner.getTrailLength() > 0.01 && phase != FOrbitPhase.CAPTURING) {
            FOrbitShell s = shellFor(m, i);
            int steps = 7;
            for (int k = steps; k >= 1; k--) {
                double back = owner.getTrailLength() * k / steps
                            * (s.isClockwise() ? -1 : 1);
                Point2D p = pointOn(s, angle[i] + back, expand);
                double rr = r * (1.0 - 0.62 * k / (double) steps);
                float  aa = a * (float) (0.30 * (1.0 - (double) k / steps));
                if (aa < 0.012f || rr < 0.6) continue;
                g2.setColor(FColors.withAlpha(c, aa));
                g2.fill(new Ellipse2D.Double(p.getX() - rr, p.getY() - rr, 2 * rr, 2 * rr));
            }
        }

        double x = px[i], y = py[i];
        Shape sphere = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);

        // ---- Halo bei Hover ----
        if (hoverAmt[i] > 0.01) {
            double hr = r * (1.9 + 0.6 * hoverAmt[i]);
            g2.setColor(FColors.withAlpha(owner.getGlowColor(), (float) (0.22 * hoverAmt[i] * a)));
            g2.fill(new Ellipse2D.Double(x - hr, y - hr, 2 * hr, 2 * hr));
        }

        // ---- Glaskörper ----
        try {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(x - r * 0.35, y - r * 0.40), (float) (r * 1.75),
                    new float[] { 0f, 0.55f, 1f },
                    new Color[] {
                        FColors.withAlpha(FColors.lighten(c, 0.55f), a),
                        FColors.withAlpha(c, a),
                        FColors.withAlpha(FColors.darken(c, 0.55f), a)
                    }));
            g2.fill(sphere);
        } catch (IllegalArgumentException ex) {
            g2.setColor(FColors.withAlpha(c, a));
            g2.fill(sphere);
        }

        // ---- Rim + Glanzpunkt ----
        g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.75f), a * 0.75f));
        g2.setStroke(new BasicStroke((float) Math.max(0.7, r * 0.11)));
        g2.draw(sphere);

        double sr = r * 0.30;
        g2.setColor(FColors.withAlpha(Color.WHITE, a * 0.55f));
        g2.fill(new Ellipse2D.Double(x - r * 0.42, y - r * 0.52, 2 * sr, 2 * sr));

        // ---- Auswahlring des aktuell gesetzten Werts ----
        if (i == m.getSelectedIndex() && phase != FOrbitPhase.CAPTURING) {
            double rr = r * 1.55;
            g2.setColor(FColors.withAlpha(owner.getCaptureColor(), a * 0.85f));
            g2.setStroke(new BasicStroke((float) Math.max(0.8, r * 0.13)));
            g2.draw(new Ellipse2D.Double(x - rr, y - rr, 2 * rr, 2 * rr));
        }

        // ---- Glyph ----
        if (e != null && e.getIcon() != null && r >= 7) {
            int dim = (int) Math.round(r * 1.25);
            Graphics2D ig = (Graphics2D) g2.create();
            ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ig.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            ig.translate(x - dim / 2.0, y - dim / 2.0);
            try {
                ((FIcon) e.getIcon()).paintGlyph(ig, dim);
            } catch (RuntimeException ignore) {
                // defektes Fremd-Glyph darf den Paint-Pfad nicht abbrechen
            }
            ig.dispose();
        }
    }

    private void paintNucleus(Graphics2D g2, FOrbitSelectModel m) {
        if (!owner.isNucleusVisible() || owner.getNucleusRadius() <= 0) return;
        double r = owner.getNucleusRadius() * expand
                 * (phase == FOrbitPhase.CAPTURING ? 1.0 + 0.55 * captureProg : 1.0);
        if (r < 1) return;

        Color c = owner.getNucleusColor();
        float a = (float) clamp01(expand);

        // Pulsierender Kern
        double pulse = 1.0 + 0.05 * Math.sin(System.currentTimeMillis() / 420.0);
        r *= pulse;

        Shape core = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        try {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(cx - r * 0.3, cy - r * 0.35), (float) (r * 1.8),
                    new float[] { 0f, 0.6f, 1f },
                    new Color[] {
                        FColors.withAlpha(FColors.lighten(c, 0.60f), a),
                        FColors.withAlpha(c, a),
                        FColors.withAlpha(FColors.darken(c, 0.60f), a)
                    }));
            g2.fill(core);
        } catch (IllegalArgumentException ex) {
            g2.setColor(FColors.withAlpha(c, a));
            g2.fill(core);
        }
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), a * 0.9f));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, r * 0.09)));
        g2.draw(core);

        g2.setColor(FColors.withAlpha(Color.WHITE, a * 0.45f));
        g2.fill(new Ellipse2D.Double(cx - r * 0.45, cy - r * 0.55, r * 0.45, r * 0.45));
    }

    private void paintChips(Graphics2D g2, FOrbitSelectModel m) {
        if (phase == FOrbitPhase.CAPTURING) return;
        boolean always = owner.isAlwaysShowLabels();
        if (!always && !owner.isHoverChipVisible()) return;

        FTheme t = FTheme.getInstance();
        int n = Math.min(px.length, m.getElementCount());
        for (int i = 0; i < n; i++) {
            double vis = always ? Math.max(0.55, hoverAmt[i]) : hoverAmt[i];
            if (vis < 0.03 || alpha[i] < 0.05) continue;
            FOrbitElement e = m.getElement(i);
            if (e == null) continue;
            paintChip(g2, t, e, px[i], py[i],
                      owner.getParticleRadius() * scale[i],
                      (float) (vis * alpha[i]),
                      always && hoverAmt[i] < 0.5);
        }
    }

    private void paintChip(Graphics2D g2, FTheme t, FOrbitElement e,
                           double x, double y, double pr, float a, boolean compact) {
        Font fLabel = t.getFont(FFontRole.LABEL);
        Font fSub   = t.getFont(FFontRole.CAPTION);

        g2.setFont(fLabel);
        FontMetrics fm = g2.getFontMetrics();
        String label = e.getLabel();
        String sub   = compact ? null : e.getDetail();

        int tw = fm.stringWidth(label);
        int th = fm.getHeight();
        int sh = 0, sw = 0;
        if (sub != null && sub.length() > 0) {
            FontMetrics fms = g2.getFontMetrics(fSub);
            sw = fms.stringWidth(sub);
            sh = fms.getHeight();
        }

        int padX = 9, padY = 5;
        int w = Math.max(tw, sw) + 2 * padX;
        int h = th + sh + 2 * padY;

        // Chip nach außen versetzen und am Rand einklemmen
        double dirX = x - cx, dirY = y - cy;
        double len = Math.max(1.0, Math.sqrt(dirX * dirX + dirY * dirY));
        double off = pr + 14;
        int bx = (int) Math.round(x + dirX / len * off - w / 2.0);
        int by = (int) Math.round(y + dirY / len * off - h / 2.0);
        bx = clamp(bx, 4, Math.max(4, getWidth() - w - 4));
        by = clamp(by, 4, Math.max(4, getHeight() - h - 4));

        Shape box = new RoundRectangle2D.Float(bx, by, w, h, 12, 12);

        g2.setColor(FColors.withAlpha(t.getShadow(), a * 0.5f));
        g2.fill(new RoundRectangle2D.Float(bx + 1.5f, by + 2.5f, w, h, 12, 12));

        g2.setColor(FColors.withAlpha(FColors.darken(t.getSurface(), 0.10f), a * 0.92f));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(t.getGlassRim(), a * 0.85f));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(box);

        g2.setColor(FColors.withAlpha(t.getGlassHighlight(), a * 0.28f));
        g2.fill(new RoundRectangle2D.Float(bx + 1f, by + 1f, w - 2f, h * 0.45f, 11, 11));

        g2.setFont(fLabel);
        g2.setColor(FColors.withAlpha(t.getText(), a));
        g2.drawString(label, bx + padX, by + padY + fm.getAscent());

        if (sub != null && sub.length() > 0) {
            g2.setFont(fSub);
            FontMetrics fms = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(t.getTextMuted(), a * 0.9f));
            g2.drawString(sub, bx + padX, by + padY + th + fms.getAscent() - 1);
        }
    }

    private void paintFlash(Graphics2D g2) {
        if (flash <= 0.0) return;
        double t = 1.0 - flash;
        double r = owner.getNucleusRadius() * (1.5 + 9.0 * t) + 8;
        g2.setColor(FColors.withAlpha(owner.getCaptureColor(), (float) (0.85 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, 7.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));

        double r2 = r * 0.62;
        g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.45 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(0.8, 3.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r2, cy - r2, 2 * r2, 2 * r2));
    }

    private void paintHint(Graphics2D g2, FOrbitSelectModel m) {
        if (phase == FOrbitPhase.CAPTURING || phase == FOrbitPhase.COLLAPSING) return;
        FTheme t = FTheme.getInstance();
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        String s;
        if (filter.length() > 0) {
            int hits = 0;
            for (int i = 0; i < match.length; i++) if (match[i]) hits++;
            s = "Filter: " + filter + "   (" + hits + "/" + m.getElementCount() + ")";
        } else if (owner.isTypeAheadEnabled()) {
            s = "Tippen filtert  ·  Pfeiltasten wechseln  ·  ENTER wählt  ·  ESC schließt";
        } else {
            s = "Pfeiltasten wechseln  ·  ENTER wählt  ·  ESC schließt";
        }

        int w = fm.stringWidth(s);
        int x = cx - w / 2;
        int y = cy + radius + PAD - 14;
        if (y > getHeight() - 8) y = getHeight() - 8;

        float a = (float) (0.85 * expand);
        g2.setColor(FColors.withAlpha(t.getShadow(), a * 0.55f));
        g2.fill(new RoundRectangle2D.Float(x - 10, y - fm.getAscent() - 5,
                                           w + 20, fm.getHeight() + 8, 10, 10));
        g2.setColor(FColors.withAlpha(filter.length() > 0 ? t.getText() : t.getTextMuted(), a));
        g2.drawString(s, x, y);
    }

    private Color colorOf(FOrbitSelectModel m, int i) {
        FOrbitElement e = m.getElement(i);
        if (e != null && e.getColor() != null) return e.getColor();
        return owner.getElectronColor();
    }

    /** Bahnpunkt einer Schale beim Winkel {@code a} (für Schweife). */
    private Point2D pointOn(FOrbitShell s, double a, double ex) {
        double rx = radius * s.getRadiusFactor() * ex;
        double ry = rx * (1.0 - s.getSquash());
        double lx = rx * Math.cos(a);
        double ly = ry * Math.sin(a);
        double ci = Math.cos(s.getInclination()), si = Math.sin(s.getInclination());
        return new Point2D.Double(cx + lx * ci - ly * si, cy + lx * si + ly * ci);
    }

    // ============================================================ Interaktion

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }

            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (phase != FOrbitPhase.ORBITING && phase != FOrbitPhase.EXPANDING) return;
                int hit = elementAt(e.getX(), e.getY());
                if (hit >= 0) {
                    capture(hit);
                } else {
                    double dx = e.getX() - cx, dy = e.getY() - cy;
                    if (Math.sqrt(dx * dx + dy * dy) > radius + PAD * 0.5) beginClose();
                }
            }

            @Override public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                step(e.getWheelRotation() > 0 ? 1 : -1);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { handleKeyPressed(e); }
            @Override public void keyTyped(KeyEvent e)   { handleKeyTyped(e); }
        });
    }

    private void handleKeyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_ESCAPE) {
            if (filter.length() > 0) { filter = ""; repaintOrbit(); }
            else beginClose();
            e.consume();
        } else if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) {
            int idx = hoverIndex >= 0 ? hoverIndex : firstMatch();
            if (idx >= 0) capture(idx);
            e.consume();
        } else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_DOWN) {
            step(1);
            e.consume();
        } else if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_UP) {
            step(-1);
            e.consume();
        } else if (k == KeyEvent.VK_BACK_SPACE) {
            if (owner.isTypeAheadEnabled() && filter.length() > 0) {
                filter = filter.substring(0, filter.length() - 1);
                syncHoverToFilter();
                repaintOrbit();
            }
            e.consume();
        }
    }

    private void handleKeyTyped(KeyEvent e) {
        if (!owner.isTypeAheadEnabled()) return;
        char c = e.getKeyChar();
        if (c < ' ' || c == KeyEvent.CHAR_UNDEFINED) return;
        if (filter.length() >= 24) return;
        filter += c;
        syncHoverToFilter();
        repaintOrbit();
    }

    /** Verschiebt den Hover um {@code dir} Positionen über die passenden Elemente. */
    private void step(int dir) {
        FOrbitSelectModel m = owner.getModel();
        if (m == null) return;
        int n = m.getElementCount();
        if (n == 0) return;
        int start = hoverIndex < 0 ? (dir > 0 ? -1 : 0) : hoverIndex;
        for (int s = 1; s <= n; s++) {
            int i = ((start + dir * s) % n + n) % n;
            FOrbitElement e = m.getElement(i);
            if (match[i] && e != null && e.isEnabled()) {
                setHover(i);
                return;
            }
        }
    }

    private int firstMatch() {
        FOrbitSelectModel m = owner.getModel();
        if (m == null) return -1;
        for (int i = 0; i < match.length && i < m.getElementCount(); i++) {
            FOrbitElement e = m.getElement(i);
            if (match[i] && e != null && e.isEnabled()) return i;
        }
        return -1;
    }

    /** Nach Filteränderung den Hover auf ein weiterhin passendes Element ziehen. */
    private void syncHoverToFilter() {
        FOrbitSelectModel m = owner.getModel();
        if (m == null) return;
        String needle = filter.toLowerCase();
        for (int i = 0; i < match.length && i < m.getElementCount(); i++) {
            FOrbitElement e = m.getElement(i);
            match[i] = e != null && e.matches(needle);
        }
        if (hoverIndex >= 0 && hoverIndex < match.length && !match[hoverIndex]) setHover(-1);
        if (hoverIndex < 0 && filter.length() > 0) setHover(firstMatch());
    }

    private void updateHover(int mx, int my) {
        setHover(elementAt(mx, my));
    }

    private void setHover(int idx) {
        if (idx == hoverIndex) return;
        hoverIndex = idx;
        owner.fireHover(idx);
        ensureRunning();
        repaintOrbit();
    }

    /** Index des Elements unter {@code (mx,my)}; bevorzugt vordere Elemente. */
    private int elementAt(int mx, int my) {
        FOrbitSelectModel m = owner.getModel();
        if (m == null) return -1;
        int n = Math.min(px.length, m.getElementCount());
        int best = -1;
        double bestDepth = Double.NEGATIVE_INFINITY;

        for (int i = 0; i < n; i++) {
            if (!match[i] || alpha[i] < 0.08) continue;
            FOrbitElement e = m.getElement(i);
            if (e == null || !e.isEnabled()) continue;
            double r = Math.max(8.0, owner.getParticleRadius() * scale[i] * 1.55);
            double dx = mx - px[i], dy = my - py[i];
            if (dx * dx + dy * dy <= r * r && depth[i] > bestDepth) {
                best = i;
                bestDepth = depth[i];
            }
        }
        return best;
    }

    /** Startet den Einfang-Vorgang für {@code index}. */
    private void capture(int index) {
        FOrbitSelectModel m = owner.getModel();
        if (m == null) return;
        FOrbitElement e = m.getElement(index);
        if (e == null || !e.isEnabled()) return;

        captureIndex = index;
        captureProg  = 0.0;
        flash        = 0.0;
        hoverIndex   = -1;
        phase        = FOrbitPhase.CAPTURING;
        ensureRunning();
        repaint();
    }

    // ============================================================ Hilfen

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
