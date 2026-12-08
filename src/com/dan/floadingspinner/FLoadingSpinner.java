package com.dan.floadingspinner;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Animiertes Lade-Symbol im ReagenzglasBar-Look (F-Style). Vier Varianten
 * ({@link FSpinnerVariant}) teilen sich einen einzigen 16-ms-Timer und eine
 * zentrale Glow-Aura; Farben sind live an {@link FTheme} gebunden.
 *
 * <p>Idle-Optimierung: der Timer laeuft nur, solange die Komponente sichtbar
 * (displayable) ist UND {@link #isAnimating()} true liefert.</p>
 */
public class FLoadingSpinner extends JComponent {

    /** Benachrichtigt ueber Start/Stop der Animation (z. B. fuer UI-Zustandswechsel). */
    public interface SpinnerListener {
        void spinnerStarted();
        void spinnerStopped();
    }

    private static final double SETTLE = 0.01;

    private FSpinnerVariant variant = FSpinnerVariant.RING;
    private int diameter = 32;
    private float speed = 6.0f;
    private boolean animating = true;
    private boolean glowEnabled = true;
    private float glowIntensity = 0.6f;
    private boolean customColorsLocked = false;

    private Color primaryColor;
    private Color accentColor;
    private Color trackColor;
    private Color glowColor;

    private double phase = 0.0;
    private double glowFlash = 0.0;

    private Timer timer;
    private final FTheme.ThemeListener themeListener = theme -> {
        pullThemeColors();
        repaint();
    };

    private final List<SpinnerListener> listeners = new ArrayList<>();

    public FLoadingSpinner() {
        this(FSpinnerVariant.RING);
    }

    public FLoadingSpinner(FSpinnerVariant variant) {
        this.variant = variant != null ? variant : FSpinnerVariant.RING;
        setOpaque(false);
        setFocusable(false);
        pullThemeColors();
        installTimer();
        setPreferredSize(computePreferredSize());
    }

    private void installTimer() {
        timer = new Timer(16, e -> tick());
        timer.setCoalesce(true);
    }

    private void tick() {
        phase += speed;
        if (phase >= 360.0) {
            phase -= 360.0;
        }
        if (glowFlash > SETTLE) {
            glowFlash *= 0.92;
        } else if (glowFlash != 0.0) {
            glowFlash = 0.0;
        }
        repaint();
        ensureRunning();
    }

    private void ensureRunning() {
        boolean needsMotion = animating || glowFlash > SETTLE;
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
        primaryColor = theme.getPrimary();
        accentColor = theme.getAccent();
        glowColor = theme.getGlow();
        trackColor = FColors.withAlpha(theme.getGlassBody(), 90);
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
        int pad = glowEnabled ? Math.max(4, diameter / 4) : 4;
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

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int dim = Math.min(getWidth(), getHeight());
            int inset = Math.max(0, (dim - diameter) / 2);
            g2.translate(inset, inset);

            float baseAlpha = glowEnabled && animating ? (float) clamp01(glowIntensity) : 0f;
            float flashAlpha = (float) clamp01(glowFlash);
            float alphaLevel = Math.max(baseAlpha, flashAlpha);
            if (alphaLevel > 0.01f) {
                paintGlowAura(g2, diameter, alphaLevel);
            }

            variant.paint(g2, diameter, phase, this);
        } finally {
            g2.dispose();
        }
    }

    private void paintGlowAura(Graphics2D g2, int dim, float alphaLevel) {
        float cx = dim / 2f, cy = dim / 2f;
        float glowR = dim * 0.72f;
        Composite oldComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaLevel));
        RadialGradientPaint rg = new RadialGradientPaint(
                new Point2D.Float(cx, cy), glowR,
                new float[]{0f, 1f},
                new Color[]{FIconPaint.alpha(glowColor, 140), FIconPaint.alpha(glowColor, 0)});
        g2.setPaint(rg);
        g2.fillOval((int) (cx - glowR), (int) (cy - glowR), (int) (glowR * 2), (int) (glowR * 2));
        g2.setComposite(oldComposite);
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    // ------------------------------------------------------------------
    // Steuerung
    // ------------------------------------------------------------------

    /** Startet die Animation (setzt {@code animating = true}). */
    public void start() {
        setAnimating(true);
    }

    /** Stoppt die Animation (setzt {@code animating = false}, Timer haelt an). */
    public void stop() {
        setAnimating(false);
    }

    /** Loest einen einmaligen Glow-Blitz aus (z. B. nach erfolgreichem Abschluss). */
    public void startPulse() {
        glowFlash = 1.0;
        ensureRunning();
        repaint();
    }

    public void addSpinnerListener(SpinnerListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeSpinnerListener(SpinnerListener l) {
        listeners.remove(l);
    }

    private void fireStarted() {
        for (SpinnerListener l : new ArrayList<>(listeners)) {
            l.spinnerStarted();
        }
    }

    private void fireStopped() {
        for (SpinnerListener l : new ArrayList<>(listeners)) {
            l.spinnerStopped();
        }
    }

    /** Aktuelle Rotation/Phase in Grad (0..360), read-only, z. B. fuer Tests. */
    public double getPhase() {
        return phase;
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FSpinnerVariant getVariant() {
        return variant;
    }

    public void setVariant(FSpinnerVariant variant) {
        this.variant = variant != null ? variant : FSpinnerVariant.RING;
        repaint();
    }

    public int getDiameter() {
        return diameter;
    }

    public void setDiameter(int diameter) {
        this.diameter = Math.max(4, diameter);
        setPreferredSize(computePreferredSize());
        revalidate();
        repaint();
    }

    public float getSpeed() {
        return speed;
    }

    public void setSpeed(float speed) {
        this.speed = Math.max(0.5f, Math.min(20f, speed));
    }

    public boolean isAnimating() {
        return animating;
    }

    public void setAnimating(boolean animating) {
        if (this.animating == animating) {
            return;
        }
        this.animating = animating;
        ensureRunning();
        repaint();
        if (animating) {
            fireStarted();
        } else {
            fireStopped();
        }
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
        this.glowIntensity = Math.max(0f, Math.min(1f, glowIntensity));
        repaint();
    }

    public boolean isCustomColorsLocked() {
        return customColorsLocked;
    }

    public void setCustomColorsLocked(boolean customColorsLocked) {
        this.customColorsLocked = customColorsLocked;
    }

    public Color getPrimaryColor() {
        return primaryColor;
    }

    public void setPrimaryColor(Color primaryColor) {
        this.primaryColor = primaryColor;
        this.customColorsLocked = true;
        repaint();
    }

    public Color getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(Color accentColor) {
        this.accentColor = accentColor;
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
}
