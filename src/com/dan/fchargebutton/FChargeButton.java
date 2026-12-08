package com.dan.fchargebutton;

import com.dan.fstyle.FGlowBuffer;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;

/**
 * FChargeButton &mdash; eine Schaltfläche mit <b>Gedächtnis für Energie</b>.
 *
 * <p>Kein Auslöser mit Sicherheitsabfrage, sondern ein Kondensator im
 * Glasgehäuse: Gedrückthalten lädt auf, Loslassen <i>behält</i> den Pegel, ein
 * zweiter Druck lädt weiter. Der Button ist damit zugleich Bedienelement und
 * Anzeigeinstrument.</p>
 *
 * <h3>Was man sieht</h3>
 * <ul>
 *   <li><b>Füllpegel</b> mit Meniskus &mdash; die gespeicherte Energie steht
 *       sichtbar im Gehäuse, mit Wellenbewegung an der Oberfläche und
 *       aufsteigenden Bläschen.</li>
 *   <li><b>Elektroden</b> links und rechts, zwischen denen mit steigendem Pegel
 *       immer häufiger <b>Lichtbögen</b> überschlagen
 *       ({@link FArcGenerator}).</li>
 *   <li><b>Raststufen</b>: bei {@code stages > 1} rastet der Ladevorgang an
 *       Zwischenmarken sichtbar ein und meldet
 *       {@link FChargeListener#stageReached}.</li>
 *   <li><b>Zündung</b> bei 100&nbsp;%: Entladeblitz, Gehäuseblitz, der Pegel
 *       fällt sichtbar auf null &mdash; erst dann das {@code ActionEvent}.</li>
 * </ul>
 *
 * <h3>Anzeigemodus</h3>
 * <p>Mit {@code setChargeInteractive(false)} lädt der Nutzer nicht mehr selbst;
 * der Pegel kommt dann ausschließlich aus dem {@link FChargeModel}. So wird aus
 * derselben Komponente eine Akku-, Kontingent- oder Pufferanzeige, die sich in
 * dieselbe Oberfläche einfügt wie die Schaltflächen daneben.</p>
 *
 * <p>Erbt von {@link JButton} und behält {@code Action}-Anbindung,
 * {@code ButtonModel}, Tastaturbedienung und Barrierefreiheit. Im interaktiven
 * Modus feuert ein bloßer Klick <b>kein</b> {@code ActionEvent} &mdash; nur die
 * Zündung.</p>
 *
 * @author com.dan
 */
public class FChargeButton extends JButton {

    // ============================================================== Farben

    public Color glassRim       = new Color(140, 200, 255, 175);
    public Color glassBody      = new Color(180, 220, 255, 34);
    public Color glassHighlight = new Color(255, 255, 255, 115);
    public Color shadowColor    = new Color(0, 0, 0, 85);
    public Color electrodeColor = new Color(0xB8, 0xC8, 0xD4);
    public Color tickColor      = new Color(150, 200, 230, 90);

    public Color normalTextColor = new Color(0xCF, 0xE9, 0xF2);
    public Color hoverTextColor  = new Color(0xEA, 0xFB, 0xFF);
    public Color pressTextColor  = new Color(0xFF, 0xFF, 0xFF);

    private Color fillColorLow  = null;   // null => aus der Variante
    private Color fillColorHigh = null;
    private Color arcColor      = null;

    // ============================================================== Geometrie

    private int arc = 16;
    private int padX = 22;
    private int padY = 10;
    /** Freiraum außerhalb des Gehäuses für Leuchten und Entladung. */
    private int glowMargin = 10;
    private float rimStrokeWidth = 1.7f;
    private int iconGap = 8;

    // ============================================================== Verhalten

    private FChargeButtonVariant variant = FChargeButtonVariant.PRIMARY;
    private FChargeModel model;
    private final PropertyChangeListener modelListener;

    private boolean animated     = true;
    private boolean hoverEnabled = true;
    private boolean shineVisible = true;
    private boolean arcsVisible  = true;
    private boolean bubblesVisible = true;
    private boolean ticksVisible = true;
    private boolean electrodesVisible = true;
    private boolean showLevelText = false;

    /** Nutzer darf selbst laden. {@code false} = reiner Anzeigemodus. */
    private boolean chargeInteractive = true;
    /** Bei 100&nbsp;% sofort zünden. {@code false} = scharf halten bis zum nächsten Druck. */
    private boolean autoIgniteOnFull = true;

    /** Ladedauer von 0 auf 100&nbsp;% in ms. */
    private int chargeDurationMs = 1400;
    /** Dauer der Entladung in ms. */
    private int dischargeDurationMs = 420;
    /** Selbstentladung in Pegel pro Sekunde (0 = aus). */
    private double leakRate = 0.0;
    /** Frames, die der Ladevorgang an einer Raststufe innehält. */
    private int detentFrames = 9;

    /** Lichtbögen pro Frame bei vollem Pegel (Wahrscheinlichkeit). */
    private double arcRate = 0.35;
    private int    arcDetail = 5;
    private double arcJitter = 9.0;
    private double glowIntensity = 0.90;

    private float restAlpha  = -1f;
    private float hoverAlpha = -1f;

    private double hoverEaseIn  = 0.18;
    private double hoverEaseOut = 0.13;
    private double pressEase    = 0.30;
    private double focusEase    = 0.20;

    // ============================================================== Icon

    private Icon fIcon = null;

    // ============================================================== Zustand

    private FChargeState state = FChargeState.EMPTY;

    private double hoverP = 0.0;
    private double pressP = 0.0;
    private double focusP = 0.0;

    private double detentPulse = 0.0;
    private int    detentCounter = 0;
    private double dischargeP = 0.0;
    private double flashP = 0.0;
    private double wavePhase = 0.0;
    private double armedFlicker = 0.0;

    private boolean prevPressed = false;
    private boolean igniting = false;
    /** Nach einer Zündung gesetzt; verhindert Nachzünden bei Dauerdruck. */
    private boolean chargeConsumed = false;

    private final List<Arc> arcs = new ArrayList<Arc>();
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final Random rnd = new Random(0xC4A69EL);
    private final FGlowBuffer glow = new FGlowBuffer();
    private final EventListenerList chargeListeners = new EventListenerList();

    private Timer timer;

    // Geometrie-Cache
    private final RoundRectangle2D.Double caseRect = new RoundRectangle2D.Double();
    private double elLeftX, elRightX, elTopY, elBottomY, elWidth;

    // ============================================================== Konstruktoren

    public FChargeButton() {
        this("FChargeButton");
    }

    public FChargeButton(String text) {
        this(text, null, 1);
    }

    public FChargeButton(String text, FChargeButtonVariant variant) {
        this(text, variant, 1);
    }

    public FChargeButton(String text, FChargeButtonVariant variant, int stages) {
        super(text);
        if (variant != null) this.variant = variant;

        modelListener = new PropertyChangeListener() {
            @Override public void propertyChange(PropertyChangeEvent e) {
                onModelChanged(e);
            }
        };
        installChargeModel(new DefaultFChargeModel(stages));
        init();
    }

    private void init() {
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setBorder(null);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setForeground(normalTextColor);
        setFont(new Font("Segoe UI", Font.BOLD, 13));

        timer = new Timer(16, e -> tick());
    }

    // ============================================================== Model

    /** Das Ladezustands-Model &mdash; primärer Datenvertrag der Komponente. */
    public FChargeModel getChargeModel() {
        return model;
    }

    /**
     * Setzt das Model. Die Komponente hängt sich als Listener ein und rendert
     * ausschließlich aus dem Model.
     */
    public void setChargeModel(FChargeModel m) {
        if (m == null) return;
        FChargeModel old = model;
        if (old != null) old.removePropertyChangeListener(modelListener);
        model = m;
        model.addPropertyChangeListener(modelListener);
        syncStateFromLevel();
        firePropertyChange("chargeModel", old, m);
        repaint();
    }

    /**
     * Interner Setter für den Konstruktor. Bewusst <i>nicht</i> {@code setModel}
     * genannt: das ist bei {@link JButton} bereits der {@code ButtonModel} und
     * würde beim Lesen wie beim Introspector Verwirrung stiften.
     */
    private void installChargeModel(DefaultFChargeModel m) {
        model = m;
        model.addPropertyChangeListener(modelListener);
    }

    private void onModelChanged(PropertyChangeEvent e) {
        String p = e.getPropertyName();
        if ("level".equals(p)) {
            fireLevelChanged(model.getLevel());
            repaint();
        } else if ("stage".equals(p)) {
            int now = ((Integer) e.getNewValue()).intValue();
            int before = ((Integer) e.getOldValue()).intValue();
            if (now > before) {
                fireStageReached(now, model.getStages());
                detentPulse = 1.0;
                if (now < model.getStages()) detentCounter = detentFrames;
            }
            repaint();
        }
    }

    // ============================================================== Lebenszyklus

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    // ============================================================== Animations-Loop

    /**
     * Ein Simulationsschritt. Paket-sichtbar, damit ein headless Smoke-Test die
     * Zustandsmaschine ohne laufenden Timer durchspielen kann.
     */
    void tick() {
        if (getWidth() > 0 && getHeight() > 0) {
            updateGeometry(getWidth(), getHeight());   // Elektrodenlage für die Bögen
        }
        ButtonModel bm = getModel();
        boolean enabled = isEnabled();
        boolean hov = enabled && hoverEnabled && (bm.isRollover() || bm.isArmed());
        boolean prs = enabled && bm.isPressed() && bm.isArmed();

        boolean busy = false;
        busy |= ease(HOVER, hov ? 1.0 : 0.0, hov ? hoverEaseIn : hoverEaseOut);
        busy |= ease(PRESS, prs ? 1.0 : 0.0, pressEase);
        busy |= ease(FOCUS, isFocusOwner() ? 1.0 : 0.0, focusEase);

        double level = model.getLevel();

        // ---- Entladung läuft ----
        if (state == FChargeState.DISCHARGING) {
            double step = 1000.0 / (16.0 * Math.max(60, dischargeDurationMs));
            double next = level - step;
            if (next <= 0.0) {
                model.setLevel(0.0);
                setState(FChargeState.EMPTY);
                fireDischarged();
            } else {
                model.setLevel(next);
            }
            busy = true;

        } else if (chargeInteractive && enabled) {
            if (!prs) {
                // Loslassen entriegelt: erst danach darf wieder geladen werden
                chargeConsumed = false;
                if (state == FChargeState.CHARGING) {
                    setState(level > 0 ? FChargeState.HOLDING : FChargeState.EMPTY);
                }
                busy |= leak();
            } else if (chargeConsumed) {
                // Nach einer Zündung bleibt der Button taub, bis losgelassen wird.
                // Ohne diese Sperre würde Dauerdruck endlos nachzünden.
                busy = true;
            } else if (state == FChargeState.ARMED) {
                if (!prevPressed) ignite();         // scharf: Antippen zündet
            } else {
                busy |= charge();
            }
        } else {
            busy |= leak();
            syncStateFromLevel();
        }
        prevPressed = prs;

        // ---- Effekte ----
        if (detentPulse > 0.0)  { detentPulse  = Math.max(0, detentPulse - 0.07);  busy = true; }
        if (dischargeP > 0.0)   { dischargeP   = Math.max(0, dischargeP - 0.045);  busy = true; }
        if (flashP > 0.0)       { flashP       = Math.max(0, flashP - 0.075);      busy = true; }

        level = model.getLevel();
        if (animated && enabled && level > 0.001) {
            wavePhase += 0.055 + 0.05 * level;
            armedFlicker += 0.35;
            busy = true;
        }

        if (animated && enabled) {
            busy |= updateArcs(level);
            busy |= updateBubbles(level);
        }

        double mix = Math.max(pressP, Math.max(hoverP, level));
        setForeground(blend(normalTextColor,
                pressP > 0.02 ? pressTextColor : hoverTextColor, (float) mix));

        repaint();
        if (!busy) timer.stop();
    }

    /** Ladevorgang eines Frames. */
    private boolean charge() {
        if (detentCounter > 0) {       // an einer Raststufe innehalten
            detentCounter--;
            setState(FChargeState.CHARGING);
            return true;
        }
        setState(FChargeState.CHARGING);

        double step = 16.0 / Math.max(60, chargeDurationMs);
        double next = model.getLevel() + step;

        if (next >= 1.0) {
            model.setLevel(1.0);
            if (autoIgniteOnFull) {
                ignite();
            } else {
                setState(FChargeState.ARMED);
            }
        } else {
            model.setLevel(next);
        }
        return true;
    }

    /** Selbstentladung eines Frames. */
    private boolean leak() {
        if (leakRate <= 0.0) return false;
        double level = model.getLevel();
        if (level <= 0.0) return false;
        model.setLevel(level - leakRate * 16.0 / 1000.0);
        if (model.getLevel() <= 0.0) setState(FChargeState.EMPTY);
        return true;
    }

    private void syncStateFromLevel() {
        if (state == FChargeState.DISCHARGING) return;
        double l = model.getLevel();
        if (l <= 0.0) setState(FChargeState.EMPTY);
        else if (l >= 1.0 && !autoIgniteOnFull) setState(FChargeState.ARMED);
        else if (state != FChargeState.CHARGING) setState(FChargeState.HOLDING);
    }

    private void setState(FChargeState s) {
        if (s == state) return;
        state = s;
        fireStateChanged(s);
    }

    /**
     * Zündet den Kondensator: Entladeblitz, Gehäuseblitz, danach das reguläre
     * {@code ActionEvent}. Die sichtbare Entladung läuft anschließend weiter.
     */
    public void ignite() {
        if (!isEnabled()) return;
        setState(FChargeState.DISCHARGING);
        chargeConsumed = true;
        dischargeP = 1.0;
        flashP = 1.0;
        spawnDischargeArcs();
        fireIgnited();

        igniting = true;
        try {
            fireActionPerformed(new ActionEvent(this,
                    ActionEvent.ACTION_PERFORMED,
                    getActionCommand(),
                    System.currentTimeMillis(), 0));
        } finally {
            igniting = false;
        }
        ensureRunning();
    }

    /**
     * Im interaktiven Modus feuert ein bloßer Klick nicht &mdash; nur
     * {@link #ignite()} lässt das Event durch. Im Anzeigemodus verhält sich der
     * Button wie eine gewöhnliche Schaltfläche.
     */
    @Override
    protected void fireActionPerformed(ActionEvent event) {
        if (chargeInteractive && !igniting) return;
        super.fireActionPerformed(event);
    }

    private static final int HOVER = 0, PRESS = 1, FOCUS = 2;

    private boolean ease(int which, double target, double speed) {
        double cur = which == HOVER ? hoverP : (which == PRESS ? pressP : focusP);
        double diff = target - cur;
        boolean busy;
        if (Math.abs(diff) > 0.004) { cur += diff * speed; busy = true; }
        else { cur = target; busy = false; }
        if (which == HOVER) hoverP = cur;
        else if (which == PRESS) pressP = cur;
        else focusP = cur;
        return busy;
    }

    // ============================================================== Lichtbögen

    private static final class Arc {
        Path2D.Double path;
        double life = 1.0;
        double decay = 0.18;
        float width = 1.6f;
        boolean discharge;
    }

    private static final class Bubble {
        double x, y, r, vy, wobble, phase;
    }

    private boolean updateArcs(double level) {
        boolean busy = false;

        if (arcsVisible && level > 0.02 && rnd.nextDouble() < arcRate * level * level) {
            spawnArc(level);
        }
        for (Iterator<Arc> it = arcs.iterator(); it.hasNext(); ) {
            Arc a = it.next();
            a.life -= a.decay;
            if (a.life <= 0) it.remove();
            busy = true;
        }
        return busy || !arcs.isEmpty();
    }

    private void spawnArc(double level) {
        if (elWidth <= 0) return;
        double y1 = elTopY + (elBottomY - elTopY) * rnd.nextDouble();
        double y2 = elTopY + (elBottomY - elTopY) * rnd.nextDouble();
        Arc a = new Arc();
        a.path = FArcGenerator.boltWithBranches(
                elLeftX + elWidth, y1, elRightX, y2,
                arcDetail, arcJitter * (0.4 + 0.6 * level), 0.09, rnd);
        a.decay = 0.16 + 0.16 * rnd.nextDouble();
        a.width = (float) (1.1 + 1.4 * level);
        arcs.add(a);
    }

    private void spawnDischargeArcs() {
        if (elWidth <= 0) return;
        // Bewusst wenige, kräftige Bögen: die Verzweigungswahrscheinlichkeit gilt
        // je Stützstelle, und bei detail=5 sind das schon 33 Stück. Ein hoher
        // Wert würde das Gehäuse zuwuchern und den Text unlesbar machen.
        for (int i = 0; i < 3; i++) {
            Arc a = new Arc();
            a.path = FArcGenerator.boltWithBranches(
                    elLeftX + elWidth, elTopY + (elBottomY - elTopY) * rnd.nextDouble(),
                    elRightX, elTopY + (elBottomY - elTopY) * rnd.nextDouble(),
                    arcDetail, arcJitter * 1.3, 0.10, rnd);
            a.decay = 0.085;
            a.width = 2.2f;
            a.discharge = true;
            arcs.add(a);
        }
    }

    private boolean updateBubbles(double level) {
        if (!bubblesVisible || caseRect.height <= 0) {
            bubbles.clear();
            return false;
        }
        double surfaceY = caseRect.y + caseRect.height * (1.0 - level);

        if (level > 0.05 && rnd.nextDouble() < 0.18 * level) {
            Bubble b = new Bubble();
            b.x = caseRect.x + 6 + rnd.nextDouble() * Math.max(1, caseRect.width - 12);
            b.y = caseRect.y + caseRect.height - 3;
            b.r = 0.8 + 1.9 * rnd.nextDouble();
            b.vy = 0.35 + 0.75 * rnd.nextDouble();
            b.wobble = 0.25 + 0.5 * rnd.nextDouble();
            b.phase = rnd.nextDouble() * 6.28;
            bubbles.add(b);
        }
        for (Iterator<Bubble> it = bubbles.iterator(); it.hasNext(); ) {
            Bubble b = it.next();
            b.y -= b.vy;
            b.phase += 0.18;
            if (b.y - b.r <= surfaceY) it.remove();
        }
        return !bubbles.isEmpty();
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        updateGeometry(w, h);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            boolean enabled = isEnabled();
            float dim = enabled ? 1f : 0.38f;
            float hp = clamp01((float) hoverP);
            float pp = clamp01((float) pressP);
            double level = model.getLevel();

            // ---- 1 · Außenleuchten nach Pegel ----
            drawOuterGlow(g2, w, h, level, hp, dim);

            // ---- 2 · Schatten ----
            if (hp > 0.01f || pp > 0.01f || level > 0.01) {
                drawShadow(g2, Math.max(hp, Math.max(pp, (float) level)) * dim);
            }

            // ---- 3 · Gehäuse ----
            drawCase(g2, hp, pp, dim);

            // ---- 4 · Inhalt (geclippt) ----
            Shape oldClip = g2.getClip();
            g2.clip(caseRect);

            if (level > 0.0005) drawEnergy(g2, level, dim);
            if (ticksVisible && model.getStages() > 1) drawStageTicks(g2, level, dim);
            if (electrodesVisible) drawElectrodes(g2, level, dim);
            drawInnerGlow(g2, w, h, level, dim);
            if (!arcs.isEmpty()) drawArcs(g2, dim);

            g2.setClip(oldClip);

            // ---- 5 · Glanz + Rand ----
            if (shineVisible && (hp > 0.01f || level > 0.05)) {
                drawShine(g2, Math.max(hp, (float) level * 0.7f) * dim);
            }
            drawRim(g2, hp, pp, level, dim);

            // ---- 6 · Gehäuseblitz der Zündung ----
            if (flashP > 0.01) {
                g2.setColor(withAlpha(Color.WHITE, (int) (150 * flashP * dim)));
                g2.fill(caseRect);
            }

            // ---- 7 · Text ----
            drawContent(g2, level, dim);

            // ---- 8 · Fokusring ----
            if (focusP > 0.01) drawFocusRing(g2, (float) focusP * dim);

        } finally {
            g2.dispose();
        }
    }

    private void updateGeometry(int w, int h) {
        int m = Math.max(0, glowMargin);
        double cw = Math.max(6, w - 2 * m);
        double ch = Math.max(6, h - 2 * m);
        double a = Math.min(arc, Math.min(cw, ch));
        caseRect.setRoundRect(m, m, cw, ch, a, a);

        elWidth  = Math.max(2.0, cw * 0.030);
        double inset = Math.max(4.0, cw * 0.045);
        elLeftX  = caseRect.x + inset;
        elRightX = caseRect.x + cw - inset - elWidth;
        double eh = ch * 0.58;
        elTopY    = caseRect.y + (ch - eh) * 0.5;
        elBottomY = elTopY + eh;
    }

    // ---------------------------------------------------------------- Ebenen

    private void drawOuterGlow(Graphics2D g2, int w, int h,
                               double level, float hp, float dim) {
        double inten = glowIntensity * dim * (0.20 * hp + 0.85 * level);
        if (inten <= 0.01 && dischargeP <= 0.01) return;

        glow.resize(w, h);
        glow.clear();

        Color c = fillHigh();
        if (state == FChargeState.ARMED) {
            double f = 0.55 + 0.45 * Math.sin(armedFlicker);
            c = blend(c, variant.armed, (float) f);
            inten *= 0.75 + 0.55 * f;
        }
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double x = caseRect.x + caseRect.width * t;
            glow.addDisc(x, caseRect.y, 13, c.getRed(), c.getGreen(), c.getBlue(), inten * 0.06);
            glow.addDisc(x, caseRect.y + caseRect.height, 13,
                    c.getRed(), c.getGreen(), c.getBlue(), inten * 0.06);
        }
        for (int i = 0; i <= 6; i++) {
            double t = (double) i / 6;
            double y = caseRect.y + caseRect.height * t;
            glow.addDisc(caseRect.x, y, 13, c.getRed(), c.getGreen(), c.getBlue(), inten * 0.06);
            glow.addDisc(caseRect.x + caseRect.width, y, 13,
                    c.getRed(), c.getGreen(), c.getBlue(), inten * 0.06);
        }
        if (dischargeP > 0.01) {
            glow.addDisc(caseRect.getCenterX(), caseRect.getCenterY(),
                    Math.max(caseRect.width, caseRect.height) * 0.75 * dischargeP,
                    255, 255, 255, 0.30 * dischargeP * dim);
        }
        glow.drawTo(g2);
    }

    private void drawShadow(Graphics2D g2, float a) {
        Composite oc = g2.getComposite();
        for (int i = 1; i <= 4; i++) {
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, clamp01((0.045f + i * 0.016f) * a)));
            g2.setColor(shadowColor);
            g2.fill(new RoundRectangle2D.Double(caseRect.x + i, caseRect.y + i + 1,
                    caseRect.width, caseRect.height, caseRect.arcwidth, caseRect.archeight));
        }
        g2.setComposite(oc);
    }

    private void drawCase(Graphics2D g2, float hp, float pp, float dim) {
        float rest  = restAlpha  >= 0f ? restAlpha  : variant.restAlpha;
        float hover = hoverAlpha >= 0f ? hoverAlpha : variant.hoverAlpha;
        float bgA = clamp01((rest + (hover - rest) * Math.max(hp, pp)) / 255f) * 255f * dim;

        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                0, (float) caseRect.y, withAlpha(new Color(0x18, 0x22, 0x2C), (int) (bgA + 40)),
                0, (float) (caseRect.y + caseRect.height),
                withAlpha(new Color(0x0C, 0x12, 0x18), (int) (bgA + 60))));
        g2.fill(caseRect);
        g2.setColor(withAlpha(glassBody, (int) (glassBody.getAlpha() * dim)));
        g2.fill(caseRect);
        g2.setPaint(op);
    }

    /** Der Füllpegel samt Meniskus-Welle. */
    private void drawEnergy(Graphics2D g2, double level, float dim) {
        double top = caseRect.y + caseRect.height * (1.0 - level);
        double bottom = caseRect.y + caseRect.height;
        double x0 = caseRect.x, x1 = caseRect.x + caseRect.width;

        double amp = (1.2 + 2.4 * level) * (animated ? 1.0 : 0.0);
        double freq = 2.0 * Math.PI / Math.max(12.0, caseRect.width * 0.55);

        Path2D.Double liquid = new Path2D.Double();
        liquid.moveTo(x0, bottom);
        liquid.lineTo(x0, top + Math.sin(wavePhase) * amp);
        int steps = Math.max(8, (int) (caseRect.width / 4));
        for (int i = 1; i <= steps; i++) {
            double x = x0 + (x1 - x0) * i / steps;
            double y = top + Math.sin(x * freq + wavePhase) * amp;
            liquid.lineTo(x, y);
        }
        liquid.lineTo(x1, bottom);
        liquid.closePath();

        Color low  = fillLow();
        Color high = fillHigh();
        if (state == FChargeState.ARMED) {
            float f = (float) (0.5 + 0.5 * Math.sin(armedFlicker));
            high = blend(high, variant.armed, f * 0.8f);
        }
        if (detentPulse > 0.01) {
            high = blend(high, Color.WHITE, (float) detentPulse * 0.5f);
        }

        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                0, (float) bottom, withAlpha(low,  (int) (215 * dim)),
                0, (float) top,    withAlpha(high, (int) (245 * dim))));
        g2.fill(liquid);

        // Meniskus: helle Linie auf der Oberfläche
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.6f));
        g2.setColor(withAlpha(blend(high, Color.WHITE, 0.55f), (int) (220 * dim)));
        Path2D.Double surface = new Path2D.Double();
        surface.moveTo(x0, top + Math.sin(wavePhase) * amp);
        for (int i = 1; i <= steps; i++) {
            double x = x0 + (x1 - x0) * i / steps;
            surface.lineTo(x, top + Math.sin(x * freq + wavePhase) * amp);
        }
        g2.draw(surface);
        g2.setStroke(os);
        g2.setPaint(op);
    }

    private void drawStageTicks(Graphics2D g2, double level, float dim) {
        Stroke os = g2.getStroke();
        int stages = model.getStages();
        for (int s = 1; s < stages; s++) {
            double lv = model.levelOfStage(s);
            double y = caseRect.y + caseRect.height * (1.0 - lv);
            boolean reached = level >= lv - 1e-9;

            g2.setStroke(new BasicStroke(reached ? 1.6f : 1.0f, BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_MITER, 1f, new float[] { 4f, 4f }, 0f));
            Color c = reached ? blend(fillHigh(), Color.WHITE, 0.5f) : tickColor;
            int a = (int) ((reached ? 190 : 90) * dim);
            g2.setColor(withAlpha(c, a));
            g2.drawLine((int) caseRect.x + 3, (int) y,
                    (int) (caseRect.x + caseRect.width) - 3, (int) y);
        }
        g2.setStroke(os);
    }

    private void drawElectrodes(Graphics2D g2, double level, float dim) {
        double r = Math.min(3.0, elWidth);
        Color base = withAlpha(electrodeColor, (int) (170 * dim));
        Color hot  = withAlpha(blend(electrodeColor, fillHigh(), (float) level),
                (int) ((170 + 70 * level) * dim));

        g2.setColor(hot);
        g2.fill(new RoundRectangle2D.Double(elLeftX, elTopY, elWidth,
                elBottomY - elTopY, r, r));
        g2.fill(new RoundRectangle2D.Double(elRightX, elTopY, elWidth,
                elBottomY - elTopY, r, r));

        // Anschlussfähnchen oben/unten
        g2.setColor(base);
        double capW = elWidth * 2.6;
        g2.fill(new RoundRectangle2D.Double(elLeftX - (capW - elWidth) / 2,
                elTopY - 3, capW, 3, 2, 2));
        g2.fill(new RoundRectangle2D.Double(elRightX - (capW - elWidth) / 2,
                elBottomY, capW, 3, 2, 2));
    }

    private void drawInnerGlow(Graphics2D g2, int w, int h, double level, float dim) {
        if (bubbles.isEmpty() && level <= 0.02) return;
        glow.resize(w, h);
        glow.clear();

        Color c = fillHigh();
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble b = bubbles.get(i);
            double x = b.x + Math.sin(b.phase) * b.wobble * 3.0;
            glow.addDisc(x, b.y, b.r * 2.4, c.getRed(), c.getGreen(), c.getBlue(),
                    0.22 * glowIntensity * dim);
            glow.addDisc(x, b.y, b.r * 0.9, 255, 255, 255, 0.55 * glowIntensity * dim);
        }
        // Leuchtsaum unter der Oberfläche
        if (level > 0.02) {
            double top = caseRect.y + caseRect.height * (1.0 - level);
            int steps = Math.max(6, (int) (caseRect.width / 14));
            for (int i = 0; i <= steps; i++) {
                double x = caseRect.x + caseRect.width * i / steps;
                glow.addDisc(x, top, 9.0, c.getRed(), c.getGreen(), c.getBlue(),
                        0.10 * glowIntensity * dim);
            }
        }
        glow.drawTo(g2);
    }

    private void drawArcs(Graphics2D g2, float dim) {
        Stroke os = g2.getStroke();
        Color c = arcCol();
        for (int i = 0; i < arcs.size(); i++) {
            Arc a = arcs.get(i);
            float l = clamp01((float) a.life);
            Color base = a.discharge ? blend(c, Color.WHITE, 0.4f) : c;

            g2.setStroke(new BasicStroke(a.width * 3.2f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(base, (int) (55 * l * dim)));
            g2.draw(a.path);

            g2.setStroke(new BasicStroke(a.width * 1.5f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(base, (int) (140 * l * dim)));
            g2.draw(a.path);

            g2.setStroke(new BasicStroke(Math.max(0.8f, a.width * 0.55f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(withAlpha(Color.WHITE, (int) (235 * l * dim)));
            g2.draw(a.path);
        }
        g2.setStroke(os);
    }

    private void drawShine(Graphics2D g2, float a) {
        Shape oldClip = g2.getClip();
        g2.clip(caseRect);
        int stripeW = Math.max(5, (int) (caseRect.width * 0.20));
        Paint op = g2.getPaint();
        g2.setPaint(new GradientPaint(
                (float) caseRect.x, 0,
                withAlpha(glassHighlight, (int) (glassHighlight.getAlpha() * a)),
                (float) caseRect.x + stripeW, 0, withAlpha(glassHighlight, 0)));
        g2.fillRect((int) caseRect.x, (int) caseRect.y, stripeW, (int) caseRect.height + 1);
        g2.setPaint(op);
        g2.setClip(oldClip);
    }

    private void drawRim(Graphics2D g2, float hp, float pp, double level, float dim) {
        Stroke os = g2.getStroke();
        float a = Math.max(0.32f, Math.max(hp, Math.max(pp, (float) level)));
        Color c = glassRim;
        if (state == FChargeState.ARMED) {
            c = blend(glassRim, variant.armed,
                    (float) (0.5 + 0.5 * Math.sin(armedFlicker)));
            a = 1f;
        }
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(withAlpha(c, (int) (c.getAlpha() * a * dim)));
        g2.draw(caseRect);
        g2.setStroke(os);
    }

    private void drawContent(Graphics2D g2, double level, float dim) {
        String txt = getText();
        boolean hasText = txt != null && txt.length() > 0;
        String lvlTxt = showLevelText ? (Math.round(level * 100) + " %") : null;

        int iw = fIcon != null ? fIcon.getIconWidth() : 0;
        int ih = fIcon != null ? fIcon.getIconHeight() : 0;

        Font f = getFont();
        FontMetrics fm = g2.getFontMetrics(f);
        int tw = hasText ? fm.stringWidth(txt) : 0;
        int gap = (fIcon != null && hasText) ? iconGap : 0;
        int totalW = iw + gap + tw;

        double ccx = caseRect.getCenterX();
        double ccy = caseRect.getCenterY();
        if (lvlTxt != null) ccy -= fm.getHeight() * 0.42;

        double x = ccx - totalW * 0.5;

        Composite oc = g2.getComposite();
        if (dim < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, dim));
        }
        if (fIcon != null) {
            fIcon.paintIcon(this, g2, (int) Math.round(x), (int) Math.round(ccy - ih / 2.0));
            x += iw + gap;
        }
        if (hasText) {
            g2.setFont(f);
            float ty = (float) (ccy + fm.getAscent() / 2.0 - 1);
            g2.setColor(new Color(0, 0, 0, 120));
            g2.drawString(txt, (float) x, ty + 1);
            g2.setColor(getForeground());
            g2.drawString(txt, (float) x, ty);
        }
        if (lvlTxt != null) {
            Font small = f.deriveFont(Font.PLAIN, Math.max(9f, f.getSize2D() - 3f));
            g2.setFont(small);
            FontMetrics sfm = g2.getFontMetrics(small);
            float lx = (float) (ccx - sfm.stringWidth(lvlTxt) / 2.0);
            float ly = (float) (ccy + fm.getHeight() * 1.05);
            g2.setColor(new Color(0, 0, 0, 150));
            g2.drawString(lvlTxt, lx, ly + 1);
            g2.setColor(withAlpha(blend(fillHigh(), Color.WHITE, 0.75f), 245));
            g2.drawString(lvlTxt, lx, ly);
        }
        g2.setComposite(oc);
    }

    private void drawFocusRing(Graphics2D g2, float a) {
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[] { 3f, 4f }, 0f));
        g2.setColor(withAlpha(fillHigh(), (int) (190 * a)));
        double e = 3.0;
        g2.draw(new RoundRectangle2D.Double(caseRect.x - e, caseRect.y - e,
                caseRect.width + 2 * e, caseRect.height + 2 * e,
                caseRect.arcwidth + e, caseRect.archeight + e));
        g2.setStroke(os);
    }

    // ============================================================== Größe

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        FontMetrics fm = getFontMetrics(getFont());
        String txt = getText();
        int tw = (txt == null) ? 0 : fm.stringWidth(txt);
        int th = fm.getHeight();
        int iw = fIcon != null ? fIcon.getIconWidth() : 0;
        int ih = fIcon != null ? fIcon.getIconHeight() : 0;
        int gap = (fIcon != null && txt != null && txt.length() > 0) ? iconGap : 0;

        int extraH = showLevelText ? (int) (th * 1.0) : 0;
        return new Dimension(
                iw + gap + tw + 2 * padX + 2 * glowMargin,
                Math.max(th, ih) + extraH + 2 * padY + 2 * glowMargin);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    // ============================================================== Bequemlichkeit

    /** Ladepegel 0..1 (Kurzweg zum Model). */
    public double getLevel() {
        return model.getLevel();
    }

    /** Setzt den Ladepegel &mdash; der Weg für den Anzeigemodus. */
    public void setLevel(double v) {
        model.setLevel(v);
        syncStateFromLevel();
        ensureRunning();
    }

    public int getStages() { return model.getStages(); }
    public void setStages(int n) { model.setStages(n); repaint(); }

    public int getCurrentStage() { return model.getCurrentStage(); }

    public FChargeState getState() { return state; }

    /** Entlädt ohne Zündung (kein {@code ActionEvent}). */
    public void discharge() {
        if (model.getLevel() <= 0) return;
        setState(FChargeState.DISCHARGING);
        dischargeP = 0.6;
        ensureRunning();
    }

    /** Setzt den Pegel sofort auf 0, ohne Animation und ohne Event. */
    public void clearCharge() {
        model.setLevel(0.0);
        arcs.clear();
        bubbles.clear();
        dischargeP = 0;
        flashP = 0;
        setState(FChargeState.EMPTY);
        repaint();
    }

    // ============================================================== Listener

    public void addChargeListener(FChargeListener l) {
        if (l != null) chargeListeners.add(FChargeListener.class, l);
    }

    public void removeChargeListener(FChargeListener l) {
        if (l != null) chargeListeners.remove(FChargeListener.class, l);
    }

    public FChargeListener[] getChargeListeners() {
        return chargeListeners.getListeners(FChargeListener.class);
    }

    private void fireLevelChanged(double l) {
        for (FChargeListener x : getChargeListeners()) x.levelChanged(this, l);
    }

    private void fireStageReached(int s, int total) {
        for (FChargeListener x : getChargeListeners()) x.stageReached(this, s, total);
    }

    private void fireStateChanged(FChargeState s) {
        for (FChargeListener x : getChargeListeners()) x.stateChanged(this, s);
    }

    private void fireIgnited() {
        for (FChargeListener x : getChargeListeners()) x.ignited(this);
    }

    private void fireDischarged() {
        for (FChargeListener x : getChargeListeners()) x.discharged(this);
    }

    // ============================================================== JavaBean-API

    public FChargeButtonVariant getVariant() { return variant; }
    public void setVariant(FChargeButtonVariant v) {
        if (v == null) return;
        FChargeButtonVariant old = variant;
        variant = v;
        firePropertyChange("variant", old, v);
        repaint();
    }

    public boolean isChargeInteractive() { return chargeInteractive; }
    public void setChargeInteractive(boolean b) {
        boolean old = chargeInteractive;
        chargeInteractive = b;
        firePropertyChange("chargeInteractive", old, b);
    }

    public boolean isAutoIgniteOnFull() { return autoIgniteOnFull; }
    public void setAutoIgniteOnFull(boolean b) {
        autoIgniteOnFull = b;
        syncStateFromLevel();
    }

    public int getChargeDurationMs() { return chargeDurationMs; }
    public void setChargeDurationMs(int ms) { chargeDurationMs = Math.max(60, ms); }

    public int getDischargeDurationMs() { return dischargeDurationMs; }
    public void setDischargeDurationMs(int ms) { dischargeDurationMs = Math.max(60, ms); }

    public double getLeakRate() { return leakRate; }
    public void setLeakRate(double v) { leakRate = Math.max(0, v); ensureRunning(); }

    public int getDetentFrames() { return detentFrames; }
    public void setDetentFrames(int v) { detentFrames = Math.max(0, Math.min(60, v)); }

    public double getArcRate() { return arcRate; }
    public void setArcRate(double v) { arcRate = v < 0 ? 0 : (v > 1 ? 1 : v); }

    public int getArcDetail() { return arcDetail; }
    public void setArcDetail(int v) {
        arcDetail = Math.max(0, Math.min(FArcGenerator.MAX_DETAIL, v));
    }

    public double getArcJitter() { return arcJitter; }
    public void setArcJitter(double v) { arcJitter = Math.max(0, v); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) { glowIntensity = v < 0 ? 0 : (v > 2 ? 2 : v); repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { animated = b; if (b) ensureRunning(); repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { hoverEnabled = b; repaint(); }

    public boolean isShineVisible() { return shineVisible; }
    public void setShineVisible(boolean b) { shineVisible = b; repaint(); }

    public boolean isArcsVisible() { return arcsVisible; }
    public void setArcsVisible(boolean b) { arcsVisible = b; if (!b) arcs.clear(); repaint(); }

    public boolean isBubblesVisible() { return bubblesVisible; }
    public void setBubblesVisible(boolean b) {
        bubblesVisible = b; if (!b) bubbles.clear(); repaint();
    }

    public boolean isTicksVisible() { return ticksVisible; }
    public void setTicksVisible(boolean b) { ticksVisible = b; repaint(); }

    public boolean isElectrodesVisible() { return electrodesVisible; }
    public void setElectrodesVisible(boolean b) { electrodesVisible = b; repaint(); }

    public boolean isShowLevelText() { return showLevelText; }
    public void setShowLevelText(boolean b) { showLevelText = b; revalidate(); repaint(); }

    public int getArc() { return arc; }
    public void setArc(int v) { arc = Math.max(0, v); repaint(); }

    public int getPadX() { return padX; }
    public void setPadX(int v) { padX = Math.max(0, v); revalidate(); repaint(); }

    public int getPadY() { return padY; }
    public void setPadY(int v) { padY = Math.max(0, v); revalidate(); repaint(); }

    public int getGlowMargin() { return glowMargin; }
    public void setGlowMargin(int v) { glowMargin = Math.max(0, v); revalidate(); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public int getIconGap() { return iconGap; }
    public void setIconGap(int v) { iconGap = Math.max(0, v); revalidate(); repaint(); }

    public Icon getFIcon() { return fIcon; }
    public void setFIcon(Icon i) { fIcon = i; revalidate(); repaint(); }

    public Color getFillColorLow() { return fillColorLow; }
    public void setFillColorLow(Color c) { fillColorLow = c; repaint(); }

    public Color getFillColorHigh() { return fillColorHigh; }
    public void setFillColorHigh(Color c) { fillColorHigh = c; repaint(); }

    public Color getArcColor() { return arcColor; }
    public void setArcColor(Color c) { arcColor = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { if (c != null) { glassRim = c; repaint(); } }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { if (c != null) { glassBody = c; repaint(); } }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { if (c != null) { glassHighlight = c; repaint(); } }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { if (c != null) { shadowColor = c; repaint(); } }

    public Color getElectrodeColor() { return electrodeColor; }
    public void setElectrodeColor(Color c) { if (c != null) { electrodeColor = c; repaint(); } }

    public Color getTickColor() { return tickColor; }
    public void setTickColor(Color c) { if (c != null) { tickColor = c; repaint(); } }

    public Color getNormalTextColor() { return normalTextColor; }
    public void setNormalTextColor(Color c) { if (c != null) { normalTextColor = c; repaint(); } }

    public Color getHoverTextColor() { return hoverTextColor; }
    public void setHoverTextColor(Color c) { if (c != null) { hoverTextColor = c; repaint(); } }

    public Color getPressTextColor() { return pressTextColor; }
    public void setPressTextColor(Color c) { if (c != null) { pressTextColor = c; repaint(); } }

    public float getRestAlpha() { return restAlpha >= 0 ? restAlpha : variant.restAlpha; }
    public void setRestAlpha(float v) { restAlpha = v; repaint(); }

    public float getHoverAlpha() { return hoverAlpha >= 0 ? hoverAlpha : variant.hoverAlpha; }
    public void setHoverAlpha(float v) { hoverAlpha = v; repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { hoverEaseIn = clampEase(v); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { hoverEaseOut = clampEase(v); }

    public double getPressEase() { return pressEase; }
    public void setPressEase(double v) { pressEase = clampEase(v); }

    public double getFocusEase() { return focusEase; }
    public void setFocusEase(double v) { focusEase = clampEase(v); }

    // ============================================================== Helfer

    private Color fillLow()  { return fillColorLow  != null ? fillColorLow  : variant.fillLow; }
    private Color fillHigh() { return fillColorHigh != null ? fillColorHigh : variant.fillHigh; }
    private Color arcCol()   { return arcColor      != null ? arcColor      : variant.arc; }

    private static double clampEase(double v) {
        return v < 0.02 ? 0.02 : (v > 1.0 ? 1.0 : v);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static Color withAlpha(Color c, int a) {
        a = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static Color blend(Color a, Color b, float t) {
        t = clamp01(t);
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }
}
