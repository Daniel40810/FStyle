package com.dan.fsplitpane;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FGeometryConfig;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * F-Style Splitter-Panel — Glas-Look Divider zwischen zwei Komponenten mit
 * animiertem Hover-Glow (Türkis bei HORIZONTAL, Weinrot bei VERTICAL),
 * Grip-Punkten, One-Touch-Expand-Buttons (nur bei Hover sichtbar) und
 * sanfter Collapse/Expand-Animation.
 * <p>
 * Nur atomare Komponenten als Kinder (kein verschachteltes FSplitPane-Tree-API) —
 * beliebige JComponents können natürlich selbst wieder ein FSplitPane sein,
 * das ist aber Sache des Aufrufers.
 * <p>
 * Theme-Bindung: bezieht Farben aus {@link FTheme} via {@code ThemeListener} in
 * {@code addNotify}/{@code removeNotify}, wie alle F-Style-Komponenten.
 */
public class FSplitPane extends JPanel {

    // ---- Bean-Properties ------------------------------------------------

    private FSplitPaneOrientation orientation = FSplitPaneOrientation.HORIZONTAL;
    private JComponent firstComponent;   // "links" (HORIZONTAL) bzw. "oben" (VERTICAL)
    private JComponent secondComponent;  // "rechts" (HORIZONTAL) bzw. "unten" (VERTICAL)

    private double dividerPosition = 0.5;     // normiert 0.0 .. 1.0
    private Integer pendingDividerPixel = null; // wartet auf erste Layout-Größe

    private int dividerWidth = 10;
    private int minimumComponentSize = 24;
    private boolean oneTouchExpandable = true;
    private boolean continuousLayout = true;
    private double resizeWeight = 0.0;
    private boolean animated = true;

    // Easing (aus FTheme.AnimationConfig übernommen, überschreibbar)
    private double hoverEaseIn = 0.20;
    private double hoverEaseOut = 0.16;
    private double collapseEase = 0.22;

    // ---- Theme-abgeleitete Farben ----------------------------------------

    private Color dividerBaseColor = new Color(0x1B, 0x25, 0x30);
    private Color dividerRimColor = new Color(140, 200, 255, 160);
    private Color gripColor = new Color(200, 220, 235, 160);
    private Color glowColor = new Color(0x00, 0xB5, 0xAD);
    private float rimStrokeWidth = 1.6f;

    // ---- Laufzeit-/Animationszustand -------------------------------------

    private Rectangle dividerBounds = new Rectangle();
    private Rectangle firstButtonBounds;
    private Rectangle secondButtonBounds;

    private double hoverP;      // 0..1 Hover-Glow-Fortschritt
    private double pressP;      // 0..1 Grip-Press-Feedback
    private boolean hovered;
    private boolean dragging;
    private boolean pressingGrip;
    private int ghostPixel = -1;

    private boolean animatingCollapse;
    private double collapseTarget;

    private boolean firstCollapsed;
    private boolean secondCollapsed;
    private double preCollapsePosition = 0.5;

    private final Timer timer;
    private final List<FDividerListener> dividerListeners = new ArrayList<>();

    private FTheme.ThemeListener themeListener;

    // -----------------------------------------------------------------
    // Konstruktoren
    // -----------------------------------------------------------------

    public FSplitPane() {
        this(FSplitPaneOrientation.HORIZONTAL, null, null);
    }

    public FSplitPane(JComponent first, JComponent second) {
        this(FSplitPaneOrientation.HORIZONTAL, first, second);
    }

    public FSplitPane(FSplitPaneOrientation orientation, JComponent first, JComponent second) {
        super(null); // eigenes Layout via doLayout()
        this.orientation = (orientation != null) ? orientation : FSplitPaneOrientation.HORIZONTAL;
        setOpaque(false);
        setPreferredSize(new Dimension(480, 320));

        timer = new Timer(16, e -> tick());
        timer.setRepeats(true);

        DividerMouse dm = new DividerMouse();
        addMouseListener(dm);
        addMouseMotionListener(dm);

        setFirstComponent(first);
        setSecondComponent(second);

        applyThemeColors(FTheme.getInstance());
    }

    /** Fabrik: horizontaler Split (Karte links, Legende rechts) — GIS-Pattern. */
    public static FSplitPane horizontalSplit(JComponent left, JComponent right) {
        return new FSplitPane(FSplitPaneOrientation.HORIZONTAL, left, right);
    }

    /** Fabrik: vertikaler Split (Toolbar oben, Inhalt unten) — GIS-Pattern. */
    public static FSplitPane verticalSplit(JComponent top, JComponent bottom) {
        return new FSplitPane(FSplitPaneOrientation.VERTICAL, top, bottom);
    }

    // -----------------------------------------------------------------
    // Theme-Bindung
    // -----------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme t = FTheme.getInstance();
        applyThemeColors(t);
        themeListener = theme -> {
            applyThemeColors(theme);
            repaint();
        };
        t.addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
            themeListener = null;
        }
        super.removeNotify();
    }

    private void applyThemeColors(FTheme t) {
        dividerBaseColor = t.getSurface();
        dividerRimColor = t.getGlassRim();
        gripColor = FColors.withAlpha(t.getTextMuted(), 170);
        glowColor = (orientation == FSplitPaneOrientation.VERTICAL) ? t.getAccent() : t.getPrimary();

        FGeometryConfig geo = t.getGeometryConfig();
        if (geo != null) {
            rimStrokeWidth = geo.rimStrokeWidth;
        }
        FAnimationConfig anim = t.getAnimationConfig();
        if (anim != null) {
            hoverEaseIn = anim.hoverEaseIn;
            hoverEaseOut = anim.hoverEaseOut;
        }
    }

    // -----------------------------------------------------------------
    // Bean-Properties: Komponenten (links/rechts bzw. oben/unten)
    // -----------------------------------------------------------------

    public JComponent getFirstComponent() {
        return firstComponent;
    }

    public void setFirstComponent(JComponent c) {
        swapComponent(firstComponent, c);
        firstComponent = c;
    }

    public JComponent getSecondComponent() {
        return secondComponent;
    }

    public void setSecondComponent(JComponent c) {
        swapComponent(secondComponent, c);
        secondComponent = c;
    }

    private void swapComponent(JComponent oldC, JComponent newC) {
        if (oldC == newC) {
            return;
        }
        if (oldC != null) {
            remove(oldC);
        }
        if (newC != null) {
            add(newC);
        }
        revalidate();
        repaint();
    }

    /** Alias: entspricht {@code firstComponent}. Sinnvoller Name bei HORIZONTAL-Orientierung. */
    public JComponent getLeftComponent() {
        return firstComponent;
    }

    public void setLeftComponent(JComponent c) {
        setFirstComponent(c);
    }

    /** Alias: entspricht {@code secondComponent}. Sinnvoller Name bei HORIZONTAL-Orientierung. */
    public JComponent getRightComponent() {
        return secondComponent;
    }

    public void setRightComponent(JComponent c) {
        setSecondComponent(c);
    }

    /** Alias: entspricht {@code firstComponent}. Sinnvoller Name bei VERTICAL-Orientierung. */
    public JComponent getTopComponent() {
        return firstComponent;
    }

    public void setTopComponent(JComponent c) {
        setFirstComponent(c);
    }

    /** Alias: entspricht {@code secondComponent}. Sinnvoller Name bei VERTICAL-Orientierung. */
    public JComponent getBottomComponent() {
        return secondComponent;
    }

    public void setBottomComponent(JComponent c) {
        setSecondComponent(c);
    }

    // -----------------------------------------------------------------
    // Bean-Properties: Orientation, Divider, Verhalten
    // -----------------------------------------------------------------

    public FSplitPaneOrientation getOrientation() {
        return orientation;
    }

    public void setOrientation(FSplitPaneOrientation orientation) {
        if (orientation == null || orientation == this.orientation) {
            return;
        }
        this.orientation = orientation;
        applyThemeColors(FTheme.getInstance());
        revalidate();
        repaint();
    }

    /** Divider-Position normiert, 0.0 (ganz an den Anfang) .. 1.0 (ganz ans Ende). */
    public double getDividerPosition() {
        return dividerPosition;
    }

    public void setDividerPosition(double fraction) {
        setDividerPositionInternal(clampD(fraction, 0.0, 1.0), true);
    }

    private void setDividerPositionInternal(double fraction, boolean fireEvent) {
        pendingDividerPixel = null;
        boolean changed = Math.abs(fraction - dividerPosition) > 1e-9;
        dividerPosition = fraction;
        firstCollapsed = dividerPosition <= 0.0005;
        secondCollapsed = dividerPosition >= 0.9995;
        revalidate();
        repaint();
        if (changed && fireEvent) {
            fireDividerMoved();
        }
    }

    /** Divider-Position in Pixeln entlang der Split-Achse. */
    public int getDividerPositionPixel() {
        int total = totalResizableSize();
        return (int) Math.round(dividerPosition * total);
    }

    public void setDividerPositionPixel(int px) {
        int total = totalResizableSize();
        if (total <= 0) {
            pendingDividerPixel = px;
            return;
        }
        setDividerPosition((double) px / (double) total);
    }

    public int getDividerWidth() {
        return dividerWidth;
    }

    public void setDividerWidth(int dividerWidth) {
        this.dividerWidth = Math.max(4, dividerWidth);
        revalidate();
        repaint();
    }

    public int getMinimumComponentSize() {
        return minimumComponentSize;
    }

    public void setMinimumComponentSize(int px) {
        this.minimumComponentSize = Math.max(0, px);
    }

    public boolean isOneTouchExpandable() {
        return oneTouchExpandable;
    }

    public void setOneTouchExpandable(boolean oneTouchExpandable) {
        this.oneTouchExpandable = oneTouchExpandable;
        repaint();
    }

    public boolean isContinuousLayout() {
        return continuousLayout;
    }

    public void setContinuousLayout(boolean continuousLayout) {
        this.continuousLayout = continuousLayout;
    }

    public double getResizeWeight() {
        return resizeWeight;
    }

    public void setResizeWeight(double resizeWeight) {
        this.resizeWeight = clampD(resizeWeight, 0.0, 1.0);
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    /** Read-only: ob der Divider gerade unter dem Mauszeiger liegt (Glow aktiv). */
    public boolean isDividerMouseOver() {
        return hovered;
    }

    // -----------------------------------------------------------------
    // Divider-Listener
    // -----------------------------------------------------------------

    public void addDividerListener(FDividerListener l) {
        if (l != null) {
            dividerListeners.add(l);
        }
    }

    public void removeDividerListener(FDividerListener l) {
        dividerListeners.remove(l);
    }

    private void fireDividerMoved() {
        int px = getDividerPositionPixel();
        for (FDividerListener l : dividerListeners) {
            l.dividerMoved(this, px, dividerPosition);
        }
    }

    // -----------------------------------------------------------------
    // One-Touch Collapse / Expand
    // -----------------------------------------------------------------

    private void toggleCollapse(boolean first) {
        if (first) {
            if (firstCollapsed) {
                animateDividerTo(preCollapsePosition);
            } else {
                preCollapsePosition = dividerPosition;
                animateDividerTo(0.0);
            }
        } else {
            if (secondCollapsed) {
                animateDividerTo(preCollapsePosition);
            } else {
                preCollapsePosition = dividerPosition;
                animateDividerTo(1.0);
            }
        }
    }

    private void animateDividerTo(double target) {
        collapseTarget = clampD(target, 0.0, 1.0);
        if (!animated) {
            setDividerPositionInternal(collapseTarget, true);
            return;
        }
        animatingCollapse = true;
        ensureRunning();
    }

    // -----------------------------------------------------------------
    // Layout
    // -----------------------------------------------------------------

    private int totalResizableSize() {
        int base = (orientation == FSplitPaneOrientation.HORIZONTAL) ? getWidth() : getHeight();
        return Math.max(0, base - dividerWidth);
    }

    @Override
    public void doLayout() {
        if (pendingDividerPixel != null) {
            int total = totalResizableSize();
            if (total > 0) {
                dividerPosition = clampD((double) pendingDividerPixel / (double) total, 0.0, 1.0);
                pendingDividerPixel = null;
            }
        }

        int w = getWidth();
        int h = getHeight();
        Insets in = getInsets();
        w -= in.left + in.right;
        h -= in.top + in.bottom;

        int total = Math.max(0, (orientation == FSplitPaneOrientation.HORIZONTAL ? w : h) - dividerWidth);
        int pos = clampInt((int) Math.round(dividerPosition * total),
                Math.min(minimumComponentSize, total),
                Math.max(0, total - minimumComponentSize));
        if (dragging && !continuousLayout && ghostPixel >= 0) {
            // Layout folgt während Ghost-Drag nicht der Maus — nur Repaint zeigt die Linie.
        }

        if (orientation == FSplitPaneOrientation.HORIZONTAL) {
            if (firstComponent != null) {
                firstComponent.setBounds(in.left, in.top, pos, h);
            }
            dividerBounds = new Rectangle(in.left + pos, in.top, dividerWidth, h);
            if (secondComponent != null) {
                secondComponent.setBounds(in.left + pos + dividerWidth, in.top, Math.max(0, w - pos - dividerWidth), h);
            }
        } else {
            if (firstComponent != null) {
                firstComponent.setBounds(in.left, in.top, w, pos);
            }
            dividerBounds = new Rectangle(in.left, in.top + pos, w, dividerWidth);
            if (secondComponent != null) {
                secondComponent.setBounds(in.left, in.top + pos + dividerWidth, w, Math.max(0, h - pos - dividerWidth));
            }
        }

        layoutOneTouchButtons();
    }

    private void layoutOneTouchButtons() {
        if (dividerBounds == null) {
            firstButtonBounds = null;
            secondButtonBounds = null;
            return;
        }
        int btn = Math.max(8, dividerWidth - 2);
        int margin = 6;
        if (orientation == FSplitPaneOrientation.HORIZONTAL) {
            int bx = dividerBounds.x + (dividerBounds.width - btn) / 2;
            firstButtonBounds = new Rectangle(bx, dividerBounds.y + margin, btn, btn);
            secondButtonBounds = new Rectangle(bx, dividerBounds.y + dividerBounds.height - margin - btn, btn, btn);
        } else {
            int by = dividerBounds.y + (dividerBounds.height - btn) / 2;
            firstButtonBounds = new Rectangle(dividerBounds.x + margin, by, btn, btn);
            secondButtonBounds = new Rectangle(dividerBounds.x + dividerBounds.width - margin - btn, by, btn, btn);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Dimension a = (firstComponent != null) ? firstComponent.getPreferredSize() : new Dimension(100, 100);
        Dimension b = (secondComponent != null) ? secondComponent.getPreferredSize() : new Dimension(100, 100);
        if (orientation == FSplitPaneOrientation.HORIZONTAL) {
            return new Dimension(a.width + b.width + dividerWidth, Math.max(a.height, b.height));
        } else {
            return new Dimension(Math.max(a.width, b.width), a.height + b.height + dividerWidth);
        }
    }

    // -----------------------------------------------------------------
    // Animation
    // -----------------------------------------------------------------

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean active = false;

        double targetHover = hovered ? 1.0 : 0.0;
        double hd = targetHover - hoverP;
        hoverP += hd * (hovered ? hoverEaseIn : hoverEaseOut);
        if (Math.abs(targetHover - hoverP) < 0.01) {
            hoverP = targetHover;
        } else {
            active = true;
        }

        double targetPress = pressingGrip ? 1.0 : 0.0;
        double pd = targetPress - pressP;
        pressP += pd * 0.30;
        if (Math.abs(targetPress - pressP) < 0.01) {
            pressP = targetPress;
        } else {
            active = true;
        }

        if (animatingCollapse) {
            double d = collapseTarget - dividerPosition;
            dividerPosition += d * collapseEase;
            if (Math.abs(d) < 0.003) {
                dividerPosition = collapseTarget;
                animatingCollapse = false;
                firstCollapsed = dividerPosition <= 0.0005;
                secondCollapsed = dividerPosition >= 0.9995;
                fireDividerMoved();
            } else {
                active = true;
            }
            revalidate();
        }

        repaint();
        if (!active) {
            timer.stop();
        }
    }

    // -----------------------------------------------------------------
    // Painting
    // -----------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (dividerBounds == null || dividerBounds.width <= 0 || dividerBounds.height <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            if (hoverP > 0.01) {
                drawGlow(g2, dividerBounds);
            }

            // Basisfläche
            g2.setColor(dividerBaseColor);
            g2.fill(dividerBounds);

            // Glasrand (nur Längsseiten)
            g2.setColor(dividerRimColor);
            g2.setStroke(new BasicStroke(rimStrokeWidth));
            if (orientation == FSplitPaneOrientation.HORIZONTAL) {
                g2.drawLine(dividerBounds.x, dividerBounds.y, dividerBounds.x, dividerBounds.y + dividerBounds.height);
                g2.drawLine(dividerBounds.x + dividerBounds.width, dividerBounds.y,
                        dividerBounds.x + dividerBounds.width, dividerBounds.y + dividerBounds.height);
            } else {
                g2.drawLine(dividerBounds.x, dividerBounds.y, dividerBounds.x + dividerBounds.width, dividerBounds.y);
                g2.drawLine(dividerBounds.x, dividerBounds.y + dividerBounds.height,
                        dividerBounds.x + dividerBounds.width, dividerBounds.y + dividerBounds.height);
            }

            drawGrip(g2, dividerBounds);

            if (oneTouchExpandable && hoverP > 0.02) {
                drawOneTouchButton(g2, firstButtonBounds, true);
                drawOneTouchButton(g2, secondButtonBounds, false);
            }

            if (dragging && !continuousLayout && ghostPixel >= 0) {
                drawGhostLine(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawGlow(Graphics2D g2, Rectangle db) {
        int layers = 4;
        for (int i = layers; i >= 1; i--) {
            int grow = i * 2;
            int alpha = (int) (hoverP * (24 - i * 4));
            if (alpha <= 0) {
                continue;
            }
            g2.setColor(FColors.withAlpha(glowColor, alpha));
            if (orientation == FSplitPaneOrientation.HORIZONTAL) {
                g2.fillRoundRect(db.x - grow, db.y, db.width + grow * 2, db.height, 6, 6);
            } else {
                g2.fillRoundRect(db.x, db.y - grow, db.width, db.height + grow * 2, 6, 6);
            }
        }
        g2.setColor(FColors.withAlpha(glowColor, (int) (hoverP * 55)));
        g2.fill(db);
    }

    private void drawGrip(Graphics2D g2, Rectangle db) {
        int cx = db.x + db.width / 2;
        int cy = db.y + db.height / 2;
        int r = 1;
        int gap = 4;
        Color c = FColors.withAlpha(gripColor, (int) (170 + pressP * 60));
        g2.setColor(c);
        if (orientation == FSplitPaneOrientation.HORIZONTAL) {
            for (int i = -1; i <= 1; i++) {
                int y = cy + i * gap;
                g2.fillOval(cx - r, y - r, r * 2, r * 2);
            }
        } else {
            for (int i = -1; i <= 1; i++) {
                int x = cx + i * gap;
                g2.fillOval(x - r, cy - r, r * 2, r * 2);
            }
        }
    }

    private void drawOneTouchButton(Graphics2D g2, Rectangle b, boolean isFirst) {
        if (b == null) {
            return;
        }
        int alpha = (int) (hoverP * 235);
        g2.setColor(FColors.withAlpha(dividerBaseColor.brighter(), Math.min(255, alpha)));
        g2.fillRoundRect(b.x, b.y, b.width, b.height, 4, 4);
        g2.setColor(FColors.withAlpha(dividerRimColor, alpha));
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(b.x, b.y, b.width - 1, b.height - 1, 4, 4);

        // Pfeilrichtung: zeigt Richtung des Kollabierens (bzw. umgekehrt wenn bereits kollabiert)
        boolean collapsed = isFirst ? firstCollapsed : secondCollapsed;
        int dir = arrowDirection(isFirst, collapsed);
        g2.setColor(FColors.withAlpha(Color.WHITE, alpha));
        paintArrow(g2, b, dir);
    }

    /** 0=links 1=rechts 2=oben 3=unten */
    private int arrowDirection(boolean isFirst, boolean collapsed) {
        if (orientation == FSplitPaneOrientation.HORIZONTAL) {
            boolean pointLeft = isFirst != collapsed;
            return pointLeft ? 0 : 1;
        } else {
            boolean pointUp = isFirst != collapsed;
            return pointUp ? 2 : 3;
        }
    }

    private void paintArrow(Graphics2D g2, Rectangle b, int dir) {
        int cx = b.x + b.width / 2;
        int cy = b.y + b.height / 2;
        int s = Math.max(2, Math.min(b.width, b.height) / 4);
        int[] xs;
        int[] ys;
        switch (dir) {
            case 0: // links
                xs = new int[]{cx + s, cx - s, cx + s};
                ys = new int[]{cy - s, cy, cy + s};
                break;
            case 1: // rechts
                xs = new int[]{cx - s, cx + s, cx - s};
                ys = new int[]{cy - s, cy, cy + s};
                break;
            case 2: // oben
                xs = new int[]{cx - s, cx, cx + s};
                ys = new int[]{cy + s, cy - s, cy + s};
                break;
            default: // unten
                xs = new int[]{cx - s, cx, cx + s};
                ys = new int[]{cy - s, cy + s, cy - s};
                break;
        }
        g2.fillPolygon(xs, ys, 3);
    }

    private void drawGhostLine(Graphics2D g2) {
        g2.setColor(FColors.withAlpha(glowColor, 200));
        g2.setStroke(new BasicStroke(2f));
        Insets in = getInsets();
        if (orientation == FSplitPaneOrientation.HORIZONTAL) {
            int x = in.left + ghostPixel + dividerWidth / 2;
            g2.drawLine(x, in.top, x, getHeight() - in.bottom);
        } else {
            int y = in.top + ghostPixel + dividerWidth / 2;
            g2.drawLine(in.left, y, getWidth() - in.right, y);
        }
    }

    // -----------------------------------------------------------------
    // Maus-Handling
    // -----------------------------------------------------------------

    private final class DividerMouse extends MouseAdapter {

        private int dragStartMouse;
        private int dragStartPixel;

        @Override
        public void mouseMoved(MouseEvent e) {
            boolean overDivider = dividerBounds != null && dividerBounds.contains(e.getPoint());
            if (overDivider != hovered) {
                hovered = overDivider;
                setCursor(overDivider ? resizeCursor() : Cursor.getDefaultCursor());
                ensureRunning();
            }
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (hovered) {
                hovered = false;
                setCursor(Cursor.getDefaultCursor());
                ensureRunning();
            }
        }

        @Override
        public void mousePressed(MouseEvent e) {
            if (dividerBounds == null || !dividerBounds.contains(e.getPoint())) {
                return;
            }
            if (oneTouchExpandable) {
                if (firstButtonBounds != null && firstButtonBounds.contains(e.getPoint())) {
                    toggleCollapse(true);
                    return;
                }
                if (secondButtonBounds != null && secondButtonBounds.contains(e.getPoint())) {
                    toggleCollapse(false);
                    return;
                }
            }
            dragging = true;
            pressingGrip = true;
            dragStartMouse = (orientation == FSplitPaneOrientation.HORIZONTAL) ? e.getX() : e.getY();
            dragStartPixel = getDividerPositionPixel();
            ghostPixel = dragStartPixel;
            ensureRunning();
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (!dragging) {
                return;
            }
            int cur = (orientation == FSplitPaneOrientation.HORIZONTAL) ? e.getX() : e.getY();
            int delta = cur - dragStartMouse;
            int total = totalResizableSize();
            int lo = Math.min(minimumComponentSize, total);
            int hi = Math.max(lo, total - minimumComponentSize);
            int newPixel = clampInt(dragStartPixel + delta, lo, hi);
            if (continuousLayout) {
                setDividerPositionPixel(newPixel);
            } else {
                ghostPixel = newPixel;
                repaint();
            }
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (dragging) {
                dragging = false;
                pressingGrip = false;
                if (!continuousLayout && ghostPixel >= 0) {
                    setDividerPositionPixel(ghostPixel);
                }
                ghostPixel = -1;
                ensureRunning();
            }
        }
    }

    private Cursor resizeCursor() {
        return Cursor.getPredefinedCursor(orientation == FSplitPaneOrientation.HORIZONTAL
                ? Cursor.E_RESIZE_CURSOR
                : Cursor.N_RESIZE_CURSOR);
    }

    // -----------------------------------------------------------------
    // Hilfsmethoden
    // -----------------------------------------------------------------

    private static int clampInt(int v, int lo, int hi) {
        if (hi < lo) {
            hi = lo;
        }
        return Math.max(lo, Math.min(hi, v));
    }

    private static double clampD(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
