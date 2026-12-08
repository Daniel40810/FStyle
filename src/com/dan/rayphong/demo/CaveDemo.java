package com.dan.rayphong.demo;

import com.dan.rayphong.cave.CaveMesh;
import com.dan.rayphong.cave.CaveType;
import com.dan.rayphong.cave.CaveViewport;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * <b>CaveDemo</b> — H&ouml;hlen-Tunnel im RayPhong-Renderer mit wechselbarem H&ouml;hlentyp.
 *
 * <p>Zeigt alle 6 {@link CaveType}-Varianten in einem Dropdown.
 * Pro Typ wird ein prozeduraler Tunnel erzeugt und im Viewport gerendert.
 * Beim Wechsel wird sofort eine neue H&ouml;hle generiert und geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → H&ouml;hlentyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CaveDemo {

    // ---- Szene ----
    private static final long CAVE_SEED = 0xCA7E_D1A0L;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CaveDemo::show);
    }

    private static void show() {

        // ---- Start-H&ouml;hle: LIMESTONE_GROTTO ----
        CaveType startType = CaveType.LIMESTONE_GROTTO;
        CaveMesh startCave = CaveMesh.build(startType, CAVE_SEED);

        // ---- Viewport ----
        CaveViewport viewport = new CaveViewport(startCave, startType);

        // ---- FFrame ----
        FFrame frame = new FFrame("Cave Demo — RayPhong Höhle");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x06, 0x08, 0x0E));
        frame.setLogoType(FIconType.CAT);

        // ---- Steuerleiste ----
        JPanel topBar = buildTopBar(viewport);

        frame.getComponentPane().add(topBar,   BorderLayout.NORTH);
        frame.getComponentPane().add(viewport, BorderLayout.CENTER);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // -----------------------------------------------------------------------
    // Steuerleiste
    // -----------------------------------------------------------------------

    private static JPanel buildTopBar(CaveViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x0C, 0x10, 0x1A));

        bar.add(label("Höhle:"));

        final String[] names = {
            "Tropfsteinhöhle (LIMESTONE_GROTTO)",
            "Lavatunnel (LAVA_TUBE)",
            "Eishöhle (ICE_CAVE)",
            "Meereshöhle (SEA_CAVE)",
            "Kristallhöhle (CRYSTAL_CAVERN)",
            "Bergwerksstollen (MINE_SHAFT)"
        };
        final CaveType[] types = CaveType.values();

        // Himmel-Farben pro Typ (dunkle T&ouml;ne — man schaut aus der H&ouml;hle)
        final Color[][] skies = {
            { new Color(0x12, 0x16, 0x1E), new Color(0x24, 0x2A, 0x30) },  // LIMESTONE
            { new Color(0x14, 0x0C, 0x0A), new Color(0x28, 0x1A, 0x14) },  // LAVA
            { new Color(0x10, 0x18, 0x24), new Color(0x20, 0x30, 0x40) },  // ICE
            { new Color(0x0E, 0x14, 0x1A), new Color(0x1C, 0x24, 0x2C) },  // SEA
            { new Color(0x12, 0x10, 0x1C), new Color(0x22, 0x1E, 0x30) },  // CRYSTAL
            { new Color(0x10, 0x0E, 0x0C), new Color(0x20, 0x1C, 0x18) },  // MINE
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            CaveType type = types[idx];

            long seed = CAVE_SEED ^ ((long) idx * 0x7C3A_2B5DL);
            CaveMesh cave = CaveMesh.build(type, seed);

            viewport.setCave(cave, type);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xAA, 0xBB, 0xDD));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x14, 0x1C, 0x2A));
        c.setForeground(new Color(0xCC, 0xDD, 0xFF));
        c.setMaximumRowCount(6);
    }
}
