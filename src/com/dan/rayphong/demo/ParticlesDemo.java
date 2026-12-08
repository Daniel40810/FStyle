package com.dan.rayphong.demo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.forest.ForestFactory;
import com.dan.rayphong.forest.ForestViewport;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.particles.LeafFallEmitter;
import com.dan.rayphong.particles.ParticleEmitter;
import com.dan.rayphong.particles.ParticleSystem;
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
 * <b>ParticlesDemo</b> — Herbstwald mit fallendem Blättertreiben.
 *
 * <p>Kombiniert den animierten Wald ({@link ForestViewport}) mit dem
 * Partikelsystem ({@link com.dan.rayphong.particles.ParticleSystem}).
 * Blätter werden wind-getrieben aus den Baumkronen gewirbelt.</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom rein/raus</li>
 *   <li>Dropdown oben → Partikeleffekt wechseln</li>
 * </ul>
 *
 * @author com.dan
 */
public final class ParticlesDemo {

    // ---- Wald-Einstellungen -----------------------------------------------
    private static final int   TREE_COUNT  = 60;
    private static final float AREA_SIZE   = 30f;
    private static final long  SEED        = 0xF012_AB34L;

    // ---- Wind -------------------------------------------------------------
    private static final float WIND_DIR      = 225f;   // Süd-West
    private static final float WIND_STRENGTH = 0.55f;

    // ---- Terrain ----------------------------------------------------------
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.6f;

    // ---- Partikel ---------------------------------------------------------
    private static final int   POOL_SIZE    = 800;

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ParticlesDemo::show);
    }

    private static void show() {

        // ---- Terrain aufbauen --------------------------------------------
        Mesh terrain = ForestDemo.buildTerrain(TERRAIN_RES, TERRAIN_HALF);

        // ---- Wald erzeugen -----------------------------------------------
        List<PlacedTree> trees = ForestFactory.create(
                TREE_COUNT, AREA_SIZE, SEED,
                TreeType.FIR, TreeType.OAK, TreeType.BIRCH, TreeType.PINE);

        // ---- Wind-Feld ---------------------------------------------------
        WindField wind = new WindField(WIND_DIR, WIND_STRENGTH, SEED ^ 0xC0FFEL);

        // ---- Blätter-Emitter (Herbstwald) --------------------------------
        // Kronenhöhe grob: FIR=5.5, OAK=4.5, BIRCH=6.5, PINE=7.5 → Durchschnitt ~6
        LeafFallEmitter leafEmitter = new LeafFallEmitter(
                0f, 0f,                   // Waldmittelpunkt
                AREA_SIZE * 0.5f,         // Spawn-Radius
                6.0f,                     // typische Kronenhöhe
                WIND_DIR, WIND_STRENGTH,  // Wind übernehmen
                35f,                      // ~35 Blätter/Sekunde
                SEED ^ 0xDEAD_BEEFL);

        ParticleSystem particleSystem = new ParticleSystem(leafEmitter, POOL_SIZE);

        // ---- FFrame ------------------------------------------------------
        FFrame frame = new FFrame("Particles Demo — RayPhong Herbstwald");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x0A, 0x10, 0x1A));
        frame.setLogoType(FIconType.CAT);

        // ---- Viewport + Partikelsystem -----------------------------------
        ForestViewport viewport = new ForestViewport(terrain, trees, wind);
        viewport.setParticleSystem(particleSystem);

        // ---- Info-Leiste oben -------------------------------------------
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topBar.setBackground(new Color(0x12, 0x1E, 0x30));
        topBar.add(styledLabel("Effekt:", topBar.getBackground()));

        String[] modes = { "Blätter", "Kein Effekt" };
        JComboBox<String> combo = new JComboBox<>(modes);
        combo.setBackground(new Color(0x1A, 0x2C, 0x44));
        combo.setForeground(new Color(0xCC, 0xDD, 0xFF));
        combo.addActionListener(e -> {
            int sel = combo.getSelectedIndex();
            if (sel == 0) {
                viewport.setParticleSystem(particleSystem);
            } else {
                viewport.setParticleSystem(null);
            }
        });
        topBar.add(combo);

        frame.getComponentPane().add(topBar,    BorderLayout.NORTH);
        frame.getComponentPane().add(viewport,  BorderLayout.CENTER);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ---- Swing-Hilfsmethoden ---------------------------------------------

    private static JLabel styledLabel(String text, Color bg) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0xAA, 0xBB, 0xDD));
        l.setBackground(bg);
        return l;
    }
}
