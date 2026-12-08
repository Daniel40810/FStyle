package com.dan.fcentrifuge;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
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
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Laborzentrifuge: ein Rotor mit Bechern, der hochläuft, die Proben nach Dichte
 * auftrennt und wieder ausrollt.
 *
 * <p>Die Zahlen sind nicht geschätzt, sondern gerechnet. Die Beschleunigung
 * folgt der üblichen Definition der relativen Zentrifugalbeschleunigung,
 * RCF&nbsp;=&nbsp;1.118·10⁻⁵·r[cm]·n²[min⁻¹] &mdash; bei 4000&nbsp;min⁻¹ und
 * 9.5&nbsp;cm sind das rund 1700&nbsp;×&nbsp;g. Beim
 * {@link FRotorType#SWING_OUT Ausschwingrotor} stellt sich der Becher genau in
 * die Resultierende aus Flieh- und Schwerkraft, tan&nbsp;θ&nbsp;=&nbsp;ω²r/g,
 * hängt also im Stand senkrecht und richtet sich im Lauf waagerecht aus. Und
 * eine ungleich beladene Zentrifuge eiert: die Unwucht wird aus der
 * Massenverteilung über die Becher berechnet und, wenn
 * {@link #setSafetyLock(boolean) verriegelt}, auch die Drehzahl begrenzt.</p>
 *
 * <p>Was animiert wird:</p>
 * <ul>
 *   <li><b>Deckel</b> &mdash; fährt zu und verriegelt, bevor der Rotor anläuft.</li>
 *   <li><b>Hochlauf</b> &mdash; Drehzahl rampt hoch, die Becher schwingen aus,
 *       der Rotor verwischt in Bewegungsunschärfe.</li>
 *   <li><b>Trennung</b> &mdash; in jedem Röhrchen schärfen sich die Phasen aus
 *       einer trüben Mischung zu klaren Banden; das Tempo hängt an der
 *       tatsächlichen Beschleunigung und an der Rotorbauart.</li>
 *   <li><b>Unwucht</b> &mdash; der Rotor eiert im Takt der Drehung, die Warnung
 *       blinkt.</li>
 *   <li><b>Auslauf</b> &mdash; Bremsrampe, Deckel öffnet, Becher hängen zurück.</li>
 * </ul>
 *
 * <pre>{@code
 * FCentrifuge c = new FCentrifuge(DefaultFCentrifugeModel.blood());
 * FCentrifugeStyler.bloodBank().apply(c);
 * c.setTargetRpm(3000);
 * c.start();
 * }</pre>
 *
 * @author com.dan
 */
public class FCentrifuge extends JComponent {

    // ================================================================= Farben

    private Color chamberColor    = new Color(0x0B, 0x10, 0x18);
    private Color chamberRimColor = new Color(140, 200, 255, 150);
    private Color rotorColor      = new Color(0x1B, 0x25, 0x30);
    private Color rotorRimColor   = new Color(140, 200, 255, 110);
    private Color hubColor        = new Color(0x2C, 0x38, 0x46);
    private Color tubeGlassColor  = new Color(180, 220, 255, 44);
    private Color tubeRimColor    = new Color(140, 200, 255, 130);
    private Color lidColor        = new Color(0x9E, 0xD8, 0xFF, 30);
    private Color lidRimColor     = new Color(140, 200, 255, 140);
    private Color labelColor      = new Color(0xC8, 0xD8, 0xE6);
    private Color readoutColor    = new Color(0xEA, 0xFB, 0xFF);
    private Color statusColor     = new Color(0x8F, 0xA9, 0xB6);
    private Color selectionColor  = new Color(0x00, 0xE0, 0xD4);
    private Color warningColor    = new Color(0xFF, 0x6E, 0x8E);
    private Color glassHighlight  = new Color(255, 255, 255, 110);
    private Color shadowColor     = new Color(0, 0, 0, 90);

    // ============================================================= Geometrie

    private int    padding         = 14;
    private int    statusHeight    = 18;
    private int    inspectorWidth  = 138;
    private double hubRatio        = 0.17;
    private double tubeStartRatio  = 0.30;
    private double tubeLengthRatio = 0.52;
    private double tubeWidthRatio  = 0.115;
    private int    tubeArc         = 6;
    private float  rimStrokeWidth  = 1.6f;

    // =============================================================== Betrieb

    private double targetRpm      = 3200;
    private double accelRate      = 55;
    private double brakeRate      = 42;
    private double separationRate = 0.0055;
    private double runDuration    = 6.0;
    private double spinScale      = 0.00042;
    private double fillGap        = 0.06;

    // ============================================================= Animation

    private int    blurGhosts    = 6;
    private double blurSpread    = 0.10;
    private double wobbleAmount  = 3.2;
    private double lidSpeed      = 0.045;
    private double imbalanceLimit = 0.12;
    private int    loopPause     = 90;

    // ================================================================= Flags

    private boolean animated        = true;
    private boolean autoRun         = false;
    private boolean loop            = false;
    private boolean safetyLock      = true;
    private boolean motionBlur      = true;
    private boolean lidVisible      = true;
    private boolean chamberVisible  = true;
    private boolean inspectorVisible = true;
    private boolean readoutVisible  = true;
    private boolean statusVisible   = true;
    private boolean labelsVisible   = true;
    private boolean glassEffects    = true;
    private boolean interactive     = true;

    private FRotorType         rotorType = FRotorType.SWING_OUT;
    private FCentrifugePalette palette   = FCentrifugePalette.F_STYLE;

    // ================================================================= Daten

    private FCentrifugeModel model;

    private final CopyOnWriteArrayList<FCentrifugeListener> listeners =
            new CopyOnWriteArrayList<FCentrifugeListener>();

    // =============================================================== Zustand

    private FRotorPhase phase = FRotorPhase.IDLE;
    private double rpm;
    private double rotorAngle;
    private double separation;
    private double lidAnim;
    private double imbalance;
    private int    runTicks;
    private int    loopWait;
    private int    frame;
    private boolean startPending;
    private boolean imbalanceFired;

    private int    hoverBucket = -1;
    private int    selBucket   = -1;
    private double popupAnim;

    private final FTubePopup popup = new FTubePopup();
    private final ModelBridge bridge = new ModelBridge();

    // gecachte Geometrie
    private double cx, cy, radius;
    private int    chamberX, chamberY, chamberSize;
    private int    inspX, inspY, inspW, inspH;
    private boolean inspectorDrawn;

    private Timer timer;

    // ================================================================ Aufbau

    public FCentrifuge() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        setPreferredSize(new Dimension(660, 520));
        setModel(DefaultFCentrifugeModel.sample());
        installInput();
    }

    public FCentrifuge(FCentrifugeModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }

            @Override public void mouseExited(MouseEvent e) {
                if (hoverBucket >= 0) {
                    hoverBucket = -1;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override public void mousePressed(MouseEvent e) {
                if (!interactive) return;
                updateHover(e.getX(), e.getY());
                if (hoverBucket >= 0) {
                    select(hoverBucket);
                } else if (selBucket >= 0) {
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
        if (autoRun && phase == FRotorPhase.IDLE) startPending = true;
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FCentrifugeModel getModel() { return model; }

    public void setModel(FCentrifugeModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        hoverBucket = selBucket = -1;
        recomputeImbalance();
        ensureRunning();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            recomputeImbalance();
            ensureRunning();
            repaint();
        }
    }

    private int bucketCount() { return model == null ? 0 : model.getBucketCount(); }

    private FSample sampleAt(int i) {
        if (model == null || i < 0 || i >= model.getBucketCount()) return null;
        return model.getSample(i);
    }

    // ================================================================ Physik

    /** Winkelgeschwindigkeit in rad/s. */
    public double getOmega() { return 2 * Math.PI * rpm / 60.0; }

    /**
     * Relative Zentrifugalbeschleunigung in Vielfachen von g:
     * RCF = 1.118·10⁻⁵ · r[cm] · n²[min⁻¹].
     */
    public double getRcf() {
        double r = model == null ? 9.5 : model.getRotorRadiusCm();
        return 1.118e-5 * r * rpm * rpm;
    }

    /** RCF bei Höchstdrehzahl &mdash; Bezugsgröße für das Trenntempo. */
    public double getMaxRcf() {
        double r = model == null ? 9.5 : model.getRotorRadiusCm();
        double n = model == null ? 5000 : model.getMaxRpm();
        return 1.118e-5 * r * n * n;
    }

    /** Auslenkung der Becher in Grad, 0° = hängend, 90° = waagerecht. */
    public double getSwingDegrees() {
        double rM = (model == null ? 9.5 : model.getRotorRadiusCm()) / 100.0;
        return rotorType.angleDegrees(getOmega(), rM);
    }

    /** Unwucht 0..1, bezogen auf die Gesamtmasse im Rotor. */
    public double getImbalance() { return imbalance; }

    private void recomputeImbalance() {
        int n = bucketCount();
        double sx = 0, sy = 0, total = 0;
        for (int i = 0; i < n; i++) {
            FSample s = sampleAt(i);
            if (s == null) continue;
            double a = bucketAngle(i, 0);
            sx += Math.cos(a) * s.getMass();
            sy += Math.sin(a) * s.getMass();
            total += s.getMass();
        }
        double old = imbalance;
        imbalance = total <= 0 ? 0 : Math.sqrt(sx * sx + sy * sy) / total;
        if (imbalance > imbalanceLimit && !imbalanceFired && phase.isSpinning()) {
            imbalanceFired = true;
            fireImbalance(imbalance);
        }
        if (Math.abs(old - imbalance) > 1e-9) repaint();
    }

    /** Wirksame Zieldrehzahl &mdash; bei Unwucht und Verriegelung begrenzt. */
    private double effectiveTarget() {
        double max = model == null ? 5000 : model.getMaxRpm();
        double t = clamp(targetRpm, 0, max);
        if (safetyLock && imbalance > imbalanceLimit) {
            t = Math.min(t, max * 0.25);
        }
        return t;
    }

    // ================================================================= Lauf

    /** Startet den Lauf: Deckel schließen, hochlaufen, trennen, ausrollen. */
    public void start() {
        separation = 0;
        runTicks = 0;
        loopWait = 0;
        imbalanceFired = false;
        startPending = false;
        recomputeImbalance();
        setPhase(FRotorPhase.CLOSING);
        fireRunStarted();
        ensureRunning();
        repaint();
    }

    /** Bricht den Lauf ab: der Rotor rollt aus. */
    public void stop() {
        if (phase.isSpinning() || phase == FRotorPhase.CLOSING) {
            setPhase(FRotorPhase.DECELERATING);
            ensureRunning();
        }
    }

    /** Setzt auf den Ausgangszustand zurück: Rotor steht, Proben durchmischt. */
    public void reset() {
        rpm = 0;
        separation = 0;
        lidAnim = 0;
        runTicks = 0;
        loopWait = 0;
        imbalanceFired = false;
        setPhase(FRotorPhase.IDLE);
        repaint();
    }

    /** Springt ohne Animation ans Ende: Proben getrennt, Rotor steht. */
    public void finishRun() {
        rpm = 0;
        separation = 1;
        lidAnim = 0;
        boolean wasDone = phase == FRotorPhase.DONE;
        setPhase(FRotorPhase.DONE);
        if (!wasDone) fireRunFinished();
        repaint();
    }

    /**
     * Rechnet {@code frames} Animationsschritte am Stück &mdash; für Tests und
     * für Abläufe ohne laufenden Timer.
     */
    public void advance(int frames) {
        for (int i = 0; i < Math.max(0, frames); i++) tick();
    }

    /** Ordnet die Proben so um, dass der Rotor rund läuft. */
    public void balanceRotor() {
        if (model instanceof DefaultFCentrifugeModel) {
            ((DefaultFCentrifugeModel) model).balance();
            recomputeImbalance();
            repaint();
        }
    }

    public FRotorPhase getPhase() { return phase; }

    /** Aktuelle Drehzahl in Umdrehungen je Minute. */
    public double getRpm() { return rpm; }

    /** Trennungsgrad 0..1 &mdash; auch von Hand setzbar. */
    public double getSeparation() { return separation; }

    public void setSeparation(double v) {
        separation = clamp(v, 0, 1);
        repaint();
    }

    /** Laufzeit der Trennphase in Sekunden. */
    public double getRunDuration() { return runDuration; }
    public void setRunDuration(double v) { this.runDuration = clamp(v, 0.2, 3600); }

    private void setPhase(FRotorPhase next) {
        if (next == phase) return;
        FRotorPhase old = phase;
        phase = next;
        firePhaseChanged(old, next);
        ensureRunning();
    }

    // ============================================================= Auswahl

    public void select(int bucket) {
        FSample s = sampleAt(bucket);
        selBucket = (bucket >= 0 && bucket < bucketCount()) ? bucket : -1;
        fireSampleSelected(selBucket, s);
        repaint();
    }

    public void clearSelection() {
        if (selBucket < 0) return;
        selBucket = -1;
        fireSampleSelected(-1, null);
        repaint();
    }

    public int getSelectedBucket() { return selBucket; }

    public FSample getSelectedSample() { return sampleAt(selBucket); }

    // ============================================================ Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (startPending || phase.isActive()) return true;
        if (animated) return true;
        return Math.abs(popupAnim - (hoverBucket >= 0 ? 1 : 0)) > 0.01;
    }

    private void tick() {
        frame++;
        if (startPending && getWidth() > 0) start();

        switch (phase) {
            case CLOSING:
                lidAnim += lidSpeed;
                if (lidAnim >= 1) { lidAnim = 1; setPhase(FRotorPhase.ACCELERATING); }
                break;
            case ACCELERATING: {
                double t = effectiveTarget();
                rpm += accelRate;
                if (rpm >= t) { rpm = t; runTicks = 0; setPhase(FRotorPhase.SPINNING); }
                break;
            }
            case SPINNING: {
                double t = effectiveTarget();
                rpm += (t - rpm) * 0.10;
                separation += separationRate * rcfFactor() * rotorType.pathFactor();
                if (separation > 1) separation = 1;
                runTicks++;
                if (runTicks > runDuration * 60) setPhase(FRotorPhase.DECELERATING);
                break;
            }
            case DECELERATING:
                rpm -= brakeRate;
                if (rpm <= 0) { rpm = 0; setPhase(FRotorPhase.OPENING); }
                break;
            case OPENING:
                lidAnim -= lidSpeed;
                if (lidAnim <= 0) {
                    lidAnim = 0;
                    setPhase(FRotorPhase.DONE);
                    fireRunFinished();
                }
                break;
            case DONE:
                if (loop && ++loopWait > loopPause) start();
                break;
            default:
                break;
        }

        if (rpm > 0) rotorAngle += getOmega() * spinScale * 60.0 / 60.0;
        if (rotorAngle > Math.PI * 2) rotorAngle -= Math.PI * 2;

        if (imbalance > imbalanceLimit && !imbalanceFired && phase.isSpinning() && rpm > 100) {
            imbalanceFired = true;
            fireImbalance(imbalance);
        }

        popupAnim += ((hoverBucket >= 0 ? 1.0 : 0.0) - popupAnim) * 0.22;

        repaint();
        if (!needsAnimation() && timer != null) timer.stop();
    }

    /** Anteil der aktuellen Beschleunigung an der maximal möglichen. */
    private double rcfFactor() {
        double max = getMaxRcf();
        return max <= 0 ? 0 : clamp(getRcf() / max, 0, 1);
    }

    // ============================================================ Geometrie

    private void layoutGeometry() {
        int w = getWidth(), h = getHeight();
        int top = padding;
        int bottom = h - padding - (statusVisible ? statusHeight : 0);
        int left = padding;
        int right = w - padding;

        inspectorDrawn = inspectorVisible && (right - left) > inspectorWidth + 160;
        if (inspectorDrawn) {
            inspW = inspectorWidth;
            inspX = right - inspW;
            inspY = top;
            inspH = Math.max(0, bottom - top);
            right -= inspW + 12;
        } else {
            inspW = inspH = 0;
        }

        int availW = Math.max(0, right - left);
        int availH = Math.max(0, bottom - top);
        chamberSize = Math.min(availW, availH);
        chamberX = left + (availW - chamberSize) / 2;
        chamberY = top + (availH - chamberSize) / 2;

        radius = chamberSize / 2.0;
        cx = chamberX + radius;
        cy = chamberY + radius;

        // Unwucht lässt den Rotor eiern
        if (rpm > 0 && imbalance > 0.001) {
            double amp = wobbleAmount * imbalance * Math.min(1.0, rpm / 800.0);
            cx += Math.cos(rotorAngle) * amp;
            cy += Math.sin(rotorAngle) * amp;
        }
    }

    private boolean geometryValid() { return chamberSize > 80 && bucketCount() > 0; }

    /** Winkel eines Bechers, mit dem Rotor mitgedreht. */
    private double bucketAngle(int i, double spin) {
        int n = Math.max(1, bucketCount());
        return spin + i * 2 * Math.PI / n - Math.PI / 2;
    }

    private double tubeStart()  { return radius * tubeStartRatio; }

    private double tubeLength() { return radius * tubeLengthRatio; }

    private double tubeWidth()  { return radius * tubeWidthRatio; }

    /** Verkürzung des Röhrchens durch seine Neigung, von oben gesehen. */
    private double foreshorten() {
        double deg = getSwingDegrees();
        return 0.55 + 0.45 * Math.sin(Math.toRadians(clamp(deg, 0, 90)));
    }

    private void updateHover(int mx, int my) {
        if (!interactive || model == null) return;
        layoutGeometry();
        if (!geometryValid()) return;

        double dx = mx - cx, dy = my - cy;
        double d = Math.sqrt(dx * dx + dy * dy);
        double r0 = tubeStart(), r1 = r0 + tubeLength() * foreshorten();

        int found = -1;
        if (d >= r0 - 6 && d <= r1 + 6) {
            double a = Math.atan2(dy, dx);
            int n = bucketCount();
            double halfSector = Math.PI / n;
            for (int i = 0; i < n; i++) {
                double ba = bucketAngle(i, rotorAngle);
                double diff = Math.abs(normalizeAngle(a - ba));
                if (diff < Math.min(halfSector, Math.atan2(tubeWidth(), Math.max(1, d)))) {
                    found = i;
                    break;
                }
            }
        }
        if (found != hoverBucket) {
            hoverBucket = found;
            setCursor(found >= 0
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            ensureRunning();
            repaint();
        }
    }

    private static double normalizeAngle(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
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

            if (chamberVisible) paintChamber(g2);
            paintRotorStack(g2);
            paintHub(g2);
            if (lidVisible && lidAnim > 0.001) paintLid(g2);
            if (chamberVisible) paintChamberRim(g2);
            if (readoutVisible) paintReadout(g2);
            paintWarning(g2);
            if (inspectorDrawn) paintInspector(g2);
            if (statusVisible) paintStatus(g2);
            paintPopup(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintChamber(Graphics2D g2) {
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), Math.max(8, shadowColor.getAlpha() / (i + 2))));
            g2.fill(new Ellipse2D.Double(cx - radius + i * 0.5, cy - radius + i,
                    radius * 2, radius * 2));
        }
        Shape bowl = new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2);
        g2.setPaint(new GradientPaint(0, (float) (cy - radius),
                FColors.lighten(chamberColor, 0.08f),
                0, (float) (cy + radius), FColors.darken(chamberColor, 0.30f)));
        g2.fill(bowl);

        // Innenschatten der Kammerwand
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx, cy), (float) radius,
                new float[]{0.72f, 1f},
                new Color[]{FColors.withAlpha(Color.BLACK, 0f),
                            FColors.withAlpha(Color.BLACK, 0.55f)}));
        g2.fill(bowl);
    }

    /** Rotor samt Bechern, bei Drehzahl mehrfach als Bewegungsunschärfe. */
    private void paintRotorStack(Graphics2D g2) {
        double speed = clamp(rpm / Math.max(1, model == null ? 5000 : model.getMaxRpm()), 0, 1);
        int ghosts = (motionBlur && speed > 0.02)
                ? Math.max(1, (int) Math.round(blurGhosts * speed)) : 0;

        for (int k = ghosts; k >= 1; k--) {
            double off = -k * blurSpread * speed;
            float a = (float) (0.30 * (1.0 - k / (double) (ghosts + 1)));
            paintRotor(g2, rotorAngle + off, a, false);
        }
        paintRotor(g2, rotorAngle, (float) (1.0 - 0.35 * speed), true);
    }

    private void paintRotor(Graphics2D g2, double spin, float alpha, boolean sharp) {
        if (alpha <= 0.02f) return;
        int n = bucketCount();

        // Rotorscheibe
        double rd = tubeStart() + tubeLength() * foreshorten() * 0.45;
        g2.setColor(FColors.withAlpha(rotorColor, alpha * 0.95f));
        g2.fill(new Ellipse2D.Double(cx - rd, cy - rd, rd * 2, rd * 2));
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(rotorRimColor, alpha * 0.7f));
        g2.draw(new Ellipse2D.Double(cx - rd, cy - rd, rd * 2, rd * 2));

        // Speichen: machen die Drehung sichtbar
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(1.5f, (float) (radius * 0.018)),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(rotorRimColor, alpha * 0.35f));
        for (int i = 0; i < n; i++) {
            double a = bucketAngle(i, spin) + Math.PI / n;
            g2.draw(new Line2D.Double(cx + Math.cos(a) * radius * 0.20,
                    cy + Math.sin(a) * radius * 0.20,
                    cx + Math.cos(a) * rd * 0.94,
                    cy + Math.sin(a) * rd * 0.94));
        }
        g2.setStroke(os);

        for (int i = 0; i < n; i++) {
            paintBucket(g2, i, bucketAngle(i, spin), alpha, sharp);
        }
    }

    private void paintBucket(Graphics2D g2, int index, double angle,
                             float alpha, boolean sharp) {
        FSample s = sampleAt(index);
        double r0 = tubeStart();
        double len = tubeLength() * foreshorten();
        double w = tubeWidth();

        Graphics2D gt = (Graphics2D) g2.create();
        try {
            gt.translate(cx, cy);
            gt.rotate(angle);

            RoundRectangle2D tube = new RoundRectangle2D.Double(
                    r0, -w / 2, len, w, tubeArc, tubeArc);

            // Becherhalter
            gt.setColor(FColors.withAlpha(FColors.darken(rotorColor, 0.35f), alpha));
            gt.fill(new RoundRectangle2D.Double(r0 - 4, -w / 2 - 3, len + 8, w + 6,
                    tubeArc + 3, tubeArc + 3));

            if (s == null) {
                gt.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                gt.setColor(FColors.withAlpha(tubeRimColor, alpha * 0.35f));
                gt.draw(tube);
                return;
            }

            // Inhalt: Verlauf vom inneren zum äußeren Ende
            double fx0 = r0 + len * fillGap;
            double fx1 = r0 + len - 2;
            if (fx1 - fx0 > 2) {
                float[] fr = new float[20];
                Color[] cs = new Color[20];
                buildProfile(s, separation, fr, cs, alpha);
                Shape oc = gt.getClip();
                gt.clip(tube);
                gt.setPaint(new LinearGradientPaint(
                        new Point2D.Double(fx0, 0), new Point2D.Double(fx1, 0), fr, cs));
                gt.fill(new Rectangle2D.Double(fx0, -w / 2, fx1 - fx0, w));

                // Meniskus am inneren Ende
                gt.setColor(FColors.withAlpha(Color.WHITE, alpha * 0.25f));
                gt.fill(new Rectangle2D.Double(fx0 - 1, -w / 2, 2, w));
                gt.setClip(oc);
            }

            // Glas
            gt.setColor(FColors.withAlpha(tubeGlassColor, alpha));
            gt.fill(tube);
            if (glassEffects) {
                gt.setColor(FColors.withAlpha(glassHighlight, alpha * 0.20f));
                gt.fill(new RoundRectangle2D.Double(r0 + 1, -w / 2 + 1, len - 2, w * 0.26,
                        tubeArc, tubeArc));
            }
            boolean hot = (index == hoverBucket || index == selBucket);
            gt.setStroke(new BasicStroke(hot && sharp ? 2f : 1.2f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            gt.setColor(FColors.withAlpha(hot ? selectionColor : tubeRimColor,
                    alpha * (hot ? 0.95f : 0.75f)));
            gt.draw(tube);

            // Deckelkappe am inneren Ende
            Color cap = s.getColor() != null ? s.getColor() : palette.getAccent();
            gt.setColor(FColors.withAlpha(cap, alpha * 0.9f));
            gt.fill(new RoundRectangle2D.Double(r0 - 2, -w / 2 - 1, 6, w + 2, 3, 3));

            // Beschriftung am äußeren Ende, aufrecht gedreht und nur im Stand lesbar
            if (labelsVisible && sharp && rpm < 200) {
                Graphics2D gl = (Graphics2D) gt.create();
                try {
                    gl.translate(r0 + len + 9, 0);
                    gl.rotate(-angle);
                    gl.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION)
                            .deriveFont(10f));
                    FontMetrics fm = gl.getFontMetrics();
                    String t = s.getLabel().length() == 0
                            ? String.valueOf(index + 1) : s.getLabel();
                    int lw = fm.stringWidth(t);
                    float fade = (float) (1.0 - clamp(rpm / 200.0, 0, 1));
                    gl.setColor(FColors.withAlpha(Color.BLACK, alpha * fade * 0.55f));
                    gl.drawString(t, -lw / 2f + 0.7f, fm.getAscent() * 0.36f + 0.7f);
                    gl.setColor(FColors.withAlpha(
                            index == selBucket ? selectionColor : labelColor,
                            alpha * fade * 0.9f));
                    gl.drawString(t, -lw / 2f, fm.getAscent() * 0.36f);
                } finally {
                    gl.dispose();
                }
            }
        } finally {
            gt.dispose();
        }
    }

    /**
     * Baut das Farbprofil eines Röhrchens: bei {@code sep = 0} verschmieren die
     * Phasen zu einer trüben Mischung, bei {@code sep = 1} stehen sie als klare
     * Banden übereinander &mdash; schwer außen, leicht innen.
     */
    private void buildProfile(FSample s, double sep, float[] fr, Color[] cs, float alpha) {
        List<FFraction> byDensity = s.getFractionsByDensity();
        int m = byDensity.size();
        int n = fr.length;

        if (m == 0) {
            Color c = FColors.withAlpha(palette.ramp(0.5), alpha);
            for (int i = 0; i < n; i++) {
                fr[i] = i / (float) (n - 1);
                if (i > 0 && fr[i] <= fr[i - 1]) fr[i] = fr[i - 1] + 1e-4f;
                cs[i] = c;
            }
            return;
        }

        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int i = 0; i < m; i++) {
            double d = byDensity.get(i).getDensity();
            if (d < lo) lo = d;
            if (d > hi) hi = d;
        }

        double total = 0;
        for (int i = 0; i < m; i++) total += byDensity.get(i).getShare();
        if (total <= 0) total = 1;

        // Bandmitten: schwerste Phase liegt außen (u = 1)
        double[] center = new double[m];
        double[] width  = new double[m];
        double cum = 0;
        for (int i = 0; i < m; i++) {
            double share = byDensity.get(i).getShare() / total;
            center[i] = 1.0 - (cum + share / 2.0);
            width[i]  = share;
            cum += share;
        }

        double blur = (1.0 - clamp(sep, 0, 1)) * 0.85;
        for (int i = 0; i < n; i++) {
            double u = i / (double) (n - 1);
            fr[i] = (float) u;
            if (i > 0 && fr[i] <= fr[i - 1]) fr[i] = fr[i - 1] + 1e-4f;

            double wr = 0, wg = 0, wb = 0, ws = 0;
            for (int k = 0; k < m; k++) {
                FFraction f = byDensity.get(k);
                double sigma = Math.max(0.02, width[k] * 0.55) + blur;
                double d = (u - center[k]) / sigma;
                double wgt = Math.exp(-d * d) * Math.max(0.05, width[k]);
                Color c = f.getColor() != null ? f.getColor()
                        : palette.colorFor(f.getDensity(), lo, hi);
                wr += c.getRed() * wgt;
                wg += c.getGreen() * wgt;
                wb += c.getBlue() * wgt;
                ws += wgt;
            }
            if (ws <= 0) ws = 1;
            cs[i] = FColors.withAlpha(new Color(
                    clampInt((int) Math.round(wr / ws), 0, 255),
                    clampInt((int) Math.round(wg / ws), 0, 255),
                    clampInt((int) Math.round(wb / ws), 0, 255)), alpha);
        }
    }

    private void paintHub(Graphics2D g2) {
        double hr = radius * hubRatio;
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx - hr * 0.3, cy - hr * 0.3), (float) (hr * 1.6),
                new float[]{0f, 1f},
                new Color[]{FColors.lighten(hubColor, 0.35f), FColors.darken(hubColor, 0.35f)}));
        g2.fill(new Ellipse2D.Double(cx - hr, cy - hr, hr * 2, hr * 2));
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(rotorRimColor, 0.8f));
        g2.draw(new Ellipse2D.Double(cx - hr, cy - hr, hr * 2, hr * 2));

        // Mutter in der Mitte, dreht mit
        double nr = hr * 0.45;
        Graphics2D gn = (Graphics2D) g2.create();
        try {
            gn.translate(cx, cy);
            gn.rotate(rotorAngle);
            gn.setColor(FColors.darken(hubColor, 0.5f));
            java.awt.geom.Path2D.Double hex = new java.awt.geom.Path2D.Double();
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                double x = Math.cos(a) * nr, y = Math.sin(a) * nr;
                if (i == 0) hex.moveTo(x, y); else hex.lineTo(x, y);
            }
            hex.closePath();
            gn.fill(hex);
            gn.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            gn.setColor(FColors.withAlpha(glassHighlight, 0.35f));
            gn.draw(hex);
        } finally {
            gn.dispose();
        }
    }

    private void paintLid(Graphics2D g2) {
        double a = clamp(lidAnim, 0, 1);
        double drop = (1 - a) * radius * 1.7;
        double ly = cy - drop;

        Shape lid = new Ellipse2D.Double(cx - radius, ly - radius, radius * 2, radius * 2);
        g2.setColor(FColors.withAlpha(lidColor, (float) (a * 0.9)));
        g2.fill(lid);

        if (glassEffects) {
            Shape oc = g2.getClip();
            g2.clip(lid);
            g2.setPaint(new GradientPaint(
                    (float) (cx - radius), 0, FColors.withAlpha(glassHighlight, (float) (0.16 * a)),
                    (float) (cx - radius * 0.1), 0, FColors.withAlpha(glassHighlight, 0f)));
            g2.fill(lid);
            Stroke os = g2.getStroke();
            g2.setStroke(new BasicStroke((float) Math.max(6, radius * 0.06),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(glassHighlight, (float) (0.10 * a)));
            g2.draw(new Line2D.Double(cx - radius * 0.7, ly + radius * 0.55,
                    cx - radius * 0.1, ly - radius * 0.6));
            g2.setStroke(os);
            g2.setClip(oc);
        }

        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(lidRimColor, (float) a));
        g2.draw(lid);

        // Riegel oben: rastet ein, wenn der Deckel sitzt
        double lw = radius * 0.26, lh = radius * 0.10;
        double lx = cx - lw / 2;
        double lyy = ly - radius - lh * 0.5;
        g2.setColor(FColors.withAlpha(FColors.darken(hubColor, 0.2f), (float) a));
        g2.fill(new RoundRectangle2D.Double(lx, lyy, lw, lh, 4, 4));
        g2.setColor(FColors.withAlpha(a > 0.98 ? selectionColor : lidRimColor, (float) a));
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new RoundRectangle2D.Double(lx, lyy, lw, lh, 4, 4));
    }

    private void paintChamberRim(Graphics2D g2) {
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(chamberRimColor);
        g2.draw(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2));
    }

    private void paintReadout(Graphics2D g2) {
        Font big = FTheme.getInstance().getFont(FFontRole.TITLE);
        Font sm  = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);

        String rpmText = String.valueOf(Math.round(rpm));
        String rcfText = Math.round(getRcf()) + " × g";
        String swing   = Math.round(getSwingDegrees()) + "°";

        g2.setFont(big);
        FontMetrics bm = g2.getFontMetrics();
        g2.setFont(sm);
        FontMetrics smm = g2.getFontMetrics();

        int w = Math.max(bm.stringWidth(rpmText) + 34,
                smm.stringWidth(rcfText) + 24) + 16;
        int h = bm.getHeight() + smm.getHeight() + 14;
        int x = chamberX + 4;
        int y = chamberY + 4;

        g2.setColor(new Color(0x0E, 0x16, 0x20, 210));
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(chamberRimColor, 0.5f));
        g2.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10));

        g2.setFont(big);
        g2.setColor(readoutColor);
        g2.drawString(rpmText, x + 10, y + 6 + bm.getAscent());
        g2.setFont(sm);
        g2.setColor(FColors.withAlpha(statusColor, 0.9f));
        g2.drawString("min⁻¹", x + 12 + bm.stringWidth(rpmText), y + 6 + bm.getAscent());
        g2.drawString(rcfText + "   ·   " + swing,
                x + 10, y + 6 + bm.getHeight() + smm.getAscent());
    }

    private void paintWarning(Graphics2D g2) {
        if (imbalance <= imbalanceLimit) return;
        double pulse = 0.5 + 0.5 * Math.sin(frame * 0.18);
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(warningColor, (float) (0.35 + 0.45 * pulse)));
        g2.draw(new Ellipse2D.Double(cx - radius + 3, cy - radius + 3,
                radius * 2 - 6, radius * 2 - 6));
        g2.setStroke(os);

        Font f = FTheme.getInstance().getFont(FFontRole.LABEL);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        String t = "UNWUCHT " + Math.round(imbalance * 100) + " %"
                + (safetyLock ? "  ·  Drehzahl begrenzt" : "");
        int tw = fm.stringWidth(t);
        double bx = cx - tw / 2.0 - 10;
        double by = cy + radius - fm.getHeight() - 14;
        g2.setColor(new Color(0x1A, 0x06, 0x0C, 225));
        g2.fill(new RoundRectangle2D.Double(bx, by, tw + 20, fm.getHeight() + 6, 8, 8));
        g2.setColor(FColors.withAlpha(warningColor, (float) (0.6 + 0.4 * pulse)));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(bx, by, tw + 20, fm.getHeight() + 6, 8, 8));
        g2.setColor(warningColor);
        g2.drawString(t, (float) (bx + 10), (float) (by + 3 + fm.getAscent()));
    }

    /** Vergrößertes Röhrchen der gewählten Probe mit beschrifteten Banden. */
    private void paintInspector(Graphics2D g2) {
        int idx = hoverBucket >= 0 ? hoverBucket : selBucket;
        FSample s = sampleAt(idx);

        Font capF = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        Font labF = FTheme.getInstance().getFont(FFontRole.LABEL);

        g2.setFont(capF);
        FontMetrics cfm = g2.getFontMetrics();

        int tw = Math.min(44, inspW - 78);
        int tx = inspX + 4;
        int ty = inspY + 26;
        int th = Math.max(40, inspH - 56);
        if (tw < 12) return;

        g2.setFont(labF);
        FontMetrics lfm = g2.getFontMetrics();
        g2.setColor(FColors.withAlpha(labelColor, 0.9f));
        String head = s == null ? "kein Becher" : s.getLabel();
        g2.drawString(clipText(head, lfm, inspW - 6), inspX + 4, inspY + lfm.getAscent() + 2);

        RoundRectangle2D tube = new RoundRectangle2D.Double(tx, ty, tw, th, 10, 10);

        g2.setColor(FColors.darken(rotorColor, 0.3f));
        g2.fill(new RoundRectangle2D.Double(tx - 3, ty - 3, tw + 6, th + 6, 12, 12));

        if (s != null) {
            float[] fr = new float[20];
            Color[] cs = new Color[20];
            buildProfile(s, separation, fr, cs, 1f);
            // im Inspektor liegt schwer unten: u = 1 unten
            Shape oc = g2.getClip();
            g2.clip(tube);
            g2.setPaint(new LinearGradientPaint(
                    new Point2D.Double(0, ty + th * fillGap),
                    new Point2D.Double(0, ty + th), fr, cs));
            g2.fill(new Rectangle2D.Double(tx, ty + th * fillGap, tw, th * (1 - fillGap)));
            g2.setClip(oc);

            // Bandbeschriftung
            List<FFraction> byDensity = s.getFractionsByDensity();
            double total = 0;
            for (int i = 0; i < byDensity.size(); i++) total += byDensity.get(i).getShare();
            if (total <= 0) total = 1;
            double cum = 0;
            g2.setFont(capF);
            for (int i = 0; i < byDensity.size(); i++) {
                FFraction f = byDensity.get(i);
                double share = f.getShare() / total;
                double centerU = 1.0 - (cum + share / 2.0);
                cum += share;
                double yy = ty + th * fillGap + th * (1 - fillGap) * centerU;

                double lineAlpha = 0.25 + 0.75 * clamp(separation, 0, 1);
                g2.setStroke(new BasicStroke(1f));
                g2.setColor(FColors.withAlpha(labelColor, (float) (0.45 * lineAlpha)));
                g2.draw(new Line2D.Double(tx + tw, yy, tx + tw + 8, yy));

                String t1 = clipText(f.getLabel(), cfm, inspW - tw - 18);
                String t2 = String.format("%.3f g/cm³  ·  %d %%",
                        Double.valueOf(f.getDensity()),
                        Integer.valueOf((int) Math.round(share * 100)));
                g2.setColor(FColors.withAlpha(labelColor, (float) lineAlpha));
                g2.drawString(t1, tx + tw + 11, (float) (yy + cfm.getAscent() * 0.35 - 5));
                g2.setColor(FColors.withAlpha(statusColor, (float) lineAlpha));
                g2.drawString(clipText(t2, cfm, inspW - tw - 18),
                        tx + tw + 11, (float) (yy + cfm.getAscent() * 0.35 + 7));
            }
        }

        if (glassEffects) {
            g2.setColor(FColors.withAlpha(glassHighlight, 0.16f));
            g2.fill(new RoundRectangle2D.Double(tx + 2, ty + 2, tw * 0.28, th - 4, 6, 6));
        }
        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(idx == selBucket && idx >= 0 ? selectionColor : tubeRimColor);
        g2.draw(tube);

        g2.setFont(capF);
        g2.setColor(FColors.withAlpha(statusColor, 0.8f));
        String foot = "Trennung " + Math.round(separation * 100) + " %";
        g2.drawString(foot, inspX + 4, inspY + inspH - 4);
    }

    private void paintStatus(Graphics2D g2) {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int y = getHeight() - padding - (statusHeight - fm.getAscent()) / 2;

        StringBuilder sb = new StringBuilder();
        sb.append(model == null || model.getRotorName() == null ? "—" : model.getRotorName());
        sb.append("  ·  ").append(rotorType.getDisplayName());
        sb.append("  ·  ").append(phase.getDisplayName());
        sb.append("  ·  Trennung ").append(Math.round(separation * 100)).append(" %");
        if (phase == FRotorPhase.SPINNING) {
            sb.append("  ·  ").append(String.format("%.1f s",
                    Double.valueOf(runTicks / 60.0)));
        }
        g2.setColor(FColors.withAlpha(statusColor, 0.85f));
        g2.drawString(sb.toString(), padding, y);

        String right = Math.round(rpm) + " min⁻¹  ·  " + Math.round(getRcf()) + " × g";
        int rw = fm.stringWidth(right);
        g2.setColor(FColors.withAlpha(imbalance > imbalanceLimit ? warningColor : labelColor,
                0.9f));
        g2.drawString(right, getWidth() - padding - rw, y);
    }

    private void paintPopup(Graphics2D g2) {
        if (popupAnim < 0.02 || hoverBucket < 0) return;
        FSample s = sampleAt(hoverBucket);

        double a = bucketAngle(hoverBucket, rotorAngle);
        double r = tubeStart() + tubeLength() * foreshorten() * 0.6;
        double px = cx + Math.cos(a) * r;
        double py = cy + Math.sin(a) * r;

        Font tf = FTheme.getInstance().getFont(FFontRole.LABEL);
        Font lf = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10.5f);

        if (s == null) {
            String[] lines = { "leerer Becher", "Platz " + (hoverBucket + 1), null, null };
            popup.paint(g2, px, py, getWidth(), getHeight(), "Becher " + (hoverBucket + 1),
                    lines, null, palette.getAccent(), (float) popupAnim, tf, lf);
            return;
        }

        List<FFraction> byDensity = s.getFractionsByDensity();
        int m = Math.min(5, byDensity.size());
        String[] lines = new String[m + 3];
        Color[] sw = new Color[m + 3];

        lines[0] = String.format("%.1f g  ·  %s", Double.valueOf(s.getMass()),
                "Platz " + (hoverBucket + 1));
        lines[1] = Math.round(getRcf()) + " × g  ·  " + Math.round(rpm) + " min⁻¹";
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int i = 0; i < byDensity.size(); i++) {
            double d = byDensity.get(i).getDensity();
            if (d < lo) lo = d;
            if (d > hi) hi = d;
        }
        for (int i = 0; i < m; i++) {
            FFraction fr = byDensity.get(i);
            lines[2 + i] = String.format("%s  %.3f g/cm³  %d %%",
                    fr.getLabel(), Double.valueOf(fr.getDensity()),
                    Integer.valueOf((int) Math.round(fr.getShare() * 100)));
            sw[2 + i] = fr.getColor() != null ? fr.getColor()
                    : palette.colorFor(fr.getDensity(), lo, hi);
        }
        lines[m + 2] = s.getAnnotation();

        Color accent = s.getColor() != null ? s.getColor() : palette.getAccent();
        popup.paint(g2, px, py, getWidth(), getHeight(),
                s.getLabel().length() == 0 ? "Becher " + (hoverBucket + 1) : s.getLabel(),
                lines, sw, accent, (float) popupAnim, tf, lf);
    }

    private String clipText(String t, FontMetrics fm, int maxW) {
        if (t == null) return "";
        if (maxW <= 8 || fm.stringWidth(t) <= maxW) return t;
        String e = "…";
        int i = t.length();
        while (i > 1 && fm.stringWidth(t.substring(0, i) + e) > maxW) i--;
        return t.substring(0, Math.max(1, i)) + e;
    }

    // ============================================================ Properties

    public Color getChamberColor() { return chamberColor; }
    public void setChamberColor(Color c) { this.chamberColor = c; repaint(); }

    public Color getChamberRimColor() { return chamberRimColor; }
    public void setChamberRimColor(Color c) { this.chamberRimColor = c; repaint(); }

    public Color getRotorColor() { return rotorColor; }
    public void setRotorColor(Color c) { this.rotorColor = c; repaint(); }

    public Color getRotorRimColor() { return rotorRimColor; }
    public void setRotorRimColor(Color c) { this.rotorRimColor = c; repaint(); }

    public Color getHubColor() { return hubColor; }
    public void setHubColor(Color c) { this.hubColor = c; repaint(); }

    public Color getTubeGlassColor() { return tubeGlassColor; }
    public void setTubeGlassColor(Color c) { this.tubeGlassColor = c; repaint(); }

    public Color getTubeRimColor() { return tubeRimColor; }
    public void setTubeRimColor(Color c) { this.tubeRimColor = c; repaint(); }

    public Color getLidColor() { return lidColor; }
    public void setLidColor(Color c) { this.lidColor = c; repaint(); }

    public Color getLidRimColor() { return lidRimColor; }
    public void setLidRimColor(Color c) { this.lidRimColor = c; repaint(); }

    public Color getLabelColor() { return labelColor; }
    public void setLabelColor(Color c) { this.labelColor = c; repaint(); }

    public Color getReadoutColor() { return readoutColor; }
    public void setReadoutColor(Color c) { this.readoutColor = c; repaint(); }

    public Color getStatusColor() { return statusColor; }
    public void setStatusColor(Color c) { this.statusColor = c; repaint(); }

    public Color getSelectionColor() { return selectionColor; }
    public void setSelectionColor(Color c) { this.selectionColor = c; repaint(); }

    public Color getWarningColor() { return warningColor; }
    public void setWarningColor(Color c) { this.warningColor = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public int getPadding() { return padding; }
    public void setPadding(int v) { this.padding = Math.max(0, v); revalidate(); repaint(); }

    public int getInspectorWidth() { return inspectorWidth; }
    public void setInspectorWidth(int v) {
        this.inspectorWidth = Math.max(60, v);
        revalidate();
        repaint();
    }

    public double getHubRatio() { return hubRatio; }
    public void setHubRatio(double v) { this.hubRatio = clamp(v, 0.02, 0.5); repaint(); }

    public double getTubeStartRatio() { return tubeStartRatio; }
    public void setTubeStartRatio(double v) { this.tubeStartRatio = clamp(v, 0.05, 0.8); repaint(); }

    public double getTubeLengthRatio() { return tubeLengthRatio; }
    public void setTubeLengthRatio(double v) { this.tubeLengthRatio = clamp(v, 0.05, 0.9); repaint(); }

    public double getTubeWidthRatio() { return tubeWidthRatio; }
    public void setTubeWidthRatio(double v) { this.tubeWidthRatio = clamp(v, 0.02, 0.4); repaint(); }

    public int getTubeArc() { return tubeArc; }
    public void setTubeArc(int v) { this.tubeArc = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.2f, v); repaint(); }

    /** Zieldrehzahl in Umdrehungen je Minute. */
    public double getTargetRpm() { return targetRpm; }
    public void setTargetRpm(double v) {
        this.targetRpm = Math.max(0, v);
        ensureRunning();
        repaint();
    }

    /** Hochlauframpe in min⁻¹ je Frame. */
    public double getAccelRate() { return accelRate; }
    public void setAccelRate(double v) { this.accelRate = clamp(v, 1, 5000); }

    /** Bremsrampe in min⁻¹ je Frame. */
    public double getBrakeRate() { return brakeRate; }
    public void setBrakeRate(double v) { this.brakeRate = clamp(v, 1, 5000); }

    /** Trenngeschwindigkeit je Frame bei voller Beschleunigung. */
    public double getSeparationRate() { return separationRate; }
    public void setSeparationRate(double v) { this.separationRate = clamp(v, 0.0001, 0.2); }

    /** Anteil des Röhrchens, der als Luftraum frei bleibt. */
    public double getFillGap() { return fillGap; }
    public void setFillGap(double v) { this.fillGap = clamp(v, 0, 0.5); repaint(); }

    /** Sichtbares Drehtempo je rad/s &mdash; echte Drehzahlen wären ein Blitzen. */
    public double getSpinScale() { return spinScale; }
    public void setSpinScale(double v) { this.spinScale = clamp(v, 0.00001, 0.05); }

    public int getBlurGhosts() { return blurGhosts; }
    public void setBlurGhosts(int v) { this.blurGhosts = Math.max(0, Math.min(24, v)); repaint(); }

    public double getBlurSpread() { return blurSpread; }
    public void setBlurSpread(double v) { this.blurSpread = clamp(v, 0.005, 1.0); repaint(); }

    /** Wie stark der Rotor bei Unwucht eiert, in Pixeln. */
    public double getWobbleAmount() { return wobbleAmount; }
    public void setWobbleAmount(double v) { this.wobbleAmount = clamp(v, 0, 40); }

    public double getLidSpeed() { return lidSpeed; }
    public void setLidSpeed(double v) { this.lidSpeed = clamp(v, 0.002, 1); }

    /** Ab welcher Unwucht gewarnt und (bei Verriegelung) gedrosselt wird. */
    public double getImbalanceLimit() { return imbalanceLimit; }
    public void setImbalanceLimit(double v) {
        this.imbalanceLimit = clamp(v, 0.001, 1);
        repaint();
    }

    public int getLoopPause() { return loopPause; }
    public void setLoopPause(int v) { this.loopPause = Math.max(0, v); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; ensureRunning(); repaint(); }

    /** Startet den Lauf automatisch, sobald die Komponente sichtbar wird. */
    public boolean isAutoRun() { return autoRun; }
    public void setAutoRun(boolean b) { this.autoRun = b; }

    public boolean isLoop() { return loop; }
    public void setLoop(boolean b) { this.loop = b; ensureRunning(); }

    /** Begrenzt die Drehzahl, solange die Unwucht zu groß ist. */
    public boolean isSafetyLock() { return safetyLock; }
    public void setSafetyLock(boolean b) { this.safetyLock = b; repaint(); }

    public boolean isMotionBlur() { return motionBlur; }
    public void setMotionBlur(boolean b) { this.motionBlur = b; repaint(); }

    public boolean isLidVisible() { return lidVisible; }
    public void setLidVisible(boolean b) { this.lidVisible = b; repaint(); }

    public boolean isChamberVisible() { return chamberVisible; }
    public void setChamberVisible(boolean b) { this.chamberVisible = b; repaint(); }

    /** Zeigt das gewählte Röhrchen vergrößert mit beschrifteten Banden. */
    public boolean isInspectorVisible() { return inspectorVisible; }
    public void setInspectorVisible(boolean b) {
        this.inspectorVisible = b;
        revalidate();
        repaint();
    }

    public boolean isReadoutVisible() { return readoutVisible; }
    public void setReadoutVisible(boolean b) { this.readoutVisible = b; repaint(); }

    public boolean isStatusVisible() { return statusVisible; }
    public void setStatusVisible(boolean b) { this.statusVisible = b; revalidate(); repaint(); }

    public boolean isLabelsVisible() { return labelsVisible; }
    public void setLabelsVisible(boolean b) { this.labelsVisible = b; repaint(); }

    public boolean isGlassEffects() { return glassEffects; }
    public void setGlassEffects(boolean b) { this.glassEffects = b; repaint(); }

    public boolean isInteractive() { return interactive; }
    public void setInteractive(boolean b) {
        this.interactive = b;
        if (!b) { hoverBucket = -1; setCursor(Cursor.getDefaultCursor()); }
        repaint();
    }

    public FRotorType getRotorType() { return rotorType; }
    public void setRotorType(FRotorType t) {
        this.rotorType = t == null ? FRotorType.SWING_OUT : t;
        repaint();
    }

    public FCentrifugePalette getPalette() { return palette; }
    public void setPalette(FCentrifugePalette p) {
        this.palette = p == null ? FCentrifugePalette.F_STYLE : p;
        repaint();
    }

    /** Zugriff auf das Popup-Preset (Farben, Abstände). */
    public FTubePopup getPopup() { return popup; }

    // ============================================================= Listener

    public void addCentrifugeListener(FCentrifugeListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeCentrifugeListener(FCentrifugeListener l) {
        listeners.remove(l);
    }

    private void fireRunStarted() {
        for (FCentrifugeListener l : listeners) l.runStarted(this);
    }

    private void firePhaseChanged(FRotorPhase from, FRotorPhase to) {
        for (FCentrifugeListener l : listeners) l.phaseChanged(this, from, to);
    }

    private void fireRunFinished() {
        for (FCentrifugeListener l : listeners) l.runFinished(this);
    }

    private void fireSampleSelected(int bucket, FSample s) {
        for (FCentrifugeListener l : listeners) l.sampleSelected(this, bucket, s);
    }

    private void fireImbalance(double v) {
        for (FCentrifugeListener l : listeners) l.imbalanceDetected(this, v);
    }

    // =============================================================== Helfer

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static int clampInt(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
