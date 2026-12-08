package com.dan.rayphong.mountain;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.weather.FogParams;
import com.dan.rayphong.weather.FogRenderer;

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
 * <b>MountainViewport</b> — interaktives 3D-Bergpanel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Berge mit dem {@link MountainShader} (h&ouml;henzonenbasiert)
 * und optionalem Nebel. Die Kamera ist weiter entfernt als bei Felsen, um die
 * Gr&ouml;&szlig;e der Berge einzufangen. Langsame Auto-Rotation.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.rock.RockViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class MountainViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh                terrain;
    private volatile List<PlacedMountain> mountains;

    // ---- Lichter ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Nebel ----
    private volatile FogParams fogParams;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x24, 0x44, 0x70);
    private volatile Color skyBottom = new Color(0x80, 0x98, 0x6A);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh               terrain;
        final PlacedMountain[]   mountains;
        final Camera             cam;
        final FogParams          fog;
        final Color              skyTop, skyBottom;
        final int                width, height;

        Snapshot(Mesh terrain, PlacedMountain[] mountains, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.mountains = mountains;
            this.cam       = cam;
            this.fog       = fog;
            this.skyTop    = skyTop;
            this.skyBottom = skyBottom;
            this.width     = width;
            this.height    = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain   Statischer Terrain-Mesh (Boden)
     * @param mountains Platzierte Berge aus {@link MountainFactory}
     */
    public MountainViewport(Mesh terrain, List<PlacedMountain> mountains) {
        this.terrain   = terrain;
        this.mountains = mountains;

        // ---- Kamera (weiter weg f&uuml;r Panorama) ----
        camera.setPitch(12f);
        camera.setYaw(30f);
        camera.setDistance(55f);
        camera.setTarget(new Vec3(0, 4f, 0));
        camera.setFovY(50f);
        camera.setFar(800f);

        // ---- Lichter ----
        sunLight  = new PointLight(new Vec3(30f, 50f, 20f), new Color(0xFF, 0xF2, 0xD8), 6.0f);
        fillLight = new PointLight(new Vec3(-15f, 20f, -25f), new Color(0x70, 0x88, 0xBB), 2.0f);

        ambientColor     = new Color(0x18, 0x20, 0x2C);
        ambientIntensity = 0.28f;

        // ---- Terrain-Material ----
        terrainMat = new PhongMaterial(
                new Color(0x3A, 0x56, 0x28),   // Wiesengr&uuml;n
                Color.WHITE,
                0.20f, 0.78f, 0.04f, 6f);

        // ---- Nebel (Tiefennebel f&uuml;r Bergpanorama) ----
        fogParams = new FogParams(new Color(0x90, 0x9A, 0xAA), 0.004f, 15f, 400f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x0C, 0x14, 0x22));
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
                camera.setYawRadians(camera.getYawRadians() - dx * 0.008f);
                float newPitch = camera.getPitchRadians() + dy * 0.008f;
                float limit = (float) Math.toRadians(80);
                camera.setPitchRadians(Math.max(-limit, Math.min(limit, newPitch)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float newDist = camera.getDistance() + e.getWheelRotation() * 2.0f;
                camera.setDistance(Math.max(15f, Math.min(120f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — langsame Auto-Rotation ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0008f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Mountain-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Berg-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setMountains(List<PlacedMountain> mountains) {
        this.mountains = mountains;
        markDirty();
    }

    public void setTerrain(Mesh terrain) {
        this.terrain = terrain;
        markDirty();
    }

    public void setSkyColors(Color top, Color bottom) {
        this.skyTop    = top;
        this.skyBottom = bottom;
        markDirty();
    }

    public void setFog(FogParams fog) {
        this.fogParams = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedMountain[] mtArr = mountains.toArray(new PlacedMountain[0]);

        Snapshot snap = new Snapshot(terrain, mtArr, snapCam,
                fogParams, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient
        Graphics2D g2bg = img.createGraphics();
        g2bg.setPaint(new java.awt.GradientPaint(
                0, 0,            snap.skyTop,
                0, snap.height,  snap.skyBottom));
        g2bg.fillRect(0, 0, snap.width, snap.height);
        g2bg.dispose();

        float[] zBuf = new float[snap.width * snap.height];
        Arrays.fill(zBuf, Float.POSITIVE_INFINITY);

        Camera cam  = snap.cam;
        Mat4   view = cam.getView();
        Mat4   proj = cam.getProjection();
        Vec3   eye  = cam.getPosition();

        java.util.List<PointLight> lights = java.util.Arrays.asList(sunLight, fillLight);

        // ---- Terrain ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Berge (mit MountainShader) ----
        for (PlacedMountain mt : snap.mountains) {
            // Peak-Y: Basis-Y + skalierte Mesh-H&ouml;he
            float baseY = mt.position.y;
            float peakY = baseY + mt.mountainMesh.actualHeight * mt.scale;

            MountainShader shader = new MountainShader(
                    mt.type, baseY, peakY,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    mt.mountainMesh.mesh,
                    mt.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Nebel ----
        if (snap.fog != null) {
            FogRenderer.apply(img, zBuf, snap.fog, cam.getNear(), cam.getFar());
        }

        return img;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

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
