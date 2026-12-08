package com.dan.rayphong.canyon;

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
 * <b>CanyonViewport</b> — interaktives 3D-Wüstencanyon-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Canyon-/Mesa-Formationen mit dem {@link CanyonShader}
 * (Sediment-B&auml;nder, Caprock, Desert Varnish) unter warmem, tiefstehendem
 * Wüstenlicht. Staubig-warmer Dunst statt Nebel.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.ice.IceViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class CanyonViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh               terrain;
    private volatile List<PlacedCanyon> canyonFormations;

    // ---- Lichter (warmes, tiefstehendes Wüstenlicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Staubdunst ----
    private volatile FogParams dustHaze;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x4C, 0x5C, 0x78);
    private volatile Color skyBottom = new Color(0xE8, 0xB0, 0x74);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedCanyon[]    canyon;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedCanyon[] canyon, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.canyon    = canyon;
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
     * @param terrain          Statischer Terrain-Mesh (Wüstenboden)
     * @param canyonFormations Platzierte Formationen aus {@link CanyonFactory}
     */
    public CanyonViewport(Mesh terrain, List<PlacedCanyon> canyonFormations) {
        this.terrain          = terrain;
        this.canyonFormations = canyonFormations;

        // ---- Kamera (Panorama f&uuml;r Wüstencanyon) ----
        camera.setPitch(14f);
        camera.setYaw(28f);
        camera.setDistance(42f);
        camera.setTarget(new Vec3(0, 3.5f, 0));
        camera.setFovY(50f);
        camera.setFar(600f);

        // ---- Lichter (warmes, hartes Wüstenlicht, tief stehende Sonne) ----
        sunLight  = new PointLight(new Vec3(28f, 18f, 10f),
                new Color(0xFC, 0xE0, 0xB0), 6.0f);
        fillLight = new PointLight(new Vec3(-16f, 10f, -14f),
                new Color(0xA0, 0x80, 0x90), 1.6f);

        ambientColor     = new Color(0x38, 0x28, 0x24);
        ambientIntensity = 0.40f;

        // ---- Terrain-Material (trockener, sandiger Canyon-Boden) ----
        terrainMat = new PhongMaterial(
                new Color(0xC4, 0x8C, 0x54),   // warmer Sandton
                Color.WHITE,
                0.20f, 0.72f, 0.08f, 10f);

        // ---- Staubdunst (warm, leicht) ----
        dustHaze = new FogParams(new Color(0xD8, 0xB4, 0x84), 0.0035f, 16f, 380f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x18, 0x12, 0x10));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.8f;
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
            camera.setYawRadians(camera.getYawRadians() + 0.0005f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Canyon-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Canyon-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setCanyonFormations(List<PlacedCanyon> canyonFormations) {
        this.canyonFormations = canyonFormations;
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
        this.dustHaze = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedCanyon[] canyonArr = canyonFormations.toArray(new PlacedCanyon[0]);

        Snapshot snap = new Snapshot(terrain, canyonArr, snapCam,
                dustHaze, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (Wüstenhimmel: staubiges Blau oben, warmer Horizont unten)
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

        // ---- Terrain (Canyon-Boden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Canyon-/Mesa-Formationen (mit CanyonShader) ----
        for (PlacedCanyon cf : snap.canyon) {
            float baseY   = cf.position.y;
            float canyonH = cf.canyonMesh.actualHeight * cf.scale;

            CanyonShader shader = new CanyonShader(
                    cf.type, baseY, canyonH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    cf.canyonMesh.mesh,
                    cf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Staubdunst ----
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
