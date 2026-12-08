package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.forest.ForestFactory;
import com.dan.rayphong.forest.ForestViewport;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;

import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;

/**
 * <b>ForestDemo</b> — animierter Wald im RayPhong-Renderer mit Wind-Biegung.
 *
 * <p>Zeigt 60 Bäume (Fichten, Eichen, Birken, Kiefern gemischt) auf einem
 * sanft gewellten Terrain. Wind aus Süd-West lässt den Wald organisch schwingen —
 * jeder Baum mit eigenem Phasenversatz, sodass kein gleichmäßiges Nicken entsteht.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom rein/raus</li>
 * </ul>
 *
 * @author com.dan
 */
public final class ForestDemo {

    // ---- Wald-Einstellungen ------------------------------------------------
    private static final int   TREE_COUNT  = 60;
    private static final float AREA_SIZE   = 30f;   // Quadratische Fläche (Seitenlänge)
    private static final long  SEED        = 0xF012_AB34L;

    // ---- Wind --------------------------------------------------------------
    private static final float WIND_DIR     = 225f;  // Grad: Süd-West
    private static final float WIND_STRENGTH = 0.55f; // 0 = still, 1 = stark

    // ---- Terrain -----------------------------------------------------------
    private static final int   TERRAIN_RES  = 40;   // Grid-Auflösung (NxN Quads)
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ForestDemo::show);
    }

    private static void show() {

        // ---- Terrain aufbauen ---------------------------------------------
        Mesh terrain = buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Wald erzeugen ------------------------------------------------
        List<PlacedTree> trees = ForestFactory.create(
                TREE_COUNT, AREA_SIZE, SEED,
                TreeType.FIR, TreeType.OAK, TreeType.BIRCH, TreeType.PINE);

        // ---- Wind-Feld ----------------------------------------------------
        WindField wind = new WindField(WIND_DIR, WIND_STRENGTH, SEED ^ 0xC0FFEL);

        // ---- FFrame -------------------------------------------------------
        FFrame frame = new FFrame("Forest Demo — RayPhong Wind Animation");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x0A, 0x10, 0x1A));
        frame.setLogoType(FIconType.CAT);

        ForestViewport viewport = new ForestViewport(terrain, trees, wind);
        frame.getComponentPane().add(viewport, BorderLayout.CENTER);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // -----------------------------------------------------------------------
    // Terrain-Generator: gleichmäßiges XZ-Grid mit leichter cos-Höhenwellung
    // -----------------------------------------------------------------------

    /**
     * Erzeugt ein sanft gewelltes Terrain-Mesh.
     *
     * <p>Kein externer Code nötig — direkt aus Math-Funktionen berechnet,
     * damit der ForestDemo in sich geschlossen bleibt.</p>
     *
     * @param res      Anzahl Quads pro Achse (z.B. 40 → 40×40 Grid)
     * @param halfSize Halbe Seitenlänge (Terrain geht von -halfSize bis +halfSize)
     * @return         fertiger Terrain-Mesh
     */
    static Mesh buildTerrain(int res, float halfSize) {
        int vertPerRow = res + 1;
        int totalVerts = vertPerRow * vertPerRow;

        Vec3[] positions = new Vec3[totalVerts];
        Vec3[] normals   = new Vec3[totalVerts];
        Vec2[] uvs       = new Vec2[totalVerts];

        // ---- Positionen & Höhenwerte ----------------------------------------
        // Höhe: Überlagerte Kosinus-Hügel — keine externe Perlin-Library nötig
        for (int row = 0; row <= res; row++) {
            for (int col = 0; col <= res; col++) {
                float u = (float) col / res;    // 0..1
                float v = (float) row / res;    // 0..1

                float x = halfSize * (u * 2f - 1f);
                float z = halfSize * (v * 2f - 1f);
                float y = height(x, z);

                int idx = row * vertPerRow + col;
                positions[idx] = new Vec3(x, y, z);
                uvs[idx]       = new Vec2(u * 4f, v * 4f); // 4× gekachelt
            }
        }

        // ---- Normalen per zentraler Differenz -------------------------------
        float step = (2f * halfSize) / res;
        for (int row = 0; row <= res; row++) {
            for (int col = 0; col <= res; col++) {
                int idx = row * vertPerRow + col;
                float x = positions[idx].x;
                float z = positions[idx].z;
                // Zentrale Differenz in x- und z-Richtung
                Vec3 dx = new Vec3(step * 2f, height(x + step, z) - height(x - step, z), 0f);
                Vec3 dz = new Vec3(0f, height(x, z + step) - height(x, z - step), step * 2f);
                normals[idx] = dz.cross(dx).normalize();
            }
        }

        // ---- Dreiecks-Indizes -----------------------------------------------
        int quadCount = res * res;
        int[] faces = new int[quadCount * 6];
        int fi = 0;
        for (int row = 0; row < res; row++) {
            for (int col = 0; col < res; col++) {
                int a = row * vertPerRow + col;
                int b = a + 1;
                int c = a + vertPerRow;
                int d = c + 1;
                // Quad → zwei Dreiecke (CCW von oben)
                faces[fi++] = a; faces[fi++] = c; faces[fi++] = b;
                faces[fi++] = b; faces[fi++] = c; faces[fi++] = d;
            }
        }

        return new Mesh(positions, normals, uvs, faces);
    }

    /**
     * Höhenfunktion H(x,z): Summe gedämpfter Kosinus-Terme.
     * Gibt organisch aussehende, leicht gewellte Hügel ohne Bibliothek-Abhängigkeit.
     */
    private static float height(float x, float z) {
        // Leichte, breite Erhebung in der Mitte (damit der Wald auf einem Hügel steht)
        float main = 0.6f * (float) (Math.cos(x * 0.08) * Math.cos(z * 0.09));
        // Feinere Wellen für natürliches Aussehen
        float detail1 = 0.20f * (float) Math.cos(x * 0.22 + z * 0.18 + 1.1);
        float detail2 = 0.10f * (float) Math.sin(x * 0.35 - z * 0.28 + 0.7);
        float detail3 = 0.05f * (float) Math.cos(x * 0.55 + z * 0.50);
        return main + detail1 + detail2 + detail3;
    }
}
