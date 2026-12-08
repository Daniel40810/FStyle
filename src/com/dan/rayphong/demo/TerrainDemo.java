package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.terrain.HeightMap;
import com.dan.rayphong.terrain.HeightmapFactory;
import com.dan.rayphong.terrain.MaterialZone;
import com.dan.rayphong.terrain.TerrainType;
import com.dan.rayphong.terrain.TerrainViewport;
import com.dan.rayphong.weather.FogParams;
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
 * <b>TerrainDemo</b> &mdash; zeigt alle {@link TerrainType}-Presets in einem
 * interaktiven Viewport mit Dropdown-Auswahl.
 *
 * <p>Beim Wechsel des Gel&auml;ndetyps wird sofort ein neues Terrain erzeugt und
 * in den Viewport geladen &mdash; ohne Neustart des Render-Threads.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen &rarr; Kamera drehen</li>
 *   <li>Mausrad &rarr; Zoom rein/raus</li>
 *   <li>Dropdown oben &rarr; Gel&auml;ndetyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class TerrainDemo {

    // ---- Terrain-Einstellungen ----
    private static final int   RESOLUTION = 80;    // 80x80 Grid
    private static final float WORLD_SIZE = 60f;   // 60 Welteinheiten Seitenlaenge
    private static final long  SEED       = 0xAE44_A1C3L;

    // ---- Himmelfarben pro TerrainType ----
    private static final Color[][] SKY_COLORS = {
        // HILLS:    helles Blau / heller Horizont
        { new Color(0x38, 0x68, 0xB0), new Color(0xA8, 0xC8, 0xE0) },
        // ALPS:     tiefes Blau / blasser Horizont
        { new Color(0x1E, 0x40, 0x8A), new Color(0x90, 0xAE, 0xD0) },
        // CANYON:   warmes Blau / orangebrauner Horizont
        { new Color(0x40, 0x5A, 0x90), new Color(0xC0, 0xA0, 0x80) },
        // DUNES:    blasses Blau / sandfarbener Horizont
        { new Color(0x58, 0x78, 0xA8), new Color(0xD8, 0xC8, 0xA8) },
        // PLATEAU:  mittleres Blau / gruenlicher Horizont
        { new Color(0x30, 0x58, 0x98), new Color(0x98, 0xB8, 0xA0) },
        // VOLCANIC: aschgraues Blau / dunkler Horizont
        { new Color(0x28, 0x34, 0x50), new Color(0x58, 0x58, 0x60) },
    };

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TerrainDemo::show);
    }

    private static void show() {
        // ---- Start-Terrain: HILLS ----
        TerrainType startType = TerrainType.HILLS;
        Object[] result = HeightmapFactory.create(startType, RESOLUTION, WORLD_SIZE, SEED);
        HeightMap    hm   = (HeightMap) result[0];
        Mesh         mesh = (Mesh) result[1];
        MaterialZone mz   = MaterialZone.fromType(startType);

        // Leichter Nebel (optional)
        FogParams fog = new FogParams(new Color(0x90, 0xA8, 0xC0), 0.008f);

        // ---- Viewport ----
        TerrainViewport viewport = new TerrainViewport(mesh, hm, mz, fog);
        viewport.setSkyColors(SKY_COLORS[0][0], SKY_COLORS[0][1]);

        // ---- FFrame ----
        FFrame frame = new FFrame("Terrain Demo — RayPhong Heightmap-Gelände");
        frame.setPreferredFrameSize(new Dimension(1100, 720));
        frame.setComponentPaneColor(new Color(0x08, 0x0C, 0x14));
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

    private static JPanel buildTopBar(TerrainViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x18, 0x28));

        bar.add(label("Gelände:"));

        final String[] names = {
            "Hügel (HILLS)",
            "Alpen (ALPS)",
            "Canyon (CANYON)",
            "Dünen (DUNES)",
            "Plateau (PLATEAU)",
            "Vulkan (VOLCANIC)"
        };
        final TerrainType[] types = TerrainType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int idx = combo.getSelectedIndex();
            if (idx < 0 || idx >= types.length) return;
            TerrainType type = types[idx];

            // Neues Terrain erzeugen (anderer Seed pro Typ fuer Abwechslung)
            long typeSeed = SEED ^ ((long) idx * 0x7E37_AB12L);
            Object[] res = HeightmapFactory.create(type, RESOLUTION, WORLD_SIZE, typeSeed);
            HeightMap    newHm   = (HeightMap) res[0];
            Mesh         newMesh = (Mesh) res[1];
            MaterialZone newMz   = MaterialZone.fromType(type);

            viewport.setTerrain(newMesh, newHm, newMz);

            // Himmelfarben anpassen
            if (idx < SKY_COLORS.length) {
                viewport.setSkyColors(SKY_COLORS[idx][0], SKY_COLORS[idx][1]);
            }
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
        c.setMaximumRowCount(6);
    }
}
