package com.dan.frangeslider;

import com.dan.fdal.color.PaletteDTO;
import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * FRangeSlider — horizontaler Bereichs-Slider im ReagenzglasBar-Look.
 *
 * Zwei Glasthumbs auf einer glasierten Spur; die Fuellzone dazwischen ist
 * ein animiertes Liquid mit Oberflaechenwelle, aufsteigenden Blasen und
 * Schaumkrone. Beide Griffe gleiten mit Overshoot-Easing zu ihrer
 * Zielposition (progress += (target - progress) * speed, mit Ueberschwingen).
 *
 * Ein einziger 16ms-Timer treibt alle Effekte: Griff-Glide (2x), Hover,
 * Press, Wellenoffset, Blasen, Ripples, Glow-Puls.
 */
public class FRangeSlider extends JComponent {

    private enum Grip { NONE, LOW, HIGH, RANGE }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    private DefaultFRangeModel model = new DefaultFRangeModel();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            String n = evt.getPropertyName();
            if ("lowValue".equals(n) || "highValue".equals(n)) {
                lowTarget = model.getLowFraction();
                highTarget = model.getHighFraction();
                ensureRunning();
                fireStateChanged();
            } else {
                repaint();
            }
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            if (!customColorsLocked) {
                pullThemeColors();
            }
            repaint();
        }
    };

    // ------------------------------------------------------------------
    // Farben (aus Theme, ueberschreibbar; Lock wie bei FSlider)
    // ------------------------------------------------------------------

    private Color liquidColorTop;
    private Color liquidColorBottom;
    private Color glassRim;
    private Color glassBody;
    private Color glassHighlight;
    private Color shadowColor;
    private Color rippleColor;
    private Color glowColor;
    private Color foamColor;
    private Color trackColor;
    private Color textColor;
    private boolean customColorsLocked = false;

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    private FRangeSliderVariant variant = FRangeSliderVariant.STANDARD;
    private FRangeSliderLabelFormatter labelFormatter = FRangeSliderLabelFormatter.DEFAULT;
    private int arc = 12;
    private int thumbSize = 20;
    private int trackThickness = 10;
    private float rimStrokeWidth = 1.6f;
    private int shadowOffset = 3;
    private boolean hoverEnabled = true;
    private boolean rippleEnabled = true;
    private boolean glowEnabled = true;
    private boolean animated = true;
    private boolean showValueBubble = true;
    private boolean idleWaveEnabled = true;
    private int tickCount = 6;
    private int keyStep = 1;
    private int keyShiftStep = 10;

    // Easing-Tuning
    private double hoverEaseIn = 0.18;
    private double hoverEaseOut = 0.14;
    private double glideSpeed = 0.28;
    private double overshoot = 0.10;
    private double rippleSpeed = 0.14;
    private double rippleFade = 0.045;
    private double waveSpeed = 0.06;

    // ------------------------------------------------------------------
    // Animationszustand
    // ------------------------------------------------------------------

    private Timer timer;
    private double lowFrac = 0.2;      // gezeichnete Position 0..1
    private double highFrac = 0.8;
    private double lowTarget = 0.2;    // Zielposition aus Model
    private double highTarget = 0.8;
    private double lowVel = 0.0;       // Geschwindigkeit fuer Overshoot
    private double highVel = 0.0;
    private double hoverLow = 0.0;
    private double hoverHigh = 0.0;
    private double pressLow = 0.0;
    private double pressHigh = 0.0;
    private double waveOffset = 0.0;
    private double glowPulse = 0.0;

    private Grip hoverGrip = Grip.NONE;
    private Grip activeGrip = Grip.NONE;
    private int dragAnchorPx = 0;
    private int dragAnchorLow = 0;
    private int dragAnchorHigh = 0;
    private Grip focusGrip = Grip.LOW;

    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final List<Ripple> ripples = new ArrayList<Ripple>();
    private final Random rnd = new Random();

    // ------------------------------------------------------------------
    // Konstruktion
    // ------------------------------------------------------------------

    public FRangeSlider() {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(280, 64));
        pullThemeColors();
        model.addPropertyChangeListener(modelListener);
        lowTarget = lowFrac = model.getLowFraction();
        highTarget = highFrac = model.getHighFraction();
        installTimer();
        installMouse();
        installKeyboard();
        installFocus();
    }

    public FRangeSlider(int min, int max, int low, int high) {
        this();
        model.setBounds(min, max);
        model.setRange(low, high);
        lowTarget = lowFrac = model.getLowFraction();
        highTarget = highFrac = model.getHighFraction();
    }

    public FRangeSlider(PaletteDTO palette) {
        this();
        applyPalette(palette);
    }

    private void installTimer() {
        int interval = FTheme.getInstance().getAnimationConfig().timerIntervalMs;
        if (interval <= 0) {
            interval = 16;
        }
        timer = new Timer(interval, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        timer.setRepeats(true);
    }

    private void pullThemeColors() {
        FTheme t = FTheme.getInstance();
        liquidColorTop = t.getPrimary();
        liquidColorBottom = t.getAccent();
        glassRim = t.getGlassRim();
        glassBody = t.getGlassBody();
        glassHighlight = t.getGlassHighlight();
        shadowColor = t.getShadow();
        rippleColor = t.getRipple();
        glowColor = t.getGlow();
        foamColor = FColors.lighten(t.getPrimary(), 0.4f);
        trackColor = t.getSurface();
        textColor = t.getText();
    }

    /**
     * Uebernimmt die Endpunkte einer COLOR_ADMIN-Palette als Liquid-Verlauf:
     * erste Farbe = links (Bottom), letzte Farbe = rechts (Top).
     */
    public void applyPalette(PaletteDTO palette) {
        if (palette == null) {
            return;
        }
        List<Color> colors = palette.toAwtColors();
        if (colors.isEmpty()) {
            return;
        }
        liquidColorBottom = colors.get(0);
        liquidColorTop = colors.get(colors.size() - 1);
        customColorsLocked = true;
        repaint();
    }

    // ------------------------------------------------------------------
    // Theme-Binding: GC-sicher
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Animations-Tick
    // ------------------------------------------------------------------

    private void tick() {
        FAnimationConfig anim = FTheme.getInstance().getAnimationConfig();
        boolean busy = false;

        // Griff-Glide mit Overshoot: Feder-artiges Einschwingen
        double[] lowRes = glideWithOvershoot(lowFrac, lowVel, lowTarget, anim);
        lowFrac = lowRes[0];
        lowVel = lowRes[1];
        if (lowRes[2] > 0.5) {
            busy = true;
        }

        double[] highRes = glideWithOvershoot(highFrac, highVel, highTarget, anim);
        highFrac = highRes[0];
        highVel = highRes[1];
        if (highRes[2] > 0.5) {
            busy = true;
        }

        // Hover/Press je Griff
        busy |= easeToward(hoverLow, hoverTargetFor(Grip.LOW), anim, LOW_HOVER);
        busy |= easeToward(hoverHigh, hoverTargetFor(Grip.HIGH), anim, HIGH_HOVER);
        busy |= easeToward(pressLow, activeGrip == Grip.LOW ? 1.0 : 0.0, anim, LOW_PRESS);
        busy |= easeToward(pressHigh, activeGrip == Grip.HIGH ? 1.0 : 0.0, anim, HIGH_PRESS);

        // Oberflaechenwelle des Liquids
        if (animated && (idleWaveEnabled || busy || !ripples.isEmpty())) {
            waveOffset += waveSpeed;
            if (waveOffset > Math.PI * 2) {
                waveOffset -= Math.PI * 2;
            }
            if (idleWaveEnabled) {
                busy = true;
            }
        }

        // Glow-Puls bei aktivem Griff
        if (glowEnabled && activeGrip != Grip.NONE && animated) {
            glowPulse += 0.10;
            if (glowPulse > Math.PI * 2) {
                glowPulse -= Math.PI * 2;
            }
            busy = true;
        }

        // Blasen aufsteigen lassen (nur wenn Fuellzone breit genug)
        if (animated && variant.showBubbles) {
            updateBubbles();
            if (!bubbles.isEmpty()) {
                busy = true;
            }
        }

        // Ripples ausbreiten + verblassen
        if (!ripples.isEmpty()) {
            Iterator<Ripple> it = ripples.iterator();
            while (it.hasNext()) {
                Ripple r = it.next();
                r.radius += r.maxRadius * rippleSpeed;
                r.alpha -= rippleFade;
                if (r.alpha <= 0 || r.radius >= r.maxRadius) {
                    it.remove();
                }
            }
            busy = true;
        }

        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    // Overshoot-Glide: einfache kritisch-gedaempfte Feder
    private double[] glideWithOvershoot(double pos, double vel, double target, FAnimationConfig anim) {
        if (!animated) {
            return new double[]{target, 0.0, 0.0};
        }
        double dist = target - pos;
        if (Math.abs(dist) < anim.settleThreshold && Math.abs(vel) < anim.settleThreshold) {
            return new double[]{target, 0.0, 0.0};
        }
        double stiffness = glideSpeed;
        double damping = 1.0 - (overshoot * 1.4);   // weniger Daempfung => mehr Ueberschwingen
        vel += dist * stiffness;
        vel *= damping;
        pos += vel;
        return new double[]{pos, vel, 1.0};
    }

    // progress-Feld-Adressierung ueber kleine Konstanten (kein Boxing im Tick)
    private static final int LOW_HOVER = 0, HIGH_HOVER = 1, LOW_PRESS = 2, HIGH_PRESS = 3;

    private boolean easeToward(double current, double target, FAnimationConfig anim, int field) {
        double dist = target - current;
        if (Math.abs(dist) < anim.settleThreshold) {
            store(field, target);
            return false;
        }
        double speed = (dist > 0) ? anim.hoverEaseIn : anim.hoverEaseOut;
        store(field, current + dist * speed);
        return true;
    }

    private void store(int field, double v) {
        switch (field) {
            case LOW_HOVER:  hoverLow = v; break;
            case HIGH_HOVER: hoverHigh = v; break;
            case LOW_PRESS:  pressLow = v; break;
            case HIGH_PRESS: pressHigh = v; break;
            default: break;
        }
    }

    private double hoverTargetFor(Grip g) {
        if (!hoverEnabled) {
            return 0.0;
        }
        boolean on = (hoverGrip == g) || (activeGrip == g) || (isFocusOwner() && focusGrip == g);
        return on ? 1.0 : 0.0;
    }

    private void updateBubbles() {
        int[] tr = trackBounds();
        int trackX = tr[0], trackY = tr[1], trackW = tr[2], trackH = tr[3];
        int fillLeft = (int) (trackX + lowFrac * trackW);
        int fillRight = (int) (trackX + highFrac * trackW);
        int fillW = fillRight - fillLeft;

        // Neue Blase spawnen, wenn Fuellzone breit genug
        if (fillW > 30 && rnd.nextInt(100) < 6) {
            Bubble b = new Bubble();
            b.x = fillLeft + 4 + rnd.nextInt(Math.max(1, fillW - 8));
            b.y = trackY + trackThickness;
            b.radius = 1.2f + rnd.nextFloat() * 2.0f;
            b.speed = 0.4f + rnd.nextFloat() * 0.8f;
            b.alpha = 0.5f + rnd.nextFloat() * 0.3f;
            bubbles.add(b);
        }
        Iterator<Bubble> it = bubbles.iterator();
        while (it.hasNext()) {
            Bubble b = it.next();
            b.y -= b.speed;
            b.alpha -= 0.012f;
            // Blase verschwindet, wenn ausserhalb der Fuellzone gedriftet
            if (b.alpha <= 0 || b.y < trackY || b.x < fillLeft || b.x > fillRight) {
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------
    // Eingabe
    // ------------------------------------------------------------------

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Grip g = gripAt(e.getX(), e.getY());
                if (g != hoverGrip) {
                    hoverGrip = g;
                    ensureRunning();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverGrip = Grip.NONE;
                ensureRunning();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                Grip g = gripAt(e.getX(), e.getY());
                if (g == Grip.NONE) {
                    // Klick auf die Spur: naeheren Griff dorthin bewegen
                    g = nearestGrip(e.getX());
                    moveGripToPixel(g, e.getX());
                }
                activeGrip = g;
                focusGrip = (g == Grip.HIGH) ? Grip.HIGH : Grip.LOW;
                dragAnchorPx = e.getX();
                dragAnchorLow = model.getLowValue();
                dragAnchorHigh = model.getHighValue();
                spawnRipple(e.getX(), e.getY());
                ensureRunning();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                activeGrip = Grip.NONE;
                ensureRunning();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (activeGrip == Grip.LOW || activeGrip == Grip.HIGH) {
                    moveGripToPixel(activeGrip, e.getX());
                } else if (activeGrip == Grip.RANGE) {
                    dragRange(e.getX());
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    private void installKeyboard() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int step = e.isShiftDown() ? keyShiftStep : keyStep;
                boolean high = (focusGrip == Grip.HIGH);
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:
                    case KeyEvent.VK_DOWN:
                        if (high) {
                            model.setHighValue(model.getHighValue() - step);
                        } else {
                            model.setLowValue(model.getLowValue() - step);
                        }
                        break;
                    case KeyEvent.VK_RIGHT:
                    case KeyEvent.VK_UP:
                        if (high) {
                            model.setHighValue(model.getHighValue() + step);
                        } else {
                            model.setLowValue(model.getLowValue() + step);
                        }
                        break;
                    case KeyEvent.VK_TAB:
                        // regulaerer Fokuswechsel bleibt; hier nur intern umschalten
                        break;
                    case KeyEvent.VK_HOME:
                        if (high) {
                            model.setHighValue(model.getLowValue());
                        } else {
                            model.setLowValue(model.getMinimum());
                        }
                        break;
                    case KeyEvent.VK_END:
                        if (high) {
                            model.setHighValue(model.getMaximum());
                        } else {
                            model.setHighValue(model.getHighValue());
                        }
                        break;
                    case KeyEvent.VK_SPACE:
                        // Fokus zwischen den Griffen umschalten
                        focusGrip = high ? Grip.LOW : Grip.HIGH;
                        ensureRunning();
                        break;
                    default:
                        break;
                }
            }
        });
    }

    private void installFocus() {
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                ensureRunning();
            }

            @Override
            public void focusLost(FocusEvent e) {
                ensureRunning();
            }
        });
    }

    private Grip gripAt(int px, int py) {
        int[] tr = trackBounds();
        int cy = tr[1] + tr[3] / 2;
        int lowX = (int) (tr[0] + lowFrac * tr[2]);
        int highX = (int) (tr[0] + highFrac * tr[2]);
        int r = thumbSize;
        if (dist(px, py, lowX, cy) <= r && Math.abs(lowX - highX) > 2 ? dist(px, py, lowX, cy) <= dist(px, py, highX, cy) : dist(px, py, lowX, cy) <= r) {
            if (dist(px, py, lowX, cy) <= r) {
                return Grip.LOW;
            }
        }
        if (dist(px, py, highX, cy) <= r) {
            return Grip.HIGH;
        }
        if (dist(px, py, lowX, cy) <= r) {
            return Grip.LOW;
        }
        // Innerhalb der Fuellzone => ganzen Bereich schieben
        if (px > lowX && px < highX && Math.abs(py - cy) <= tr[3]) {
            return Grip.RANGE;
        }
        return Grip.NONE;
    }

    private Grip nearestGrip(int px) {
        int[] tr = trackBounds();
        int lowX = (int) (tr[0] + lowFrac * tr[2]);
        int highX = (int) (tr[0] + highFrac * tr[2]);
        return (Math.abs(px - lowX) <= Math.abs(px - highX)) ? Grip.LOW : Grip.HIGH;
    }

    private void moveGripToPixel(Grip g, int px) {
        int[] tr = trackBounds();
        double frac = clamp01((double) (px - tr[0]) / (double) tr[2]);
        int value = model.getMinimum() + (int) Math.round(frac * (model.getMaximum() - model.getMinimum()));
        if (g == Grip.LOW) {
            model.setLowValue(value);
        } else if (g == Grip.HIGH) {
            model.setHighValue(value);
        }
    }

    private void dragRange(int px) {
        int[] tr = trackBounds();
        double range = model.getMaximum() - model.getMinimum();
        int deltaVal = (int) Math.round((double) (px - dragAnchorPx) / tr[2] * range);
        int width = dragAnchorHigh - dragAnchorLow;
        int newLow = dragAnchorLow + deltaVal;
        int newHigh = dragAnchorHigh + deltaVal;
        // Bereich als Ganzes klemmen, Breite erhalten
        if (newLow < model.getMinimum()) {
            newLow = model.getMinimum();
            newHigh = newLow + width;
        }
        if (newHigh > model.getMaximum()) {
            newHigh = model.getMaximum();
            newLow = newHigh - width;
        }
        model.setRange(newLow, newHigh);
    }

    private void spawnRipple(int px, int py) {
        if (!rippleEnabled) {
            return;
        }
        Ripple r = new Ripple();
        r.x = px;
        r.y = py;
        r.radius = thumbSize * 0.4f;
        r.maxRadius = thumbSize * 2.2f;
        r.alpha = 0.5f;
        ripples.add(r);
    }

    // ------------------------------------------------------------------
    // Geometrie
    // ------------------------------------------------------------------

    /** Spur-Rechteck {x, y, w, h}. */
    private int[] trackBounds() {
        int pad = thumbSize / 2 + 4;
        int w = getWidth();
        int h = getHeight();
        int trackW = Math.max(20, w - 2 * pad);
        int th = (variant != null) ? variant.trackThickness : trackThickness;
        int bubbleTop = (showValueBubble ? 18 : 0);
        int trackY = bubbleTop + (h - bubbleTop - th) / 2;
        return new int[]{pad, trackY, trackW, th};
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int[] tr = trackBounds();
            int trackX = tr[0], trackY = tr[1], trackW = tr[2], trackH = tr[3];
            int fillLeft = (int) (trackX + lowFrac * trackW);
            int fillRight = (int) (trackX + highFrac * trackW);
            int cy = trackY + trackH / 2;

            paintTrackShadow(g2, trackX, trackY, trackW, trackH);
            paintTrackGroove(g2, trackX, trackY, trackW, trackH);
            paintLiquidFill(g2, trackX, trackY, trackW, trackH, fillLeft, fillRight);
            if (variant.showTicks) {
                paintTicks(g2, trackX, trackY, trackW, trackH);
            }
            paintRipples(g2, trackX, trackY, trackW, trackH);
            paintThumb(g2, fillLeft, cy, Grip.LOW, hoverLow, pressLow);
            paintThumb(g2, fillRight, cy, Grip.HIGH, hoverHigh, pressHigh);
            if (showValueBubble) {
                paintValueBubble(g2, fillLeft, trackY, Grip.LOW);
                paintValueBubble(g2, fillRight, trackY, Grip.HIGH);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintTrackShadow(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(FColors.withAlpha(shadowColor, 60));
        g2.fill(new RoundRectangle2D.Float(x, y + shadowOffset * 0.5f, w, h, h, h));
    }

    private void paintTrackGroove(Graphics2D g2, int x, int y, int w, int h) {
        RoundRectangle2D groove = new RoundRectangle2D.Float(x, y, w, h, h, h);
        g2.setColor(FColors.withAlpha(trackColor, 235));
        g2.fill(groove);
        g2.setColor(FColors.withAlpha(glassBody, 120));
        g2.fill(groove);
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(FColors.withAlpha(glassRim, 150));
        g2.draw(groove);
    }

    private void paintLiquidFill(Graphics2D g2, int trackX, int trackY, int trackW, int trackH,
                                 int fillLeft, int fillRight) {
        int fillW = fillRight - fillLeft;
        if (fillW <= 1) {
            return;
        }
        RoundRectangle2D fillClip = new RoundRectangle2D.Float(
                fillLeft, trackY, fillW, trackH, trackH, trackH);
        Shape oldClip = g2.getClip();
        g2.clip(fillClip);

        // Liquid-Verlauf ueber die Fuellzone (Bottom links -> Top rechts)
        Paint old = g2.getPaint();
        g2.setPaint(new LinearGradientPaint(
                fillLeft, trackY, fillRight, trackY,
                new float[]{0f, 1f},
                new Color[]{liquidColorBottom, liquidColorTop}));
        g2.fill(fillClip);

        // Oberflaechenwelle: gewellte Oberkante der Fuellzone
        if (animated) {
            Path2D wave = new Path2D.Float();
            double amp = Math.max(1.0, trackH * 0.16);
            wave.moveTo(fillLeft, trackY);
            int steps = Math.max(4, fillW / 6);
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                double px = fillLeft + t * fillW;
                double py = trackY + amp * Math.sin(waveOffset + t * Math.PI * 3.0);
                wave.lineTo(px, py);
            }
            wave.lineTo(fillRight, trackY + trackH);
            wave.lineTo(fillLeft, trackY + trackH);
            wave.closePath();
            g2.setColor(FColors.withAlpha(glassHighlight, 40));
            g2.fill(wave);
        }

        // Schaumkrone an beiden Innenraendern
        g2.setColor(FColors.withAlpha(foamColor, 90));
        g2.fill(new Ellipse2D.Float(fillLeft + 1, trackY + 1, 4, trackH - 2));
        g2.fill(new Ellipse2D.Float(fillRight - 5, trackY + 1, 4, trackH - 2));

        // Blasen
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble b = bubbles.get(i);
            g2.setColor(FColors.withAlpha(glassHighlight, (int) (b.alpha * 255)));
            g2.fill(new Ellipse2D.Float(b.x - b.radius, b.y - b.radius, b.radius * 2, b.radius * 2));
        }

        // Glanzstreifen oben in der Fuellzone
        g2.setColor(FColors.withAlpha(glassHighlight, 55));
        g2.fill(new RoundRectangle2D.Float(fillLeft + 2, trackY + 1, fillW - 4, trackH * 0.35f,
                trackH * 0.3f, trackH * 0.3f));

        g2.setPaint(old);
        g2.setClip(oldClip);
    }

    private void paintTicks(Graphics2D g2, int x, int y, int w, int h) {
        int ticks = Math.max(2, tickCount);
        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(FColors.withAlpha(textColor, 130));
        for (int i = 0; i < ticks; i++) {
            double t = (double) i / (ticks - 1);
            int tx = (int) (x + t * w);
            g2.drawLine(tx, y + h + 2, tx, y + h + 5);
            int val = model.getMinimum() + (int) Math.round(t * (model.getMaximum() - model.getMinimum()));
            String s = labelFormatter.format(val);
            g2.drawString(s, tx - fm.stringWidth(s) / 2, y + h + 6 + fm.getAscent());
        }
    }

    private void paintRipples(Graphics2D g2, int trackX, int trackY, int trackW, int trackH) {
        if (ripples.isEmpty()) {
            return;
        }
        RoundRectangle2D clip = new RoundRectangle2D.Float(trackX, trackY, trackW, trackH, trackH, trackH);
        Shape oldClip = g2.getClip();
        g2.clip(clip);
        for (int i = 0; i < ripples.size(); i++) {
            Ripple r = ripples.get(i);
            g2.setColor(FColors.withAlpha(rippleColor, (int) (r.alpha * 180)));
            g2.fill(new Ellipse2D.Float(r.x - r.radius, r.y - r.radius, r.radius * 2, r.radius * 2));
        }
        g2.setClip(oldClip);
    }

    private void paintThumb(Graphics2D g2, int cx, int cy, Grip grip, double hover, double press) {
        double sink = 1.0 - press * 0.10;
        float d = (float) (thumbSize * (1.0 + hover * 0.12) * sink);
        float r = d / 2f;

        // Glow-Halo (Ring, ueberdeckt den Thumb nicht)
        double glowAlpha = hover;
        if (activeGrip == grip && glowEnabled) {
            glowAlpha = Math.max(glowAlpha, 0.55 + 0.35 * Math.sin(glowPulse));
        }
        if (glowEnabled && glowAlpha > 0.02) {
            float gr = r * 2.2f;
            Area halo = new Area(new Ellipse2D.Float(cx - gr, cy - gr, gr * 2, gr * 2));
            halo.subtract(new Area(new Ellipse2D.Float(cx - r, cy - r, d, d)));
            g2.setColor(FColors.withAlpha(glowColor, (int) (85 * glowAlpha)));
            g2.fill(halo);
        }

        // Schatten
        g2.setColor(FColors.withAlpha(shadowColor, 80));
        g2.fill(new Ellipse2D.Float(cx - r + shadowOffset * 0.4f, cy - r + shadowOffset * 0.5f, d, d));

        // Glaskoerper: Verlauf Top->Bottom
        Ellipse2D body = new Ellipse2D.Float(cx - r, cy - r, d, d);
        g2.setPaint(new LinearGradientPaint(
                cx, cy - r, cx, cy + r,
                new float[]{0f, 1f},
                new Color[]{FColors.withAlpha(glassBody, 200), FColors.withAlpha(liquidColorTop, 150)}));
        g2.fill(body);

        // Glanz oben
        g2.setColor(FColors.withAlpha(glassHighlight, 170));
        g2.fill(new Ellipse2D.Float(cx - r * 0.5f, cy - r * 0.7f, r * 0.8f, r * 0.55f));

        // Rim
        g2.setStroke(new BasicStroke(rimStrokeWidth));
        g2.setColor(glassRim);
        g2.draw(body);

        // Fokus-Ring
        if (isFocusOwner() && focusGrip == grip) {
            g2.setStroke(new BasicStroke(1.4f));
            g2.setColor(FColors.withAlpha(glowColor, 200));
            g2.draw(new Ellipse2D.Float(cx - r - 3, cy - r - 3, d + 6, d + 6));
        }
    }

    private void paintValueBubble(Graphics2D g2, int cx, int trackY, Grip grip) {
        double hover = (grip == Grip.LOW) ? hoverLow : hoverHigh;
        boolean focused = isFocusOwner() && focusGrip == grip;
        if (hover < 0.05 && !focused) {
            return;
        }
        int val = (grip == Grip.LOW) ? model.getLowValue() : model.getHighValue();
        String txt = labelFormatter.format(val);

        Font f = FTheme.getInstance().getFont(FFontRole.CAPTION);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(txt);
        int padX = 6, padY = 2;
        int pw = tw + 2 * padX;
        int ph = fm.getHeight() + 2 * padY;
        float px = cx - pw / 2f;
        float py = trackY - ph - 4;
        px = Math.max(1, Math.min(px, getWidth() - pw - 1));

        int a = (int) (255 * Math.min(1.0, Math.max(hover, focused ? 0.9 : 0.0) + 0.2));
        RoundRectangle2D pill = new RoundRectangle2D.Float(px, py, pw, ph, ph, ph);
        g2.setColor(FColors.withAlpha(trackColor, a));
        g2.fill(pill);
        g2.setStroke(new BasicStroke(1.1f));
        g2.setColor(FColors.withAlpha(glassRim, (int) (a * 0.8)));
        g2.draw(pill);
        g2.setColor(FColors.withAlpha(textColor, a));
        g2.drawString(txt, px + padX, py + padY + fm.getAscent());
    }

    // ------------------------------------------------------------------
    // Helfer
    // ------------------------------------------------------------------

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    private static double clamp01(double v) {
        return (v < 0) ? 0 : (v > 1) ? 1 : v;
    }

    private static double dist(int x1, int y1, int x2, int y2) {
        double dx = x1 - x2, dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy);
    }

    // ------------------------------------------------------------------
    // Innere Klassen
    // ------------------------------------------------------------------

    private static final class Bubble {
        float x, y, radius, speed, alpha;
    }

    private static final class Ripple {
        float x, y, radius, maxRadius, alpha;
    }

    // ------------------------------------------------------------------
    // Public API: Model + ChangeListener
    // ------------------------------------------------------------------

    public DefaultFRangeModel getModel() {
        return model;
    }

    public void setModel(DefaultFRangeModel newModel) {
        if (newModel == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        model.removePropertyChangeListener(modelListener);
        model = newModel;
        model.addPropertyChangeListener(modelListener);
        lowTarget = lowFrac = model.getLowFraction();
        highTarget = highFrac = model.getHighFraction();
        ensureRunning();
        repaint();
    }

    public int getLowValue() {
        return model.getLowValue();
    }

    public void setLowValue(int low) {
        model.setLowValue(low);
    }

    public int getHighValue() {
        return model.getHighValue();
    }

    public void setHighValue(int high) {
        model.setHighValue(high);
    }

    public void setRange(int low, int high) {
        model.setRange(low, high);
    }

    public int getMinimum() {
        return model.getMinimum();
    }

    public int getMaximum() {
        return model.getMaximum();
    }

    public void setBounds(int min, int max) {
        model.setBounds(min, max);
        lowTarget = lowFrac = model.getLowFraction();
        highTarget = highFrac = model.getHighFraction();
        repaint();
    }

    public void addChangeListener(ChangeListener l) {
        listenerList.add(ChangeListener.class, l);
    }

    public void removeChangeListener(ChangeListener l) {
        listenerList.remove(ChangeListener.class, l);
    }

    private void fireStateChanged() {
        ChangeEvent event = new ChangeEvent(this);
        Object[] ls = listenerList.getListenerList();
        for (int i = ls.length - 2; i >= 0; i -= 2) {
            if (ls[i] == ChangeListener.class) {
                ((ChangeListener) ls[i + 1]).stateChanged(event);
            }
        }
    }

    // ------------------------------------------------------------------
    // Bean-Getter/Setter (Farben)
    // ------------------------------------------------------------------

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { liquidColorTop = c; customColorsLocked = true; repaint(); }
    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { liquidColorBottom = c; customColorsLocked = true; repaint(); }
    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { glassRim = c; repaint(); }
    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { glassBody = c; repaint(); }
    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { glassHighlight = c; repaint(); }
    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { shadowColor = c; repaint(); }
    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { rippleColor = c; repaint(); }
    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { glowColor = c; repaint(); }
    public Color getFoamColor() { return foamColor; }
    public void setFoamColor(Color c) { foamColor = c; repaint(); }
    public Color getTrackColor() { return trackColor; }
    public void setTrackColor(Color c) { trackColor = c; repaint(); }
    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) { textColor = c; repaint(); }
    public boolean isCustomColorsLocked() { return customColorsLocked; }
    public void setCustomColorsLocked(boolean b) { customColorsLocked = b; }

    // ------------------------------------------------------------------
    // Bean-Getter/Setter (Verhalten/Geometrie)
    // ------------------------------------------------------------------

    public FRangeSliderVariant getVariant() { return variant; }
    public void setVariant(FRangeSliderVariant v) {
        this.variant = (v != null) ? v : FRangeSliderVariant.STANDARD;
        this.trackThickness = this.variant.trackThickness;
        revalidate();
        repaint();
    }

    public FRangeSliderLabelFormatter getLabelFormatter() { return labelFormatter; }
    public void setLabelFormatter(FRangeSliderLabelFormatter f) {
        this.labelFormatter = (f != null) ? f : FRangeSliderLabelFormatter.DEFAULT;
        repaint();
    }

    public int getArc() { return arc; }
    public void setArc(int arc) { this.arc = arc; repaint(); }
    public int getThumbSize() { return thumbSize; }
    public void setThumbSize(int s) { this.thumbSize = Math.max(10, s); revalidate(); repaint(); }
    public int getTrackThickness() { return trackThickness; }
    public void setTrackThickness(int t) { this.trackThickness = Math.max(4, t); revalidate(); repaint(); }
    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float w) { this.rimStrokeWidth = w; repaint(); }
    public int getShadowOffset() { return shadowOffset; }
    public void setShadowOffset(int o) { this.shadowOffset = o; repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { this.hoverEnabled = b; }
    public boolean isRippleEnabled() { return rippleEnabled; }
    public void setRippleEnabled(boolean b) { this.rippleEnabled = b; }
    public boolean isGlowEnabled() { return glowEnabled; }
    public void setGlowEnabled(boolean b) { this.glowEnabled = b; repaint(); }
    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (!b) { lowFrac = lowTarget; highFrac = highTarget; }
        ensureRunning();
        repaint();
    }
    public boolean isShowValueBubble() { return showValueBubble; }
    public void setShowValueBubble(boolean b) { this.showValueBubble = b; revalidate(); repaint(); }
    public boolean isIdleWaveEnabled() { return idleWaveEnabled; }
    public void setIdleWaveEnabled(boolean b) { this.idleWaveEnabled = b; ensureRunning(); }

    public int getTickCount() { return tickCount; }
    public void setTickCount(int c) { this.tickCount = Math.max(2, c); repaint(); }
    public int getKeyStep() { return keyStep; }
    public void setKeyStep(int s) { this.keyStep = Math.max(1, s); }
    public int getKeyShiftStep() { return keyShiftStep; }
    public void setKeyShiftStep(int s) { this.keyShiftStep = Math.max(1, s); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = v; }
    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = v; }
    public double getGlideSpeed() { return glideSpeed; }
    public void setGlideSpeed(double v) { this.glideSpeed = Math.max(0.02, v); }
    public double getOvershoot() { return overshoot; }
    public void setOvershoot(double v) { this.overshoot = Math.max(0.0, Math.min(0.3, v)); }
    public double getRippleSpeed() { return rippleSpeed; }
    public void setRippleSpeed(double v) { this.rippleSpeed = v; }
    public double getRippleFade() { return rippleFade; }
    public void setRippleFade(double v) { this.rippleFade = v; }
    public double getWaveSpeed() { return waveSpeed; }
    public void setWaveSpeed(double v) { this.waveSpeed = v; }
}
