package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.mountain.MountainFactory;
import com.dan.rayphong.mountain.MountainType;
import com.dan.rayphong.mountain.MountainViewport;
import com.dan.rayphong.mountain.PlacedMountain;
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
 * <b>MountainDemo</b> — Berglandschaft im RayPhong-Renderer mit wechselbarem Bergtyp.
 *
 * <p>Zeigt alle 6 {@link MountainType}-Varianten in einem Dropdown.
 * Pro Typ werden 5 Berge als Kette gestreut. Beim Wechsel werden neue Berge
 * erzeugt und sofort in den Viewport geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Bergtyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class MountainDemo {

    // ---- Szene ----
    private static final int   MOUNTAIN_COUNT = 5;
    private static final float AREA_SIZE      = 60f;
    private static final long  MT_SEED        = 0xBE46_C1D3L;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 50;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MountainDemo::show);
    }

    private static void show() {

        // ---- Terrain ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Berge: ALPINE ----
        List<PlacedMountain> startMountains = MountainFactory.create(
                MOUNTAIN_COUNT, AREA_SIZE, MountainDemo::terrainH, MT_SEED,
                MountainType.ALPINE);

        // ---- Viewport ----
        MountainViewport viewport = new MountainViewport(terrain, startMountains);

        // ---- FFrame ----
        FFrame frame = new FFrame("Mountain Demo — RayPhong Berglandschaft");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x08, 0x0E, 0x18));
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

    private static JPanel buildTopBar(MountainViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x18, 0x28));

        bar.add(label("Berg:"));

        final String[] names = {
            "Alpengipfel (ALPINE)",
            "Vulkankegel (VOLCANIC_CONE)",
            "Tafelberg (MESA)",
            "Gratkette (RIDGE)",
            "Matterhorn (MATTERHORN)",
            "Vorhügel (FOOTHILL)"
        };
        final MountainType[] types = MountainType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x24, 0x44, 0x70), new Color(0x80, 0x98, 0x6A) },  // ALPINE
            { new Color(0x2A, 0x30, 0x42), new Color(0x5A, 0x50, 0x44) },  // VOLCANIC
            { new Color(0x40, 0x60, 0x88), new Color(0xB8, 0xA0, 0x78) },  // MESA
            { new Color(0x20, 0x3A, 0x60), new Color(0x6A, 0x82, 0x5C) },  // RIDGE
            { new Color(0x1C, 0x34, 0x5C), new Color(0x72, 0x8A, 0x68) },  // MATTERHORN
            { new Color(0x38, 0x58, 0x7A), new Color(0x90, 0xA4, 0x78) },  // FOOTHILL
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int          idx  = combo.getSelectedIndex();
            MountainType type = types[idx];

            List<PlacedMountain> mts = MountainFactory.create(
                    MOUNTAIN_COUNT, AREA_SIZE, MountainDemo::terrainH,
                    MT_SEED ^ ((long) idx * 0x5C3A_1B7DL),
                    type);
            viewport.setMountains(mts);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain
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
     * Gel&auml;ndeh&ouml;he — breite H&uuml;gel passend f&uuml;r Berglandschaft.
     * Niedriger als das Berg-Profil, damit die Berge herausragen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.4f * (float)(Math.cos(x * 0.06) * Math.cos(z * 0.07));
        float detail1 = 0.20f * (float) Math.cos(x * 0.14 + z * 0.12 + 0.5);
        float detail2 = 0.10f * (float) Math.sin(x * 0.22 - z * 0.18 + 1.8);
        float detail3 = 0.05f * (float) Math.cos(x * 0.40 + z * 0.35);
        return main + detail1 + detail2 + detail3;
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
