package com.dan.ftree;

import com.dan.flabel.FLabel;

import javax.swing.JTree;
import javax.swing.SwingConstants;
import javax.swing.tree.TreeCellRenderer;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/**
 * FTreeCellRenderer — Zell-Renderer f&uuml;r {@link FTree}, der ein
 * {@code com.dan.FLabel} als Anzeige-Komponente einbettet.
 *
 * <p>Der Renderer ist ein "Stempel": Er bekommt keine Maus-Events. Die
 * Glas-, Hover- und Ripple-Effekte malt der {@link FTree} selbst hinter die
 * Zeilen. Das {@code FLabel} liefert die typografische Glas-Anmutung und
 * wechselt die Textfarbe je nach Zustand (Normal / Hover / Auswahl).</p>
 *
 * <p>Damit das {@code FLabel} nicht zus&auml;tzlich seine eigene
 * (event-gesteuerte) Hover-/Ripple-Logik aktiviert — die als Renderer
 * ohnehin nie ausgel&ouml;st w&uuml;rde — werden {@code hoverEnabled},
 * {@code rippleEnabled} und {@code accentVisible} am Label abgeschaltet.</p>
 *
 * @author com.dan
 */
public class FTreeCellRenderer implements TreeCellRenderer {

    /** Das eingebettete Anzeige-Label (&ouml;ffentlich f&uuml;r Feinjustage). */
    public final FLabel label;

    /** Optional fette Schrift f&uuml;r die selektierte Zeile. */
    public boolean boldSelection = true;

    private Font plainFont;
    private Font boldFont;

    public FTreeCellRenderer() {
        label = new FLabel();
        // Der Baum steuert s&auml;mtliche Effekte — Label-Eigenlogik aus:
        label.setHoverEnabled(false);
        label.setRippleEnabled(false);
        label.setAccentVisible(false);
        label.setAnimated(false);
        label.setOpaque(false);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        // kompaktes Padding f&uuml;r Baumzeilen
        label.setPadX(8);
        label.setPadY(2);
    }

    @Override
    public Component getTreeCellRendererComponent(JTree tree, Object value,
                                                  boolean selected, boolean expanded,
                                                  boolean leaf, int row, boolean hasFocus) {
        label.setText(value == null ? "" : value.toString());

        // Farben aus dem FTree ziehen (falls vorhanden)
        Color normal = new Color(0xCF, 0xE9, 0xF2);
        Color hover  = new Color(0xEA, 0xFB, 0xFF);
        Color select = new Color(0xFF, 0xFF, 0xFF);
        int hoverRow = -1;
        if (tree instanceof FTree) {
            FTree ft = (FTree) tree;
            normal   = ft.normalTextColor;
            hover    = ft.hoverTextColor;
            select   = ft.selectionTextColor;
            hoverRow = ft.getHoverRow();
        }

        boolean hovered = (row == hoverRow);
        label.setForeground(selected ? select : (hovered ? hover : normal));

        // Schrift initialisieren / fett bei Auswahl
        ensureFonts(tree);
        label.setFont(selected && boldSelection ? boldFont : plainFont);

        return label;
    }

    private void ensureFonts(JTree tree) {
        Font base = tree.getFont();
        if (base == null) {
            base = label.getFont();
        }
        if (base == null) {
            base = new Font("Segoe UI", Font.PLAIN, 13);
        }
        if (plainFont == null || plainFont.getSize() != base.getSize()
                || !plainFont.getName().equals(base.getName())) {
            plainFont = base.deriveFont(Font.PLAIN);
            boldFont  = base.deriveFont(Font.BOLD);
        }
    }
}
