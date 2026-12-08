package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.moor.MoorFactory;
import com.dan.rayphong.moor.MoorType;
import com.dan.rayphong.moor.MoorViewport;
import com.dan.rayphong.moor.PlacedMoor;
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
 * <b>MoorDemo</b> — Hochmoorlandschaft im RayPhong-Renderer mit wechselbarem
 * Formationstyp.
 *
 * <p>Zeigt alle 6 {@link MoorType}-Varianten in einem Dropdown. Pro Typ
 * werden 16 Formationen &uuml;ber ein feuchtes Torfterrain gestreut — etwas
 * lichter verteilt als in {@link com.dan.rayphong.demo.SwampDemo}, damit
 * zwischen den Bulten offene Torf-/Wasserfl&auml;chen sichtbar bleiben.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Formationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class MoorDemo {

    // ---- Szene ----
    private static final int   MOOR_COUNT = 16;
    private static final float AREA_SIZE  = 44f;
    private static final long  MOOR_SEED  = 0x400A_9EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MoorDemo::show);
    }

    private static void show() {

        // ---- Terrain (feuchter Torfboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: PEAT_HUMMOCK ----
        List<PlacedMoor> startMoor = MoorFactory.create(
                MOOR_COUNT, AREA_SIZE, MoorDemo::terrainH, MOOR_SEED,
                MoorType.PEAT_HUMMOCK);

        // ---- Viewport ----
        MoorViewport viewport = new MoorViewport(terrain, startMoor);

        // ---- FFrame ----
        FFrame frame = new FFrame("Moor Demo — RayPhong Hochmoor");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x1C, 0x20, 0x20));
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

    private static JPanel buildTopBar(MoorViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x20, 0x24, 0x24));

        bar.add(label("Formation:"));

        final String[] names = {
            "Torfhügel (PEAT_HUMMOCK)",
            "Moorleiche-Stumpf (BOG_STUMP)",
            "Wollgras-Bulte (COTTONGRASS_TUSSOCK)",
            "Heidebusch (HEATHER_MOUND)",
            "Torfhag (PEAT_HAG)",
            "Mooreichen-Wurzel (BOG_OAK_ROOT)"
        };
        final MoorType[] types = MoorType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x54, 0x5C, 0x5C), new Color(0xA8, 0xAC, 0xA0) },  // PEAT_HUMMOCK
            { new Color(0x50, 0x54, 0x54), new Color(0x9C, 0x9C, 0x94) },  // BOG_STUMP
            { new Color(0x58, 0x60, 0x5C), new Color(0xB0, 0xB4, 0xA4) },  // COTTONGRASS_TUSSOCK
            { new Color(0x4C, 0x50, 0x54), new Color(0x98, 0x94, 0x9C) },  // HEATHER_MOUND
            { new Color(0x48, 0x4C, 0x4C), new Color(0x90, 0x90, 0x84) },  // PEAT_HAG
            { new Color(0x44, 0x48, 0x48), new Color(0x84, 0x84, 0x7C) },  // BOG_OAK_ROOT
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            MoorType type = types[idx];

            List<PlacedMoor> moor = MoorFactory.create(
                    MOOR_COUNT, AREA_SIZE, MoorDemo::terrainH,
                    MOOR_SEED ^ ((long) idx * 0x51A9_7CD3L),
                    type);
            viewport.setMoorFormations(moor);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (feuchter, welliger Torfboden)
    // -----------------------------------------------------------------------

    static Mesh buildTerrain(int res, float halfSize) {
        int vertPerRow = res + 1;
        int totalVerts = vertPerRow * vertPerRow;

        Vec3[] positions = new Vec3[totalVerts];
        Vec3[] normals   = new Vec3[totalVerts];
        Vec2[] uvs       = new Vec2[totalVerts];

        for (int row = 0; row <= res; row++) {
            for (int col = 0; col <= res; col++) {
                float u = (float) col / res;
                float v = (float) row / res;
                float x = halfSize * (u * 2f - 1f);
                float z = halfSize * (v * 2f - 1f);
                float y = terrainH(x, z);

                int idx = row * vertPerRow + col;
                positions[idx] = new Vec3(x, y, z);
                uvs[idx]       = new Vec2(u * 6f, v * 6f);
            }
        }

        float step = (2f * halfSize) / res;
        for (int row = 0; row <= res; row++) {
            for (int col = 0; col <= res; col++) {
                int idx = row * vertPerRow + col;
                float x = positions[idx].x;
                float z = positions[idx].z;
                Vec3 dx = new Vec3(step * 2f, terrainH(x + step, z) - terrainH(x - step, z), 0f);
                Vec3 dz = new Vec3(0f, terrainH(x, z + step) - terrainH(x, z - step), step * 2f);
                normals[idx] = dz.cross(dx).normalize();
            }
        }

        int quadCount = res * res;
        int[] faces = new int[quadCount * 6];
        int fi = 0;
        for (int row = 0; row < res; row++) {
            for (int col = 0; col < res; col++) {
                int a = row * vertPerRow + col;
                int b = a + 1;
                int c = a + vertPerRow;
                int d = c + 1;
                faces[fi++] = a; faces[fi++] = c; faces[fi++] = b;
                faces[fi++] = b; faces[fi++] = c; faces[fi++] = d;
            }
        }

        return new com.dan.rayphong.Mesh(positions, normals, uvs, faces);
    }

    /**
     * Feuchte Moor-Gel&auml;ndeh&ouml;he — sehr flach mit vereinzelten niedrigen
     * Torfh&uuml;geln und -mulden (Moortümpel inklusive), niedriger als alle
     * Moorformationen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.12f * (float)(Math.cos(x * 0.05) * Math.cos(z * 0.045));
        float detail1 = 0.06f * (float) Math.cos(x * 0.14 + z * 0.12 + 0.7);
        float detail2 = 0.03f * (float) Math.sin(x * 0.26 - z * 0.22 + 2.0);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xB8, 0xC0, 0xB4));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x28, 0x2C, 0x2C));
        c.setForeground(new Color(0xD0, 0xD8, 0xCC));
        c.setMaximumRowCount(6);
    }
}
