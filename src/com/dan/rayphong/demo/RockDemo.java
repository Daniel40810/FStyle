package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.rock.PlacedRock;
import com.dan.rayphong.rock.RockFactory;
import com.dan.rayphong.rock.RockType;
import com.dan.rayphong.rock.RockViewport;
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
 * <b>RockDemo</b> — Felslandschaft im RayPhong-Renderer mit wechselbarem Felstyp.
 *
 * <p>Zeigt alle 6 {@link RockType}-Varianten in einem Dropdown.
 * Beim Wechsel werden neue Felsen erzeugt und sofort in den Viewport
 * geladen — ohne Neustart des Render-Threads.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Felstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class RockDemo {

    // ---- Szene ----
    private static final int   ROCK_COUNT = 18;
    private static final float AREA_SIZE  = 26f;
    private static final long  ROCK_SEED  = 0xA0C4_FA57L;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(RockDemo::show);
    }

    private static void show() {

        // ---- Terrain ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Felsen: BOULDER ----
        List<PlacedRock> startRocks = RockFactory.create(
                ROCK_COUNT, AREA_SIZE, RockDemo::terrainH, ROCK_SEED,
                RockType.BOULDER);

        // ---- Viewport ----
        RockViewport viewport = new RockViewport(terrain, startRocks);

        // ---- FFrame ----
        FFrame frame = new FFrame("Rock Demo — RayPhong Felslandschaft");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x0A, 0x10, 0x1A));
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

    private static JPanel buildTopBar(RockViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x10, 0x18, 0x28));

        bar.add(label("Fels:"));

        final String[] names = {
            "Findling (BOULDER)",
            "Granit-Brocken (GRANITE_SHARD)",
            "Sandstein (SANDSTONE)",
            "Basaltsäule (BASALT_COLUMN)",
            "Erratischer Block (ERRATIC)",
            "Kalkstein (LIMESTONE)"
        };
        final RockType[] types = RockType.values();

        // Himmel-Farben pro Typ
        final Color[][] skies = {
            { new Color(0x28, 0x4A, 0x72), new Color(0x6A, 0x8A, 0x5A) },  // BOULDER
            { new Color(0x30, 0x40, 0x5A), new Color(0x5A, 0x6A, 0x5A) },  // GRANITE
            { new Color(0x50, 0x6A, 0x82), new Color(0xB0, 0x98, 0x70) },  // SANDSTONE
            { new Color(0x1E, 0x28, 0x3A), new Color(0x3A, 0x44, 0x4A) },  // BASALT
            { new Color(0x34, 0x50, 0x6A), new Color(0x60, 0x7A, 0x5C) },  // ERRATIC
            { new Color(0x48, 0x60, 0x80), new Color(0x8A, 0x92, 0x7A) },  // LIMESTONE
        };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int      idx  = combo.getSelectedIndex();
            RockType type = types[idx];

            List<PlacedRock> rocks = RockFactory.create(
                    ROCK_COUNT, AREA_SIZE, RockDemo::terrainH,
                    ROCK_SEED ^ ((long) idx * 0x7B3C_1A9FL),
                    type);
            viewport.setRocks(rocks);
            viewport.setSkyColors(skies[idx][0], skies[idx][1]);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (gleiche Technik wie ForestDemo.buildTerrain)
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
                uvs[idx]       = new Vec2(u * 4f, v * 4f);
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
     * Gel&auml;ndeh&ouml;he — sanfte H&uuml;gel, steiniger als der Wald.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.5f * (float)(Math.cos(x * 0.10) * Math.cos(z * 0.11));
        float detail1 = 0.25f * (float) Math.cos(x * 0.25 + z * 0.20 + 0.8);
        float detail2 = 0.12f * (float) Math.sin(x * 0.38 - z * 0.30 + 1.2);
        float detail3 = 0.06f * (float) Math.cos(x * 0.60 + z * 0.55);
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
        c.setBackground(new Color(0x1A, 0x28, 0x40));
        c.setForeground(new Color(0xCC, 0xDD, 0xFF));
        c.setMaximumRowCount(6);
    }
}
