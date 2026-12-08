package com.dan.fliquidtabs;

import com.dan.ficons.FIcon;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tab-Leiste im F-Stil, deren Auswahl-Indikator sich wie ein
 * <b>Quecksilber-Tropfen</b> verhält.
 *
 * <p>Beim Tab-Wechsel gleitet der Indikator nicht einfach herüber: ein
 * führender Tropfen federt zum Ziel, während der zurückbleibende Rest über eine
 * echte {@linkplain FMetaball Metaball-Brücke} noch daran hängt. Die Brücke wird
 * dünner, reißt bei einem einstellbaren Abstand ab (mit kleinem Spritzer), und
 * der ankommende Tropfen verschmilzt am Ziel unter elastischem Wobbeln. Während
 * der Fahrt wird der Tropfen durch seine eigene Geschwindigkeit in die Länge
 * gezogen.</p>
 *
 * <p>Die Leiste ist eigenständig verwendbar oder als Teil des
 * {@link FLiquidTabs}-Containers, der zusätzlich die Inhalte umschaltet.</p>
 *
 * @author com.dan
 */
public class FLiquidTabBar extends JComponent {

    // ================================================================= Farben

    private Color liquidColorTop      = new Color(0x00, 0xB5, 0xAD);
    private Color liquidColorBottom   = new Color(0x8B, 0x00, 0x24);
    private Color barColor            = new Color(0x1B, 0x25, 0x30);
    private Color glassRim            = new Color(140, 200, 255, 160);
    private Color glassBody           = new Color(180, 220, 255, 35);
    private Color glassHighlight      = new Color(255, 255, 255, 110);
    private Color shadowColor         = new Color(0, 0, 0, 90);
    private Color glowColor           = new Color(0x00, 0xB5, 0xAD, 120);
    private Color rippleColor         = new Color(200, 240, 255, 200);
    private Color textColor           = new Color(0x8F, 0xA9, 0xB6);
    private Color selectedTextColor   = new Color(0xEA, 0xFB, 0xFF);
    private Color badgeColor          = new Color(0xB3, 0x00, 0x1B);
    private Color badgeTextColor      = new Color(0xFF, 0xF2, 0xF5);
    private Color accentColor         = new Color(0x00, 0xB5, 0xAD);

    // ============================================================= Geometrie

    private int   barHeight      = 48;
    private int   tabPadX        = 16;
    private int   tabGap         = 4;
    private int   tabMarginY     = 6;
    private int   indicatorInset = 2;
    private int   iconSize       = 16;
    private int   iconGap        = 7;
    private int   closeSize      = 12;
    private int   chevronWidth   = 30;
    private int   edgeFadeWidth  = 22;
    private float rimStrokeWidth = 1.6f;
    private int   accentHeight   = 3;

    // ============================================================= Animation

    private double headStiffness      = 0.190;
    private double headDamping        = 0.520;
    private double tailStiffness      = 0.055;
    private double tailDamping        = 0.560;
    private double widthEase          = 0.220;
    private double wobbleAmount       = 0.240;
    private double wobbleDecay        = 0.905;
    private double wobbleSpeed        = 0.330;
    private double stretchFactor      = 0.014;
    private double breakDistanceFactor = 2.5;
    private double curvature          = 0.50;
    private double handleSize         = 2.4;
    private double hoverEaseIn        = 0.20;
    private double hoverEaseOut       = 0.14;
    private double rippleSpeed        = 0.14;
    private double rippleFade         = 0.045;
    private double scrollEase         = 0.22;

    // ================================================================= Flags

    private boolean animated       = true;
    private boolean rippleEnabled  = true;
    private boolean indicatorGlow  = true;
    private boolean splashOnBreak  = true;
    private boolean showIcons      = true;
    private boolean showLabels     = true;

    private FTabPlacement placement = FTabPlacement.TOP;
    private FTabOverflow  overflow  = FTabOverflow.CHEVRON;

    // ================================================================= Daten

    private FLiquidTabsModel model;
    private int selectedIndex = 0;

    private final CopyOnWriteArrayList<FLiquidTabsListener> listeners =
            new CopyOnWriteArrayList<FLiquidTabsListener>();

    // ================================================================ Zustand

    private final List<TabState> states = new ArrayList<TabState>();
    private double[] tabX = new double[0];
    private double[] tabW = new double[0];
    private double   contentWidth;
    private boolean  layoutDirty = true;

    // Indikator (Tropfen)
    private double headX, headV, headHalfW, headScale = 1.0;
    private double tailX, tailV, tailHalfW, tailScale;
    private double transStartX;
    private boolean transitionActive;
    private boolean wasConnected;
    private double wobble, wobblePhase;

    // Splash beim Abriss
    private double splashX, splashR, splashLife;

    private double scrollX, scrollTarget;

    private int hoverIndex = -1;
    private int pressIndex = -1;
    private int closeHoverIndex = -1;
    private boolean chevronHover;
    private double chevronHoverAnim;

    private boolean snapPending = true;
    private Timer timer;
    private final ModelBridge bridge = new ModelBridge();

    // ================================================================ Aufbau

    public FLiquidTabBar() {
        setOpaque(false);
        setFocusable(true);
        setFont(FTheme.getInstance().getFont(FFontRole.BUTTON));
        setModel(DefaultFLiquidTabsModel.sample());
        installInput();
    }

    public FLiquidTabBar(FLiquidTabsModel model) {
        this();
        setModel(model);
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { updateHover(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            @Override public void mouseExited(MouseEvent e)  { updateHover(-9999, -9999); }

            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int i = tabAt(e.getX(), e.getY());
                pressIndex = i;
                if (i >= 0 && rippleEnabled) {
                    TabState st = states.get(i);
                    st.rippleX = e.getX() + scrollX;
                    st.rippleR = 0;
                    st.rippleA = 1.0;
                }
                ensureRunning();
                repaint();
            }

            @Override public void mouseReleased(MouseEvent e) {
                int i = tabAt(e.getX(), e.getY());
                if (i >= 0 && i == pressIndex) {
                    if (isOverClose(i, e.getX(), e.getY())) {
                        requestClose(i);
                    } else {
                        setSelectedIndex(i);
                    }
                } else if (isOverChevron(e.getX(), e.getY())) {
                    fireOverflowRequested();
                }
                pressIndex = -1;
                ensureRunning();
                repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                if (!isScrollable()) return;
                scrollTarget = clamp(scrollTarget + e.getWheelRotation() * 48,
                        0, Math.max(0, contentWidth - viewWidth()));
                ensureRunning();
            }
        });

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        snapPending = true;
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    @Override
    public void setFont(Font f) {
        super.setFont(f);
        layoutDirty = true;
        revalidate();
        repaint();
    }

    // ================================================================= Model

    public FLiquidTabsModel getModel() { return model; }

    public void setModel(FLiquidTabsModel m) {
        if (this.model != null) this.model.removePropertyChangeListener(bridge);
        this.model = m;
        if (this.model != null) this.model.addPropertyChangeListener(bridge);
        rebuildStates();
        if (selectedIndex >= tabCount()) selectedIndex = Math.max(0, tabCount() - 1);
        snapPending = true;
        layoutDirty = true;
        revalidate();
        repaint();
    }

    private class ModelBridge implements PropertyChangeListener {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            rebuildStates();
            if (selectedIndex >= tabCount()) selectedIndex = Math.max(0, tabCount() - 1);
            layoutDirty = true;
            revalidate();
            repaint();
            ensureRunning();
        }
    }

    private void rebuildStates() {
        states.clear();
        hoverIndex = -1;
        pressIndex = -1;
        closeHoverIndex = -1;
        for (int i = 0; i < tabCount(); i++) {
            TabState st = new TabState();
            st.selectedness = (i == selectedIndex) ? 1.0 : 0.0;
            states.add(st);
        }
    }

    private int tabCount() { return model == null ? 0 : model.getTabCount(); }

    // ============================================================== Auswahl

    public int getSelectedIndex() { return selectedIndex; }

    /**
     * Wählt einen Tab und startet die Tropfen-Animation. Ein bereits gewählter
     * oder deaktivierter Tab wird ignoriert.
     */
    public void setSelectedIndex(int index) {
        if (index < 0 || index >= tabCount()) return;
        FLiquidTab t = model.getTab(index);
        if (t == null || !t.isEnabled()) return;
        if (index == selectedIndex) { scrollToIndex(index); return; }

        selectedIndex = index;
        startTransition();
        scrollToIndex(index);
        fireTabSelected(index, t);
        ensureRunning();
        repaint();
    }

    /** Wählt einen Tab ohne Animation (Tropfen springt sofort ans Ziel). */
    public void setSelectedIndexImmediate(int index) {
        if (index < 0 || index >= tabCount()) return;
        selectedIndex = index;
        transitionActive = false;
        snapPending = true;
        repaint();
    }

    public FLiquidTab getSelectedTab() {
        return model == null ? null : model.getTab(selectedIndex);
    }

    private void startTransition() {
        transStartX = headX;
        tailX = headX;
        tailV = headV * 0.35;
        tailHalfW = headHalfW;
        tailScale = 1.0;
        headScale = 0.55;
        transitionActive = true;
        wasConnected = true;
        wobble = 0.0;
    }

    private void requestClose(int index) {
        FLiquidTab t = model.getTab(index);
        if (t == null) return;
        boolean allow = true;
        for (FLiquidTabsListener l : listeners) {
            if (!l.tabClosing(this, index, t)) allow = false;
        }
        if (!allow) return;
        if (model instanceof DefaultFLiquidTabsModel) {
            ((DefaultFLiquidTabsModel) model).remove(index);
            if (selectedIndex >= tabCount()) selectedIndex = Math.max(0, tabCount() - 1);
            snapPending = true;
        }
    }

    // ============================================================== Layout

    private void ensureLayout() {
        // Sicherheitsnetz: Model direkt verändert, ohne fireChanged()
        if (states.size() != tabCount()) rebuildStates();
        if (!layoutDirty) return;
        FontMetrics fm = getFontMetrics(getFont());
        int n = tabCount();
        tabX = new double[n];
        tabW = new double[n];

        double x = 0;
        for (int i = 0; i < n; i++) {
            tabW[i] = naturalWidth(model.getTab(i), fm);
            tabX[i] = x;
            x += tabW[i] + tabGap;
        }
        contentWidth = n == 0 ? 0 : x - tabGap;

        // Stauchen, wenn gewünscht und nötig
        if (overflow == FTabOverflow.SHRINK && n > 0) {
            double view = viewWidth();
            if (contentWidth > view && view > 0) {
                double f = view / contentWidth;
                double cx = 0;
                for (int i = 0; i < n; i++) {
                    tabW[i] = Math.max(minTabWidth(), tabW[i] * f);
                    tabX[i] = cx;
                    cx += tabW[i] + tabGap;
                }
                contentWidth = cx - tabGap;
            }
            scrollTarget = 0;
        }
        layoutDirty = false;
    }

    private double minTabWidth() {
        return tabPadX + iconSize + 8;
    }

    private double naturalWidth(FLiquidTab t, FontMetrics fm) {
        if (t == null) return minTabWidth();
        double w = tabPadX * 2.0;
        boolean hasIcon = showIcons && t.getIcon() != null;
        if (hasIcon) w += iconSize;
        if (showLabels && t.getLabel().length() > 0) {
            if (hasIcon) w += iconGap;
            w += fm.stringWidth(t.getLabel());
        }
        if (t.getBadgeCount() > 0) {
            String s = t.getBadgeCount() > 99 ? "99+" : Integer.toString(t.getBadgeCount());
            w += 8 + fm.stringWidth(s) + 10;
        }
        if (t.isClosable()) w += 6 + closeSize;
        return Math.max(minTabWidth(), w);
    }

    private double viewWidth() {
        double w = getWidth();
        if (isChevronVisible()) w -= chevronWidth;
        return Math.max(0, w);
    }

    private boolean isScrollable() {
        return overflow == FTabOverflow.CHEVRON && contentWidth > viewWidth() + 0.5;
    }

    /** {@code true}, wenn die Tabs nicht vollständig in die Leiste passen. */
    public boolean isOverflowActive() {
        ensureLayout();
        return overflow == FTabOverflow.CHEVRON
                && contentWidth > getWidth() - (double) chevronWidth + 0.5;
    }

    private boolean isChevronVisible() {
        return overflow == FTabOverflow.CHEVRON
                && contentWidth > getWidth() - (double) chevronWidth + 0.5;
    }

    /** Rechteck des Chevron-Knopfs in Komponenten-Koordinaten (nie {@code null}). */
    public Rectangle getChevronBounds() {
        return new Rectangle(getWidth() - chevronWidth, 0, chevronWidth, getHeight());
    }

    /** Scrollt den Tab so weit ins Sichtfeld, dass er ganz sichtbar ist. */
    public void scrollToIndex(int index) {
        ensureLayout();
        if (!isScrollable() || index < 0 || index >= tabX.length) return;
        double view = viewWidth();
        double left = tabX[index] - 12;
        double right = tabX[index] + tabW[index] + 12;
        if (left < scrollTarget) scrollTarget = left;
        else if (right > scrollTarget + view) scrollTarget = right - view;
        scrollTarget = clamp(scrollTarget, 0, Math.max(0, contentWidth - view));
        ensureRunning();
    }

    private double centerOf(int i) {
        return i >= 0 && i < tabX.length ? tabX[i] + tabW[i] / 2.0 : 0;
    }

    private double halfWidthOf(int i) {
        return i >= 0 && i < tabW.length
                ? Math.max(indicatorHeight() / 2.0, tabW[i] / 2.0 - indicatorInset)
                : indicatorHeight() / 2.0;
    }

    private double indicatorHeight() {
        return Math.max(8, barHeight - 2 * tabMarginY);
    }

    private double indicatorCenterY() {
        return getHeight() / 2.0;
    }

    // ============================================================== Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (transitionActive || wobble > 0.002 || splashLife > 0.002) return true;
        if (Math.abs(scrollTarget - scrollX) > 0.4) return true;
        if (Math.abs(chevronHoverAnim - (chevronHover ? 1 : 0)) > 0.004) return true;
        ensureLayout();
        double tx = centerOf(selectedIndex);
        if (Math.abs(tx - headX) > 0.3 || Math.abs(headV) > 0.3) return true;
        if (Math.abs(halfWidthOf(selectedIndex) - headHalfW) > 0.3) return true;
        for (int i = 0; i < states.size(); i++) {
            TabState st = states.get(i);
            double sel = (i == selectedIndex) ? 1.0 : 0.0;
            if (Math.abs(st.selectedness - sel) > 0.004) return true;
            if (st.hover > 0.004 || st.press > 0.004 || st.closeHover > 0.004) return true;
            if (st.rippleA > 0.004) return true;
        }
        return false;
    }

    private void tick() {
        ensureLayout();
        int n = tabCount();

        if (snapPending && n > 0 && getWidth() > 0) {
            snapIndicator();
            snapPending = false;
        }

        // --- Scrollen ---
        scrollX += (scrollTarget - scrollX) * scrollEase;
        if (Math.abs(scrollTarget - scrollX) < 0.4) scrollX = scrollTarget;

        // --- Chevron ---
        chevronHoverAnim = ease(chevronHoverAnim, chevronHover ? 1 : 0, hoverEaseIn, hoverEaseOut);

        // --- Tab-Zustände ---
        for (int i = 0; i < states.size(); i++) {
            TabState st = states.get(i);
            st.hover = ease(st.hover, i == hoverIndex ? 1 : 0, hoverEaseIn, hoverEaseOut);
            st.press = ease(st.press, i == pressIndex ? 1 : 0, 0.32, 0.20);
            st.closeHover = ease(st.closeHover, i == closeHoverIndex ? 1 : 0, 0.28, 0.18);
            st.selectedness = ease(st.selectedness, i == selectedIndex ? 1 : 0,
                    hoverEaseIn, hoverEaseOut);
            if (st.rippleA > 0) {
                st.rippleR += (maxRippleRadius(i) - st.rippleR) * rippleSpeed;
                st.rippleA -= rippleFade;
                if (st.rippleA < 0) st.rippleA = 0;
            }
        }

        // --- Tropfen ---
        if (n > 0) {
            double tx = centerOf(selectedIndex);
            double tw = halfWidthOf(selectedIndex);

            double acc = (tx - headX) * headStiffness - headV * headDamping;
            headV += acc;
            headX += headV;
            headHalfW += (tw - headHalfW) * widthEase;

            if (transitionActive) {
                double at = (tx - tailX) * tailStiffness - tailV * tailDamping;
                tailV += at;
                tailX += tailV;
                tailHalfW += (tw - tailHalfW) * widthEase * 0.5;

                double span = Math.abs(tx - transStartX);
                double prog = span < 0.5
                        ? 1.0
                        : clamp(Math.abs(headX - transStartX) / span, 0.0, 1.0);
                headScale = clamp(0.55 + prog * 0.60, 0.0, 1.0);
                tailScale = clamp(1.10 - prog * 1.35, 0.0, 1.0);

                boolean conn = tailScale > 0.02 && bridgeConnected();
                if (wasConnected && !conn && splashOnBreak && tailScale > 0.02) {
                    splashX = (headX + tailX) / 2.0;
                    splashR = indicatorHeight() * 0.25;
                    splashLife = 1.0;
                }
                wasConnected = conn;

                if (prog > 0.995 && Math.abs(headV) < 0.30 && tailScale <= 0.0) {
                    transitionActive = false;
                    headScale = 1.0;
                    tailScale = 0.0;
                    wobble = 1.0;
                    wobblePhase = 0.0;
                    fireTransitionFinished(selectedIndex);
                }
            } else {
                headScale += (1.0 - headScale) * 0.25;
            }
        }

        if (wobble > 0.001) {
            wobblePhase += wobbleSpeed;
            wobble *= wobbleDecay;
            if (wobble < 0.002) wobble = 0.0;
        }

        if (splashLife > 0) {
            splashR += indicatorHeight() * 0.09;
            splashLife -= 0.055;
            if (splashLife < 0) splashLife = 0;
        }

        repaint();
        if (!animated || !needsAnimation()) timer.stop();
    }

    private void snapIndicator() {
        headX = tailX = centerOf(selectedIndex);
        headHalfW = tailHalfW = halfWidthOf(selectedIndex);
        headV = tailV = 0;
        headScale = 1.0;
        tailScale = 0.0;
        transitionActive = false;
        wobble = 0.0;
    }

    private double maxRippleRadius(int i) {
        if (i < 0 || i >= tabW.length) return 40;
        return Math.max(tabW[i], indicatorHeight()) * 1.1;
    }

    private boolean bridgeConnected() {
        double r = indicatorHeight() / 2.0;
        double rH = r * headScale;
        double rT = r * tailScale;
        double dir = Math.signum(headX - tailX);
        if (dir == 0) return true;
        double hc = headX - dir * Math.max(0, headHalfW - rH);
        double tc = tailX + dir * Math.max(0, tailHalfW - rT);
        return FMetaball.isConnected(tc, 0, rT, hc, 0, rH, breakDistanceFactor);
    }

    private static double ease(double cur, double target, double in, double out) {
        double speed = target > cur ? in : out;
        double next = cur + (target - cur) * speed;
        if (Math.abs(target - next) < 0.004) next = target;
        return next;
    }

    // ================================================================ Treffer

    private void updateHover(int mx, int my) {
        int i = tabAt(mx, my);
        int ch = (i >= 0 && isOverClose(i, mx, my)) ? i : -1;
        boolean chev = isOverChevron(mx, my);
        if (i != hoverIndex || ch != closeHoverIndex || chev != chevronHover) {
            hoverIndex = i;
            closeHoverIndex = ch;
            chevronHover = chev;
            setCursor(Cursor.getPredefinedCursor(
                    (i >= 0 || chev) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            ensureRunning();
            repaint();
        }
    }

    /** Tab-Index an Komponenten-Koordinate oder {@code -1}. */
    public int tabAt(int mx, int my) {
        ensureLayout();
        if (my < 0 || my > getHeight()) return -1;
        if (isOverChevron(mx, my)) return -1;
        double cx = mx + scrollX;
        for (int i = 0; i < tabX.length; i++) {
            if (cx >= tabX[i] && cx <= tabX[i] + tabW[i]) {
                FLiquidTab t = model.getTab(i);
                return (t != null && t.isEnabled()) ? i : -1;
            }
        }
        return -1;
    }

    private boolean isOverChevron(int mx, int my) {
        if (!isChevronVisible()) return false;
        return mx >= getWidth() - chevronWidth && my >= 0 && my <= getHeight();
    }

    private boolean isOverClose(int i, int mx, int my) {
        FLiquidTab t = model == null ? null : model.getTab(i);
        if (t == null || !t.isClosable()) return false;
        double cx = closeCenterX(i) - scrollX;
        double cy = indicatorCenterY();
        double dx = mx - cx, dy = my - cy;
        double r = closeSize * 0.75;
        return dx * dx + dy * dy <= r * r;
    }

    private double closeCenterX(int i) {
        return tabX[i] + tabW[i] - tabPadX * 0.55 - closeSize / 2.0;
    }

    // ================================================================ Painting

    @Override
    protected void paintComponent(Graphics g) {
        ensureLayout();
        if (snapPending && tabCount() > 0 && getWidth() > 0) {
            snapIndicator();
            snapPending = false;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            paintBarBackground(g2);

            Graphics2D gc = (Graphics2D) g2.create();
            try {
                gc.clipRect(0, 0, (int) Math.ceil(viewWidth()), getHeight());
                gc.translate(-scrollX, 0.0);
                paintIndicator(gc);
                paintTabs(gc);
            } finally {
                gc.dispose();
            }

            paintEdgeFades(g2);
            paintChevron(g2);
        } finally {
            g2.dispose();
        }
    }

    private void paintBarBackground(Graphics2D g2) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        g2.setColor(barColor);
        g2.fillRect(0, 0, w, h);

        // Glasfüllung + Glanz von oben
        g2.setColor(glassBody);
        g2.fillRect(0, 0, w, h);
        g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(glassHighlight, 0.22f),
                0, h * 0.75f, FColors.withAlpha(glassHighlight, 0f)));
        g2.fillRect(0, 0, w, h);

        // Akzentkante an der Inhaltsseite
        int ay = placement == FTabPlacement.TOP ? h - accentHeight : 0;
        g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(accentColor, 0.85f),
                w, 0, FColors.withAlpha(liquidColorBottom, 0.85f)));
        g2.fillRect(0, ay, w, accentHeight);

        // feine Trennlinie
        g2.setColor(FColors.withAlpha(glassRim, 0.35f));
        int ly = placement == FTabPlacement.TOP ? h - accentHeight : accentHeight;
        g2.drawLine(0, ly, w, ly);
    }

    private void paintIndicator(Graphics2D g2) {
        if (tabCount() == 0) return;
        double cy = indicatorCenterY();
        double baseR = indicatorHeight() / 2.0;

        // Wobble: breiter ⇄ flacher, abklingend
        double k = wobbleAmount * wobble * Math.sin(wobblePhase);
        // Streckung durch Eigengeschwindigkeit
        double stretch = clamp(Math.abs(headV) * stretchFactor, 0.0, 0.32);

        double rH = baseR * headScale * (1.0 - k) * (1.0 - stretch * 0.55);
        double wH = Math.max(rH, headHalfW * (1.0 + k) * (1.0 + stretch));
        double rT = baseR * tailScale;
        double wT = Math.max(rT, tailHalfW * tailScale);

        if (rH <= 0.4) return;

        // Vereinigte Fläche: Kopf + Rest + Brücke — in einem Zug gefüllt,
        // damit halbtransparente Schichten nicht doppelt auftragen.
        Area blob = new Area(capsule(headX, cy, wH, rH));
        if (rT > 0.4) {
            blob.add(new Area(capsule(tailX, cy, wT, rT)));
            double dir = Math.signum(headX - tailX);
            if (dir != 0) {
                double hc = headX - dir * Math.max(0, wH - rH);
                double tc = tailX + dir * Math.max(0, wT - rT);
                Path2D.Double b = FMetaball.bridge(tc, cy, rT, hc, cy, rH,
                        handleSize, curvature, breakDistanceFactor);
                if (b != null) blob.add(new Area(b));
            }
        }

        Rectangle bb = blob.getBounds();
        if (bb.width <= 0 || bb.height <= 0) return;

        // Leuchthof
        if (indicatorGlow) {
            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            g2.setColor(FColors.withAlpha(glowColor, 0.55f));
            g2.fill(grow(blob, 5.0));
            g2.setComposite(oc);
        }

        // Schatten
        Graphics2D gs = (Graphics2D) g2.create();
        gs.translate(0, 2.0);
        gs.setColor(shadowColor);
        gs.fill(blob);
        gs.dispose();

        // Flüssigkeit
        Color top = tintOf(model.getTab(selectedIndex), liquidColorTop);
        Color bottom = tintOf2(model.getTab(selectedIndex));
        g2.setPaint(new GradientPaint(0, (float) (cy - baseR), top,
                0, (float) (cy + baseR), bottom));
        g2.fill(blob);

        // Glaskörper + Glanz
        g2.setColor(glassBody);
        g2.fill(blob);
        Shape oldClip = g2.getClip();
        g2.clip(blob);
        g2.setPaint(new GradientPaint(0, (float) (cy - baseR),
                FColors.withAlpha(glassHighlight, 0.85f),
                0, (float) cy, FColors.withAlpha(glassHighlight, 0f)));
        g2.fillRect(bb.x - 2, (int) (cy - baseR) - 2, bb.width + 4, (int) baseR + 4);
        g2.setPaint(new GradientPaint(0, (float) (cy + baseR * 0.35), FColors.withAlpha(glassHighlight, 0f),
                0, (float) (cy + baseR), FColors.withAlpha(glassHighlight, 0.30f)));
        g2.fillRect(bb.x - 2, (int) cy, bb.width + 4, (int) baseR + 4);
        g2.setClip(oldClip);

        // Rim
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(rimStrokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(glassRim);
        g2.draw(blob);
        g2.setStroke(os);

        // Spritzer beim Abriss
        if (splashLife > 0) {
            g2.setStroke(new BasicStroke(Math.max(0.8f, 2.6f * (float) splashLife)));
            g2.setColor(FColors.withAlpha(rippleColor, (float) splashLife * 0.6f));
            g2.draw(new Ellipse2D.Double(splashX - splashR, cy - splashR,
                    splashR * 2, splashR * 2));
            g2.setStroke(os);
        }
    }

    private void paintTabs(Graphics2D g2) {
        FontMetrics fm = g2.getFontMetrics(getFont());
        double cy = indicatorCenterY();

        for (int i = 0; i < tabCount(); i++) {
            FLiquidTab t = model.getTab(i);
            TabState st = states.get(i);
            if (t == null) continue;

            double x = tabX[i], w = tabW[i];
            double r = indicatorHeight() / 2.0;
            Shape pill = new RoundRectangle2D.Double(x + indicatorInset, cy - r,
                    Math.max(1, w - indicatorInset * 2), r * 2, r * 2, r * 2);

            // Hover-Schimmer (nicht auf dem gewählten Tab, dort liegt der Tropfen)
            double hoverAlpha = st.hover * (1.0 - st.selectedness) * 0.16;
            if (hoverAlpha > 0.004) {
                g2.setColor(FColors.withAlpha(glassHighlight, (float) hoverAlpha));
                g2.fill(pill);
            }

            // Ripple, auf die Tab-Pille geclippt
            if (st.rippleA > 0.004) {
                Shape oc = g2.getClip();
                g2.clip(pill);
                g2.setColor(FColors.withAlpha(rippleColor, (float) (st.rippleA * 0.45)));
                g2.fill(new Ellipse2D.Double(st.rippleX - st.rippleR, cy - st.rippleR,
                        st.rippleR * 2, st.rippleR * 2));
                g2.setClip(oc);
            }

            // Inhalt zentriert legen
            double contentW = 0;
            boolean hasIcon = showIcons && t.getIcon() != null;
            boolean hasText = showLabels && t.getLabel().length() > 0;
            String badge = t.getBadgeCount() > 0
                    ? (t.getBadgeCount() > 99 ? "99+" : Integer.toString(t.getBadgeCount()))
                    : null;

            if (hasIcon) contentW += iconSize;
            if (hasText) contentW += (hasIcon ? iconGap : 0) + fm.stringWidth(t.getLabel());
            if (badge != null) contentW += 8 + fm.stringWidth(badge) + 10;

            double closeReserve = t.isClosable() ? (6 + closeSize) : 0;
            double cxStart = x + (w - closeReserve - contentW) / 2.0;
            double px = cxStart;

            float alpha = t.isEnabled() ? 1f : 0.40f;
            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

            if (hasIcon) {
                paintGlyph(g2, t.getIcon(), px + iconSize / 2.0, cy, iconSize, 1f);
                px += iconSize + (hasText ? iconGap : 0);
            }

            if (hasText) {
                Color base = FColors.blend(textColor, selectedTextColor,
                        (float) clamp(st.selectedness + st.hover * 0.45, 0, 1));
                g2.setFont(getFont());
                g2.setColor(base);
                g2.drawString(t.getLabel(), (float) px,
                        (float) (cy + fm.getAscent() * 0.36));
                px += fm.stringWidth(t.getLabel());
            }

            if (badge != null) {
                px += 8;
                paintBadge(g2, px, cy, badge, fm);
                px += fm.stringWidth(badge) + 10;
            }

            if (t.isClosable()) {
                paintClose(g2, closeCenterX(i), cy, st);
            }

            g2.setComposite(oc);
        }
    }

    private void paintBadge(Graphics2D g2, double x, double cy, String txt, FontMetrics fm) {
        double h = fm.getHeight() * 0.82;
        double w = fm.stringWidth(txt) + 10;
        Shape pill = new RoundRectangle2D.Double(x, cy - h / 2, w, h, h, h);
        g2.setColor(FColors.withAlpha(shadowColor, 0.5f));
        g2.fill(new RoundRectangle2D.Double(x, cy - h / 2 + 1.2, w, h, h, h));
        g2.setColor(badgeColor);
        g2.fill(pill);
        g2.setColor(FColors.withAlpha(glassHighlight, 0.5f));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(pill);
        g2.setColor(badgeTextColor);
        g2.drawString(txt, (float) (x + 5), (float) (cy + fm.getAscent() * 0.34));
    }

    private void paintClose(Graphics2D g2, double cx, double cy, TabState st) {
        double a = 0.35 + 0.65 * st.hover;
        double r = closeSize * 0.72;
        if (st.closeHover > 0.01) {
            g2.setColor(FColors.withAlpha(liquidColorBottom, (float) (st.closeHover * 0.75)));
            g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        }
        double d = closeSize * 0.28;
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.withAlpha(
                FColors.blend(textColor, selectedTextColor, (float) st.closeHover),
                (float) clamp(a, 0, 1)));
        g2.draw(new Line2D.Double(cx - d, cy - d, cx + d, cy + d));
        g2.draw(new Line2D.Double(cx + d, cy - d, cx - d, cy + d));
        g2.setStroke(os);
    }

    private void paintEdgeFades(Graphics2D g2) {
        if (!isScrollable() || edgeFadeWidth <= 0) return;
        int h = getHeight();
        double view = viewWidth();

        if (scrollX > 1) {
            g2.setPaint(new GradientPaint(0, 0, FColors.withAlpha(barColor, 0.95f),
                    edgeFadeWidth, 0, FColors.withAlpha(barColor, 0f)));
            g2.fillRect(0, 0, edgeFadeWidth, h);
        }
        if (scrollX < contentWidth - view - 1) {
            int x0 = (int) (view - edgeFadeWidth);
            g2.setPaint(new GradientPaint(x0, 0, FColors.withAlpha(barColor, 0f),
                    (float) view, 0, FColors.withAlpha(barColor, 0.95f)));
            g2.fillRect(x0, 0, edgeFadeWidth, h);
        }
    }

    private void paintChevron(Graphics2D g2) {
        if (!isChevronVisible()) return;
        Rectangle r = getChevronBounds();
        double cx = r.getCenterX(), cy = r.getCenterY();

        if (chevronHoverAnim > 0.01) {
            double rr = chevronWidth * 0.38;
            g2.setColor(FColors.withAlpha(glassHighlight, (float) (chevronHoverAnim * 0.20)));
            g2.fill(new Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));
        }

        double d = 4.2;
        Stroke os = g2.getStroke();
        g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(FColors.blend(textColor, selectedTextColor, (float) chevronHoverAnim));
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx - d, cy - d * 0.5);
        p.lineTo(cx, cy + d * 0.6);
        p.lineTo(cx + d, cy - d * 0.5);
        g2.draw(p);
        g2.setStroke(os);
    }

    // ------------------------------------------------------------ Mal-Helfer

    private static Shape capsule(double cx, double cy, double halfW, double r) {
        double w = Math.max(r * 2, halfW * 2);
        return new RoundRectangle2D.Double(cx - w / 2, cy - r, w, r * 2, r * 2, r * 2);
    }

    /** Grob aufgeblasene Kopie einer Fläche (für den Leuchthof). */
    private static Shape grow(Area a, double amount) {
        Rectangle b = a.getBounds();
        if (b.width <= 0 || b.height <= 0) return a;
        double sx = (b.width + amount * 2) / (double) b.width;
        double sy = (b.height + amount * 2) / (double) b.height;
        java.awt.geom.AffineTransform t = new java.awt.geom.AffineTransform();
        t.translate(b.getCenterX(), b.getCenterY());
        t.scale(sx, sy);
        t.translate(-b.getCenterX(), -b.getCenterY());
        return t.createTransformedShape(a);
    }

    private void paintGlyph(Graphics2D g2, FIcon icon, double cx, double cy,
                            int dim, float alpha) {
        if (icon == null || dim < 3) return;
        Graphics2D gi = (Graphics2D) g2.create();
        try {
            gi.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            gi.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    clampF(alpha, 0f, 1f)));
            gi.translate(cx - dim / 2.0, cy - dim / 2.0);
            icon.paintGlyph(gi, dim);
        } finally {
            gi.dispose();
        }
    }

    private Color tintOf(FLiquidTab t, Color fallback) {
        return t != null && t.getTint() != null ? t.getTint() : fallback;
    }

    private Color tintOf2(FLiquidTab t) {
        return t != null && t.getTint() != null
                ? FColors.darken(t.getTint(), 0.45f) : liquidColorBottom;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float clampF(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // =============================================================== Maße

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        ensureLayout();
        return new Dimension((int) Math.ceil(contentWidth) + 8, barHeight);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension((int) minTabWidth() + chevronWidth, barHeight);
    }

    @Override
    public void setBounds(int x, int y, int w, int h) {
        boolean changed = w != getWidth();
        super.setBounds(x, y, w, h);
        if (changed) {
            layoutDirty = true;
            scrollToIndex(selectedIndex);
            ensureRunning();
        }
    }

    // ================================================================ Listener

    public void addLiquidTabsListener(FLiquidTabsListener l) {
        if (l != null) listeners.addIfAbsent(l);
    }

    public void removeLiquidTabsListener(FLiquidTabsListener l) {
        listeners.remove(l);
    }

    private void fireTabSelected(int i, FLiquidTab t) {
        for (FLiquidTabsListener l : listeners) l.tabSelected(this, i, t);
    }

    private void fireTransitionFinished(int i) {
        for (FLiquidTabsListener l : listeners) l.transitionFinished(this, i);
    }

    private void fireOverflowRequested() {
        for (FLiquidTabsListener l : listeners) l.overflowRequested(this);
    }

    // ============================================================== Properties

    public FTabPlacement getPlacement() { return placement; }
    public void setPlacement(FTabPlacement p) {
        if (p != null) { this.placement = p; repaint(); }
    }

    public FTabOverflow getOverflow() { return overflow; }
    public void setOverflow(FTabOverflow o) {
        if (o != null) { this.overflow = o; layoutDirty = true; revalidate(); repaint(); }
    }

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { this.liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { this.liquidColorBottom = c; repaint(); }

    public Color getBarColor() { return barColor; }
    public void setBarColor(Color c) { this.barColor = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { this.glowColor = c; repaint(); }

    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { this.rippleColor = c; repaint(); }

    public Color getTextColor() { return textColor; }
    public void setTextColor(Color c) { this.textColor = c; repaint(); }

    public Color getSelectedTextColor() { return selectedTextColor; }
    public void setSelectedTextColor(Color c) { this.selectedTextColor = c; repaint(); }

    public Color getBadgeColor() { return badgeColor; }
    public void setBadgeColor(Color c) { this.badgeColor = c; repaint(); }

    public Color getBadgeTextColor() { return badgeTextColor; }
    public void setBadgeTextColor(Color c) { this.badgeTextColor = c; repaint(); }

    public Color getAccentColor() { return accentColor; }
    public void setAccentColor(Color c) { this.accentColor = c; repaint(); }

    public int getBarHeight() { return barHeight; }
    public void setBarHeight(int h) {
        this.barHeight = Math.max(20, h);
        layoutDirty = true; snapPending = true; revalidate(); repaint();
    }

    public int getTabPadX() { return tabPadX; }
    public void setTabPadX(int v) { this.tabPadX = Math.max(0, v); layoutDirty = true; revalidate(); repaint(); }

    public int getTabGap() { return tabGap; }
    public void setTabGap(int v) { this.tabGap = Math.max(0, v); layoutDirty = true; revalidate(); repaint(); }

    public int getTabMarginY() { return tabMarginY; }
    public void setTabMarginY(int v) { this.tabMarginY = Math.max(0, v); snapPending = true; repaint(); }

    public int getIndicatorInset() { return indicatorInset; }
    public void setIndicatorInset(int v) { this.indicatorInset = Math.max(0, v); repaint(); }

    public int getIconSize() { return iconSize; }
    public void setIconSize(int v) { this.iconSize = Math.max(6, v); layoutDirty = true; revalidate(); repaint(); }

    public int getIconGap() { return iconGap; }
    public void setIconGap(int v) { this.iconGap = Math.max(0, v); layoutDirty = true; revalidate(); repaint(); }

    public int getCloseSize() { return closeSize; }
    public void setCloseSize(int v) { this.closeSize = Math.max(6, v); layoutDirty = true; revalidate(); repaint(); }

    public int getChevronWidth() { return chevronWidth; }
    public void setChevronWidth(int v) { this.chevronWidth = Math.max(12, v); layoutDirty = true; repaint(); }

    public int getEdgeFadeWidth() { return edgeFadeWidth; }
    public void setEdgeFadeWidth(int v) { this.edgeFadeWidth = Math.max(0, v); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = v; repaint(); }

    public int getAccentHeight() { return accentHeight; }
    public void setAccentHeight(int v) { this.accentHeight = Math.max(0, v); repaint(); }

    public double getHeadStiffness() { return headStiffness; }
    public void setHeadStiffness(double v) { this.headStiffness = clamp(v, 0.005, 1.0); }

    public double getHeadDamping() { return headDamping; }
    public void setHeadDamping(double v) { this.headDamping = clamp(v, 0.01, 1.6); }

    public double getTailStiffness() { return tailStiffness; }
    public void setTailStiffness(double v) { this.tailStiffness = clamp(v, 0.002, 1.0); }

    public double getTailDamping() { return tailDamping; }
    public void setTailDamping(double v) { this.tailDamping = clamp(v, 0.01, 1.6); }

    public double getWidthEase() { return widthEase; }
    public void setWidthEase(double v) { this.widthEase = clamp(v, 0.01, 1.0); }

    public double getWobbleAmount() { return wobbleAmount; }
    public void setWobbleAmount(double v) { this.wobbleAmount = clamp(v, 0.0, 0.8); }

    public double getWobbleDecay() { return wobbleDecay; }
    public void setWobbleDecay(double v) { this.wobbleDecay = clamp(v, 0.50, 0.995); }

    public double getWobbleSpeed() { return wobbleSpeed; }
    public void setWobbleSpeed(double v) { this.wobbleSpeed = clamp(v, 0.05, 1.5); }

    public double getStretchFactor() { return stretchFactor; }
    public void setStretchFactor(double v) { this.stretchFactor = clamp(v, 0.0, 0.10); }

    /** Abrissabstand als Vielfaches der Tropfenradien (kleiner = reißt früher). */
    public double getBreakDistanceFactor() { return breakDistanceFactor; }
    public void setBreakDistanceFactor(double v) { this.breakDistanceFactor = clamp(v, 1.0, 8.0); }

    public double getCurvature() { return curvature; }
    public void setCurvature(double v) { this.curvature = clamp(v, 0.0, 1.0); repaint(); }

    public double getHandleSize() { return handleSize; }
    public void setHandleSize(double v) { this.handleSize = clamp(v, 0.5, 5.0); repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = clamp(v, 0.01, 1.0); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = clamp(v, 0.01, 1.0); }

    public double getRippleSpeed() { return rippleSpeed; }
    public void setRippleSpeed(double v) { this.rippleSpeed = clamp(v, 0.01, 1.0); }

    public double getRippleFade() { return rippleFade; }
    public void setRippleFade(double v) { this.rippleFade = clamp(v, 0.005, 0.5); }

    public double getScrollEase() { return scrollEase; }
    public void setScrollEase(double v) { this.scrollEase = clamp(v, 0.02, 1.0); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) {
        this.animated = b;
        if (b) {
            ensureRunning();
        } else if (getWidth() > 0 && tabCount() > 0) {
            ensureLayout();
            snapIndicator();          // ohne Timer sofort ans Ziel setzen
        } else {
            snapPending = true;
        }
        repaint();
    }

    public boolean isRippleEnabled() { return rippleEnabled; }
    public void setRippleEnabled(boolean b) { this.rippleEnabled = b; }

    public boolean isIndicatorGlow() { return indicatorGlow; }
    public void setIndicatorGlow(boolean b) { this.indicatorGlow = b; repaint(); }

    public boolean isSplashOnBreak() { return splashOnBreak; }
    public void setSplashOnBreak(boolean b) { this.splashOnBreak = b; }

    public boolean isShowIcons() { return showIcons; }
    public void setShowIcons(boolean b) { this.showIcons = b; layoutDirty = true; revalidate(); repaint(); }

    public boolean isShowLabels() { return showLabels; }
    public void setShowLabels(boolean b) { this.showLabels = b; layoutDirty = true; revalidate(); repaint(); }

    // ============================================================ innere Typen

    /** Laufzeit-Zustand eines Tabs (nicht Teil der öffentlichen API). */
    private static class TabState {
        double hover, press, closeHover, selectedness;
        double rippleX, rippleR, rippleA;
    }
}
