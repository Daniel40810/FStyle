package com.dan.fcard;

import java.awt.*;
import javax.swing.*;

/**
 * FCardGrid — Scrollable-Panel mit korrektem WrapLayout.
 *
 * Warum FlowLayout im JScrollPane nicht umbricht:
 *   FlowLayout.preferredLayoutSize() gibt die Breite aller Komponenten
 *   nebeneinander zurück — der Viewport sieht das und macht sich so breit
 *   → kein Umbruch, keine vertikale Scrollbar.
 *
 * Fix:
 *   1. getScrollableTracksViewportWidth() = true
 *      → Panel-Breite = Viewport-Breite (immer). FlowLayout bricht um.
 *   2. getPreferredSize() berechnet die Höhe anhand der aktuellen Breite,
 *      damit die Scrollbar die richtige Länge kennt.
 */
public class FCardGrid extends JPanel implements Scrollable {

    private int hGap = 16;
    private int vGap = 16;

    public FCardGrid() {
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.LEADING, hGap, vGap));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 6));
    }

    // ── Karten verwalten ─────────────────────────────────────────────────────

    public void addCard(FCard card) {
        add(card);
        revalidate();
        repaint();
    }

    public void clearCards() {
        removeAll();
        revalidate();
        repaint();
    }

    // ── preferredSize: Höhe auf Basis der aktuellen Breite ───────────────────

    @Override
    public Dimension getPreferredSize() {
        int availW = getWidth();
        if (availW <= 0 && getParent() != null) availW = getParent().getWidth();
        if (availW <= 0) return super.getPreferredSize();

        int x    = hGap;
        int y    = vGap;
        int rowH = 0;

        for (Component c : getComponents()) {
            Dimension ps = c.getPreferredSize();
            if (x > hGap && x + ps.width + hGap > availW) {
                // Zeilenumbruch
                x    = hGap;
                y   += rowH + vGap;
                rowH = 0;
            }
            x   += ps.width + hGap;
            rowH = Math.max(rowH, ps.height);
        }
        return new Dimension(availW, y + rowH + vGap);
    }

    // ── Scrollable ────────────────────────────────────────────────────────────

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d)  { return 22; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 200; }

    /** DAS ist der Schlüssel: Panel nie breiter als Viewport → FlowLayout bricht um. */
    @Override public boolean getScrollableTracksViewportWidth()  { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    // ── Gap-Properties ───────────────────────────────────────────────────────

    public int  getHGap()   { return hGap; }
    public void setHGap(int g) { hGap = g; ((FlowLayout)getLayout()).setHgap(g); revalidate(); }

    public int  getVGap()   { return vGap; }
    public void setVGap(int g) { vGap = g; ((FlowLayout)getLayout()).setVgap(g); revalidate(); }
}
