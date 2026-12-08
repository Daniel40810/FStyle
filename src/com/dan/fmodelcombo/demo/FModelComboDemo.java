package com.dan.fmodelcombo.demo;

import com.dan.fbutton.FButton;
import com.dan.fframe.FFrame;
import com.dan.fmodelcombo.FModelComboBox;
import com.dan.fmodelcombo.FModelEntry;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.ObjLoader;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * FModelComboDemo &mdash; zeigt {@link FModelComboBox} in einer {@link FFrame}-Demo:
 * links die Combo mit Live-Thumbnails (spinnt bei geoeffnetem Popup), rechts ein grosses
 * Vorschau-Panel, das das jeweils ausgewaehlte Modell frei rotiert anzeigt.
 *
 * <p>Demos gehoeren laut f-style-swing-Skill NICHT ins Bibliotheks-JAR &mdash; diese Klasse
 * dient nur der Kompilier-Verifikation und als lauffaehiges Beispiel.</p>
 *
 * <p>Ohne eigene Blender-OBJ-Dateien im Projektordner erzeugt die Demo drei einfache
 * Platzhalter-Meshes ({@link MeshFactory}) als temporaere .obj-Dateien &mdash; sobald echte
 * Blender-Exporte vorliegen, {@link FModelComboBox#addModel(String, String)} einfach mit
 * deren Pfad aufrufen.</p>
 *
 * @author com.dan
 */
public final class FModelComboDemo {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FModelComboDemo::show);
    }

    private static void show() {
        FFrame frame = new FFrame("FModelComboBox — Blender-OBJ Vorschau");
        frame.setPreferredFrameSize(new Dimension(760, 480));

        JPanel root = frame.getComponentPane();
        root.setLayout(new BorderLayout(16, 16));
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // ---- links: Combo + Buttons -----------------------------------------------------
        JPanel west = new JPanel();
        west.setOpaque(false);
        west.setLayout(new javax.swing.BoxLayout(west, javax.swing.BoxLayout.Y_AXIS));

        JLabel caption = new JLabel("Modell wählen (Popup zeigt Live-Vorschau):");
        caption.setForeground(new Color(0xE8, 0xF2, 0xFF));
        caption.setAlignmentX(0.5f);
        west.add(caption);
        west.add(javax.swing.Box.createVerticalStrut(10));

        FModelComboBox combo = new FModelComboBox();
        combo.setAlignmentX(0.5f);
        west.add(combo);
        west.add(javax.swing.Box.createVerticalStrut(16));

        PreviewPanel preview = new PreviewPanel();
        preview.setPreferredSize(new Dimension(420, 420));

        combo.addActionListener(e -> preview.setEntry(combo.getSelectedEntry()));

        FButton reloadBtn = new FButton("Vorschau neu laden");
        reloadBtn.setAlignmentX(0.5f);
        reloadBtn.addActionListener(e -> preview.setEntry(combo.getSelectedEntry()));
        west.add(reloadBtn);

        root.add(west, BorderLayout.WEST);
        root.add(preview, BorderLayout.CENTER);

        // ---- Beispiel-Modelle: falls im Projekt noch keine echten Blender-Exporte liegen,
        // werden hier drei einfache Platzhalter-OBJs erzeugt (Kugel/Wuerfel/Torus).
        try {
            for (File f : createPlaceholderObjFiles()) {
                combo.addModel(niceName(f), f.getAbsolutePath());
            }
        } catch (IOException ex) {
            System.err.println("Platzhalter-OBJs konnten nicht erzeugt werden: " + ex.getMessage());
        }

        frame.setVisible(true);
    }

    private static String niceName(File f) {
        String n = f.getName();
        return n.endsWith(".obj") ? n.substring(0, n.length() - 4) : n;
    }

    /**
     * Erzeugt Kugel/Wuerfel/Torus als temporaere .obj-Dateien, damit die Demo auch ohne
     * mitgelieferte Blender-Exporte sofort etwas zum Anschauen hat.
     */
    private static List<File> createPlaceholderObjFiles() throws IOException {
        File dir = new File(System.getProperty("java.io.tmpdir"), "fmodelcombo-demo");
        dir.mkdirs();

        List<File> files = new ArrayList<>();
        files.add(writeObj(new File(dir, "kugel.obj"), MeshFactory.sphere(1f, 24, 16)));
        files.add(writeObj(new File(dir, "wuerfel.obj"), MeshFactory.cube(1.4f)));
        files.add(writeObj(new File(dir, "torus.obj"), MeshFactory.torus(1f, 0.4f, 24, 16)));
        return files;
    }

    private static File writeObj(File file, Mesh mesh) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Vec3 p : mesh.positions) {
            sb.append("v ").append(p.x).append(' ').append(p.y).append(' ').append(p.z).append('\n');
        }
        for (Vec3 n : mesh.normals) {
            sb.append("vn ").append(n.x).append(' ').append(n.y).append(' ').append(n.z).append('\n');
        }
        int[] f = mesh.faces;
        for (int i = 0; i < f.length; i += 3) {
            int a = f[i] + 1, b = f[i + 1] + 1, c = f[i + 2] + 1;
            sb.append("f ").append(a).append("//").append(a).append(' ')
                    .append(b).append("//").append(b).append(' ')
                    .append(c).append("//").append(c).append('\n');
        }
        try (java.io.FileWriter w = new java.io.FileWriter(file)) {
            w.write(sb.toString());
        }
        return file;
    }

    /** Rechtes Panel: rendert das gewaehlte Modell frei drehend (eigener 16ms-Timer). */
    private static final class PreviewPanel extends JPanel {
        private volatile Mesh mesh;
        private float angle = 0f;
        private final Timer timer;

        PreviewPanel() {
            setOpaque(true);
            setBackground(new Color(0x12, 0x14, 0x1E));
            timer = new Timer(16, e -> {
                if (mesh != null) {
                    angle += 0.01f;
                    repaint();
                }
            });
            timer.start();
        }

        void setEntry(FModelEntry entry) {
            mesh = null;
            if (entry == null || entry.getObjPath() == null) {
                repaint();
                return;
            }
            new javax.swing.SwingWorker<Mesh, Void>() {
                @Override
                protected Mesh doInBackground() throws Exception {
                    try (java.io.FileInputStream in = new java.io.FileInputStream(entry.getObjPath())) {
                        return ObjLoader.load(in);
                    }
                }

                @Override
                protected void done() {
                    try {
                        mesh = get();
                        repaint();
                    } catch (Exception ignored) {
                        // Datei fehlt/kaputt — Panel bleibt leer.
                    }
                }
            }.execute();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Mesh m = mesh;
            if (m == null) {
                return;
            }
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            float[] zBuffer = new float[w * h];
            Rasterizer.clearZBuffer(zBuffer);

            com.dan.rayphong.Camera camera = new com.dan.rayphong.Camera();
            camera.setYaw(0f);
            camera.setPitch(14f);
            camera.setDistance(4.5f);
            camera.update(w, h);

            Mat4 model = Mat4.rotationY(angle);
            List<PointLight> lights = Arrays.asList(
                    new PointLight(new Vec3(4, 5, 4), Color.WHITE, 1.4f),
                    new PointLight(new Vec3(-4, 2, -3), new Color(0x00, 0xB5, 0xAD), 0.6f));
            PhongMaterial material = PhongMaterial.standard(new Color(0x9C, 0xCF, 0xCB));
            PhongShader shader = new PhongShader(material, camera.getPosition(), lights,
                    new Color(0x30, 0x38, 0x48), 0.35f);
            Rasterizer.render(m, model, camera.getView(), camera.getProjection(), img, zBuffer, shader);

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(img, 0, 0, null);
            g2.dispose();
        }
    }
}
