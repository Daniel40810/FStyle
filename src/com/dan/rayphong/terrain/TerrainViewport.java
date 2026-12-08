package com.dan.rayphong.terrain;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.weather.FogParams;
import com.dan.rayphong.weather.FogRenderer;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

/**
 * <b>TerrainViewport</b> &mdash; interaktives 3-D-Viewport f&uuml;r Heightmap-Terrain
 * mit h&ouml;hen-/neigungsabh&auml;ngigem Shading.
 *
 * <h3>Render-Reihenfolge</h3>
 * <ol>
 *   <li>Himmel-Gradient</li>
 *   <li>Terrain (TerrainShader)</li>
 *   <li>Nebel-Pass (optional)</li>
 * </ol>
 *
 * <h3>Interaktion</h3>
 * <ul>
 *   <li>Linke Maustaste + Ziehen &rarr; Kamera-Orbit</li>
 *   <li>Mausrad &rarr; Zoom</li>
 * </ul>
 *
 * <p>Architektur und Threading-Modell sind identisch mit
 * {@link com.dan.rayphong.grass.GrassViewport}:
 * EDT-Timer f&uuml;r Animation/Interaction, separater Render-Thread f&uuml;r die
 * CPU-intensive Rasterisierung, Double-Buffering &uuml;ber {@code frontBuffer}.</p>
 *
 * @author com.dan
 */
public final class TerrainViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera
    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene
    private volatile Mesh          terrainMesh;
    private volatile HeightMap     heightMap;
    private volatile MaterialZone  materialZone;
    private volatile FogParams     fogParams;

    // ---- Himmelfarben ----
    private volatile Color skyTop = new Color(0x28, 0x50, 0x90);
    private volatile Color skyBot = new Color(0x88, 0xAA, 0xCC);

    // ---------------------------------------------------------------- Render-Loop
    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private float timeSeconds = 0f;
    private int   lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot
    private static final class Snapshot {
        final Mesh         mesh;
        final HeightMap    hm;
        final MaterialZone mz;
        final FogParams    fog;
        final Camera       cam;
        final Color        skyTop, skyBot;
        final int          width, height;

        Snapshot(Mesh mesh, HeightMap hm, MaterialZone mz, FogParams fog,
                 Camera cam, Color skyTop, Color skyBot, int w, int h) {
            this.mesh   = mesh;
            this.hm     = hm;
            this.mz     = mz;
            this.fog    = fog;
            this.cam    = cam;
            this.skyTop = skyTop;
            this.skyBot = skyBot;
            this.width  = w;
            this.height = h;
        }
    }

    // ================================================================ Konstruktoren

    /**
     * Vollst&auml;ndiger Konstruktor.
     *
     * @param terrainMesh  Terrain-Dreiecksnetz
     * @param heightMap    Heightmap (f&uuml;r Shader-Abfragen)
     * @param materialZone Materialzonen-Definition
     * @param fog          optionale Nebel-Parameter ({@code null} = kein Nebel)
     */
    public TerrainViewport(Mesh terrainMesh, HeightMap heightMap,
                           MaterialZone materialZone, FogParams fog) {
        this.terrainMesh  = terrainMesh;
        this.heightMap    = heightMap;
        this.materialZone = materialZone;
        this.fogParams    = fog;

        // ---- Kamera ----
        camera.setPitch(28f);
        camera.setYaw(35f);
        camera.setDistance(40f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x0D, 0x14, 0x20));
        setPreferredSize(new java.awt.Dimension(1000, 650));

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
                float p   = camera.getPitchRadians() + dy * 0.01f;
                float lim = (float) Math.toRadians(80);
                camera.setPitchRadians(Math.max(-lim, Math.min(lim, p)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float d = camera.getDistance() + e.getWheelRotation() * 1.2f;
                camera.setDistance(Math.max(8f, Math.min(120f, d)));
                markDirty();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { markDirty(); }
        });

        // ---- 16ms-Timer (langsame Auto-Rotation) ----
        Timer animTimer = new Timer(16, e -> {
            timeSeconds += 0.016f;
            // Langsame Auto-Rotation fuer Panorama-Effekt
            camera.setYawRadians(camera.getYawRadians() + 0.001f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread rt = new Thread(this::renderLoop, "Terrain-Render");
        rt.setDaemon(true);
        rt.start();
    }

    /** Konstruktor ohne Nebel. */
    public TerrainViewport(Mesh terrainMesh, HeightMap heightMap,
                           MaterialZone materialZone) {
        this(terrainMesh, heightMap, materialZone, null);
    }

    // ================================================================ API

    /**
     * Tauscht Terrain-Mesh, Heightmap und Materialzone aus.
     * Thread-sicher; kann jederzeit aufgerufen werden.
     */
    public void setTerrain(Mesh mesh, HeightMap hm, MaterialZone mz) {
        this.terrainMesh  = mesh;
        this.heightMap    = hm;
        this.materialZone = mz;
        markDirty();
    }

    /** Setzt die Himmelfarben. */
    public void setSkyColors(Color top, Color bottom) {
        this.skyTop = top;
        this.skyBot = bottom;
        markDirty();
    }

    /** Setzt die Nebel-Parameter ({@code null} = kein Nebel). */
    public void setFog(FogParams fog) {
        this.fogParams = fog;
        markDirty();
    }

    // ================================================================ Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        Snapshot snap = new Snapshot(terrainMesh, heightMap, materialZone,
                                     fogParams, snapCam, skyTop, skyBot, w, h);

        synchronized (this) {
            pendingSnapshot = snap;
            dirty = true;
            notifyAll();
        }
    }

    public void dispose() {
        running = false;
        synchronized (this) { notifyAll(); }
    }

    // ================================================================ Render-Thread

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

    // ================================================================ Haupt-Render

    private BufferedImage renderSnapshot(Snapshot snap) {
        final int W = snap.width;
        final int H = snap.height;

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);

        // 1. Himmel-Gradient
        Graphics2D g2 = img.createGraphics();
        g2.setPaint(new GradientPaint(0, 0, snap.skyTop, 0, H, snap.skyBot));
        g2.fillRect(0, 0, W, H);
        g2.dispose();

        // Z-Buffer
        float[] zBuf = new float[W * H];
        Arrays.fill(zBuf, Float.POSITIVE_INFINITY);

        Camera cam  = snap.cam;
        Mat4   view = cam.getView();
        Mat4   proj = cam.getProjection();
        Vec3   eye  = cam.getPosition();

        // Lichter: warme Sonne + kuehles Fuelllicht
        PointLight sun  = new PointLight(new Vec3(15f, 25f, 12f),
                new Color(0xFF, 0xEE, 0xCC), 4.0f);
        PointLight fill = new PointLight(new Vec3(-10f, 12f, -8f),
                new Color(0x88, 0xAA, 0xFF), 1.2f);
        List<PointLight> lights = Arrays.asList(sun, fill);

        Color ambientColor = new Color(0x12, 0x1A, 0x26);
        float ambientI     = 0.30f;

        // 2. Terrain rendern
        if (snap.mesh != null && snap.hm != null && snap.mz != null) {
            TerrainShader shader = new TerrainShader(
                snap.hm, snap.mz, eye, lights, ambientColor, ambientI);
            Rasterizer.render(snap.mesh, Mat4.identity(), view, proj,
                              img, zBuf, shader);
        }

        // 3. Nebel (optional)
        if (snap.fog != null) {
            FogRenderer.apply(img, zBuf, snap.fog, cam.getNear(), cam.getFar());
        }

        return img;
    }

    // ================================================================ Swing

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

    // ================================================================ Hilfsmethoden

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
}
