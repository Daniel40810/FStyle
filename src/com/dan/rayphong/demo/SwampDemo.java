package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.swamp.PlacedSwamp;
import com.dan.rayphong.swamp.SwampFactory;
import com.dan.rayphong.swamp.SwampType;
import com.dan.rayphong.swamp.SwampViewport;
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
 * <b>SwampDemo</b> — Sumpf-/Dschungellandschaft im RayPhong-Renderer mit
 * wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link SwampType}-Varianten in einem Dropdown.
 * Pro Typ werden 18 Formationen dicht &uuml;ber ein feuchtes Sumpfterrain
 * gestreut. Beim Wechsel werden neue Formationen erzeugt und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Formationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SwampDemo {

    // ---- Szene ----
    private static final int   SWAMP_COUNT = 18;
    private static final float AREA_SIZE   = 40f;
    private static final long  SWAMP_SEED  = 0x5A17_9EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SwampDemo::show);
    }

    private static void show() {

        // ---- Terrain (feuchter Sumpfboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: MANGROVE ----
        List<PlacedSwamp> startSwamp = SwampFactory.create(
                SWAMP_COUNT, AREA_SIZE, SwampDemo::terrainH, SWAMP_SEED,
                SwampType.MANGROVE);

        // ---- Viewport ----
        SwampViewport viewport = new SwampViewport(terrain, startSwamp);

        // ---- FFrame ----
        FFrame frame = new FFrame("Swamp Demo — RayPhong Sumpf/Dschungel");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x08, 0x10, 0x0A));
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

    private static JPanel buildTopBar(SwampViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x0C, 0x16, 0x0E));

        bar.add(label("Formation:"));

        final String[] names = {
            "Mangrove (MANGROVE)",
            "Zypressenknie (CYPRESS_KNEE)",
            "Moosübel (MOSS_HUMMOCK)",
            "Totholz (DEADWOOD_SNAG)",
            "Termitenhügel (TERMITE_MOUND)",
            "Banyan-Wurzel (BANYAN_ROOT)"
        };
        final SwampType[] types = SwampType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x1C, 0x2C, 0x20), new Color(0x6C, 0x84, 0x5C) },  // MANGROVE
            { new Color(0x18, 0x28, 0x1C), new Color(0x60, 0x7C, 0x54) },  // CYPRESS_KNEE
            { new Color(0x20, 0x30, 0x22), new Color(0x74, 0x8C, 0x60) },  // MOSS_HUMMOCK
            { new Color(0x1A, 0x22, 0x18), new Color(0x58, 0x68, 0x4C) },  // DEADWOOD_SNAG
            { new Color(0x24, 0x28, 0x1C), new Color(0x84, 0x88, 0x5C) },  // TERMITE_MOUND
            { new Color(0x1E, 0x2C, 0x1E), new Color(0x6C, 0x80, 0x58) },  // BANYAN_ROOT
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int       idx  = combo.getSelectedIndex();
            SwampType type = types[idx];

            List<PlacedSwamp> swamp = SwampFactory.create(
                    SWAMP_COUNT, AREA_SIZE, SwampDemo::terrainH,
                    SWAMP_SEED ^ ((long) idx * 0x6F3C_9AD5L),
                    type);
            viewport.setSwampFormations(swamp);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (feuchter, welliger Sumpfboden)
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
     * Feuchte Sumpf-Gel&auml;ndeh&ouml;he — sehr flach mit vereinzelten
     * niedrigen Erdh&uuml;geln (Wasserpf&uuml;tzen-Mulden inklusive).
     */
    private static float terrainH(float x, float z) {
        float main    = 0.14f * (float)(Math.cos(x * 0.06) * Math.cos(z * 0.05));
        float detail1 = 0.07f * (float) Math.cos(x * 0.15 + z * 0.13 + 0.6);
        float detail2 = 0.03f * (float) Math.sin(x * 0.28 - z * 0.24 + 1.8);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xA8, 0xC0, 0x94));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x14, 0x1E, 0x14));
        c.setForeground(new Color(0xC4, 0xDC, 0xA8));
        c.setMaximumRowCount(6);
    }
}
