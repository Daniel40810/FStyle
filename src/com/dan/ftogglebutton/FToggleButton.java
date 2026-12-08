package com.dan.ftogglebutton;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconPaint;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * F-Style An/Aus-Schalter: Kapsel-Track mit fluessig nachlaufender
 * Farbfuellung und einem gleitenden, mit Easing folgenden Daumen. Reagiert
 * auf Klick, Tastatur (Leertaste/Enter) und zeigt Hover-Glow, Press-Sink
 * und Klick-Ripple im ReagenzglasBar/Laboratory-Dark-Look.
 *
 * <p>Rendert und mutiert ausschliesslich ueber ein {@link FToggleButtonModel}
 * (Default: {@link DefaultFToggleButtonModel}).</p>
 */
public class FToggleButton extends JComponent {

    private FToggleButtonModel model;
    private PropertyChangeListener modelListener;

    private boolean animated = true;
    private Color onColor = new Color(0x00, 0xB5, 0xAD);
    private Color offColor = new Color(0x8B, 0x00, 0x24);
    private Color glowColor = FTheme.getInstance().getPrimary();

    private String tooltipOn = "Ein";
    private String tooltipOff = "Aus";

    private final Timer timer;

    private double currentSlide = 0.0;   // 0=OFF, 1=ON, 0.5=INDETERMINATE
    private double targetSlide = 0.0;
    private double currentFillLevel = 0.0;

    private boolean hover = false;
    private boolean pressed = false;
    private double pressSink = 0.0;      // 0..1, Thumb schrumpft leicht bei Press
    private double glowAlpha = 0.0;
    private double glowPulsePhase = 0.0;

    private Point2D.Float ripplePoint;
    private float rippleProgress = 1f;

    public FToggleButton() {
        this(new DefaultFToggleButtonModel());
    }

    public FToggleButton(boolean selected) {
        this(new DefaultFToggleButtonModel(selected));
    }

    private FToggleButton(FToggleButtonModel initialModel) {
        setOpaque(false);
        setFocusable(true);
        setPreferredSize(new Dimension(60, 30));

        this.model = initialModel;
        modelListener = evt -> onModelChanged();

        timer = new Timer(16, e -> tick());

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                requestFocusInWindow();
                pressed = true;
                ensureRunning();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                pressed = false;
                if (contains(e.getPoint())) {
                    doToggle();
                }
                ensureRunning();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                ensureRunning();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                pressed = false;
                ensureRunning();
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (!isEnabled()) {
                    return;
                }
                if (e.getKeyCode() == KeyEvent.VK_SPACE || e.getKeyCode() == KeyEvent.VK_ENTER) {
                    doToggle();
                }
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });

        model.addPropertyChangeListener(modelListener);
        recomputeTarget();
        currentSlide = targetSlide;
        currentFillLevel = targetSlide;
        updateTooltip();
    }

    private void doToggle() {
        model.toggle();
        Point2D.Float thumb = currentThumbCenter();
        ripplePoint = thumb;
        rippleProgress = 0f;
        ensureRunning();
    }

    private void onModelChanged() {
        recomputeTarget();
        updateTooltip();
        if (!animated) {
            currentSlide = targetSlide;
            currentFillLevel = targetSlide;
        }
        ensureRunning();
        repaint();
    }

    private void recomputeTarget() {
        switch (model.getState()) {
            case ON:
                targetSlide = 1.0;
                break;
            case INDETERMINATE:
                targetSlide = 0.5;
                break;
            case OFF:
            default:
                targetSlide = 0.0;
                break;
        }
    }

    private void updateTooltip() {
        setToolTipText(model.getState() == FToggleButtonState.ON ? tooltipOn : tooltipOff);
    }

    private void ensureRunning() {
        if (animated) {
            if (!timer.isRunning()) {
                timer.start();
            }
        } else {
            repaint();
        }
    }

    private void tick() {
        FAnimationConfig anim = FTheme.getInstance().getAnimationConfig();
        boolean dirty = false;

        double nextSlide = currentSlide + (targetSlide - currentSlide) * anim.hoverEaseIn;
        if (Math.abs(targetSlide - nextSlide) < anim.settleThreshold) {
            nextSlide = targetSlide;
        }
        if (nextSlide != currentSlide) {
            currentSlide = nextSlide;
            dirty = true;
        }

        double nextFill = currentFillLevel + (targetSlide - currentFillLevel) * (anim.hoverEaseIn * 0.6);
        if (Math.abs(targetSlide - nextFill) < anim.settleThreshold) {
            nextFill = targetSlide;
        }
        if (nextFill != currentFillLevel) {
            currentFillLevel = nextFill;
            dirty = true;
        }

        double targetPress = pressed ? 1.0 : 0.0;
        double nextPress = pressSink + (targetPress - pressSink) * 0.3;
        if (Math.abs(targetPress - nextPress) < 0.01) {
            nextPress = targetPress;
        }
        if (nextPress != pressSink) {
            pressSink = nextPress;
            dirty = true;
        }

        double targetGlow = hover ? 1.0 : 0.0;
        double nextGlow = glowAlpha + (targetGlow - glowAlpha) * anim.hoverEaseIn;
        if (Math.abs(targetGlow - nextGlow) < anim.settleThreshold) {
            nextGlow = targetGlow;
        }
        if (nextGlow != glowAlpha) {
            glowAlpha = nextGlow;
            dirty = true;
        }
        if (glowAlpha > 0.01) {
            glowPulsePhase += 0.05;
            if (glowPulsePhase > Math.PI * 2) {
                glowPulsePhase -= Math.PI * 2;
            }
            dirty = true;
        }

        if (ripplePoint != null && rippleProgress < 1f) {
            rippleProgress = Math.min(1f, rippleProgress + (float) anim.rippleSpeed);
            dirty = true;
            if (rippleProgress >= 1f) {
                ripplePoint = null;
            }
        }

        if (dirty) {
            repaint();
        } else if (!hover && !pressed && ripplePoint == null
                && currentSlide == targetSlide && currentFillLevel == targetSlide) {
            timer.stop();
        }
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FToggleButtonModel getModel() {
        return model;
    }

    public void setModel(FToggleButtonModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        recomputeTarget();
        currentSlide = targetSlide;
        currentFillLevel = targetSlide;
        updateTooltip();
        repaint();
    }

    public boolean isSelected() {
        return model.isSelected();
    }

    public void setSelected(boolean selected) {
        model.setSelected(selected);
    }

    public FToggleButtonState getState() {
        return model.getState();
    }

    public void setState(FToggleButtonState state) {
        model.setState(state);
    }

    public boolean isTristate() {
        return model.isTristate();
    }

    public void setTristate(boolean tristate) {
        model.setTristate(tristate);
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            currentSlide = targetSlide;
            currentFillLevel = targetSlide;
        }
        repaint();
    }

    public Color getOnColor() {
        return onColor;
    }

    public void setOnColor(Color onColor) {
        this.onColor = onColor;
        repaint();
    }

    public Color getOffColor() {
        return offColor;
    }

    public void setOffColor(Color offColor) {
        this.offColor = offColor;
        repaint();
    }

    public Color getGlowColor() {
        return glowColor;
    }

    public void setGlowColor(Color glowColor) {
        this.glowColor = glowColor;
        repaint();
    }

    public int getSwitchWidth() {
        return getPreferredSize().width;
    }

    public void setSwitchWidth(int width) {
        Dimension d = getPreferredSize();
        setPreferredSize(new Dimension(width, d.height));
        revalidate();
        repaint();
    }

    public int getSwitchHeight() {
        return getPreferredSize().height;
    }

    public void setSwitchHeight(int height) {
        Dimension d = getPreferredSize();
        setPreferredSize(new Dimension(d.width, height));
        revalidate();
        repaint();
    }

    public String getTooltipOn() {
        return tooltipOn;
    }

    public void setTooltipOn(String tooltipOn) {
        this.tooltipOn = tooltipOn;
        updateTooltip();
    }

    public String getTooltipOff() {
        return tooltipOff;
    }

    public void setTooltipOff(String tooltipOff) {
        this.tooltipOff = tooltipOff;
        updateTooltip();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (!enabled) {
            hover = false;
            pressed = false;
        }
        repaint();
    }

    // ------------------------------------------------------------------
    // Geometrie-Helfer
    // ------------------------------------------------------------------

    private float trackPad() {
        return 2f;
    }

    private float thumbInset() {
        return 2f;
    }

    private Point2D.Float currentThumbCenter() {
        float pad = trackPad();
        float w = getWidth();
        float h = getHeight();
        float trackH = h - 2 * pad;
        float trackW = w - 2 * pad;
        float thumbR = trackH / 2f - thumbInset();
        float travel = trackW - 2 * thumbInset() - 2 * thumbR;
        float x = pad + thumbInset() + thumbR + (float) (currentSlide * travel);
        float y = h / 2f;
        return new Point2D.Float(x, y);
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            FIconPaint.hints(g2);

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            float pad = trackPad();
            float trackX = pad;
            float trackY = pad;
            float trackW = w - 2 * pad;
            float trackH = h - 2 * pad;
            float arc = trackH;

            Shape track = new RoundRectangle2D.Float(trackX, trackY, trackW, trackH, arc, arc);

            // 1) Basis-Glasfuellung (unbefuellter Track)
            g2.setColor(FTheme.getInstance().getGlassBody());
            g2.fill(track);

            // 2) Liquid-Fuellung von links bis zum aktuellen Fuellstand (mit Lag)
            Color fillColor = FColors.blend(offColor, onColor, (float) currentFillLevel);
            Shape oldClip = g2.getClip();
            g2.clip(track);
            float filledW = trackW * (float) currentFillLevel;
            g2.setColor(FIconPaint.alpha(fillColor, 220));
            g2.fillRect((int) trackX, (int) trackY, (int) Math.ceil(filledW), (int) Math.ceil(trackH) + 1);
            g2.setClip(oldClip);

            FIconPaint.rim(g2, track, FTheme.getInstance().getGeometryConfig().rimStrokeWidth);

            // 3) Daumen
            Point2D.Float thumbCenter = currentThumbCenter();
            float thumbR = trackH / 2f - thumbInset();
            float pressScale = 1f - 0.12f * (float) pressSink;
            float r = thumbR * pressScale;

            if (glowAlpha > 0.01) {
                float glowR = r * (1.6f + 0.15f * (float) Math.sin(glowPulsePhase));
                int alpha = (int) (70 * glowAlpha);
                g2.setColor(FIconPaint.alpha(glowColor, alpha));
                g2.fill(new Ellipse2D.Float(thumbCenter.x - glowR, thumbCenter.y - glowR, glowR * 2, glowR * 2));
            }

            Shape thumbShape = new Ellipse2D.Float(thumbCenter.x - r, thumbCenter.y - r, r * 2, r * 2);
            Color thumbColor = FColors.blend(offColor, onColor, (float) currentSlide);
            g2.setColor(FColors.lighten(thumbColor, 0.12f));
            g2.fill(thumbShape);
            FIconPaint.rim(g2, thumbShape, 1.2f);

            Shape oldClip2 = g2.getClip();
            g2.clip(thumbShape);
            FIconPaint.shine(g2, thumbCenter.x - r, thumbCenter.y - r, r * 2, r * 0.9f);
            g2.setClip(oldClip2);

            if (model.getState() == FToggleButtonState.INDETERMINATE) {
                g2.setStroke(new BasicStroke(Math.max(1.4f, r * 0.35f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(FIconPaint.INK);
                g2.drawLine((int) (thumbCenter.x - r * 0.45f), (int) thumbCenter.y,
                        (int) (thumbCenter.x + r * 0.45f), (int) thumbCenter.y);
            }

            // 4) Ripple
            if (ripplePoint != null) {
                Shape oldClip3 = g2.getClip();
                g2.clip(track);
                float maxR = trackH * 1.1f;
                float rr = maxR * rippleProgress;
                float alphaF = 1f - rippleProgress;
                g2.setColor(FIconPaint.alpha(FTheme.getInstance().getRipple(), (int) (150 * alphaF)));
                g2.fill(new Ellipse2D.Float(ripplePoint.x - rr, ripplePoint.y - rr, rr * 2, rr * 2));
                g2.setClip(oldClip3);
            }

            // 5) Fokus-Ring
            if (isFocusOwner() && isEnabled()) {
                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(FIconPaint.alpha(glowColor, 200));
                g2.draw(new RoundRectangle2D.Float(trackX - 2, trackY - 2, trackW + 4, trackH + 4, arc + 4, arc + 4));
            }

            if (!isEnabled()) {
                g2.setColor(new Color(0, 0, 0, 90));
                g2.fill(track);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }
}
