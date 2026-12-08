package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.salt.PlacedSaltFormation;
import com.dan.rayphong.salt.SaltFactory;
import com.dan.rayphong.salt.SaltFlatViewport;
import com.dan.rayphong.salt.SaltType;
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
 * <b>SaltFlatDemo</b> — Salzw&uuml;ste im RayPhong-Renderer mit wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link SaltType}-Varianten in einem Dropdown. Pro Typ
 * werden 16 Formationen verstreut &uuml;ber eine riesige, fast perfekt
 * ebene Kruste platziert — anders als beim D&uuml;nenfeld ({@link
 * DesertDemo}) ist hier der Boden selbst der Star, nicht die Formationen
 * darauf.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Formationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SaltFlatDemo {

    // ---- Szene ----
    private static final int   FORMATION_COUNT = 16;
    private static final float AREA_SIZE       = 60f;
    private static final long  SALT_SEED       = 0x5A17_F1A7L;

    // ---- Boden ----
    private static final int   GROUND_RES  = 44;
    private static final float GROUND_HALF = AREA_SIZE * 0.65f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SaltFlatDemo::show);
    }

    private static void show() {

        // ---- Boden (nahezu perfekt eben, minimale Bodenwellen) ----
        Mesh ground = buildGround(GROUND_RES, GROUND_HALF);

        // ---- Start-Formationen: TEPEE ----
        List<PlacedSaltFormation> startFormations = SaltFactory.create(
                FORMATION_COUNT, AREA_SIZE, SaltFlatDemo::groundH, SALT_SEED,
                SaltType.TEPEE);

        // ---- Viewport ----
        SaltFlatViewport viewport = new SaltFlatViewport(ground, startFormations);

        // ---- FFrame ----
        FFrame frame = new FFrame("Salt Flat Demo — RayPhong Salzwüste");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0xF4, 0xF6, 0xF8));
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

    private static JPanel buildTopBar(SaltFlatViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0xDC, 0xE2, 0xE8));

        bar.add(label("Formation:"));

        final String[] names = {
            "Druckschöllen (TEPEE)",
            "Polygonwulst (POLYGON_RIM)",
            "Gipskuppe (GYPSUM_DOME)",
            "Krustenblase (CRUST_BLISTER)",
            "Salzhaufen (SALT_CAIRN)",
            "Geisterhügel (GHOST_MOUND)"
        };
        final SaltType[] types = SaltType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            SaltType type = types[idx];

            List<PlacedSaltFormation> formations = SaltFactory.create(
                    FORMATION_COUNT, AREA_SIZE, SaltFlatDemo::groundH,
                    SALT_SEED ^ ((long) idx * 0x3D5A_1F97L),
                    type);
            viewport.setFormations(formations);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Boden (nahezu perfekt eben, minimale Bodenwellen)
    // -----------------------------------------------------------------------

    static Mesh buildGround(int res, float halfSize) {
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
                float y = groundH(x, z);

                int idx = row * vertPerRow + col;
                positions[idx] = new Vec3(x, y, z);
                uvs[idx]       = new Vec2(u * 10f, v * 10f);
            }
        }

        float step = (2f * halfSize) / res;
        for (int row = 0; row <= res; row++) {
            for (int col = 0; col <= res; col++) {
                int idx = row * vertPerRow + col;
                float x = positions[idx].x;
                float z = positions[idx].z;
                Vec3 dx = new Vec3(step * 2f, groundH(x + step, z) - groundH(x - step, z), 0f);
                Vec3 dz = new Vec3(0f, groundH(x, z + step) - groundH(x, z - step), step * 2f);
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
     * Boden-H&ouml;he — nahezu Null, nur ein Hauch Welligkeit, damit die
     * Fl&auml;che nicht vollkommen mathematisch flach (und damit unnat&uuml;rlich
     * glatt beleuchtet) wirkt. Deutlich flacher als das W&uuml;stenterrain.
     */
    private static float groundH(float x, float z) {
        float main    = 0.03f * (float)(Math.cos(x * 0.03) * Math.cos(z * 0.035));
        float detail1 = 0.015f * (float) Math.cos(x * 0.09 + z * 0.07 + 0.4);
        return main + detail1;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0x38, 0x44, 0x50));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0xF0, 0xF2, 0xF4));
        c.setForeground(new Color(0x28, 0x30, 0x38));
        c.setMaximumRowCount(6);
    }
}
