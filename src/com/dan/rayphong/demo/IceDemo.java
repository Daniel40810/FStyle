package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.ice.PlacedIce;
import com.dan.rayphong.ice.IceFactory;
import com.dan.rayphong.ice.IceType;
import com.dan.rayphong.ice.IceViewport;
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
 * <b>IceDemo</b> — Gletscherlandschaft im RayPhong-Renderer mit wechselbarem Eistyp.
 *
 * <p>Zeigt alle 6 {@link IceType}-Varianten in einem Dropdown.
 * Pro Typ werden 10 Eisformationen &uuml;ber ein flaches Gletscher-Terrain gestreut.
 * Beim Wechsel werden neue Formationen erzeugt und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Eistyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class IceDemo {

    // ---- Szene ----
    private static final int   ICE_COUNT = 10;
    private static final float AREA_SIZE = 50f;
    private static final long  ICE_SEED  = 0x1CE0_5EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(IceDemo::show);
    }

    private static void show() {

        // ---- Terrain (flacher Gletscher-Boden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: SERAC ----
        List<PlacedIce> startIce = IceFactory.create(
                ICE_COUNT, AREA_SIZE, IceDemo::terrainH, ICE_SEED,
                IceType.SERAC);

        // ---- Viewport ----
        IceViewport viewport = new IceViewport(terrain, startIce);

        // ---- FFrame ----
        FFrame frame = new FFrame("Ice Demo — RayPhong Gletscherlandschaft");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x06, 0x0A, 0x12));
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

    private static JPanel buildTopBar(IceViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x0C, 0x12, 0x1E));

        bar.add(label("Eis:"));

        final String[] names = {
            "Serac (SERAC)",
            "Eisberg (ICEBERG)",
            "Spaltenwand (CREVASSE_WALL)",
            "Eisscholle (ICE_FLOE)",
            "Penitente (PENITENTE)",
            "Blaue Grotte (BLUE_GROTTO)"
        };
        final IceType[] types = IceType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x1C, 0x30, 0x50), new Color(0x9C, 0xC0, 0xD8) },  // SERAC
            { new Color(0x14, 0x28, 0x48), new Color(0x88, 0xB4, 0xD4) },  // ICEBERG
            { new Color(0x10, 0x1C, 0x38), new Color(0x70, 0x90, 0xB8) },  // CREVASSE_WALL
            { new Color(0x20, 0x38, 0x58), new Color(0xB0, 0xCC, 0xE0) },  // ICE_FLOE
            { new Color(0x1A, 0x2C, 0x4C), new Color(0x94, 0xB8, 0xD4) },  // PENITENTE
            { new Color(0x0C, 0x18, 0x30), new Color(0x60, 0x88, 0xC0) },  // BLUE_GROTTO
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int     idx  = combo.getSelectedIndex();
            IceType type = types[idx];

            List<PlacedIce> ice = IceFactory.create(
                    ICE_COUNT, AREA_SIZE, IceDemo::terrainH,
                    ICE_SEED ^ ((long) idx * 0x7E1A_3FC5L),
                    type);
            viewport.setIceFormations(ice);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (flacher, leicht zerkl&uuml;fteter Gletscher-Boden)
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
     * Gletscher-Gel&auml;ndeh&ouml;he — flach, mit vereinzelten Presseisrücken.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.18f * (float)(Math.cos(x * 0.04) * Math.cos(z * 0.05));
        float ridge1  = 0.10f * (float) Math.abs(Math.sin(x * 0.09 + z * 0.03));
        float detail  = 0.05f * (float) Math.cos(x * 0.20 - z * 0.16 + 0.8);
        float fine    = 0.02f * (float) Math.sin(x * 0.35 + z * 0.30);
        return main + ridge1 + detail + fine;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xAA, 0xCC, 0xEE));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x14, 0x1E, 0x30));
        c.setForeground(new Color(0xCC, 0xE4, 0xFF));
        c.setMaximumRowCount(6);
    }
}
