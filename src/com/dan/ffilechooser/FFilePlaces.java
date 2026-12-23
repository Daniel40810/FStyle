package com.dan.ffilechooser;

import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

/**
 * Die Orte links im Dateidialog: Benutzerordner, Desktop, Dokumente, Downloads, die Laufwerke und die zuletzt
 * benutzten Ordner. Ein Klick führt hin; der Ort, in dem der Dialog gerade steht, ist hervorgehoben.
 */
final class FFilePlaces extends JComponent implements Scrollable {

    private static final long serialVersionUID = 1L;
    private static final int ZEILE = 26;
    private static final int KOPF = 26;

    /**
     * Eine Zeile: ein Ort oder eine Überschrift.
     *
     * @param dir {@code null} bei einer Überschrift und bei der Übersicht der Laufwerke
     */
    record Item(String label, File dir, FFileGlyphs.Place kind, boolean header, String tip) {

        static Item header(String label) {
            return new Item(label, null, null, true, null);
        }

        static Item place(String label, File dir, FFileGlyphs.Place kind) {
            return new Item(label, dir, kind, false, dir == null ? "Alle Laufwerke" : dir.getPath());
        }

        boolean computer() {
            return !header && dir == null;
        }
    }

    private List<Item> items = new ArrayList<>();
    private Consumer<Item> beiWahl = i -> { };
    private File current;
    private boolean currentComputer;
    private int unterMaus = -1;

    FFilePlaces() {
        setOpaque(false);
        MouseAdapter maus = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = zeileBei(e.getY());
                int neu = i >= 0 && !items.get(i).header() ? i : -1;
                if (neu != unterMaus) {
                    unterMaus = neu;
                    setCursor(Cursor.getPredefinedCursor(neu >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                unterMaus = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                choose(zeileBei(e.getY()));
            }
        };
        addMouseListener(maus);
        addMouseMotionListener(maus);
        setToolTipText("");
    }

    void onChoose(Consumer<Item> c) {
        beiWahl = c == null ? i -> { } : c;
    }

    void setItems(List<Item> l) {
        items = new ArrayList<>(l);
        unterMaus = -1;
        revalidate();
        repaint();
    }

    List<Item> items() {
        return new ArrayList<>(items);
    }

    /** Wo der Dialog steht; {@code null} mit {@code computer} ist die Übersicht der Laufwerke. */
    void setCurrent(File dir, boolean computer) {
        current = dir;
        currentComputer = computer;
        repaint();
    }

    /** Wie ein Klick auf die Zeile mit dieser Nummer; Überschriften tun nichts. */
    void choose(int i) {
        if (i >= 0 && i < items.size() && !items.get(i).header()) {
            beiWahl.accept(items.get(i));
        }
    }

    private int zeileBei(int y) {
        int oben = 4;
        for (int i = 0; i < items.size(); i++) {
            int h = items.get(i).header() ? KOPF : ZEILE;
            if (y >= oben && y < oben + h) {
                return i;
            }
            oben += h;
        }
        return -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int i = zeileBei(e.getY());
        return i >= 0 ? items.get(i).tip() : null;
    }

    @Override
    public Dimension getPreferredSize() {
        int h = 8;
        for (Item i : items) {
            h += i.header() ? KOPF : ZEILE;
        }
        return new Dimension(160, h);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FTheme t = FTheme.getInstance();
        Font text = t.getFont(FFontRole.BODY);
        Font kopf = t.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD);
        Color p = t.getPrimary();
        int w = getWidth();
        int y = 4;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.header()) {
                g2.setFont(kopf);
                g2.setColor(t.getTextMuted());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(it.label().toUpperCase(Locale.ROOT), 10, y + KOPF - 8);
                int nach = 10 + fm.stringWidth(it.label().toUpperCase(Locale.ROOT)) + 8;
                g2.setColor(new Color(t.getTextMuted().getRed(), t.getTextMuted().getGreen(), t.getTextMuted().getBlue(),
                        50));
                g2.drawLine(nach, y + KOPF - 12, w - 8, y + KOPF - 12);
                y += KOPF;
                continue;
            }
            boolean hier = it.computer() ? currentComputer : current != null && current.equals(it.dir());
            if (hier) {
                g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), 64));
                g2.fillRoundRect(4, y + 1, w - 8, ZEILE - 2, 10, 10);
                g2.setColor(p);
                g2.fillRoundRect(4, y + 5, 3, ZEILE - 10, 3, 3);
            } else if (i == unterMaus) {
                g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), 34));
                g2.fillRoundRect(4, y + 1, w - 8, ZEILE - 2, 10, 10);
            }
            Color farbe = hier || i == unterMaus ? t.getText() : t.getTextMuted();
            FFileGlyphs.paintPlace(g2, it.kind(), 14, y + (ZEILE - 15) / 2f, 15, farbe);
            g2.setFont(text);
            g2.setColor(hier || i == unterMaus ? t.getText() : mischung(t.getText(), t.getTextMuted()));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(kuerzen(it.label(), fm, w - 38 - 8), 38, y + (ZEILE - fm.getHeight()) / 2 + fm.getAscent());
            y += ZEILE;
        }
        g2.dispose();
    }

    private static Color mischung(Color a, Color b) {
        return new Color((a.getRed() + b.getRed()) / 2, (a.getGreen() + b.getGreen()) / 2, (a.getBlue() + b.getBlue()) / 2);
    }

    static String kuerzen(String s, FontMetrics fm, int breite) {
        if (fm.stringWidth(s) <= breite) {
            return s;
        }
        String e = "…";
        int n = s.length();
        while (n > 1 && fm.stringWidth(s.substring(0, n) + e) > breite) {
            n--;
        }
        return s.substring(0, n) + e;
    }

    // ---------------------------------------------------------------- Scrollable: so breit wie die Sicht

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle sicht, int richtung, int vorzeichen) {
        return ZEILE;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle sicht, int richtung, int vorzeichen) {
        return richtung == SwingConstants.VERTICAL ? Math.max(ZEILE, sicht.height - ZEILE) : sicht.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
