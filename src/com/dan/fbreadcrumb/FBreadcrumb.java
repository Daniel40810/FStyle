package com.dan.fbreadcrumb;

import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JPopupMenu;
import javax.swing.JMenuItem;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Horizontale Navigationsspur im F-Style ("Home &rsaquo; Projekte &rsaquo; Mein Projekt").
 * <p>
 * Rendert ausschließlich aus einem {@link FBreadcrumbModel}. Der letzte Eintrag gilt als
 * "aktuell" (fett, Primärfarbe, standardmäßig nicht klickbar); alle vorherigen Einträge
 * sind gedämpft und klicken sich per Hover-Glow + wachsender Akzentlinie hervor.
 * <p>
 * Passen zu viele Einträge nicht in die verfügbare Breite (siehe {@link #setMaxVisibleItems}),
 * werden mittlere Einträge zu einem klickbaren "…" zusammengefasst, das die verborgenen
 * Einträge in einem {@link JPopupMenu} anbietet.
 */
public class FBreadcrumb extends JComponent {

    /** Wird bei Klick auf einen klickbaren Eintrag (auch aus dem Overflow-Menü) gefeuert. */
    @FunctionalInterface
    public interface BreadcrumbListener extends java.util.EventListener {
        void breadcrumbClicked(FBreadcrumbItem item, int modelIndex);
    }

    private static final int SEP_W = 18;
    private static final int PAD_X = 8;
    private static final int PAD_Y = 5;
    private static final int GAP = 2;

    private FBreadcrumbModel model;
    private final PropertyChangeListener modelListener = evt -> onModelChanged();

    private FFontRole fontRole = FFontRole.LABEL;
    private boolean hoverGlowEnabled = true;
    private boolean animated = true;
    private boolean autoNavigateOnClick = true;
    private int maxVisibleItems = 0; // 0 = unbegrenzt

    private final EventListenerList listeners = new EventListenerList();

    // Layout-Cache, pro paintComponent() neu berechnet
    private final List<Segment> segments = new ArrayList<>();
    private final Map<Integer, Float> hoverProgress = new HashMap<>();
    private int hoverPos = -1;

    private Timer timer;
    private FTheme.ThemeListener themeListener;

    public FBreadcrumb() {
        setModel(new DefaultFBreadcrumbModel());
        setOpaque(false);
        setFocusable(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(hitTest(e.getX(), e.getY()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                updateHover(-1);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int pos = hitTest(e.getX(), e.getY());
                if (pos < 0 || pos >= segments.size()) {
                    return;
                }
                handleClick(segments.get(pos), e);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        installTimer();
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public FBreadcrumbModel getModel() {
        return model;
    }

    public void setModel(FBreadcrumbModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        onModelChanged();
    }

    private void onModelChanged() {
        hoverProgress.clear();
        hoverPos = -1;
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FFontRole getFontRole() {
        return fontRole;
    }

    public void setFontRole(FFontRole fontRole) {
        this.fontRole = fontRole == null ? FFontRole.LABEL : fontRole;
        revalidate();
        repaint();
    }

    public boolean isHoverGlowEnabled() {
        return hoverGlowEnabled;
    }

    public void setHoverGlowEnabled(boolean hoverGlowEnabled) {
        this.hoverGlowEnabled = hoverGlowEnabled;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    /**
     * Wenn {@code true} (Standard) navigiert ein Klick auf einen älteren Eintrag automatisch
     * per {@code popTo(index)}, sofern das gebundene Model eine {@link DefaultFBreadcrumbModel}
     * ist. {@link BreadcrumbListener} wird in jedem Fall zusätzlich benachrichtigt.
     */
    public boolean isAutoNavigateOnClick() {
        return autoNavigateOnClick;
    }

    public void setAutoNavigateOnClick(boolean autoNavigateOnClick) {
        this.autoNavigateOnClick = autoNavigateOnClick;
    }

    /** 0 = alle Einträge zeigen. Sonst: erster Eintrag + "…" + die letzten (n-1) Einträge. */
    public int getMaxVisibleItems() {
        return maxVisibleItems;
    }

    public void setMaxVisibleItems(int maxVisibleItems) {
        this.maxVisibleItems = Math.max(0, maxVisibleItems);
        revalidate();
        repaint();
    }

    public void addBreadcrumbListener(BreadcrumbListener l) {
        listeners.add(BreadcrumbListener.class, l);
    }

    public void removeBreadcrumbListener(BreadcrumbListener l) {
        listeners.remove(BreadcrumbListener.class, l);
    }

    private void fireBreadcrumbClicked(FBreadcrumbItem item, int modelIndex) {
        for (BreadcrumbListener l : listeners.getListeners(BreadcrumbListener.class)) {
            l.breadcrumbClicked(item, modelIndex);
        }
    }

    // ------------------------------------------------------------------
    // Theme-Bindung
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        themeListener = theme -> {
            revalidate();
            repaint();
        };
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
            themeListener = null;
        }
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Interaktion
    // ------------------------------------------------------------------

    private int hitTest(int x, int y) {
        for (int i = 0; i < segments.size(); i++) {
            if (segments.get(i).bounds.contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private void updateHover(int pos) {
        boolean clickableHover = pos >= 0 && pos < segments.size() && segments.get(pos).clickable;
        int newHoverPos = clickableHover ? pos : -1;
        if (newHoverPos != hoverPos) {
            hoverPos = newHoverPos;
            setCursor(Cursor.getPredefinedCursor(
                    hoverPos >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            ensureRunning();
            repaint();
        }
    }

    private void handleClick(Segment seg, MouseEvent e) {
        if (!seg.clickable) {
            return;
        }
        if (seg.ellipsis) {
            showOverflowMenu(seg, e);
            return;
        }
        if (autoNavigateOnClick && model instanceof DefaultFBreadcrumbModel) {
            ((DefaultFBreadcrumbModel) model).popTo(seg.modelIndex);
        }
        fireBreadcrumbClicked(seg.item, seg.modelIndex);
    }

    private void showOverflowMenu(Segment ellipsisSeg, MouseEvent e) {
        JPopupMenu menu = new JPopupMenu();
        for (FBreadcrumbItem hidden : ellipsisSeg.hiddenItems) {
            int idx = model.getItems().indexOf(hidden);
            JMenuItem mi = new JMenuItem(hidden.getLabel());
            mi.setEnabled(hidden.isClickable());
            mi.addActionListener(a -> {
                if (autoNavigateOnClick && model instanceof DefaultFBreadcrumbModel && idx >= 0) {
                    ((DefaultFBreadcrumbModel) model).popTo(idx);
                }
                fireBreadcrumbClicked(hidden, idx);
            });
            menu.add(mi);
        }
        menu.show(this, ellipsisSeg.bounds.x, ellipsisSeg.bounds.y + ellipsisSeg.bounds.height);
    }

    // ------------------------------------------------------------------
    // Animation (ein 16ms-Timer, per FTheme.AnimationConfig konfiguriert)
    // ------------------------------------------------------------------

    private void installTimer() {
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        timer = new Timer(cfg.timerIntervalMs, e -> tick());
        timer.setRepeats(true);
    }

    private void tick() {
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        boolean anyRunning = false;
        for (Map.Entry<Integer, Float> entry : hoverProgress.entrySet()) {
            int pos = entry.getKey();
            float progress = entry.getValue();
            float target = (animated && hoverGlowEnabled && pos == hoverPos) ? 1f : 0f;
            double speed = target > progress ? cfg.hoverEaseIn : cfg.hoverEaseOut;
            float next = (float) (progress + (target - progress) * speed);
            if (Math.abs(target - next) < cfg.settleThreshold) {
                next = target;
            } else {
                anyRunning = true;
            }
            entry.setValue(next);
        }
        repaint();
        if (!anyRunning) {
            timer.stop();
        }
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    private float hoverProgressFor(int pos) {
        if (!animated) {
            return pos == hoverPos ? 1f : 0f;
        }
        return hoverProgress.computeIfAbsent(pos, k -> 0f);
    }

    // ------------------------------------------------------------------
    // Layout & Painting
    // ------------------------------------------------------------------

    private static final class Segment {
        String text;
        Rectangle bounds = new Rectangle();
        int modelIndex;
        boolean clickable;
        boolean current;
        boolean ellipsis;
        FBreadcrumbItem item;
        List<FBreadcrumbItem> hiddenItems;
    }

    /** Baut die sichtbare (ggf. verkürzte) Segmentliste inkl. Ellipsis-Zusammenfassung. */
    private List<Segment> buildSegments(FontMetrics fm) {
        List<FBreadcrumbItem> items = model == null ? java.util.Collections.emptyList() : model.getItems();
        List<Segment> result = new ArrayList<>();
        if (items.isEmpty()) {
            return result;
        }

        int n = items.size();
        boolean collapse = maxVisibleItems > 0 && n > maxVisibleItems;

        int x = PAD_X;
        int height = fm.getAscent() + fm.getDescent() + 2 * PAD_Y;

        if (!collapse) {
            for (int i = 0; i < n; i++) {
                x = appendItemSegment(result, items.get(i), i, i == n - 1, fm, x, height);
                if (i < n - 1) {
                    x = appendSeparator(x, height);
                }
            }
        } else {
            // Erster Eintrag
            x = appendItemSegment(result, items.get(0), 0, false, fm, x, height);
            x = appendSeparator(x, height);

            // Ellipsis für die verborgene Mitte
            int tailCount = Math.max(1, maxVisibleItems - 1);
            int tailStart = Math.max(1, n - tailCount);
            List<FBreadcrumbItem> hidden = new ArrayList<>(items.subList(1, tailStart));
            if (!hidden.isEmpty()) {
                Segment ell = new Segment();
                ell.text = "\u2026";
                ell.clickable = true;
                ell.ellipsis = true;
                ell.modelIndex = -1;
                ell.hiddenItems = hidden;
                int w = fm.stringWidth(ell.text) + 2 * PAD_X;
                ell.bounds.setBounds(x, 0, w, height);
                result.add(ell);
                x += w;
                x = appendSeparator(x, height);
            }

            // Letzte (tailCount) Einträge
            for (int i = tailStart; i < n; i++) {
                x = appendItemSegment(result, items.get(i), i, i == n - 1, fm, x, height);
                if (i < n - 1) {
                    x = appendSeparator(x, height);
                }
            }
        }
        return result;
    }

    private int appendItemSegment(List<Segment> out, FBreadcrumbItem item, int modelIndex,
                                   boolean isLast, FontMetrics fm, int x, int height) {
        Segment seg = new Segment();
        seg.text = item.getLabel();
        seg.item = item;
        seg.modelIndex = modelIndex;
        seg.current = isLast;
        seg.clickable = item.isClickable() && !isLast;
        int w = fm.stringWidth(seg.text) + 2 * PAD_X;
        seg.bounds.setBounds(x, 0, w, height);
        out.add(seg);
        return x + w;
    }

    private int appendSeparator(int x, int height) {
        return x + SEP_W;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            FTheme theme = FTheme.getInstance();
            Font baseFont = theme.getFont(fontRole);
            g2.setFont(baseFont);
            FontMetrics fm = g2.getFontMetrics();

            segments.clear();
            segments.addAll(buildSegments(fm));

            int baseline = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;

            for (int i = 0; i < segments.size(); i++) {
                Segment seg = segments.get(i);
                paintSegment(g2, theme, seg, i, baseline);
            }

            // Separatoren zwischen den Segmenten (Lücke = SEP_W, Chevron mittig)
            for (int i = 0; i < segments.size() - 1; i++) {
                Segment left = segments.get(i);
                int sepX = left.bounds.x + left.bounds.width;
                paintSeparator(g2, theme, sepX, getHeight());
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintSegment(Graphics2D g2, FTheme theme, Segment seg, int pos, int baseline) {
        float hover = hoverProgressFor(pos);

        Color base;
        if (seg.current) {
            base = theme.getPrimary();
        } else if (seg.clickable) {
            base = FColors.blend(theme.getTextMuted(), theme.getText(), hover);
        } else {
            base = FColors.withAlpha(theme.getTextMuted(), 130);
        }

        // Hover-Pille im Hintergrund
        if (hover > 0.01f && seg.clickable) {
            g2.setColor(FColors.withAlpha(theme.getGlow(), (int) (hover * 46)));
            g2.fillRoundRect(seg.bounds.x, seg.bounds.y + 2, seg.bounds.width,
                    seg.bounds.height - 4, 8, 8);
        }

        Font font = g2.getFont();
        if (seg.current) {
            g2.setFont(font.deriveFont(font.getStyle() | Font.BOLD));
        }
        g2.setColor(base);
        int tx = seg.bounds.x + PAD_X;
        g2.drawString(seg.text, tx, baseline);
        if (seg.current) {
            g2.setFont(font);
        }

        // Wachsende Akzentlinie unter klickbaren Hover-Einträgen
        if (hover > 0.01f && seg.clickable) {
            int fullW = seg.bounds.width - 2 * PAD_X;
            int w = Math.round(fullW * hover);
            int lineY = seg.bounds.y + seg.bounds.height - 4;
            g2.setColor(FColors.withAlpha(theme.getPrimary(), (int) (hover * 220)));
            g2.fillRoundRect(tx, lineY, w, 2, 2, 2);
        }
    }

    private void paintSeparator(Graphics2D g2, FTheme theme, int sepX, int height) {
        int cx = sepX + SEP_W / 2;
        int cy = height / 2;
        int half = 4;
        g2.setColor(FColors.withAlpha(theme.getTextMuted(), 150));
        g2.setStroke(new java.awt.BasicStroke(1.4f, java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND));
        g2.drawLine(cx - half / 2, cy - half, cx + half / 2, cy);
        g2.drawLine(cx - half / 2, cy + half, cx + half / 2, cy);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        FTheme theme = FTheme.getInstance();
        Font font = theme.getFont(fontRole);
        FontMetrics fm = getFontMetrics(font);
        if (fm == null) {
            return new Dimension(240, 28);
        }
        // Ungekürzte Breite: gibt Layout-Managern einen realistischen Bedarf,
        // auch wenn zur Laufzeit ggf. auf maxVisibleItems verkürzt gerendert wird.
        List<FBreadcrumbItem> items = model == null ? java.util.Collections.emptyList() : model.getItems();
        int width = PAD_X;
        for (int i = 0; i < items.size(); i++) {
            width += fm.stringWidth(items.get(i).getLabel()) + 2 * PAD_X;
            if (i < items.size() - 1) {
                width += SEP_W;
            }
        }
        int height = fm.getAscent() + fm.getDescent() + 2 * PAD_Y;
        return new Dimension(Math.max(width, PAD_X * 2), height);
    }
}
