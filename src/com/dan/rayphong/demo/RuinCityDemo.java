package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.ruins.PlacedRuin;
import com.dan.rayphong.ruins.RuinCityViewport;
import com.dan.rayphong.ruins.RuinFactory;
import com.dan.rayphong.ruins.RuinType;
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
 * <b>RuinCityDemo</b> — Ruinenstadt im RayPhong-Renderer mit wechselbarem
 * Bauwerkstyp.
 *
 * <p>Zeigt alle 6 {@link RuinType}-Varianten in einem Dropdown. Pro Typ
 * werden 10 Formationen &uuml;ber einen von Gras &uuml;berwucherten Boden
 * gestreut (siehe {@link RuinFactory}) — das erste <em>architektonische</em>
 * statt organische Biom, siehe {@link com.dan.rayphong.ruins.RuinMesh}.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Bauwerkstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class RuinCityDemo {

    // ---- Szene ----
    private static final int   RUIN_COUNT  = 10;
    private static final float AREA_SIZE   = 55f;
    private static final long  RUIN_SEED   = 0x8C17_59EDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RuinCityDemo::show);
    }

    private static void show() {

        // ---- Terrain (&uuml;berwucherter Grasboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: COLUMN ----
        List<PlacedRuin> startRuins = RuinFactory.create(
                RUIN_COUNT, AREA_SIZE, RuinCityDemo::terrainH, RUIN_SEED,
                RuinType.COLUMN);

        // ---- Viewport ----
        RuinCityViewport viewport = new RuinCityViewport(terrain, startRuins);

        // ---- FFrame ----
        FFrame frame = new FFrame("Ruin City Demo — RayPhong Ruinenstadt");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x1C, 0x1A, 0x10));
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

    private static JPanel buildTopBar(RuinCityViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x28, 0x24, 0x18));

        bar.add(label("Bauwerk:"));

        final String[] names = {
            "Säule (COLUMN)",
            "Säulenstumpf (COLUMN_STUMP)",
            "Mauerfragment (WALL_FRAGMENT)",
            "Torbogen (ARCHWAY)",
            "Stufensockel (STEPPED_PLATFORM)",
            "Trümmerhaufen (FALLEN_BLOCKS)"
        };
        final RuinType[] types = RuinType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            RuinType type = types[idx];

            List<PlacedRuin> ruins = RuinFactory.create(
                    RUIN_COUNT, AREA_SIZE, RuinCityDemo::terrainH,
                    RUIN_SEED ^ ((long) idx * 0x7F4A_3C11L),
                    type);
            viewport.setRuins(ruins);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (&uuml;berwucherter, leicht welliger Grasboden)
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
     * Gel&auml;ndeh&ouml;he f&uuml;r den &uuml;berwucherten Boden — flach mit
     * sanften Wellen, niedriger als alle Ruinenformationen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.20f * (float)(Math.cos(x * 0.04) * Math.cos(z * 0.05));
        float detail1 = 0.08f * (float) Math.cos(x * 0.13 + z * 0.10 + 0.4);
        float detail2 = 0.03f * (float) Math.sin(x * 0.22 - z * 0.18 + 1.1);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xE0, 0xD8, 0xB8));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x30, 0x2A, 0x1C));
        c.setForeground(new Color(0xF0, 0xE4, 0xC0));
        c.setMaximumRowCount(6);
    }
}
