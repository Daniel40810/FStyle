package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.jungle.JungleFactory;
import com.dan.rayphong.jungle.JungleTreeType;
import com.dan.rayphong.jungle.JungleViewport;
import com.dan.rayphong.jungle.PlacedJungleTree;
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
 * <b>JungleDemo</b> — Nebeldschungel im RayPhong-Renderer.
 *
 * <p>Wie gew&uuml;nscht eng an {@link com.dan.rayphong.demo.ForestDemo} und das
 * Weather-System angelehnt: Vegetation + Windanimation &uuml;ber {@link
 * com.dan.rayphong.jungle.JungleAnimator}/{@link com.dan.rayphong.forest.WindField}
 * wie im Wald, dazu bodennaher Dunst + treibende Nebelschwaden aus dem
 * Weather-System (siehe {@link JungleViewport}). Dropdown w&auml;hlt, welcher
 * der sechs {@link JungleTreeType}-Typen dominiert (der Rest bleibt als
 * Beimischung erhalten, echte Dschungel sind nie Monokultur).</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → dominanten Vegetationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class JungleDemo {

    // ---- Szene ----
    private static final int   TREE_COUNT = 60;
    private static final float AREA_SIZE  = 32f;
    private static final long  JUNGLE_SEED = 0x5E11_D0F6L;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(JungleDemo::show);
    }

    private static void show() {

        // ---- Terrain (feuchter, moosiger Dschungelboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Vegetation: dominiert von CANOPY_GIANT, mit Beimischung ----
        List<PlacedJungleTree> startTrees = JungleFactory.create(
                TREE_COUNT, AREA_SIZE, JUNGLE_SEED,
                JungleTreeType.CANOPY_GIANT, JungleTreeType.CANOPY_GIANT,
                JungleTreeType.GIANT_FERN, JungleTreeType.UNDERSTORY_SHRUB,
                JungleTreeType.LIANA_DRAPED_TREE);

        // ---- Viewport ----
        JungleViewport viewport = new JungleViewport(terrain, startTrees, AREA_SIZE * 0.5f);

        // ---- FFrame ----
        FFrame frame = new FFrame("Jungle Demo — RayPhong Nebeldschungel");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x14, 0x1C, 0x14));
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

    private static JPanel buildTopBar(JungleViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x1C, 0x28, 0x1C));

        bar.add(label("Dominanter Typ:"));

        final String[] names = {
            "Regenwaldriese (CANOPY_GIANT)",
            "Baumfarn (GIANT_FERN)",
            "Bananenstaude (BANANA_PALM)",
            "Lianenbaum (LIANA_DRAPED_TREE)",
            "Würgefeige (STRANGLER_FIG)",
            "Unterholz (UNDERSTORY_SHRUB)"
        };
        final JungleTreeType[] types = JungleTreeType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int             idx  = combo.getSelectedIndex();
            JungleTreeType  dom  = types[idx];

            // Dominanter Typ dreifach gewichtet, restliche Typen als Beimischung —
            // ein echter Dschungel ist nie eine Monokultur.
            List<PlacedJungleTree> trees = JungleFactory.create(
                    TREE_COUNT, AREA_SIZE,
                    JUNGLE_SEED ^ ((long) idx * 0x3C6E_F35FL),
                    dom, dom, dom,
                    JungleTreeType.UNDERSTORY_SHRUB, JungleTreeType.GIANT_FERN);
            viewport.setTrees(trees);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (feuchter, unebener Dschungelboden)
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
     * Gel&auml;ndeh&ouml;he f&uuml;r den Dschungelboden — flach mit unregelm&auml;&szlig;igen,
     * kleinteiligen Mulden (Wurzelwerk, Laubstreu), niedriger als alle Pflanzen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.14f * (float)(Math.cos(x * 0.06) * Math.cos(z * 0.07));
        float detail1 = 0.06f * (float) Math.cos(x * 0.22 + z * 0.18 + 0.5);
        float detail2 = 0.03f * (float) Math.sin(x * 0.35 - z * 0.28 + 1.3);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xC8, 0xE0, 0xB8));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x24, 0x30, 0x20));
        c.setForeground(new Color(0xD8, 0xF0, 0xC0));
        c.setMaximumRowCount(6);
    }
}
