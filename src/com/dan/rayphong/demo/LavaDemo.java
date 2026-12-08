package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.lava.PlacedLava;
import com.dan.rayphong.lava.LavaFactory;
import com.dan.rayphong.lava.LavaType;
import com.dan.rayphong.lava.LavaViewport;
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
 * <b>LavaDemo</b> — Vulkanlandschaft im RayPhong-Renderer mit wechselbarem Lava-Typ.
 *
 * <p>Zeigt alle 6 {@link LavaType}-Varianten in einem Dropdown.
 * Pro Typ werden 10 Lavaformationen &uuml;ber ein vulkanisches Terrain gestreut.
 * Beim Wechsel werden neue Formationen erzeugt und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Lava-Typ wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class LavaDemo {

    // ---- Szene ----
    private static final int   LAVA_COUNT = 10;
    private static final float AREA_SIZE  = 50f;
    private static final long  LAVA_SEED  = 0x1ABA_FA11L;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LavaDemo::show);
    }

    private static void show() {

        // ---- Terrain (vulkanischer Boden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: PAHOEHOE ----
        List<PlacedLava> startLava = LavaFactory.create(
                LAVA_COUNT, AREA_SIZE, LavaDemo::terrainH, LAVA_SEED,
                LavaType.PAHOEHOE);

        // ---- Viewport ----
        LavaViewport viewport = new LavaViewport(terrain, startLava);

        // ---- FFrame ----
        FFrame frame = new FFrame("Lava Demo — RayPhong Vulkanlandschaft");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x14, 0x08, 0x04));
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

    private static JPanel buildTopBar(LavaViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x1C, 0x0E, 0x06));

        bar.add(label("Lava:"));

        final String[] names = {
            "Stricklava (PAHOEHOE)",
            "Aa-Lava (AA_FLOW)",
            "Kissenlava (PILLOW_LAVA)",
            "Vulkankuppe (LAVA_DOME)",
            "Obsidian (OBSIDIAN_FLOW)",
            "Basaltsäulen (BASALT_COLUMN)"
        };
        final LavaType[] types = LavaType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x28, 0x14, 0x0A), new Color(0x60, 0x30, 0x18) },  // PAHOEHOE
            { new Color(0x30, 0x10, 0x06), new Color(0x70, 0x28, 0x10) },  // AA_FLOW
            { new Color(0x24, 0x18, 0x10), new Color(0x58, 0x34, 0x1C) },  // PILLOW
            { new Color(0x2C, 0x12, 0x08), new Color(0x68, 0x2C, 0x14) },  // DOME
            { new Color(0x18, 0x14, 0x18), new Color(0x40, 0x30, 0x38) },  // OBSIDIAN
            { new Color(0x22, 0x1A, 0x14), new Color(0x50, 0x38, 0x28) },  // BASALT
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            LavaType type = types[idx];

            List<PlacedLava> lava = LavaFactory.create(
                    LAVA_COUNT, AREA_SIZE, LavaDemo::terrainH,
                    LAVA_SEED ^ ((long) idx * 0x6C3A_4B7DL),
                    type);
            viewport.setLavaFormations(lava);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (vulkanischer, rauer Boden)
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
     * Vulkanische Gel&auml;ndeh&ouml;he — rau, zerklüftet, leicht ansteigend.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.25f * (float)(Math.cos(x * 0.04) * Math.cos(z * 0.05));
        float detail1 = 0.15f * (float) Math.cos(x * 0.14 + z * 0.12 + 0.6);
        float detail2 = 0.08f * (float) Math.sin(x * 0.26 - z * 0.20 + 1.2);
        float detail3 = 0.05f * (float) Math.cos(x * 0.42 + z * 0.36);
        return main + detail1 + detail2 + detail3;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xCC, 0x88, 0x55));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x24, 0x14, 0x0A));
        c.setForeground(new Color(0xFF, 0xBB, 0x77));
        c.setMaximumRowCount(6);
    }
}
