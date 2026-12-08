package com.dan.fmenu;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/**
 * FMenu — Sidebar-Navigation im ReagenzglasBar-Stil.
 *
 * Merkmale:
 *  - Glasgradient-Hintergrund Weinrot→Türkis
 *  - Animierter Indikator-Pill der sanft zwischen Einträgen gleitet (Easing)
 *  - Ripple-Effekt auf dem angeklickten Eintrag
 *  - Hover-Glow pro MenuItem
 *  - Kein Logo-Icon nötig — der Titel ist gemalt
 *  - Vollständig ohne externe Bilddateien
 *
 * JavaBean-Properties: accentColor, backgroundColor, itemHeight,
 *                       titleText, animationSpeed, selectedIndex
 */
public class FMenu extends JPanel {

    // ── Colors ────────────────────────────────────────────────────────────────
    public Color gradientTop    = new Color(0x00, 0x00, 0x00);  // Türkis
    public Color gradientBottom = new Color(0x33, 0x33, 0x33);  // Weinrot
    public Color accentColor    = new Color(0x33, 0x00, 0x00);
    public Color glassRim       = new Color(0, 0, 0, 255);
    public Color indicatorColor = new Color(255, 255, 255, 235);

    // ── Geometry ──────────────────────────────────────────────────────────────
    public int  itemHeight      = 44;
    public int  headerHeight    = 64;
    public int  arc             = 18;
    public int  indicatorArc    = 30;

    // ── Animation ─────────────────────────────────────────────────────────────
    public float animationSpeed = 0.13f;   // Easing-Faktor

    // ── Text ──────────────────────────────────────────────────────────────────
    public String titleText     = "Application";

    // ── State ─────────────────────────────────────────────────────────────────
    private int selectedIndex   = -1;
    private int hoveredIndex    = -1;

    // ── Pill animation ────────────────────────────────────────────────────────
    private float pillY         = -itemHeight;    // current painted Y
    private float pillYTarget   = -itemHeight;    // where pill is headed

    // ── Ripple ───────────────────────────────────────────────────────────────
    private float   rippleRadius    = 0;
    private float   rippleAlpha     = 0;
    private int     rippleX         = 0, rippleY = 0;
    private boolean rippleActive    = false;

    // ── Hover glow ────────────────────────────────────────────────────────────
    private float[] hoverProgress;   // 0..1 per item

    // ── Drag support ─────────────────────────────────────────────────────────
    private int dragStartX, dragStartY;

    // ── Data ─────────────────────────────────────────────────────────────────
    private final List<FMenuEntry> items = new ArrayList<>();
    private final List<MenuSelectionListener> listeners = new ArrayList<>();

    // ── Timer ─────────────────────────────────────────────────────────────────
    private final Timer animTimer;

    // ── Constructor ───────────────────────────────────────────────────────────
    public FMenu() {
        setOpaque(false);
        setPreferredSize(new Dimension(220, 500));

        animTimer = new Timer(16, e -> tick());

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                dragStartX = e.getX();
                dragStartY = e.getY();
                int idx = indexAt(e.getY());
                if (idx >= 0 && items.get(idx).getType() == FMenuEntry.Type.MENU) {
                    setSelectedIndex(idx);
                    startRipple(e.getX(), e.getY());
                }
            }
            @Override public void mouseExited(MouseEvent e)  {
                hoveredIndex = -1;
                ensureRunning();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int idx = indexAt(e.getY());
                if (idx != hoveredIndex) {
                    hoveredIndex = idx;
                    ensureRunning();
                }
            }
            @Override public void mouseDragged(MouseEvent e) {
                // Fenster-Drag — wird von außen per initDrag(JWindow) verdrahtet
            }
        });
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void addItem(FMenuEntry entry) {
        items.add(entry);
        hoverProgress = new float[items.size()];
        repaint();
    }

    public void addItems(FMenuEntry... entries) {
        for (FMenuEntry e : entries) addItem(e);
    }

    public void addSelectionListener(MenuSelectionListener l) {
        listeners.add(l);
    }

    public int getSelectedIndex() { return selectedIndex; }

    public void setSelectedIndex(int idx) {
        if (idx == selectedIndex) return;
        selectedIndex = idx;
        pillYTarget = itemTop(idx);
        ensureRunning();
        for (MenuSelectionListener l : listeners) l.menuSelected(idx);
    }

    /** Verbindet FMenu mit einem Fenster, sodass Drag am Header das Fenster verschiebt. */
    public void initDrag(final Window window) {
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (e.getY() < headerHeight) {
                    dragStartX = e.getX();
                    dragStartY = e.getY();
                }
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (e.getY() < headerHeight || dragStartY < headerHeight) {
                    window.setLocation(
                        e.getXOnScreen() - dragStartX,
                        e.getYOnScreen() - dragStartY);
                }
            }
        });
    }

    // ── JavaBean getters/setters ───────────────────────────────────────────────

    public Color getGradientTop()      { return gradientTop; }
    public void  setGradientTop(Color c) { gradientTop = c; repaint(); }

    public Color getGradientBottom()   { return gradientBottom; }
    public void  setGradientBottom(Color c) { gradientBottom = c; repaint(); }

    public Color getAccentColor()      { return accentColor; }
    public void  setAccentColor(Color c) { accentColor = c; repaint(); }

    public Color getIndicatorColor()   { return indicatorColor; }
    public void  setIndicatorColor(Color c) { indicatorColor = c; repaint(); }

    public int   getItemHeight()       { return itemHeight; }
    public void  setItemHeight(int h)  { itemHeight = h; revalidate(); repaint(); }

    public int   getArc()              { return arc; }
    public void  setArc(int a)         { arc = a; repaint(); }

    public float getAnimationSpeed()   { return animationSpeed; }
    public void  setAnimationSpeed(float s) { animationSpeed = Math.max(0.01f, Math.min(0.5f, s)); }

    public String getTitleText()       { return titleText; }
    public void   setTitleText(String t) { titleText = t; repaint(); }

    // ── Animation tick ────────────────────────────────────────────────────────

    private void tick() {
        boolean busy = false;

        // Pill easing
        float diff = pillYTarget - pillY;
        if (Math.abs(diff) > 0.4f) {
            pillY += diff * animationSpeed;
            busy = true;
        } else if (selectedIndex >= 0) {
            pillY = pillYTarget;
        }

        // Ripple
        if (rippleActive) {
            rippleRadius += 6;
            rippleAlpha  -= 0.035f;
            if (rippleAlpha <= 0) { rippleActive = false; rippleAlpha = 0; }
            busy = true;
        }

        // Hover glow
        if (hoverProgress != null) {
            for (int i = 0; i < items.size(); i++) {
                float target = (i == hoveredIndex) ? 1f : 0f;
                float d = target - hoverProgress[i];
                if (Math.abs(d) > 0.01f) {
                    hoverProgress[i] += d * 0.12f;
                    busy = true;
                } else {
                    hoverProgress[i] = target;
                }
            }
        }

        repaint();
        if (!busy) animTimer.stop();
    }

    private void ensureRunning() {
        if (!animTimer.isRunning()) animTimer.start();
    }

    private void startRipple(int x, int y) {
        rippleX = x; rippleY = y;
        rippleRadius = 0; rippleAlpha = 0.35f;
        rippleActive = true;
        ensureRunning();
    }

    // ── Geometry helpers ──────────────────────────────────────────────────────

    private int itemTop(int index) {
        return headerHeight + 8 + index * itemHeight;
    }

    private int indexAt(int y) {
        if (hoverProgress == null) return -1;
        for (int i = 0; i < items.size(); i++) {
            int top = itemTop(i);
            if (y >= top && y < top + itemHeight) return i;
        }
        return -1;
    }

    // ── Painting ──────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        int w = getWidth(), h = getHeight();

        // ── 1. Äußerer Schatten ──────────────────────────────────────────────
        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 18 * i));
            g2.fillRoundRect(i, i, w - i, h - i, arc + 4, arc + 4);
        }

        // ── 2. Glasgradient-Hintergrund ──────────────────────────────────────
        GradientPaint grad = new GradientPaint(0, 0, gradientTop, 0, h, gradientBottom);
        g2.setPaint(grad);
        g2.fillRoundRect(0, 0, w - 2, h - 2, arc, arc);

        // ── 3. Glasrand ───────────────────────────────────────────────────────
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(0, 0, w - 3, h - 3, arc, arc);

        // ── 4. Linker Glanz-Streifen ──────────────────────────────────────────
        GradientPaint shine = new GradientPaint(
            3, 0, new Color(255, 255, 255, 55),
            18, 0, new Color(255, 255, 255, 0));
        g2.setPaint(shine);
        g2.fillRoundRect(3, 3, 16, h - 8, arc - 4, arc - 4);

        // ── 5. Header-Titel ───────────────────────────────────────────────────
        paintHeader(g2, w);

        // ── 6. Pill (Selektor-Indikator) ──────────────────────────────────────
        if (selectedIndex >= 0) {
            paintPill(g2, w);
        }

        // ── 7. Menu-Einträge ──────────────────────────────────────────────────
        paintItems(g2, w);

        // ── 8. Ripple ─────────────────────────────────────────────────────────
        if (rippleActive) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, rippleAlpha));
            g2.setColor(Color.WHITE);
            int r = (int) rippleRadius;
            g2.fillOval(rippleX - r, rippleY - r, r * 2, r * 2);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        }

        g2.dispose();
        // Kein super.paintComponent — wir malen alles selbst
    }

    private void paintHeader(Graphics2D g2, int w) {
        // Trendiger Pill im Header
        g2.setColor(new Color(255, 255, 255, 30));
        g2.fillRoundRect(12, 14, w - 26, 36, 18, 18);

        // Kleines Logo-Symbol (gemaltes "F" in Kreis)
        int cx = 32, cy = 32;
        g2.setColor(new Color(255, 255, 255, 200));
        g2.fillOval(cx - 10, cy - 10, 20, 20);
        g2.setColor(gradientBottom);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        String logo = "F";
        g2.drawString(logo, cx - fm.stringWidth(logo) / 2, cy + fm.getAscent() / 2 - 1);

        // Titeltext
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.drawString(titleText, 50, 37);
    }

    private void paintPill(Graphics2D g2, int w) {
        int pillX = 10;
        int pillW = w - 20;
        int pH    = itemHeight - 8;
        int pY    = (int) pillY + 4;

        // Schatten des Pills
        for (int i = 3; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 25 * i));
            g2.fillRoundRect(pillX - i, pY + i, pillW + i * 2, pH, indicatorArc, indicatorArc);
        }

        // Pill-Füllung
        g2.setColor(indicatorColor);
        g2.fillRoundRect(pillX, pY, pillW, pH, indicatorArc, indicatorArc);

        // Rechts-Dekoration: geschwungener Zahn wie im Original, aber dunkler
        // (nur angedeutet — die Area-Trick-Kurve)
        Path2D.Float tab = new Path2D.Float();
        int tx = w - 2;
        tab.moveTo(tx - 18, pY);
        tab.curveTo(tx, pY, tx, pY, tx, pY - 20);
        tab.lineTo(tx, pY + pH + 20);
        tab.curveTo(tx, pY + pH, tx, pY + pH, tx - 18, pY + pH);
        g2.setColor(indicatorColor);
        g2.fill(tab);
    }

    private void paintItems(Graphics2D g2, int w) {
        for (int i = 0; i < items.size(); i++) {
            FMenuEntry entry = items.get(i);
            int top = itemTop(i);

            if (entry.getType() == FMenuEntry.Type.SEPARATOR) {
                g2.setColor(new Color(255, 255, 255, 35));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(20, top + itemHeight / 2, w - 20, top + itemHeight / 2);
                continue;
            }

            boolean sel     = (i == selectedIndex);
            boolean hovered = (i == hoveredIndex) && !sel;
            float   hp      = (hoverProgress != null && i < hoverProgress.length) ? hoverProgress[i] : 0f;

            // Hover-Glow (nur wenn nicht selektiert)
            if (!sel && hp > 0.01f) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, hp * 0.15f));
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(12, top + 3, w - 24, itemHeight - 6, 14, 14);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
            }

            // Icon
            int iconX = 18, iconY = top + (itemHeight - 20) / 2;
            entry.paintIcon(g2, iconX, iconY, sel, accentColor);

            // Label
            Color labelColor = sel ? gradientBottom : Color.WHITE;
            float labelAlpha = sel ? 1f : (0.75f + hp * 0.25f);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, labelAlpha));
            g2.setColor(labelColor);
            g2.setFont(new Font("SansSerif", sel ? Font.BOLD : Font.PLAIN, 13));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(entry.getLabel(), 46, top + (itemHeight + fm.getAscent() - fm.getDescent()) / 2);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));

            // Kleiner Pfeil rechts wenn selektiert
            if (sel) {
                g2.setColor(gradientBottom);
                int ay = top + itemHeight / 2;
                int ax = w - 18;
                Path2D.Float arr = new Path2D.Float();
                arr.moveTo(ax - 5, ay - 4);
                arr.lineTo(ax,     ay);
                arr.lineTo(ax - 5, ay + 4);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(arr);
            }
        }
    }

    // ── Listener interface ────────────────────────────────────────────────────

    public interface MenuSelectionListener {
        void menuSelected(int index);
    }
}
