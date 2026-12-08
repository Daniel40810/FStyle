package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.canyon.PlacedCanyon;
import com.dan.rayphong.canyon.CanyonFactory;
import com.dan.rayphong.canyon.CanyonType;
import com.dan.rayphong.canyon.CanyonViewport;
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
 * <b>CanyonDemo</b> — Wüstencanyon im RayPhong-Renderer mit wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link CanyonType}-Varianten in einem Dropdown.
 * Pro Typ werden 8 Formationen &uuml;ber ein trockenes Canyon-Terrain gestreut.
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
public final class CanyonDemo {

    // ---- Szene ----
    private static final int   CANYON_COUNT = 8;
    private static final float AREA_SIZE    = 60f;
    private static final long  CANYON_SEED  = 0xCA57_0EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CanyonDemo::show);
    }

    private static void show() {

        // ---- Terrain (trockener Wüstenboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: MESA ----
        List<PlacedCanyon> startCanyon = CanyonFactory.create(
                CANYON_COUNT, AREA_SIZE, CanyonDemo::terrainH, CANYON_SEED,
                CanyonType.MESA);

        // ---- Viewport ----
        CanyonViewport viewport = new CanyonViewport(terrain, startCanyon);

        // ---- FFrame ----
        FFrame frame = new FFrame("Canyon Demo — RayPhong Wüstencanyon");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x14, 0x0E, 0x0C));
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

    private static JPanel buildTopBar(CanyonViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x1C, 0x14, 0x10));

        bar.add(label("Formation:"));

        final String[] names = {
            "Mesa (MESA)",
            "Butte (BUTTE)",
            "Hoodoo (HOODOO)",
            "Flosse (FIN)",
            "Schlot (CHIMNEY)",
            "Terrasse (TERRACE)"
        };
        final CanyonType[] types = CanyonType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x4C, 0x5C, 0x78), new Color(0xE8, 0xB0, 0x74) },  // MESA
            { new Color(0x40, 0x4C, 0x68), new Color(0xE0, 0x9C, 0x60) },  // BUTTE
            { new Color(0x54, 0x60, 0x7C), new Color(0xF0, 0xBC, 0x84) },  // HOODOO
            { new Color(0x38, 0x40, 0x5C), new Color(0xD0, 0x90, 0x58) },  // FIN
            { new Color(0x48, 0x50, 0x6C), new Color(0xE4, 0xA8, 0x70) },  // CHIMNEY
            { new Color(0x50, 0x5C, 0x74), new Color(0xEC, 0xB8, 0x80) },  // TERRACE
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int        idx  = combo.getSelectedIndex();
            CanyonType type = types[idx];

            List<PlacedCanyon> canyon = CanyonFactory.create(
                    CANYON_COUNT, AREA_SIZE, CanyonDemo::terrainH,
                    CANYON_SEED ^ ((long) idx * 0x9B4E_2AD1L),
                    type);
            viewport.setCanyonFormations(canyon);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (flacher, rissiger Wüstenboden)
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
     * Trockene Wüsten-Gel&auml;ndeh&ouml;he — flach mit sanften Dünenwellen,
     * niedriger als alle Canyon-Formationen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.22f * (float)(Math.cos(x * 0.035) * Math.cos(z * 0.045));
        float detail1 = 0.09f * (float) Math.cos(x * 0.11 + z * 0.09 + 0.3);
        float detail2 = 0.04f * (float) Math.sin(x * 0.20 - z * 0.17 + 1.2);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xE0, 0xC0, 0x98));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x20, 0x18, 0x14));
        c.setForeground(new Color(0xF0, 0xD8, 0xB0));
        c.setMaximumRowCount(6);
    }
}
