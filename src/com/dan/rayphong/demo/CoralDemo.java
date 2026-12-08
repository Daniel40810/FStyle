package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.coral.PlacedCoral;
import com.dan.rayphong.coral.CoralFactory;
import com.dan.rayphong.coral.CoralType;
import com.dan.rayphong.coral.CoralViewport;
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
 * <b>CoralDemo</b> — Korallenriff im RayPhong-Renderer mit wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link CoralType}-Varianten in einem Dropdown.
 * Pro Typ werden 20 Formationen dicht &uuml;ber ein Riffboden gestreut, komplett
 * unter Wasser gerechnet (siehe {@link CoralViewport}). Beim Wechsel werden
 * neue Formationen erzeugt und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Formationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class CoralDemo {

    // ---- Szene ----
    private static final int   CORAL_COUNT = 20;
    private static final float AREA_SIZE   = 32f;
    private static final long  CORAL_SEED  = 0xC0FA_1EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CoralDemo::show);
    }

    private static void show() {

        // ---- Terrain (heller Riffsandboden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: STAGHORN ----
        List<PlacedCoral> startCoral = CoralFactory.create(
                CORAL_COUNT, AREA_SIZE, CoralDemo::terrainH, CORAL_SEED,
                CoralType.STAGHORN);

        // ---- Viewport ----
        CoralViewport viewport = new CoralViewport(terrain, startCoral);

        // ---- FFrame ----
        FFrame frame = new FFrame("Coral Demo — RayPhong Korallenriff");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x04, 0x14, 0x1A));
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

    private static JPanel buildTopBar(CoralViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x08, 0x1C, 0x22));

        bar.add(label("Formation:"));

        final String[] names = {
            "Geweihkoralle (STAGHORN)",
            "Hirnkoralle (BRAIN_CORAL)",
            "Tischkoralle (TABLE_CORAL)",
            "Seefächer (SEA_FAN)",
            "Röhrenschwamm (TUBE_SPONGE)",
            "Anemonenfelsen (ANEMONE_ROCK)"
        };
        final CoralType[] types = CoralType.values();

        // Wassers&auml;ulen-Farben pro Typ (Deep Color)
        final Color[] deepColors = {
            new Color(0x0A, 0x2E, 0x3C),  // STAGHORN
            new Color(0x1C, 0x1C, 0x3C),  // BRAIN_CORAL
            new Color(0x0C, 0x28, 0x34),  // TABLE_CORAL
            new Color(0x24, 0x14, 0x2C),  // SEA_FAN
            new Color(0x08, 0x2C, 0x38),  // TUBE_SPONGE
            new Color(0x0C, 0x2C, 0x28),  // ANEMONE_ROCK
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int       idx  = combo.getSelectedIndex();
            CoralType type = types[idx];

            List<PlacedCoral> coral = CoralFactory.create(
                    CORAL_COUNT, AREA_SIZE, CoralDemo::terrainH,
                    CORAL_SEED ^ ((long) idx * 0x4E8B_1FD3L),
                    type);
            viewport.setCoralFormations(coral);
            viewport.setDeepColor(deepColors[idx]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (heller, welliger Riffsandboden)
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
     * Riffboden-Gel&auml;ndeh&ouml;he — sehr flach, mit ein paar niedrigen
     * Sanddünen und Riffgestein-Buckeln.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.12f * (float)(Math.cos(x * 0.07) * Math.cos(z * 0.06));
        float detail1 = 0.05f * (float) Math.cos(x * 0.18 + z * 0.15 + 0.5);
        float detail2 = 0.02f * (float) Math.sin(x * 0.30 - z * 0.26 + 1.4);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0x90, 0xE0, 0xD0));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x10, 0x24, 0x28));
        c.setForeground(new Color(0xB0, 0xF0, 0xE0));
        c.setMaximumRowCount(6);
    }
}
