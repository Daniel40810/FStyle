package com.dan.rayphong.forest;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.particles.ParticleSystem;
import com.dan.rayphong.particles.ParticlesRenderer;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

/**
 * <b>ForestViewport</b> — animiertes 3D-Waldpanel für den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Bäume mit Phong-Beleuchtung (Sonne + Füll-Licht) in einem
 * eigenen Hintergrund-Thread. Der 16ms-EDT-Timer treibt die Wind-Zeit-Variable
 * ({@link #timeSeconds}) und löst per {@code markDirty()} einen Neu-Render aus,
 * ohne den EDT zu blockieren (gleiche Architektur wie {@code RayPhongViewport}).</p>
 *
 * <h3>Interaktion</h3>
 * <ul>
 *   <li>Linke Maustaste ziehen → Kamera-Orbit (Yaw + Pitch)</li>
 *   <li>Mausrad → Zoom (Distanz)</li>
 * </ul>
 *
 * <h3>Verwendung</h3>
 * <pre>
 *   ForestViewport vp = new ForestViewport(terrain, trees, wind);
 *   fframe.getComponentPane().add(vp, BorderLayout.CENTER);
 * </pre>
 *
 * @author com.dan
 */
public final class ForestViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private final Mesh          terrain;
    private final List<PlacedTree> trees;
    private final WindField      wind;
    private volatile ParticleSystem particleSystem;

    // ---- Licht-Setup (Sonne + Füll-Licht) ----------------------------------
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Materialien -------------------------------------------------------
    private final PhongMaterial terrainMat;
    private final PhongMaterial barkMat;    // Stamm aller Baumtypen
    // Kronenmaterial wird pro Baum aus TreeType.crownColor erzeugt

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    /** Globale Wind-Zeit (EDT-gebunden, wird vom Timer hochgezählt). */
    private float timeSeconds = 0f;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot (unveränderlich)

    /** Unveränderliche Momentaufnahme für den Render-Thread. */
    private static final class Snapshot {
        final Mesh          terrain;
        final Mesh[]        animatedTrees;
        final PlacedTree[]  placedTrees;
        final ParticleSystem particleSystem;
        final Camera        cam;       // geklonte Kameradaten
        final int           width, height;

        Snapshot(Mesh terrain, Mesh[] animatedTrees, PlacedTree[] placedTrees,
                 ParticleSystem particleSystem, Camera cam, int width, int height) {
            this.terrain       = terrain;
            this.animatedTrees = animatedTrees;
            this.placedTrees   = placedTrees;
            this.particleSystem = particleSystem;
            this.cam           = cam;
            this.width         = width;
            this.height        = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain  Statischer Terrain-Mesh (Ruhelage, wird nie animiert)
     * @param trees    Platzierte Bäume aus {@link ForestFactory}
     * @param wind     Wind-Feld
     */
    public ForestViewport(Mesh terrain, List<PlacedTree> trees, WindField wind) {
        this.terrain = terrain;
        this.trees   = trees;
        this.wind    = wind;

        // ---- Kamera-Startposition -----------------------------------------
        camera.setPitch(22f);
        camera.setYaw(30f);
        camera.setDistance(28f);
        camera.setTarget(new Vec3(0, 1.5f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Lichter (Sonne + blaues Füll-Licht) -------------------------
        sunLight  = new PointLight(new Vec3(12f, 22f, 10f), new Color(0xFF, 0xEE, 0xCC), 5.5f);
        fillLight = new PointLight(new Vec3(-8f, 10f, -6f), new Color(0x88, 0xAA, 0xFF), 1.8f);

        ambientColor     = new Color(0x10, 0x18, 0x24);
        ambientIntensity = 0.35f;

        // ---- Terrain-Material (Gras) --------------------------------------
        terrainMat = new PhongMaterial(
                new Color(0x2A, 0x5C, 0x20),   // dunkelgrün
                Color.WHITE,
                0.20f, 0.75f, 0.05f, 8f);

        // ---- Rinden-Material (generisch) ---------------------------------
        barkMat = new PhongMaterial(
                new Color(0x40, 0x22, 0x0C),
                Color.WHITE,
                0.12f, 0.70f, 0.04f, 6f);

        // ---- Swing-Setup -------------------------------------------------
        setOpaque(true);
        setBackground(new Color(0x0E, 0x16, 0x26));
        setPreferredSize(new java.awt.Dimension(900, 600));

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                lastMouseX = e.getX();
                lastMouseY = e.getY();
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                camera.setYawRadians(camera.getYawRadians() - dx * 0.01f);
                float newPitch = camera.getPitchRadians() + dy * 0.01f;
                float limit = (float) Math.toRadians(80);
                camera.setPitchRadians(Math.max(-limit, Math.min(limit, newPitch)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float newDist = camera.getDistance() + e.getWheelRotation() * 0.8f;
                camera.setDistance(Math.max(5f, Math.min(80f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16ms-Animations-Timer (EDT) ----------------------------------
        Timer animTimer = new Timer(16, e -> {
            timeSeconds += 0.016f;
            ParticleSystem system = particleSystem;
            if (system != null) {
                system.update(0.016f, timeSeconds);
            }
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ------------------------------------------------
        Thread renderThread = new Thread(this::renderLoop, "Forest-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    /**
     * Muss auf dem EDT aufgerufen werden. Zieht Momentaufnahme (animierte Bäume
     * + Kamera-Zustand) und übergibt sie dem Render-Thread.
     */
    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        // Bäume für diesen Frame animieren (schnell, O(Vertices))
        Mesh[]       animated = ForestAnimator.animateAll(trees, wind, timeSeconds);
        PlacedTree[] placed   = trees.toArray(new PlacedTree[0]);

        // Kamera-Snapshot (neue Instanz mit gleichen Parametern)
        Camera snapCam = cloneCamera(camera, w, h);

        Snapshot snap = new Snapshot(terrain, animated, placed, particleSystem, snapCam, w, h);
        synchronized (this) {
            pendingSnapshot = snap;
            dirty = true;
            notifyAll();
        }
    }

    /**
     * Sets the optional particle effect. Must be called on the EDT.
     * Passing {@code null} disables particle rendering without destroying the
     * system, so it can be enabled again from the UI.
     *
     * @param particleSystem particle system to render, or {@code null}
     */
    public void setParticleSystem(ParticleSystem particleSystem) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("setParticleSystem must be called on the EDT");
        }
        this.particleSystem = particleSystem;
        markDirty();
    }

    public void dispose() {
        running = false;
        synchronized (this) { notifyAll(); }
    }

    // ---------------------------------------------------------------- Render-Thread

    private void renderLoop() {
        while (running) {
            Snapshot snap;
            synchronized (this) {
                while (!dirty && running) {
                    try { wait(); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (!running) return;
                dirty = false;
                snap  = pendingSnapshot;
            }
            if (snap == null) continue;

            final BufferedImage img = renderSnapshot(snap);
            SwingUtilities.invokeLater(() -> {
                frontBuffer = img;
                repaint();
            });
        }
    }

    private BufferedImage renderSnapshot(Snapshot snap) {
        BufferedImage img = new BufferedImage(snap.width, snap.height,
                BufferedImage.TYPE_INT_RGB);

        // Hintergrund: Himmel-Gradient
        java.awt.Graphics2D g2bg = img.createGraphics();
        g2bg.setPaint(new java.awt.GradientPaint(
                0, 0,               new Color(0x28, 0x4A, 0x72),
                0, snap.height,     new Color(0x6A, 0x8A, 0x5A)));
        g2bg.fillRect(0, 0, snap.width, snap.height);
        g2bg.dispose();

        float[] zBuf = new float[snap.width * snap.height];
        Arrays.fill(zBuf, Float.POSITIVE_INFINITY);

        Camera  cam  = snap.cam;
        Mat4    view = cam.getView();
        Mat4    proj = cam.getProjection();
        Vec3    eye  = cam.getPosition();

        java.util.List<PointLight> lights = java.util.Arrays.asList(sunLight, fillLight);

        // ---- Terrain rendern --------------------------------------------
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Bäume rendern (pro Baum Stamm + Krone getrennt gefärbt) ----
        for (int i = 0; i < snap.animatedTrees.length; i++) {
            PlacedTree pt    = snap.placedTrees[i];
            Mesh       aMesh = snap.animatedTrees[i];

            // Wir rendern das gesamte kombinierte Mesh mit einem Mittel-Shader.
            // Für subtilere Farbgebung: Stamm und Krone als separate Teile rendern.
            // Hier: Einheitsmaterial aus Krone (dominant sichtbar), Rinde wird ignoriert.
            // → ausreichend für die Wald-Demo; bei Bedarf über zwei getrennte Meshes lösbar.
            PhongMaterial mat = crownMat(pt.type);

            Rasterizer.render(
                    aMesh,
                    pt.modelMatrix,
                    view, proj, img, zBuf,
                    new PhongShader(mat, eye, lights, ambientColor, ambientIntensity));
        }

        // ---- Partikel rendern (über der soliden Geometrie) ---------------
        if (snap.particleSystem != null) {
            ParticlesRenderer.render(
                    snap.particleSystem, eye, view, proj, img, zBuf);
        }

        return img;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private PhongMaterial crownMat(TreeType type) {
        return new PhongMaterial(
                type.crownColor,
                Color.WHITE,
                0.15f,  // ambientK
                0.72f,  // diffuseK
                0.04f,  // specularK (Blätter glänzen kaum)
                8f);
    }

    private static Camera cloneCamera(Camera src, int w, int h) {
        Camera c = new Camera();
        c.setYawRadians(src.getYawRadians());
        c.setPitchRadians(src.getPitchRadians());
        c.setDistance(src.getDistance());
        c.setTarget(src.getTarget());
        c.setFovY(src.getFovY());
        c.setNear(src.getNear());
        c.setFar(src.getFar());
        c.update(w, h);
        return c;
    }

    // ---------------------------------------------------------------- Swing

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        BufferedImage img = frontBuffer;
        if (img == null) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(img, 0, 0, getWidth(), getHeight(), null);
        g2.dispose();
    }
}
