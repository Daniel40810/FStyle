package com.dan.fscrollbar;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * FScrollBarUI — Custom ScrollBar UI-Delegate im ReagenzglasBar-Stil.
 *
 * - Türkis-Thumb (#00B5AD) mit Hover-Glow und Drag-State
 * - Abgerundete Ecken, kein Track sichtbar
 * - Verschwindet fast vollständig wenn nicht aktiv (subtil)
 * - Hover/Drag werden über eigene Felder getrackt
 *   (isDragging / isThumbRollover sind protected in BasicScrollBarUI)
 */
public class FScrollBarUI extends BasicScrollBarUI {

    // ── Colors ────────────────────────────────────────────────────────────────
    private static final Color THUMB_NORMAL = new Color(0x00, 0xB5, 0xAD, 90);
    private static final Color THUMB_HOVER  = new Color(0x00, 0xB5, 0xAD, 180);
    private static final Color THUMB_DRAG   = new Color(0x00, 0xB5, 0xAD, 230);
    private static final Color TRACK_COLOR  = new Color(0x1A, 0x1C, 0x2A, 80);

    // ── State ─────────────────────────────────────────────────────────────────
    private boolean thumbHovered = false;
    private boolean thumbDragged = false;

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        // Listener auf c (die konkrete JScrollBar-Instanz) registrieren,
        // NICHT auf scrollbar — das Feld wird von BasicScrollBarUI erst
        // nach installUI gesetzt und ist in installListeners() noch null.
        c.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { thumbHovered = true;  c.repaint(); }
            @Override public void mouseExited (MouseEvent e) { thumbHovered = false; c.repaint(); }
            @Override public void mousePressed(MouseEvent e) { thumbDragged = true;  c.repaint(); }
            @Override public void mouseReleased(MouseEvent e){ thumbDragged = false; c.repaint(); }
        });
    }

    // ── Buttons unsichtbar (0-Größe) ──────────────────────────────────────────
    @Override
    protected JButton createDecreaseButton(int orientation) { return zeroButton(); }

    @Override
    protected JButton createIncreaseButton(int orientation) { return zeroButton(); }

    private JButton zeroButton() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        b.setOpaque(false);
        b.setFocusable(false);
        b.setBorderPainted(false);
        return b;
    }

    // ── Track: nur dezenter Hintergrund ──────────────────────────────────────
    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(TRACK_COLOR);
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            g2.fillRoundRect(trackBounds.x + trackBounds.width / 2 - 2,
                             trackBounds.y,
                             4, trackBounds.height, 4, 4);
        } else {
            g2.fillRoundRect(trackBounds.x,
                             trackBounds.y + trackBounds.height / 2 - 2,
                             trackBounds.width, 4, 4, 4);
        }
        g2.dispose();
    }

    // ── Thumb: abgerundeter Türkis-Balken ─────────────────────────────────────
    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
        if (thumbBounds.isEmpty()) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color thumbColor = thumbDragged ? THUMB_DRAG
                         : thumbHovered ? THUMB_HOVER
                         : THUMB_NORMAL;

        int margin = thumbDragged ? 1 : thumbHovered ? 2 : 3;
        int x, y, w, h;

        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            x = thumbBounds.x + margin;
            y = thumbBounds.y + 2;
            w = thumbBounds.width - margin * 2;
            h = thumbBounds.height - 4;
        } else {
            x = thumbBounds.x + 2;
            y = thumbBounds.y + margin;
            w = thumbBounds.width - 4;
            h = thumbBounds.height - margin * 2;
        }

        // Glow bei Hover/Drag
        if (thumbHovered || thumbDragged) {
            g2.setColor(new Color(0x00, 0xB5, 0xAD, thumbDragged ? 60 : 40));
            g2.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 8, 8);
        }

        // Thumb
        g2.setColor(thumbColor);
        g2.fillRoundRect(x, y, w, h, 6, 6);

        // Glanz-Streifen oben
        g2.setColor(new Color(255, 255, 255, 60));
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL) {
            g2.fillRoundRect(x, y, w, h / 3, 6, 6);
        } else {
            g2.fillRoundRect(x, y, w / 3, h, 6, 6);
        }

        g2.dispose();
    }

    // ── Preferred size: schmaler Balken ───────────────────────────────────────
    @Override
    public Dimension getPreferredSize(JComponent c) {
        if (scrollbar.getOrientation() == JScrollBar.VERTICAL)
            return new Dimension(10, Integer.MAX_VALUE);
        else
            return new Dimension(Integer.MAX_VALUE, 10);
    }
}
