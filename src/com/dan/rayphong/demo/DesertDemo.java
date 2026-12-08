package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.desert.DesertFactory;
import com.dan.rayphong.desert.DesertType;
import com.dan.rayphong.desert.DesertViewport;
import com.dan.rayphong.desert.PlacedDune;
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
 * <b>DesertDemo</b> — W&uuml;stenlandschaft im RayPhong-Renderer mit wechselbarem D&uuml;nentyp.
 *
 * <p>Zeigt alle 6 {@link DesertType}-Varianten in einem Dropdown.
 * Pro Typ werden 10 D&uuml;nen &uuml;ber ein flaches Sandterrain gestreut.
 * Beim Wechsel werden neue D&uuml;nen erzeugt und sofort in den Viewport geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → D&uuml;nentyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class DesertDemo {

    // ---- Szene ----
    private static final int   DUNE_COUNT = 10;
    private static final float AREA_SIZE  = 50f;
    private static final long  DUNE_SEED  = 0xDE5E_A710L;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(DesertDemo::show);
    }

    private static void show() {

        // ---- Terrain (flacher Sandboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-D&uuml;nen: BARCHAN ----
        List<PlacedDune> startDunes = DesertFactory.create(
                DUNE_COUNT, AREA_SIZE, DesertDemo::terrainH, DUNE_SEED,
                DesertType.BARCHAN);

        // ---- Viewport ----
        DesertViewport viewport = new DesertViewport(terrain, startDunes);

        // ---- FFrame ----
        FFrame frame = new FFrame("Desert Demo — RayPhong Wüstenlandschaft");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x10, 0x0C, 0x06));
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

    private static JPanel buildTopBar(DesertViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x18, 0x14, 0x0C));

        bar.add(label("Düne:"));

        final String[] names = {
            "Sicheldüne (BARCHAN)",
            "Sterndüne (STAR_DUNE)",
            "Längsdüne (SEIF)",
            "Querdüne (TRANSVERSE)",
            "Sandmeer (SAND_SEA)",
            "Felswüste (ROCKY_DESERT)"
        };
        final DesertType[] types = DesertType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x42, 0x62, 0x90), new Color(0xD8, 0xBC, 0x88) },  // BARCHAN
            { new Color(0x38, 0x52, 0x78), new Color(0xC8, 0xA8, 0x74) },  // STAR
            { new Color(0x44, 0x66, 0x94), new Color(0xDC, 0xC0, 0x8C) },  // SEIF
            { new Color(0x48, 0x6A, 0x96), new Color(0xE0, 0xC8, 0x98) },  // TRANSVERSE
            { new Color(0x50, 0x70, 0x9A), new Color(0xE4, 0xCC, 0x9C) },  // SAND_SEA
            { new Color(0x3A, 0x56, 0x7A), new Color(0xB8, 0x9E, 0x78) },  // ROCKY
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int        idx  = combo.getSelectedIndex();
            DesertType type = types[idx];

            List<PlacedDune> dunes = DesertFactory.create(
                    DUNE_COUNT, AREA_SIZE, DesertDemo::terrainH,
                    DUNE_SEED ^ ((long) idx * 0x4C5A_3B7DL),
                    type);
            viewport.setDunes(dunes);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (flacher Sandboden mit leichten Wellen)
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
                uvs[idx]       = new Vec2(u * 8f, v * 8f);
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
     * W&uuml;sten-Gel&auml;ndeh&ouml;he — sehr flach, leichte Sandwellen.
     * Niedriger als das D&uuml;nen-Profil, damit die D&uuml;nen herausragen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.15f * (float)(Math.cos(x * 0.04) * Math.cos(z * 0.05));
        float detail1 = 0.08f * (float) Math.cos(x * 0.12 + z * 0.10 + 0.3);
        float detail2 = 0.04f * (float) Math.sin(x * 0.20 - z * 0.16 + 1.2);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xCC, 0xBB, 0x99));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x22, 0x1C, 0x14));
        c.setForeground(new Color(0xDD, 0xCC, 0xAA));
        c.setMaximumRowCount(6);
    }
}
