package com.dan.fchromatographselect;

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
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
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
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Das Säulen-Overlay der {@link FChromatographSelect}.
 *
 * <p>Hängt sich in die {@link JLayeredPane} des Fensters (kein {@code JWindow},
 * daher kein Fokus- oder Z-Order-Flackern) und malt Schleier, Kammer, Glassäulen,
 * Laufmittel, Bläschen, Banden, Rf-Skala, Densitogramm und Readout selbst.</p>
 *
 * <p>Alle Bewegungen laufen über <b>einen</b> 16&nbsp;ms-Timer. Die Front folgt
 * dem Washburn-Gesetz {@code f = √(t / T)} &mdash; schneller Start, zähes
 * Auslaufen. Bandenpositionen werden daraus abgeleitet ({@code pos = Rf · f}),
 * es gibt also bewusst <em>keine</em> eigene Positionsanimation je Bande: die
 * Trennung entsteht allein aus der Physik. Alle übrigen Übergänge nutzen das
 * F-Stil-Easing {@code progress += (target - progress) * speed}.</p>
 *
 * <p>Paketprivat &mdash; Instanzen entstehen ausschließlich über
 * {@link FChromatographSelect#openColumn()}.</p>
 *
 * @author com.dan
 */
class FChromatographSelectPopup extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int PAD        = 24;
    private static final int HEADER     = 30;
    private static final int LANELABEL  = 22;
    private static final int READOUT    = 46;
    private static final int AXIS_W     = 46;
    /** Bläschen je Spur. */
    private static final int BUBBLES    = 4;

    private final FChromatographSelect owner;

    private JLayeredPane host;
    private Timer timer;
    private FDevelopPhase phase = FDevelopPhase.CLOSED;

    // ---- Animationszustand ----
    private double open;
    private double openVel;
    private double veil;
    private double veilTarget = 1.0;

    private double elapsed;      // Sekunden seit Start der Entwicklung
    private double front;        // 0..1 globale Frontposition (Washburn)
    private double clock;        // Sekunden seit dem Öffnen (Bläschen, Schlieren)

    private double elutionProg;
    private double flash;
    private int    elutionIndex = -1;

    private int hoverIndex = -1;
    private int hoverLane;

    // ---- Bandenzustand ----
    private double[] reveal   = new double[0];
    private double[] fade     = new double[0];
    private double[] hoverAmt = new double[0];
    private boolean[] match   = new boolean[0];
    private double[] bandY    = new double[0];

    private String filter = "";

    // ---- Geometrie ----
    private int panelX, panelY, panelW, panelH;
    private int colTop, colH, lanesX, laneW, laneStride, laneCount;
    private int densX, densW, readoutY, laneLabelY;

    private transient FGlowBuffer glow;

    FChromatographSelectPopup(FChromatographSelect owner) {
        this.owner = owner;
        setOpaque(false);
        setFocusable(true);
        setDoubleBuffered(true);
        installHandlers();
    }

    // ============================================================ Lebenszyklus

    /** Hängt das Overlay ein und startet die Entwicklung. {@code false} ohne RootPane. */
    boolean attach() {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return false;

        host = root.getLayeredPane();
        host.add(this, JLayeredPane.POPUP_LAYER);
        setBounds(0, 0, host.getWidth(), host.getHeight());

        initBands();
        computeLayout();

        phase        = FDevelopPhase.DEVELOPING;
        open         = 0.04;
        openVel      = 0.0;
        veil         = 0.0;
        veilTarget   = 1.0;
        elapsed      = 0.0;
        front        = 0.0;
        clock        = 0.0;
        elutionProg  = 0.0;
        elutionIndex = -1;
        flash        = 0.0;
        hoverIndex   = -1;
        hoverLane    = 0;
        filter       = "";

        requestFocusInWindow();
        startTimer();
        host.repaint();
        return true;
    }

    /** Leitet das Schließen ein (Abbruch ohne Auswahl). */
    void beginClose() {
        if (phase == FDevelopPhase.CLOSING || phase == FDevelopPhase.CLOSED) return;
        phase = FDevelopPhase.CLOSING;
        veilTarget = 0.0;
        ensureRunning();
    }

    /** Sofortiges Aushängen ohne Animation. */
    void detachNow() {
        if (timer != null) timer.stop();
        phase = FDevelopPhase.CLOSED;
        if (host != null) {
            Rectangle r = getBounds();
            host.remove(this);
            host.repaint(r);
            host = null;
        }
        glow = null;
        owner.popupDetached(this);
    }

    /** Bricht eine laufende Entwicklung ab und zeigt sofort das Endbild. */
    void skipDevelopment() {
        if (phase != FDevelopPhase.DEVELOPING) return;
        elapsed = owner.getDevelopSeconds();
        front = 1.0;
        for (int i = 0; i < reveal.length; i++) reveal[i] = 1.0;
        phase = FDevelopPhase.DEVELOPED;
        owner.fireDevelopmentFinished();
        repaintPanel();
    }

    boolean isLive() { return phase != FDevelopPhase.CLOSED && host != null; }

    FDevelopPhase getPhase() { return phase; }

    /** Zeichnet die Kammer neu (bzw. alles, wenn Schleier oder Auffahrt animieren). */
    void repaintPanel() {
        if (host == null) return;
        if (phase == FDevelopPhase.CLOSING || open < 0.99) {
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
            case DEVELOPING: {
                springOpen(thr);
                if (owner.isAnimated()) {
                    elapsed += dt;
                    // Washburn: die Steighöhe wächst mit der Wurzel der Zeit
                    front = Math.sqrt(Math.min(1.0, elapsed / Math.max(0.05, owner.getDevelopSeconds())));
                } else {
                    front = 1.0;
                }
                if (front >= 1.0) {
                    front = 1.0;
                    phase = FDevelopPhase.DEVELOPED;
                    owner.fireDevelopmentFinished();
                }
                break;
            }
            case DEVELOPED: {
                springOpen(thr);
                break;
            }
            case ELUTING: {
                elutionProg += (1.06 - elutionProg) * 0.115;
                if (elutionProg >= 0.985) {
                    elutionProg = 1.0;
                    if (flash <= 0.0) {
                        flash = 1.0;
                        owner.commitSelection(elutionIndex);
                    }
                }
                if (flash > 0.0) {
                    flash -= 0.055;
                    if (flash <= 0.0) {
                        flash = 0.0;
                        phase = FDevelopPhase.CLOSING;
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

        // ---- Banden: Sichtbarkeit, Filter, Hover ----
        FChromatographSelectModel m = owner.getModel();
        if (m != null) {
            for (int i = 0; i < reveal.length && i < m.getBandCount(); i++) {
                // Eine Bande wird sichtbar, sobald sie sich von der Basislinie löst
                double travelled = owner.rfOf(i) * frontOf(m, owner.laneOf(i));
                double rT = travelled > 0.012 || phase != FDevelopPhase.DEVELOPING ? 1.0 : 0.0;
                reveal[i] += (rT - reveal[i]) * 0.22;
                if (Math.abs(rT - reveal[i]) < thr) reveal[i] = rT;

                double fT = match[i] ? 1.0 : 0.0;
                fade[i] += (fT - fade[i]) * (fT > fade[i] ? 0.24 : 0.17);
                if (Math.abs(fT - fade[i]) < thr) fade[i] = fT;

                double hT = (i == hoverIndex && match[i]) ? 1.0 : 0.0;
                hoverAmt[i] += (hT - hoverAmt[i]) * (hT > hoverAmt[i] ? 0.26 : 0.16);
                if (Math.abs(hT - hoverAmt[i]) < thr) hoverAmt[i] = hT;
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

    /** Frontposition einer Spur (Spuren dürfen unterschiedlich schnell laufen). */
    private double frontOf(FChromatographSelectModel m, int lane) {
        FCapillaryLane l = m.getLane(lane);
        double s = l == null ? 1.0 : l.getSpeed();
        double f = front * s;
        return f > 1.0 ? 1.0 : f;
    }

    // ============================================================ Layout

    private void initBands() {
        FChromatographSelectModel m = owner.getModel();
        int n = m == null ? 0 : m.getBandCount();
        reveal   = new double[n];
        fade     = new double[n];
        hoverAmt = new double[n];
        match    = new boolean[n];
        bandY    = new double[n];
        for (int i = 0; i < n; i++) {
            match[i] = true;
            fade[i]  = 1.0;
        }
    }

    private void computeLayout() {
        int w = Math.max(160, getWidth());
        int h = Math.max(160, getHeight());

        FChromatographSelectModel m = owner.getModel();
        laneCount = m == null ? 1 : Math.max(1, m.getLaneCount());

        int axisW = owner.isRfAxisVisible() ? AXIS_W : 0;
        densW = (owner.isDensitogramVisible() && owner.getDensitogramWidth() > 0)
              ? owner.getDensitogramWidth() : 0;

        panelW = Math.min(owner.getPanelWidth(), w - 48);
        if (panelW < 240) panelW = Math.max(140, w - 24);

        int labelH = owner.isLaneLabelsVisible() ? LANELABEL : 6;
        colH = owner.getColumnHeight();
        panelH = PAD + HEADER + colH + labelH + READOUT + PAD;
        if (panelH > h - 24) {
            colH = Math.max(70, colH - (panelH - (h - 24)));
            panelH = PAD + HEADER + colH + labelH + READOUT + PAD;
        }

        panelX = (w - panelW) / 2;
        panelY = (h - panelH) / 2;
        colTop = panelY + PAD + HEADER;

        int availX = panelX + PAD + axisW;
        int availW = panelW - 2 * PAD - axisW - (densW > 0 ? densW + 14 : 0);
        if (availW < 40) { availW = Math.max(30, panelW - 2 * PAD); densW = 0; }

        int gap = owner.getLaneGap();
        int lw = (availW - gap * (laneCount - 1)) / laneCount;
        laneW = Math.max(14, Math.min(owner.getLaneWidth(), lw));
        laneStride = laneW + gap;

        int total = laneCount * laneW + gap * (laneCount - 1);
        lanesX = availX + Math.max(0, (availW - total) / 2);

        densX = panelX + panelW - PAD - densW;
        laneLabelY = colTop + colH + 16;
        readoutY = colTop + colH + labelH + 4;
    }

    /** Bildschirm-Y einer normierten Laufstrecke {@code pos} (0 = Basislinie). */
    private double yOf(double pos) {
        return owner.getFlow().isAscending()
                ? colTop + colH - pos * colH
                : colTop + pos * colH;
    }

    /** Linke Kante einer Spur. */
    private int laneXOf(int lane) {
        return lanesX + lane * laneStride;
    }

    private void layoutBands(FChromatographSelectModel m) {
        int n = Math.min(bandY.length, m.getBandCount());
        for (int i = 0; i < n; i++) {
            double pos = owner.rfOf(i) * frontOf(m, owner.laneOf(i));
            if (i == elutionIndex) pos *= Math.max(0.0, 1.0 - elutionProg);
            bandY[i] = yOf(pos);
        }
    }

    private double panelScale() {
        return 0.80 + 0.20 * Math.min(1.15, open);
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        FChromatographSelectModel m = owner.getModel();
        if (m == null || m.getBandCount() == 0) return;

        computeLayout();
        if (bandY.length != m.getBandCount()) initBands();
        layoutBands(m);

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
                paintColumns(p, m);
                paintBloom(p, m);
                paintSmears(p, m);
                paintBands(p, m);
                paintGlassOverlay(p, m);
                paintRfAxis(p);
                paintLaneLabels(p, m);
                paintDensitogram(p, m);
                paintElutionFlash(p, m);
                paintReadout(p, m);

                p.setClip(oldClip);
                paintChips(p, m);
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

    private void paintHeader(Graphics2D g2, FChromatographSelectModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);

        g2.setFont(t.getFont(FFontRole.TITLE));
        FontMetrics fm = g2.getFontMetrics();
        int y = panelY + PAD + fm.getAscent() - 2;
        g2.setColor(FColors.withAlpha(t.getText(), al));
        g2.drawString("Chromatographie", panelX + PAD, y);

        String right = owner.getTint().getLabel() + "  ·  " + owner.getFlow().getLabel()
                     + "  ·  " + laneCount + (laneCount == 1 ? " Spur" : " Spuren")
                     + "  ·  " + m.getBandCount() + " Banden";
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fc = g2.getFontMetrics();
        int rx = panelX + panelW - PAD - fc.stringWidth(right);
        g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
        g2.drawString(right, rx, y);

        if (phase == FDevelopPhase.DEVELOPING) {
            float py = panelY + PAD + HEADER - 8f;
            int bw = panelW - 2 * PAD;
            g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.35f));
            g2.fill(new Rectangle2D.Float(panelX + PAD, py, bw, 2f));
            g2.setColor(FColors.withAlpha(owner.getFrontColor(), al * 0.9f));
            g2.fill(new Rectangle2D.Float(panelX + PAD, py, (float) (bw * front), 2f));
        }
    }

    /** Glaskörper, Laufmittel, Bläschen, Basislinie und Meniskus je Spur. */
    private void paintColumns(Graphics2D g2, FChromatographSelectModel m) {
        float al = (float) clamp01(open);

        for (int lane = 0; lane < laneCount; lane++) {
            int lx = laneXOf(lane);
            FCapillaryLane l = m.getLane(lane);
            Shape tube = new RoundRectangle2D.Float(lx, colTop, laneW, colH, 10, 10);

            // Glaskörper
            g2.setPaint(new GradientPaint(lx, 0, FColors.withAlpha(owner.getGlassColor(),
                            owner.getGlassAlpha() * al),
                    lx + laneW, 0, FColors.withAlpha(owner.getGlassColor(),
                            owner.getGlassAlpha() * al * 0.35f)));
            g2.fill(tube);

            // Laufmittel bis zur Front
            double f = frontOf(m, lane);
            if (phase == FDevelopPhase.CLOSING) f *= Math.max(0.0, open);
            double yFront = yOf(f);
            double yBase  = yOf(0);
            float top = (float) Math.min(yFront, yBase);
            float hgt = (float) Math.abs(yBase - yFront);

            if (hgt > 0.5f) {
                Color sol = l != null && l.getTint() != null ? l.getTint() : owner.getTint().solventColor();
                Shape wet = new Rectangle2D.Float(lx, top, laneW, hgt);
                Shape oldClip = g2.getClip();
                g2.clip(tube);
                g2.setColor(FColors.withAlpha(sol, owner.getSolventAlpha() * al));
                g2.fill(wet);

                if (owner.isBubblesVisible() && owner.isAnimated() && hgt > 12f) {
                    paintBubbles(g2, lane, lx, top, hgt, al);
                }
                g2.setClip(oldClip);
            }

            // Meniskus (Laufmittelfront)
            if (f > 0.002 && f < 0.999) {
                g2.setColor(FColors.withAlpha(owner.getFrontColor(), al * 0.85f));
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new Line2D.Double(lx + 1, yFront, lx + laneW - 1, yFront));
                g2.setColor(FColors.withAlpha(owner.getFrontColor(), al * 0.22f));
                g2.setStroke(new BasicStroke(5f));
                g2.draw(new Line2D.Double(lx + 1, yFront, lx + laneW - 1, yFront));
            }

            // Basislinie gestrichelt
            g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.55f));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[] { 4f, 4f }, 0f));
            g2.draw(new Line2D.Double(lx, yBase, lx + laneW, yBase));

            // Rohrwand
            g2.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), al * 0.75f));
            g2.setStroke(new BasicStroke(1.3f));
            g2.draw(tube);
        }
    }

    /** Deterministische Bläschen &mdash; Position aus Spurindex und Uhr. */
    private void paintBubbles(Graphics2D g2, int lane, int lx, float top, float hgt, float al) {
        for (int k = 0; k < BUBBLES; k++) {
            double seed = lane * 7.31 + k * 2.917;
            double speed = 0.28 + 0.22 * frac(Math.sin(seed) * 43758.5453);
            double ph = frac(clock * speed + frac(Math.cos(seed) * 12345.6789));
            double xr = 0.18 + 0.64 * frac(Math.sin(seed * 1.7) * 9871.123);
            double r = 1.4 + 1.9 * frac(Math.cos(seed * 2.3) * 5127.77);

            // Blasen steigen entgegen der Laufrichtung nach oben
            float by = owner.getFlow().isAscending()
                     ? (float) (top + hgt * (1.0 - ph))
                     : (float) (top + hgt * ph);
            float bx = (float) (lx + laneW * xr);
            float a = (float) (0.30 * Math.sin(ph * Math.PI)) * al;
            if (a <= 0.01f) continue;

            g2.setColor(FColors.withAlpha(owner.getFrontColor(), a));
            g2.fill(new Ellipse2D.Double(bx - r, by - r, 2 * r, 2 * r));
        }
    }

    private void paintBloom(Graphics2D g2, FChromatographSelectModel m) {
        if (!owner.isBloomEnabled() || owner.getBloomAlpha() <= 0.01f || open < 0.05) return;
        if (panelW < 4 || panelH < 4) return;

        if (glow == null) glow = new FGlowBuffer(panelW, panelH);
        else glow.resize(panelW, panelH);
        glow.clear();

        int n = Math.min(bandY.length, m.getBandCount());
        for (int i = 0; i < n; i++) {
            double vis = reveal[i] * fade[i];
            if (vis < 0.05) continue;
            FCapillaryBand b = m.getBand(i);
            if (b == null) continue;

            int lane = owner.laneOf(i);
            int lx = laneXOf(lane) - panelX;
            double y = bandY[i] - panelY;
            Color c = owner.colorOf(i);
            double hh = halfSpan(i, m);
            double inten = (0.10 + 0.28 * hoverAmt[i]) * vis * b.getIntensity();
            if (i == elutionIndex) inten += 0.5 * elutionProg;

            int seg = Math.max(2, laneW / 14);
            for (int k = 0; k <= seg; k++) {
                double x = lx + laneW * k / (double) seg;
                glow.addDisc(x, y, Math.max(4.0, hh * 1.6),
                             c.getRed(), c.getGreen(), c.getBlue(), inten);
            }
        }

        if (flash > 0.0) {
            Color c = owner.getElutionColor();
            int lane = elutionIndex >= 0 ? owner.laneOf(elutionIndex) : 0;
            double x = laneXOf(lane) + laneW / 2.0 - panelX;
            double y = yOf(0) - panelY;
            glow.addDisc(x, y, 18 + 60 * (1.0 - flash),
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

    /** Herausgefilterte Banden bleiben als blasse, langgezogene Schlieren stehen. */
    private void paintSmears(Graphics2D g2, FChromatographSelectModel m) {
        float sa = owner.getSmearAlpha();
        if (sa <= 0.004f) return;
        int n = Math.min(bandY.length, m.getBandCount());
        float al = (float) clamp01(open);

        for (int i = 0; i < n; i++) {
            double rest = (1.0 - fade[i]) * reveal[i];
            if (rest < 0.05) continue;
            int lane = owner.laneOf(i);
            int lx = laneXOf(lane);
            double hh = halfSpan(i, m) * (1.8 + 0.6 * Math.sin(i * 3.11 + clock * 1.6));
            float a = (float) (sa * rest) * al;

            g2.setColor(FColors.withAlpha(owner.colorOf(i), a));
            g2.fill(new Rectangle2D.Double(lx + 2, bandY[i] - hh, laneW - 4, 2 * hh));
        }
    }

    /** Halbe vertikale Ausdehnung einer Bande &mdash; wächst mit der Laufstrecke. */
    private double halfSpan(int i, FChromatographSelectModel m) {
        FCapillaryBand b = m.getBand(i);
        double diff = b == null ? 1.0 : b.getDiffusion();
        double travelled = owner.rfOf(i) * frontOf(m, owner.laneOf(i));
        double h = owner.getBandHeight() * diff * (0.55 + 0.75 * Math.sqrt(Math.max(0.0, travelled)));
        return Math.max(1.5, h * 0.9);
    }

    private void paintBands(Graphics2D g2, FChromatographSelectModel m) {
        int n = Math.min(bandY.length, m.getBandCount());
        float al = (float) clamp01(open);
        int sel = m.getSelectedIndex();

        for (int i = 0; i < n; i++) {
            double vis = reveal[i] * fade[i];
            if (vis < 0.03) continue;
            FCapillaryBand b = m.getBand(i);
            if (b == null) continue;

            int lane = owner.laneOf(i);
            int lx = laneXOf(lane);
            double cy = bandY[i];
            double hh = halfSpan(i, m) * (1.0 + 0.22 * hoverAmt[i]);

            float a = (float) (al * vis * b.getIntensity() * (b.isEnabled() ? 1.0 : 0.45));
            if (i == elutionIndex) a *= (float) Math.max(0.15, 1.0 - 0.6 * elutionProg);
            if (a <= 0.01f) continue;

            Color c = owner.colorOf(i);
            float inset = Math.max(1.5f, laneW * 0.045f);
            float x0 = lx + inset;
            float bw = laneW - 2 * inset;
            float y0 = (float) (cy - hh);
            float y1 = (float) (cy + hh);

            // Weiche Kanten über einen vertikalen Verlauf (Diffusionsprofil)
            if (y1 - y0 > 1.2f) {
                try {
                    g2.setPaint(new LinearGradientPaint(
                            new Point2D.Float(0, y0), new Point2D.Float(0, y1),
                            new float[] { 0f, 0.28f, 0.5f, 0.72f, 1f },
                            new Color[] {
                                FColors.withAlpha(c, 0f),
                                FColors.withAlpha(c, a * 0.55f),
                                FColors.withAlpha(FColors.lighten(c, 0.18f), a),
                                FColors.withAlpha(c, a * 0.55f),
                                FColors.withAlpha(c, 0f)
                            },
                            MultipleGradientPaint.CycleMethod.NO_CYCLE));
                } catch (IllegalArgumentException ex) {
                    g2.setPaint(FColors.withAlpha(c, a));
                }
            } else {
                g2.setPaint(FColors.withAlpha(c, a));
            }
            g2.fill(new Rectangle2D.Float(x0, y0, bw, Math.max(1f, y1 - y0)));

            // Kernlinie
            g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.45f), a * 0.75f));
            g2.setStroke(new BasicStroke(Math.max(0.8f, 1.0f + 1.4f * (float) hoverAmt[i])));
            g2.draw(new Line2D.Double(x0, cy, x0 + bw, cy));

            // Auswahlmarker links neben der Spur
            if (i == sel && phase != FDevelopPhase.ELUTING) {
                g2.setColor(FColors.withAlpha(owner.getElutionColor(), a));
                float mr = 3.4f;
                g2.fill(new Ellipse2D.Double(lx - mr * 2 - 2, cy - mr, 2 * mr, 2 * mr));
            }

            // Glyph rechts neben der Bande
            if (b.getIcon() != null && hoverAmt[i] > 0.15) {
                int dim = 16;
                Graphics2D ig = (Graphics2D) g2.create();
                ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                ig.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        clamp01f((float) (a * hoverAmt[i]))));
                ig.translate(lx + laneW + 4, cy - dim / 2.0);
                try {
                    ((FIcon) b.getIcon()).paintGlyph(ig, dim);
                } catch (RuntimeException ignore) {
                    // defektes Fremd-Glyph darf den Paint-Pfad nicht abbrechen
                }
                ig.dispose();
            }
        }
    }

    /** Glanzstreifen auf den Röhren &mdash; kommt nach den Banden, wie echtes Glas. */
    private void paintGlassOverlay(Graphics2D g2, FChromatographSelectModel m) {
        float al = (float) clamp01(open) * 0.55f;
        if (al <= 0.01f) return;
        for (int lane = 0; lane < laneCount; lane++) {
            int lx = laneXOf(lane);
            float sw = Math.max(2f, laneW * 0.16f);
            g2.setPaint(new GradientPaint(
                    lx + laneW * 0.14f, 0, FColors.withAlpha(Color.WHITE, al * 0.30f),
                    lx + laneW * 0.14f + sw, 0, FColors.withAlpha(Color.WHITE, 0f)));
            g2.fill(new Rectangle2D.Float(lx + laneW * 0.14f, colTop + 2, sw, colH - 4));
        }
    }

    private void paintRfAxis(Graphics2D g2) {
        if (!owner.isRfAxisVisible()) return;
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        int x = panelX + PAD + AXIS_W - 8;

        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        g2.setStroke(new BasicStroke(1f));

        for (int k = 0; k <= 10; k += 2) {
            double rf = k / 10.0;
            float y = (float) yOf(rf);
            g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.40f));
            g2.draw(new Line2D.Float(x, y, x + 5, y));

            String s = String.format(java.util.Locale.US, "%.1f", Double.valueOf(rf));
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.85f));
            g2.drawString(s, x - fm.stringWidth(s) - 3, y + fm.getAscent() / 2f - 1);
        }

        g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.9f));
        g2.drawString("Rf", panelX + PAD, colTop - 6);
    }

    private void paintLaneLabels(Graphics2D g2, FChromatographSelectModel m) {
        if (!owner.isLaneLabelsVisible()) return;
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        for (int lane = 0; lane < laneCount; lane++) {
            FCapillaryLane l = m.getLane(lane);
            String s = l == null || l.getName() == null || l.getName().length() == 0
                     ? String.valueOf((char) ('A' + (lane % 26))) : l.getName();
            int lx = laneXOf(lane);
            int sw = fm.stringWidth(s);
            boolean active = lane == hoverLane;
            g2.setColor(FColors.withAlpha(active ? t.getText() : t.getTextMuted(),
                                          al * (active ? 1.0f : 0.8f)));
            g2.drawString(s, lx + (laneW - sw) / 2, laneLabelY);

            if (active) {
                g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.7f));
                g2.fill(new Rectangle2D.Float(lx, laneLabelY + 4, laneW, 1.6f));
            }
        }
    }

    /** Densitogramm der überflogenen Spur: Intensität über die Laufstrecke. */
    private void paintDensitogram(Graphics2D g2, FChromatographSelectModel m) {
        if (densW <= 8 || colH <= 8) return;
        float al = (float) clamp01(open);

        int steps = Math.max(24, colH / 2);
        double[] v = new double[steps + 1];
        double peak = 0.0;

        for (int i = 0; i < Math.min(bandY.length, m.getBandCount()); i++) {
            if (owner.laneOf(i) != hoverLane) continue;
            double vis = reveal[i] * fade[i];
            if (vis < 0.02) continue;
            FCapillaryBand b = m.getBand(i);
            if (b == null) continue;

            double hh = Math.max(1.0, halfSpan(i, m));
            double cyRel = (bandY[i] - colTop) / (double) colH;   // 0..1 von oben
            double amp = b.getIntensity() * vis;
            double sigma = hh / colH;
            if (sigma < 1e-4) sigma = 1e-4;

            for (int k = 0; k <= steps; k++) {
                double t = k / (double) steps;
                double d = (t - cyRel) / sigma;
                if (d > 5 || d < -5) continue;
                v[k] += amp * Math.exp(-0.5 * d * d);
            }
        }
        for (int k = 0; k <= steps; k++) if (v[k] > peak) peak = v[k];
        if (peak < 1e-6) peak = 1.0;

        Color tc = owner.getTraceColor();
        GeneralPath area = new GeneralPath();
        GeneralPath curve = new GeneralPath();
        area.moveTo(densX, colTop);
        for (int k = 0; k <= steps; k++) {
            float y = colTop + (float) (colH * k / (double) steps);
            float x = densX + (float) ((v[k] / peak) * (densW - 6));
            if (k == 0) curve.moveTo(x, y); else curve.lineTo(x, y);
            area.lineTo(x, y);
        }
        area.lineTo(densX, colTop + colH);
        area.closePath();

        g2.setPaint(new GradientPaint(densX, 0, FColors.withAlpha(tc, al * 0.35f),
                                      densX + densW, 0, FColors.withAlpha(tc, 0f)));
        g2.fill(area);

        g2.setColor(FColors.withAlpha(FColors.lighten(tc, 0.25f), al * 0.95f));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(curve);

        g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.30f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Float(densX, colTop, densX, colTop + colH));
    }

    private void paintElutionFlash(Graphics2D g2, FChromatographSelectModel m) {
        if (flash <= 0.0 || elutionIndex < 0) return;
        int lane = owner.laneOf(elutionIndex);
        double cx = laneXOf(lane) + laneW / 2.0;
        double cy = yOf(0);
        double r = 10 + 58 * (1.0 - flash);

        g2.setColor(FColors.withAlpha(owner.getElutionColor(), (float) (0.8 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, 5.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));

        double r2 = r * 0.6;
        g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.45 * flash)));
        g2.setStroke(new BasicStroke((float) Math.max(0.8, 3.0 * flash)));
        g2.draw(new Ellipse2D.Double(cx - r2, cy - r2, 2 * r2, 2 * r2));
    }

    private void paintReadout(Graphics2D g2, FChromatographSelectModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        int idx = hoverIndex >= 0 ? hoverIndex
                : (elutionIndex >= 0 ? elutionIndex : m.getSelectedIndex());
        FCapillaryBand b = m.getBand(idx);

        int x0 = panelX + PAD;
        int wAll = panelW - 2 * PAD;
        float y = readoutY;

        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.25f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Float(x0, y, x0 + wAll, y));

        g2.setFont(t.getFont(FFontRole.LABEL));
        FontMetrics fm = g2.getFontMetrics();
        int baseline = (int) (y + 12 + fm.getAscent());

        if (b != null) {
            g2.setColor(FColors.withAlpha(owner.colorOf(idx), al));
            g2.fill(new Ellipse2D.Float(x0, baseline - 8, 8, 8));

            g2.setColor(FColors.withAlpha(t.getText(), al));
            g2.drawString(b.getLabel(), x0 + 15, baseline);
            int x = x0 + 15 + fm.stringWidth(b.getLabel()) + 14;

            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();

            String rf = "Rf = " + String.format(java.util.Locale.US, "%.2f",
                    Double.valueOf(owner.rfOf(idx)));
            g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.95f));
            g2.drawString(rf, x, baseline);
            x += fc.stringWidth(rf) + 14;

            FCapillaryLane l = m.getLane(owner.laneOf(idx));
            String lane = "Spur " + (l != null && l.getName().length() > 0
                    ? l.getName() : String.valueOf(owner.laneOf(idx) + 1));
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
            g2.drawString(lane, x, baseline);
            x += fc.stringWidth(lane) + 14;

            String inten = "I = " + Math.round(b.getIntensity() * 100) + " %";
            g2.drawString(inten, x, baseline);
            x += fc.stringWidth(inten) + 14;

            if (b.getDetail() != null && b.getDetail().length() > 0
                    && x + fc.stringWidth(b.getDetail()) < x0 + wAll) {
                g2.drawString(b.getDetail(), x, baseline);
            }
            if (!b.isEnabled()) {
                String off = "gesperrt";
                g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.8f));
                g2.drawString(off, x0 + wAll - fc.stringWidth(off), baseline);
            }
        } else {
            g2.setFont(t.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.9f));
            g2.drawString(hintText(), x0, baseline);
        }

        if (filter.length() > 0) {
            int hits = 0;
            for (int i = 0; i < match.length; i++) if (match[i]) hits++;
            String f = "Filter: " + filter + "   (" + hits + "/" + m.getBandCount() + ")";
            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(t.getText(), al));
            g2.drawString(f, x0 + wAll - fc.stringWidth(f), (int) (y + 12 + fc.getAscent()) + 18);
        }
    }

    private String hintText() {
        if (phase == FDevelopPhase.DEVELOPING) {
            return "Entwickle …  ·  Klick oder Taste zeigt sofort das Endbild";
        }
        if (owner.isTypeAheadEnabled()) {
            return "Tippen filtert (auch Rf)  ·  ↑↓ Bande  ·  ←→ Spur  ·  ENTER wählt  ·  ESC schließt";
        }
        return "↑↓ Bande  ·  ←→ Spur  ·  ENTER wählt  ·  ESC schließt";
    }

    private void paintChips(Graphics2D g2, FChromatographSelectModel m) {
        if (phase == FDevelopPhase.ELUTING) return;
        boolean always = owner.isAlwaysShowLabels();
        if (!always && !owner.isHoverChipVisible()) return;

        FTheme t = FTheme.getInstance();
        int n = Math.min(bandY.length, m.getBandCount());
        for (int i = 0; i < n; i++) {
            double vis = always ? Math.max(0.5, hoverAmt[i]) : hoverAmt[i];
            vis *= fade[i] * reveal[i];
            if (vis < 0.04) continue;
            FCapillaryBand b = m.getBand(i);
            if (b == null) continue;
            paintChip(g2, t, b, i, (float) (vis * clamp01(open)), always && hoverAmt[i] < 0.5);
        }
    }

    private void paintChip(Graphics2D g2, FTheme t, FCapillaryBand b, int index,
                           float a, boolean compact) {
        Font fLabel = t.getFont(FFontRole.LABEL);
        Font fSub   = t.getFont(FFontRole.CAPTION);

        g2.setFont(fLabel);
        FontMetrics fm = g2.getFontMetrics();
        String label = b.getLabel();
        String sub = compact ? null : ("Rf " + String.format(java.util.Locale.US, "%.2f",
                Double.valueOf(owner.rfOf(index))));

        int tw = fm.stringWidth(label);
        int th = fm.getHeight();
        int sw = 0, sh = 0;
        if (sub != null) {
            FontMetrics fc = g2.getFontMetrics(fSub);
            sw = fc.stringWidth(sub);
            sh = fc.getHeight();
        }

        int padX = 9, padY = 5;
        int w = Math.max(tw, sw) + 2 * padX;
        int h = th + sh + 2 * padY;

        int lane = owner.laneOf(index);
        int lx = laneXOf(lane);
        // Chip nach rechts, bei der letzten Spur nach links ausweichen
        int bx = lx + laneW + 10;
        if (bx + w > panelX + panelW - PAD) bx = lx - w - 10;
        bx = clamp(bx, panelX + 4, Math.max(panelX + 4, panelX + panelW - w - 4));
        int by = clamp((int) Math.round(bandY[index] - h / 2.0),
                       panelY + 4, Math.max(panelY + 4, colTop + colH - h));

        Shape box = new RoundRectangle2D.Float(bx, by, w, h, 12, 12);

        g2.setColor(FColors.withAlpha(t.getShadow(), a * 0.5f));
        g2.fill(new RoundRectangle2D.Float(bx + 1.5f, by + 2.5f, w, h, 12, 12));
        g2.setColor(FColors.withAlpha(FColors.darken(t.getSurface(), 0.14f), a * 0.94f));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(owner.colorOf(index), a * 0.9f));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(box);

        g2.setColor(FColors.withAlpha(t.getGlassHighlight(), a * 0.26f));
        g2.fill(new RoundRectangle2D.Float(bx + 1f, by + 1f, w - 2f, h * 0.45f, 11, 11));

        g2.setFont(fLabel);
        g2.setColor(FColors.withAlpha(t.getText(), a));
        g2.drawString(label, bx + padX, by + padY + fm.getAscent());

        if (sub != null) {
            g2.setFont(fSub);
            FontMetrics fc = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(t.getTextMuted(), a * 0.9f));
            g2.drawString(sub, bx + padX, by + padY + th + fc.getAscent() - 1);
        }
    }

    // ============================================================ Interaktion

    private void installHandlers() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }

            @Override public void mouseReleased(MouseEvent e) {
                if (phase == FDevelopPhase.DEVELOPING) { skipDevelopment(); return; }
                if (phase != FDevelopPhase.DEVELOPED) return;

                if (!inPanel(e.getX(), e.getY())) { beginClose(); return; }
                int hit = bandAt(e.getX(), e.getY());
                if (hit >= 0) elute(hit);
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
            if (filter.length() > 0) { filter = ""; syncFilter(); }
            else beginClose();
            e.consume();
            return;
        }
        if (phase == FDevelopPhase.DEVELOPING) {
            skipDevelopment();
            e.consume();
            return;
        }
        if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) {
            int idx = hoverIndex >= 0 ? hoverIndex : firstMatch(hoverLane);
            if (idx < 0) idx = firstMatch(-1);
            if (idx >= 0) elute(idx);
            e.consume();
        } else if (k == KeyEvent.VK_UP) {
            step(-1);
            e.consume();
        } else if (k == KeyEvent.VK_DOWN) {
            step(1);
            e.consume();
        } else if (k == KeyEvent.VK_LEFT) {
            stepLane(-1);
            e.consume();
        } else if (k == KeyEvent.VK_RIGHT) {
            stepLane(1);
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
        if (!owner.isTypeAheadEnabled() || phase != FDevelopPhase.DEVELOPED) return;
        char c = e.getKeyChar();
        if (c < ' ' || c == KeyEvent.CHAR_UNDEFINED) return;
        if (filter.length() >= 24) return;
        filter += c;
        syncFilter();
    }

    private void syncFilter() {
        FChromatographSelectModel m = owner.getModel();
        if (m == null) return;
        String needle = filter.toLowerCase();
        for (int i = 0; i < match.length && i < m.getBandCount(); i++) {
            FCapillaryBand b = m.getBand(i);
            match[i] = b != null && b.matches(needle);
        }
        if (hoverIndex >= 0 && hoverIndex < match.length && !match[hoverIndex]) setHover(-1);
        if (hoverIndex < 0 && filter.length() > 0) {
            int idx = firstMatch(-1);
            if (idx >= 0) setHover(idx);
        }
        ensureRunning();
        repaintPanel();
    }

    /**
     * Verschiebt den Hover innerhalb der aktuellen Spur entlang der Laufstrecke.
     * {@code dir > 0} bewegt sich in Laufrichtung (also zu höherem Rf).
     */
    private void step(int dir) {
        FChromatographSelectModel m = owner.getModel();
        if (m == null) return;
        if (phase == FDevelopPhase.DEVELOPING) { skipDevelopment(); return; }

        // Banden der aktuellen Spur nach Rf sortiert durchgehen
        java.util.List<Integer> lane = new java.util.ArrayList<Integer>();
        for (int i = 0; i < m.getBandCount() && i < match.length; i++) {
            FCapillaryBand b = m.getBand(i);
            if (owner.laneOf(i) == hoverLane && match[i] && b != null && b.isEnabled()) {
                lane.add(Integer.valueOf(i));
            }
        }
        if (lane.isEmpty()) return;
        java.util.Collections.sort(lane, new java.util.Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                return Double.compare(owner.rfOf(a.intValue()), owner.rfOf(b.intValue()));
            }
        });

        int at = lane.indexOf(Integer.valueOf(hoverIndex));
        // "runter" auf dem Schirm = kleinerer Rf bei aufsteigendem Lauf
        int d = owner.getFlow().isAscending() ? -dir : dir;
        int next = at < 0 ? (d > 0 ? 0 : lane.size() - 1)
                          : ((at + d) % lane.size() + lane.size()) % lane.size();
        setHover(lane.get(next).intValue());
    }

    /** Wechselt die Spur und zieht den Hover auf deren erste passende Bande. */
    private void stepLane(int dir) {
        if (laneCount <= 0) return;
        if (phase == FDevelopPhase.DEVELOPING) { skipDevelopment(); return; }
        hoverLane = ((hoverLane + dir) % laneCount + laneCount) % laneCount;
        int idx = firstMatch(hoverLane);
        setHover(idx);
        repaintPanel();
    }

    /** Erste passende, aktivierte Bande in {@code lane}; {@code -1} = beliebige Spur. */
    private int firstMatch(int lane) {
        FChromatographSelectModel m = owner.getModel();
        if (m == null) return -1;
        for (int i = 0; i < match.length && i < m.getBandCount(); i++) {
            FCapillaryBand b = m.getBand(i);
            if (b == null || !b.isEnabled() || !match[i]) continue;
            if (lane < 0 || owner.laneOf(i) == lane) return i;
        }
        return -1;
    }

    private void updateHover(int mx, int my) {
        int lane = laneAt(mx);
        if (lane >= 0 && lane != hoverLane) {
            hoverLane = lane;
            repaintPanel();
        }
        setHover(bandAt(mx, my));
    }

    private void setHover(int idx) {
        if (idx == hoverIndex) return;
        hoverIndex = idx;
        if (idx >= 0) hoverLane = owner.laneOf(idx);
        owner.fireHover(idx);
        ensureRunning();
        repaintPanel();
    }

    private boolean inPanel(int x, int y) {
        return x >= panelX && x <= panelX + panelW && y >= panelY && y <= panelY + panelH;
    }

    /** Spurindex unter {@code mx} oder {@code -1}. */
    private int laneAt(int mx) {
        if (laneStride <= 0) return -1;
        int rel = mx - lanesX;
        if (rel < 0) return -1;
        int lane = rel / laneStride;
        if (lane < 0 || lane >= laneCount) return -1;
        if (rel - lane * laneStride > laneW + 6) return -1;
        return lane;
    }

    /**
     * Index der Bande unter {@code (mx,my)}. Getroffen wird die vertikal
     * nächstgelegene sichtbare Bande der überfahrenen Spur innerhalb einer
     * Toleranz &mdash; die Bedienung muss nicht pixelgenau sein.
     */
    private int bandAt(int mx, int my) {
        FChromatographSelectModel m = owner.getModel();
        if (m == null) return -1;
        int lane = laneAt(mx);
        if (lane < 0) return -1;
        if (my < colTop - 8 || my > colTop + colH + 8) return -1;

        int n = Math.min(bandY.length, m.getBandCount());
        int best = -1;
        double bestD = Double.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            if (owner.laneOf(i) != lane) continue;
            if (!match[i] || reveal[i] < 0.25) continue;
            FCapillaryBand b = m.getBand(i);
            if (b == null || !b.isEnabled()) continue;
            double tol = Math.max(8.0, halfSpan(i, m) * 1.5);
            double d = Math.abs(my - bandY[i]);
            if (d <= tol && d < bestD) {
                best = i;
                bestD = d;
            }
        }
        return best;
    }

    /** Startet die Elution von {@code index}. */
    private void elute(int index) {
        FChromatographSelectModel m = owner.getModel();
        if (m == null) return;
        FCapillaryBand b = m.getBand(index);
        if (b == null || !b.isEnabled()) return;

        elutionIndex = index;
        elutionProg  = 0.0;
        flash        = 0.0;
        hoverIndex   = -1;
        phase        = FDevelopPhase.ELUTING;
        ensureRunning();
        repaint();
    }

    // ============================================================ Hilfen

    /** Nachkommaanteil &mdash; Basis des deterministischen Pseudo-Zufalls. */
    private static double frac(double v) {
        double f = v - Math.floor(v);
        return f < 0 ? f + 1.0 : f;
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static float clamp01f(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
