package com.dan.fcollapsiblepanel;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIcon;
import com.dan.ficons.FIconPaint;

/**
 * Panel mit klickbarem Glas-Header, der einen beliebigen Body-Inhalt
 * (frei waehlbare {@link JComponent}) mit federndem Easing ein-/ausklappt.
 * <p>
 * Model/Enum/Styler-Trennung: {@link FCollapsiblePanelModel} haelt den
 * logischen Expanded-Zustand, {@link FCollapsiblePanelState} beschreibt den
 * animierten Zustand, {@link FCollapsiblePanelStyler} kapselt Presets.
 * <p>
 * Animationsmuster: ein einziger 16-ms {@link Timer}, RISE (mit Overshoot)
 * gefolgt von SETTLE beim Expandieren; direktes SETTLE beim Collapse.
 */
public class FCollapsiblePanel extends JPanel {

    private enum Phase { RISE, SETTLE, IDLE }

    private FCollapsiblePanelModel model;
    private final PropertyChangeListener modelListener = evt -> {
        if ("expanded".equals(evt.getPropertyName())) {
            startTransition((Boolean) evt.getNewValue(), true);
        }
    };

    private final FTheme.ThemeListener themeListener = theme -> repaint();

    private String title = "Titel";
    private FIcon icon;
    private boolean collapsible = true;
    private int headerHeight = 40;
    private int borderRadius = 16;
    private int headerIconGap = 8;
    private int preferredWidth = 280;
    private boolean showBorder = true;

    private Color headerBackground;   // null => theme.getSurface()
    private Color accentColorTop;     // null => theme.getPrimary()
    private Color accentColorBottom;  // null => theme.getAccent()

    private double riseSpeed = 0.20;
    private double settleSpeed = 0.16;
    private double overshootFactor = 0.10;

    private JComponent bodyComponent;

    private float currentHeight;
    private float targetHeight;
    private float finalHeight;
    private Phase phase = Phase.IDLE;

    private boolean hovered;
    private float hoverGlow;
    private float hoverTarget;

    private boolean rippleOn;
    private float rippleR;
    private float rippleA;
    private int rippleX;
    private int rippleY;

    private Timer timer;

    private final List<FCollapsiblePanelListener> listeners = new CopyOnWriteArrayList<>();

    public FCollapsiblePanel() {
        this(new DefaultFCollapsiblePanelModel(true));
    }

    public FCollapsiblePanel(FCollapsiblePanelModel model) {
        setOpaque(false);
        setLayout(null);
        setModel(model);
        currentHeight = model.isExpanded() ? headerHeightF() : headerHeightF();
        installTimer();
        installMouse();
        setPreferredSize(null);
        recomputeTargets();
        currentHeight = model.isExpanded() ? finalHeight : headerHeightF();
    }

    // ------------------------------------------------------------ Timer

    private void installTimer() {
        timer = new Timer(16, e -> tick());
        timer.setRepeats(true);
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean moving = false;

        if (phase != Phase.IDLE) {
            double speed = (phase == Phase.RISE) ? riseSpeed : settleSpeed;
            currentHeight += (targetHeight - currentHeight) * speed;
            if (Math.abs(targetHeight - currentHeight) < 0.6f) {
                if (phase == Phase.RISE) {
                    currentHeight = targetHeight;
                    targetHeight = finalHeight;
                    phase = Phase.SETTLE;
                } else {
                    currentHeight = targetHeight;
                    phase = Phase.IDLE;
                    fireExpansionChanged();
                }
            }
            moving = true;
        }

        float hg = hoverGlow;
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        double hs = hoverTarget > hoverGlow ? cfg.hoverEaseIn : cfg.hoverEaseOut;
        hoverGlow += (hoverTarget - hoverGlow) * hs;
        if (Math.abs(hoverGlow - hoverTarget) < 0.004f) {
            hoverGlow = hoverTarget;
        } else {
            moving = true;
        }
        if (hg != hoverGlow) {
            moving = true;
        }

        if (rippleOn) {
            int track = Math.max(getWidth(), headerHeight) * 2;
            rippleR += track * cfg.rippleSpeed;
            rippleA -= cfg.rippleFade;
            if (rippleA <= 0f) {
                rippleOn = false;
            }
            moving = true;
        }

        revalidate();
        repaint();

        if (!moving) {
            timer.stop();
        }
    }

    // ------------------------------------------------------------ Model

    public FCollapsiblePanelModel getModel() {
        return model;
    }

    public void setModel(FCollapsiblePanelModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        recomputeTargets();
        currentHeight = model.isExpanded() ? finalHeight : headerHeightF();
        phase = Phase.IDLE;
        revalidate();
        repaint();
    }

    public boolean isExpanded() {
        return model.isExpanded();
    }

    public void setExpanded(boolean expanded) {
        model.setExpanded(expanded);
    }

    public void setExpanded(boolean expanded, boolean animate) {
        if (model.isExpanded() == expanded) {
            startTransition(expanded, animate);
            return;
        }
        if (!animate) {
            // Modell direkt setzen, aber Listener soll ohne Animation reagieren
            startTransition(expanded, false);
            model.setExpanded(expanded);
        } else {
            model.setExpanded(expanded);
        }
    }

    public void toggle() {
        if (collapsible) {
            setExpanded(!isExpanded());
        }
    }

    private void startTransition(boolean expanded, boolean animate) {
        recomputeTargets();
        if (!animate || !isDisplayable()) {
            currentHeight = expanded ? finalHeight : headerHeightF();
            phase = Phase.IDLE;
            fireExpansionChanged();
            revalidate();
            repaint();
            return;
        }
        if (expanded) {
            float delta = finalHeight - headerHeightF();
            targetHeight = finalHeight + (float) (overshootFactor * delta);
            phase = Phase.RISE;
        } else {
            targetHeight = headerHeightF();
            phase = Phase.SETTLE;
        }
        ensureRunning();
    }

    private void recomputeTargets() {
        int bodyPref = bodyComponent != null ? bodyComponent.getPreferredSize().height : 0;
        finalHeight = headerHeightF() + bodyPref;
    }

    private float headerHeightF() {
        return (float) headerHeight;
    }

    public FCollapsiblePanelState getState() {
        if (phase != Phase.IDLE) {
            return FCollapsiblePanelState.TRANSITIONING;
        }
        return isExpanded() ? FCollapsiblePanelState.EXPANDED : FCollapsiblePanelState.COLLAPSED;
    }

    /** Fortschritt 0..1 zwischen Header-Hoehe und finaler Inhaltshoehe (fuer Chevron-Rotation). */
    private float progress() {
        float span = finalHeight - headerHeightF();
        if (span <= 0.01f) {
            return isExpanded() ? 1f : 0f;
        }
        float t = (currentHeight - headerHeightF()) / span;
        return Math.max(0f, Math.min(1f, t));
    }

    // ------------------------------------------------------------ Body

    public JComponent getBodyComponent() {
        return bodyComponent;
    }

    public void setBodyComponent(JComponent c) {
        if (bodyComponent != null) {
            remove(bodyComponent);
        }
        bodyComponent = c;
        if (bodyComponent != null) {
            add(bodyComponent);
        }
        recomputeTargets();
        if (isExpanded() && phase == Phase.IDLE) {
            currentHeight = finalHeight;
        }
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------ Mouse

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!collapsible || e.getY() >= headerHeight) {
                    return;
                }
                toggle();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!collapsible || e.getY() >= headerHeight) {
                    return;
                }
                rippleX = e.getX();
                rippleY = e.getY();
                rippleR = 0f;
                rippleA = 0.35f;
                rippleOn = true;
                ensureRunning();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                hoverTarget = collapsible ? 1f : 0f;
                ensureRunning();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                hoverTarget = 0f;
                ensureRunning();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean inHeader = collapsible && e.getY() < headerHeight;
                setCursor(inHeader ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
            }
        });
    }

    // ------------------------------------------------------------ AWT lifecycle

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        super.removeNotify();
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int hPx = Math.round(currentHeight);
        int bodyVisible = Math.max(0, hPx - headerHeight);
        if (bodyComponent != null) {
            bodyComponent.setBounds(0, headerHeight, w, bodyVisible);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int w = preferredWidth;
        if (bodyComponent != null) {
            w = Math.max(w, bodyComponent.getPreferredSize().width);
        }
        return new Dimension(w, Math.round(currentHeight));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(60, headerHeight);
    }

    // ------------------------------------------------------------ Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        FIconPaint.hints(g2);
        FTheme theme = FTheme.getInstance();

        int w = getWidth();
        int h = Math.round(currentHeight);
        if (w <= 0 || h <= 0) {
            g2.dispose();
            return;
        }

        Shape outer = new RoundRectangle2D.Float(0, 0, w, h, borderRadius, borderRadius);
        g2.clip(outer);

        paintHeader(g2, theme, w);
        paintAccentLine(g2, theme, w);

        g2.setClip(outer);
        if (showBorder) {
            g2.setColor(theme.getGlassRim());
            g2.setStroke(new java.awt.BasicStroke(1.4f));
            g2.draw(new RoundRectangle2D.Float(0.7f, 0.7f, w - 1.4f, h - 1.4f, borderRadius, borderRadius));
        }

        g2.dispose();
        super.paintComponent(g);
    }

    private void paintHeader(Graphics2D g2, FTheme theme, int w) {
        Color hb = headerBackground != null ? headerBackground : theme.getSurface();
        g2.setColor(hb);
        g2.fillRect(0, 0, w, headerHeight);

        if (hoverGlow > 0.001f) {
            g2.setColor(FColors.withAlpha(theme.getGlow(), hoverGlow * 0.25f));
            g2.fillRect(0, 0, w, headerHeight);
        }

        if (rippleOn) {
            Graphics2D rg = (Graphics2D) g2.create();
            rg.setClip(0, 0, w, headerHeight);
            rg.setColor(FColors.withAlpha(theme.getRipple(), Math.max(0f, rippleA)));
            rg.fill(new java.awt.geom.Ellipse2D.Float(
                    rippleX - rippleR / 2f, rippleY - rippleR / 2f, rippleR, rippleR));
            rg.dispose();
        }

        int x = 10;
        // Chevron
        int chevronDim = 10;
        int chevronCx = x + chevronDim / 2;
        int chevronCy = headerHeight / 2;
        Graphics2D cg = (Graphics2D) g2.create();
        cg.translate(chevronCx, chevronCy);
        cg.rotate(Math.toRadians(-90 + 90 * progress()));
        GeneralPath tri = new GeneralPath();
        tri.moveTo(-3.5, -5);
        tri.lineTo(-3.5, 5);
        tri.lineTo(5.5, 0);
        tri.closePath();
        cg.setColor(collapsible ? theme.getText() : theme.getTextMuted());
        cg.fill(tri);
        cg.dispose();
        x += chevronDim + headerIconGap;

        // Icon
        if (icon != null) {
            int iconDim = headerHeight - 16;
            Graphics2D ig = (Graphics2D) g2.create();
            ig.translate(x, (headerHeight - iconDim) / 2);
            FIconPaint.hints(ig);
            icon.paintGlyph(ig, iconDim);
            ig.dispose();
            x += iconDim + headerIconGap;
        }

        // Titel
        g2.setFont(theme.getFont(FFontRole.BUTTON));
        g2.setColor(theme.getText());
        FontMetrics fm = g2.getFontMetrics();
        int maxWidth = w - x - 12;
        String shown = ellipsize(title, fm, maxWidth);
        int ty = headerHeight / 2 + (fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(shown, x, ty);
    }

    private void paintAccentLine(Graphics2D g2, FTheme theme, int w) {
        Color top = accentColorTop != null ? accentColorTop : theme.getPrimary();
        Color bottom = accentColorBottom != null ? accentColorBottom : theme.getAccent();
        java.awt.GradientPaint grad = new java.awt.GradientPaint(0, 0, top, w, 0, bottom);
        g2.setPaint(grad);
        g2.fillRect(0, headerHeight - 2, w, 2);
    }

    private static String ellipsize(String s, FontMetrics fm, int maxWidth) {
        if (s == null) {
            return "";
        }
        if (fm.stringWidth(s) <= maxWidth || maxWidth <= 0) {
            return s;
        }
        String ell = "...";
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (fm.stringWidth(s.substring(0, mid) + ell) <= maxWidth) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return s.substring(0, lo) + ell;
    }

    // ------------------------------------------------------------ Listener

    public void addFCollapsiblePanelListener(FCollapsiblePanelListener l) {
        listeners.add(l);
    }

    public void removeFCollapsiblePanelListener(FCollapsiblePanelListener l) {
        listeners.remove(l);
    }

    private void fireExpansionChanged() {
        boolean expanded = isExpanded();
        for (FCollapsiblePanelListener l : listeners) {
            l.expansionChanged(this, expanded);
        }
    }

    // ------------------------------------------------------------ Bean properties

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        repaint();
    }

    public FIcon getIcon() {
        return icon;
    }

    public void setIcon(FIcon icon) {
        this.icon = icon;
        repaint();
    }

    public boolean isCollapsible() {
        return collapsible;
    }

    public void setCollapsible(boolean collapsible) {
        this.collapsible = collapsible;
        repaint();
    }

    public int getHeaderHeight() {
        return headerHeight;
    }

    public void setHeaderHeight(int headerHeight) {
        this.headerHeight = headerHeight;
        recomputeTargets();
        if (phase == Phase.IDLE) {
            currentHeight = isExpanded() ? finalHeight : headerHeightF();
        }
        revalidate();
        repaint();
    }

    public Color getHeaderBackground() {
        return headerBackground;
    }

    public void setHeaderBackground(Color headerBackground) {
        this.headerBackground = headerBackground;
        repaint();
    }

    public Color getAccentColorTop() {
        return accentColorTop;
    }

    public void setAccentColorTop(Color accentColorTop) {
        this.accentColorTop = accentColorTop;
        repaint();
    }

    public Color getAccentColorBottom() {
        return accentColorBottom;
    }

    public void setAccentColorBottom(Color accentColorBottom) {
        this.accentColorBottom = accentColorBottom;
        repaint();
    }

    public int getBorderRadius() {
        return borderRadius;
    }

    public void setBorderRadius(int borderRadius) {
        this.borderRadius = borderRadius;
        repaint();
    }

    public double getRiseSpeed() {
        return riseSpeed;
    }

    public void setRiseSpeed(double riseSpeed) {
        this.riseSpeed = riseSpeed;
    }

    public double getSettleSpeed() {
        return settleSpeed;
    }

    public void setSettleSpeed(double settleSpeed) {
        this.settleSpeed = settleSpeed;
    }

    public double getOvershootFactor() {
        return overshootFactor;
    }

    public void setOvershootFactor(double overshootFactor) {
        this.overshootFactor = Math.max(0.0, Math.min(0.3, overshootFactor));
    }

    public int getHeaderIconGap() {
        return headerIconGap;
    }

    public void setHeaderIconGap(int headerIconGap) {
        this.headerIconGap = headerIconGap;
        repaint();
    }

    public boolean isShowBorder() {
        return showBorder;
    }

    public void setShowBorder(boolean showBorder) {
        this.showBorder = showBorder;
        repaint();
    }

    public int getPreferredWidth() {
        return preferredWidth;
    }

    public void setPreferredWidth(int preferredWidth) {
        this.preferredWidth = preferredWidth;
        revalidate();
    }
}
