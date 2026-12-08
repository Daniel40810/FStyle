package com.dan.rayphong.demo;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.lod.LodMesh;
import com.dan.rayphong.lod.LodMeshBuilder;
import com.dan.rayphong.lod.LodObject;
import com.dan.rayphong.lod.LodViewport;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * <b>LodDemo</b> — Szene mit ~60 Kugeln verschiedener Radien und Materialien,
 * die das Level-of-Detail-System demonstrieren.
 *
 * <p>Jede Kugel ist ein {@link LodObject} mit vier Detailstufen
 * (512 / 128 / 32 / 8 Dreiecke), erzeugt via {@link LodMeshBuilder#createSphereLodMesh}.
 * Die Stufenwechsel werden durch das LOD-Debug-Overlay visualisiert: farbige Dots
 * auf jedem Objekt zeigen die aktive Stufe (grün / gelb / orange / rot).</p>
 *
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>LOD-Skala-Slider → Stufengrenzen strecken / stauchen</li>
 *   <li>Overlay-Checkbox → Debug-Overlay ein/aus</li>
 * </ul>
 *
 * @author com.dan
 */
public final class LodDemo {

    // ---- Szene -----------------------------------------------------------
    private static final int   OBJ_COUNT    = 60;
    private static final float AREA_SIZE    = 40f;
    private static final long  SEED         = 0xA1B2_C3D4L;

    // ---- Terrain ---------------------------------------------------------
    private static final int   TERRAIN_RES  = 40;
    private static final float TERRAIN_HALF = AREA_SIZE * 0.65f;

    // ---- Materialpalette -------------------------------------------------
    private static final PhongMaterial[] MATERIALS = {
        new PhongMaterial(new Color(0xCC, 0x44, 0x22), Color.WHITE,
                          0.15f, 0.75f, 0.35f, 32f),   // Ziegel-Rot
        new PhongMaterial(new Color(0x22, 0x66, 0xCC), Color.WHITE,
                          0.15f, 0.75f, 0.40f, 48f),   // Kobalt-Blau
        new PhongMaterial(new Color(0x22, 0xAA, 0x44), Color.WHITE,
                          0.15f, 0.75f, 0.15f, 16f),   // Gras-Grün
        new PhongMaterial(new Color(0xCC, 0xAA, 0x22), Color.WHITE,
                          0.15f, 0.75f, 0.50f, 64f),   // Gold
        new PhongMaterial(new Color(0x88, 0x22, 0xCC), Color.WHITE,
                          0.15f, 0.75f, 0.35f, 32f),   // Violett
        new PhongMaterial(new Color(0xCC, 0x88, 0x22), Color.WHITE,
                          0.15f, 0.75f, 0.25f, 20f),   // Bronze
    };

    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LodDemo::show);
    }

    private static void show() {

        // ---- Terrain + LOD-Objekte ------------------------------------------
        Mesh           terrain = ForestDemo.buildTerrain(TERRAIN_RES, TERRAIN_HALF);
        List<LodObject> objects = buildObjects(OBJ_COUNT, AREA_SIZE, SEED);

        // ---- Viewport --------------------------------------------------------
        LodViewport viewport = new LodViewport(terrain, objects);

        // ---- FFrame ----------------------------------------------------------
        FFrame frame = new FFrame("LOD Demo — RayPhong Level of Detail");
        frame.setPreferredFrameSize(new Dimension(1100, 700));
        frame.setComponentPaneColor(new Color(0x10, 0x12, 0x1A));
        frame.setLogoType(FIconType.CAT);

        // ---- Steuerleiste ----------------------------------------------------
        JPanel topBar = buildTopBar(viewport);

        frame.getComponentPane().add(topBar,   BorderLayout.NORTH);
        frame.getComponentPane().add(viewport, BorderLayout.CENTER);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // -----------------------------------------------------------------------
    // Objekt-Erzeugung
    // -----------------------------------------------------------------------

    /**
     * Streut {@code count} Kugeln zufälliger Radien (0.5–2.5 m) im Bereich
     * ±{@code areaHalf} auf dem Terrain aus.
     */
    private static List<LodObject> buildObjects(int count, float areaSize, long seed) {
        Random          rng  = new Random(seed);
        List<LodObject> list = new ArrayList<LodObject>(count);
        float half = areaSize * 0.5f - 2.5f;

        for (int i = 0; i < count; i++) {
            float radius = 0.5f + rng.nextFloat() * 2.0f;               // 0.5 – 2.5 m
            float x      = (rng.nextFloat() * 2f - 1f) * half;
            float z      = (rng.nextFloat() * 2f - 1f) * half;
            float y      = terrainH(x, z) + radius;                     // liegt auf Terrain

            LodMesh       lodMesh = LodMeshBuilder.createSphereLodMesh(radius);
            Vec3          center  = new Vec3(x, y, z);
            Mat4          model   = Mat4.translation(x, y, z);           // nur Translation
            PhongMaterial mat     = MATERIALS[i % MATERIALS.length];

            list.add(new LodObject(lodMesh, model, center, mat));
        }
        return list;
    }

    /**
     * Approximierte Terrainhöhe — identisch zur Formel in {@link ForestDemo}.
     */
    private static float terrainH(float x, float z) {
        return (float)(
                Math.sin(x * 0.28) * Math.cos(z * 0.22) * 1.4
              + Math.sin(x * 0.13 - z * 0.17) * 0.7
              + Math.cos(x * 0.09 + z * 0.11) * 0.5);
    }

    // -----------------------------------------------------------------------
    // Steuerleiste
    // -----------------------------------------------------------------------

    private static JPanel buildTopBar(LodViewport viewport) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBackground(new Color(0x14, 0x16, 0x22));

        // ---- LOD-Skala-Slider -----------------------------------------------
        bar.add(label("LOD-Skala:"));

        final JLabel scaleDisplay = new JLabel("1.00×");
        scaleDisplay.setForeground(new Color(0xAA, 0xCC, 0xFF));

        JSlider lodSlider = new JSlider(10, 300, 100);  // 0.1× – 3.0×, Standard 1.0×
        lodSlider.setBackground(bar.getBackground());
        lodSlider.setForeground(new Color(0xAA, 0xCC, 0xFF));
        lodSlider.setPreferredSize(new Dimension(180, 24));

        lodSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                float scale = lodSlider.getValue() / 100f;
                viewport.setLodScale(scale);
                scaleDisplay.setText(String.format("%.2f×", scale));
            }
        });

        bar.add(lodSlider);
        bar.add(scaleDisplay);
        bar.add(label("   |   "));

        // ---- Overlay-Checkbox -----------------------------------------------
        JCheckBox overlayCB = new JCheckBox("LOD-Overlay", true);
        overlayCB.setBackground(bar.getBackground());
        overlayCB.setForeground(new Color(0xAA, 0xCC, 0xFF));
        overlayCB.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                viewport.setShowOverlay(overlayCB.isSelected());
            }
        });
        bar.add(overlayCB);
        bar.add(label("   |   Maus: Kamera · Rad: Zoom"));

        return bar;
    }

    // -----------------------------------------------------------------------
    // Swing-Hilfsmethoden
    // -----------------------------------------------------------------------

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(0x88, 0x99, 0xBB));
        return l;
    }
}
