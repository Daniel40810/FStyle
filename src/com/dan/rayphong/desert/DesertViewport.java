package com.dan.rayphong.desert;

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
 * <b>DesertViewport</b> — interaktives 3D-W&uuml;sten-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + D&uuml;nen mit dem {@link DesertShader} (steilheitsbasiert,
 * Wind-Rippel, Sonnen-/Schattenseite) und goldenem W&uuml;sten-Dunst.
 * Die Kamera ist auf Panorama-Entfernung, wie bei Bergen.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.mountain.MountainViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class DesertViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh             terrain;
    private volatile List<PlacedDune> dunes;

    // ---- Lichter ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    /** Sonnenrichtung (normiert) f&uuml;r den DesertShader. */
    private final Vec3 sunDirection;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Dunst ----
    private volatile FogParams hazeParams;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x42, 0x62, 0x90);
    private volatile Color skyBottom = new Color(0xD8, 0xBC, 0x88);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedDune[]      dunes;
        final Camera            cam;
        final FogParams         haze;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedDune[] dunes, Camera cam,
                 FogParams haze, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.dunes     = dunes;
            this.cam       = cam;
            this.haze      = haze;
            this.skyTop    = skyTop;
            this.skyBottom = skyBottom;
            this.width     = width;
            this.height    = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain Statischer Terrain-Mesh (Sandboden)
     * @param dunes   Platzierte D&uuml;nen aus {@link DesertFactory}
     */
    public DesertViewport(Mesh terrain, List<PlacedDune> dunes) {
        this.terrain = terrain;
        this.dunes   = dunes;

        // ---- Kamera (Panorama f&uuml;r weite W&uuml;ste) ----
        camera.setPitch(15f);
        camera.setYaw(25f);
        camera.setDistance(40f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(52f);
        camera.setFar(600f);

        // ---- Lichter (starke Sonne, hei&szlig;er Himmel) ----
        sunLight  = new PointLight(new Vec3(25f, 45f, 15f),
                new Color(0xFF, 0xF4, 0xD0), 7.0f);
        fillLight = new PointLight(new Vec3(-12f, 15f, -20f),
                new Color(0x90, 0x80, 0x60), 1.5f);

        // Sonnenrichtung (von Fl&auml;che zur Sonne)
        sunDirection = new Vec3(25f, 45f, 15f).normalize();

        ambientColor     = new Color(0x28, 0x20, 0x14);
        ambientIntensity = 0.32f;

        // ---- Terrain-Material (Wüstenboden) ----
        terrainMat = new PhongMaterial(
                new Color(0xB0, 0x96, 0x6C),   // Sand-Beige
                Color.WHITE,
                0.18f, 0.78f, 0.04f, 6f);

        // ---- W&uuml;sten-Dunst (goldener Haze) ----
        hazeParams = new FogParams(new Color(0xC8, 0xB0, 0x88), 0.005f, 10f, 350f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x14, 0x10, 0x0A));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.5f;
                camera.setDistance(Math.max(10f, Math.min(100f, newDist)));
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
            camera.setYawRadians(camera.getYawRadians() + 0.0006f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Desert-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die D&uuml;nen-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setDunes(List<PlacedDune> dunes) {
        this.dunes = dunes;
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

    public void setHaze(FogParams haze) {
        this.hazeParams = haze;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedDune[] duneArr = dunes.toArray(new PlacedDune[0]);

        Snapshot snap = new Snapshot(terrain, duneArr, snapCam,
                hazeParams, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (W&uuml;stenhimmel: blau oben, gold/beige unten)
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

        // ---- Terrain (Sandboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- D&uuml;nen (mit DesertShader) ----
        for (PlacedDune dune : snap.dunes) {
            float baseY = dune.position.y;
            float duneH = dune.duneMesh.actualHeight * dune.scale;

            DesertShader shader = new DesertShader(
                    dune.type, baseY, duneH,
                    sunDirection,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    dune.duneMesh.mesh,
                    dune.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- W&uuml;sten-Dunst ----
        if (snap.haze != null) {
            FogRenderer.apply(img, zBuf, snap.haze, cam.getNear(), cam.getFar());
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
