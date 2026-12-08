package com.dan.fnixiecounter;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FGlowBuffer;

import javax.swing.JComponent;
import javax.swing.Timer;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Random;

/**
 * Ziffernstapel im Look echter Nixie-Röhren &mdash; glühende Kathoden-Ziffern in
 * Glaskolben mit Sockel-Pins, gedacht für Zähler-/KPI-Anzeigen.
 *
 * <p>Jede Stelle ist eine eigene "Röhre": Glaskolben mit Reflexen, darunter
 * Sockel-Pins auf einer gemeinsamen Bodenplatte. Ziffernwechsel laufen wahlweise
 * als weiche Überblendung mit Ghosting ({@link FNixieTransitionMode#CROSSFADE}),
 * als mechanisches Odometer-Rollen durch die Zwischenziffern
 * ({@link FNixieTransitionMode#ODOMETER}) oder automatisch je nach Sprunggröße
 * ({@link FNixieTransitionMode#AUTO}, Standard). Ein einziger 16&nbsp;ms-Timer
 * treibt Morph-Ghosting, Odometer-Rollen, Zufalls-Flicker und das
 * Warm-up-Flackern beim ersten Anzeigen.</p>
 *
 * <p>Rendert ausschließlich aus einem {@link FNixieCounterModel}; ein externer
 * Produzent kann den Zählerstand unabhängig von der UI aktualisieren.</p>
 *
 * @author com.dan
 */
public class FNixieCounter extends JComponent {

    private static final long serialVersionUID = 1L;

    // ======================================================================
    // Ziffern-Glyphen: einmalig aus dem Font extrahierte Outlines (geteilter Cache)
    // ======================================================================

    private static final Font DIGIT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 200);
    private static final Shape[] DIGIT_OUTLINES = new Shape[10];
    private static final Rectangle2D[] DIGIT_BOUNDS = new Rectangle2D[10];
    private static final double DIGIT_REF_HEIGHT;

    static {
        FontRenderContext frc = new FontRenderContext(null, true, true);
        double maxH = 1;
        for (int d = 0; d <= 9; d++) {
            GlyphVector gv = DIGIT_FONT.createGlyphVector(frc, String.valueOf(d));
            Shape outline = gv.getOutline();
            DIGIT_OUTLINES[d] = outline;
            Rectangle2D b = outline.getBounds2D();
            DIGIT_BOUNDS[d] = b;
            if (b.getHeight() > maxH) {
                maxH = b.getHeight();
            }
        }
        DIGIT_REF_HEIGHT = maxH;
    }

    private static Shape transformedDigit(int digit, double cx, double baselineY, double scale) {
        if (digit < 0 || digit > 9) {
            return null;
        }
        Shape raw = DIGIT_OUTLINES[digit];
        Rectangle2D b = DIGIT_BOUNDS[digit];
        AffineTransform at = new AffineTransform();
        at.translate(cx - b.getCenterX() * scale, baselineY);
        at.scale(scale, scale);
        return at.createTransformedShape(raw);
    }

    // ======================================================================
    // Bean-Properties
    // ======================================================================

    private FNixieCounterModel model;
    private FNixieTubeSize tubeSize = FNixieTubeSize.MEDIUM;
    private FNixieTransitionMode transitionMode = FNixieTransitionMode.AUTO;
    private int maxRollSteps = 9;

    private Color glowColor = new Color(0xFF, 0x8C, 0x1A);
    private Color glassBody = new Color(180, 220, 255, 30);
    private Color glassRim = new Color(140, 200, 255, 150);
    private Color glassHighlight = new Color(255, 255, 255, 90);
    private Color caseColor = new Color(0x16, 0x1A, 0x22);
    private Color baseColor = new Color(0x2A, 0x2E, 0x36);
    private Color pinColor = new Color(0xB8, 0xBE, 0xC6);

    private boolean caseVisible = true;
    private boolean ghostStackVisible = true;
    private boolean flickerEnabled = true;
    private float flickerIntensity = 0.5f;
    private boolean warmUpOnShow = true;
    private boolean animated = true;
    private int digitGap = 6;

    // ======================================================================
    // Laufzeit
    // ======================================================================

    private final Timer timer;
    private final FGlowBuffer glow = new FGlowBuffer();
    private Tube[] tubes;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            String p = evt.getPropertyName();
            if (DefaultFNixieCounterModel.PROP_DIGIT_COUNT.equals(p)
                    || DefaultFNixieCounterModel.PROP_LEADING_ZEROS.equals(p)) {
                rebuildTubes();
                revalidate();
            } else {
                applyValueToTubes();
            }
            repaint();
            ensureRunning();
        }
    };

    public FNixieCounter() {
        this(new DefaultFNixieCounterModel());
    }

    public FNixieCounter(long initialValue) {
        this(new DefaultFNixieCounterModel(initialValue));
    }

    public FNixieCounter(FNixieCounterModel model) {
        setOpaque(false);
        setFocusable(false);
        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        setModel(model);
    }

    // ======================================================================
    // Model
    // ======================================================================

    public FNixieCounterModel getModel() {
        return model;
    }

    public void setModel(FNixieCounterModel newModel) {
        if (newModel == null) {
            newModel = new DefaultFNixieCounterModel();
        }
        if (model != null) {
            model.removePropertyChangeListener(modelListener);
        }
        this.model = newModel;
        model.addPropertyChangeListener(modelListener);
        rebuildTubes();
        revalidate();
        repaint();
    }

    /** Kurzweg für {@code getModel().getValue()}. */
    public long getValue() {
        return model.getValue();
    }

    /** Kurzweg für {@code getModel().setValue(v)} &mdash; löst die Ziffern-Animation aus. */
    public void setValue(long v) {
        model.setValue(v);
    }

    /** Kurzweg für {@code getModel().setValue(getModel().getValue() + delta)}. */
    public void increment(long delta) {
        model.setValue(model.getValue() + delta);
    }

    public int getDigitCount() {
        return model.getDigitCount();
    }

    public void setDigitCount(int n) {
        model.setDigitCount(n);
    }

    public boolean isLeadingZeros() {
        return model.isLeadingZeros();
    }

    public void setLeadingZeros(boolean b) {
        model.setLeadingZeros(b);
    }

    // ======================================================================
    // Weitere Bean-Properties
    // ======================================================================

    public FNixieTubeSize getTubeSize() {
        return tubeSize;
    }

    public void setTubeSize(FNixieTubeSize tubeSize) {
        this.tubeSize = (tubeSize != null) ? tubeSize : FNixieTubeSize.MEDIUM;
        revalidate();
        repaint();
    }

    public FNixieTransitionMode getTransitionMode() {
        return transitionMode;
    }

    public void setTransitionMode(FNixieTransitionMode transitionMode) {
        this.transitionMode = (transitionMode != null) ? transitionMode : FNixieTransitionMode.AUTO;
    }

    public int getMaxRollSteps() {
        return maxRollSteps;
    }

    public void setMaxRollSteps(int maxRollSteps) {
        this.maxRollSteps = Math.max(0, Math.min(9, maxRollSteps));
    }

    public Color getGlowColor() {
        return glowColor;
    }

    public void setGlowColor(Color c) {
        this.glowColor = (c != null) ? c : glowColor;
        repaint();
    }

    public Color getGlassBody() {
        return glassBody;
    }

    public void setGlassBody(Color c) {
        this.glassBody = c;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color c) {
        this.glassRim = c;
        repaint();
    }

    public Color getGlassHighlight() {
        return glassHighlight;
    }

    public void setGlassHighlight(Color c) {
        this.glassHighlight = c;
        repaint();
    }

    public Color getCaseColor() {
        return caseColor;
    }

    public void setCaseColor(Color c) {
        this.caseColor = c;
        repaint();
    }

    public Color getBaseColor() {
        return baseColor;
    }

    public void setBaseColor(Color c) {
        this.baseColor = c;
        repaint();
    }

    public Color getPinColor() {
        return pinColor;
    }

    public void setPinColor(Color c) {
        this.pinColor = c;
        repaint();
    }

    public boolean isCaseVisible() {
        return caseVisible;
    }

    public void setCaseVisible(boolean caseVisible) {
        this.caseVisible = caseVisible;
        revalidate();
        repaint();
    }

    public boolean isGhostStackVisible() {
        return ghostStackVisible;
    }

    public void setGhostStackVisible(boolean ghostStackVisible) {
        this.ghostStackVisible = ghostStackVisible;
        repaint();
    }

    public boolean isFlickerEnabled() {
        return flickerEnabled;
    }

    public void setFlickerEnabled(boolean flickerEnabled) {
        this.flickerEnabled = flickerEnabled;
        ensureRunning();
    }

    public float getFlickerIntensity() {
        return flickerIntensity;
    }

    public void setFlickerIntensity(float v) {
        this.flickerIntensity = Math.max(0f, Math.min(1f, v));
    }

    public boolean isWarmUpOnShow() {
        return warmUpOnShow;
    }

    public void setWarmUpOnShow(boolean warmUpOnShow) {
        this.warmUpOnShow = warmUpOnShow;
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated && timer.isRunning()) {
            timer.stop();
        } else if (animated) {
            ensureRunning();
        }
    }

    public int getDigitGap() {
        return digitGap;
    }

    public void setDigitGap(int digitGap) {
        this.digitGap = Math.max(0, digitGap);
        revalidate();
        repaint();
    }

    /** Spielt die Power-on-Flacker-Sequenz erneut ab (zufällige Ziffern, dann Einrasten). */
    public void startWarmUp() {
        if (tubes == null) {
            return;
        }
        for (int i = 0; i < tubes.length; i++) {
            tubes[i].startWarmUp(i * 6);
        }
        ensureRunning();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (warmUpOnShow) {
            startWarmUp();
        }
    }

    // ======================================================================
    // Ziffern-Aufbereitung
    // ======================================================================

    private void rebuildTubes() {
        int n = model.getDigitCount();
        int[] digits = formatDigits();
        Tube[] newTubes = new Tube[n];
        for (int i = 0; i < n; i++) {
            Tube t = new Tube();
            t.rnd.setSeed(System.nanoTime() * 31L + i * 7919L);
            int d = (i < digits.length) ? digits[i] : -1;
            t.shownDigit = d;
            t.fromDigit = d;
            t.toDigit = d;
            t.progress = 1.0;
            newTubes[i] = t;
        }
        tubes = newTubes;
    }

    private void applyValueToTubes() {
        if (tubes == null) {
            rebuildTubes();
            return;
        }
        int[] digits = formatDigits();
        for (int i = 0; i < tubes.length; i++) {
            int newDigit = (i < digits.length) ? digits[i] : -1;
            Tube t = tubes[i];
            int currentTarget = (t.progress >= 1.0) ? t.shownDigit : t.toDigit;
            if (newDigit != currentTarget) {
                t.startTransition(newDigit, transitionMode, maxRollSteps);
            }
        }
    }

    /** Ziffern der aktuellen Anzeige, höchstwertige Stelle zuerst; {@code -1} = unbeleuchtet. */
    private int[] formatDigits() {
        int n = model.getDigitCount();
        long v = Math.abs(model.getValue());
        boolean leading = model.isLeadingZeros();
        int[] raw = new int[n];
        long remaining = v;
        for (int i = n - 1; i >= 0; i--) {
            raw[i] = (int) (remaining % 10);
            remaining /= 10;
        }
        int[] out = new int[n];
        boolean nonZeroSeen = false;
        for (int i = 0; i < n; i++) {
            boolean isLast = (i == n - 1);
            int d = raw[i];
            if (!leading && !nonZeroSeen && d == 0 && !isLast) {
                out[i] = -1;
            } else {
                out[i] = d;
                nonZeroSeen = true;
            }
        }
        if (!leading && v == 0) {
            out[n - 1] = 0;
        }
        return out;
    }

    // ======================================================================
    // Animation
    // ======================================================================

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean moving = false;
        if (tubes != null) {
            for (Tube t : tubes) {
                if (t.tick(flickerEnabled, flickerIntensity)) {
                    moving = true;
                }
            }
        }
        repaint();
        if (!moving) {
            timer.stop();
        }
    }

    // ======================================================================
    // Größe
    // ======================================================================

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int n = Math.max(1, (model != null) ? model.getDigitCount() : 6);
        int tw = tubeSize.tubeWidth;
        int th = tubeSize.tubeHeight;
        int totalTubesWidth = n * tw + (n - 1) * digitGap;
        int pinAreaH = Math.max(10, th / 6);
        int baseH = Math.max(8, th / 8);
        int caseMargin = caseVisible ? Math.max(10, tw / 3) : 4;
        int width = totalTubesWidth + caseMargin * 2;
        int height = th + pinAreaH + baseH + caseMargin * 2 + 6;
        return new Dimension(width, height);
    }

    // ======================================================================
    // Malen
    // ======================================================================

    @Override
    protected void paintComponent(Graphics g) {
        if (tubes == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            int n = tubes.length;
            int tw = tubeSize.tubeWidth;
            int th = tubeSize.tubeHeight;
            int totalTubesWidth = n * tw + (n - 1) * digitGap;
            int pinAreaH = Math.max(10, th / 6);
            int baseH = Math.max(8, th / 8);
            int caseMargin = caseVisible ? Math.max(10, tw / 3) : 4;
            int startX = Math.max(caseMargin, (w - totalTubesWidth) / 2);
            int tubeY = caseMargin;

            if (caseVisible) {
                paintCase(g2, startX - caseMargin / 2, tubeY - caseMargin / 2,
                        totalTubesWidth + caseMargin, th + pinAreaH + baseH + caseMargin);
            }

            glow.resize(w, h);
            glow.clear();

            Rectangle[] innerRects = new Rectangle[n];
            Shape[] tubeShapes = new Shape[n];

            for (int i = 0; i < n; i++) {
                int x = startX + i * (tw + digitGap);
                Shape tube = buildTubeShape(x, tubeY, tw, th);
                tubeShapes[i] = tube;
                paintTubeShadow(g2, tube);
                paintGlassFill(g2, tube);
                Rectangle inner = new Rectangle(
                        x + (int) (tw * 0.12), (int) (tubeY + th * 0.30),
                        (int) (tw * 0.76), (int) (th * 0.62));
                innerRects[i] = inner;
                accumulateGlow(tubes[i], inner);
            }

            glow.drawTo(g2);

            for (int i = 0; i < n; i++) {
                int x = startX + i * (tw + digitGap);
                paintCrispGlyphs(g2, tubes[i], innerRects[i], tubeShapes[i]);
                paintGlassRimAndShine(g2, tubeShapes[i], x, tubeY, tw, th);
                paintTubeOpeningAndReflections(g2, x, tubeY, tw);
                paintPins(g2, x, tubeY + th, tw, pinAreaH);
            }

            paintBasePlate(g2, startX, tubeY + th + pinAreaH, totalTubesWidth, baseH, tw);
        } finally {
            g2.dispose();
        }
    }

    // ---- Glüh-Akkumulation (ein gemeinsamer FGlowBuffer für die ganze Komponente) ----

    private void accumulateGlow(Tube t, Rectangle inner) {
        double scale = (inner.height * 0.98) / DIGIT_REF_HEIGHT;
        double cx = inner.getCenterX();
        double baselineY = inner.y + inner.height * 0.92;
        double haloRadius = Math.max(1.6, tubeSize.tubeWidth * 0.07);
        int gr = glowColor.getRed();
        int gg = glowColor.getGreen();
        int gb = glowColor.getBlue();
        double warm = t.warmup;
        double flick = t.flickerAlpha;

        if (t.warmingUp) {
            addGlyphGlow(transformedDigit(t.warmupRandomDigit, cx, baselineY, scale),
                    haloRadius, gr, gg, gb, flick * 0.95, inner);
            return;
        }
        if (t.rolling) {
            int steps = Math.abs(t.rollSteps);
            int dir = t.rollSteps >= 0 ? 1 : -1;
            double pos = t.progress * steps;
            int k0 = (int) Math.floor(pos);
            double frac = pos - k0;
            int k1 = Math.min(k0 + 1, steps);
            int digit0 = ((t.fromDigit + dir * k0) % 10 + 10) % 10;
            int digit1 = ((t.fromDigit + dir * k1) % 10 + 10) % 10;
            double rowH = inner.height;
            double y0 = baselineY + dir * rowH * frac;
            double y1 = baselineY - dir * rowH * (1 - frac);
            addGlyphGlow(transformedDigit(digit0, cx, y0, scale), haloRadius, gr, gg, gb, warm * flick, inner);
            addGlyphGlow(transformedDigit(digit1, cx, y1, scale), haloRadius, gr, gg, gb, warm * flick, inner);
        } else if (t.progress < 1.0) {
            double oldAlpha = Math.pow(1.0 - t.progress, 1.6);
            double newAlpha = Math.pow(t.progress, 0.8);
            addGlyphGlow(transformedDigit(t.fromDigit, cx, baselineY, scale),
                    haloRadius, gr, gg, gb, oldAlpha * warm * flick, inner);
            addGlyphGlow(transformedDigit(t.toDigit, cx, baselineY, scale),
                    haloRadius, gr, gg, gb, newAlpha * warm * flick, inner);
        } else {
            addGlyphGlow(transformedDigit(t.shownDigit, cx, baselineY, scale),
                    haloRadius, gr, gg, gb, warm * flick, inner);
        }
    }

    private void addGlyphGlow(Shape shape, double radius, int r, int g, int b, double alpha, Rectangle clip) {
        if (shape == null || alpha <= 0.01) {
            return;
        }
        PathIterator pi = shape.getPathIterator(null, 0.75);
        double[] c = new double[6];
        while (!pi.isDone()) {
            int type = pi.currentSegment(c);
            if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO) {
                if (clip == null || clip.contains(c[0], c[1])) {
                    glow.addDisc(c[0], c[1], radius, r, g, b, alpha * 0.8);
                }
            }
            pi.next();
        }
    }

    // ---- Scharfe Kathoden-Konturen + Geister-Stapel ----

    private void paintCrispGlyphs(Graphics2D g2, Tube t, Rectangle inner, Shape tubeShape) {
        Shape oldClip = g2.getClip();
        g2.clip(tubeShape);
        g2.clip(inner);

        double scale = (inner.height * 0.98) / DIGIT_REF_HEIGHT;
        double cx = inner.getCenterX();
        double baselineY = inner.y + inner.height * 0.92;
        double warm = t.warmup;
        double flick = t.flickerAlpha;
        Color core = FColors.lighten(glowColor, 0.55f);

        if (ghostStackVisible && !t.warmingUp) {
            int base = (t.progress >= 1.0) ? t.shownDigit : t.toDigit;
            if (base >= 0) {
                paintGhostDigit(g2, (base + 1) % 10, cx, baselineY, scale);
                paintGhostDigit(g2, (base + 9) % 10, cx, baselineY, scale);
            }
        }

        if (t.warmingUp) {
            drawGlyphCore(g2, transformedDigit(t.warmupRandomDigit, cx, baselineY, scale), core, flick * 0.95);
            g2.setClip(oldClip);
            return;
        }

        if (t.rolling) {
            int steps = Math.abs(t.rollSteps);
            int dir = t.rollSteps >= 0 ? 1 : -1;
            double pos = t.progress * steps;
            int k0 = (int) Math.floor(pos);
            double frac = pos - k0;
            int k1 = Math.min(k0 + 1, steps);
            int digit0 = ((t.fromDigit + dir * k0) % 10 + 10) % 10;
            int digit1 = ((t.fromDigit + dir * k1) % 10 + 10) % 10;
            double rowH = inner.height;
            double y0 = baselineY + dir * rowH * frac;
            double y1 = baselineY - dir * rowH * (1 - frac);
            drawGlyphCore(g2, transformedDigit(digit0, cx, y0, scale), core, warm * flick);
            drawGlyphCore(g2, transformedDigit(digit1, cx, y1, scale), core, warm * flick);
        } else if (t.progress < 1.0) {
            double oldAlpha = Math.pow(1.0 - t.progress, 1.6);
            double newAlpha = Math.pow(t.progress, 0.8);
            drawGlyphCore(g2, transformedDigit(t.fromDigit, cx, baselineY, scale), core, oldAlpha * warm * flick);
            drawGlyphCore(g2, transformedDigit(t.toDigit, cx, baselineY, scale), core, newAlpha * warm * flick);
        } else {
            drawGlyphCore(g2, transformedDigit(t.shownDigit, cx, baselineY, scale), core, warm * flick);
        }

        g2.setClip(oldClip);
    }

    private void drawGlyphCore(Graphics2D g2, Shape shape, Color core, double alpha) {
        if (shape == null || alpha <= 0.01) {
            return;
        }
        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1.0, alpha)));
        g2.setColor(FColors.withAlpha(core, 40));
        g2.fill(shape);
        g2.setColor(core);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(shape);
        g2.setComposite(oldComp);
    }

    private void paintGhostDigit(Graphics2D g2, int digit, double cx, double baselineY, double scale) {
        Shape s = transformedDigit(digit, cx, baselineY, scale);
        if (s == null) {
            return;
        }
        g2.setColor(new Color(150, 190, 220, 16));
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(s);
    }

    // ---- Glas, Sockel, Gehäuse ----

    private Shape buildTubeShape(int x, int y, int w, int h) {
        double archH = w * 0.55;
        RoundRectangle2D lower = new RoundRectangle2D.Double(
                x, y + archH * 0.55, w, h - archH * 0.55, w * 0.30, w * 0.30);
        Ellipse2D dome = new Ellipse2D.Double(x, y, w, archH);
        Area tube = new Area(lower);
        tube.add(new Area(dome));
        return tube;
    }

    private void paintTubeShadow(Graphics2D g2, Shape tube) {
        Shape shadow = AffineTransform.getTranslateInstance(2, 3).createTransformedShape(tube);
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fill(shadow);
    }

    private void paintGlassFill(Graphics2D g2, Shape tube) {
        g2.setColor(glassBody);
        g2.fill(tube);
    }

    private void paintGlassRimAndShine(Graphics2D g2, Shape tube, int x, int y, int w, int h) {
        Shape oldClip = g2.getClip();
        g2.clip(tube);

        GradientPaint shine = new GradientPaint(x, y, glassHighlight, x + w * 0.35f, y, new Color(255, 255, 255, 0));
        g2.setPaint(shine);
        g2.fillRect(x, y, (int) (w * 0.4), h);

        GradientPaint darkSide = new GradientPaint(
                x + w * 0.72f, y, new Color(0, 0, 0, 0), x + w, y, new Color(0, 0, 0, 55));
        g2.setPaint(darkSide);
        g2.fillRect(x + (int) (w * 0.6), y, (int) (w * 0.4), h);

        g2.setClip(oldClip);

        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(glassRim);
        g2.draw(tube);
    }

    private void paintTubeOpeningAndReflections(Graphics2D g2, int x, int y, int w) {
        int ringW = (int) (w * 0.5);
        int ringH = (int) (ringW * 0.28);
        int ringX = x + (w - ringW) / 2;
        int ringY = y + (int) (w * 0.10);
        g2.setStroke(new BasicStroke(1.1f));
        g2.setColor(new Color(255, 255, 255, 70));
        g2.drawOval(ringX, ringY, ringW, ringH);
        g2.setColor(new Color(140, 200, 255, 90));
        g2.drawOval(ringX, ringY + 2, ringW, ringH);

        int hlW = (int) (w * 0.16);
        g2.setColor(new Color(255, 255, 255, 150));
        g2.fillOval(x + (int) (w * 0.16), y + (int) (w * 0.14), hlW, (int) (hlW * 1.6));

        int hl2W = (int) (w * 0.22);
        g2.setColor(new Color(255, 255, 255, 35));
        g2.fillOval(x + (int) (w * 0.10), y + (int) (w * 1.1), hl2W, (int) (hl2W * 2.0));
    }

    private void paintPins(Graphics2D g2, int x, int y, int w, int pinAreaH) {
        int pinCount = 4;
        int pinW = Math.max(2, w / 14);
        int gap = w / (pinCount + 1);
        for (int i = 0; i < pinCount; i++) {
            int px = x + gap * (i + 1) - pinW / 2;
            GradientPaint pin = new GradientPaint(
                    px, y, FColors.lighten(pinColor, 0.3f), px + pinW, y, FColors.darken(pinColor, 0.25f));
            g2.setPaint(pin);
            g2.fillRoundRect(px, y, pinW, pinAreaH, pinW / 2, pinW / 2);
        }
    }

    private void paintBasePlate(Graphics2D g2, int startX, int y, int totalWidth, int baseH, int tw) {
        RoundRectangle2D plate = new RoundRectangle2D.Double(
                startX - tw * 0.15, y, totalWidth + tw * 0.3, baseH, baseH * 0.5, baseH * 0.5);
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fill(AffineTransform.getTranslateInstance(1, 2).createTransformedShape(plate));

        GradientPaint grad = new GradientPaint(
                0, (float) y, FColors.lighten(baseColor, 0.15f), 0, (float) (y + baseH), FColors.darken(baseColor, 0.2f));
        g2.setPaint(grad);
        g2.fill(plate);
        g2.setColor(new Color(0, 0, 0, 90));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(plate);
    }

    private void paintCase(Graphics2D g2, int x, int y, int w, int h) {
        RoundRectangle2D caseShape = new RoundRectangle2D.Double(x, y, w, h, 16, 16);
        GradientPaint grad = new GradientPaint(
                0, (float) y, FColors.lighten(caseColor, 0.08f), 0, (float) (y + h), FColors.darken(caseColor, 0.15f));
        g2.setPaint(grad);
        g2.fill(caseShape);
        g2.setColor(new Color(0, 0, 0, 120));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(caseShape);

        int screwD = 5;
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillOval(x + 6, y + 6, screwD, screwD);
        g2.fillOval(x + w - 6 - screwD, y + 6, screwD, screwD);
        g2.fillOval(x + 6, y + h - 6 - screwD, screwD, screwD);
        g2.fillOval(x + w - 6 - screwD, y + h - 6 - screwD, screwD, screwD);
    }

    // ======================================================================
    // Interner Animationszustand pro Röhre
    // ======================================================================

    private static final class Tube {
        int shownDigit = -1;
        int fromDigit = -1;
        int toDigit = -1;
        double progress = 1.0;
        boolean rolling = false;
        int rollSteps = 0;

        double flickerAlpha = 1.0;
        double flickerTarget = 1.0;
        int flickerCooldown = 0;

        double warmup = 1.0;
        boolean warmingUp = false;
        int warmupTicksRemaining = 0;
        int warmupDigitTimer = 0;
        int warmupRandomDigit = 0;

        final Random rnd = new Random();

        void startTransition(int newDigit, FNixieTransitionMode mode, int maxRollSteps) {
            int from = (progress >= 1.0) ? shownDigit : toDigit;
            if (from == newDigit && progress >= 1.0) {
                return;
            }
            fromDigit = from;
            toDigit = newDigit;
            progress = 0.0;
            rolling = false;
            rollSteps = 0;

            if (from >= 0 && newDigit >= 0 && mode != FNixieTransitionMode.CROSSFADE) {
                int fwd = ((newDigit - from) % 10 + 10) % 10;
                int bwd = ((from - newDigit) % 10 + 10) % 10;
                int steps = Math.min(fwd, bwd);
                boolean useRoll = (mode == FNixieTransitionMode.ODOMETER)
                        || (mode == FNixieTransitionMode.AUTO && steps > 0 && steps <= maxRollSteps);
                if (useRoll && steps > 0) {
                    rolling = true;
                    rollSteps = (fwd <= bwd) ? fwd : -bwd;
                }
            }
        }

        void startWarmUp(int staggerTicks) {
            warmingUp = true;
            warmupTicksRemaining = 40 + staggerTicks;
            warmupDigitTimer = staggerTicks;
            warmup = 0.05;
        }

        boolean tick(boolean flickerEnabled, float flickerIntensity) {
            boolean moving = false;

            if (progress < 1.0) {
                progress += (1.0 - progress) * 0.16;
                if (1.0 - progress < 0.012) {
                    progress = 1.0;
                    shownDigit = toDigit;
                    rolling = false;
                }
                moving = true;
            }

            if (warmingUp) {
                warmupDigitTimer--;
                if (warmupDigitTimer <= 0) {
                    warmupRandomDigit = rnd.nextInt(10);
                    warmupDigitTimer = 3 + rnd.nextInt(5);
                }
                warmup += (0.35 - warmup) * 0.10 + (rnd.nextDouble() - 0.5) * 0.10;
                if (warmup < 0.03) {
                    warmup = 0.03;
                }
                if (warmup > 1.0) {
                    warmup = 1.0;
                }
                warmupTicksRemaining--;
                if (warmupTicksRemaining <= 0) {
                    warmingUp = false;
                    warmup = 1.0;
                }
                moving = true;
            } else if (warmup < 1.0) {
                warmup += (1.0 - warmup) * 0.14;
                if (1.0 - warmup < 0.01) {
                    warmup = 1.0;
                }
                moving = true;
            }

            if (flickerEnabled) {
                flickerCooldown--;
                if (flickerCooldown <= 0) {
                    if (rnd.nextDouble() < 0.05) {
                        flickerTarget = 1.0 - (0.12 + rnd.nextDouble() * 0.5) * flickerIntensity;
                        flickerCooldown = 2 + rnd.nextInt(5);
                    } else {
                        flickerTarget = 1.0;
                        flickerCooldown = 5 + rnd.nextInt(12);
                    }
                }
                flickerAlpha += (flickerTarget - flickerAlpha) * 0.35;
                if (Math.abs(flickerTarget - flickerAlpha) > 0.01 || flickerTarget < 0.999) {
                    moving = true;
                }
            } else if (flickerAlpha < 1.0) {
                flickerAlpha += (1.0 - flickerAlpha) * 0.3;
                moving = true;
            } else {
                flickerAlpha = 1.0;
            }

            return moving;
        }
    }
}
