package com.dan.fspectrumpicker;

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
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Das Analyse-Overlay der {@link FSpectrumPicker}.
 *
 * <p>Hängt sich in die {@link JLayeredPane} des Fensters (kein {@code JWindow},
 * daher kein Fokus- oder Z-Order-Flackern) und malt Schleier, Instrumentenfeld,
 * Spektralbalken, Bandzonen, nm-Skala, Emissionslinien, Intensitätsdiagramm,
 * Scan-Balken und Readout selbst.</p>
 *
 * <p>Alle Bewegungen laufen über <b>einen</b> 16&nbsp;ms-Timer. Der Sweep
 * schreitet zeitbasiert fort ({@code sweepPos += dt / sweepSeconds}); jede Linie
 * bekommt beim Passieren eine eigene Feder mit Überschwingen, sodass die Peaks
 * nacheinander "aufschlagen". Der Rest folgt dem F-Stil-Easing
 * {@code progress += (target - progress) * speed}.</p>
 *
 * <p>Paketprivat &mdash; Instanzen entstehen ausschließlich über
 * {@link FSpectrumPicker#openAnalyzer()}.</p>
 *
 * @author com.dan
 */
class FSpectrumPickerPopup extends JComponent {

    private static final long serialVersionUID = 1L;

    /** Innenabstand des Instrumentenfelds. */
    private static final int PAD     = 24;
    /** Höhe der Kopfzeile. */
    private static final int HEADER  = 30;
    /** Höhe des nm-Skalenstreifens. */
    private static final int AXIS_H  = 22;
    /** Höhe der Readout-Zeile. */
    private static final int READOUT = 46;

    private final FSpectrumPicker owner;

    private JLayeredPane host;
    private Timer timer;
    private FSweepPhase phase = FSweepPhase.CLOSED;

    // ---- Animationszustand ----
    private double open;            // 0..1, mit Überschwingen
    private double openVel;
    private double veil;
    private double veilTarget = 1.0;

    private double sweepPos;        // 0..1 Position des Scan-Balkens
    private double sweepDraw;       // geglättete Zeichenposition (für das Einrasten)
    private double lockProg;
    private double flash;
    private int    lockIndex = -1;
    private double clock;           // Sekunden seit dem Öffnen (Rauschen, Puls)

    private int hoverIndex = -1;

    // ---- Linienzustand ----
    private double[] reveal   = new double[0];
    private double[] revealV  = new double[0];
    private double[] fade     = new double[0];
    private double[] hoverAmt = new double[0];
    private double[] lineX    = new double[0];
    private boolean[] match   = new boolean[0];

    private String filter = "";

    // ---- Geometrie ----
    private int panelX, panelY, panelW, panelH;
    private int barX, barY, barW, barH;
    private int axisY, traceY, traceH, readoutY;

    private transient FGlowBuffer glow;

    FSpectrumPickerPopup(FSpectrumPicker owner) {
        this.owner = owner;
        setOpaque(false);
        setFocusable(true);
        setDoubleBuffered(true);
        installHandlers();
    }

    // ============================================================ Lebenszyklus

    /** Hängt das Overlay ein und startet den Sweep. {@code false} bei fehlendem RootPane. */
    boolean attach() {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null) return false;

        host = root.getLayeredPane();
        host.add(this, JLayeredPane.POPUP_LAYER);
        setBounds(0, 0, host.getWidth(), host.getHeight());

        initLines();
        computeLayout();

        phase      = FSweepPhase.SWEEPING;
        open       = 0.04;
        openVel    = 0.0;
        veil       = 0.0;
        veilTarget = 1.0;
        sweepPos   = 0.0;
        sweepDraw  = 0.0;
        lockProg   = 0.0;
        lockIndex  = -1;
        flash      = 0.0;
        clock      = 0.0;
        hoverIndex = -1;
        filter     = "";

        requestFocusInWindow();
        startTimer();
        host.repaint();
        return true;
    }

    /** Leitet das Schließen ein (Abbruch ohne Auswahl). */
    void beginClose() {
        if (phase == FSweepPhase.CLOSING || phase == FSweepPhase.CLOSED) return;
        phase = FSweepPhase.CLOSING;
        veilTarget = 0.0;
        ensureRunning();
    }

    /** Sofortiges Aushängen ohne Animation. */
    void detachNow() {
        if (timer != null) timer.stop();
        phase = FSweepPhase.CLOSED;
        if (host != null) {
            Rectangle r = getBounds();
            host.remove(this);
            host.repaint(r);
            host = null;
        }
        glow = null;
        owner.popupDetached(this);
    }

    /** Bricht einen laufenden Sweep ab und zeigt sofort alle Linien. */
    void skipSweep() {
        if (phase != FSweepPhase.SWEEPING) return;
        sweepPos = 1.0;
        for (int i = 0; i < reveal.length; i++) {
            if (reveal[i] < 1.0) { reveal[i] = 1.0; revealV[i] = 0.0; }
        }
        phase = FSweepPhase.ARMED;
        owner.fireSweepFinished();
        repaintPanel();
    }

    boolean isLive() { return phase != FSweepPhase.CLOSED && host != null; }

    FSweepPhase getPhase() { return phase; }

    /** Zeichnet das Instrumentenfeld neu (bzw. alles, wenn der Schleier animiert). */
    void repaintPanel() {
        if (host == null) return;
        if (phase == FSweepPhase.SWEEPING || phase == FSweepPhase.CLOSING || open < 0.99) {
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
            case SWEEPING: {
                springOpen(thr);
                if (owner.isAnimated()) {
                    sweepPos += dt / Math.max(0.05, owner.getSweepSeconds());
                } else {
                    sweepPos = 1.0;
                }
                if (sweepPos >= 1.0) {
                    sweepPos = 1.0;
                    phase = FSweepPhase.ARMED;
                    owner.fireSweepFinished();
                }
                break;
            }
            case ARMED: {
                springOpen(thr);
                break;
            }
            case LOCKING: {
                lockProg += (1.06 - lockProg) * 0.13;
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
                        phase = FSweepPhase.CLOSING;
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

        // ---- Scan-Balken: im Lock auf die Ziellinie einrasten ----
        double target = sweepPos;
        if ((phase == FSweepPhase.LOCKING || flash > 0.0) && lockIndex >= 0) {
            target = owner.normalize(owner.wavelengthOf(lockIndex));
        }
        sweepDraw += (target - sweepDraw) * (phase == FSweepPhase.LOCKING ? 0.22 : 1.0);
        if (Math.abs(target - sweepDraw) < 0.0008) sweepDraw = target;

        // ---- Linien: Enthüllung, Filter, Hover ----
        FSpectrumPickerModel m = owner.getModel();
        if (m != null) {
            for (int i = 0; i < reveal.length && i < m.getEntryCount(); i++) {
                double t = owner.normalize(owner.wavelengthOf(i));
                boolean discovered = sweepPos >= t || phase == FSweepPhase.ARMED
                                  || phase == FSweepPhase.LOCKING;
                if (discovered && reveal[i] < 1.0 - thr) {
                    // Feder mit Überschwingen – der Peak "schlägt auf"
                    revealV[i] += (1.0 - reveal[i]) * 0.105 - revealV[i] * 0.235;
                    reveal[i]  += revealV[i];
                    if (Math.abs(1.0 - reveal[i]) < thr && Math.abs(revealV[i]) < thr) {
                        reveal[i] = 1.0;
                        revealV[i] = 0.0;
                    }
                }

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

    // ============================================================ Layout

    private void initLines() {
        FSpectrumPickerModel m = owner.getModel();
        int n = m == null ? 0 : m.getEntryCount();
        reveal   = new double[n];
        revealV  = new double[n];
        fade     = new double[n];
        hoverAmt = new double[n];
        lineX    = new double[n];
        match    = new boolean[n];
        for (int i = 0; i < n; i++) {
            match[i] = true;
            fade[i]  = 1.0;
        }
    }

    private void computeLayout() {
        int w = Math.max(120, getWidth());
        int h = Math.max(120, getHeight());

        traceH = owner.isTraceVisible() ? owner.getTraceHeight() : 0;
        barH   = owner.getBarHeight();
        int axisH = owner.isAxisVisible() ? AXIS_H : 6;

        panelW = Math.min(owner.getPanelWidth(), w - 48);
        if (panelW < 240) panelW = Math.max(120, w - 24);

        panelH = PAD + HEADER + barH + axisH
               + (traceH > 0 ? traceH + 10 : 0)
               + READOUT + PAD;
        if (panelH > h - 24) {
            // Bei knapper Höhe zuerst das Diagramm, dann den Balken kürzen
            int over = panelH - (h - 24);
            int cutTrace = Math.min(over, traceH);
            traceH -= cutTrace;
            over   -= cutTrace;
            barH    = Math.max(40, barH - over);
            panelH  = PAD + HEADER + barH + axisH
                    + (traceH > 0 ? traceH + 10 : 0) + READOUT + PAD;
        }

        panelX = (w - panelW) / 2;
        panelY = (h - panelH) / 2;

        barX = panelX + PAD;
        barW = panelW - 2 * PAD;
        barY = panelY + PAD + HEADER;
        axisY = barY + barH;
        traceY = axisY + axisH + (traceH > 0 ? 10 : 0);
        readoutY = traceY + traceH + 6;
    }

    private void layoutLines(FSpectrumPickerModel m) {
        int n = Math.min(lineX.length, m.getEntryCount());
        for (int i = 0; i < n; i++) {
            lineX[i] = barX + owner.normalize(owner.wavelengthOf(i)) * barW;
        }
    }

    /** Vertikaler Skalierungsfaktor des Felds während der Auf-/Zu-Animation. */
    private double panelScale() {
        return 0.80 + 0.20 * Math.min(1.15, open);
    }

    // ============================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        FSpectrumPickerModel m = owner.getModel();
        if (m == null || m.getEntryCount() == 0) return;

        computeLayout();
        if (lineX.length != m.getEntryCount()) initLines();
        layoutLines(m);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            paintVeil(g2);
            if (open < 0.02) return;

            // Das Feld fährt vertikal auf – Ursprung bleibt die Feldmitte
            Graphics2D p = (Graphics2D) g2.create();
            double sc = panelScale();
            p.translate(0, panelY + panelH / 2.0);
            p.scale(1.0, sc);
            p.translate(0, -(panelY + panelH / 2.0));

            paintPanel(p);
            Shape oldClip = p.getClip();
            p.clip(new RoundRectangle2D.Float(panelX + 1f, panelY + 1f,
                    panelW - 2f, panelH - 2f, owner.getPanelArc(), owner.getPanelArc()));

            paintHeader(p, m);
            paintBands(p, m);
            paintSpectrumStrip(p);
            paintBloom(p, m);
            paintNoise(p, m);
            paintLines(p, m);
            paintAxis(p);
            paintTrace(p, m);
            paintSweep(p);
            paintReadout(p, m);

            p.setClip(oldClip);
            paintChips(p, m);
            p.dispose();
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

    private void paintHeader(Graphics2D g2, FSpectrumPickerModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);

        g2.setFont(t.getFont(FFontRole.TITLE));
        FontMetrics fm = g2.getFontMetrics();
        int y = panelY + PAD + fm.getAscent() - 2;
        g2.setColor(FColors.withAlpha(t.getText(), al));
        g2.drawString("Spektralanalyse", barX, y);

        String right = owner.getScale().getLabel() + "  ·  "
                     + Math.round(owner.getScaleMin()) + "–" + Math.round(owner.getScaleMax()) + " nm"
                     + "  ·  " + m.getEntryCount() + " Linien";
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fc = g2.getFontMetrics();
        g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
        g2.drawString(right, barX + barW - fc.stringWidth(right), y);

        // Fortschrittsbalken des Sweeps
        if (phase == FSweepPhase.SWEEPING) {
            float py = panelY + PAD + HEADER - 8f;
            g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.35f));
            g2.fill(new Rectangle2D.Float(barX, py, barW, 2f));
            g2.setColor(FColors.withAlpha(owner.getSweepColor(), al * 0.9f));
            g2.fill(new Rectangle2D.Float(barX, py, (float) (barW * sweepPos), 2f));
        }
    }

    private void paintBands(Graphics2D g2, FSpectrumPickerModel m) {
        if (!owner.isBandsVisible() || m.getBandCount() == 0) return;
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < m.getBandCount(); i++) {
            FSpectrumBand b = m.getBand(i);
            if (b == null) continue;
            double t0 = owner.normalize(b.getFrom());
            double t1 = owner.normalize(b.getTo());
            if (t1 <= t0) continue;

            float x0 = (float) (barX + t0 * barW);
            float x1 = (float) (barX + t1 * barW);
            Color tint = b.getTint() != null ? b.getTint() : owner.getBandColor();

            g2.setColor(FColors.withAlpha(tint, owner.getBandAlpha() * al));
            g2.fill(new Rectangle2D.Float(x0, barY, x1 - x0, barH));

            g2.setColor(FColors.withAlpha(tint, al * 0.45f));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Line2D.Float(x0, barY, x0, barY + barH));

            String name = b.getName();
            if (name != null && name.length() > 0 && x1 - x0 > fm.stringWidth(name) + 10) {
                g2.setColor(FColors.withAlpha(tint, al * 0.85f));
                g2.drawString(name, x0 + 5, barY + fm.getAscent() + 3);
            }
        }
    }

    /** Der eigentliche Spektrum-Farbverlauf als Hintergrund des Balkens. */
    private void paintSpectrumStrip(Graphics2D g2) {
        float al = (float) (owner.getSpectrumAlpha() * clamp01(open));
        if (al <= 0.004f || barW <= 0) return;

        FSpectrumPalette pal = owner.getPalette();
        int steps = Math.max(16, Math.min(barW, 360));
        float sw = (float) barW / steps;
        float stripH = barH * 0.20f;
        float y = barY + barH - stripH;

        for (int i = 0; i < steps; i++) {
            double t = (double) i / (steps - 1);
            Color c = pal == FSpectrumPalette.SPECTRAL
                    ? FSpectrumPalette.colorForWavelength(owner.denormalize(t))
                    : pal.colorAt(t);
            g2.setColor(FColors.withAlpha(c, al));
            g2.fill(new Rectangle2D.Float(barX + i * sw, y, sw + 1f, stripH));
        }

        // Grundlinie
        g2.setColor(FColors.withAlpha(owner.getAxisColor(), (float) (0.55 * clamp01(open))));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new Line2D.Float(barX, barY + barH, barX + barW, barY + barH));
    }

    private void paintBloom(Graphics2D g2, FSpectrumPickerModel m) {
        if (!owner.isBloomEnabled() || owner.getBloomAlpha() <= 0.01f || open < 0.05) return;
        if (panelW < 4 || panelH < 4) return;

        if (glow == null) glow = new FGlowBuffer(panelW, panelH);
        else glow.resize(panelW, panelH);
        glow.clear();

        int n = Math.min(lineX.length, m.getEntryCount());
        double baseR = Math.max(3.0, owner.getLineWidth() * 2.9);

        for (int i = 0; i < n; i++) {
            double vis = reveal[i] * fade[i];
            if (vis < 0.04) continue;
            FSpectralEntry e = m.getEntry(i);
            if (e == null) continue;
            Color c = owner.colorOf(i);

            double hgt = barH * e.getIntensity() * Math.min(1.15, reveal[i]);
            double x = lineX[i] - panelX;
            double yBase = barY + barH - panelY;
            double r = baseR * (1.0 + 0.9 * hoverAmt[i]);
            double inten = (0.13 + 0.30 * hoverAmt[i]) * vis;
            if (i == lockIndex) inten += 0.55 * lockProg;

            int seg = Math.max(2, (int) (hgt / (baseR * 1.4)));
            for (int k = 0; k <= seg; k++) {
                double y = yBase - hgt * k / (double) seg;
                double falloff = 1.0 - 0.45 * k / (double) seg;
                glow.addDisc(x, y, r, c.getRed(), c.getGreen(), c.getBlue(), inten * falloff);
            }
        }

        // Scan-Balken leuchtet mit
        if (phase == FSweepPhase.SWEEPING || phase == FSweepPhase.LOCKING || flash > 0.0) {
            Color sc = owner.getSweepColor();
            double x = barX + sweepDraw * barW - panelX;
            int seg = Math.max(3, barH / 18);
            for (int k = 0; k <= seg; k++) {
                double y = barY - panelY + barH * k / (double) seg;
                glow.addDisc(x, y, baseR * 2.2, sc.getRed(), sc.getGreen(), sc.getBlue(),
                             0.10 + 0.30 * flash);
            }
        }

        java.awt.Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                clamp01f((float) (owner.getBloomAlpha() * clamp01(open)))));
        g2.translate(panelX, panelY);
        glow.drawTo(g2);
        g2.translate(-panelX, -panelY);
        g2.setComposite(old);
    }

    /** Herausgefilterte Linien sinken auf einen zappelnden Rauschpegel ab. */
    private void paintNoise(Graphics2D g2, FSpectrumPickerModel m) {
        float na = owner.getNoiseAlpha();
        if (na <= 0.004f) return;
        int n = Math.min(lineX.length, m.getEntryCount());
        float al = (float) clamp01(open);

        g2.setStroke(new BasicStroke(Math.max(1f, owner.getLineWidth() * 0.55f)));
        for (int i = 0; i < n; i++) {
            double rest = (1.0 - fade[i]) * reveal[i];
            if (rest < 0.05) continue;
            // deterministisches Pseudo-Rauschen aus Index und Uhr
            double jitter = 0.5 + 0.5 * Math.sin(i * 12.9898 + clock * 5.7)
                                * Math.cos(i * 4.1414 + clock * 3.1);
            double h = barH * 0.055 * (0.45 + 0.55 * jitter);
            float x = (float) lineX[i];
            g2.setColor(FColors.withAlpha(owner.colorOf(i), (float) (na * rest * al)));
            g2.draw(new Line2D.Double(x, barY + barH, x, barY + barH - h));
        }
    }

    private void paintLines(Graphics2D g2, FSpectrumPickerModel m) {
        int n = Math.min(lineX.length, m.getEntryCount());
        float al = (float) clamp01(open);
        int sel = m.getSelectedIndex();

        for (int i = 0; i < n; i++) {
            double vis = reveal[i] * fade[i];
            if (vis < 0.02) continue;
            FSpectralEntry e = m.getEntry(i);
            if (e == null) continue;

            Color c = owner.colorOf(i);
            float a = (float) (al * vis * (e.isEnabled() ? 1.0 : 0.42));
            double rv = Math.min(1.18, reveal[i]);         // Überschwingen sichtbar lassen
            double hgt = barH * e.getIntensity() * rv;
            if (i == lockIndex) hgt *= 1.0 + 0.30 * lockProg;
            if (hgt < 1) continue;

            float x = (float) lineX[i];
            float y0 = barY + barH;
            float y1 = (float) (y0 - hgt);
            float lw = owner.getLineWidth() * (1.0f + 0.85f * (float) hoverAmt[i]);

            // Verlauf: unten kräftig, oben ausdünnend
            g2.setPaint(new GradientPaint(0, y0, FColors.withAlpha(c, a),
                                          0, y1, FColors.withAlpha(FColors.lighten(c, 0.5f), a * 0.55f)));
            g2.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(x, y0, x, y1));

            // Kopfpunkt
            float hr = lw * 0.95f;
            g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.65f), a));
            g2.fill(new Ellipse2D.Float(x - hr, y1 - hr, 2 * hr, 2 * hr));

            // Auswahl-Marker
            if (i == sel && phase != FSweepPhase.LOCKING) {
                g2.setColor(FColors.withAlpha(owner.getLockColor(), a * 0.9f));
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(new Ellipse2D.Float(x - hr - 3.5f, y1 - hr - 3.5f,
                                            2 * hr + 7f, 2 * hr + 7f));
            }

            // Glyph über der Linie
            if (e.getIcon() != null && hoverAmt[i] > 0.15) {
                int dim = 16;
                Graphics2D ig = (Graphics2D) g2.create();
                ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                ig.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        clamp01f((float) (a * hoverAmt[i]))));
                ig.translate(x - dim / 2.0, y1 - dim - 8);
                try {
                    ((FIcon) e.getIcon()).paintGlyph(ig, dim);
                } catch (RuntimeException ignore) {
                    // defektes Fremd-Glyph darf den Paint-Pfad nicht abbrechen
                }
                ig.dispose();
            }
        }
    }

    private void paintAxis(Graphics2D g2) {
        if (!owner.isAxisVisible()) return;
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        double lo = owner.getScaleMin(), hi = owner.getScaleMax();
        double step = niceStep((hi - lo) / 9.0);
        if (step <= 0) return;

        g2.setFont(t.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        g2.setStroke(new BasicStroke(1f));

        double first = Math.ceil(lo / step) * step;
        for (double v = first; v <= hi + 1e-6; v += step) {
            float x = (float) (barX + owner.normalize(v) * barW);
            g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.45f));
            g2.draw(new Line2D.Float(x, barY + barH, x, barY + barH + 5));

            String s = formatNm(v);
            int sw = fm.stringWidth(s);
            float tx = x - sw / 2f;
            if (tx < barX) tx = barX;
            if (tx + sw > barX + barW) tx = barX + barW - sw;
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.85f));
            g2.drawString(s, tx, barY + barH + 6 + fm.getAscent());
        }
    }

    /** Intensitätsdiagramm: Summe gaußförmiger Peaks über alle sichtbaren Linien. */
    private void paintTrace(Graphics2D g2, FSpectrumPickerModel m) {
        if (traceH <= 4 || barW <= 2) return;
        float al = (float) clamp01(open);
        int n = Math.min(lineX.length, m.getEntryCount());

        int stepPx = 2;
        int cols = barW / stepPx + 1;
        double[] v = new double[cols];
        double peak = 0.0;

        for (int i = 0; i < n; i++) {
            double vis = reveal[i] * fade[i];
            if (vis < 0.02) continue;
            FSpectralEntry e = m.getEntry(i);
            if (e == null) continue;
            double amp   = e.getIntensity() * Math.min(1.0, reveal[i]) * fade[i];
            double sigma = Math.max(1.6, 5.0 * e.getWidth());
            double cxp   = lineX[i] - barX;
            int from = (int) Math.max(0, (cxp - 4 * sigma) / stepPx);
            int to   = (int) Math.min(cols - 1, (cxp + 4 * sigma) / stepPx);
            for (int k = from; k <= to; k++) {
                double d = (k * stepPx - cxp) / sigma;
                v[k] += amp * Math.exp(-0.5 * d * d);
            }
        }
        for (int k = 0; k < cols; k++) if (v[k] > peak) peak = v[k];
        if (peak < 1e-6) peak = 1.0;

        float base = traceY + traceH;
        GeneralPath area = new GeneralPath();
        GeneralPath curve = new GeneralPath();
        area.moveTo(barX, base);
        for (int k = 0; k < cols; k++) {
            float x = barX + k * stepPx;
            float y = (float) (base - (v[k] / peak) * (traceH - 4));
            if (k == 0) curve.moveTo(x, y); else curve.lineTo(x, y);
            area.lineTo(x, y);
        }
        area.lineTo(barX + (cols - 1) * stepPx, base);
        area.closePath();

        Color tc = owner.getTraceColor();
        g2.setPaint(new GradientPaint(0, traceY, FColors.withAlpha(tc, al * 0.35f),
                                      0, base, FColors.withAlpha(tc, 0f)));
        g2.fill(area);

        g2.setColor(FColors.withAlpha(FColors.lighten(tc, 0.25f), al * 0.95f));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(curve);

        g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.30f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Float(barX, base, barX + barW, base));
    }

    private void paintSweep(Graphics2D g2) {
        boolean show = phase == FSweepPhase.SWEEPING || phase == FSweepPhase.LOCKING || flash > 0.0;
        if (!show) return;

        float al = (float) clamp01(open);
        float x = (float) (barX + sweepDraw * barW);
        float y0 = barY;
        float y1 = barY + barH + (traceH > 0 ? (traceY + traceH - (barY + barH)) : 0);

        Color sc = owner.getSweepColor();

        // Nachglühen hinter dem Balken
        float tail = 26f;
        g2.setPaint(new GradientPaint(x - tail, 0, FColors.withAlpha(sc, 0f),
                                      x, 0, FColors.withAlpha(sc, al * 0.30f)));
        g2.fill(new Rectangle2D.Float(x - tail, y0, tail, y1 - y0));

        g2.setColor(FColors.withAlpha(sc, al * (0.85f + 0.15f * (float) flash)));
        g2.setStroke(new BasicStroke(1.6f + 2.2f * (float) flash));
        g2.draw(new Line2D.Float(x, y0, x, y1));

        // Lock-Blitz als aufgehender Ring am Kopf der Linie
        if (flash > 0.0 && lockIndex >= 0) {
            double r = 8 + 46 * (1.0 - flash);
            float cy = barY + barH;
            g2.setColor(FColors.withAlpha(owner.getLockColor(), (float) (0.8 * flash)));
            g2.setStroke(new BasicStroke((float) Math.max(1.0, 5.0 * flash)));
            g2.draw(new Ellipse2D.Double(x - r, cy - r, 2 * r, 2 * r));
        }
    }

    private void paintReadout(Graphics2D g2, FSpectrumPickerModel m) {
        FTheme t = FTheme.getInstance();
        float al = (float) clamp01(open);
        int idx = hoverIndex >= 0 ? hoverIndex
                : (lockIndex >= 0 ? lockIndex : m.getSelectedIndex());
        FSpectralEntry e = m.getEntry(idx);

        float y = readoutY;
        g2.setColor(FColors.withAlpha(t.getGlassRim(), al * 0.25f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Line2D.Float(barX, y, barX + barW, y));

        g2.setFont(t.getFont(FFontRole.LABEL));
        FontMetrics fm = g2.getFontMetrics();
        int baseline = (int) (y + 12 + fm.getAscent());

        if (e != null) {
            g2.setColor(FColors.withAlpha(owner.colorOf(idx), al));
            g2.fill(new Ellipse2D.Float(barX, baseline - 8, 8, 8));

            g2.setColor(FColors.withAlpha(t.getText(), al));
            g2.drawString(e.getLabel(), barX + 15, baseline);
            int x = barX + 15 + fm.stringWidth(e.getLabel()) + 14;

            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();
            String nm = formatNm(owner.wavelengthOf(idx)) + " nm";
            g2.setColor(FColors.withAlpha(owner.getAxisColor(), al * 0.95f));
            g2.drawString(nm, x, baseline);
            x += fc.stringWidth(nm) + 14;

            String inten = "I = " + Math.round(e.getIntensity() * 100) + " %";
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.95f));
            g2.drawString(inten, x, baseline);
            x += fc.stringWidth(inten) + 14;

            if (e.getDetail() != null && e.getDetail().length() > 0
                    && x + fc.stringWidth(e.getDetail()) < barX + barW) {
                g2.drawString(e.getDetail(), x, baseline);
            }
            if (!e.isEnabled()) {
                String off = "gesperrt";
                g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.8f));
                g2.drawString(off, barX + barW - fc.stringWidth(off), baseline);
            }
        } else {
            g2.setFont(t.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.withAlpha(t.getTextMuted(), al * 0.9f));
            g2.drawString(hintText(m), barX, baseline);
        }

        // Filterzeile rechts
        if (filter.length() > 0) {
            int hits = 0;
            for (int i = 0; i < match.length; i++) if (match[i]) hits++;
            String f = "Filter: " + filter + "   (" + hits + "/" + m.getEntryCount() + ")";
            g2.setFont(t.getFont(FFontRole.CAPTION));
            FontMetrics fc = g2.getFontMetrics();
            g2.setColor(FColors.withAlpha(t.getText(), al));
            g2.drawString(f, barX + barW - fc.stringWidth(f), (int) (y + 12 + fc.getAscent()) + 18);
        }
    }

    private String hintText(FSpectrumPickerModel m) {
        if (phase == FSweepPhase.SWEEPING) return "Analysiere …  ·  Klick oder Taste überspringt den Scan";
        if (owner.isTypeAheadEnabled()) {
            return "Tippen filtert (auch nm)  ·  Pfeiltasten wechseln  ·  ENTER wählt  ·  ESC schließt";
        }
        return "Pfeiltasten wechseln  ·  ENTER wählt  ·  ESC schließt";
    }

    private void paintChips(Graphics2D g2, FSpectrumPickerModel m) {
        if (phase == FSweepPhase.LOCKING) return;
        boolean always = owner.isAlwaysShowLabels();
        if (!always && !owner.isHoverChipVisible()) return;

        FTheme t = FTheme.getInstance();
        int n = Math.min(lineX.length, m.getEntryCount());
        for (int i = 0; i < n; i++) {
            double vis = always ? Math.max(0.5, hoverAmt[i]) : hoverAmt[i];
            vis *= fade[i] * Math.min(1.0, reveal[i]);
            if (vis < 0.04) continue;
            FSpectralEntry e = m.getEntry(i);
            if (e == null) continue;

            double hgt = barH * e.getIntensity() * Math.min(1.0, reveal[i]);
            paintChip(g2, t, e, i, lineX[i], barY + barH - hgt,
                      (float) (vis * clamp01(open)), always && hoverAmt[i] < 0.5);
        }
    }

    private void paintChip(Graphics2D g2, FTheme t, FSpectralEntry e, int index,
                           double x, double yTop, float a, boolean compact) {
        Font fLabel = t.getFont(FFontRole.LABEL);
        Font fSub   = t.getFont(FFontRole.CAPTION);

        g2.setFont(fLabel);
        FontMetrics fm = g2.getFontMetrics();
        String label = e.getLabel();
        String sub = compact ? null : (formatNm(owner.wavelengthOf(index)) + " nm");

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

        int bx = (int) Math.round(x - w / 2.0);
        int by = (int) Math.round(yTop - h - 12);
        bx = clamp(bx, barX, Math.max(barX, barX + barW - w));
        by = clamp(by, panelY + 4, Math.max(panelY + 4, barY + barH - h));

        Shape box = new RoundRectangle2D.Float(bx, by, w, h, 12, 12);

        g2.setColor(FColors.withAlpha(t.getShadow(), a * 0.5f));
        g2.fill(new RoundRectangle2D.Float(bx + 1.5f, by + 2.5f, w, h, 12, 12));
        g2.setColor(FColors.withAlpha(FColors.darken(t.getSurface(), 0.14f), a * 0.94f));
        g2.fill(box);
        g2.setColor(FColors.withAlpha(owner.colorOf(index), a * 0.85f));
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
            @Override public void mouseMoved(MouseEvent e)  { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); }

            @Override public void mouseReleased(MouseEvent e) {
                if (phase == FSweepPhase.SWEEPING) { skipSweep(); return; }
                if (phase != FSweepPhase.ARMED) return;

                if (!inPanel(e.getX(), e.getY())) { beginClose(); return; }
                int hit = lineAt(e.getX(), e.getY());
                if (hit >= 0) lock(hit);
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
        if (phase == FSweepPhase.SWEEPING) {
            skipSweep();
            e.consume();
            return;
        }
        if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) {
            int idx = hoverIndex >= 0 ? hoverIndex : firstMatch();
            if (idx >= 0) lock(idx);
            e.consume();
        } else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_DOWN) {
            step(1);
            e.consume();
        } else if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_UP) {
            step(-1);
            e.consume();
        } else if (k == KeyEvent.VK_HOME) {
            setHover(firstMatch());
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
        if (!owner.isTypeAheadEnabled() || phase != FSweepPhase.ARMED) return;
        char c = e.getKeyChar();
        if (c < ' ' || c == KeyEvent.CHAR_UNDEFINED) return;
        if (filter.length() >= 24) return;
        filter += c;
        syncFilter();
    }

    /** Aktualisiert die Trefferflags und zieht den Hover auf einen gültigen Treffer. */
    private void syncFilter() {
        FSpectrumPickerModel m = owner.getModel();
        if (m == null) return;
        String needle = filter.toLowerCase();
        for (int i = 0; i < match.length && i < m.getEntryCount(); i++) {
            FSpectralEntry e = m.getEntry(i);
            match[i] = e != null && e.matches(needle);
        }
        if (hoverIndex >= 0 && hoverIndex < match.length && !match[hoverIndex]) setHover(-1);
        if (hoverIndex < 0 && filter.length() > 0) setHover(firstMatch());
        ensureRunning();
        repaintPanel();
    }

    /** Verschiebt den Hover um {@code dir} Treffer entlang der Wellenlängenachse. */
    private void step(int dir) {
        FSpectrumPickerModel m = owner.getModel();
        if (m == null) return;
        int n = m.getEntryCount();
        if (n == 0) return;
        if (phase == FSweepPhase.SWEEPING) { skipSweep(); return; }

        int start = hoverIndex < 0 ? (dir > 0 ? -1 : 0) : hoverIndex;
        for (int s = 1; s <= n; s++) {
            int i = ((start + dir * s) % n + n) % n;
            FSpectralEntry e = m.getEntry(i);
            if (match[i] && e != null && e.isEnabled()) {
                setHover(i);
                return;
            }
        }
    }

    private int firstMatch() {
        FSpectrumPickerModel m = owner.getModel();
        if (m == null) return -1;
        for (int i = 0; i < match.length && i < m.getEntryCount(); i++) {
            FSpectralEntry e = m.getEntry(i);
            if (match[i] && e != null && e.isEnabled()) return i;
        }
        return -1;
    }

    private void updateHover(int mx, int my) {
        setHover(lineAt(mx, my));
    }

    private void setHover(int idx) {
        if (idx == hoverIndex) return;
        hoverIndex = idx;
        owner.fireHover(idx);
        ensureRunning();
        repaintPanel();
    }

    /** {@code true}, wenn der Punkt im Instrumentenfeld liegt. */
    private boolean inPanel(int x, int y) {
        return x >= panelX && x <= panelX + panelW && y >= panelY && y <= panelY + panelH;
    }

    /**
     * Index der Linie unter {@code (mx,my)}. Getroffen wird die horizontal
     * nächstgelegene sichtbare Linie innerhalb einer Toleranz; senkrecht zählt der
     * gesamte Balken- und Diagrammbereich, damit die Bedienung nicht pixelgenau
     * sein muss.
     */
    private int lineAt(int mx, int my) {
        FSpectrumPickerModel m = owner.getModel();
        if (m == null) return -1;
        int yTop = barY - 6;
        int yBot = (traceH > 0 ? traceY + traceH : barY + barH) + 6;
        if (my < yTop || my > yBot) return -1;
        if (mx < barX - 8 || mx > barX + barW + 8) return -1;

        int n = Math.min(lineX.length, m.getEntryCount());
        double tol = Math.max(9.0, owner.getLineWidth() * 3.5);
        int best = -1;
        double bestD = Double.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            if (!match[i] || reveal[i] < 0.25) continue;
            FSpectralEntry e = m.getEntry(i);
            if (e == null || !e.isEnabled()) continue;
            double d = Math.abs(mx - lineX[i]);
            if (d <= tol && d < bestD) {
                best = i;
                bestD = d;
            }
        }
        return best;
    }

    /** Startet das Einrasten auf {@code index}. */
    private void lock(int index) {
        FSpectrumPickerModel m = owner.getModel();
        if (m == null) return;
        FSpectralEntry e = m.getEntry(index);
        if (e == null || !e.isEnabled()) return;

        lockIndex  = index;
        lockProg   = 0.0;
        flash      = 0.0;
        hoverIndex = -1;
        phase      = FSweepPhase.LOCKING;
        ensureRunning();
        repaint();
    }

    // ============================================================ Hilfen

    /** Rundet auf eine "schöne" Schrittweite (1, 2, 5 &times; Zehnerpotenz). */
    private static double niceStep(double raw) {
        if (raw <= 0 || Double.isNaN(raw) || Double.isInfinite(raw)) return 0;
        double exp = Math.floor(Math.log10(raw));
        double pow = Math.pow(10, exp);
        double f = raw / pow;
        double nice = f <= 1.0 ? 1.0 : (f <= 2.0 ? 2.0 : (f <= 5.0 ? 5.0 : 10.0));
        return nice * pow;
    }

    /** Wellenlängen ohne Nachkommastellen, außer bei sehr feiner Skala. */
    private String formatNm(double v) {
        double span = owner.getScaleMax() - owner.getScaleMin();
        if (span <= 40.0) return String.format("%.1f", Double.valueOf(v));
        return String.valueOf(Math.round(v));
    }

    private static int clamp(int v, int lo, int hi) { return v < lo ? lo : (v > hi ? hi : v); }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    private static float clamp01f(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
}
