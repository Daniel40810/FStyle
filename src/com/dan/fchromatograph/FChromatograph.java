package com.dan.fchromatograph;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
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
 * Gel-Elektrophorese als Datenvisualisierung: Proben werden in die Taschen
 * geladen, wandern unter Spannung durch die Spuren und trennen sich zu
 * leuchtenden <b>Banden</b> auf.
 *
 * <p>Die Laufweite jeder Bande folgt ihrem Datenwert über den
 * {@link FMigrationMode} &mdash; standardmäßig logarithmisch, also so, wie sich
 * ein echtes Gel verhält: große Werte bleiben nahe der Tasche, kleine laufen
 * weit. Aus dem Verhältnis von Laufweite zur Laufmittelfront ergibt sich der
 * R<sub>f</sub>-Wert, den das Popup mit ausweist.</p>
 *
 * <p>Was dabei animiert wird:</p>
 * <ul>
 *   <li><b>Beladen</b> &mdash; Tropfen fallen nacheinander in die Taschen.</li>
 *   <li><b>Lauf</b> &mdash; alle Banden starten gemeinsam und fächern auf;
 *       dabei verbreitern sie sich diffusionsbedingt mit &radic;Laufweite.</li>
 *   <li><b>Smile-Effekt</b> &mdash; Randspuren laufen minimal langsamer, die
 *       Bandenlinie wölbt sich wie im echten Gel ({@link #setSmile(double)}).</li>
 *   <li><b>Laufmittelfront</b> &mdash; eine diffuse Linie eilt allen Banden voraus.</li>
 *   <li><b>Spannung</b> &mdash; Elektroden flimmern, ein Funke läuft über den
 *       Draht, an der Anode perlen Elektrolyse-Bläschen.</li>
 *   <li><b>Färben</b> &mdash; nach dem Lauf entwickeln sich die Banden zu voller
 *       Farbe; unter {@link #setUvLight(boolean) UV-Licht} leuchten
 *       Fluoreszenzfarbstoffe auf.</li>
 * </ul>
 *
 * <pre>{@code
 * DefaultFChromatographModel m = new DefaultFChromatographModel("kDa", 9, 260);
 * int a = m.addLane("Probe A");
 * m.addBand(a, "BSA", 66);
 *
 * FChromatograph gel = new FChromatograph(m);
 * FChromatographStyler.agarose().apply(gel);
 * gel.startRun();
 * }</pre>
 *
 * @author com.dan
 */
public class FChromatograph extends JComponent {

    // ================================================================= Farben

    private Color gelColor         = new Color(0x0E, 0x16, 0x1F);
    private Color gelRimColor      = new Color(140, 200, 255, 150);
    private Color laneColor        = new Color(0x06, 0x0C, 0x13, 150);
    private Color laneRimColor     = new Color(140, 200, 255, 45);
    private Color wellColor        = new Color(0x04, 0x08, 0x0D);
    private Color wellRimColor     = new Color(140, 200, 255, 120);
    private Color frontColor       = new Color(0x4C, 0x6B, 0xFF);
    private Color cathodeColor     = new Color(0x6E, 0xC8, 0xFF);
    private Color anodeColor       = new Color(0xFF, 0x6E, 0x8E);
    private Color ladderColor      = new Color(140, 200, 255, 120);
    private Color ladderLabelColor = new Color(0x8F, 0xA9, 0xB6);
    private Color laneLabelColor   = new Color(0xC8, 0xD8, 0xE6);
    private Color statusColor      = new Color(0x8F, 0xA9, 0xB6);
    private Color selectionColor   = new Color(0x00, 0xE0, 0xD4);
    private Color bufferColor      = new Color(0x9E, 0xD8, 0xFF, 26);
    private Color glassHighlight   = new Color(255, 255, 255, 110);
    private Color shadowColor      = new Color(0, 0, 0, 90);

    // ============================================================= Geometrie

    private int   padding         = 14;
    private int   ladderWidth     = 56;
    private int   laneLabelHeight = 20;
    private int   statusHeight    = 18;
    private int   electrodeGap    = 18;
    private int   wellHeight      = 11;
    private int   laneGap         = 8;
    private int   gelInset        = 10;
    private int   gelArc          = 12;
    private double bandThickness  = 9.0;
    private float rimStrokeWidth  = 1.6f;

    // ============================================================= Animation

    private double runSpeed      = 0.0062;
    private double loadSpeed     = 0.022;
    private double stainSpeed    = 0.016;
    private double diffusion     = 0.85;
    private double smile         = 0.055;
    private double wobbleAmount  = 0.55;
    private double glowSpread    = 2.6;
    private double glowIntensity = 0.42;
    private double popupEase     = 0.22;
    private double uvEase        = 0.10;
    private int    loopPause     = 80;

    // ================================================================= Flags

    private boolean animated          = true;
    private boolean glowEnabled       = true;
    private boolean ladderVisible     = true;
    private boolean laneLabelsVisible = true;
    private boolean wellsVisible      = true;
    private boolean frontVisible      = true;
    private boolean bubblesVisible    = true;
    private boolean shimmerVisible    = true;
    private boolean statusVisible     = true;
    private boolean bandLabelsVisible = false;
    private boolean interactive       = true;
    private boolean autoRun           = true;
    private boolean uvLight           = false;
    private boolean loop              = false;

    // ================================================================= Werte

    private int voltage    = 120;
    private int maxVoltage = 300;

    private FGelStain      stain         = FGelStain.F_STYLE;
    private FMigrationMode migrationMode = FMigrationMode.LOGARITHMIC;

    // ================================================================= Daten

    private FChromatographModel model;

    private final CopyOnWriteArrayList<FChromatographListener> listeners =
            new CopyOnWriteArrayList<FChromatographListener>();

    // =============================================================== Zustand

    private FRunPhase phase = FRunPhase.IDLE;
    private double runProgress;
    private double loadProgress;
    private double stainProgress;
    private double uvAnim;
    private double popupAnim;
    private int    loopWait;
    private int    frame;
    private boolean startPending;

    private int hoverLane = -1, hoverIndex = -1;
    private int selLane   = -1, selIndex   = -1;

    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final FGlowBuffer glow = new FGlowBuffer();
    private final FBandPopup popup = new FBandPopup();
    private final Random rnd = new Random(20260730L);
    private final ModelBridge bridge = new ModelBridge();

    // gecachte Geometrie
    private int gx, gy, gw, gh;
    private int runTop, runBottom, wellTop;
    private double laneW, laneStep;
    private int labelBaselineY, cathodeY, anodeY;

    private Timer timer;

    // ================================================================ Aufbau

    public FChromatograph() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        setPreferredSize(new Dimension(560, 380));
        setModel(DefaultFChromatographModel.sample());
        installInput();
    }

    public FChromatograph(FChromatographModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }

            @Override public void mouseExited(MouseEvent e) {
                if (hoverLane >= 0) {
                    hoverLane = hoverIndex = -1;
                    setCursor(Cursor.getDefaultCursor());
                    ensureRunning();
                    repaint();
                }
            }

            @Override public void mousePressed(MouseEvent e) {
                if (!interactive) return;
                updateHover(e.getX(), e.getY());
                if (hoverLane >= 0) {
                    select(hoverLane, hoverIndex);
                } else if (selLane >= 0) {
                    clearSelection();
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (autoRun && phase == FRunPhase.IDLE) startPending = true;
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FChromatographModel getModel() { return model; }

    public void setModel(FChromatographModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        hoverLane = hoverIndex = selLane = selIndex = -1;
        if (autoRun) {
            resetRun();
            startPending = true;
        }
        ensureRunning();
        revalidate();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if (autoRun && "structure".equals(evt.getPropertyName())) {
                resetRun();
                startPending = true;
            }
            ensureRunning();
            repaint();
        }
    }

    // ================================================================= Lauf

    /** Startet den kompletten Ablauf: Beladen &rarr; Lauf &rarr; Färben. */
    public void startRun() {
        loadProgress = 0;
        runProgress = 0;
        stainProgress = 0;
        loopWait = 0;
        startPending = false;
        setPhase(FRunPhase.LOADING);
        fireRunStarted();
        ensureRunning();
        repaint();
    }

    /** Setzt das Gel auf den unbeladenen Ausgangszustand zurück. */
    public void resetRun() {
        loadProgress = 0;
        runProgress = 0;
        stainProgress = 0;
        loopWait = 0;
        bubbles.clear();
        setPhase(FRunPhase.IDLE);
        repaint();
    }

    /** Springt ohne Animation ans Ende: alle Banden stehen, Gel ist gefärbt. */
    public void finishRun() {
        loadProgress = 1;
        runProgress = 1;
        stainProgress = 1;
        boolean wasDone = phase == FRunPhase.DONE;
        setPhase(FRunPhase.DONE);
        if (!wasDone) fireRunFinished();
        repaint();
    }

    /** Aktuelle Phase. */
    public FRunPhase getPhase() { return phase; }

    /** Lauffortschritt 0.0&ndash;1.0 &mdash; auch von Hand setzbar. */
    public double getRunProgress() { return runProgress; }

    public void setRunProgress(double p) {
        double v = clamp(p, 0, 1);
        if (Math.abs(v - runProgress) < 1e-9) return;
        runProgress = v;
        if (phase == FRunPhase.IDLE || phase == FRunPhase.LOADING) {
            loadProgress = 1;
            setPhase(FRunPhase.RUNNING);
        }
        repaint();
    }

    /** Entwicklungsgrad der Färbung 0.0&ndash;1.0. */
    public double getStainProgress() { return stainProgress; }

    public void setStainProgress(double p) {
        stainProgress = clamp(p, 0, 1);
        repaint();
    }

    private void setPhase(FRunPhase next) {
        if (next == phase) return;
        FRunPhase old = phase;
        phase = next;
        firePhaseChanged(old, next);
        ensureRunning();
    }

    // ============================================================= Auswahl

    /** Wählt eine Bande aus und meldet die Auswahl. */
    public void select(int lane, int index) {
        FGelBand b = bandAt(lane, index);
        selLane = b == null ? -1 : lane;
        selIndex = b == null ? -1 : index;
        fireBandSelected(selLane, selIndex, b);
        repaint();
    }

    /** Hebt die Auswahl auf. */
    public void clearSelection() {
        if (selLane < 0) return;
        selLane = selIndex = -1;
        fireBandSelected(-1, -1, null);
        repaint();
    }

    public int getSelectedLane() { return selLane; }

    public int getSelectedIndex() { return selIndex; }

    public FGelBand getSelectedBand() { return bandAt(selLane, selIndex); }

    /** R<sub>f</sub>-Wert einer Bande nach aktuellem {@link FMigrationMode}. */
    public double getRf(FGelBand band) {
        if (band == null || model == null) return 0;
        return migrationMode.rf(band.getValue(), model.getMinimum(), model.getMaximum());
    }

    // ============================================================ Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (startPending) return true;
        if (phase.isActive()) return true;
        if (animated) return true;                       // Flimmern, Schimmer
        if (Math.abs(popupAnim - (hoverLane >= 0 ? 1 : 0)) > 0.01) return true;
        if (Math.abs(uvAnim - (uvLight ? 1 : 0)) > 0.01) return true;
        return !bubbles.isEmpty();
    }

    private double voltageFactor() {
        return clamp(voltage / 120.0, 0.12, 3.0);
    }

    private void tick() {
        frame++;

        if (startPending && getWidth() > 0) startRun();

        switch (phase) {
            case LOADING:
                loadProgress += loadSpeed;
                if (loadProgress >= 1) {
                    loadProgress = 1;
                    setPhase(FRunPhase.RUNNING);
                }
                break;
            case RUNNING:
                runProgress += runSpeed * voltageFactor();
                if (runProgress >= 1) {
                    runProgress = 1;
                    setPhase(FRunPhase.STAINING);
                }
                break;
            case STAINING:
                stainProgress += stainSpeed;
                if (stainProgress >= 1) {
                    stainProgress = 1;
                    setPhase(FRunPhase.DONE);
                    fireRunFinished();
                }
                break;
            case DONE:
                if (loop && ++loopWait > loopPause) startRun();
                break;
            default:
                break;
        }

        uvAnim += ((uvLight ? 1.0 : 0.0) - uvAnim) * uvEase;
        popupAnim += ((hoverLane >= 0 ? 1.0 : 0.0) - popupAnim) * popupEase;

        updateBubbles();

        repaint();
        if (!needsAnimation() && timer != null) timer.stop();
    }

    private void updateBubbles() {
        if (!bubblesVisible || gw <= 0) {
            if (!bubbles.isEmpty()) bubbles.clear();
            return;
        }
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble b = bubbles.get(i);
            b.y -= b.speed;
            b.wobble += 0.16;
            b.x += Math.sin(b.wobble) * 0.5;
            b.life -= 0.014;
            if (b.life <= 0) bubbles.remove(i);
        }
        if (phase == FRunPhase.RUNNING && bubbles.size() < 70
                && rnd.nextDouble() < 0.30 * voltageFactor()) {
            Bubble b = new Bubble();
            b.x = gx + rnd.nextDouble() * gw;
            b.y = anodeY + 1;
            b.r = 1.2f + (float) rnd.nextDouble() * 2.2f;
            b.speed = 0.35f + (float) rnd.nextDouble() * 0.75f;
            b.life = 1f;
            b.wobble = (float) (rnd.nextDouble() * Math.PI * 2);
            bubbles.add(b);
        }
    }

    private static class Bubble {
        double x, y;
        float r, speed, life, wobble;
    }

    // ============================================================ Geometrie

    private void layoutGeometry() {
        int w = getWidth(), h = getHeight();
        int top = padding;
        labelBaselineY = top;
        if (laneLabelsVisible) top += laneLabelHeight;
        int bottom = h - padding;
        if (statusVisible) bottom -= statusHeight;

        gx = padding + (ladderVisible ? ladderWidth : 0);
        gw = w - padding - gx;
        gy = top + electrodeGap;
        gh = (bottom - electrodeGap) - gy;

        cathodeY = gy - electrodeGap / 2;
        anodeY   = gy + gh + electrodeGap / 2;

        wellTop   = gy + 9;
        runTop    = wellTop + wellHeight + 3;
        runBottom = gy + gh - 12;

        int n = laneCount();
        if (n > 0 && gw > 0) {
            double usable = gw - 2.0 * gelInset - (n - 1.0) * laneGap;
            laneW = Math.max(4.0, usable / n);
            laneStep = laneW + laneGap;
        } else {
            laneW = laneStep = 0;
        }
    }

    private boolean geometryValid() {
        return gw > 40 && gh > 40 && runBottom - runTop > 8 && laneCount() > 0;
    }

    private int laneCount() { return model == null ? 0 : model.getLaneCount(); }

    private double laneX(int lane) { return gx + gelInset + lane * laneStep; }

    private double laneCenterX(int lane) { return laneX(lane) + laneW / 2.0; }

    /** Der Smile-Effekt: Randspuren laufen minimal kürzer als die Mitte. */
    private double smileAt(double u) {
        double d = 2.0 * u - 1.0;
        return 1.0 - smile * d * d;
    }

    private double laneSmile(int lane) {
        int n = laneCount();
        double u = n <= 1 ? 0.5 : (lane + 0.5) / n;
        return smileAt(u);
    }

    private double runLength() { return runBottom - runTop; }

    private double bandCenterY(int lane, double rf) {
        double y = runTop + rf * runLength() * runProgress * laneSmile(lane);
        if (phase == FRunPhase.RUNNING && wobbleAmount > 0) {
            y += Math.sin(frame * 0.09 + lane * 1.7 + rf * 9.0)
                    * wobbleAmount * voltageFactor() * rf;
        }
        return y;
    }

    private double sigmaFor(FGelBand b, double rf) {
        double travel = rf * runProgress;
        double base = bandThickness * (0.42 + 0.58 * b.getIntensity());
        return Math.max(1.5, base * 0.5 * (1.0 + diffusion * Math.sqrt(travel)));
    }

    private double bandAppear() {
        if (phase == FRunPhase.IDLE || phase == FRunPhase.LOADING) return 0;
        return clamp(runProgress / 0.06, 0, 1);
    }

    /** Beladungsgrad einer Spur 0..1 &mdash; die Taschen werden nacheinander befüllt. */
    private double laneLoad(int lane) {
        if (phase == FRunPhase.IDLE) return 0;
        if (phase != FRunPhase.LOADING) return 1;
        int n = Math.max(1, laneCount());
        double start = (lane / (double) n) * 0.55;
        return clamp((loadProgress - start) / 0.45, 0, 1);
    }

    private FGelBand bandAt(int lane, int index) {
        if (model == null || lane < 0 || index < 0) return null;
        if (lane >= model.getLaneCount()) return null;
        if (index >= model.getBandCount(lane)) return null;
        return model.getBand(lane, index);
    }

    private void updateHover(int mx, int my) {
        if (!interactive || model == null) return;
        layoutGeometry();
        int foundLane = -1, foundIndex = -1;
        if (geometryValid() && bandAppear() > 0.2) {
            double bw = laneW * 0.88;
            for (int l = 0; l < model.getLaneCount() && foundLane < 0; l++) {
                double bx = laneX(l) + (laneW - bw) / 2.0;
                if (mx < bx - 2 || mx > bx + bw + 2) continue;
                for (int i = 0; i < model.getBandCount(l); i++) {
                    FGelBand b = model.getBand(l, i);
                    if (b == null) continue;
                    double rf = getRf(b);
                    double y = bandCenterY(l, rf);
                    double s = Math.max(4.0, sigmaFor(b, rf) * 1.4);
                    if (my >= y - s && my <= y + s) {
                        foundLane = l;
                        foundIndex = i;
                        break;
                    }
                }
            }
        }
        if (foundLane != hoverLane || foundIndex != hoverIndex) {
            hoverLane = foundLane;
            hoverIndex = foundIndex;
            setCursor(foundLane >= 0
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            ensureRunning();
            repaint();
        }
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        layoutGeometry();
        if (!geometryValid()) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Shape gel = new RoundRectangle2D.Double(gx, gy, gw, gh, gelArc, gelArc);

            paintGelShadow(g2, gel);
            paintGelBody(g2, gel);

            Shape oldClip = g2.getClip();
            g2.clip(gel);
            paintLanes(g2);
            if (shimmerVisible) paintShimmer(g2);
            if (wellsVisible) paintWells(g2);
            if (glowEnabled) paintGlow(g2);
            paintBands(g2);
            if (frontVisible) paintFront(g2);
            paintDroplets(g2);
            paintSelection(g2);
            g2.setClip(oldClip);

            paintGlass(g2, gel);
            if (ladderVisible) paintLadder(g2);
            if (laneLabelsVisible) paintLaneLabels(g2);
            paintElectrodes(g2);
            if (bubblesVisible) paintBubbles(g2);
            if (statusVisible) paintStatus(g2);
            paintPopup(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintGelShadow(Graphics2D g2, Shape gel) {
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), Math.max(8, shadowColor.getAlpha() / (i + 2))));
            g2.fill(new RoundRectangle2D.Double(gx + i * 0.6, gy + i, gw, gh, gelArc, gelArc));
        }
    }

    private void paintGelBody(Graphics2D g2, Shape gel) {
        Color base = FColors.blend(gelColor, stain.getGelTint(), (float) (uvAnim * 0.85));
        g2.setPaint(new GradientPaint(0, gy, FColors.lighten(base, 0.06f),
                                      0, gy + gh, FColors.darken(base, 0.20f)));
        g2.fill(gel);

        // Glaskörper der Platte: sehr blasse blaue Füllung
        g2.setColor(new Color(180, 220, 255, 22));
        g2.fill(gel);
    }

    private void paintLanes(Graphics2D g2) {
        int n = laneCount();
        double bw = laneW;
        for (int l = 0; l < n; l++) {
            double x = laneX(l);
            RoundRectangle2D lane = new RoundRectangle2D.Double(
                    x, wellTop, bw, (gy + gh - 6) - wellTop, 6, 6);
            g2.setColor(laneColor);
            g2.fill(lane);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(l == hoverLane
                    ? FColors.withAlpha(laneRimColor, 0.55f)
                    : laneRimColor);
            g2.draw(lane);
        }
    }

    private void paintShimmer(Graphics2D g2) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f));
        for (int k = 0; k < 3; k++) {
            double phi = frame * 0.011 + k * 2.1;
            double baseY = gy + gh * (0.25 + 0.25 * k) + Math.sin(phi) * 9;
            Path2D.Double p = new Path2D.Double();
            for (int i = 0; i <= 20; i++) {
                double u = i / 20.0;
                double x = gx + u * gw;
                double y = baseY + Math.sin(u * Math.PI * 2.4 + phi * 1.7) * 4.5;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            int a = (int) (bufferColor.getAlpha() * (0.55 + 0.45 * Math.sin(phi * 1.3)));
            g2.setColor(FColors.withAlpha(bufferColor, Math.max(0, Math.min(255, a))));
            g2.draw(p);
        }
        g2.setStroke(os);
    }

    private void paintWells(Graphics2D g2) {
        int n = laneCount();
        double inset = Math.min(3.0, laneW * 0.10);
        for (int l = 0; l < n; l++) {
            double x = laneX(l) + inset;
            double w = laneW - 2 * inset;
            RoundRectangle2D well = new RoundRectangle2D.Double(
                    x, wellTop, w, wellHeight, 3, 3);
            g2.setColor(wellColor);
            g2.fill(well);

            // Probe in der Tasche: füllt sich beim Beladen, läuft dann aus
            double fill = laneLoad(l);
            if (phase == FRunPhase.RUNNING || phase == FRunPhase.STAINING
                    || phase == FRunPhase.DONE) {
                fill = Math.max(0, 1 - clamp(runProgress / 0.15, 0, 1));
            }
            if (fill > 0.01) {
                Color c = stain.bandColorAt(0.0);
                double fh = (wellHeight - 2) * fill;
                g2.setColor(FColors.withAlpha(c, (float) (0.75 * fill)));
                g2.fill(new RoundRectangle2D.Double(x + 1, wellTop + wellHeight - 1 - fh,
                        w - 2, fh, 2, 2));
            }

            g2.setStroke(new BasicStroke(1.1f));
            g2.setColor(wellRimColor);
            g2.draw(well);
        }
    }

    private void paintGlow(Graphics2D g2) {
        if (model == null || stain.getGlowFactor() < 0.02) return;
        double appear = bandAppear();
        if (appear < 0.02) return;

        glow.resize(getWidth(), getHeight());
        glow.clear();

        Color gc = stain.getGlowColor();
        double bw = laneW * 0.88;
        double uvBoost = 1.0 + 1.25 * uvAnim;
        double develop = 0.40 + 0.60 * stainProgress;
        double uvVis = stain.isUvOnly() ? (0.15 + 0.85 * uvAnim) : 1.0;

        for (int l = 0; l < model.getLaneCount(); l++) {
            double bx = laneX(l) + (laneW - bw) / 2.0;
            for (int i = 0; i < model.getBandCount(l); i++) {
                FGelBand b = model.getBand(l, i);
                if (b == null) continue;
                double rf = getRf(b);
                double y = bandCenterY(l, rf);
                double s = sigmaFor(b, rf);
                double intensity = glowIntensity * b.getIntensity() * appear
                        * develop * uvVis * uvBoost * stain.getGlowFactor();
                if (l == hoverLane && i == hoverIndex) intensity *= 1.5;
                if (intensity < 0.01) continue;

                Color c = b.getColor() != null ? b.getColor() : gc;
                int steps = Math.max(3, (int) (bw / 7.0));
                double r = s * glowSpread + 2.5;
                for (int k = 0; k < steps; k++) {
                    double cx = bx + bw * (k + 0.5) / steps;
                    glow.addDisc(cx, y, r, c.getRed(), c.getGreen(), c.getBlue(),
                            Math.min(1.0, intensity));
                }
            }
        }
        glow.drawTo(g2);
    }

    private void paintBands(Graphics2D g2) {
        if (model == null) return;
        double appear = bandAppear();
        if (appear < 0.01) return;

        double bw = laneW * 0.88;
        double develop = 0.42 + 0.58 * stainProgress;
        double uvVis = stain.isUvOnly() ? (0.18 + 0.82 * uvAnim) : 1.0;
        Font labelFont = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(9.5f);

        for (int l = 0; l < model.getLaneCount(); l++) {
            double bx = laneX(l) + (laneW - bw) / 2.0;
            for (int i = 0; i < model.getBandCount(l); i++) {
                FGelBand b = model.getBand(l, i);
                if (b == null) continue;

                double rf = getRf(b);
                double y = bandCenterY(l, rf);
                double s = sigmaFor(b, rf);
                double h = Math.max(2.0, s * 2.6);
                double top = y - h / 2.0;

                boolean hot = (l == hoverLane && i == hoverIndex);
                double alpha = clamp(b.getIntensity() * develop * uvVis * appear
                        * (hot ? 1.30 : 1.0), 0, 1);
                if (alpha < 0.01) continue;

                Color c = b.getColor() != null ? b.getColor() : stain.bandColorAt(rf);

                // Gauß-Profil quer zur Laufrichtung, als 5-Stopp-Verlauf genähert
                float[] fr = { 0f, 0.24f, 0.5f, 0.76f, 1f };
                Color[] cs = {
                        FColors.withAlpha(c, 0f),
                        FColors.withAlpha(c, (float) (alpha * 0.34)),
                        FColors.withAlpha(c, (float) alpha),
                        FColors.withAlpha(c, (float) (alpha * 0.34)),
                        FColors.withAlpha(c, 0f)
                };
                g2.setPaint(new LinearGradientPaint(
                        new Point2D.Double(bx, top),
                        new Point2D.Double(bx, top + h), fr, cs));
                g2.fill(new RoundRectangle2D.Double(bx, top, bw, h, 3, 3));

                // scharfer Kern
                double ch = Math.max(1.2, s * 0.55);
                g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.35f),
                        (float) (alpha * 0.55)));
                g2.fill(new RoundRectangle2D.Double(bx + 0.5, y - ch / 2,
                        bw - 1, ch, 2, 2));

                if (hot) {
                    g2.setStroke(new BasicStroke(1f));
                    g2.setColor(FColors.withAlpha(Color.WHITE, 0.35f));
                    g2.draw(new RoundRectangle2D.Double(bx, top, bw, h, 3, 3));
                }

                if (bandLabelsVisible && h >= 6 && b.getLabel().length() > 0) {
                    g2.setFont(labelFont);
                    FontMetrics fm = g2.getFontMetrics();
                    String t = b.getLabel();
                    int tw = fm.stringWidth(t);
                    if (tw < bw - 6) {
                        g2.setColor(FColors.withAlpha(Color.BLACK, 0.55f));
                        g2.drawString(t, (float) (bx + (bw - tw) / 2 + 0.7),
                                (float) (y + fm.getAscent() * 0.36 + 0.7));
                        g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.85 * alpha)));
                        g2.drawString(t, (float) (bx + (bw - tw) / 2),
                                (float) (y + fm.getAscent() * 0.36));
                    }
                }
            }
        }
    }

    private void paintFront(Graphics2D g2) {
        if (runProgress <= 0.001) return;
        double len = runLength();
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i <= 32; i++) {
            double u = i / 32.0;
            double x = gx + u * gw;
            double uu = clamp((x - (gx + gelInset)) / Math.max(1.0, gw - 2.0 * gelInset), 0, 1);
            double y = runTop + len * runProgress * smileAt(uu);
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        Stroke os = g2.getStroke();
        double a = phase == FRunPhase.DONE ? 0.35 : 0.75;
        for (int i = 3; i >= 1; i--) {
            g2.setStroke(new BasicStroke(i * 2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(frontColor, (float) (a * 0.10 / i)));
            g2.draw(p);
        }
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(frontColor, (float) (a * 0.85)));
        g2.draw(p);
        g2.setStroke(os);
    }

    private void paintDroplets(Graphics2D g2) {
        if (phase != FRunPhase.LOADING) return;
        int n = laneCount();
        Color c = stain.bandColorAt(0.0);
        for (int l = 0; l < n; l++) {
            double t = laneLoad(l);
            if (t <= 0.001 || t >= 1) continue;
            double e = t * t * (3 - 2 * t);                     // smoothstep
            double y = (gy - 22) + e * ((wellTop + wellHeight * 0.4) - (gy - 22));
            double cx = laneCenterX(l);
            double r = 3.2 - 1.0 * e;

            // Tropfenform: Kreis mit Spitze nach oben
            Path2D.Double drop = new Path2D.Double();
            drop.moveTo(cx, y - r * 2.1);
            drop.curveTo(cx + r * 0.95, y - r * 0.6, cx + r, y, cx, y + r);
            drop.curveTo(cx - r, y, cx - r * 0.95, y - r * 0.6, cx, y - r * 2.1);
            drop.closePath();

            g2.setColor(FColors.withAlpha(c, 0.85f));
            g2.fill(drop);
            g2.setColor(FColors.withAlpha(Color.WHITE, 0.55f));
            g2.fill(new Ellipse2D.Double(cx - r * 0.45, y - r * 0.55, r * 0.5, r * 0.5));
        }
    }

    private void paintSelection(Graphics2D g2) {
        FGelBand b = getSelectedBand();
        if (b == null || bandAppear() < 0.2) return;
        double bw = laneW * 0.88;
        double bx = laneX(selLane) + (laneW - bw) / 2.0;
        double rf = getRf(b);
        double y = bandCenterY(selLane, rf);
        double h = Math.max(6.0, sigmaFor(b, rf) * 2.8);

        double pulse = 0.55 + 0.45 * Math.sin(frame * 0.11);
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(FColors.withAlpha(selectionColor, (float) (0.45 + 0.35 * pulse)));
        g2.draw(new RoundRectangle2D.Double(bx - 2.5, y - h / 2 - 2.5,
                bw + 5, h + 5, 5, 5));

        // Eckwinkel links und rechts
        double k = 4.5;
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(selectionColor);
        double x0 = bx - 2.5, x1 = bx + bw + 2.5;
        double y0 = y - h / 2 - 2.5, y1 = y + h / 2 + 2.5;
        g2.draw(new Line2D.Double(x0, y0, x0 + k, y0));
        g2.draw(new Line2D.Double(x0, y0, x0, y0 + k));
        g2.draw(new Line2D.Double(x1, y0, x1 - k, y0));
        g2.draw(new Line2D.Double(x1, y0, x1, y0 + k));
        g2.draw(new Line2D.Double(x0, y1, x0 + k, y1));
        g2.draw(new Line2D.Double(x0, y1, x0, y1 - k));
        g2.draw(new Line2D.Double(x1, y1, x1 - k, y1));
        g2.draw(new Line2D.Double(x1, y1, x1, y1 - k));
    }

    private void paintGlass(Graphics2D g2, Shape gel) {
        Shape oc = g2.getClip();
        g2.clip(gel);

        // Glanzstreifen links
        double sw = gw * 0.22;
        g2.setPaint(new GradientPaint((float) gx, 0, FColors.withAlpha(glassHighlight, 0.16f),
                (float) (gx + sw), 0, FColors.withAlpha(glassHighlight, 0f)));
        g2.fill(new RoundRectangle2D.Double(gx, gy, sw, gh, gelArc, gelArc));

        // Abdunklung rechts
        g2.setPaint(new GradientPaint((float) (gx + gw - sw), 0, new Color(0, 0, 0, 0),
                (float) (gx + gw), 0, new Color(0, 0, 0, 70)));
        g2.fill(new RoundRectangle2D.Double(gx + gw - sw, gy, sw, gh, gelArc, gelArc));

        // zwei schräge Reflexe über die Platte
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(6f, gw * 0.035f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(glassHighlight, 0.055f));
        g2.draw(new Line2D.Double(gx + gw * 0.10, gy + gh, gx + gw * 0.46, gy));
        g2.setColor(FColors.withAlpha(glassHighlight, 0.035f));
        g2.draw(new Line2D.Double(gx + gw * 0.52, gy + gh, gx + gw * 0.78, gy));
        g2.setStroke(os);

        g2.setClip(oc);

        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.blend(gelRimColor, stain.getGlowColor(), (float) (uvAnim * 0.55f)));
        g2.draw(gel);
    }

    private void paintLadder(Graphics2D g2) {
        if (model == null) return;
        double[] ticks = ladderValues();
        if (ticks.length == 0) return;

        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        double len = runLength();

        Stroke os = g2.getStroke();
        for (int i = 0; i < ticks.length; i++) {
            double rf = migrationMode.rf(ticks[i], model.getMinimum(), model.getMaximum());
            double y = runTop + rf * len * runProgress;
            if (y < gy - 2 || y > gy + gh + 2) continue;

            // gestrichelte Hilfslinie quer über das Gel
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{2f, 5f}, 0f));
            g2.setColor(FColors.withAlpha(ladderColor, 0.16f));
            g2.draw(new Line2D.Double(gx, y, gx + gw, y));

            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(ladderColor);
            g2.draw(new Line2D.Double(gx - 8, y, gx - 2, y));

            String t = formatValue(ticks[i]);
            int tw = fm.stringWidth(t);
            g2.setColor(ladderLabelColor);
            g2.drawString(t, (float) (gx - 12 - tw), (float) (y + fm.getAscent() * 0.36));
        }
        g2.setStroke(os);

        String unit = model.getUnit();
        if (unit != null && unit.length() > 0) {
            g2.setColor(FColors.withAlpha(ladderLabelColor, 0.75f));
            int tw = fm.stringWidth(unit);
            g2.drawString(unit, (float) (gx - 12 - tw), (float) (gy - 4));
        }
    }

    private double[] ladderValues() {
        double min = model.getMinimum(), max = model.getMaximum();
        List<Double> out = new ArrayList<Double>();
        if (migrationMode == FMigrationMode.LOGARITHMIC && min > 0 && max > 0) {
            double[] mant = { 1, 2, 5 };
            double dec = Math.pow(10, Math.floor(Math.log10(min)));
            for (int k = 0; k < 8 && dec <= max; k++, dec *= 10) {
                for (int m = 0; m < mant.length; m++) {
                    double v = dec * mant[m];
                    if (v >= min && v <= max) out.add(Double.valueOf(v));
                }
            }
        } else if (migrationMode == FMigrationMode.DIRECT) {
            for (int i = 0; i <= 4; i++) out.add(Double.valueOf(i / 4.0));
        } else {
            for (int i = 0; i <= 5; i++) out.add(Double.valueOf(min + (max - min) * i / 5.0));
        }
        // ausdünnen, wenn zu eng
        while (out.size() > 9) {
            List<Double> thin = new ArrayList<Double>();
            for (int i = 0; i < out.size(); i += 2) thin.add(out.get(i));
            out = thin;
        }
        double[] arr = new double[out.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = out.get(i).doubleValue();
        return arr;
    }

    private String formatValue(double v) {
        double a = Math.abs(v);
        if (a >= 10) return String.valueOf(Math.round(v));
        if (a >= 1)  return String.format("%.1f", Double.valueOf(v));
        return String.format("%.2f", Double.valueOf(v));
    }

    private void paintLaneLabels(Graphics2D g2) {
        if (model == null) return;
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int n = model.getLaneCount();
        for (int l = 0; l < n; l++) {
            String t = model.getLaneName(l);
            if (t == null || t.length() == 0) continue;
            String shown = clipText(t, fm, (int) (laneW + laneGap - 2));
            int tw = fm.stringWidth(shown);
            double cx = laneCenterX(l);
            boolean hot = (l == hoverLane) || (l == selLane);
            g2.setColor(hot ? FColors.lighten(laneLabelColor, 0.3f)
                            : FColors.withAlpha(laneLabelColor, 0.80f));
            g2.drawString(shown, (float) (cx - tw / 2.0),
                    (float) (labelBaselineY + fm.getAscent()));
        }
    }

    private String clipText(String t, FontMetrics fm, int maxW) {
        if (maxW <= 8 || fm.stringWidth(t) <= maxW) return t;
        String e = "…";
        int i = t.length();
        while (i > 1 && fm.stringWidth(t.substring(0, i) + e) > maxW) i--;
        return t.substring(0, Math.max(1, i)) + e;
    }

    private void paintElectrodes(Graphics2D g2) {
        double v = clamp(voltage / (double) Math.max(1, maxVoltage), 0, 1);
        boolean live = phase == FRunPhase.RUNNING;
        double flicker = live ? (0.62 + 0.38 * Math.abs(Math.sin(frame * 0.13))) : 0.34;
        double a = (0.35 + 0.65 * v) * flicker;

        paintElectrode(g2, cathodeY, cathodeColor, a, true, live);
        paintElectrode(g2, anodeY, anodeColor, a, false, live);
    }

    private void paintElectrode(Graphics2D g2, int y, Color c, double a,
                                boolean minus, boolean live) {
        Stroke os = g2.getStroke();
        // weicher Schein
        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(c, (float) (a * 0.14)));
        g2.draw(new Line2D.Double(gx, y, gx + gw, y));

        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(c, (float) (0.55 + 0.45 * a)));
        g2.draw(new Line2D.Double(gx, y, gx + gw, y));

        // laufender Funke
        if (live) {
            double p = ((frame * 0.010 * voltageFactor()) % 1.0);
            double sx = gx + p * gw;
            for (int i = 3; i >= 1; i--) {
                g2.setColor(FColors.withAlpha(c, (float) (0.30 / i)));
                double r = i * 3.0;
                g2.fill(new Ellipse2D.Double(sx - r, y - r, r * 2, r * 2));
            }
            g2.setColor(FColors.withAlpha(Color.WHITE, 0.85f));
            g2.fill(new Ellipse2D.Double(sx - 1.6, y - 1.6, 3.2, 3.2));
        }

        // Pol-Symbol
        double px = gx - 12, s = 3.2;
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(c, 0.9f));
        g2.draw(new Line2D.Double(px - s, y, px + s, y));
        if (!minus) g2.draw(new Line2D.Double(px, y - s, px, y + s));
        g2.setStroke(os);
    }

    private void paintBubbles(Graphics2D g2) {
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble b = bubbles.get(i);
            float a = Math.max(0f, Math.min(1f, b.life));
            g2.setColor(new Color(255, 255, 255, (int) (150 * a)));
            g2.fill(new Ellipse2D.Double(b.x - b.r, b.y - b.r, b.r * 2, b.r * 2));
            g2.setStroke(new BasicStroke(0.8f));
            g2.setColor(new Color(200, 240, 255, (int) (110 * a)));
            g2.draw(new Ellipse2D.Double(b.x - b.r, b.y - b.r, b.r * 2, b.r * 2));
        }
    }

    private void paintStatus(Graphics2D g2) {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int y = getHeight() - padding - (statusHeight - fm.getAscent()) / 2;

        StringBuilder sb = new StringBuilder();
        sb.append(phase.getDisplayName());
        if (phase == FRunPhase.RUNNING) {
            sb.append(' ').append((int) Math.round(runProgress * 100)).append(" %");
        } else if (phase == FRunPhase.STAINING) {
            sb.append(' ').append((int) Math.round(stainProgress * 100)).append(" %");
        }
        sb.append("  ·  ").append(voltage).append(" V");
        sb.append("  ·  ").append(stain.getDisplayName());
        if (uvLight) sb.append("  ·  UV");

        g2.setColor(FColors.withAlpha(statusColor, 0.85f));
        g2.drawString(sb.toString(), padding, y);

        // Fortschrittsfaden rechts
        int barW = Math.min(120, gw / 3);
        if (barW > 30) {
            int bx = getWidth() - padding - barW;
            int by = y - fm.getAscent() / 2;
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(statusColor, 0.22f));
            g2.draw(new Line2D.Double(bx, by, bx + barW, by));
            double p = phase == FRunPhase.LOADING ? loadProgress * 0.25
                    : phase == FRunPhase.IDLE ? 0
                    : 0.25 + 0.60 * runProgress + 0.15 * stainProgress;
            g2.setColor(FColors.blend(stain.getBandTop(), stain.getBandBottom(), (float) p));
            g2.draw(new Line2D.Double(bx, by, bx + barW * clamp(p, 0, 1), by));
        }
    }

    private void paintPopup(Graphics2D g2) {
        if (popupAnim < 0.02) return;
        FGelBand b = bandAt(hoverLane, hoverIndex);
        if (b == null) return;

        double rf = getRf(b);
        double bw = laneW * 0.88;
        double bx = laneX(hoverLane) + (laneW - bw) / 2.0;
        double y = bandCenterY(hoverLane, rf);

        String unit = model.getUnit() == null ? "" : model.getUnit();
        String title = b.getLabel() == null || b.getLabel().length() == 0
                ? formatValue(b.getValue()) + (unit.isEmpty() ? "" : " " + unit)
                : b.getLabel();

        String[] lines = new String[4];
        lines[0] = formatValue(b.getValue()) + (unit.isEmpty() ? "" : " " + unit);
        lines[1] = "Rf " + String.format("%.2f", Double.valueOf(rf))
                + "  ·  Lauf " + Math.round(rf * runProgress * 100) + " %";
        lines[2] = model.getLaneName(hoverLane)
                + "  ·  Intensität " + Math.round(b.getIntensity() * 100) + " %";
        lines[3] = b.getAnnotation();

        Color accent = b.getColor() != null ? b.getColor() : stain.bandColorAt(rf);
        Font tf = FTheme.getInstance().getFont(FFontRole.LABEL);
        Font lf = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10.5f);

        popup.paint(g2, bx + bw, y, getWidth(), getHeight(),
                title, lines, accent, (float) popupAnim, tf, lf);
    }

    // ============================================================ Properties

    public Color getGelColor() { return gelColor; }
    public void setGelColor(Color c) { this.gelColor = c; repaint(); }

    public Color getGelRimColor() { return gelRimColor; }
    public void setGelRimColor(Color c) { this.gelRimColor = c; repaint(); }

    public Color getLaneColor() { return laneColor; }
    public void setLaneColor(Color c) { this.laneColor = c; repaint(); }

    public Color getLaneRimColor() { return laneRimColor; }
    public void setLaneRimColor(Color c) { this.laneRimColor = c; repaint(); }

    public Color getWellColor() { return wellColor; }
    public void setWellColor(Color c) { this.wellColor = c; repaint(); }

    public Color getWellRimColor() { return wellRimColor; }
    public void setWellRimColor(Color c) { this.wellRimColor = c; repaint(); }

    public Color getFrontColor() { return frontColor; }
    public void setFrontColor(Color c) { this.frontColor = c; repaint(); }

    public Color getCathodeColor() { return cathodeColor; }
    public void setCathodeColor(Color c) { this.cathodeColor = c; repaint(); }

    public Color getAnodeColor() { return anodeColor; }
    public void setAnodeColor(Color c) { this.anodeColor = c; repaint(); }

    public Color getLadderColor() { return ladderColor; }
    public void setLadderColor(Color c) { this.ladderColor = c; repaint(); }

    public Color getLadderLabelColor() { return ladderLabelColor; }
    public void setLadderLabelColor(Color c) { this.ladderLabelColor = c; repaint(); }

    public Color getLaneLabelColor() { return laneLabelColor; }
    public void setLaneLabelColor(Color c) { this.laneLabelColor = c; repaint(); }

    public Color getStatusColor() { return statusColor; }
    public void setStatusColor(Color c) { this.statusColor = c; repaint(); }

    public Color getSelectionColor() { return selectionColor; }
    public void setSelectionColor(Color c) { this.selectionColor = c; repaint(); }

    public Color getBufferColor() { return bufferColor; }
    public void setBufferColor(Color c) { this.bufferColor = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public int getPadding() { return padding; }
    public void setPadding(int v) { this.padding = Math.max(0, v); revalidate(); repaint(); }

    public int getLadderWidth() { return ladderWidth; }
    public void setLadderWidth(int v) { this.ladderWidth = Math.max(0, v); repaint(); }

    public int getLaneLabelHeight() { return laneLabelHeight; }
    public void setLaneLabelHeight(int v) { this.laneLabelHeight = Math.max(0, v); repaint(); }

    public int getElectrodeGap() { return electrodeGap; }
    public void setElectrodeGap(int v) { this.electrodeGap = Math.max(6, v); repaint(); }

    public int getWellHeight() { return wellHeight; }
    public void setWellHeight(int v) { this.wellHeight = Math.max(3, v); repaint(); }

    public int getLaneGap() { return laneGap; }
    public void setLaneGap(int v) { this.laneGap = Math.max(0, v); repaint(); }

    public int getGelArc() { return gelArc; }
    public void setGelArc(int v) { this.gelArc = Math.max(0, v); repaint(); }

    public double getBandThickness() { return bandThickness; }
    public void setBandThickness(double v) { this.bandThickness = Math.max(1, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.2f, v); repaint(); }

    /** Laufgeschwindigkeit als Fortschritt pro Frame bei 120&nbsp;V. */
    public double getRunSpeed() { return runSpeed; }
    public void setRunSpeed(double v) { this.runSpeed = clamp(v, 0.0004, 0.2); }

    public double getLoadSpeed() { return loadSpeed; }
    public void setLoadSpeed(double v) { this.loadSpeed = clamp(v, 0.002, 0.5); }

    public double getStainSpeed() { return stainSpeed; }
    public void setStainSpeed(double v) { this.stainSpeed = clamp(v, 0.002, 0.5); }

    /** Diffusionsbreite: wie stark Banden mit der Laufweite verschmieren. */
    public double getDiffusion() { return diffusion; }
    public void setDiffusion(double v) { this.diffusion = clamp(v, 0, 4); repaint(); }

    /** Smile-Effekt: Rückstand der Randspuren gegenüber der Mitte. */
    public double getSmile() { return smile; }
    public void setSmile(double v) { this.smile = clamp(v, 0, 0.35); repaint(); }

    public double getWobbleAmount() { return wobbleAmount; }
    public void setWobbleAmount(double v) { this.wobbleAmount = clamp(v, 0, 6); }

    public double getGlowSpread() { return glowSpread; }
    public void setGlowSpread(double v) { this.glowSpread = clamp(v, 0.5, 12); repaint(); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) { this.glowIntensity = clamp(v, 0, 1); repaint(); }

    public int getLoopPause() { return loopPause; }
    public void setLoopPause(int v) { this.loopPause = Math.max(0, v); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; ensureRunning(); repaint(); }

    public boolean isGlowEnabled() { return glowEnabled; }
    public void setGlowEnabled(boolean b) { this.glowEnabled = b; repaint(); }

    public boolean isLadderVisible() { return ladderVisible; }
    public void setLadderVisible(boolean b) { this.ladderVisible = b; repaint(); }

    public boolean isLaneLabelsVisible() { return laneLabelsVisible; }
    public void setLaneLabelsVisible(boolean b) { this.laneLabelsVisible = b; repaint(); }

    public boolean isWellsVisible() { return wellsVisible; }
    public void setWellsVisible(boolean b) { this.wellsVisible = b; repaint(); }

    public boolean isFrontVisible() { return frontVisible; }
    public void setFrontVisible(boolean b) { this.frontVisible = b; repaint(); }

    public boolean isBubblesVisible() { return bubblesVisible; }
    public void setBubblesVisible(boolean b) { this.bubblesVisible = b; repaint(); }

    public boolean isShimmerVisible() { return shimmerVisible; }
    public void setShimmerVisible(boolean b) { this.shimmerVisible = b; repaint(); }

    public boolean isStatusVisible() { return statusVisible; }
    public void setStatusVisible(boolean b) { this.statusVisible = b; repaint(); }

    public boolean isBandLabelsVisible() { return bandLabelsVisible; }
    public void setBandLabelsVisible(boolean b) { this.bandLabelsVisible = b; repaint(); }

    public boolean isInteractive() { return interactive; }
    public void setInteractive(boolean b) {
        this.interactive = b;
        if (!b) { hoverLane = hoverIndex = -1; setCursor(Cursor.getDefaultCursor()); }
        repaint();
    }

    /** Startet den Lauf automatisch, sobald die Komponente sichtbar wird. */
    public boolean isAutoRun() { return autoRun; }
    public void setAutoRun(boolean b) { this.autoRun = b; }

    /** Wiederholt den Lauf endlos &mdash; hübsch als lebende Dekoration. */
    public boolean isLoop() { return loop; }
    public void setLoop(boolean b) { this.loop = b; ensureRunning(); }

    /** UV-Lampe: Fluoreszenzfarbstoffe leuchten auf, das Gel wird dunkler. */
    public boolean isUvLight() { return uvLight; }
    public void setUvLight(boolean b) { this.uvLight = b; ensureRunning(); repaint(); }

    /** Laufspannung in Volt &mdash; treibt Tempo, Flimmern und Blasenbildung. */
    public int getVoltage() { return voltage; }
    public void setVoltage(int v) {
        this.voltage = Math.max(0, Math.min(maxVoltage, v));
        repaint();
    }

    public int getMaxVoltage() { return maxVoltage; }
    public void setMaxVoltage(int v) {
        this.maxVoltage = Math.max(1, v);
        if (voltage > maxVoltage) voltage = maxVoltage;
        repaint();
    }

    public FGelStain getStain() { return stain; }
    public void setStain(FGelStain s) {
        this.stain = s == null ? FGelStain.F_STYLE : s;
        repaint();
    }

    public FMigrationMode getMigrationMode() { return migrationMode; }
    public void setMigrationMode(FMigrationMode m) {
        this.migrationMode = m == null ? FMigrationMode.LOGARITHMIC : m;
        repaint();
    }

    /** Zugriff auf das Popup-Preset (Farben, Abstände). */
    public FBandPopup getPopup() { return popup; }

    // ============================================================ Listener

    public void addChromatographListener(FChromatographListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeChromatographListener(FChromatographListener l) {
        listeners.remove(l);
    }

    private void fireRunStarted() {
        for (FChromatographListener l : listeners) l.runStarted(this);
    }

    private void firePhaseChanged(FRunPhase from, FRunPhase to) {
        for (FChromatographListener l : listeners) l.phaseChanged(this, from, to);
    }

    private void fireRunFinished() {
        for (FChromatographListener l : listeners) l.runFinished(this);
    }

    private void fireBandSelected(int lane, int index, FGelBand band) {
        for (FChromatographListener l : listeners) l.bandSelected(this, lane, index, band);
    }

    // ============================================================== Helfer

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static double clamp(double v) { return clamp(v, 0, 1); }
}
