package com.dan.ffilechooser;

import com.dan.fstyle.FTheme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/**
 * Ein kleiner Knopf der Leiste: ein Strichsymbol auf Glas, mit Schein unter der Maus. Als Schalter
 * ({@link #setToggle(boolean)}) bleibt er gedrückt und leuchtet in der Primärfarbe.
 */
final class FFileToolButton extends JComponent {

    private static final long serialVersionUID = 1L;
    private final FFileGlyphs.Tool tool;
    private Runnable action = () -> { };
    private boolean hover;
    private boolean pressed;
    private boolean toggle;
    private boolean selected;

    FFileToolButton(FFileGlyphs.Tool tool, String tip) {
        this.tool = tool;
        setToolTipText(tip);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = isEnabled();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                boolean los = pressed && contains(e.getPoint());
                pressed = false;
                repaint();
                if (los) {
                    doClick();
                }
            }
        });
    }

    void onAction(Runnable r) {
        action = r == null ? () -> { } : r;
    }

    void setToggle(boolean t) {
        toggle = t;
    }

    boolean isSelected() {
        return selected;
    }

    void setSelected(boolean s) {
        selected = s;
        repaint();
    }

    /** Wie ein Klick: schaltet (als Schalter) um und ruft die Aktion. */
    void doClick() {
        if (!isEnabled()) {
            return;
        }
        if (toggle) {
            selected = !selected;
            repaint();
        }
        action.run();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(30, 28);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FTheme t = FTheme.getInstance();
        int w = getWidth();
        int h = getHeight();
        Color p = t.getPrimary();
        if (selected) {
            g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), 70));
            g2.fillRoundRect(1, 1, w - 2, h - 2, 10, 10);
            g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), 170));
            g2.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
        } else if (isEnabled() && (hover || pressed)) {
            g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), pressed ? 90 : 48));
            g2.fillRoundRect(1, 1, w - 2, h - 2, 10, 10);
        }
        Color strich = !isEnabled() ? new Color(t.getTextMuted().getRed(), t.getTextMuted().getGreen(), t.getTextMuted()
                .getBlue(), 90) : selected || hover ? t.getText() : t.getTextMuted();
        float s = 16f;
        FFileGlyphs.paintTool(g2, tool, (w - s) / 2f, (h - s) / 2f, s, strich);
        g2.dispose();
    }
}
