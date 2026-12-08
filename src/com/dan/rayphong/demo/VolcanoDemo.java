package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.volcano.PlacedVolcano;
import com.dan.rayphong.volcano.VolcanoFactory;
import com.dan.rayphong.volcano.VolcanoType;
import com.dan.rayphong.volcano.VolcanoViewport;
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
 * <b>VolcanoDemo</b> — Vulkanlandschaft im RayPhong-Renderer mit wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link VolcanoType}-Varianten in einem Dropdown.
 * Pro Typ werden 6 Formationen &uuml;ber ein erstarrtes Lavaterrain gestreut.
 * Beim Wechsel werden neue Formationen erzeugt und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Formationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class VolcanoDemo {

    // ---- Szene ----
    private static final int   VOLCANO_COUNT = 6;
    private static final float AREA_SIZE     = 70f;
    private static final long  VOLCANO_SEED  = 0xE514_5EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(VolcanoDemo::show);
    }

    private static void show() {

        // ---- Terrain (erstarrtes Lavagestein) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: STRATO_CONE ----
        List<PlacedVolcano> startVolcano = VolcanoFactory.create(
                VOLCANO_COUNT, AREA_SIZE, VolcanoDemo::terrainH, VOLCANO_SEED,
                VolcanoType.STRATO_CONE);

        // ---- Viewport ----
        VolcanoViewport viewport = new VolcanoViewport(terrain, startVolcano);

        // ---- FFrame ----
        FFrame frame = new FFrame("Volcano Demo — RayPhong Vulkankrater");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x18, 0x10, 0x0C));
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

    private static JPanel buildTopBar(VolcanoViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x1C, 0x14, 0x10));

        bar.add(label("Formation:"));

        final String[] names = {
            "Schildvulkan (SHIELD_CONE)",
            "Schichtvulkan (STRATO_CONE)",
            "Aschekegel (CINDER_CONE)",
            "Lavadom (LAVA_DOME)",
            "Kraterrand-Wand (CALDERA_WALL)",
            "Dampfschlot (FUMAROLE_VENT)"
        };
        final VolcanoType[] types = VolcanoType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x38, 0x2C, 0x28), new Color(0xA0, 0x60, 0x38) },  // SHIELD_CONE
            { new Color(0x30, 0x20, 0x1C), new Color(0xB0, 0x50, 0x2C) },  // STRATO_CONE
            { new Color(0x34, 0x24, 0x1C), new Color(0xA8, 0x58, 0x30) },  // CINDER_CONE
            { new Color(0x2C, 0x1C, 0x18), new Color(0x98, 0x48, 0x2C) },  // LAVA_DOME
            { new Color(0x28, 0x1C, 0x18), new Color(0x90, 0x48, 0x30) },  // CALDERA_WALL
            { new Color(0x38, 0x28, 0x20), new Color(0xB8, 0x68, 0x38) },  // FUMAROLE_VENT
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int         idx  = combo.getSelectedIndex();
            VolcanoType type = types[idx];

            List<PlacedVolcano> volcano = VolcanoFactory.create(
                    VOLCANO_COUNT, AREA_SIZE, VolcanoDemo::terrainH,
                    VOLCANO_SEED ^ ((long) idx * 0x8A2D_5FC1L),
                    type);
            viewport.setVolcanoFormations(volcano);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (erstarrtes, welliges Lavagestein)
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
     * Vulkanisches Gel&auml;nde — wellige, erstarrte Lavafelder, niedriger als
     * alle Vulkanformationen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.35f * (float)(Math.cos(x * 0.03) * Math.cos(z * 0.04));
        float detail1 = 0.14f * (float) Math.cos(x * 0.09 + z * 0.07 + 0.4);
        float detail2 = 0.06f * (float) Math.sin(x * 0.18 - z * 0.15 + 1.3);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xE8, 0xA0, 0x70));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x24, 0x18, 0x12));
        c.setForeground(new Color(0xF4, 0xB8, 0x88));
        c.setMaximumRowCount(6);
    }
}
