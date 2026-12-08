package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.forest.ForestFactory;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.weather.WeatherSystem;
import com.dan.rayphong.weather.WeatherType;
import com.dan.rayphong.weather.WeatherViewport;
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
 * <b>WeatherDemo</b> — Wald-Szene mit wechselndem Wetter.
 *
 * <p>Zeigt alle 8 {@link WeatherType}-Varianten in einem Dropdown.
 * Beim Wechsel wird ein neues {@link WeatherSystem} erstellt und sofort
 * in den Viewport geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Wettertyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class WeatherDemo {

    // ---- Szene -----------------------------------------------------------
    private static final int   TREE_COUNT  = 50;
    private static final float AREA_SIZE   = 30f;
    private static final long  SEED        = 0xF012_AB34L;

    // ---- Wind ------------------------------------------------------------
    private static final float WIND_DIR      = 225f;   // Süd-West
    private static final float WIND_STRENGTH = 0.55f;

    // ---- Terrain ---------------------------------------------------------
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WeatherDemo::show);
    }

    private static void show() {

        // ---- Terrain + Wald ----------------------------------------------
        Mesh terrain = ForestDemo.buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        List<PlacedTree> trees = ForestFactory.create(
                TREE_COUNT, AREA_SIZE, SEED,
                TreeType.FIR, TreeType.OAK, TreeType.BIRCH, TreeType.PINE);

        WindField wind = new WindField(WIND_DIR, WIND_STRENGTH, SEED ^ 0xC0FFEL);

        // ---- Start-Wetter: CLOUDY ----------------------------------------
        WeatherSystem startWeather = WeatherSystem.create(
                WeatherType.CLOUDY, AREA_SIZE, WIND_DIR, WIND_STRENGTH, SEED ^ 0xABCD_1234L);

        // ---- Viewport -----------------------------------------------------
        WeatherViewport viewport = new WeatherViewport(terrain, trees, wind, startWeather);

        // ---- FFrame -------------------------------------------------------
        FFrame frame = new FFrame("Weather Demo — RayPhong Wetter-Animation");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x08, 0x0C, 0x14));
        frame.setLogoType(FIconType.CAT);

        // ---- Info-Leiste --------------------------------------------------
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

    private static JPanel buildTopBar(WeatherViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x18, 0x28));

        bar.add(label("Wetter:"));

        // Anzeige-Namen für Dropdown
        final String[] names = {
            "Klar (CLEAR)",
            "Bewölkt (CLOUDY)",
            "Bedeckt (OVERCAST)",
            "Regen (RAIN)",
            "Gewitter (THUNDERSTORM)",
            "Schnee (SNOW)",
            "Schneesturm (BLIZZARD)",
            "Nebel (FOG)"
        };
        final WeatherType[] types = WeatherType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(1); // CLOUDY als Start
        styleCombo(combo);

        combo.addActionListener(e -> {
            int idx = combo.getSelectedIndex();
            WeatherType wt = types[idx];
            WeatherSystem ws = WeatherSystem.create(
                    wt, AREA_SIZE, WIND_DIR, WIND_STRENGTH, SEED ^ ((long) idx * 0x9E37L));
            viewport.setWeatherSystem(ws);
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
        c.setMaximumRowCount(8);
    }
}
