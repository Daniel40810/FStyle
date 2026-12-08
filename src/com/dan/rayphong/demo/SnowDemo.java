package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.snow.PlacedSnow;
import com.dan.rayphong.snow.SnowFactory;
import com.dan.rayphong.snow.SnowType;
import com.dan.rayphong.snow.SnowViewport;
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
 * <b>SnowDemo</b> — Winterlandschaft im RayPhong-Renderer mit wechselbarem Schneetyp.
 *
 * <p>Zeigt alle 6 {@link SnowType}-Varianten in einem Dropdown.
 * Pro Typ werden 12 Schneeformationen &uuml;ber ein verschneites Terrain gestreut.
 * Beim Wechsel werden neue Formationen erzeugt und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Schneetyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SnowDemo {

    // ---- Szene ----
    private static final int   SNOW_COUNT = 12;
    private static final float AREA_SIZE  = 45f;
    private static final long  SNOW_SEED  = 0x5C0E_FA11L;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SnowDemo::show);
    }

    private static void show() {

        // ---- Terrain (verschneiter Boden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: POWDER_FIELD ----
        List<PlacedSnow> startSnow = SnowFactory.create(
                SNOW_COUNT, AREA_SIZE, SnowDemo::terrainH, SNOW_SEED,
                SnowType.POWDER_FIELD);

        // ---- Viewport ----
        SnowViewport viewport = new SnowViewport(terrain, startSnow);

        // ---- FFrame ----
        FFrame frame = new FFrame("Snow Demo — RayPhong Winterlandschaft");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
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

    private static JPanel buildTopBar(SnowViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x16, 0x22));

        bar.add(label("Schnee:"));

        final String[] names = {
            "Pulverschnee (POWDER_FIELD)",
            "Eisplatte (ICE_SHEET)",
            "Schneewehe (SNOWDRIFT)",
            "Gletscher (GLACIER)",
            "Sastrugi (SASTRUGI)",
            "Permafrost (PERMAFROST)"
        };
        final SnowType[] types = SnowType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x38, 0x50, 0x70), new Color(0xB8, 0xC4, 0xD4) },  // POWDER
            { new Color(0x30, 0x44, 0x60), new Color(0xA0, 0xB0, 0xC4) },  // ICE
            { new Color(0x34, 0x4C, 0x6A), new Color(0xB0, 0xBC, 0xCC) },  // DRIFT
            { new Color(0x28, 0x3C, 0x58), new Color(0x90, 0xA0, 0xB4) },  // GLACIER
            { new Color(0x2C, 0x42, 0x5E), new Color(0xA4, 0xB0, 0xC0) },  // SASTRUGI
            { new Color(0x30, 0x40, 0x54), new Color(0x98, 0xA4, 0xB0) },  // PERMAFROST
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            SnowType type = types[idx];

            List<PlacedSnow> snow = SnowFactory.create(
                    SNOW_COUNT, AREA_SIZE, SnowDemo::terrainH,
                    SNOW_SEED ^ ((long) idx * 0x8C3A_5B7DL),
                    type);
            viewport.setSnowFormations(snow);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (verschneiter, leicht h&uuml;geliger Boden)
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
     * Verschneite Gel&auml;ndeh&ouml;he — sanfte H&uuml;gel, niedriger als Schneeformationen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.30f * (float)(Math.cos(x * 0.05) * Math.cos(z * 0.06));
        float detail1 = 0.12f * (float) Math.cos(x * 0.12 + z * 0.10 + 0.4);
        float detail2 = 0.06f * (float) Math.sin(x * 0.22 - z * 0.18 + 1.5);
        float detail3 = 0.03f * (float) Math.cos(x * 0.38 + z * 0.32);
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
        c.setBackground(new Color(0x18, 0x22, 0x34));
        c.setForeground(new Color(0xCC, 0xDD, 0xFF));
        c.setMaximumRowCount(6);
    }
}
