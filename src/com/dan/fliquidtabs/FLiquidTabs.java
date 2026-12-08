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
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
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
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Vollwertiger Tab-Container im F-Stil: {@link FLiquidTabBar} plus
 * Inhaltsstapel mit weicher Überblendung.
 *
 * <p>Die Leiste liefert den Quecksilber-Indikator; dieser Container schaltet
 * zusätzlich die Inhalte um. Beim Wechsel wird der alte Inhalt als Momentaufnahme
 * eingefroren und gegen den neuen überblendet, während beide leicht
 * gegeneinander verschoben werden &mdash; die Richtung folgt der Bewegung des
 * Tropfens.</p>
 *
 * <p>Passen die Tabs nicht in die Leiste, erscheint rechts ein Chevron. Dessen
 * Liste wird als <b>Canvas-Overlay</b> auf diesen Container gemalt (kein
 * {@code JWindow}) und über eine transparente Fangschicht bedient &mdash; damit
 * gibt es kein Fokus-Flackern und kein Z-Order-Problem.</p>
 *
 * <pre>{@code
 * DefaultFLiquidTabsModel m = new DefaultFLiquidTabsModel();
 * m.add("Übersicht", FIconType.GEO,      overviewPanel);
 * m.add("Daten",     FIconType.DATABASE, dataPanel).setBadgeCount(12);
 *
 * FLiquidTabs tabs = new FLiquidTabs(m);
 * FLiquidTabsStyler.playful().apply(tabs);
 * }</pre>
 *
 * @author com.dan
 */
public class FLiquidTabs extends JComponent {

    private final FLiquidTabBar bar = new FLiquidTabBar();
    private final ContentStack stack = new ContentStack();

    // ---- Inhalts-Überblendung ----
    private boolean contentFadeEnabled = true;
    private double  contentFadeSpeed   = 0.150;
    private int     contentSlide       = 26;

    // ---- Chevron-Popup ----
    private boolean popupOpen;
    private double  popupAnim;
    private double  popupScroll, popupScrollTarget;
    private int     popupHover = -1;
    private Rectangle popupBounds = new Rectangle();
    private Catcher catcher;

    private Color popupBackground = new Color(0x16, 0x1F, 0x2A);
    private Color popupRim        = new Color(140, 200, 255, 150);
    private int   popupArc        = 14;
    private int   popupRowHeight  = 34;
    private int   popupMaxRows    = 9;
    private int   popupWidthMax   = 320;

    private Color contentBackground = new Color(0x12, 0x14, 0x1E);
    private boolean contentBackgroundPainted = true;

    private Timer timer;

    // ================================================================ Aufbau

    public FLiquidTabs() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.BUTTON));
        setLayout(null);                       // eigenes doLayout()
        add(stack);
        add(bar);

        bar.addLiquidTabsListener(new FLiquidTabsListener.Adapter() {
            @Override public void tabSelected(FLiquidTabBar b, int index, FLiquidTab tab) {
                showContent(index, true);
            }
            @Override public void overflowRequested(FLiquidTabBar b) {
                togglePopup();
            }
        });

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });

        setModel(DefaultFLiquidTabsModel.sample());
    }

    public FLiquidTabs(FLiquidTabsModel model) {
        this();
        setModel(model);
    }

    /** Die Leiste &mdash; hier Styler, Farben und Physik einstellen. */
    public FLiquidTabBar getBar() { return bar; }

    @Override
    public void removeNotify() {
        if (timer != null) timer.stop();
        super.removeNotify();
    }

    // ================================================================= Model

    public FLiquidTabsModel getModel() { return bar.getModel(); }

    public void setModel(FLiquidTabsModel m) {
        bar.setModel(m);
        rebuildContents();
        showContent(bar.getSelectedIndex(), false);
        revalidate();
        repaint();
    }

    private void rebuildContents() {
        stack.removeAll();
        FLiquidTabsModel m = getModel();
        if (m == null) return;
        for (int i = 0; i < m.getTabCount(); i++) {
            FLiquidTab t = m.getTab(i);
            if (t != null && t.getContent() != null) {
                t.getContent().setVisible(false);
                stack.add(t.getContent());
            }
        }
    }

    /**
     * Legt einen Tab an und liefert ihn zurück &mdash; funktioniert nur mit
     * einem {@link DefaultFLiquidTabsModel}.
     */
    public FLiquidTab addTab(String label, FIcon icon, Component content) {
        FLiquidTabsModel m = getModel();
        if (!(m instanceof DefaultFLiquidTabsModel)) {
            throw new IllegalStateException(
                    "addTab benötigt ein DefaultFLiquidTabsModel");
        }
        FLiquidTab t = ((DefaultFLiquidTabsModel) m).add(label, icon, content);
        rebuildContents();
        showContent(bar.getSelectedIndex(), false);
        revalidate();
        repaint();
        return t;
    }

    // ============================================================== Auswahl

    public int getSelectedIndex() { return bar.getSelectedIndex(); }

    public void setSelectedIndex(int index) { bar.setSelectedIndex(index); }

    public FLiquidTab getSelectedTab() { return bar.getSelectedTab(); }

    private void showContent(int index, boolean animate) {
        FLiquidTabsModel m = getModel();
        if (m == null) return;
        FLiquidTab t = m.getTab(index);
        Component c = t == null ? null : t.getContent();
        int dir = index >= stack.currentIndex ? 1 : -1;
        stack.show(c, index, animate && contentFadeEnabled, dir);
        if (animate) ensureRunning();
        revalidate();
        repaint();
    }

    // =============================================================== Popup

    /** Öffnet bzw. schließt die Überlauf-Liste. */
    public void togglePopup() {
        if (popupOpen) closePopup(); else openPopup();
    }

    public void openPopup() {
        if (popupOpen || getModel() == null || getModel().getTabCount() == 0) return;
        popupOpen = true;
        popupHover = -1;
        popupScroll = popupScrollTarget = 0;
        if (catcher == null) catcher = new Catcher();
        add(catcher, 0);                 // Index 0 = oberste Ebene in Swing
        catcher.setBounds(0, 0, getWidth(), getHeight());
        ensureRunning();
        repaint();
    }

    public void closePopup() {
        if (!popupOpen) return;
        popupOpen = false;
        popupHover = -1;
        ensureRunning();
        repaint();
    }

    public boolean isPopupOpen() { return popupOpen; }

    private void detachCatcher() {
        if (catcher != null && catcher.getParent() == this) {
            remove(catcher);
            revalidate();
            repaint();
        }
    }

    /** Berechnet die Popup-Geometrie neu (rechtsbündig unter dem Chevron). */
    private void computePopupBounds() {
        FLiquidTabsModel m = getModel();
        int n = m == null ? 0 : m.getTabCount();
        if (n == 0) { popupBounds.setBounds(0, 0, 0, 0); return; }

        FontMetrics fm = getFontMetrics(getFont());
        int w = 90;
        for (int i = 0; i < n; i++) {
            FLiquidTab t = m.getTab(i);
            if (t == null) continue;
            int tw = 22 + 10 + fm.stringWidth(t.getLabel()) + 22;
            if (t.getBadgeCount() > 0) tw += 26;
            w = Math.max(w, tw);
        }
        w = Math.min(w, popupWidthMax);

        int rows = Math.min(n, popupMaxRows);
        int h = rows * popupRowHeight + 12;

        Rectangle cb = bar.getChevronBounds();
        int barY = bar.getY();
        int x = Math.max(4, Math.min(getWidth() - w - 6, bar.getX() + cb.x + cb.width - w));
        int y = bar.getPlacement() == FTabPlacement.TOP
                ? barY + bar.getHeight() + 6
                : barY - h - 6;
        y = Math.max(4, Math.min(getHeight() - h - 4, y));
        popupBounds.setBounds(x, y, w, h);
    }

    private int popupRowAt(int mx, int my) {
        if (!popupOpen || !popupBounds.contains(mx, my)) return -1;
        double ry = my - popupBounds.y - 6 + popupScroll;
        int idx = (int) Math.floor(ry / popupRowHeight);
        FLiquidTabsModel m = getModel();
        int n = m == null ? 0 : m.getTabCount();
        return idx >= 0 && idx < n ? idx : -1;
    }

    private double popupMaxScroll() {
        FLiquidTabsModel m = getModel();
        int n = m == null ? 0 : m.getTabCount();
        return Math.max(0, n * popupRowHeight - (popupBounds.height - 12));
    }

    // ============================================================== Animation

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && isDisplayable()) timer.start();
    }

    private boolean needsAnimation() {
        if (stack.fade > 0.004) return true;
        if (Math.abs(popupAnim - (popupOpen ? 1 : 0)) > 0.004) return true;
        if (popupOpen && Math.abs(popupScrollTarget - popupScroll) > 0.5) return true;
        return false;
    }

    private void tick() {
        if (stack.fade > 0.0) {
            stack.fade -= contentFadeSpeed;
            if (stack.fade < 0.004) stack.fade = 0.0;
            if (stack.fade == 0.0) stack.dropSnapshot();
        }

        double target = popupOpen ? 1.0 : 0.0;
        popupAnim += (target - popupAnim) * (popupOpen ? 0.28 : 0.34);
        if (Math.abs(target - popupAnim) < 0.004) {
            popupAnim = target;
            if (!popupOpen) detachCatcher();
        }

        popupScroll += (popupScrollTarget - popupScroll) * 0.25;
        if (Math.abs(popupScrollTarget - popupScroll) < 0.5) popupScroll = popupScrollTarget;

        repaint();
        if (!needsAnimation()) timer.stop();
    }

    // ================================================================ Layout

    @Override
    public void doLayout() {
        int w = getWidth(), h = getHeight();
        int bh = Math.min(h, bar.getBarHeight());
        if (bar.getPlacement() == FTabPlacement.TOP) {
            bar.setBounds(0, 0, w, bh);
            stack.setBounds(0, bh, w, Math.max(0, h - bh));
        } else {
            stack.setBounds(0, 0, w, Math.max(0, h - bh));
            bar.setBounds(0, h - bh, w, bh);
        }
        if (catcher != null && catcher.getParent() == this) {
            catcher.setBounds(0, 0, w, h);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        Dimension b = bar.getPreferredSize();
        Dimension s = stack.getPreferredSize();
        return new Dimension(Math.max(b.width, s.width), b.height + Math.max(160, s.height));
    }

    // =============================================================== Painting

    @Override
    public void paint(Graphics g) {
        super.paint(g);                      // Leiste + Inhalt
        if (popupAnim > 0.01) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                paintPopup(g2);
            } finally {
                g2.dispose();
            }
        }
    }

    private void paintPopup(Graphics2D g2) {
        computePopupBounds();
        if (popupBounds.width <= 0) return;

        FLiquidTabsModel m = getModel();
        int n = m == null ? 0 : m.getTabCount();
        if (n == 0) return;

        // Öffnen mit leichtem Überschwingen, verankert an der oberen rechten Ecke
        double t = popupAnim;
        double s = 0.88 + 0.12 * easeOutBack(t);
        double ax = popupBounds.x + popupBounds.width;
        double ay = bar.getPlacement() == FTabPlacement.TOP
                ? popupBounds.y : popupBounds.y + popupBounds.height;

        Graphics2D gp = (Graphics2D) g2.create();
        try {
            gp.translate(ax, ay);
            gp.scale(s, s);
            gp.translate(-ax, -ay);
            gp.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, (float) clamp(t, 0, 1)));

            Shape body = new RoundRectangle2D.Double(
                    popupBounds.x, popupBounds.y, popupBounds.width, popupBounds.height,
                    popupArc, popupArc);

            // Schatten
            gp.setColor(new Color(0, 0, 0, 110));
            gp.fill(new RoundRectangle2D.Double(popupBounds.x, popupBounds.y + 4,
                    popupBounds.width, popupBounds.height, popupArc, popupArc));

            // Glaskörper
            gp.setColor(popupBackground);
            gp.fill(body);
            gp.setPaint(new GradientPaint(
                    popupBounds.x, popupBounds.y,
                    FColors.withAlpha(bar.getGlassHighlight(), 0.20f),
                    popupBounds.x, popupBounds.y + popupBounds.height * 0.8f,
                    FColors.withAlpha(bar.getGlassHighlight(), 0f)));
            gp.fill(body);

            // Zeilen
            Shape oc = gp.getClip();
            gp.clip(new RoundRectangle2D.Double(popupBounds.x, popupBounds.y + 5,
                    popupBounds.width, popupBounds.height - 10, popupArc, popupArc));
            FontMetrics fm = gp.getFontMetrics(getFont());
            for (int i = 0; i < n; i++) {
                double ry = popupBounds.y + 6 + i * popupRowHeight - popupScroll;
                if (ry + popupRowHeight < popupBounds.y || ry > popupBounds.y + popupBounds.height) {
                    continue;
                }
                paintPopupRow(gp, m.getTab(i), i, ry, fm, t);
            }
            gp.setClip(oc);

            // Rim
            Stroke os = gp.getStroke();
            gp.setStroke(new BasicStroke(bar.getRimStrokeWidth()));
            gp.setColor(popupRim);
            gp.draw(body);
            gp.setStroke(os);
        } finally {
            gp.dispose();
        }
    }

    private void paintPopupRow(Graphics2D g2, FLiquidTab tab, int index,
                               double ry, FontMetrics fm, double t) {
        if (tab == null) return;
        double x = popupBounds.x + 6;
        double w = popupBounds.width - 12;
        double cy = ry + popupRowHeight / 2.0;
        boolean selected = index == bar.getSelectedIndex();

        if (selected || index == popupHover) {
            double r = popupRowHeight * 0.38;
            Shape pill = new RoundRectangle2D.Double(x, ry + 2, w, popupRowHeight - 4,
                    r * 2, r * 2);
            if (selected) {
                g2.setPaint(new GradientPaint(0, (float) ry, bar.getLiquidColorTop(),
                        0, (float) (ry + popupRowHeight), bar.getLiquidColorBottom()));
                g2.fill(pill);
                g2.setColor(bar.getGlassBody());
                g2.fill(pill);
            } else {
                g2.setColor(FColors.withAlpha(bar.getGlassHighlight(), 0.14f));
                g2.fill(pill);
            }
        }

        double px = x + 11;
        if (tab.getIcon() != null) {
            paintGlyph(g2, tab.getIcon(), px + 8, cy, 16);
            px += 16 + 9;
        }
        g2.setFont(getFont());
        g2.setColor(selected ? bar.getSelectedTextColor()
                            : FColors.blend(bar.getTextColor(), bar.getSelectedTextColor(),
                                            index == popupHover ? 0.7f : 0f));
        String label = tab.getLabel();
        int maxW = (int) (w - (px - x) - (tab.getBadgeCount() > 0 ? 34 : 14));
        g2.drawString(ellipsize(label, fm, maxW), (float) px,
                (float) (cy + fm.getAscent() * 0.34));

        if (tab.getBadgeCount() > 0) {
            String s = tab.getBadgeCount() > 99 ? "99+" : Integer.toString(tab.getBadgeCount());
            double bw = fm.stringWidth(s) + 10;
            double bh = fm.getHeight() * 0.8;
            double bx = x + w - bw - 8;
            Shape pill = new RoundRectangle2D.Double(bx, cy - bh / 2, bw, bh, bh, bh);
            g2.setColor(bar.getBadgeColor());
            g2.fill(pill);
            g2.setColor(bar.getBadgeTextColor());
            g2.drawString(s, (float) (bx + 5), (float) (cy + fm.getAscent() * 0.33));
        }

        if (!tab.isEnabled()) {
            g2.setColor(FColors.withAlpha(popupBackground, 0.55f));
            g2.fill(new RoundRectangle2D.Double(x, ry + 2, w, popupRowHeight - 4, 10, 10));
        }
    }

    private void paintGlyph(Graphics2D g2, FIcon icon, double cx, double cy, int dim) {
        Graphics2D gi = (Graphics2D) g2.create();
        try {
            gi.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            gi.translate(cx - dim / 2.0, cy - dim / 2.0);
            icon.paintGlyph(gi, dim);
        } finally {
            gi.dispose();
        }
    }

    private static String ellipsize(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (maxW <= 8 || fm.stringWidth(s) <= maxW) return s;
        String dots = "…";
        int i = s.length();
        while (i > 1 && fm.stringWidth(s.substring(0, i) + dots) > maxW) i--;
        return s.substring(0, Math.max(1, i)) + dots;
    }

    private static double easeOutBack(double t) {
        double c1 = 1.70158, c3 = c1 + 1;
        double p = t - 1;
        return 1 + c3 * p * p * p + c1 * p * p;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ============================================================== Properties

    public FTabPlacement getPlacement() { return bar.getPlacement(); }
    public void setPlacement(FTabPlacement p) {
        bar.setPlacement(p);
        revalidate();
        repaint();
    }

    public FTabOverflow getOverflow() { return bar.getOverflow(); }
    public void setOverflow(FTabOverflow o) { bar.setOverflow(o); }

    public boolean isContentFadeEnabled() { return contentFadeEnabled; }
    public void setContentFadeEnabled(boolean b) { this.contentFadeEnabled = b; }

    public double getContentFadeSpeed() { return contentFadeSpeed; }
    public void setContentFadeSpeed(double v) { this.contentFadeSpeed = clamp(v, 0.02, 1.0); }

    public int getContentSlide() { return contentSlide; }
    public void setContentSlide(int v) { this.contentSlide = Math.max(0, v); }

    public Color getContentBackground() { return contentBackground; }
    public void setContentBackground(Color c) { this.contentBackground = c; repaint(); }

    public boolean isContentBackgroundPainted() { return contentBackgroundPainted; }
    public void setContentBackgroundPainted(boolean b) {
        this.contentBackgroundPainted = b;
        repaint();
    }

    public Color getPopupBackground() { return popupBackground; }
    public void setPopupBackground(Color c) { this.popupBackground = c; repaint(); }

    public Color getPopupRim() { return popupRim; }
    public void setPopupRim(Color c) { this.popupRim = c; repaint(); }

    public int getPopupArc() { return popupArc; }
    public void setPopupArc(int v) { this.popupArc = Math.max(0, v); repaint(); }

    public int getPopupRowHeight() { return popupRowHeight; }
    public void setPopupRowHeight(int v) { this.popupRowHeight = Math.max(16, v); repaint(); }

    public int getPopupMaxRows() { return popupMaxRows; }
    public void setPopupMaxRows(int v) { this.popupMaxRows = Math.max(1, v); repaint(); }

    public int getPopupWidthMax() { return popupWidthMax; }
    public void setPopupWidthMax(int v) { this.popupWidthMax = Math.max(80, v); repaint(); }

    // ------------------------------------------------ Delegation an die Leiste

    public void addLiquidTabsListener(FLiquidTabsListener l) { bar.addLiquidTabsListener(l); }
    public void removeLiquidTabsListener(FLiquidTabsListener l) { bar.removeLiquidTabsListener(l); }

    // ============================================================ innere Typen

    /**
     * Inhaltsstapel mit Momentaufnahme-Überblendung. Ein- und ausgehender
     * Inhalt werden getrennt in Bilder gerendert und dann komponiert &mdash;
     * nur so wirkt die Deckkraft zuverlässig auch auf Kinder, die selbst mit
     * eigenem {@code Composite} malen.
     */
    private class ContentStack extends JComponent {

        private Component current;
        private int currentIndex = 0;
        private BufferedImage snapshot;
        private BufferedImage buffer;
        private double fade;          // 1 → 0
        private int direction = 1;

        ContentStack() {
            setOpaque(false);
            setLayout(null);
        }

        void show(Component c, int index, boolean animate, int dir) {
            if (c == current && fade == 0.0) { currentIndex = index; return; }
            if (animate && getWidth() > 0 && getHeight() > 0 && current != null) {
                snapshot = renderToImage();
                direction = dir >= 0 ? 1 : -1;
                fade = 1.0;
            } else {
                dropSnapshot();
                fade = 0.0;
            }
            if (current != null) current.setVisible(false);
            current = c;
            currentIndex = index;
            if (current != null) {
                current.setVisible(true);
                current.setBounds(0, 0, getWidth(), getHeight());
            }
            revalidate();
            repaint();
        }

        void dropSnapshot() { snapshot = null; }

        private BufferedImage renderToImage() {
            int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            try {
                super.paint(g);
            } finally {
                g.dispose();
            }
            return img;
        }

        @Override
        public void doLayout() {
            if (current != null) current.setBounds(0, 0, getWidth(), getHeight());
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (!contentBackgroundPainted || contentBackground == null) return;
            g.setColor(contentBackground);
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        @Override
        public void paint(Graphics g) {
            int w = getWidth(), h = getHeight();
            if (fade <= 0.004 || snapshot == null || w <= 0 || h <= 0) {
                super.paint(g);
                return;
            }
            if (buffer == null || buffer.getWidth() != w || buffer.getHeight() != h) {
                buffer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            }
            Graphics2D gb = buffer.createGraphics();
            try {
                gb.setComposite(AlphaComposite.Clear);
                gb.fillRect(0, 0, w, h);
                gb.setComposite(AlphaComposite.SrcOver);
                super.paint(gb);
            } finally {
                gb.dispose();
            }

            Graphics2D g2 = (Graphics2D) g.create();
            try {
                double off = contentSlide;
                // eingehend: rutscht aus der Bewegungsrichtung heran
                g2.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, (float) clamp(1.0 - fade, 0, 1)));
                g2.drawImage(buffer, (int) Math.round(direction * fade * off), 0, null);
                // ausgehend: schiebt sich in die Gegenrichtung weg
                g2.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, (float) clamp(fade, 0, 1)));
                g2.drawImage(snapshot, (int) Math.round(-direction * (1.0 - fade) * off), 0, null);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public Dimension getPreferredSize() {
            if (current != null) return current.getPreferredSize();
            return new Dimension(320, 200);
        }
    }

    /**
     * Transparente Fangschicht über dem gesamten Container, solange das
     * Chevron-Popup offen ist. Sie malt nichts &mdash; das Popup selbst wird von
     * {@link FLiquidTabs#paint} gezeichnet.
     */
    private class Catcher extends JComponent {

        Catcher() {
            setOpaque(false);
            setCursor(Cursor.getDefaultCursor());

            MouseAdapter ma = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int i = popupRowAt(e.getX(), e.getY());
                    if (i != popupHover) {
                        popupHover = i;
                        setCursor(Cursor.getPredefinedCursor(
                                i >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                        FLiquidTabs.this.repaint();
                    }
                }

                @Override public void mouseReleased(MouseEvent e) {
                    int i = popupRowAt(e.getX(), e.getY());
                    if (i >= 0) {
                        setSelectedIndex(i);
                        bar.scrollToIndex(i);
                        closePopup();
                    } else if (!popupBounds.contains(e.getX(), e.getY())) {
                        closePopup();
                    }
                }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);

            addMouseWheelListener(new MouseWheelListener() {
                @Override public void mouseWheelMoved(MouseWheelEvent e) {
                    if (!popupBounds.contains(e.getX(), e.getY())) return;
                    popupScrollTarget = clamp(
                            popupScrollTarget + e.getWheelRotation() * popupRowHeight,
                            0, popupMaxScroll());
                    ensureRunning();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            // absichtlich leer — reine Ereignis-Fangschicht
        }

        /** Verhindert, dass Swing die Schicht als undurchsichtig behandelt. */
        @Override
        public boolean contains(int x, int y) {
            return popupOpen && x >= 0 && y >= 0 && x < getWidth() && y < getHeight();
        }
    }
}
