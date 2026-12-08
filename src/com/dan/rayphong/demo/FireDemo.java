package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.forest.ForestFactory;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.fire.FireSystem;
import com.dan.rayphong.fire.FireType;
import com.dan.rayphong.fire.FireViewport;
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
 * <b>FireDemo</b> — Nachtszene mit dynamischem Feuer, Hitze-Verzerrung und
 * wechselbarem Feuertyp.
 *
 * <p>Das flackernde Feuer-{@link com.dan.rayphong.PointLight} beleuchtet
 * Terrain und Bäume warm-orange — bei dunklem (THUNDERSTORM-)Himmel entsteht
 * der Eindruck einer echten Nachtszene, in der das Feuer die einzige
 * Lichtquelle ist.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Feuertyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class FireDemo {

    // ---- Szene -----------------------------------------------------------
    private static final int   TREE_COUNT  = 35;
    private static final float AREA_SIZE   = 30f;
    private static final long  SEED        = 0xF1E2_D3C4L;

    // ---- Wind ------------------------------------------------------------
    private static final float WIND_DIR      = 210f;
    private static final float WIND_STRENGTH = 0.45f;

    // ---- Terrain ---------------------------------------------------------
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // ---- Feuer -----------------------------------------------------------
    // Lagerfeuer im Szenenmittelpunkt
    private static final float FIRE_X = 0f;
    private static final float FIRE_Y = 0f;
    private static final float FIRE_Z = 0f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FireDemo::show);
    }

    private static void show() {

        // ---- Terrain + Wald ----------------------------------------------
        Mesh terrain = ForestDemo.buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        List<PlacedTree> trees = ForestFactory.create(
                TREE_COUNT, AREA_SIZE, SEED,
                TreeType.FIR, TreeType.OAK, TreeType.PINE);

        WindField wind = new WindField(WIND_DIR, WIND_STRENGTH, SEED ^ 0xC0FFEL);

        // ---- Start-Feuer: CAMPFIRE ----------------------------------------
        FireSystem startFire = FireSystem.create(
                FireType.CAMPFIRE, FIRE_X, FIRE_Y, FIRE_Z, SEED ^ 0xFEED_BEEFL);

        // ---- Wetter: THUNDERSTORM — dunkler Himmel, Feuer dominiert ---------
        WeatherSystem weather = WeatherSystem.create(
                WeatherType.THUNDERSTORM, AREA_SIZE, WIND_DIR, WIND_STRENGTH,
                SEED ^ 0xDEAD_C0DEL);

        // ---- Viewport -----------------------------------------------------
        FireViewport viewport = new FireViewport(terrain, trees, wind, weather, startFire);

        // ---- FFrame -------------------------------------------------------
        FFrame frame = new FFrame("Fire Demo — RayPhong Feuer & Hitze-Verzerrung");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x06, 0x08, 0x10));
        frame.setLogoType(FIconType.CAT);

        // ---- Steuerleiste -------------------------------------------------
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

    private static JPanel buildTopBar(FireViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x14, 0x20));

        bar.add(label("Feuer:"));

        final String[] names = {
            "Kerze (CANDLE)",
            "Fackel (TORCH)",
            "Lagerfeuer (CAMPFIRE)",
            "Freudenfeuer (BONFIRE)",
            "Inferno (INFERNO)"
        };
        final FireType[] types = FireType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(2); // CAMPFIRE als Start
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            FireType type = types[idx];
            FireSystem fs = FireSystem.create(
                    type, FIRE_X, FIRE_Y, FIRE_Z,
                    SEED ^ ((long) idx * 0x7F3A_1B2CL));
            viewport.setFireSystem(fs);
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
        l.setForeground(new Color(0xBB, 0xAA, 0xCC));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x1C, 0x24, 0x38));
        c.setForeground(new Color(0xFF, 0xCC, 0x88));
        c.setMaximumRowCount(5);
    }
}
