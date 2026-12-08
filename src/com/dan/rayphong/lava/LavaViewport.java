package com.dan.rayphong.lava;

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
 * <b>LavaViewport</b> — interaktives 3D-Vulkanlandschaft-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Lavaformationen mit dem {@link LavaShader}
 * (Glutrisse, Hitze-Emission, Krusten-Textur) und
 * rotem Vulkandunst. Warmes Licht f&uuml;r vulkanische Stimmung.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.snow.SnowViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class LavaViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh             terrain;
    private volatile List<PlacedLava> lavaFormations;

    // ---- Lichter (warmes Vulkanlicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final PointLight glowLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Vulkandunst ----
    private volatile FogParams lavaFog;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x28, 0x14, 0x0A);
    private volatile Color skyBottom = new Color(0x60, 0x30, 0x18);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedLava[]      lava;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedLava[] lava, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.lava      = lava;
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
     * @param terrain        Statischer Terrain-Mesh (Vulkanboden)
     * @param lavaFormations Platzierte Lavaformationen aus {@link LavaFactory}
     */
    public LavaViewport(Mesh terrain, List<PlacedLava> lavaFormations) {
        this.terrain        = terrain;
        this.lavaFormations = lavaFormations;

        // ---- Kamera (Panorama f&uuml;r Vulkanlandschaft) ----
        camera.setPitch(16f);
        camera.setYaw(25f);
        camera.setDistance(38f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(52f);
        camera.setFar(500f);

        // ---- Lichter (warmes Vulkanlicht, r&ouml;tlicher Schein) ----
        sunLight  = new PointLight(new Vec3(18f, 22f, 15f),
                new Color(0xFF, 0xD0, 0x90), 5.0f);
        fillLight = new PointLight(new Vec3(-12f, 10f, -14f),
                new Color(0xA0, 0x60, 0x30), 2.0f);
        glowLight = new PointLight(new Vec3(0f, -2f, 0f),
                new Color(0xFF, 0x40, 0x10), 1.5f);

        ambientColor     = new Color(0x20, 0x10, 0x08);
        ambientIntensity = 0.40f;

        // ---- Terrain-Material (dunkler Vulkanboden, Basalt) ----
        terrainMat = new PhongMaterial(
                new Color(0x2A, 0x22, 0x1C),   // dunkel-braun-grau
                new Color(0x60, 0x50, 0x40),
                0.22f, 0.72f, 0.08f, 14f);

        // ---- Vulkandunst (r&ouml;tlich, warm) ----
        lavaFog = new FogParams(new Color(0x50, 0x28, 0x14), 0.006f, 10f, 280f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x10, 0x08, 0x04));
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
                camera.setDistance(Math.max(8f, Math.min(80f, newDist)));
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
        Thread renderThread = new Thread(this::renderLoop, "Lava-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Lava-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setLavaFormations(List<PlacedLava> lavaFormations) {
        this.lavaFormations = lavaFormations;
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
        this.lavaFog = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedLava[] lavaArr = lavaFormations.toArray(new PlacedLava[0]);

        Snapshot snap = new Snapshot(terrain, lavaArr, snapCam,
                lavaFog, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (Vulkanhimmel: dunkelrot oben, warm unten)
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

        java.util.List<PointLight> lights =
                java.util.Arrays.asList(sunLight, fillLight, glowLight);

        // ---- Terrain (Vulkanboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Lavaformationen (mit LavaShader) ----
        for (PlacedLava lf : snap.lava) {
            float baseY = lf.position.y;
            float lavaH = lf.lavaMesh.actualHeight * lf.scale;

            LavaShader shader = new LavaShader(
                    lf.type, baseY, lavaH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    lf.lavaMesh.mesh,
                    lf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Vulkandunst ----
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
