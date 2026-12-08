package com.dan.fspectrometer;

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
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Spektrometer: weißes Licht fällt durch ein Prisma, fächert auf und landet als
 * Spektralband, in dem die <b>Linien</b> der Lichtquelle stehen.
 *
 * <p>Die Besonderheit gegenüber einem gewöhnlichen Diagramm: hier wird keine
 * Farbe gewählt. Jede Farbe folgt aus der Wellenlänge
 * ({@link FWavelength#toColor(double, double)}), und die Position auf dem Band
 * folgt der Dispersion von Kronglas nach Cauchy &mdash; Blau wird stärker
 * abgelenkt als Rot, das kurzwellige Ende ist darum gedehnt
 * ({@link #setPrismDispersion(double)}). Wer die Komponente für gewöhnliche
 * Daten braucht, schaltet über {@link FValueMapping} auf eine Abbildung von
 * Werten nach Nanometern um.</p>
 *
 * <p>Was animiert wird:</p>
 * <ul>
 *   <li><b>Scan</b> &mdash; das Band wird von links nach rechts belichtet, die
 *       Linien zünden nacheinander und blitzen im Moment des Zündens auf.</li>
 *   <li><b>Entladung</b> &mdash; jede Linie flackert leicht und eigenständig,
 *       wie eine echte Gasentladung ({@link #setFlickerAmount(double)}).</li>
 *   <li><b>Strahlengang</b> &mdash; ein Lichtstreifen läuft durch den Strahl,
 *       Staub treibt darin, das Prisma wirft farbige Kaustiken.</li>
 *   <li><b>Intensitätskurve</b> &mdash; wächst mit dem Scan mit, gefüllt mit
 *       den echten Spektralfarben.</li>
 *   <li><b>Messcursor</b> &mdash; folgt der Maus über dem Band und liest
 *       Wellenlänge, Photonenenergie und Frequenz ab.</li>
 * </ul>
 *
 * <pre>{@code
 * FSpectrometer s = new FSpectrometer(DefaultFSpectrometerModel.hydrogen());
 * FSpectrometerStyler.labBench().apply(s);
 * s.startScan();
 * }</pre>
 *
 * @author com.dan
 */
public class FSpectrometer extends JComponent {

    // ================================================================= Farben

    private Color housingColor    = new Color(0x0B, 0x10, 0x18);
    private Color bandBackColor   = new Color(0x03, 0x05, 0x09);
    private Color bandRimColor    = new Color(140, 200, 255, 150);
    private Color lampColor       = new Color(0xEA, 0xFB, 0xFF);
    private Color beamColor       = new Color(0xEA, 0xFB, 0xFF);
    private Color prismColor      = new Color(180, 220, 255, 46);
    private Color prismRimColor   = new Color(140, 200, 255, 170);
    private Color scaleColor      = new Color(140, 200, 255, 120);
    private Color scaleLabelColor = new Color(0x8F, 0xA9, 0xB6);
    private Color curveGridColor  = new Color(140, 200, 255, 30);
    private Color curveAxisColor  = new Color(140, 200, 255, 90);
    private Color curveLineColor  = new Color(0xEA, 0xFB, 0xFF);
    private Color cursorColor     = new Color(0xEA, 0xFB, 0xFF);
    private Color selectionColor  = new Color(0x00, 0xE0, 0xD4);
    private Color labelColor      = new Color(0xC8, 0xD8, 0xE6);
    private Color statusColor     = new Color(0x8F, 0xA9, 0xB6);
    private Color glassHighlight  = new Color(255, 255, 255, 110);
    private Color shadowColor     = new Color(0, 0, 0, 90);

    // ============================================================= Geometrie

    private int   padding      = 14;
    private int   headHeight   = 92;
    private int   bandHeight   = 84;
    private int   scaleHeight  = 24;
    private int   curveGap     = 8;
    private int   statusHeight = 18;
    private int   prismSize    = 62;
    private int   bandArc      = 10;
    private float rimStrokeWidth = 1.6f;

    // =============================================================== Optik

    private double minWavelength      = FWavelength.VISIBLE_MIN;
    private double maxWavelength      = FWavelength.VISIBLE_MAX;
    private double prismDispersion    = 0.55;
    private double lineSharpness      = 1.7;
    private double glowSpread         = 3.2;
    private double glowIntensity      = 0.55;
    private double continuumBrightness = 0.92;
    private double absorptionDepth    = 0.92;
    private double flickerAmount      = 0.10;
    private double driftAmount        = 0.0;
    private double curveHeadroom      = 0.92;

    // ============================================================= Animation

    private double scanSpeed   = 0.0090;
    private double igniteSpread = 0.75;
    private double igniteRamp  = 0.10;
    private double flashAmount = 0.90;
    private int    loopPause   = 90;

    // ================================================================= Flags

    private boolean animated          = true;
    private boolean autoScan          = true;
    private boolean loop              = false;
    private boolean glowEnabled       = true;
    private boolean glassEffects      = true;
    private boolean prismVisible      = true;
    private boolean beamVisible       = true;
    private boolean dustVisible       = true;
    private boolean bandVisible       = true;
    private boolean scaleVisible      = true;
    private boolean curveVisible      = true;
    private boolean curveFillVisible  = true;
    private boolean gridVisible       = true;
    private boolean statusVisible     = true;
    private boolean lineLabelsVisible = false;
    private boolean cursorVisible     = true;
    private boolean interactive       = true;

    private FSpectrumMode  mode    = FSpectrumMode.EMISSION;
    private FSpectrumTint  tint    = FSpectrumTint.TRUE_COLOR;
    private FValueMapping  mapping = FValueMapping.NANOMETERS;

    // ================================================================= Daten

    private FSpectrometerModel model;

    private final CopyOnWriteArrayList<FSpectrometerListener> listeners =
            new CopyOnWriteArrayList<FSpectrometerListener>();

    // =============================================================== Zustand

    private double  scanProgress;
    private boolean scanning;
    private boolean scanFired;
    private boolean startPending;
    private int     loopWait;
    private int     frame;

    private double popupAnim;
    private int    hoverIndex = -1;
    private int    selIndex   = -1;
    private double cursorNm   = Double.NaN;
    private boolean cursorSet;

    private double[] dustX, dustY, dustSpeed, dustLife;

    private final FGlowBuffer glow = new FGlowBuffer();
    private final FLinePopup popup = new FLinePopup();
    private final Random rnd = new Random(20260730L);
    private final ModelBridge bridge = new ModelBridge();

    // gecachte Geometrie
    private int headY, headH;
    private int bandX, bandY, bandW, bandH;
    private int scaleY, scaleH;
    private int curveY, curveH;
    private double prismCx, prismApexY, prismBaseY, prismHalf;
    private double exitX, exitY, lampX, lampY, entryX, entryY;
    private boolean curveDrawn;

    private Timer timer;

    // ================================================================ Aufbau

    public FSpectrometer() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        setPreferredSize(new Dimension(640, 420));
        seedDust();
        setModel(DefaultFSpectrometerModel.sample());
        installInput();
    }

    public FSpectrometer(FSpectrometerModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }

            @Override public void mouseExited(MouseEvent e) {
                if (hoverIndex >= 0 || cursorSet) {
                    hoverIndex = -1;
                    cursorSet = false;
                    setCursor(Cursor.getDefaultCursor());
                    ensureRunning();
                    repaint();
                }
            }

            @Override public void mousePressed(MouseEvent e) {
                if (!interactive) return;
                updateHover(e.getX(), e.getY());
                if (hoverIndex >= 0) {
                    select(hoverIndex);
                } else if (selIndex >= 0) {
                    clearSelection();
                }
            }

            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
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
        if (autoScan && !scanning && scanProgress <= 0) startPending = true;
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FSpectrometerModel getModel() { return model; }

    public void setModel(FSpectrometerModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        hoverIndex = selIndex = -1;
        if (autoScan) {
            resetScan();
            startPending = true;
        }
        ensureRunning();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if (autoScan && "structure".equals(evt.getPropertyName())) {
                resetScan();
                startPending = true;
            }
            ensureRunning();
            repaint();
        }
    }

    private int lineCount() { return model == null ? 0 : model.getLineCount(); }

    private FSpectralLine lineAt(int i) {
        if (model == null || i < 0 || i >= model.getLineCount()) return null;
        return model.getLine(i);
    }

    /** Wellenlänge einer Linie in Nanometern, nach {@link FValueMapping}. */
    public double wavelengthOf(FSpectralLine line) {
        if (line == null) return 0;
        if (mapping == FValueMapping.NANOMETERS) return line.getWavelength();
        double lo = model == null ? 0 : model.getMinimum();
        double hi = model == null ? 1 : model.getMaximum();
        return mapping.toNanometers(line.getWavelength(), lo, hi,
                minWavelength, maxWavelength);
    }

    // ================================================================= Scan

    /** Startet den Scan: das Band wird belichtet, die Linien zünden nacheinander. */
    public void startScan() {
        scanProgress = 0;
        scanning = true;
        scanFired = false;
        loopWait = 0;
        startPending = false;
        fireScanStarted();
        ensureRunning();
        repaint();
    }

    /** Setzt auf den unbelichteten Ausgangszustand zurück. */
    public void resetScan() {
        scanProgress = 0;
        scanning = false;
        scanFired = false;
        loopWait = 0;
        repaint();
    }

    /** Springt ohne Animation ans Ende: das ganze Spektrum steht. */
    public void finishScan() {
        scanProgress = 1;
        scanning = false;
        if (!scanFired) {
            scanFired = true;
            fireScanFinished();
        }
        repaint();
    }

    /** Fortschritt der Belichtung 0.0&ndash;1.0 &mdash; auch von Hand setzbar. */
    public double getScanProgress() { return scanProgress; }

    public void setScanProgress(double p) {
        double v = clamp(p, 0, 1);
        if (Math.abs(v - scanProgress) < 1e-9) return;
        scanProgress = v;
        scanning = v < 1;
        repaint();
    }

    /** {@code true}, solange die Belichtung läuft. */
    public boolean isScanning() { return scanning; }

    // ============================================================= Auswahl

    public void select(int index) {
        FSpectralLine l = lineAt(index);
        selIndex = l == null ? -1 : index;
        fireLineSelected(selIndex, l);
        repaint();
    }

    public void clearSelection() {
        if (selIndex < 0) return;
        selIndex = -1;
        fireLineSelected(-1, null);
        repaint();
    }

    public int getSelectedIndex() { return selIndex; }

    public FSpectralLine getSelectedLine() { return lineAt(selIndex); }

    /** Wellenlänge unter dem Messcursor, {@code NaN} wenn keiner gesetzt ist. */
    public double getCursorWavelength() { return cursorSet ? cursorNm : Double.NaN; }

    public void setCursorWavelength(double nm) {
        cursorNm = nm;
        cursorSet = !Double.isNaN(nm);
        if (cursorSet) fireCursorMoved(nm);
        repaint();
    }

    public void clearCursor() {
        cursorSet = false;
        repaint();
    }

    /** Wellenlänge an einer Bildschirm-x-Position. */
    public double getWavelengthAt(int x) {
        if (bandW <= 0) return Double.NaN;
        return nmForU((x - bandX) / (double) bandW);
    }

    // ============================================================ Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (startPending || scanning) return true;
        if (animated) return true;
        return Math.abs(popupAnim - (hoverIndex >= 0 ? 1 : 0)) > 0.01;
    }

    private void tick() {
        frame++;
        if (startPending && getWidth() > 0) startScan();

        if (scanning) {
            scanProgress += scanSpeed;
            if (scanProgress >= 1) {
                scanProgress = 1;
                scanning = false;
                scanFired = true;
                fireScanFinished();
            }
        } else if (loop && scanProgress >= 1) {
            if (++loopWait > loopPause) startScan();
        }

        popupAnim += ((hoverIndex >= 0 ? 1.0 : 0.0) - popupAnim) * 0.22;
        if (dustVisible && beamVisible && prismVisible) updateDust();

        repaint();
        if (!needsAnimation() && timer != null) timer.stop();
    }

    private void seedDust() {
        int n = 34;
        dustX = new double[n];
        dustY = new double[n];
        dustSpeed = new double[n];
        dustLife = new double[n];
        for (int i = 0; i < n; i++) {
            dustX[i] = rnd.nextDouble();
            dustY[i] = rnd.nextDouble() * 2 - 1;
            dustSpeed[i] = 0.0016 + rnd.nextDouble() * 0.0055;
            dustLife[i] = rnd.nextDouble();
        }
    }

    private void updateDust() {
        for (int i = 0; i < dustX.length; i++) {
            dustX[i] += dustSpeed[i];
            dustLife[i] += 0.012;
            if (dustX[i] > 1) {
                dustX[i] = 0;
                dustY[i] = rnd.nextDouble() * 2 - 1;
                dustSpeed[i] = 0.0016 + rnd.nextDouble() * 0.0055;
            }
        }
    }

    // ============================================================ Geometrie

    private void layoutGeometry() {
        int w = getWidth(), h = getHeight();
        int top = padding;
        int bottom = h - padding - (statusVisible ? statusHeight : 0);

        headH = prismVisible ? headHeight : 0;
        headY = top;

        bandX = padding;
        bandW = w - 2 * padding;
        bandY = top + headH;

        int rest = bottom - bandY;
        scaleH = scaleVisible ? scaleHeight : 0;

        if (curveVisible && rest > bandHeight + scaleH + curveGap + 40) {
            bandH = bandHeight;
        } else if (curveVisible) {
            bandH = Math.max(20, (int) ((rest - scaleH - curveGap) * 0.45));
        } else {
            bandH = Math.max(20, rest - scaleH);
        }

        scaleY = bandY + bandH;
        curveY = scaleY + scaleH + curveGap;
        curveH = bottom - curveY;
        curveDrawn = curveVisible && curveH >= 34;
        if (!curveDrawn && curveVisible) {
            bandH = Math.max(20, bottom - bandY - scaleH);
            scaleY = bandY + bandH;
            curveY = scaleY + scaleH;
            curveH = 0;
        }

        // Prisma und Lampe im Kopfbereich
        double ph = prismSize * 0.866;
        prismCx = bandX + Math.max(70.0, headH * 0.95);
        prismApexY = headY + Math.max(4.0, (headH - ph) * 0.35);
        prismBaseY = prismApexY + ph;
        prismHalf = prismSize * 0.5;

        // Eintritt auf der linken Flanke, Austritt auf der rechten
        entryX = prismCx - prismHalf * 0.5;
        entryY = (prismApexY + prismBaseY) * 0.5;
        exitX = prismCx + prismHalf * 0.5;
        exitY = (prismApexY + prismBaseY) * 0.52;

        lampX = bandX + 14;
        lampY = entryY;
    }

    private boolean geometryValid() {
        return bandW > 80 && bandH > 16;
    }

    /** Normierte Position einer Wellenlänge auf dem Band, 0..1. */
    private double uForNm(double nm) {
        double lo = minWavelength, hi = maxWavelength;
        if (Math.abs(hi - lo) < 1e-9) return 0.5;
        double uLin = (nm - lo) / (hi - lo);
        if (prismDispersion <= 0.001) return uLin;
        double nLo = FWavelength.refractiveIndex(lo);
        double nHi = FWavelength.refractiveIndex(hi);
        double den = nLo - nHi;
        if (Math.abs(den) < 1e-9) return uLin;
        double uP = (nLo - FWavelength.refractiveIndex(nm)) / den;
        return uLin + (uP - uLin) * clamp(prismDispersion, 0, 1);
    }

    /** Umkehrung von {@link #uForNm(double)} &mdash; monoton, daher Bisektion. */
    private double nmForU(double u) {
        double lo = minWavelength, hi = maxWavelength;
        for (int i = 0; i < 30; i++) {
            double mid = (lo + hi) * 0.5;
            if (uForNm(mid) < u) lo = mid; else hi = mid;
        }
        return (lo + hi) * 0.5;
    }

    private double xForNm(double nm) {
        return bandX + uForNm(nm) * bandW + drift();
    }

    private double drift() {
        if (driftAmount <= 0) return 0;
        return Math.sin(frame * 0.021) * driftAmount;
    }

    private double sigmaOf(FSpectralLine l) {
        return Math.max(0.6, lineSharpness * l.getWidth());
    }

    /** Zündgrad einer Linie 0..1 &mdash; die Linien kommen von links nach rechts. */
    private double igniteOf(double nm) {
        if (scanProgress >= 1) return 1;
        double t = uForNm(nm) * clamp(igniteSpread, 0, 1);
        return clamp((scanProgress - t) / Math.max(0.001, igniteRamp), 0, 1);
    }

    /** Kurzer Blitz im Moment des Zündens. */
    private double flashOf(double nm) {
        if (flashAmount <= 0 || scanProgress >= 1) return 0;
        double t = uForNm(nm) * clamp(igniteSpread, 0, 1);
        double d = (scanProgress - t) / 0.055;
        return flashAmount * Math.exp(-d * d);
    }

    private double flickerOf(int index) {
        if (flickerAmount <= 0) return 1;
        double a = Math.sin(frame * 0.19 + index * 2.7)
                 + 0.6 * Math.sin(frame * 0.41 + index * 1.3);
        return 1.0 + flickerAmount * a * 0.5;
    }

    private double wipe() {
        return clamp(scanProgress / 0.85, 0, 1);
    }

    private void updateHover(int mx, int my) {
        if (!interactive || model == null) return;
        layoutGeometry();
        if (!geometryValid()) return;

        boolean inBand = my >= bandY && my <= bandY + bandH;
        boolean inCurve = curveDrawn && my >= curveY && my <= curveY + curveH;

        int found = -1;
        if ((inBand || inCurve) && scanProgress > 0.02) {
            double best = Double.MAX_VALUE;
            for (int i = 0; i < model.getLineCount(); i++) {
                FSpectralLine l = model.getLine(i);
                if (l == null) continue;
                double x = xForNm(wavelengthOf(l));
                double tol = Math.max(4.0, sigmaOf(l) * 2.2);
                double d = Math.abs(mx - x);
                if (d <= tol && d < best) { best = d; found = i; }
            }
        }

        boolean cursorNow = cursorVisible && (inBand || inCurve)
                && mx >= bandX && mx <= bandX + bandW;
        double nm = cursorNow ? nmForU((mx - bandX) / (double) bandW) : cursorNm;

        boolean changed = false;
        if (found != hoverIndex) {
            hoverIndex = found;
            setCursor(found >= 0
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            changed = true;
        }
        if (cursorNow != cursorSet || (cursorNow && Math.abs(nm - cursorNm) > 1e-9)) {
            cursorSet = cursorNow;
            cursorNm = nm;
            if (cursorNow) fireCursorMoved(nm);
            changed = true;
        }
        if (changed) {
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

            if (prismVisible) {
                paintFan(g2);
                if (beamVisible) paintBeam(g2);
                paintPrism(g2);
                paintLamp(g2);
            }
            if (bandVisible) paintBand(g2);
            if (scaleVisible) paintScale(g2);
            if (curveDrawn) paintCurve(g2);
            if (cursorVisible && cursorSet) paintCursor(g2);
            paintSelection(g2);
            if (statusVisible) paintStatus(g2);
            paintPopup(g2);
        } finally {
            g2.dispose();
        }
    }

    // ---- Strahlengang -----------------------------------------------------

    private void paintLamp(Graphics2D g2) {
        double r = 7 + 2 * Math.sin(frame * 0.08);
        double bright = 0.35 + 0.65 * clamp(scanProgress * 3, 0, 1);

        for (int i = 4; i >= 1; i--) {
            g2.setColor(FColors.withAlpha(lampColor, (float) (0.10 * bright / i)));
            double rr = r * (1 + i * 0.8);
            g2.fill(new Ellipse2D.Double(lampX - rr, lampY - rr, rr * 2, rr * 2));
        }
        g2.setPaint(new GradientPaint((float) (lampX - r), (float) (lampY - r),
                FColors.withAlpha(Color.WHITE, (float) bright),
                (float) (lampX + r), (float) (lampY + r),
                FColors.withAlpha(lampColor, (float) (0.55 * bright))));
        g2.fill(new Ellipse2D.Double(lampX - r, lampY - r, r * 2, r * 2));

        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(prismRimColor, 0.7f));
        g2.draw(new Ellipse2D.Double(lampX - r, lampY - r, r * 2, r * 2));
    }

    private void paintBeam(Graphics2D g2) {
        double bright = 0.30 + 0.70 * clamp(scanProgress * 3, 0, 1);
        Line2D.Double beam = new Line2D.Double(lampX, lampY, entryX, entryY);

        Stroke os = g2.getStroke();
        for (int i = 3; i >= 1; i--) {
            g2.setStroke(new BasicStroke(i * 3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(FColors.withAlpha(beamColor, (float) (0.09 * bright / i)));
            g2.draw(beam);
        }
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(beamColor, (float) (0.75 * bright)));
        g2.draw(beam);

        // laufender Lichtstreifen im Strahl
        double p = (frame * 0.012) % 1.0;
        double sx = lampX + (entryX - lampX) * p;
        double sy = lampY + (entryY - lampY) * p;
        g2.setColor(FColors.withAlpha(Color.WHITE, (float) (0.55 * bright)));
        g2.fill(new Ellipse2D.Double(sx - 2, sy - 2, 4, 4));

        if (dustVisible) {
            for (int i = 0; i < dustX.length; i++) {
                double t = dustX[i];
                double x = lampX + (entryX - lampX) * t;
                double y = lampY + (entryY - lampY) * t + dustY[i] * 4.5;
                double a = 0.25 + 0.35 * Math.abs(Math.sin(dustLife[i]));
                double rr = 0.7 + 0.8 * Math.abs(Math.sin(dustLife[i] * 1.7));
                g2.setColor(FColors.withAlpha(beamColor, (float) (a * bright * 0.6)));
                g2.fill(new Ellipse2D.Double(x - rr, y - rr, rr * 2, rr * 2));
            }
        }
        g2.setStroke(os);
    }

    private void paintPrism(Graphics2D g2) {
        Path2D.Double tri = new Path2D.Double();
        tri.moveTo(prismCx, prismApexY);
        tri.lineTo(prismCx + prismHalf, prismBaseY);
        tri.lineTo(prismCx - prismHalf, prismBaseY);
        tri.closePath();

        // Schatten
        for (int i = 3; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), Math.max(8, shadowColor.getAlpha() / (i + 2))));
            Graphics2D gs = (Graphics2D) g2.create();
            gs.translate(i * 0.5, i);
            gs.fill(tri);
            gs.dispose();
        }

        g2.setPaint(new GradientPaint((float) (prismCx - prismHalf), (float) prismApexY,
                FColors.withAlpha(prismColor, 0.55f),
                (float) (prismCx + prismHalf), (float) prismBaseY,
                FColors.withAlpha(prismColor, 0.12f)));
        g2.fill(tri);

        // innere Glanzkante entlang der linken Flanke
        Shape oc = g2.getClip();
        g2.clip(tri);
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(3f, (float) prismHalf * 0.35f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(glassHighlight, 0.16f));
        g2.draw(new Line2D.Double(prismCx - prismHalf * 0.55, prismBaseY,
                prismCx - prismHalf * 0.05, prismApexY));
        g2.setClip(oc);

        // farbige Kaustik im Glas, wenn der Scan läuft
        double bright = clamp(scanProgress * 2.2, 0, 1);
        if (bright > 0.02) {
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 6; i++) {
                double u = (i + 0.5) / 6.0;
                double nm = nmForU(u);
                double off = (u - 0.5) * prismHalf * 0.5;
                g2.setColor(FColors.withAlpha(tint.colorFor(nm, minWavelength, maxWavelength, 1.0),
                        (float) (0.20 * bright)));
                g2.draw(new Line2D.Double(entryX, entryY, exitX, exitY + off));
            }
        }
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(prismRimColor);
        g2.draw(tri);
        g2.setStroke(os);
    }

    /** Der aufgefächerte Strahl zwischen Prisma und Band. */
    private void paintFan(Graphics2D g2) {
        double bright = clamp(scanProgress * 1.6, 0, 1);
        if (bright <= 0.02) return;

        Path2D.Double fan = new Path2D.Double();
        fan.moveTo(exitX, exitY);
        fan.lineTo(bandX, bandY);
        fan.lineTo(bandX + bandW, bandY);
        fan.closePath();

        float[] fr = new float[24];
        Color[] cs = new Color[24];
        for (int i = 0; i < 24; i++) {
            double u = i / 23.0;
            fr[i] = (float) (i / 23.0);
            if (i > 0 && fr[i] <= fr[i - 1]) fr[i] = fr[i - 1] + 1e-4f;
            double nm = nmForU(u);
            cs[i] = FColors.withAlpha(
                    tint.colorFor(nm, minWavelength, maxWavelength, 1.0),
                    (float) (0.16 * bright));
        }
        g2.setPaint(new LinearGradientPaint(
                new Point2D.Double(bandX, bandY),
                new Point2D.Double(bandX + bandW, bandY), fr, cs));
        g2.fill(fan);
    }

    // ---- Spektralband -----------------------------------------------------

    private void paintBand(Graphics2D g2) {
        Shape band = new RoundRectangle2D.Double(bandX, bandY, bandW, bandH, bandArc, bandArc);

        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(shadowColor.getRed(), shadowColor.getGreen(),
                    shadowColor.getBlue(), Math.max(8, shadowColor.getAlpha() / (i + 2))));
            g2.fill(new RoundRectangle2D.Double(bandX + i * 0.5, bandY + i,
                    bandW, bandH, bandArc, bandArc));
        }

        g2.setColor(bandBackColor);
        g2.fill(band);

        Shape oc = g2.getClip();
        g2.clip(band);

        double wipe = wipe();
        int wipeX = (int) Math.round(bandX + bandW * wipe);

        if (mode.hasContinuum() && wipe > 0.001) {
            Shape prevClip = g2.getClip();
            g2.clip(new Rectangle2D.Double(bandX, bandY, bandW * wipe, bandH));
            g2.setPaint(spectrumPaint(continuumBrightness));
            g2.fill(band);
            g2.setClip(prevClip);
        }

        if (mode.hasLines()) paintLines(g2, band);

        // helle Belichtungskante während des Scans
        if (wipe > 0.001 && wipe < 0.999) {
            g2.setPaint(new GradientPaint(wipeX - 26, 0, FColors.withAlpha(Color.WHITE, 0f),
                    wipeX, 0, FColors.withAlpha(Color.WHITE, 0.30f)));
            g2.fill(new Rectangle2D.Double(wipeX - 26, bandY, 26, bandH));
            g2.setStroke(new BasicStroke(1.4f));
            g2.setColor(FColors.withAlpha(Color.WHITE, 0.55f));
            g2.draw(new Line2D.Double(wipeX, bandY, wipeX, bandY + bandH));
        }

        if (glassEffects) {
            g2.setPaint(new GradientPaint(0, (float) bandY,
                    FColors.withAlpha(glassHighlight, 0.16f),
                    0, (float) (bandY + bandH * 0.55),
                    FColors.withAlpha(glassHighlight, 0f)));
            g2.fill(band);
            g2.setPaint(new GradientPaint(0, (float) (bandY + bandH * 0.6), new Color(0, 0, 0, 0),
                    0, (float) (bandY + bandH), new Color(0, 0, 0, 70)));
            g2.fill(band);
        }
        g2.setClip(oc);

        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(bandRimColor);
        g2.draw(band);
    }

    /** Verlauf über die volle Bandbreite mit echten Spektralfarben. */
    private LinearGradientPaint spectrumPaint(double brightness) {
        int n = 40;
        float[] fr = new float[n];
        Color[] cs = new Color[n];
        for (int i = 0; i < n; i++) {
            double u = i / (double) (n - 1);
            fr[i] = (float) u;
            if (i > 0 && fr[i] <= fr[i - 1]) fr[i] = fr[i - 1] + 1e-4f;
            cs[i] = tint.colorFor(nmForU(u), minWavelength, maxWavelength, brightness);
        }
        return new LinearGradientPaint(
                new Point2D.Double(bandX, bandY),
                new Point2D.Double(bandX + bandW, bandY), fr, cs);
    }

    private void paintLines(Graphics2D g2, Shape band) {
        int n = lineCount();
        if (n == 0) return;

        boolean dark = mode.isDarkLines();
        boolean useGlow = glowEnabled && !dark && glowIntensity > 0.01;

        if (useGlow) {
            glow.resize(getWidth(), getHeight());
            glow.clear();
        }

        for (int i = 0; i < n; i++) {
            FSpectralLine l = model.getLine(i);
            if (l == null) continue;
            double nm = wavelengthOf(l);
            double ig = igniteOf(nm);
            if (ig <= 0.002) continue;

            double x = xForNm(nm);
            if (x < bandX - 20 || x > bandX + bandW + 20) continue;

            double s = sigmaOf(l);
            double amp = clamp(l.getIntensity() * ig * flickerOf(i), 0, 1.6);
            boolean hot = (i == hoverIndex || i == selIndex);
            if (hot) amp *= 1.25;
            amp += flashOf(nm) * l.getIntensity();

            Color c = dark
                    ? new Color(0, 0, 0)
                    : tint.colorFor(nm, minWavelength, maxWavelength, Math.min(1.0, amp));
            double alpha = dark
                    ? clamp(l.getIntensity() * ig * absorptionDepth, 0, 1)
                    : clamp(amp, 0, 1);

            double w = Math.max(1.2, s * 4.0);
            float[] fr = { 0f, 0.28f, 0.5f, 0.72f, 1f };
            Color[] cs = {
                    FColors.withAlpha(c, 0f),
                    FColors.withAlpha(c, (float) (alpha * 0.30)),
                    FColors.withAlpha(c, (float) alpha),
                    FColors.withAlpha(c, (float) (alpha * 0.30)),
                    FColors.withAlpha(c, 0f)
            };
            g2.setPaint(new LinearGradientPaint(
                    new Point2D.Double(x - w / 2, bandY),
                    new Point2D.Double(x + w / 2, bandY), fr, cs));
            g2.fill(new Rectangle2D.Double(x - w / 2, bandY, w, bandH));

            if (!dark) {
                g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.5f),
                        (float) Math.min(1.0, alpha * 0.85)));
                g2.fill(new Rectangle2D.Double(x - Math.max(0.5, s * 0.35), bandY,
                        Math.max(1.0, s * 0.7), bandH));

                if (useGlow) {
                    int steps = Math.max(3, bandH / 8);
                    double r = s * glowSpread + 2.5;
                    double gi = glowIntensity * alpha * (hot ? 1.5 : 1.0);
                    for (int k = 0; k < steps; k++) {
                        double cy = bandY + bandH * (k + 0.5) / steps;
                        glow.addDisc(x, cy, r, c.getRed(), c.getGreen(), c.getBlue(),
                                Math.min(1.0, gi));
                    }
                }
            }

            if (lineLabelsVisible && l.getLabel().length() > 0 && ig > 0.6) {
                paintRotatedLabel(g2, l.getLabel(), x, bandY + 4, dark);
            }
        }

        if (useGlow) {
            Shape oc = g2.getClip();
            g2.clip(band);
            glow.drawTo(g2);
            g2.setClip(oc);
        }
    }

    private void paintRotatedLabel(Graphics2D g2, String text, double x, double y, boolean dark) {
        Graphics2D gr = (Graphics2D) g2.create();
        try {
            gr.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(9.5f));
            gr.translate(x, y);
            gr.rotate(Math.PI / 2);
            gr.setColor(FColors.withAlpha(dark ? Color.WHITE : Color.BLACK, 0.55f));
            gr.drawString(text, 4.7f, 3.7f);
            gr.setColor(FColors.withAlpha(dark ? new Color(0x20, 0x20, 0x20) : Color.WHITE, 0.9f));
            gr.drawString(text, 4f, 3f);
        } finally {
            gr.dispose();
        }
    }

    // ---- Skala ------------------------------------------------------------

    private void paintScale(Graphics2D g2) {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();

        double lo = Math.min(minWavelength, maxWavelength);
        double hi = Math.max(minWavelength, maxWavelength);
        double span = hi - lo;
        double majorStep = span > 600 ? 100 : (span > 250 ? 50 : (span > 90 ? 20 : 10));
        double minorStep = majorStep / 5.0;

        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        double firstMinor = Math.ceil(lo / minorStep) * minorStep;
        for (double nm = firstMinor; nm <= hi + 1e-6; nm += minorStep) {
            double x = xForNm(nm);
            if (x < bandX - 1 || x > bandX + bandW + 1) continue;
            boolean major = Math.abs(nm / majorStep - Math.round(nm / majorStep)) < 1e-6;
            g2.setColor(FColors.withAlpha(scaleColor, major ? 0.85f : 0.35f));
            g2.draw(new Line2D.Double(x, scaleY + 1, x, scaleY + (major ? 7 : 4)));
            if (major) {
                String t = String.valueOf((int) Math.round(nm));
                int tw = fm.stringWidth(t);
                if (x - tw / 2 > bandX - 2 && x + tw / 2 < bandX + bandW + 2) {
                    g2.setColor(scaleLabelColor);
                    g2.drawString(t, (float) (x - tw / 2.0),
                            (float) (scaleY + 8 + fm.getAscent()));
                }
            }
        }

        g2.setColor(FColors.withAlpha(scaleColor, 0.45f));
        g2.draw(new Line2D.Double(bandX, scaleY + 1, bandX + bandW, scaleY + 1));

        String unit = "nm";
        int uw = fm.stringWidth(unit);
        g2.setColor(FColors.withAlpha(scaleLabelColor, 0.75f));
        g2.drawString(unit, (float) (bandX + bandW - uw),
                (float) (scaleY + 8 + fm.getAscent()));
        g2.setStroke(os);
    }

    // ---- Intensitätskurve -------------------------------------------------

    private void paintCurve(Graphics2D g2) {
        int n = lineCount();
        double baseY = curveY + curveH;

        // Messfeld hinter der Kurve
        Shape plot = new RoundRectangle2D.Double(bandX, curveY, bandW, curveH, 8, 8);
        g2.setPaint(new GradientPaint(0, (float) curveY, FColors.lighten(housingColor, 0.05f),
                0, (float) baseY, FColors.darken(housingColor, 0.25f)));
        g2.fill(plot);
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(bandRimColor, 0.35f));
        g2.draw(plot);

        if (gridVisible) {
            Stroke os = g2.getStroke();
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{2f, 4f}, 0f));
            g2.setColor(curveGridColor);
            for (int i = 1; i <= 4; i++) {
                double y = baseY - curveH * i / 4.0;
                g2.draw(new Line2D.Double(bandX, y, bandX + bandW, y));
            }
            g2.setStroke(os);
        }

        int steps = Math.max(16, bandW);
        double[] v = new double[steps + 1];
        boolean dark = mode.isDarkLines();
        double base = mode.hasContinuum() ? 1.0 : 0.0;

        for (int i = 0; i <= steps; i++) {
            double x = bandX + bandW * i / (double) steps;
            double sum = 0;
            for (int k = 0; k < n; k++) {
                FSpectralLine l = model.getLine(k);
                if (l == null) continue;
                double nm = wavelengthOf(l);
                double ig = igniteOf(nm);
                if (ig <= 0.002) continue;
                double s = Math.max(0.8, sigmaOf(l));
                double d = (x - xForNm(nm)) / (s * 1.6);
                if (d > 6 || d < -6) continue;
                sum += l.getIntensity() * ig * Math.exp(-0.5 * d * d);
            }
            double val = dark ? base - sum : base + sum;
            v[i] = clamp(val, 0, 1.35) / 1.35 * curveHeadroom;
        }

        Path2D.Double area = new Path2D.Double();
        area.moveTo(bandX, baseY);
        for (int i = 0; i <= steps; i++) {
            double x = bandX + bandW * i / (double) steps;
            area.lineTo(x, baseY - v[i] * curveH);
        }
        area.lineTo(bandX + bandW, baseY);
        area.closePath();

        if (curveFillVisible) {
            Shape oc = g2.getClip();
            g2.clip(area);
            g2.setPaint(spectrumPaint(0.85));
            g2.fill(new Rectangle2D.Double(bandX, curveY, bandW, curveH));
            g2.setPaint(new GradientPaint(0, (float) curveY, new Color(0, 0, 0, 0),
                    0, (float) baseY, new Color(0, 0, 0, 120)));
            g2.fill(new Rectangle2D.Double(bandX, curveY, bandW, curveH));
            g2.setClip(oc);
        }

        Path2D.Double curve = new Path2D.Double();
        for (int i = 0; i <= steps; i++) {
            double x = bandX + bandW * i / (double) steps;
            double y = baseY - v[i] * curveH;
            if (i == 0) curve.moveTo(x, y); else curve.lineTo(x, y);
        }
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(curveLineColor, 0.75f));
        g2.draw(curve);

        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(curveAxisColor);
        g2.draw(new Line2D.Double(bandX, baseY, bandX + bandW, baseY));
        g2.setStroke(os);

        // Marker auf dem Gipfel der gerade betrachteten Linie
        FSpectralLine hot = lineAt(hoverIndex >= 0 ? hoverIndex : selIndex);
        if (hot != null) {
            double nm = wavelengthOf(hot);
            double x = xForNm(nm);
            int idx = (int) Math.round((x - bandX) / bandW * steps);
            if (idx >= 0 && idx <= steps) {
                double y = baseY - v[idx] * curveH;
                Color c = tint.colorFor(nm, minWavelength, maxWavelength, 1.0);
                g2.setColor(FColors.withAlpha(c, 0.9f));
                g2.fill(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
                g2.setColor(FColors.withAlpha(Color.WHITE, 0.85f));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
            }
        }
    }

    // ---- Cursor, Auswahl, Status -----------------------------------------

    private void paintCursor(Graphics2D g2) {
        double x = xForNm(cursorNm);
        if (x < bandX || x > bandX + bandW) return;

        double y1 = bandY;
        double y2 = curveDrawn ? curveY + curveH : bandY + bandH;

        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{4f, 4f}, (frame * 0.35f) % 8f));
        g2.setColor(FColors.withAlpha(cursorColor, 0.55f));
        g2.draw(new Line2D.Double(x, y1, x, y2));
        g2.setStroke(os);

        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        String t = String.format("%.1f nm", Double.valueOf(cursorNm));
        int tw = fm.stringWidth(t);
        double bx = clamp(x - tw / 2.0 - 5, bandX, bandX + bandW - tw - 10);
        double by = bandY - fm.getHeight() - 3;
        if (by < padding) by = bandY + 3;

        g2.setColor(new Color(0x0E, 0x16, 0x20, 225));
        g2.fill(new RoundRectangle2D.Double(bx, by, tw + 10, fm.getHeight() + 2, 6, 6));
        g2.setColor(FColors.withAlpha(cursorColor, 0.5f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(bx, by, tw + 10, fm.getHeight() + 2, 6, 6));
        g2.setColor(labelColor);
        g2.drawString(t, (float) (bx + 5), (float) (by + 1 + fm.getAscent()));

        // Farbtupfer der Cursorfarbe
        g2.setColor(tint.colorFor(cursorNm, minWavelength, maxWavelength, 1.0));
        g2.fill(new Rectangle2D.Double(x - 1, bandY + bandH + 1, 2, 4));
    }

    private void paintSelection(Graphics2D g2) {
        FSpectralLine l = getSelectedLine();
        if (l == null) return;
        double x = xForNm(wavelengthOf(l));
        if (x < bandX - 2 || x > bandX + bandW + 2) return;

        double pulse = 0.5 + 0.5 * Math.sin(frame * 0.11);
        double y1 = bandY - 4;
        double y2 = bandY + bandH + 4;

        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(selectionColor, (float) (0.45 + 0.35 * pulse)));
        double k = 5;
        g2.draw(new Line2D.Double(x - k, y1, x + k, y1));
        g2.draw(new Line2D.Double(x, y1, x, y1 + k));
        g2.draw(new Line2D.Double(x - k, y2, x + k, y2));
        g2.draw(new Line2D.Double(x, y2 - k, x, y2));
        g2.setStroke(os);
    }

    private void paintStatus(Graphics2D g2) {
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10f);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int y = getHeight() - padding - (statusHeight - fm.getAscent()) / 2;

        StringBuilder sb = new StringBuilder();
        sb.append(model == null || model.getSourceName() == null
                ? "—" : model.getSourceName());
        sb.append("  ·  ").append(mode.getDisplayName());
        sb.append("  ·  ").append(lineCount()).append(" Linien");
        sb.append("  ·  ").append((int) Math.round(minWavelength))
          .append("–").append((int) Math.round(maxWavelength)).append(" nm");
        if (scanning) sb.append("  ·  Scan ")
                        .append((int) Math.round(scanProgress * 100)).append(" %");

        g2.setColor(FColors.withAlpha(statusColor, 0.85f));
        g2.drawString(sb.toString(), padding, y);

        if (cursorSet) {
            String t = String.format("λ %.1f nm  ·  %.2f eV  ·  %.0f THz",
                    Double.valueOf(cursorNm),
                    Double.valueOf(FWavelength.toElectronVolts(cursorNm)),
                    Double.valueOf(FWavelength.toTeraHertz(cursorNm)));
            int tw = fm.stringWidth(t);
            g2.setColor(FColors.withAlpha(labelColor, 0.85f));
            g2.drawString(t, getWidth() - padding - tw, y);
        }
    }

    private void paintPopup(Graphics2D g2) {
        if (popupAnim < 0.02 || hoverIndex < 0) return;
        FSpectralLine l = lineAt(hoverIndex);
        if (l == null) return;

        double nm = wavelengthOf(l);
        String[] lines = new String[4];
        lines[0] = String.format("%.2f nm  ·  %s",
                Double.valueOf(nm), FWavelength.bandName(nm));
        lines[1] = String.format("%.3f eV  ·  %.1f THz  ·  %.0f cm⁻¹",
                Double.valueOf(FWavelength.toElectronVolts(nm)),
                Double.valueOf(FWavelength.toTeraHertz(nm)),
                Double.valueOf(FWavelength.toWavenumber(nm)));
        lines[2] = "Intensität " + Math.round(l.getIntensity() * 100) + " %"
                + (model != null && model.getSourceName() != null
                   ? "  ·  " + model.getSourceName() : "");
        lines[3] = l.getAnnotation();

        Color accent = tint.colorFor(nm, minWavelength, maxWavelength, 1.0);
        Font tf = FTheme.getInstance().getFont(FFontRole.LABEL);
        Font lf = FTheme.getInstance().getFont(FFontRole.CAPTION).deriveFont(10.5f);

        popup.paint(g2, xForNm(nm), bandY + bandH * 0.5, getWidth(), getHeight(),
                l.getLabel().length() == 0 ? String.format("%.1f nm", Double.valueOf(nm))
                                           : l.getLabel(),
                lines, accent, (float) popupAnim, tf, lf);
    }

    // ============================================================ Properties

    public Color getHousingColor() { return housingColor; }
    public void setHousingColor(Color c) { this.housingColor = c; repaint(); }

    public Color getBandBackColor() { return bandBackColor; }
    public void setBandBackColor(Color c) { this.bandBackColor = c; repaint(); }

    public Color getBandRimColor() { return bandRimColor; }
    public void setBandRimColor(Color c) { this.bandRimColor = c; repaint(); }

    public Color getLampColor() { return lampColor; }
    public void setLampColor(Color c) { this.lampColor = c; repaint(); }

    public Color getBeamColor() { return beamColor; }
    public void setBeamColor(Color c) { this.beamColor = c; repaint(); }

    public Color getPrismColor() { return prismColor; }
    public void setPrismColor(Color c) { this.prismColor = c; repaint(); }

    public Color getPrismRimColor() { return prismRimColor; }
    public void setPrismRimColor(Color c) { this.prismRimColor = c; repaint(); }

    public Color getScaleColor() { return scaleColor; }
    public void setScaleColor(Color c) { this.scaleColor = c; repaint(); }

    public Color getScaleLabelColor() { return scaleLabelColor; }
    public void setScaleLabelColor(Color c) { this.scaleLabelColor = c; repaint(); }

    public Color getCurveGridColor() { return curveGridColor; }
    public void setCurveGridColor(Color c) { this.curveGridColor = c; repaint(); }

    public Color getCurveAxisColor() { return curveAxisColor; }
    public void setCurveAxisColor(Color c) { this.curveAxisColor = c; repaint(); }

    public Color getCurveLineColor() { return curveLineColor; }
    public void setCurveLineColor(Color c) { this.curveLineColor = c; repaint(); }

    public Color getCursorColor() { return cursorColor; }
    public void setCursorColor(Color c) { this.cursorColor = c; repaint(); }

    public Color getSelectionColor() { return selectionColor; }
    public void setSelectionColor(Color c) { this.selectionColor = c; repaint(); }

    public Color getLabelColor() { return labelColor; }
    public void setLabelColor(Color c) { this.labelColor = c; repaint(); }

    public Color getStatusColor() { return statusColor; }
    public void setStatusColor(Color c) { this.statusColor = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public int getPadding() { return padding; }
    public void setPadding(int v) { this.padding = Math.max(0, v); revalidate(); repaint(); }

    public int getHeadHeight() { return headHeight; }
    public void setHeadHeight(int v) { this.headHeight = Math.max(30, v); repaint(); }

    public int getBandHeight() { return bandHeight; }
    public void setBandHeight(int v) { this.bandHeight = Math.max(16, v); repaint(); }

    public int getScaleHeight() { return scaleHeight; }
    public void setScaleHeight(int v) { this.scaleHeight = Math.max(10, v); repaint(); }

    public int getCurveGap() { return curveGap; }
    public void setCurveGap(int v) { this.curveGap = Math.max(0, v); repaint(); }

    public int getPrismSize() { return prismSize; }
    public void setPrismSize(int v) { this.prismSize = Math.max(16, v); repaint(); }

    public int getBandArc() { return bandArc; }
    public void setBandArc(int v) { this.bandArc = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.2f, v); repaint(); }

    /** Linkes Ende des dargestellten Spektralbereichs in Nanometern. */
    public double getMinWavelength() { return minWavelength; }
    public void setMinWavelength(double v) { this.minWavelength = v; repaint(); }

    /** Rechtes Ende des dargestellten Spektralbereichs in Nanometern. */
    public double getMaxWavelength() { return maxWavelength; }
    public void setMaxWavelength(double v) { this.maxWavelength = v; repaint(); }

    /** 0 = lineare Skala, 1 = volle Prismendispersion nach Cauchy. */
    public double getPrismDispersion() { return prismDispersion; }
    public void setPrismDispersion(double v) {
        this.prismDispersion = clamp(v, 0, 1);
        repaint();
    }

    /** Grundbreite einer Linie in Pixeln. */
    public double getLineSharpness() { return lineSharpness; }
    public void setLineSharpness(double v) { this.lineSharpness = clamp(v, 0.2, 20); repaint(); }

    public double getGlowSpread() { return glowSpread; }
    public void setGlowSpread(double v) { this.glowSpread = clamp(v, 0.5, 20); repaint(); }

    public double getGlowIntensity() { return glowIntensity; }
    public void setGlowIntensity(double v) { this.glowIntensity = clamp(v, 0, 1); repaint(); }

    /** Helligkeit des Farbbands in den Modi mit Kontinuum. */
    public double getContinuumBrightness() { return continuumBrightness; }
    public void setContinuumBrightness(double v) {
        this.continuumBrightness = clamp(v, 0, 1);
        repaint();
    }

    /** Wie schwarz eine Absorptionslinie wird. */
    public double getAbsorptionDepth() { return absorptionDepth; }
    public void setAbsorptionDepth(double v) { this.absorptionDepth = clamp(v, 0, 1); repaint(); }

    /** Flackern der Linien wie bei einer echten Gasentladung. */
    public double getFlickerAmount() { return flickerAmount; }
    public void setFlickerAmount(double v) { this.flickerAmount = clamp(v, 0, 1); }

    /** Langsames Wandern der Kalibrierung in Pixeln &mdash; 0 schaltet es ab. */
    public double getDriftAmount() { return driftAmount; }
    public void setDriftAmount(double v) { this.driftAmount = clamp(v, 0, 20); }

    /** Anteil der Kurvenhöhe, den der höchste Peak ausfüllt. */
    public double getCurveHeadroom() { return curveHeadroom; }
    public void setCurveHeadroom(double v) { this.curveHeadroom = clamp(v, 0.1, 1); repaint(); }

    public double getScanSpeed() { return scanSpeed; }
    public void setScanSpeed(double v) { this.scanSpeed = clamp(v, 0.0005, 0.5); }

    /** Anteil des Scans, über den die Zündung der Linien verteilt wird. */
    public double getIgniteSpread() { return igniteSpread; }
    public void setIgniteSpread(double v) { this.igniteSpread = clamp(v, 0, 1); }

    /** Wie schnell eine einzelne Linie hochkommt. */
    public double getIgniteRamp() { return igniteRamp; }
    public void setIgniteRamp(double v) { this.igniteRamp = clamp(v, 0.005, 1); }

    /** Stärke des Blitzes im Moment des Zündens. */
    public double getFlashAmount() { return flashAmount; }
    public void setFlashAmount(double v) { this.flashAmount = clamp(v, 0, 3); }

    public int getLoopPause() { return loopPause; }
    public void setLoopPause(int v) { this.loopPause = Math.max(0, v); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; ensureRunning(); repaint(); }

    /** Startet den Scan automatisch, sobald die Komponente sichtbar wird. */
    public boolean isAutoScan() { return autoScan; }
    public void setAutoScan(boolean b) { this.autoScan = b; }

    /** Wiederholt den Scan endlos. */
    public boolean isLoop() { return loop; }
    public void setLoop(boolean b) { this.loop = b; ensureRunning(); }

    public boolean isGlowEnabled() { return glowEnabled; }
    public void setGlowEnabled(boolean b) { this.glowEnabled = b; repaint(); }

    public boolean isGlassEffects() { return glassEffects; }
    public void setGlassEffects(boolean b) { this.glassEffects = b; repaint(); }

    public boolean isPrismVisible() { return prismVisible; }
    public void setPrismVisible(boolean b) { this.prismVisible = b; revalidate(); repaint(); }

    public boolean isBeamVisible() { return beamVisible; }
    public void setBeamVisible(boolean b) { this.beamVisible = b; repaint(); }

    public boolean isDustVisible() { return dustVisible; }
    public void setDustVisible(boolean b) { this.dustVisible = b; repaint(); }

    public boolean isBandVisible() { return bandVisible; }
    public void setBandVisible(boolean b) { this.bandVisible = b; repaint(); }

    public boolean isScaleVisible() { return scaleVisible; }
    public void setScaleVisible(boolean b) { this.scaleVisible = b; revalidate(); repaint(); }

    public boolean isCurveVisible() { return curveVisible; }
    public void setCurveVisible(boolean b) { this.curveVisible = b; revalidate(); repaint(); }

    public boolean isCurveFillVisible() { return curveFillVisible; }
    public void setCurveFillVisible(boolean b) { this.curveFillVisible = b; repaint(); }

    public boolean isGridVisible() { return gridVisible; }
    public void setGridVisible(boolean b) { this.gridVisible = b; repaint(); }

    public boolean isStatusVisible() { return statusVisible; }
    public void setStatusVisible(boolean b) { this.statusVisible = b; revalidate(); repaint(); }

    /** Schreibt den Namen jeder Linie senkrecht ins Band. */
    public boolean isLineLabelsVisible() { return lineLabelsVisible; }
    public void setLineLabelsVisible(boolean b) { this.lineLabelsVisible = b; repaint(); }

    public boolean isCursorVisible() { return cursorVisible; }
    public void setCursorVisible(boolean b) {
        this.cursorVisible = b;
        if (!b) cursorSet = false;
        repaint();
    }

    public boolean isInteractive() { return interactive; }
    public void setInteractive(boolean b) {
        this.interactive = b;
        if (!b) {
            hoverIndex = -1;
            cursorSet = false;
            setCursor(Cursor.getDefaultCursor());
        }
        repaint();
    }

    public FSpectrumMode getMode() { return mode; }
    public void setMode(FSpectrumMode m) {
        this.mode = m == null ? FSpectrumMode.EMISSION : m;
        repaint();
    }

    public FSpectrumTint getTint() { return tint; }
    public void setTint(FSpectrumTint t) {
        this.tint = t == null ? FSpectrumTint.TRUE_COLOR : t;
        repaint();
    }

    public FValueMapping getMapping() { return mapping; }
    public void setMapping(FValueMapping m) {
        this.mapping = m == null ? FValueMapping.NANOMETERS : m;
        repaint();
    }

    /** Zugriff auf das Popup-Preset (Farben, Abstände). */
    public FLinePopup getPopup() { return popup; }

    // ============================================================= Listener

    public void addSpectrometerListener(FSpectrometerListener l) {
        if (l != null) listeners.add(l);
    }

    public void removeSpectrometerListener(FSpectrometerListener l) {
        listeners.remove(l);
    }

    private void fireScanStarted() {
        for (FSpectrometerListener l : listeners) l.scanStarted(this);
    }

    private void fireScanFinished() {
        for (FSpectrometerListener l : listeners) l.scanFinished(this);
    }

    private void fireLineSelected(int index, FSpectralLine line) {
        for (FSpectrometerListener l : listeners) l.lineSelected(this, index, line);
    }

    private void fireCursorMoved(double nm) {
        for (FSpectrometerListener l : listeners) l.cursorMoved(this, nm);
    }

    // =============================================================== Helfer

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
