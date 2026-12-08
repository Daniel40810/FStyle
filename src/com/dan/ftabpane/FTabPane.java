package com.dan.ftabpane;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

/**
 * FTabPane — eine animierte {@link JTabbedPane} im "ReagenzglasBar"-Stil
 * (Labor-Dark-Look). Orientiert sich an {@code com.dan.flabel.FLabel}.
 *
 * <p>Effekte (alle über <b>einen</b> 16&nbsp;ms-Timer):</p>
 * <ul>
 *   <li><b>Hover</b>: weiches Einblenden einer Glas-Fläche je Tab
 *       (Türkis&rarr;Weinrot-Gradient, Glasrand, Glanzstreifen).</li>
 *   <li><b>Aktiv-Unterstrich</b>: ein flüssig gleitender Akzent-Balken wandert
 *       zwischen den Tabs zum aktiven Tab.</li>
 *   <li><b>Ripple</b>: beim Klick breitet sich eine Welle im Tab aus und verblasst.</li>
 *   <li><b>Content-Fade</b>: beim Tab-Wechsel legt sich kurz ein Glas-Schleier
 *       über den Inhaltsbereich und blendet aus.</li>
 *   <li><b>Schließbare Tabs</b>: optionales Schließen-Kreuz je Tab.</li>
 *   <li><b>Kontextmenü</b>: Rechtsklick auf einen Tab &rarr; Schließen / Andere
 *       schließen / Alle schließen.</li>
 *   <li><b>Scroll</b>: bei zu vielen Tabs scrollbare Tab-Leiste statt Umbruch.</li>
 * </ul>
 *
 * <p>Icons sitzen — Swing-typisch — links vom Text. Jeder {@link Icon} ist
 * erlaubt, inkl. gemalter {@code FIcon}s aus {@code com.dan.ficons}.</p>
 *
 * <p>Die Komponente ist selbsttragend (eigene Farbfelder, keine harte
 * Abhängigkeit zu {@code com.dan.fstyle}). Für Theme-Binding rufen die Setter
 * einfach aus einem {@code FTheme}-Listener heraus auf.</p>
 *
 * <p>Geometrie ist für {@link SwingConstants#TOP} optimiert (Unterstrich unten,
 * Fade unter der Tab-Leiste). Andere Placements funktionieren, ohne die
 * TOP-spezifischen Overlays.</p>
 *
 * @author com.dan
 */
public class FTabPane extends JTabbedPane {

    // ---- ReagenzglasBar-Farbidentität (öffentlich für Palette/JAR-Zugriff) ----
    public Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD); // Türkis (oben)
    public Color liquidColorBottom = new Color(0x8B, 0x00, 0x24); // Weinrot (unten)
    public Color glassRim          = new Color(140, 200, 255, 160);
    public Color glassBody         = new Color(180, 220, 255, 35);
    public Color glassHighlight    = new Color(255, 255, 255, 110);
    public Color shadowColor       = new Color(0, 0, 0, 70);
    public Color rippleColor       = new Color(200, 240, 255, 200);

    public Color tabTextColor      = new Color(0xCF, 0xE9, 0xF2);
    public Color hoverTextColor    = new Color(0xEA, 0xFB, 0xFF);
    public Color selectedTextColor = new Color(0xFF, 0xFF, 0xFF);
    public Color contentColor      = new Color(0x10, 0x14, 0x1C); // Inhalts-Hintergrund

    // ---- Verhalten ----
    public boolean hoverEnabled       = true;
    public boolean rippleEnabled      = true;
    public boolean contentFadeEnabled = true;
    public boolean closeable          = true;   // Default-Schließbarkeit neuer Tabs
    public boolean contextMenuEnabled = true;
    public boolean animated           = true;   // dezentes Shimmer im Unterstrich
    public boolean scrollableTabs     = true;   // Scroll-Leiste statt Umbruch

    // ---- Geometrie ----
    public int   arc             = 14;          // Eckenradius der Tabs
    public int   tabHeight       = 38;          // Mindest-Tabhöhe
    public int   padX            = 16;          // horizontaler Innenabstand im Tab
    public int   underlineHeight = 3;           // Höhe Aktiv-Unterstrich
    public int   closeButtonSize = 14;          // Größe des Schließen-Kreuzes
    public float rimStrokeWidth  = 1.4f;

    // ---- Animations-Tuning ----
    public double hoverEaseIn   = 0.20;
    public double hoverEaseOut  = 0.16;
    public double selectEase    = 0.22;         // Gleiten des Unterstrichs
    public double rippleSpeed   = 0.14;
    public double rippleFade    = 0.045;
    public double fadeSpeed     = 0.12;         // Content-Fade Abklingen
    public float  bgAlpha       = 70f;          // Max-Deckkraft Glasfläche je Tab

    // ---- Stil ----
    public FTabStyle tabStyle = FTabStyle.FILL;

    // ---- interner Animationszustand (paket-sichtbar für den UI-Delegate) ----
    double[] hoverProgress = new double[0];     // je Tab 0..1
    boolean[] closeableFlags = new boolean[0];  // je Tab schließbar?

    int     hoverTab      = -1;
    int     hoverCloseTab = -1;

    double  underlineX  = 0;                    // aktuelle animierte Position
    double  underlineW  = 0;
    boolean underlineInit = false;

    double  contentFade = 0.0;                  // 0 = kein Schleier, 1 = voll
    double  waveOffset  = 0.0;

    final List<Ripple> ripples = new ArrayList<Ripple>();

    private final Timer effectTimer;
    private FTabPaneModel tabModel;
    private final PropertyChangeListener modelListener;

    // ============================================================== Konstruktor

    public FTabPane() {
        super(JTabbedPane.TOP);
        setOpaque(false);
        setFocusable(false);
        setBorder(null);
        applyLayoutPolicy();

        effectTimer = new Timer(16, e -> tick());

        // Tab-Wechsel löst den Content-Fade aus.
        addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                if (contentFadeEnabled) {
                    contentFade = 1.0;
                }
                ensureRunning();
            }
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getPoint()); }
            @Override public void mouseExited(MouseEvent e) {
                hoverTab = -1; hoverCloseTab = -1;
                setCursor(Cursor.getDefaultCursor());
                ensureRunning();
            }
            @Override public void mousePressed(MouseEvent e) {
                int idx = indexAtLocation(e.getX(), e.getY());
                if (e.isPopupTrigger()) { maybeShowMenu(e, idx); return; }
                if (idx >= 0) {
                    if (isCloseableAt(idx) && closeButtonHit(idx, e.getPoint())) {
                        // Schließen-Kreuz getroffen → Tab entfernen.
                        removeTabAt(idx);
                        return;
                    }
                    if (rippleEnabled) {
                        spawnRipple(idx, e.getX(), e.getY());
                        ensureRunning();
                    }
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    maybeShowMenu(e, indexAtLocation(e.getX(), e.getY()));
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        modelListener = evt -> rebuildFromModel();

        updateUI(); // F-Delegate mit korrekt gesetzten Feldern installieren
    }

    // ============================================================== UI-Delegate

    @Override
    public void updateUI() {
        setUI(new FTabbedPaneUI());
        // bewusst KEIN super.updateUI() — würde den Default-Delegate setzen
    }

    private void applyLayoutPolicy() {
        setTabLayoutPolicy(scrollableTabs
                ? JTabbedPane.SCROLL_TAB_LAYOUT
                : JTabbedPane.WRAP_TAB_LAYOUT);
    }

    // ============================================================== Animations-Loop

    private void ensureRunning() {
        if (effectTimer != null && !effectTimer.isRunning()) effectTimer.start();
    }

    private void tick() {
        boolean busy = false;
        int n = getTabCount();
        ensureArrays(n);

        // Hover-Progress je Tab
        for (int i = 0; i < n; i++) {
            double target = (i == hoverTab) ? 1.0 : 0.0;
            double ease   = (i == hoverTab) ? hoverEaseIn : hoverEaseOut;
            double diff   = target - hoverProgress[i];
            if (Math.abs(diff) > 0.004) {
                hoverProgress[i] += diff * ease;
                busy = true;
            } else {
                hoverProgress[i] = target;
            }
        }

        // Aktiv-Unterstrich zum selektierten Tab gleiten lassen
        int sel = getSelectedIndex();
        if (sel >= 0 && getTabRunCount() >= 0) {
            Rectangle b = safeTabBounds(sel);
            if (b != null) {
                double tx = b.x + padX * 0.4;
                double tw = b.width - padX * 0.8;
                if (!underlineInit) {
                    underlineX = tx; underlineW = tw; underlineInit = true;
                } else {
                    double dx = tx - underlineX;
                    double dw = tw - underlineW;
                    if (Math.abs(dx) > 0.4 || Math.abs(dw) > 0.4) {
                        underlineX += dx * selectEase;
                        underlineW += dw * selectEase;
                        busy = true;
                    } else {
                        underlineX = tx; underlineW = tw;
                    }
                }
            }
        }

        // Content-Fade abklingen
        if (contentFade > 0.001) {
            contentFade -= fadeSpeed;
            if (contentFade < 0) contentFade = 0;
            busy = true;
        }

        // Shimmer nur wenn animiert & etwas sichtbar
        if (animated && (sel >= 0)) {
            waveOffset += 0.05;
            // nicht alleiniger Grund weiterzulaufen, daher kein busy=true außer es ist eh busy
        }

        // Ripples vorantreiben
        if (!ripples.isEmpty()) {
            for (Iterator<Ripple> it = ripples.iterator(); it.hasNext();) {
                Ripple r = it.next();
                r.radius += (r.maxRadius - r.radius) * rippleSpeed;
                r.alpha  -= (float) rippleFade;
                if (r.alpha <= 0f) it.remove();
            }
            busy = true;
        }

        repaint();
        if (!busy) effectTimer.stop();
    }

    private void spawnRipple(int tab, int x, int y) {
        Rectangle b = safeTabBounds(tab);
        if (b == null) return;
        Ripple r = new Ripple();
        r.tab = tab;
        r.x = x; r.y = y;
        double dx = Math.max(x - b.x, b.x + b.width - x);
        double dy = Math.max(y - b.y, b.y + b.height - y);
        r.radius = 6f;
        r.maxRadius = (float) Math.hypot(dx, dy) + 8f;
        r.alpha = 1.0f;
        ripples.add(r);
    }

    private void updateHover(Point p) {
        int idx = indexAtLocation(p.x, p.y);
        int newHover = idx;
        int newClose = (idx >= 0 && isCloseableAt(idx) && closeButtonHit(idx, p)) ? idx : -1;
        if (newHover != hoverTab || newClose != hoverCloseTab) {
            hoverTab = newHover;
            hoverCloseTab = newClose;
            setCursor(newClose >= 0
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            ensureRunning();
        }
    }

    // ============================================================== Close / Menü

    /** Bounds des Schließen-Kreuzes eines Tabs in Komponenten-Koordinaten (oder {@code null}). */
    Rectangle closeBounds(int tab) {
        Rectangle b = safeTabBounds(tab);
        if (b == null) return null;
        int s = closeButtonSize;
        int x = b.x + b.width - s - 8;
        int y = b.y + (b.height - s) / 2;
        return new Rectangle(x, y, s, s);
    }

    private boolean closeButtonHit(int tab, Point p) {
        Rectangle c = closeBounds(tab);
        return c != null && c.contains(p);
    }

    private Rectangle safeTabBounds(int tab) {
        try {
            if (tab < 0 || tab >= getTabCount()) return null;
            return getUI().getTabBounds(this, tab);
        } catch (Exception ex) {
            return null;
        }
    }

    private void maybeShowMenu(MouseEvent e, final int idx) {
        if (!contextMenuEnabled || idx < 0) return;
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(contentColor);

        JMenuItem close = new JMenuItem("Schließen");
        close.setEnabled(isCloseableAt(idx));
        close.addActionListener(a -> { if (idx < getTabCount()) removeTabAt(idx); });

        JMenuItem others = new JMenuItem("Andere schließen");
        others.addActionListener(a -> {
            for (int i = getTabCount() - 1; i >= 0; i--) {
                if (i != idx && isCloseableAt(i)) removeTabAt(i);
            }
        });

        JMenuItem all = new JMenuItem("Alle schließen");
        all.addActionListener(a -> {
            for (int i = getTabCount() - 1; i >= 0; i--) {
                if (isCloseableAt(i)) removeTabAt(i);
            }
        });

        menu.add(close);
        menu.add(others);
        menu.add(all);
        menu.show(this, e.getX(), e.getY());
    }

    // ============================================================== Tab-Array-Sync

    private void ensureArrays(int n) {
        if (hoverProgress == null || hoverProgress.length != n) {
            double[] nh = new double[n];
            if (hoverProgress != null) {
                System.arraycopy(hoverProgress, 0, nh, 0, Math.min(n, hoverProgress.length));
            }
            hoverProgress = nh;
        }
        if (closeableFlags == null || closeableFlags.length != n) {
            boolean[] nc = new boolean[n];
            Arrays.fill(nc, closeable);
            if (closeableFlags != null) {
                System.arraycopy(closeableFlags, 0, nc, 0, Math.min(n, closeableFlags.length));
            }
            closeableFlags = nc;
        }
    }

    @Override
    public void insertTab(String title, Icon icon, Component component, String tip, int index) {
        super.insertTab(title, icon, component, tip, index);
        // Arrays an neuen Stand anpassen; neuer Tab erbt Default-Schließbarkeit.
        ensureArrays(getTabCount());
        if (closeableFlags != null && index >= 0 && index < closeableFlags.length) {
            // Werte rechts vom Insert um eins verschieben
            for (int i = closeableFlags.length - 1; i > index; i--) {
                closeableFlags[i] = closeableFlags[i - 1];
            }
            closeableFlags[index] = closeable;
        }
        underlineInit = false;
        ensureRunning();
    }

    @Override
    public void removeTabAt(int index) {
        super.removeTabAt(index);
        // hover-/closeable-Arrays an neuen Stand anpassen.
        int n = getTabCount();
        double[] nh = new double[n];
        boolean[] nc = new boolean[n];
        int j = 0;
        for (int i = 0; i < (closeableFlags == null ? 0 : closeableFlags.length); i++) {
            if (i == index) continue;
            if (j < n) {
                if (hoverProgress != null && i < hoverProgress.length) nh[j] = hoverProgress[i];
                nc[j] = closeableFlags[i];
                j++;
            }
        }
        // Falls Buchhaltung nicht passte, defensiv mit Default füllen.
        for (; j < n; j++) nc[j] = closeable;
        hoverProgress = nh;
        closeableFlags = nc;
        hoverTab = -1; hoverCloseTab = -1;
        underlineInit = false;
        ensureRunning();
    }

    // ============================================================== Model-Binding

    public FTabPaneModel getTabModel() { return tabModel; }

    /** Bindet ein optionales {@link FTabPaneModel}; baut die Tabs daraus auf. */
    public void setTabModel(FTabPaneModel model) {
        if (this.tabModel != null) this.tabModel.removePropertyChangeListener(modelListener);
        this.tabModel = model;
        if (model != null) model.addPropertyChangeListener(modelListener);
        rebuildFromModel();
    }

    private void rebuildFromModel() {
        if (tabModel == null) return;
        removeAll();
        ensureArrays(0);
        for (int i = 0; i < tabModel.getTabCount(); i++) {
            Component comp = tabModel.getComponentAt(i);
            addTab(tabModel.getTitleAt(i), tabModel.getIconAt(i),
                    comp, tabModel.getTooltipAt(i));
            setCloseableAt(getTabCount() - 1, tabModel.isCloseableAt(i));
        }
        revalidate();
        repaint();
    }

    // ============================================================== Per-Tab Closeable

    public boolean isCloseableAt(int index) {
        ensureArrays(getTabCount());
        return index >= 0 && index < closeableFlags.length && closeableFlags[index];
    }

    public void setCloseableAt(int index, boolean value) {
        ensureArrays(getTabCount());
        if (index >= 0 && index < closeableFlags.length) {
            closeableFlags[index] = value;
            revalidate();
            repaint();
        }
    }

    // ============================================================== Ripple

    static final class Ripple {
        int tab;
        float x, y;
        float radius;
        float maxRadius;
        float alpha;
    }

    // ============================================================== JavaBean API

    public Color getLiquidColorTop() { return liquidColorTop; }
    public void setLiquidColorTop(Color c) { this.liquidColorTop = c; repaint(); }

    public Color getLiquidColorBottom() { return liquidColorBottom; }
    public void setLiquidColorBottom(Color c) { this.liquidColorBottom = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public Color getGlassHighlight() { return glassHighlight; }
    public void setGlassHighlight(Color c) { this.glassHighlight = c; repaint(); }

    public Color getShadowColor() { return shadowColor; }
    public void setShadowColor(Color c) { this.shadowColor = c; repaint(); }

    public Color getRippleColor() { return rippleColor; }
    public void setRippleColor(Color c) { this.rippleColor = c; repaint(); }

    public Color getTabTextColor() { return tabTextColor; }
    public void setTabTextColor(Color c) { this.tabTextColor = c; repaint(); }

    public Color getHoverTextColor() { return hoverTextColor; }
    public void setHoverTextColor(Color c) { this.hoverTextColor = c; repaint(); }

    public Color getSelectedTextColor() { return selectedTextColor; }
    public void setSelectedTextColor(Color c) { this.selectedTextColor = c; repaint(); }

    public Color getContentColor() { return contentColor; }
    public void setContentColor(Color c) { this.contentColor = c; repaint(); }

    public boolean isHoverEnabled() { return hoverEnabled; }
    public void setHoverEnabled(boolean b) { this.hoverEnabled = b; if (!b) hoverTab = -1; repaint(); }

    public boolean isRippleEnabled() { return rippleEnabled; }
    public void setRippleEnabled(boolean b) { this.rippleEnabled = b; }

    public boolean isContentFadeEnabled() { return contentFadeEnabled; }
    public void setContentFadeEnabled(boolean b) { this.contentFadeEnabled = b; }

    public boolean isCloseable() { return closeable; }
    public void setCloseable(boolean b) {
        this.closeable = b;
        ensureArrays(getTabCount());
        Arrays.fill(closeableFlags, b);
        revalidate();
        repaint();
    }

    public boolean isContextMenuEnabled() { return contextMenuEnabled; }
    public void setContextMenuEnabled(boolean b) { this.contextMenuEnabled = b; }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean b) { this.animated = b; if (b) ensureRunning(); }

    public boolean isScrollableTabs() { return scrollableTabs; }
    public void setScrollableTabs(boolean b) { this.scrollableTabs = b; applyLayoutPolicy(); revalidate(); repaint(); }

    public int getArc() { return arc; }
    public void setArc(int v) { this.arc = Math.max(0, v); repaint(); }

    public int getTabHeightF() { return tabHeight; }
    public void setTabHeightF(int v) { this.tabHeight = Math.max(16, v); revalidate(); repaint(); }

    public int getPadX() { return padX; }
    public void setPadX(int v) { this.padX = Math.max(0, v); revalidate(); repaint(); }

    public int getUnderlineHeight() { return underlineHeight; }
    public void setUnderlineHeight(int v) { this.underlineHeight = Math.max(0, v); repaint(); }

    public int getCloseButtonSize() { return closeButtonSize; }
    public void setCloseButtonSize(int v) { this.closeButtonSize = Math.max(8, v); revalidate(); repaint(); }

    public float getRimStrokeWidth() { return rimStrokeWidth; }
    public void setRimStrokeWidth(float v) { this.rimStrokeWidth = Math.max(0.5f, v); repaint(); }

    public double getHoverEaseIn() { return hoverEaseIn; }
    public void setHoverEaseIn(double v) { this.hoverEaseIn = clamp(v, 0.02, 1.0); }

    public double getHoverEaseOut() { return hoverEaseOut; }
    public void setHoverEaseOut(double v) { this.hoverEaseOut = clamp(v, 0.02, 1.0); }

    public double getSelectEase() { return selectEase; }
    public void setSelectEase(double v) { this.selectEase = clamp(v, 0.02, 1.0); }

    public double getRippleSpeed() { return rippleSpeed; }
    public void setRippleSpeed(double v) { this.rippleSpeed = clamp(v, 0.02, 0.5); }

    public double getRippleFade() { return rippleFade; }
    public void setRippleFade(double v) { this.rippleFade = clamp(v, 0.005, 0.2); }

    public double getFadeSpeed() { return fadeSpeed; }
    public void setFadeSpeed(double v) { this.fadeSpeed = clamp(v, 0.02, 0.5); }

    public float getBgAlpha() { return bgAlpha; }
    public void setBgAlpha(float v) { this.bgAlpha = (float) clamp(v, 0, 255); repaint(); }

    public FTabStyle getTabStyle() { return tabStyle; }
    public void setTabStyle(FTabStyle s) { if (s != null) { this.tabStyle = s; repaint(); } }

    // ============================================================== Helpers

    static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    static float clampF(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    static Color withAlpha(Color c, int a) {
        a = a < 0 ? 0 : (a > 255 ? 255 : a);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
}
