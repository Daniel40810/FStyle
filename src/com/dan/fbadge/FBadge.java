package com.dan.fbadge;

import com.dan.ficons.FIconType;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Kleines Zahl-/Icon-/Status-Label im ReagenzglasBar-Look — für Notification-
 * Zähler auf Buttons, Online-Status-Punkte, Tab-Labels oder Tag-Listen.
 *
 * <p>Bewusst ohne eigenes Model: die Komponente hält ihren Zustand direkt als
 * Bean-Properties (Wert, Variante, Status, Icon, Farben). Ein einziger
 * 16ms-Timer treibt drei Effekte: Fade-In/-Out bei {@link #setVisible(boolean)},
 * einen Bounce-Pop bei Wertänderung und eine sanfte Farbüberblendung bei
 * Status-Wechsel.</p>
 *
 * <p>Über {@link #attachTo(JComponent, FBadgePosition)} dockt sich das Badge
 * selbst als Overlay an eine Ziel-Komponente an und verfolgt deren Größe/
 * Position automatisch (z. B. Notification-Blase auf einem {@code FButton}).</p>
 */
public class FBadge extends JComponent {

    private static final long serialVersionUID = 1L;

    // --- Bean-Properties -------------------------------------------------------------

    private FBadgeVariant variant = FBadgeVariant.NOTIFICATION;
    private FBadgeSize size = FBadgeSize.SIZE_24;
    private String value = "";
    private FIconType icon;
    private FBadgeStatus status = FBadgeStatus.OFFLINE;

    private Color backgroundColor = new Color(0x8B, 0x00, 0x24);
    private Color textColor = Color.WHITE;
    private Color glassRim = new Color(140, 200, 255, 150);
    private Color glassHighlight = new Color(255, 255, 255, 60);

    private boolean pulseOnChange = true;
    private boolean fadeOnVisibilityChange = true;
    private boolean animated = true;
    private boolean themeAware = true;

    // Overlay-Andocken
    private FBadgePosition position = FBadgePosition.TOP_RIGHT;
    private int offsetX = 0;
    private int offsetY = 0;
    private JComponent attachedTarget;
    private HierarchyListener pendingAttachListener;
    private final ComponentAdapter trackingListener = new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent e) {
            updatePosition();
        }

        @Override
        public void componentMoved(ComponentEvent e) {
            updatePosition();
        }

        @Override
        public void componentShown(ComponentEvent e) {
            updatePosition();
        }
    };

    // --- Animation -------------------------------------------------------------

    private double fadeProgress = 1.0;
    private double fadeTarget = 1.0;
    private double scaleProgress = 1.0;
    private double scaleTarget = 1.0;
    private double colorBlend = 1.0;
    private Color statusColorFrom;
    private Color statusColorTo;
    private boolean pendingHide = false;
    private final Timer effectTimer;

    private FTheme.ThemeListener themeListener;

    public FBadge() {
        this("");
    }

    public FBadge(String value) {
        this.value = (value != null) ? value : "";
        this.statusColorTo = status.getColor();
        this.statusColorFrom = status.getColor();
        setOpaque(false);
        setFocusable(false);
        effectTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
    }

    // ======================================================================
    // Wert / Variante / Status / Icon
    // ======================================================================

    public String getValue() {
        return value;
    }

    public void setValue(String newValue) {
        String v = (newValue != null) ? newValue : "";
        boolean changed = !v.equals(this.value);
        this.value = v;
        if (changed && pulseOnChange && variant != FBadgeVariant.STATUS) {
            triggerBounce();
        }
        revalidate();
        repaint();
    }

    /** Komfort-Setter für numerische Zähler, z. B. {@code setValue(count)}. */
    public void setValue(int newValue) {
        setValue(String.valueOf(newValue));
    }

    public FBadgeVariant getVariant() {
        return variant;
    }

    public void setVariant(FBadgeVariant variant) {
        this.variant = (variant != null) ? variant : FBadgeVariant.NOTIFICATION;
        revalidate();
        repaint();
    }

    public FBadgeSize getBadgeSize() {
        return size;
    }

    public void setBadgeSize(FBadgeSize size) {
        this.size = (size != null) ? size : FBadgeSize.SIZE_24;
        revalidate();
        repaint();
    }

    public FIconType getIcon() {
        return icon;
    }

    public void setIcon(FIconType icon) {
        this.icon = icon;
        revalidate();
        repaint();
    }

    public FBadgeStatus getStatus() {
        return status;
    }

    public void setStatus(FBadgeStatus status) {
        if (status == null || status == this.status) {
            return;
        }
        statusColorFrom = currentStatusColor();
        statusColorTo = status.getColor();
        this.status = status;
        colorBlend = 0.0;
        ensureRunning();
        repaint();
    }

    private Color currentStatusColor() {
        return FColors.blend(statusColorFrom, statusColorTo, (float) colorBlend);
    }

    // ======================================================================
    // Farben & Stil
    // ======================================================================

    public Color getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(Color c) {
        this.backgroundColor = c;
        repaint();
    }

    public Color getTextColor() {
        return textColor;
    }

    public void setTextColor(Color c) {
        this.textColor = c;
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

    public boolean isPulseOnChange() {
        return pulseOnChange;
    }

    public void setPulseOnChange(boolean pulseOnChange) {
        this.pulseOnChange = pulseOnChange;
    }

    public boolean isFadeOnVisibilityChange() {
        return fadeOnVisibilityChange;
    }

    public void setFadeOnVisibilityChange(boolean fadeOnVisibilityChange) {
        this.fadeOnVisibilityChange = fadeOnVisibilityChange;
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public boolean isThemeAware() {
        return themeAware;
    }

    public void setThemeAware(boolean themeAware) {
        this.themeAware = themeAware;
    }

    // ======================================================================
    // Overlay-Andocken (selbst positionierbar)
    // ======================================================================

    public FBadgePosition getPosition() {
        return position;
    }

    public void setPosition(FBadgePosition position) {
        this.position = (position != null) ? position : FBadgePosition.TOP_RIGHT;
        updatePosition();
    }

    public int getOffsetX() {
        return offsetX;
    }

    public void setOffsetX(int offsetX) {
        this.offsetX = offsetX;
        updatePosition();
    }

    public int getOffsetY() {
        return offsetY;
    }

    public void setOffsetY(int offsetY) {
        this.offsetY = offsetY;
        updatePosition();
    }

    /** Dockt das Badge mit der aktuellen {@link #getPosition()} an {@code target} an. */
    public void attachTo(JComponent target) {
        attachTo(target, this.position);
    }

    /**
     * Dockt das Badge als Overlay an {@code target} an: fügt sich selbst in
     * dessen Elternkomponente ein und verfolgt Größe/Position automatisch.
     * Ist {@code target} noch keinem Container zugeordnet, wird das Andocken
     * verzögert nachgeholt, sobald ein Elternteil verfügbar ist.
     */
    public void attachTo(final JComponent target, FBadgePosition position) {
        if (target == null) {
            throw new IllegalArgumentException("target darf nicht null sein");
        }
        detach();
        this.position = (position != null) ? position : FBadgePosition.TOP_RIGHT;
        this.attachedTarget = target;

        Container parent = target.getParent();
        if (parent == null) {
            pendingAttachListener = new HierarchyListener() {
                @Override
                public void hierarchyChanged(HierarchyEvent e) {
                    if ((e.getChangeFlags() & HierarchyEvent.PARENT_CHANGED) != 0
                            && target.getParent() != null) {
                        target.removeHierarchyListener(this);
                        pendingAttachListener = null;
                        completeAttach(target);
                    }
                }
            };
            target.addHierarchyListener(pendingAttachListener);
            return;
        }
        completeAttach(target);
    }

    private void completeAttach(JComponent target) {
        Container parent = target.getParent();
        if (parent == null) {
            return;
        }
        parent.add(this);
        parent.setComponentZOrder(this, 0);
        target.addComponentListener(trackingListener);
        parent.addComponentListener(trackingListener);
        updatePosition();
        parent.revalidate();
        parent.repaint();
    }

    /** Löst das Badge von seiner Ziel-Komponente und entfernt es aus deren Eltern-Container. */
    public void detach() {
        if (attachedTarget != null) {
            attachedTarget.removeComponentListener(trackingListener);
            if (pendingAttachListener != null) {
                attachedTarget.removeHierarchyListener(pendingAttachListener);
                pendingAttachListener = null;
            }
            Container parent = attachedTarget.getParent();
            if (parent != null) {
                parent.removeComponentListener(trackingListener);
                if (parent == getParent()) {
                    parent.remove(this);
                    parent.repaint();
                }
            }
            attachedTarget = null;
        }
    }

    public JComponent getAttachedTarget() {
        return attachedTarget;
    }

    private void updatePosition() {
        if (attachedTarget == null) {
            return;
        }
        Container parent = attachedTarget.getParent();
        if (parent == null || getParent() != parent) {
            return;
        }
        Dimension pref = getPreferredSize();
        Point p = SwingUtilities.convertPoint(attachedTarget, 0, 0, parent);
        int anchorX = p.x + Math.round(attachedTarget.getWidth() * position.anchorX);
        int anchorY = p.y + Math.round(attachedTarget.getHeight() * position.anchorY);
        int x = anchorX - pref.width / 2 + offsetX;
        int y = anchorY - pref.height / 2 + offsetY;
        setBounds(x, y, pref.width, pref.height);
    }

    // ======================================================================
    // Sichtbarkeit mit Fade
    // ======================================================================

    @Override
    public void setVisible(boolean visible) {
        if (!animated || !fadeOnVisibilityChange) {
            super.setVisible(visible);
            fadeProgress = visible ? 1.0 : 0.0;
            fadeTarget = fadeProgress;
            return;
        }
        if (visible) {
            pendingHide = false;
            if (!super.isVisible()) {
                fadeProgress = 0.0;
                super.setVisible(true);
            }
            fadeTarget = 1.0;
            ensureRunning();
        } else {
            if (super.isVisible()) {
                fadeTarget = 0.0;
                pendingHide = true;
                ensureRunning();
            }
        }
    }

    // ======================================================================
    // Animation
    // ======================================================================

    private void triggerBounce() {
        scaleProgress = 1.28;
        scaleTarget = 1.0;
        ensureRunning();
    }

    private void ensureRunning() {
        if (animated && !effectTimer.isRunning()) {
            effectTimer.start();
        }
    }

    private void tick() {
        boolean moving = false;

        if (Math.abs(fadeTarget - fadeProgress) > 0.004) {
            fadeProgress += (fadeTarget - fadeProgress) * 0.22;
            moving = true;
        } else {
            fadeProgress = fadeTarget;
            if (pendingHide && fadeTarget == 0.0) {
                super.setVisible(false);
                pendingHide = false;
            }
        }

        if (Math.abs(scaleTarget - scaleProgress) > 0.004) {
            scaleProgress += (scaleTarget - scaleProgress) * 0.28;
            moving = true;
        } else {
            scaleProgress = scaleTarget;
        }

        if (colorBlend < 1.0) {
            colorBlend += 0.08;
            if (colorBlend > 1.0) {
                colorBlend = 1.0;
            }
            moving = true;
        }

        repaint();
        if (!moving) {
            effectTimer.stop();
        }
    }

    // ======================================================================
    // Theme-Bindung
    // ======================================================================

    @Override
    public void addNotify() {
        super.addNotify();
        if (themeListener == null) {
            themeListener = new FTheme.ThemeListener() {
                @Override
                public void themeChanged(FTheme theme) {
                    if (themeAware) {
                        applyFromTheme(theme);
                    }
                }
            };
        }
        FTheme.getInstance().addThemeListener(themeListener);
        if (themeAware) {
            applyFromTheme(FTheme.getInstance());
        }
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
        }
        super.removeNotify();
    }

    private void applyFromTheme(FTheme theme) {
        glassRim = theme.getGlassRim();
        glassHighlight = theme.getGlassHighlight();
        if (variant == FBadgeVariant.NOTIFICATION) {
            backgroundColor = theme.getAccent();
        } else if (variant == FBadgeVariant.LABEL) {
            backgroundColor = theme.getPrimary();
        } else if (variant == FBadgeVariant.TAG) {
            backgroundColor = theme.getGlassBody();
            textColor = theme.getText();
        }
        repaint();
    }

    // ======================================================================
    // Größe
    // ======================================================================

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int h = size.px;
        switch (variant) {
            case STATUS:
                return new Dimension(h, h);
            case NOTIFICATION: {
                FontMetrics fm = getFontMetricsFor(size);
                int textW = value.isEmpty() ? 0 : fm.stringWidth(value);
                int w = Math.max(h, textW + h / 2);
                return new Dimension(w, h);
            }
            case LABEL:
            case TAG:
            default: {
                FontMetrics fm = getFontMetricsFor(size);
                int textW = fm.stringWidth(value);
                int iconW = (icon != null) ? h - 8 + 4 : 0;
                int pad = (variant == FBadgeVariant.TAG) ? h : (int) (h * 0.8f);
                int w = textW + iconW + pad;
                return new Dimension(Math.max(w, h), h);
            }
        }
    }

    private FontMetrics getFontMetricsFor(FBadgeSize s) {
        Font f = deriveFont(s);
        return getFontMetrics(f);
    }

    private Font deriveFont(FBadgeSize s) {
        Font base = getFont() != null ? getFont() : new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        return base.deriveFont(Font.BOLD, s.fontSize);
    }

    // ======================================================================
    // Malen
    // ======================================================================

    @Override
    protected void paintComponent(Graphics g) {
        if (fadeProgress <= 0.0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) fadeProgress));

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            // Bounce-Skalierung um den Mittelpunkt
            g2.translate(w / 2.0, h / 2.0);
            g2.scale(scaleProgress, scaleProgress);
            g2.translate(-w / 2.0, -h / 2.0);

            switch (variant) {
                case STATUS:
                    paintStatus(g2, w, h);
                    break;
                case NOTIFICATION:
                    paintNotification(g2, w, h);
                    break;
                case LABEL:
                    paintLabelOrTag(g2, w, h, false);
                    break;
                case TAG:
                default:
                    paintLabelOrTag(g2, w, h, true);
                    break;
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintStatus(Graphics2D g2, int w, int h) {
        Color c = currentStatusColor();
        Ellipse2D.Float dot = new Ellipse2D.Float(1, 1, w - 2, h - 2);
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fill(new Ellipse2D.Float(1.5f, 2.2f, w - 2, h - 2));
        g2.setColor(c);
        g2.fill(dot);
        g2.setStroke(new BasicStroke(Math.max(1f, h * 0.09f)));
        g2.setColor(new Color(255, 255, 255, 110));
        g2.draw(dot);
    }

    private void paintNotification(Graphics2D g2, int w, int h) {
        float arc = h;
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, arc, arc);

        g2.setColor(new Color(0, 0, 0, 70));
        g2.fill(new RoundRectangle2D.Float(1f, 1.6f, w - 1, h - 1, arc, arc));

        g2.setPaint(backgroundColor);
        g2.fill(shape);

        Shape oldClip = g2.getClip();
        g2.clip(shape);
        g2.setPaint(new GradientPaint(0, 0, glassHighlight, 0, h * 0.7f, new Color(255, 255, 255, 0)));
        g2.fillRect(0, 0, w, h / 2);
        g2.setClip(oldClip);

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(glassRim);
        g2.draw(shape);

        paintCenteredText(g2, value, w, h);
    }

    private void paintLabelOrTag(Graphics2D g2, int w, int h, boolean pill) {
        float arc = pill ? h : h * 0.35f;
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, arc, arc);

        g2.setPaint(backgroundColor);
        g2.fill(shape);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(glassRim);
        g2.draw(shape);

        int textX = h / 4;
        if (icon != null) {
            int iconDim = h - 8;
            Graphics2D ig = (Graphics2D) g2.create();
            ig.translate(h / 4, 4);
            ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            icon.paintGlyph(ig, iconDim);
            ig.dispose();
            textX += iconDim + 4;
        }

        g2.setFont(deriveFont(size));
        g2.setColor(textColor);
        FontMetrics fm = g2.getFontMetrics();
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(value, textX, textY);
    }

    private void paintCenteredText(Graphics2D g2, String text, int w, int h) {
        if (text == null || text.isEmpty()) {
            return;
        }
        g2.setFont(deriveFont(size));
        g2.setColor(textColor);
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int x = (w - textW) / 2;
        int y = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, x, y);
    }
}
