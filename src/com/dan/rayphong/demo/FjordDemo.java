package com.dan.rayphong.demo;

import com.dan.rayphong.fjord.FjordFactory;
import com.dan.rayphong.fjord.FjordType;
import com.dan.rayphong.fjord.FjordViewport;
import com.dan.rayphong.fjord.PlacedCliff;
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
import java.util.List;

/**
 * <b>FjordDemo</b> — Fjordk&uuml;ste im RayPhong-Renderer mit wechselbarem Kliff-Typ.
 *
 * <p>Zeigt alle 6 {@link FjordType}-Varianten in einem Dropdown. Pro Typ
 * werden 12 Kliffformationen abwechselnd auf beide Ufer eines ruhigen
 * Wasserkanals verteilt (siehe {@link FjordFactory}) — anders als bei
 * {@link com.dan.rayphong.canyon.CanyonDemo} steht hier kein freies Feld
 * von Formationen, sondern eine Rinne aus Wasser zwischen zwei Steilufern.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Kliff-Typ wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class FjordDemo {

    // ---- Szene ----
    private static final int   CLIFF_COUNT    = 12;
    private static final float CHANNEL_WIDTH  = 16f;
    private static final float BANK_DEPTH     = 14f;
    private static final float AREA_LENGTH    = 70f;
    private static final long  FJORD_SEED     = 0xF307D_5EEDL;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FjordDemo::show);
    }

    private static void show() {

        // ---- Start-Kliffe: HEADLAND ----
        List<PlacedCliff> startCliffs = FjordFactory.create(
                CLIFF_COUNT, CHANNEL_WIDTH, BANK_DEPTH, AREA_LENGTH, FJORD_SEED,
                FjordType.HEADLAND);

        // ---- Viewport ----
        float waterSize = Math.max(AREA_LENGTH, CHANNEL_WIDTH + 2f * BANK_DEPTH);
        FjordViewport viewport = new FjordViewport(waterSize, startCliffs);

        // ---- FFrame ----
        FFrame frame = new FFrame("Fjord Demo — RayPhong Klippenküste");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0xB8, 0xC4, 0xCC));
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

    private static JPanel buildTopBar(FjordViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x38, 0x44, 0x4C));

        bar.add(label("Kliff-Typ:"));

        final String[] names = {
            "Landzunge (HEADLAND)",
            "Steilwand (SHEER_WALL)",
            "Schäre (SKERRY)",
            "Grashang (GRASS_LEDGE)",
            "Wasserfallwand (WATERFALL_BLUFF)",
            "Schneegipfel (SNOW_CAPPED)"
        };
        final FjordType[] types = FjordType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int       idx  = combo.getSelectedIndex();
            FjordType type = types[idx];

            List<PlacedCliff> cliffs = FjordFactory.create(
                    CLIFF_COUNT, CHANNEL_WIDTH, BANK_DEPTH, AREA_LENGTH,
                    FJORD_SEED ^ ((long) idx * 0x6A3C_2F17L),
                    type);
            viewport.setCliffs(cliffs);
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
        l.setForeground(new Color(0xE0, 0xE8, 0xEC));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x24, 0x2C, 0x32));
        c.setForeground(new Color(0xE0, 0xE8, 0xEC));
        c.setMaximumRowCount(6);
    }
}
