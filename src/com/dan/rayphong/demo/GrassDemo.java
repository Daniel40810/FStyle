package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.forest.ForestFactory;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.grass.GrassFactory;
import com.dan.rayphong.grass.GrassField;
import com.dan.rayphong.grass.GrassType;
import com.dan.rayphong.grass.GrassViewport;
import com.dan.rayphong.weather.WeatherSystem;
import com.dan.rayphong.weather.WeatherType;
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
 * <b>GrassDemo</b> — Wald-Szene mit animiertem Gras und wechselbarem Grastyp.
 *
 * <p>Zeigt alle 4 {@link GrassType}-Varianten in einem Dropdown.
 * Beim Wechsel wird ein neues {@link GrassField} erstellt und sofort
 * in den Viewport geladen — ohne Neustart des Render-Threads.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Grastyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class GrassDemo {

    // ---- Szene -----------------------------------------------------------
    private static final int   TREE_COUNT  = 40;
    private static final int   GRASS_COUNT = 2000;
    private static final float AREA_SIZE   = 30f;
    private static final long  SEED        = 0xD4A5_B6C7L;

    // ---- Wind ------------------------------------------------------------
    private static final float WIND_DIR      = 225f;   // Süd-West
    private static final float WIND_STRENGTH = 0.60f;

    // ---- Terrain ---------------------------------------------------------
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // ---- Terrain-Höhenfunktion -------------------------------------------
    // Approximiert die Höhen aus ForestDemo.buildTerrain für Gras-Platzierung
    private static float terrainH(float x, float z) {
        return (float)(
            Math.sin(x * 0.28) * Math.cos(z * 0.22) * 1.4
          + Math.sin(x * 0.13 - z * 0.17) * 0.7
          + Math.cos(x * 0.09 + z * 0.11) * 0.5
        );
    }

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GrassDemo::show);
    }

    private static void show() {

        // ---- Terrain + Wald ----------------------------------------------
        Mesh terrain = ForestDemo.buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        List<PlacedTree> trees = ForestFactory.create(
                TREE_COUNT, AREA_SIZE, SEED,
                TreeType.FIR, TreeType.OAK, TreeType.BIRCH);

        WindField wind = new WindField(WIND_DIR, WIND_STRENGTH, SEED ^ 0xC0FFEL);

        // ---- Start-Gras: MEADOW ------------------------------------------
        GrassField startGrass = GrassFactory.create(
                GrassType.MEADOW, GRASS_COUNT, AREA_SIZE,
                GrassDemo::terrainH,
                SEED ^ 0x1234_ABCDL);

        // ---- Wetter: CLOUDY (fest) ----------------------------------------
        WeatherSystem weather = WeatherSystem.create(
                WeatherType.CLOUDY, AREA_SIZE, WIND_DIR, WIND_STRENGTH,
                SEED ^ 0xABCD_5678L);

        // ---- Viewport -----------------------------------------------------
        GrassViewport viewport = new GrassViewport(
                terrain, trees, wind, weather,
                startGrass, WIND_DIR, WIND_STRENGTH);

        // ---- FFrame -------------------------------------------------------
        FFrame frame = new FFrame("Grass Demo — RayPhong Gras-Animation");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x08, 0x0C, 0x14));
        frame.setLogoType(FIconType.CAT);

        // ---- Steuerleiste -------------------------------------------------
        JPanel topBar = buildTopBar(viewport);

        frame.getComponentPane().add(topBar,    BorderLayout.NORTH);
        frame.getComponentPane().add(viewport,  BorderLayout.CENTER);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // -----------------------------------------------------------------------
    // Steuerleiste
    // -----------------------------------------------------------------------

    private static JPanel buildTopBar(GrassViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x18, 0x28));

        bar.add(label("Gras:"));

        final String[] names = {
            "Wiese (MEADOW)",
            "Weizen (WHEAT)",
            "Schilf (REED)",
            "Dschungel (JUNGLE)"
        };
        final GrassType[] types = GrassType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0); // MEADOW als Start
        styleCombo(combo);

        combo.addActionListener(e -> {
            int       idx  = combo.getSelectedIndex();
            GrassType type = types[idx];
            GrassField gf  = GrassFactory.create(
                    type, GRASS_COUNT, AREA_SIZE,
                    GrassDemo::terrainH,
                    SEED ^ ((long) idx * 0x9E37_1234L));
            viewport.setGrassField(gf);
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
        c.setBackground(new Color(0x1A, 0x28, 0x40));
        c.setForeground(new Color(0xCC, 0xDD, 0xFF));
        c.setMaximumRowCount(4);
    }
}
