package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.toxic.PlacedToxicFormation;
import com.dan.rayphong.toxic.ToxicFactory;
import com.dan.rayphong.toxic.ToxicSwampViewport;
import com.dan.rayphong.toxic.ToxicType;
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
 * <b>ToxicSwampDemo</b> — Giftsumpf im RayPhong-Renderer mit wechselbarem
 * Formationstyp.
 *
 * <p>Zeigt alle 6 {@link ToxicType}-Varianten in einem Dropdown. Pro Typ
 * werden 10 Formationen &uuml;ber einen d&uuml;steren Giftschlamm-Boden gestreut
 * (siehe {@link ToxicFactory}). Signature-Merkmal des Bioms: alle Formationen
 * leuchten additiv und pulsierend (siehe {@link
 * com.dan.rayphong.toxic.ToxicShader}) — am deutlichsten sichtbar, wenn man
 * die Kamera nah heranzoomt und eine Weile zuschaut.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Formationstyp wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class ToxicSwampDemo {

    // ---- Szene ----
    private static final int   TOXIC_COUNT = 10;
    private static final float AREA_SIZE   = 50f;
    private static final long  TOXIC_SEED  = 0x709C_5EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ToxicSwampDemo::show);
    }

    private static void show() {

        // ---- Terrain (Giftschlamm-Boden) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Start-Formationen: GIANT_TOXIC_MUSHROOM ----
        List<PlacedToxicFormation> startFormations = ToxicFactory.create(
                TOXIC_COUNT, AREA_SIZE, ToxicSwampDemo::terrainH, TOXIC_SEED,
                ToxicType.GIANT_TOXIC_MUSHROOM);

        // ---- Viewport ----
        ToxicSwampViewport viewport = new ToxicSwampViewport(terrain, startFormations);

        // ---- FFrame ----
        FFrame frame = new FFrame("Toxic Swamp Demo — RayPhong Giftsumpf");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x10, 0x14, 0x0C));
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

    private static JPanel buildTopBar(ToxicSwampViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x18, 0x20, 0x14));

        bar.add(label("Formation:"));

        final String[] names = {
            "Riesenpilz (GIANT_TOXIC_MUSHROOM)",
            "Sporenstiel (SPORE_STALK)",
            "Gasfels (GAS_VENT_ROCK)",
            "Kadaver (BLOATED_CARCASS)",
            "Dornenknoten (THORNVINE_KNOT)",
            "Schleimblock (OOZE_BOULDER)"
        };
        final ToxicType[] types = ToxicType.values();

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(0);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int       idx  = combo.getSelectedIndex();
            ToxicType type = types[idx];

            List<PlacedToxicFormation> formations = ToxicFactory.create(
                    TOXIC_COUNT, AREA_SIZE, ToxicSwampDemo::terrainH,
                    TOXIC_SEED ^ ((long) idx * 0x2E5A_7C31L),
                    type);
            viewport.setFormations(formations);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (feuchter, unebener Giftschlamm-Boden)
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
     * Gel&auml;ndeh&ouml;he f&uuml;r den Giftschlamm-Boden — flach mit unruhigen,
     * unregelm&auml;&szlig;igen Mulden (Sumpfl&ouml;cher), niedriger als alle
     * Giftsumpf-Formationen.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.18f * (float)(Math.cos(x * 0.045) * Math.cos(z * 0.05));
        float detail1 = 0.10f * (float) Math.cos(x * 0.15 + z * 0.12 + 0.6);
        float detail2 = 0.05f * (float) Math.sin(x * 0.24 - z * 0.20 + 1.4);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xC8, 0xE0, 0xA8));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x20, 0x28, 0x18));
        c.setForeground(new Color(0xD8, 0xF0, 0xB0));
        c.setMaximumRowCount(6);
    }
}
