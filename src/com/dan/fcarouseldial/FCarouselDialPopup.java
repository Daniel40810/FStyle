package com.dan.fcarouseldial;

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
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Das Zifferblatt-Overlay der {@link FCarouselDial}.
 *
 * <p>Hängt sich in die {@link JLayeredPane} des Fensters (kein {@code JWindow},
 * daher kein Fokus- oder Z-Order-Flackern) und malt Schleier, Kammer,
 * Messscheibe, Tick-Marken, Skalenbeschriftung, Lichtstrahl, Nabe und Readout
 * selbst.</p>
 *
 * <p>Alle Bewegungen laufen über <b>einen</b> 16&nbsp;ms-Timer. Die Drehung ist
 * eine echte Simulation: beim Ziehen wird die Winkelgeschwindigkeit aus der
 * Mausbewegung mitgeführt, nach dem Loslassen läuft die Scheibe mit
 * {@code angleVel *= friction} aus, und unterhalb einer Restdrehzahl übernimmt
 * eine gedämpfte Feder ({@code detentGrip}) und zieht sie mit Überschwingen in
 * die nächste Rastung.</p>
 *
 * <p>Paketprivat &mdash; Instanzen entstehen ausschließlich über
 * {@link FCarouselDial#openDial()}.</p>
 *
 * @author com.dan
 */
class FCarouselDialPopup extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int PAD     = 24;
    private static final int HEADER  = 30;
    private static final int READOUT = 52;
    /** Bildschirmwinkel der aktiven Position: oben (12 Uhr). */
    private static final double TOP = -Math.PI / 2.0;
    /** Unterhalb dieser Restdrehzahl (rad/Frame) greift die Rastfeder. */
    private static final double SETTLE_SPEED = 0.010;

    private final FCarouselDial owner;

    private JLayeredPane host;
    private Timer timer;
    private FDialPhase phase = FDialPhase.CLOSED;

    // ---- Animationszustand ----
    private double open;
    private double openVel;
    private double veil;
    private double veilTarget = 1.0;
    private double clock;

    /** Drehwinkel der Scheibe; Position {@code i} steht oben, wenn {@code angle == i*step}. */
    private double angle;
    private double angleVel;

    private boolean dragging;
    private double  dragLastAngle;

    /**
     * Erzwungener Zielwinkel für {@link #rotateTo(int)}; {@link Double#NaN} =
     * frei. Ohne ihn würde die Rastfeder sofort zur <em>nächstgelegenen</em>
     * Rastung zurückziehen und ein gezieltes Anspringen wäre unmöglich.
     */
    private double forcedTarget = Double.NaN;

    private int    activeIndex;
    private int    lastDetent = Integer.MIN_VALUE;
    private int    tickFlashIdx = -1;
    private double tickFlashAmt;

    private int    lockIndex = -1;
    private double lockProg;
    private double flash;

    private int hoverIndex = -1;
    private double[] hoverAmt = new double[0];
    private boolean[] match   = new boolean[0];
    private String filter = "";

    // ---- Geometrie ----
    private int panelX, panelY, panelW, panelH;
    private int cx, cy, radius;
    private int readoutY;

    private transient FGlowBuffer glow;

    FCarouselDialPopup(FCarouselDial owner) {
        this.owner = owner;
        setOpaque(false);
        setFocusable(true);
        setDoubleBuffered(true);
        installHandlers();
    }

    // ============================================================ Lebenszyklus

    /** Hängt das Overlay ein und rastet auf der Auswahl ein. {@code false} ohne RootPane. */
    boolean attach() {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return false;

        host = root.getLayeredPane();
        host.add(this, JLayeredPane.POPUP_LAYER);
        setBounds(0, 0, host.getWidth(), host.getHeight());

        initEntries();

        int sel = Math.max(0, owner.getSelectedIndex());
        angle      = sel * step();
        angleVel   = 0.0;
        activeIndex = sel;
        lastDetent = sel;

        phase      = FDialPhase.OPENING;
        open       = 0.04;
        openVel    = 0.0;
        veil       = 0.0;
        veilTarget = 1.0;
        clock      = 0.0;
        lockIndex  = -1;
        lockProg   = 0.0;
        flash      = 0.0;
        hoverIndex = -1;
        filter     = "";
        tickFlashIdx = -1;
        tickFlashAmt = 0.0;
        forcedTarget = Double.NaN;

        computeLayout();
        requestFocusInWindow();
        startTimer();
        host.repaint();
        return true;
    }

    /** Leitet das Schließen ein (Abbruch ohne Auswahl). */
    void beginClose() {
        if (phase == FDialPhase.CLOSING || phase == FDialPhase.CLOSED) return;
        phase = FDialPhase.CLOSING;
        veilTarget = 0.0;
        ensureRunning();
    }

    /** Sofortiges Aushängen ohne Animation. */
    void detachNow() {
        if (timer != null) timer.stop();
        phase = FDialPhase.CLOSED;
        if (host != null) {
            Rectangle r = getBounds();
            host.remove(this);
            host.repaint(r);
            host = null;
        }
        glow = null;
        owner.popupDetached(this);
    }

    boolean isLive() { return phase != FDialPhase.CLOSED && host != null; }

    FDialPhase getPhase() { return phase; }

    /** Zeichnet die Kammer neu (bzw. alles, wenn Schleier oder Auffahrt animieren). */
    void repaintDial() {
        if (host == null) return;
        if (phase == FDialPhase.CLOSING || open < 0.99) {
            repaint();
        } else {
            repaint(panelX - 24, panelY - 24, panelW + 48, panelH + 48);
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
        clock += dt;

        veil += (veilTarget - veil) * 0.20;
        if (Math.abs(veilTarget - veil) < thr) veil = veilTarget;

        switch (phase) {
            case OPENING: {
                springOpen(thr);
                stepSettle(thr);
                if (open >= 1.0 && Math.abs(angleVel) < thr) phase = FDialPhase.IDLE;
                break;
            }
            case IDLE: {
                springOpen(thr);
                break;
            }
            case SPINNING: {
                springOpen(thr);
                if (!dragging) {
                    angle += angleVel;
                    angleVel *= owner.getFriction();
                    clampAngle();
                    if (Math.abs(angleVel) < SETTLE_SPEED) phase = FDialPhase.SETTLING;
                }
                break;
            }
            case SETTLING: {
                springOpen(thr);
                stepSettle(thr);
                if (Math.abs(angleVel) < thr
                        && Math.abs(settleTargetAngle() - angle) < thr) {
                    angle = settleTargetAngle();
                    angleVel = 0.0;
                    forcedTarget = Double.NaN;
                    phase = FDialPhase.IDLE;
                }
                break;
            }
            case LOCKING: {
                lockProg += (1.06 - lockProg) * 0.13;
                stepSettle(thr);
                if (lockProg >= 0.985) {
                    lockProg = 1.0;
                    if (flash <= 0.0) {
                        flash = 1.0;
                        owner.commitSelection(lockIndex);
                    }
                }
                if (flash > 0.0) {
                    flash -= 0.055;
                    if (flash <= 0.0) {
                        flash = 0.0;
                        phase = FDialPhase.CLOSING;
                        veilTarget = 0.0;
                    }
                }
                break;
            }
            case CLOSING: {
                open += (0.0 - open) * 0.26;
                if (open < 0.015 && veil < 0.02) {
                    detachNow();
                    return;
                }
                break;
            }
            default:
                break;
        }

        updateActiveIndex();

        // Tick-Blitz abklingen lassen
        if (tickFlashAmt > 0.0) {
            tickFlashAmt -= 0.10;
            if (tickFlashAmt < 0.0) tickFlashAmt = 0.0;
        }

        // Hover-Easing
        FCarouselDialModel m = owner.getModel();
        if (m != null) {
            for (int i = 0; i < hoverAmt.length && i < m.getEntryCount(); i++) {
                double t = (i == hoverIndex && match[i]) ? 1.0 : 0.0;
                hoverAmt[i] += (t - hoverAmt[i]) * (t > hoverAmt[i] ? 0.26 : 0.16);
                if (Math.abs(t - hoverAmt[i]) < thr) hoverAmt[i] = t;
            }
        }

        repaint();
    }

    private void springOpen(double thr) {
        openVel += (1.0 - open) * 0.075 - openVel * 0.225;
        open    += openVel;
        if (Math.abs(1.0 - open) < thr && Math.abs(openVel) < thr) {
            open = 1.0;
            openVel = 0.0;
        }
    }

    /** Gedämpfte Feder in die nächste Rastung &mdash; mit Überschwingen. */
    private void stepSettle(double thr) {
        if (!owner.isAnimated()) {
            angle = settleTargetAngle();
            angleVel = 0.0;
            return;
        }
        double target = settleTargetAngle();
        angleVel += (target - angle) * owner.getDetentGrip() - angleVel * 0.30;
        angle    += angleVel;
        clampAngle();
        if (Math.abs(target - angle) < thr && Math.abs(angleVel) < thr) {
            angle = target;
            angleVel = 0.0;
        }
    }

    /** Winkelabstand zweier Rastpositionen. */
    private double step() {
        double s = owner.getDetentAngle();
        return s <= 1e-6 ? Math.PI / 6 : s;
    }

    /**
     * Zielwinkel der nächstgelegenen wählbaren Rastung. Während
     * {@link FDialPhase#LOCKING} ist das Ziel fest die gewählte Position, damit
     * die Scheibe nicht kurz vor dem Abschluss noch woanders hin rutscht.
     */
    private double settleTargetAngle() {
        if (phase != FDialPhase.LOCKING && !Double.isNaN(forcedTarget)) return forcedTarget;
        int idx = phase == FDialPhase.LOCKING && lockIndex >= 0
                ? lockIndex : nearestSelectable(angle / step());
        if (idx < 0) return Math.round(angle / step()) * step();
        if (owner.getMode().isEndless()) {
            // Auf die zum aktuellen Winkel nächstliegende Umdrehung abbilden
            int n = entryCount();
            if (n <= 0) return angle;
            double raw = angle / step();
            double k = Math.round((raw - idx) / (double) n);
            return (idx + k * n) * step();
        }
        return idx * step();
    }

    /** Nächster wählbarer Index zu einer (gebrochenen) Rastposition. */
    private int nearestSelectable(double pos) {
        int n = entryCount();
        if (n <= 0) return -1;
        int base = (int) Math.round(pos);
        for (int d = 0; d <= n; d++) {
            for (int s = -1; s <= 1; s += 2) {
                int raw = base + d * s;
                int i = owner.getMode().isEndless() ? ((raw % n) + n) % n : raw;
                if (i < 0 || i >= n) continue;
                if (isSelectable(i)) return i;
                if (d == 0) break;
            }
        }
        return -1;
    }

    private boolean isSelectable(int i) {
        FCarouselDialModel m = owner.getModel();
        if (m == null) return false;
        FDialEntry e = m.getEntry(i);
        if (e == null || !e.isEnabled()) return false;
        return i < match.length && match[i];
    }

    private int entryCount() {
        FCarouselDialModel m = owner.getModel();
        return m == null ? 0 : m.getEntryCount();
    }

    /** Hält den Winkel bei Modi mit Anschlag im gültigen Bereich. */
    private void clampAngle() {
        if (owner.getMode().isEndless()) return;
        int n = entryCount();
        if (n <= 1) return;
        double max = (n - 1) * step();
        if (angle < 0) { angle = 0; if (angleVel < 0) angleVel = 0; }
        if (angle > max) { angle = max; if (angleVel > 0) angleVel = 0; }
    }

    /** Bestimmt die oben stehende Position und meldet neue Rastungen. */
    private void updateActiveIndex() {
        int n = entryCount();
        if (n <= 0) return;
        int raw = (int) Math.round(angle / step());
        int idx = owner.getMode().isEndless() ? ((raw % n) + n) % n
                                              : Math.max(0, Math.min(n - 1, raw));
        activeIndex = idx;

        if (idx != lastDetent) {
            lastDetent = idx;
            if (owner.isTickFlashEnabled()) {
                tickFlashIdx = idx;
                tickFlashAmt = 1.0;
            }
            owner.fireDetent(idx);
        }
    }

    // ============================================================ Layout

    private void initEntries() {
        int n = entryCount();
        hoverAmt = new double[n];
        match = new boolean[n];
        for (int i = 0; i < n; i++) match[i] = true;
    }

    private void computeLayout() {
        int w = Math.max(160, getWidth());
        int h = Math.max(160, getHeight());

        radius = owner.getDialRadius();
        int maxByH = (h - 24 - PAD * 2 - HEADER - READOUT - 30) / 2;
        int maxByW = (w - 48 - 200) / 2;
        radius = Math.max(50, Math.min(radius, Math.min(maxByH, maxByW)));

        panelW = Math.min(w - 48, 2 * radius + 200);
        if (panelW < 240) panelW = Math.max(140, w - 24);
        panelH = PAD + HEADER + 2 * radius + 30 + READOUT + PAD;

        panelX = (w - panelW) / 2;
        panelY = (h - panelH) / 2;

        cx = panelX + panelW / 2;
        cy = panelY + PAD + HEADER + radius + 12;
        readoutY = panelY + panelH - PAD - READOUT + 4;
    }

    /** Bildschirmwinkel der Position {@code i} in Radiant. */
    private double screenAngle(int i) {
        return TOP + i * step() - angle;
    }

    /** Winkelabstand zur aktiven Position oben, auf {@code [-π, π]} normiert. */
    private static double wrapPi(double a) {
        while (a >  Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }

    /** Tiefenfaktor 1 (oben, nah) bis 0 (unten, fern). */
    private double proximity(double screenA) {
        double d = wrapPi(screenA - TOP);
        return (Math.cos(d) + 1.0) * 0.5;
    }

    private double panelScale() {
        return 0.80 + 0.20 * Math.min(1.15, open);
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        FCarouselDialModel m = owner.getModel();
        if (m == null || m.getEntryCount() == 0) return;

        computeLayout();
        if (match.length != m.getEntryCount()) initEntries();

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            paintVeil(g2);
            if (open < 0.02) return;

            Graphics2D p = (Graphics2D) g2.create();
            try {
                double sc = panelScale();
                p.translate(0, panelY + panelH / 2.0);
                p.scale(1.0, sc);
                p.translate(0, -(panelY + panelH / 2.0));

                paintPanel(p);
                Shape oldClip = p.getClip();
                p.clip(new RoundRectangle2D.Float(panelX + 1f, panelY + 1f,
                        panelW - 2f, panelH - 2f, owner.getPanelArc(), owner.getPanelArc()));

                paintHeader(p, m);
                paintPlate(p);
                paintBloom(p, m);
                paintBeam(p);
                paintTicks(p, m);
                paintHub(p, m);
                paintPointer(p);
                paintFlash(p);
                paintReadout(p, m);

                p.setClip(oldClip);
            } finally {
                p.dispose();
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintVeil(Graphics2D g2) {
        if (veil <= 0.005) return;
        g2.setColor(FColors.withAlpha(owner.getVeilColor(), (float) (owner.getVeilAlpha() * veil)));
        g2.fillRect(0, 0, getWidth(), getHeight());
    }

    private void paintPanel(Graphics2D g2) {
        FTheme t = FTheme.getInstance();
        int a = owner.getPanelArc();
        float al = (float) clamp01(open);

        Shape panel = new RoundRectangle2D.Float(panelX, panelY, panelW, panelH, a, a);

        g2.setColor(FColors.withAlpha(t.getShadow(), al * 0.55f));
        g2.fill(new RoundRectangle2D.Float(panelX + 2f, panelY + 6f, panelW, panelH, a, a));

        g2.setPaint(new GradientPaint(
                0, panelY, FColors.withAlpha(FColors.lighten(t.getSurface(), 0.06f), al * 0.97f),
                0, panelY + panelH, FColors.withAlpha(FColors.darken(t.getSurface(), 0.18f), al * 0.97f)));
        g2.fill(panel);

        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.9f));
        g2.setStroke(new BasicStroke(t.getGeometryConfig().rimStrokeWidth));
        g2.draw(panel);

        g2.setPaint(new GradientPaint(
                0, panelY, FColors.withAlpha(t.getGlassHighlight(), al * 0.30f),
                0, panelY + panelH * 0.35f, FColors.withAlpha(t.getGlassHighlight(), 0f)));
        g2.fill(new RoundRectangle2D.Float(panelX + 1f, panelY + 1f,
                panelW - 2f, panelH * 0.35f, a, a));
    }

    private void paintHeader(Graphics2D g2, FCarouselDialModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);

        g2.setFont(t.getFont(FFontRole.TITLE));
        FontMetrics fm = g2.getFontMetrics();
        int y = panelY + PAD + fm.getAscent() - 2;
        g2.setColor(FColors.withAlpha(t.getText(), al));
        g2.drawString("Messscheibe", panelX + PAD, y);

        String right = owner.getMode().getLabel() + "  ·  " + owner.getTint().getLabel()
                     + "  ·  " + (activeIndex + 1) + " / " + m.getEntryCount();
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fc = g2.getFontMetrics();
        g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
        g2.drawString(right, panelX + panelW - PAD - fc.stringWidth(right), y);
    }

    /** Der Scheibenkörper mit Ringen und Glasabdeckung. */
    private void paintPlate(Graphics2D g2) {
        float al = (float) clamp01(open);
        double r = radius;

        Shape disc = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        try {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(cx - r * 0.25, cy - r * 0.30), (float) (r * 1.5),
                    new float[] { 0f, 0.6f, 1f },
                    new Color[] {
                        FColors.withAlpha(FColors.lighten(owner.getPlateColor(), 0.22f), al * 0.98f),
                        FColors.withAlpha(owner.getPlateColor(), al * 0.98f),
                        FColors.withAlpha(FColors.darken(owner.getPlateColor(), 0.45f), al * 0.98f)
                    }));
            g2.fill(disc);
        } catch (IllegalArgumentException ex) {
            g2.setColor(FColors.withAlpha(owner.getPlateColor(), al));
            g2.fill(disc);
        }

        // Konzentrische Ringe
        g2.setColor(FColors.withAlpha(owner.getTickColor(), al * 0.30f));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(disc);
        double r2 = r - Math.max(owner.getMajorTick(), owner.getMinorTick()) - 4;
        if (r2 > 8) {
            g2.setColor(FColors.withAlpha(owner.getTickColor(), al * 0.18f));
            g2.draw(new Ellipse2D.Double(cx - r2, cy - r2, 2 * r2, 2 * r2));
        }

        // Glasabdeckung: schräger Lichtstreifen
        Shape oldClip = g2.getClip();
        g2.clip(disc);
        g2.setPaint(new GradientPaint(
                (float) (cx - r), (float) (cy - r),
                FColors.withAlpha(owner.getGlassColor(), owner.getGlassAlpha() * al),
                (float) (cx + r * 0.2), (float) (cy + r * 0.1),
                FColors.withAlpha(owner.getGlassColor(), 0f)));
        g2.fill(disc);
        g2.setClip(oldClip);
    }

    /** Lichtstrahl von der Nabe zur aktiven Position oben. */
    private void paintBeam(Graphics2D g2) {
        if (!owner.isBeamVisible()) return;
        float al = (float) clamp01(open);
        double hub = Math.max(8, owner.getHubRadius());
        double outer = radius - 2;
        if (outer <= hub) return;

        float wOut = (float) (radius * 0.16);
        float wIn  = (float) (radius * 0.055);

        GeneralPath beam = new GeneralPath();
        beam.moveTo(cx - wOut, cy - outer);
        beam.lineTo(cx + wOut, cy - outer);
        beam.lineTo(cx + wIn,  cy - hub);
        beam.lineTo(cx - wIn,  cy - hub);
        beam.closePath();

        Color bc = owner.getBeamColor();
        g2.setPaint(new GradientPaint(
                0, (float) (cy - outer), FColors.withAlpha(bc, al * (0.34f + 0.30f * (float) flash)),
                0, (float) (cy - hub),   FColors.withAlpha(bc, 0f)));
        g2.fill(beam);
    }

    private void paintBloom(Graphics2D g2, FCarouselDialModel m) {
        if (!owner.isBloomEnabled() || owner.getBloomAlpha() <= 0.01f || open < 0.05) return;
        if (panelW < 4 || panelH < 4) return;

        if (glow == null) glow = new FGlowBuffer(panelW, panelH);
        else glow.resize(panelW, panelH);
        glow.clear();

        int n = m.getEntryCount();
        double sweepHalf = owner.getMode().getSweep() / 2.0;

        for (int i = 0; i < n && i < match.length; i++) {
            double a = screenAngle(i);
            if (owner.getMode().isEndless() && Math.abs(wrapPi(a - TOP)) > sweepHalf) continue;
            double f = proximity(a);
            double inten = 0.05 + 0.22 * f * f;
            if (i == activeIndex) inten += 0.30;
            if (i == tickFlashIdx) inten += 0.45 * tickFlashAmt;
            inten += 0.20 * hoverAmt[i];
            if (!match[i]) inten *= owner.getDimAlpha();
            if (inten < 0.02) continue;

            double rr = radius - (i == activeIndex ? owner.getMajorTick() : owner.getMinorTick()) * 0.5;
            double px = cx + rr * Math.cos(a) - panelX;
            double py = cy + rr * Math.sin(a) - panelY;
            Color c = owner.colorOf(i);
            glow.addDisc(px, py, Math.max(6.0, radius * 0.06), c.getRed(), c.getGreen(), c.getBlue(), inten);
        }

        if (flash > 0.0) {
            Color c = owner.getLockColor();
            glow.addDisc(cx - panelX, cy - radius - panelY, 24 + 90 * (1.0 - flash),
                         c.getRed(), c.getGreen(), c.getBlue(), 0.75 * flash);
        }

        java.awt.Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                clamp01f((float) (owner.getBloomAlpha() * clamp01(open)))));
        g2.translate(panelX, panelY);
        glow.drawTo(g2);
        g2.translate(-panelX, -panelY);
        g2.setComposite(old);
    }

    private void paintTicks(Graphics2D g2, FCarouselDialModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        int n = m.getEntryCount();
        double sweepHalf = owner.getMode().getSweep() / 2.0;

        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < n && i < match.length; i++) {
            FDialEntry e = m.getEntry(i);
            if (e == null) continue;
            double a = screenAngle(i);
            if (owner.getMode().isEndless() && Math.abs(wrapPi(a - TOP)) > sweepHalf) continue;

            double f = proximity(a);
            double scale = 1.0 - owner.getDepthAmount() * (1.0 - f);
            boolean isActive = i == activeIndex;

            float alpha = (float) (0.22 + 0.78 * f) * al;
            if (!match[i]) alpha *= owner.getDimAlpha();
            if (!e.isEnabled()) alpha *= 0.45f;
            alpha *= (float) (1.0 + 0.25 * hoverAmt[i]);
            if (alpha < 0.01f) continue;

            double len = (e.isMajor() ? owner.getMajorTick() : owner.getMinorTick()) * scale;
            if (isActive) len *= 1.35;
            double r1 = radius - 2;
            double r2 = r1 - len;

            double ca = Math.cos(a), sa = Math.sin(a);
            Color c = owner.colorOf(i);
            if (isActive) c = FColors.blend(c, owner.getLockColor(), 0.6f);
            if (i == tickFlashIdx && tickFlashAmt > 0) {
                c = FColors.blend(c, owner.getBeamColor(), (float) (0.8 * tickFlashAmt));
            }

            g2.setColor(FColors.withAlpha(c, Math.min(1f, alpha)));
            g2.setStroke(new BasicStroke(
                    (float) (owner.getTickStroke() * scale * (isActive ? 2.1 : 1.0)),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(cx + r1 * ca, cy + r1 * sa, cx + r2 * ca, cy + r2 * sa));

            // Skalenbeschriftung an Hauptmarken
            if (owner.isScaleLabelsVisible() && e.isMajor() && f > 0.30) {
                double rl = r2 - 12 * scale;
                String s = e.getLabel();
                int sw = fm.stringWidth(s);
                float tx = (float) (cx + rl * ca - sw / 2.0);
                float ty = (float) (cy + rl * sa + fm.getAscent() / 2.0 - 1);
                float la = (float) (alpha * (isActive ? 1.0 : 0.85) * scale);
                g2.setColor(FColors.withAlpha(isActive ? t.getText() : t.getTextMuted(),
                                              Math.min(1f, la)));
                g2.drawString(s, tx, ty);
            }

            // Glyph beim Überfliegen
            if (e.getIcon() != null && hoverAmt[i] > 0.2) {
                int dim = 16;
                double rg = r2 - 30 * scale;
                Graphics2D ig = (Graphics2D) g2.create();
                ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                ig.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        clamp01f((float) (alpha * hoverAmt[i]))));
                ig.translate(cx + rg * ca - dim / 2.0, cy + rg * sa - dim / 2.0);
                try {
                    ((FIcon) e.getIcon()).paintGlyph(ig, dim);
                } catch (RuntimeException ignore) {
                    // defektes Fremd-Glyph darf den Paint-Pfad nicht abbrechen
                }
                ig.dispose();
            }
        }
    }

    /** Nabe mit dem aktuellen Wert. */
    private void paintHub(Graphics2D g2, FCarouselDialModel m) {
        if (!owner.isHubVisible() || owner.getHubRadius() <= 0) return;
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        double r = Math.min(owner.getHubRadius(), radius * 0.62);
        if (r < 6) return;

        Shape hub = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        try {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(cx - r * 0.3, cy - r * 0.35), (float) (r * 1.7),
                    new float[] { 0f, 0.62f, 1f },
                    new Color[] {
                        FColors.withAlpha(FColors.lighten(owner.getPlateColor(), 0.30f), al),
                        FColors.withAlpha(owner.getPlateColor(), al),
                        FColors.withAlpha(FColors.darken(owner.getPlateColor(), 0.50f), al)
                    }));
            g2.fill(hub);
        } catch (IllegalArgumentException ex) {
            g2.setColor(FColors.withAlpha(owner.getPlateColor(), al));
            g2.fill(hub);
        }
        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.75f));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(hub);

        FDialEntry e = m.getEntry(activeIndex);
        if (e == null) return;

        // Großer Wert
        Font big = t.getFont(FFontRole.DISPLAY);
        g2.setFont(big);
        FontMetrics fb = g2.getFontMetrics();
        String s = e.getLabel();
        while (fb.stringWidth(s) > 2 * r - 14 && big.getSize() > 9) {
            big = big.deriveFont(big.getSize2D() - 1f);
            g2.setFont(big);
            fb = g2.getFontMetrics();
        }
        g2.setColor(FColors.withAlpha(t.getText(), al));
        g2.drawString(s, (float) (cx - fb.stringWidth(s) / 2.0),
                         (float) (cy + fb.getAscent() / 2.0 - 4));

        // Einheit darunter
        String unit = e.getUnit();
        if (unit != null && unit.length() > 0) {
            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(owner.getTickColor(), al * 0.95f));
            g2.drawString(unit, (float) (cx - fc.stringWidth(unit) / 2.0),
                                (float) (cy + fb.getAscent() / 2.0 + fc.getAscent() + 1));
        }
    }

    /** Der feste Zeiger über der aktiven Position. */
    private void paintPointer(Graphics2D g2) {
        float al = (float) clamp01(open);
        double r = radius;
        double tipY = cy - r - 6;

        GeneralPath p = new GeneralPath();
        p.moveTo(cx, tipY + 16);
        p.lineTo(cx - 8, tipY);
        p.lineTo(cx + 8, tipY);
        p.closePath();

        g2.setColor(FColors.withAlpha(owner.getLockColor(), al * (0.9f + 0.1f * (float) flash)));
        g2.fill(p);
        g2.setColor(FColors.withAlpha(Color.WHITE, al * 0.45f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(p);
    }

    private void paintFlash(Graphics2D g2) {
        if (flash <= 0.0) return;
        double r = 14 + 90 * (1.0 - flash);
        double fy = cy - radius;

        g2.setColor(FColors.withAlpha(owner.getLockColor(), (float) (0.8 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, 5.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r, fy - r, 2 * r, 2 * r));

        double r2 = r * 0.6;
        g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.45 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(0.8, 3.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r2, fy - r2, 2 * r2, 2 * r2));
    }

    private void paintReadout(Graphics2D g2, FCarouselDialModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        int idx = hoverIndex >= 0 ? hoverIndex : activeIndex;
        FDialEntry e = m.getEntry(idx);

        int x0 = panelX + PAD;
        int wAll = panelW - 2 * PAD;
        float y = readoutY;

        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.25f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Float(x0, y, x0 + wAll, y));

        g2.setFont(t.getFont(FFontRole.LABEL));
        FontMetrics fm = g2.getFontMetrics();
        int baseline = (int) (y + 12 + fm.getAscent());

        if (e != null) {
            g2.setColor(FColors.withAlpha(owner.colorOf(idx), al));
            g2.fill(new Ellipse2D.Float(x0, baseline - 8, 8, 8));

            g2.setColor(FColors.withAlpha(t.getText(), al));
            String head = e.getDisplayText();
            g2.drawString(head, x0 + 15, baseline);
            int x = x0 + 15 + fm.stringWidth(head) + 14;

            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();

            String pos = "Rastung " + (idx + 1) + " / " + m.getEntryCount();
            g2.setColor(FColors.withAlpha(owner.getTickColor(), al * 0.95f));
            g2.drawString(pos, x, baseline);
            x += fc.stringWidth(pos) + 14;

            if (e.getDetail() != null && e.getDetail().length() > 0
                    && x + fc.stringWidth(e.getDetail()) < x0 + wAll) {
                g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
                g2.drawString(e.getDetail(), x, baseline);
            }
            if (!e.isEnabled()) {
                String off = "gesperrt";
                g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.8f));
                g2.drawString(off, x0 + wAll - fc.stringWidth(off), baseline);
            }
        }

        // Hinweis- bzw. Filterzeile
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fc = g2.getFontMetrics();
        String hint;
        if (filter.length() > 0) {
            int hits = 0;
            for (int i = 0; i < match.length; i++) if (match[i]) hits++;
            hint = "Filter: " + filter + "   (" + hits + "/" + m.getEntryCount() + ")";
            g2.setColor(FColors.withAlpha(t.getText(), al));
        } else {
            hint = hintText();
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.9f));
        }
        g2.drawString(hint, x0, (int) (y + 12 + fc.getAscent()) + 20);
    }

    private String hintText() {
        if (phase == FDialPhase.SPINNING) return "Läuft aus …";
        if (owner.isTypeAheadEnabled()) {
            return "Ziehen dreht  ·  Rad rastet  ·  ↑↓←→ Rastung  ·  Tippen filtert  ·  ENTER wählt  ·  ESC schließt";
        }
        return "Ziehen dreht  ·  Rad rastet  ·  ↑↓←→ Rastung  ·  ENTER wählt  ·  ESC schließt";
    }

    // ============================================================ Interaktion

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (phase != FDialPhase.IDLE && phase != FDialPhase.SPINNING
                        && phase != FDialPhase.SETTLING) return;
                if (!onPlate(e.getX(), e.getY())) return;
                dragging = true;
                dragLastAngle = Math.atan2(e.getY() - cy, e.getX() - cx);
                angleVel = 0.0;
                forcedTarget = Double.NaN;
                phase = FDialPhase.SPINNING;
                ensureRunning();
            }

            @Override public void mouseDragged(MouseEvent e) {
                if (!dragging) { updateHover(e.getX(), e.getY()); return; }
                double a = Math.atan2(e.getY() - cy, e.getX() - cx);
                double d = wrapPi(a - dragLastAngle);
                dragLastAngle = a;
                // Mausbewegung im Uhrzeigersinn dreht die Skala mit
                angle -= d;
                clampAngle();
                // Geschwindigkeit geglättet mitführen, damit ein Schwung trägt
                angleVel = angleVel * 0.55 + (-d) * 0.45;
                ensureRunning();
                repaintDial();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    dragging = false;
                    phase = Math.abs(angleVel) >= SETTLE_SPEED
                          ? FDialPhase.SPINNING : FDialPhase.SETTLING;
                    ensureRunning();
                    return;
                }
                if (phase != FDialPhase.IDLE) return;

                if (!inPanel(e.getX(), e.getY())) { beginClose(); return; }
                int hit = entryAt(e.getX(), e.getY());
                if (hit < 0) return;
                if (hit == activeIndex) lock(hit); else rotateTo(hit);
            }

            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }

            @Override public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                if (phase == FDialPhase.LOCKING || phase == FDialPhase.CLOSING) return;
                double d = e.getWheelRotation() * owner.getWheelStep() * step();
                angle += d;
                clampAngle();
                angleVel = 0.0;
                forcedTarget = Double.NaN;
                phase = FDialPhase.SETTLING;
                ensureRunning();
                repaintDial();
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
            if (filter.length() > 0) { filter = ""; syncFilter(); }
            else beginClose();
            e.consume();
            return;
        }
        if (phase == FDialPhase.LOCKING || phase == FDialPhase.CLOSING) { e.consume(); return; }

        if (k == KeyEvent.VK_ENTER) {
            lock(activeIndex);
            e.consume();
        } else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_DOWN) {
            nudge(1);
            e.consume();
        } else if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_UP) {
            nudge(-1);
            e.consume();
        } else if (k == KeyEvent.VK_PAGE_DOWN) {
            nudge(5);
            e.consume();
        } else if (k == KeyEvent.VK_PAGE_UP) {
            nudge(-5);
            e.consume();
        } else if (k == KeyEvent.VK_HOME) {
            rotateTo(0);
            e.consume();
        } else if (k == KeyEvent.VK_END) {
            rotateTo(Math.max(0, entryCount() - 1));
            e.consume();
        } else if (k == KeyEvent.VK_BACK_SPACE) {
            if (owner.isTypeAheadEnabled() && filter.length() > 0) {
                filter = filter.substring(0, filter.length() - 1);
                syncFilter();
            }
            e.consume();
        }
    }

    private void handleKeyTyped(KeyEvent e) {
        if (!owner.isTypeAheadEnabled()) return;
        if (phase != FDialPhase.IDLE && phase != FDialPhase.SETTLING) return;
        char c = e.getKeyChar();
        if (c < ' ' || c == KeyEvent.CHAR_UNDEFINED) return;
        if (filter.length() >= 24) return;
        filter += c;
        syncFilter();
    }

    /** Aktualisiert die Trefferflags und rastet auf dem ersten Treffer ein. */
    private void syncFilter() {
        FCarouselDialModel m = owner.getModel();
        if (m == null) return;
        String needle = filter.toLowerCase();
        for (int i = 0; i < match.length && i < m.getEntryCount(); i++) {
            FDialEntry e = m.getEntry(i);
            match[i] = e != null && e.matches(needle);
        }
        if (filter.length() > 0) {
            int idx = firstMatch();
            if (idx >= 0) rotateTo(idx);
        } else {
            phase = FDialPhase.SETTLING;
            ensureRunning();
        }
        repaintDial();
    }

    private int firstMatch() {
        for (int i = 0; i < match.length; i++) if (isSelectable(i)) return i;
        return -1;
    }

    /** Dreht um {@code steps} Rastungen weiter (überspringt Gesperrtes). */
    private void nudge(int steps) {
        int n = entryCount();
        if (n <= 0) return;
        int dir = steps >= 0 ? 1 : -1;
        int left = Math.abs(steps);
        int idx = activeIndex;

        for (int guard = 0; guard < n * Math.max(1, left) + n && left > 0; guard++) {
            int raw = idx + dir;
            if (owner.getMode().isEndless()) {
                idx = ((raw % n) + n) % n;
            } else {
                if (raw < 0 || raw >= n) break;             // Anschlag
                idx = raw;
            }
            if (isSelectable(idx)) left--;
        }
        rotateTo(idx);
    }

    /** Rastet auf {@code index} ein &mdash; auf dem kürzesten Weg. */
    private void rotateTo(int index) {
        int n = entryCount();
        if (n <= 0) return;
        if (index < 0) index = 0;
        if (index >= n) index = n - 1;

        double target;
        if (owner.getMode().isEndless()) {
            double raw = angle / step();
            double k = Math.round((raw - index) / (double) n);
            target = (index + k * n) * step();
        } else {
            target = index * step();
        }
        // Ziel festhalten und sanft anschieben – die Feder erledigt den Rest
        forcedTarget = target;
        angleVel += (target - angle) * 0.16;
        phase = FDialPhase.SETTLING;
        ensureRunning();
        repaintDial();
    }

    /** {@code true}, wenn der Punkt auf der Scheibe liegt. */
    private boolean onPlate(int x, int y) {
        double dx = x - cx, dy = y - cy;
        return dx * dx + dy * dy <= (double) radius * radius;
    }

    private boolean inPanel(int x, int y) {
        return x >= panelX && x <= panelX + panelW && y >= panelY && y <= panelY + panelH;
    }

    /** Index der Rastposition unter {@code (mx,my)} oder {@code -1}. */
    private int entryAt(int mx, int my) {
        int n = entryCount();
        if (n <= 0) return -1;
        double dx = mx - cx, dy = my - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        double inner = radius - Math.max(owner.getMajorTick(), owner.getMinorTick()) - 34;
        if (dist > radius + 8 || dist < Math.max(10, inner)) return -1;

        double a = Math.atan2(dy, dx);
        double sweepHalf = owner.getMode().getSweep() / 2.0;
        double tol = step() * 0.5;

        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < n && i < match.length; i++) {
            double sa = screenAngle(i);
            if (owner.getMode().isEndless() && Math.abs(wrapPi(sa - TOP)) > sweepHalf) continue;
            if (!isSelectable(i)) continue;
            double d = Math.abs(wrapPi(a - sa));
            if (d <= tol && d < bestD) {
                best = i;
                bestD = d;
            }
        }
        return best;
    }

    private void updateHover(int mx, int my) {
        setHover(entryAt(mx, my));
    }

    private void setHover(int idx) {
        if (idx == hoverIndex) return;
        hoverIndex = idx;
        ensureRunning();
        repaintDial();
    }

    /** Schließt die Auswahl mit {@code index} ab. */
    private void lock(int index) {
        if (!isSelectable(index)) return;
        lockIndex = index;
        lockProg  = 0.0;
        forcedTarget = Double.NaN;
        flash     = 0.0;
        hoverIndex = -1;
        phase = FDialPhase.LOCKING;
        ensureRunning();
        repaint();
    }

    // ============================================================ Hilfen

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static float clamp01f(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
