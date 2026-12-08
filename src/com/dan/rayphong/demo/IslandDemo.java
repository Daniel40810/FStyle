package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.island.IslandFactory;
import com.dan.rayphong.island.IslandType;
import com.dan.rayphong.island.IslandViewport;
import com.dan.rayphong.island.PlacedIsland;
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
 * <b>IslandDemo</b> — schwebende Inseln im RayPhong-Renderer mit wechselbarem Formationstyp.
 *
 * <p>Zeigt alle 6 {@link IslandType}-Varianten in einem Dropdown. Pro Typ
 * werden 10 Inseln in einem Luftvolumen &uuml;ber einer fernen, leicht
 * welligen Wolkendecke gestreut. Beim Wechsel werden neue Inseln erzeugt
 * und sofort geladen.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Inselform wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class IslandDemo {

    // ---- Szene ----
    private static final int   ISLAND_COUNT = 10;
    private static final float AREA_SIZE    = 46f;
    private static final float MIN_Y        = -4f;
    private static final float MAX_Y        = 14f;
    private static final long  ISLAND_SEED  = 0x15_1A_5D_5EEDL;

    // ---- Wolkendecke ----
    private static final int   CLOUD_RES   = 40;
    private static final float CLOUD_HALF  = AREA_SIZE * 0.9f;
    private static final float CLOUD_BASE_Y = -34f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(IslandDemo::show);
    }

    private static void show() {

        // ---- Wolkendecke (fern, leicht wellig) ----
        Mesh cloudFloor = buildCloudFloor(CLOUD_RES, CLOUD_HALF);

        // ---- Start-Inseln: ATOLL ----
        List<PlacedIsland> startIslands = IslandFactory.create(
                ISLAND_COUNT, AREA_SIZE, MIN_Y, MAX_Y, ISLAND_SEED,
                IslandType.ATOLL);

        // ---- Viewport ----
        IslandViewport viewport = new IslandViewport(cloudFloor, startIslands);

        // ---- FFrame ----
        FFrame frame = new FFrame("Island Demo — RayPhong schwebende Inseln");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0xD8, 0xE8, 0xF4));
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

    private static JPanel buildTopBar(IslandViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x2C, 0x3C, 0x50));

        bar.add(label("Inselform:"));

        final String[] names = {
            "Atoll (ATOLL)",
            "Tafelinsel (TABLE)",
            "Felsnadel (SHARD)",
            "Überwuchert (OVERGROWN)",
            "Torbogen (ARCH)",
            "Kahler Stein (BARREN)"
        };
        final IslandType[] types = IslandType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int        idx  = combo.getSelectedIndex();
            IslandType type = types[idx];

            List<PlacedIsland> islands = IslandFactory.create(
                    ISLAND_COUNT, AREA_SIZE, MIN_Y, MAX_Y,
                    ISLAND_SEED ^ ((long) idx * 0x5B91_2FC7L),
                    type);
            viewport.setIslands(islands);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Wolkendecke (fern, tief unter den Inseln, leicht wellig)
    // -----------------------------------------------------------------------

    static Mesh buildCloudFloor(int res, float halfSize) {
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
                float y = cloudH(x, z);

                int idx = row * vertPerRow + col;
                positions[idx] = new Vec3(x, y, z);
                uvs[idx]       = new Vec2(u * 5f, v * 5f);
            }
        }

        float step = (2f * halfSize) / res;
        for (int row = 0; row <= res; row++) {
            for (int col = 0; col <= res; col++) {
                int idx = row * vertPerRow + col;
                float x = positions[idx].x;
                float z = positions[idx].z;
                Vec3 dx = new Vec3(step * 2f, cloudH(x + step, z) - cloudH(x - step, z), 0f);
                Vec3 dz = new Vec3(0f, cloudH(x, z + step) - cloudH(x, z - step), step * 2f);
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
     * Wolkendecken-H&ouml;he — sanft, weitr&auml;umig wellig, tief unter der Inselgruppe.
     */
    private static float cloudH(float x, float z) {
        float main    = 1.4f * (float)(Math.cos(x * 0.05) * Math.cos(z * 0.045));
        float detail1 = 0.6f * (float) Math.cos(x * 0.11 + z * 0.09 + 0.7);
        return CLOUD_BASE_Y + main + detail1;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xE8, 0xF0, 0xFA));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x1C, 0x28, 0x38));
        c.setForeground(new Color(0xE8, 0xF0, 0xFA));
        c.setMaximumRowCount(6);
    }
}
