package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.forest.ForestFactory;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.grass.GrassFactory;
import com.dan.rayphong.grass.GrassField;
import com.dan.rayphong.grass.GrassType;
import com.dan.rayphong.grass.GrassViewport;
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
 * <b>SavannaDemo</b> — trockene Grassavanne im RayPhong-Renderer.
 *
 * <p>Bewusst so nah wie m&ouml;glich an {@link com.dan.rayphong.grass.GrassViewport}
 * gebaut, statt eines eigenen Bioms mit eigener Viewport-/Shader-/Mesh-Kette:
 * die Savanne besteht aus genau den Bausteinen, die es schon gibt.</p>
 *
 * <p>Zwei kleine, rein additive Erg&auml;nzungen an gemeinsam genutzten Dateien
 * waren daf&uuml;r n&ouml;tig, da beide betroffenen Enums vorher geschlossen waren:</p>
 * <ul>
 *   <li>{@link com.dan.rayphong.grass.GrassType#SAVANNA} — neuer, hoher,
 *       sonnenausgeblichener Grastyp (bestehende Typen unver&auml;ndert)</li>
 *   <li>{@link com.dan.rayphong.forest.TreeType#ACACIA} — neuer Baumtyp,
 *       nutzt die bestehende {@code SPHERE}-Krone von {@link
 *       com.dan.rayphong.forest.TreeMesh} weiter (keine neue Kronenform n&ouml;tig),
 *       nur mit staubig-gr&uuml;ner Farbe und kurzem, d&uuml;nnem Stamm</li>
 *   <li>{@link com.dan.rayphong.grass.GrassViewport} hat einen zus&auml;tzlichen
 *       Konstruktor mit einem {@code terrainMat}-Parameter bekommen — vorher war
 *       das satte Wiesengr&uuml;n fest verdrahtet, was f&uuml;r trockene Savannenerde
 *       nicht passt. Die beiden alten Konstruktoren bleiben unver&auml;ndert
 *       nutzbar (Default-Gr&uuml;n).</li>
 * </ul>
 *
 * <p>Alles &uuml;brige — Windanimation, Halm-Crossed-Billboards, Farbverlauf
 * Wurzel→Spitze, Kamera/Render-Loop — ist 1:1 die bestehende Grass-Infrastruktur,
 * ungeändert wiederverwendet.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>Dropdown oben → Grasdichte wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class SavannaDemo {

    // ---- Szene ----
    private static final float AREA_SIZE   = 60f;
    private static final int   TREE_COUNT  = 9;       // sp&auml;rlich verstreut
    private static final long  SAVANNA_SEED = 0x5A4A_9EEDL;

    // ---- Terrain ----
    private static final int   TERRAIN_RES  = 45;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SavannaDemo::show);
    }

    private static void show() {

        // ---- Terrain (trockene, rissige Savannenerde) ----
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Sp&auml;rlich verstreute Akazien ----
        List<PlacedTree> trees = ForestFactory.create(
                TREE_COUNT, AREA_SIZE, SAVANNA_SEED, TreeType.ACACIA);

        // ---- Wind (b&ouml;ig, tr&auml;ge — trockenes hohes Gras) ----
        WindField wind = new WindField(50f, 0.30f, 0x5AF7_9BEEL);

        // ---- Start-Gras: mittlere Dichte ----
        GrassField grass = GrassFactory.create(
                GrassType.SAVANNA, 9000, AREA_SIZE, SavannaDemo::terrainH, SAVANNA_SEED);

        // ---- Terrain-Material (trockene, ockerfarbene Erde) ----
        PhongMaterial terrainMat = new PhongMaterial(
                new Color(0x8C, 0x6C, 0x34),
                Color.WHITE,
                0.24f, 0.66f, 0.06f, 6f);

        // ---- Viewport (kein Wetter-System — klarer, hei&szlig;er Himmel per Default) ----
        GrassViewport viewport = new GrassViewport(
                terrain, trees, wind, null, grass,
                50f, 0.35f, terrainMat);

        // ---- FFrame ----
        FFrame frame = new FFrame("Savanna Demo — RayPhong Savanne");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x8C, 0x6C, 0x34));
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

    private static JPanel buildTopBar(GrassViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x5C, 0x48, 0x20));

        bar.add(label("Grasdichte:"));

        final String[] names  = { "Licht (nach Trockenzeit)", "Mittel", "Dicht (nach Regen)" };
        final int[]    counts = { 4000, 9000, 16000 };

        JComboBox<String> combo = new JComboBox<>(names);
        combo.setSelectedIndex(1);
        styleCombo(combo);

        combo.addActionListener(e -> {
            int idx = combo.getSelectedIndex();
            GrassField grass = GrassFactory.create(
                    GrassType.SAVANNA, counts[idx], AREA_SIZE,
                    SavannaDemo::terrainH,
                    SAVANNA_SEED ^ ((long) idx * 0x4B5D_71EFL));
            viewport.setGrassField(grass);
        });

        bar.add(combo);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));
        return bar;
    }

    // -----------------------------------------------------------------------
    // Terrain (trockene, leicht unebene Savannenerde)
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
     * Trockene Savannen-Gel&auml;ndeh&ouml;he — sehr flach mit sanften, weiten
     * Wellen (Termitenh&uuml;gel-Andeutungen), niedriger als alle B&auml;ume.
     */
    private static float terrainH(float x, float z) {
        float main    = 0.16f * (float)(Math.cos(x * 0.03) * Math.cos(z * 0.035));
        float detail1 = 0.05f * (float) Math.cos(x * 0.10 + z * 0.08 + 0.4);
        float detail2 = 0.02f * (float) Math.sin(x * 0.18 - z * 0.15 + 1.5);
        return main + detail1 + detail2;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xF0, 0xE0, 0xB0));
        return l;
    }

    private static void styleCombo(JComboBox<String> c) {
        c.setBackground(new Color(0x64, 0x50, 0x24));
        c.setForeground(new Color(0xF4, 0xE4, 0xB8));
        c.setMaximumRowCount(6);
    }
}
