package com.dan.fprogressring;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

import javax.swing.JProgressBar;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Zirkuläre Fortschrittsanzeige im ReagenzglasBar-Look. Nutzt das eingebaute
 * {@link javax.swing.BoundedRangeModel} von {@link JProgressBar} (kein eigenes
 * Model noetig) und animiert Wertaenderungen mit Overshoot + Settle, analog zu
 * {@code FProgressBar} / ReagenzglasBar.
 */
public class FProgressRing extends JProgressBar {

    /** Feuert einmalig, wenn der Ring den Maximalwert vollstaendig erreicht hat. */
    public interface ProgressCompleteListener {
        void progressComplete();
    }

    private enum Phase { IDLE, RISE, SETTLE }

    private static final double RISE_SPEED = 0.055;
    private static final double SETTLE_SPEED = 0.08;
    private static final double RISE_THRESHOLD = 0.003;
    private static final double SETTLE_THRESHOLD = 0.002;

    private FProgressRingVariant variant = FProgressRingVariant.RING;
    private int diameter = 96;
    private float ringStroke = 12f;
    private boolean animated = true;
    private boolean showLabel = true;
    private FProgressRingLabelFormatter labelFormatter = FProgressRingLabelFormatter.percent();
    private boolean glowEnabled = true;
    private float glowIntensity = 0.55f;
    private boolean colorVariableByProgress = false;
    private double overshootFactor = 0.10;
    private boolean customColorsLocked = false;

    private Color liquidColorTop;
    private Color liquidColorBottom;
    private Color trackColor;
    private Color glowColor;
    private Color labelColor;

    private Phase phase = Phase.IDLE;
    private double displayFill = 0.0;
    private double finalFill = 0.0;
    private double targetFill = 0.0;
    private double glowFlash = 0.0;
    private boolean completedFired = false;

    private Timer timer;
    private final FTheme.ThemeListener themeListener = theme -> {
        pullThemeColors();
        repaint();
    };

    private final List<ProgressCompleteListener> completeListeners = new ArrayList<>();

    public FProgressRing() {
        this(FProgressRingVariant.RING);
    }

    public FProgressRing(FProgressRingVariant variant) {
        super();
        this.variant = variant != null ? variant : FProgressRingVariant.RING;
        setOpaque(false);
        setBorder(null);
        setStringPainted(false);
        setFocusable(false);
        pullThemeColors();
        installTimer();
        setPreferredSize(computePreferredSize());
        displayFill = finalFill = targetFill = fractionOf(getValue());
    }

    private void installTimer() {
        timer = new Timer(16, e -> tick());
        timer.setCoalesce(true);
    }

    private double fractionOf(int v) {
        int min = getMinimum(), max = getMaximum();
        int span = Math.max(1, max - min);
        double f = (v - min) / (double) span;
        return f < 0 ? 0 : (f > 1 ? 1 : f);
    }

    @Override
    public void setValue(int n) {
        super.setValue(n);
        double newFinal = fractionOf(getValue());

        if (newFinal < 0.999) {
            completedFired = false;
        }

        if (!animated) {
            displayFill = finalFill = targetFill = newFinal;
            phase = Phase.IDLE;
            checkCompletion();
            repaint();
            return;
        }

        finalFill = newFinal;
        targetFill = Math.min(1.0, finalFill + overshootFactor);
        phase = Phase.RISE;
        ensureRunning();
    }

    /** Setzt den Wert ohne Overshoot-Animation (z. B. bei Initialisierung). */
    public void setValueNoAnimation(int value) {
        boolean prev = animated;
        animated = false;
        try {
            setValue(value);
        } finally {
            animated = prev;
        }
    }

    private void tick() {
        switch (phase) {
            case RISE:
                displayFill += (targetFill - displayFill) * RISE_SPEED;
                if (Math.abs(targetFill - displayFill) < RISE_THRESHOLD) {
                    displayFill = targetFill;
                    phase = Phase.SETTLE;
                }
                break;
            case SETTLE:
                displayFill += (finalFill - displayFill) * SETTLE_SPEED;
                if (Math.abs(finalFill - displayFill) < SETTLE_THRESHOLD) {
                    displayFill = finalFill;
                    phase = Phase.IDLE;
                    checkCompletion();
                }
                break;
            case IDLE:
            default:
                break;
        }
        if (glowFlash > 0.01) {
            glowFlash *= 0.92;
        } else if (glowFlash != 0.0) {
            glowFlash = 0.0;
        }
        repaint();
        ensureRunning();
    }

    private void checkCompletion() {
        if (!completedFired && finalFill >= 0.999) {
            completedFired = true;
            glowFlash = 1.0;
            for (ProgressCompleteListener l : new ArrayList<>(completeListeners)) {
                l.progressComplete();
            }
        }
    }

    private void ensureRunning() {
        boolean needsMotion = phase != Phase.IDLE || glowFlash > 0.01;
        if (needsMotion && isDisplayable()) {
            if (!timer.isRunning()) {
                timer.start();
            }
        } else if (timer.isRunning()) {
            timer.stop();
        }
    }

    private void pullThemeColors() {
        if (customColorsLocked) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        liquidColorTop = theme.getPrimary();
        liquidColorBottom = theme.getAccent();
        glowColor = theme.getGlow();
        trackColor = FColors.withAlpha(theme.getGlassBody(), 90);
        labelColor = theme.getText();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        pullThemeColors();
        FTheme.getInstance().addThemeListener(themeListener);
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        if (timer.isRunning()) {
            timer.stop();
        }
        super.removeNotify();
    }

    private Dimension computePreferredSize() {
        int pad = glowEnabled ? Math.max(4, diameter / 5) : 4;
        int side = diameter + pad * 2;
        return new Dimension(side, side);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return computePreferredSize();
    }

    /** Manueller Glow-Blitz, unabhaengig vom Fortschritt (z. B. externes Erfolgs-Signal). */
    public void flash() {
        glowFlash = 1.0;
        ensureRunning();
        repaint();
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        // Voll-custom: keine Delegierung an die Standard-ProgressBarUI.
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int dim = Math.min(getWidth(), getHeight());
            int inset = Math.max(0, (dim - diameter) / 2);
            g2.translate(inset, inset);

            float baseAlpha = glowEnabled ? clampF(glowIntensity) : 0f;
            float flashAlpha = clampF((float) glowFlash);
            float alphaLevel = Math.max(baseAlpha, flashAlpha);
            if (alphaLevel > 0.01f) {
                paintGlowAura(g2, diameter, alphaLevel);
            }

            variant.paint(g2, diameter, this);

            if (showLabel) {
                paintCenterLabel(g2, diameter / 2f, diameter / 2f);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintGlowAura(Graphics2D g2, int dim, float alphaLevel) {
        float cx = dim / 2f, cy = dim / 2f;
        float glowR = dim * 0.7f;
        Composite oldComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaLevel));
        RadialGradientPaint rg = new RadialGradientPaint(
                new Point2D.Float(cx, cy), glowR,
                new float[]{0f, 1f},
                new Color[]{FIconPaint.alpha(glowColor, 130), FIconPaint.alpha(glowColor, 0)});
        g2.setPaint(rg);
        g2.fillOval((int) (cx - glowR), (int) (cy - glowR), (int) (glowR * 2), (int) (glowR * 2));
        g2.setComposite(oldComposite);
    }

    void paintCenterLabel(Graphics2D g2, float cx, float cy) {
        if (!showLabel) {
            return;
        }
        String text = labelFormatter.format(getValue(), getMinimum(), getMaximum());
        Font font = FTheme.getInstance().getFont(com.dan.fstyle.FFontRole.LABEL);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        float tx = cx - tw / 2f;
        float ty = cy + fm.getAscent() / 2f - fm.getDescent() / 2f;

        g2.setColor(FColors.withAlpha(Color.BLACK, 110));
        g2.drawString(text, tx + 1, ty + 1);
        g2.setColor(labelColor);
        g2.drawString(text, tx, ty);
    }

    /** Liefert das Liquid-Paint fuer den Fortschrittsbogen (Theme- oder progress-abhaengig). */
    Paint resolveLiquidPaint(float x, float y, float w, float h) {
        if (!colorVariableByProgress) {
            return FIconPaint.liquid(x, y, w, h);
        }
        Color resolved = progressColor((float) displayFill);
        Color bottom = FColors.darken(resolved, 0.18f);
        return new java.awt.GradientPaint(x, y, resolved, x, y + h, bottom);
    }

    private static Color progressColor(float frac) {
        Color red = new Color(0xE0, 0x30, 0x30);
        Color yellow = new Color(0xE0, 0xB0, 0x20);
        Color green = new Color(0x1F, 0xB0, 0x66);
        if (frac < 0.5f) {
            return FColors.blend(red, yellow, frac / 0.5f);
        }
        return FColors.blend(yellow, green, (frac - 0.5f) / 0.5f);
    }

    private static float clampF(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // ------------------------------------------------------------------
    // Listener
    // ------------------------------------------------------------------

    public void addProgressCompleteListener(ProgressCompleteListener l) {
        if (l != null) {
            completeListeners.add(l);
        }
    }

    public void removeProgressCompleteListener(ProgressCompleteListener l) {
        completeListeners.remove(l);
    }

    /** Aktuelle animierte Fuellhoehe 0.0..1.0, read-only (z. B. fuer Tests). */
    public double getDisplayFill() {
        return displayFill;
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FProgressRingVariant getVariant() {
        return variant;
    }

    public void setVariant(FProgressRingVariant variant) {
        this.variant = variant != null ? variant : FProgressRingVariant.RING;
        repaint();
    }

    public int getDiameter() {
        return diameter;
    }

    public void setDiameter(int diameter) {
        this.diameter = Math.max(8, diameter);
        setPreferredSize(computePreferredSize());
        revalidate();
        repaint();
    }

    public float getRingStroke() {
        return ringStroke;
    }

    public void setRingStroke(float ringStroke) {
        this.ringStroke = Math.max(1f, ringStroke);
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public boolean isShowLabel() {
        return showLabel;
    }

    public void setShowLabel(boolean showLabel) {
        this.showLabel = showLabel;
        repaint();
    }

    public FProgressRingLabelFormatter getLabelFormatter() {
        return labelFormatter;
    }

    public void setLabelFormatter(FProgressRingLabelFormatter labelFormatter) {
        this.labelFormatter = labelFormatter != null ? labelFormatter : FProgressRingLabelFormatter.percent();
        repaint();
    }

    public boolean isGlowEnabled() {
        return glowEnabled;
    }

    public void setGlowEnabled(boolean glowEnabled) {
        this.glowEnabled = glowEnabled;
        setPreferredSize(computePreferredSize());
        revalidate();
        repaint();
    }

    public float getGlowIntensity() {
        return glowIntensity;
    }

    public void setGlowIntensity(float glowIntensity) {
        this.glowIntensity = clampF(glowIntensity);
        repaint();
    }

    public boolean isColorVariableByProgress() {
        return colorVariableByProgress;
    }

    public void setColorVariableByProgress(boolean colorVariableByProgress) {
        this.colorVariableByProgress = colorVariableByProgress;
        repaint();
    }

    public double getOvershootFactor() {
        return overshootFactor;
    }

    public void setOvershootFactor(double overshootFactor) {
        this.overshootFactor = Math.max(0.0, Math.min(0.30, overshootFactor));
    }

    public boolean isCustomColorsLocked() {
        return customColorsLocked;
    }

    public void setCustomColorsLocked(boolean customColorsLocked) {
        this.customColorsLocked = customColorsLocked;
    }

    public Color getLiquidColorTop() {
        return liquidColorTop;
    }

    public void setLiquidColorTop(Color liquidColorTop) {
        this.liquidColorTop = liquidColorTop;
        this.customColorsLocked = true;
        repaint();
    }

    public Color getLiquidColorBottom() {
        return liquidColorBottom;
    }

    public void setLiquidColorBottom(Color liquidColorBottom) {
        this.liquidColorBottom = liquidColorBottom;
        this.customColorsLocked = true;
        repaint();
    }

    public Color getTrackColor() {
        return trackColor;
    }

    public void setTrackColor(Color trackColor) {
        this.trackColor = trackColor;
        this.customColorsLocked = true;
        repaint();
    }

    public Color getGlowColor() {
        return glowColor;
    }

    public void setGlowColor(Color glowColor) {
        this.glowColor = glowColor;
        this.customColorsLocked = true;
        repaint();
    }

    public Color getLabelColor() {
        return labelColor;
    }

    public void setLabelColor(Color labelColor) {
        this.labelColor = labelColor;
        this.customColorsLocked = true;
        repaint();
    }
}
