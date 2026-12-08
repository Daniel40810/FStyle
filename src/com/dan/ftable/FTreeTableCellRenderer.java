package com.dan.ftable;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JTable;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * Erweitert {@link FTableCellRenderer} um Baumstruktur-Darstellung in
 * Spalte 0: Einrueckung je Tiefe, gemalter Dreieck-Pfeil (0deg = zu,
 * 90deg = auf) mit weichem Rotations-Uebergang, sowie ein kleiner Punkt
 * fuer Blattknoten (statt Pfeil), damit Text-Baseline ausgerichtet bleibt.
 *
 * <p>Liest Tiefe/Leaf-/Expand-Zustand nicht aus dem Zellwert, sondern ueber
 * {@link FTreeTable#getNodeForRow(int)} — der Zellwert bleibt der normale
 * fachliche Anzeigewert (z.B. der Name).</p>
 */
public class FTreeTableCellRenderer extends FTableCellRenderer {

    /** px Einrueckung je Hierarchie-Ebene. */
    public static final int INDENT_PER_LEVEL = 18;
    /** Breite des reservierten Pfeil-/Punkt-Bereichs. */
    public static final int TOGGLE_WIDTH = 16;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {

        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        if (column == 0 && table instanceof FTreeTable) {
            FTreeTable tt = (FTreeTable) table;
            FTreeNode<?> node = tt.getNodeForRow(row);
            if (node != null) {
                int depth = node.getDepth();
                float progress = tt.getToggleProgress(node);
                Color accent = tt.getAccentColor();
                Color textCol = tt.getTextSecondaryColor();
                Icon toggleIcon = new ToggleIcon(depth, node.isLeaf(), progress, accent, textCol);
                setIcon(toggleIcon);
                setIconTextGap(6);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return this;
            }
        }
        if (column == 0) {
            // Fallback (kein FTreeTable / kein Node) — Icon zuruecksetzen
            setIcon(null);
        }
        return this;
    }

    /**
     * Gemaltes Icon: Einrueckung (Leerraum) + Pfeil (Nicht-Blatt) bzw. Punkt
     * (Blatt). Der Pfeil rotiert per AffineTransform um seinen Mittelpunkt
     * zwischen "zu" (zeigt nach rechts, 0deg) und "auf" (zeigt nach unten, 90deg).
     */
    private static final class ToggleIcon implements Icon {
        private final int depth;
        private final boolean leaf;
        private final float progress; // 0 = eingeklappt, 1 = aufgeklappt
        private final Color accent;
        private final Color dotColor;

        ToggleIcon(int depth, boolean leaf, float progress, Color accent, Color dotColor) {
            this.depth = depth;
            this.leaf = leaf;
            this.progress = progress;
            this.accent = accent;
            this.dotColor = dotColor;
        }

        @Override
        public int getIconWidth() {
            return depth * FTreeTableCellRenderer.INDENT_PER_LEVEL + FTreeTableCellRenderer.TOGGLE_WIDTH;
        }

        @Override
        public int getIconHeight() {
            return FTreeTableCellRenderer.TOGGLE_WIDTH;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int indent = depth * FTreeTableCellRenderer.INDENT_PER_LEVEL;
            int cx = x + indent + FTreeTableCellRenderer.TOGGLE_WIDTH / 2;
            int cy = y + getIconHeight() / 2;

            if (leaf) {
                // Blatt: kleiner gefuellter Punkt statt Pfeil
                int r = 2;
                g2.setColor(dotColor);
                g2.fillOval(cx - r, cy - r, r * 2, r * 2);
            } else {
                // Dreieck zeigt bei progress=0 nach rechts, bei progress=1 nach unten
                float size = 8f;
                Path2D.Float tri = new Path2D.Float();
                tri.moveTo(-size / 2.6f, -size / 2f);
                tri.lineTo(size / 1.7f, 0);
                tri.lineTo(-size / 2.6f, size / 2f);
                tri.closePath();

                AffineTransform at = AffineTransform.getTranslateInstance(cx, cy);
                at.rotate(Math.toRadians(90.0 * progress));
                g2.setColor(accent);
                g2.fill(at.createTransformedShape(tri));
            }

            g2.dispose();
        }
    }
}
