package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.crystal.PlacedCrystal;
import com.dan.rayphong.crystal.CrystalFactory;
import com.dan.rayphong.crystal.CrystalType;
import com.dan.rayphong.crystal.CrystalViewport;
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
 * <b>CrystalDemo</b> — Kristallh&ouml;hle im RayPhong-Renderer mit wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link CrystalType}-Varianten in einem Dropdown.
 * Pro Typ werden 14 Formationen &uuml;ber einen dunklen H&ouml;hlenboden gestreut.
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
public final class CrystalDemo {

    // ---- Szene ----
    private static final int   CRYSTAL_COUNT = 14;
    private static final float AREA_SIZE     = 34f;
    private static final long  CRYSTAL_SEED  = 0xC4157_1EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CrystalDemo::show);
    }

    private static void show() {

        // ---- Terrain (dunkler H&ouml;hlenboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: CLUSTER ----
        List<PlacedCrystal> startCrystal = CrystalFactory.create(
                CRYSTAL_COUNT, AREA_SIZE, CrystalDemo::terrainH, CRYSTAL_SEED,
                CrystalType.CLUSTER);

        // ---- Viewport ----
        CrystalViewport viewport = new CrystalViewport(terrain, startCrystal);

        // ---- FFrame ----
        FFrame frame = new FFrame("Crystal Demo — RayPhong Kristallhöhle");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x02, 0x02, 0x04));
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

    private static JPanel buildTopBar(CrystalViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x08, 0x06, 0x0C));

        bar.add(label("Formation:"));

        final String[] names = {
            "Büschel (CLUSTER)",
            "Einzelspitze (SPIRE)",
            "Geode (GEODE_HALF)",
            "Quarzplatte (SLAB)",
            "Stalagmit (STALAGMITE)",
            "Prismensäule (PRISM_PILLAR)"
        };
        final CrystalType[] types = CrystalType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int         idx  = combo.getSelectedIndex();
            CrystalType type = types[idx];

            List<PlacedCrystal> crystal = CrystalFactory.create(
                    CRYSTAL_COUNT, AREA_SIZE, CrystalDemo::terrainH,
                    CRYSTAL_SEED ^ ((long) idx * 0x5B91_2FC7L),
                    type);
            viewport.setCrystalFormations(crystal);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (dunkler, unebener H&ouml;hlenboden)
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
     * H&ouml;hlenboden-H&ouml;he — unregelm&auml;&szlig;ig, felsig, mit vereinzelten Mulden.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.20f * (float)(Math.cos(x * 0.08) * Math.cos(z * 0.07));
        float detail1 = 0.09f * (float) Math.cos(x * 0.20 + z * 0.17 + 0.7);
        float detail2 = 0.04f * (float) Math.sin(x * 0.34 - z * 0.29 + 1.6);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xC0, 0xA8, 0xE0));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x14, 0x0E, 0x1C));
        c.setForeground(new Color(0xD8, 0xC4, 0xF0));
        c.setMaximumRowCount(6);
    }
}
