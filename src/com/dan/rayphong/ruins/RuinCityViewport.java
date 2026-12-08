package com.dan.rayphong.ruins;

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
 * <b>RuinCityViewport</b> — interaktives 3D-Panel f&uuml;r die Ruinenstadt im
 * RayPhong-Renderer.
 *
 * <p>Rendert einen von Natur zur&uuml;ckeroberten Grasboden + Ruinenformationen
 * mit dem {@link RuinShader} (Fugen, Efeu, Moos) unter warmem, sp&auml;tem
 * Nachmittagslicht — der klassische &laquo;verlorene Stadt im Dschungel&raquo;-Look.
 * Ein leichter goldener Dunst reicht als Tiefenhinweis, anders als der dichte
 * Nebel der H&ouml;hlenbiome, weil eine Ruinenstadt bei Tageslicht liegt.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.canyon.CanyonViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class RuinCityViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh             terrain;
    private volatile List<PlacedRuin> ruins;

    // ---- Lichter (warmes, sp&auml;tes Nachmittagslicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material (von Gras &uuml;berwucherter Boden) ----
    private final PhongMaterial terrainMat;

    // ---- Dunst ----
    private volatile FogParams hazeParams;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x5C, 0x78, 0x94);
    private volatile Color skyBottom = new Color(0xE4, 0xD0, 0x9C);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedRuin[]      ruins;
        final Camera            cam;
        final FogParams         haze;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedRuin[] ruins, Camera cam,
                 FogParams haze, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.ruins     = ruins;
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
     * @param terrain Statischer Terrain-Mesh (&uuml;berwucherter Boden)
     * @param ruins   Platzierte Formationen aus {@link RuinFactory}
     */
    public RuinCityViewport(Mesh terrain, List<PlacedRuin> ruins) {
        this.terrain = terrain;
        this.ruins   = ruins;

        // ---- Kamera (Panorama &uuml;ber das Ruinenfeld) ----
        camera.setPitch(16f);
        camera.setYaw(30f);
        camera.setDistance(36f);
        camera.setTarget(new Vec3(0, 3f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Lichter (warmes, tiefstehendes Nachmittagslicht) ----
        sunLight  = new PointLight(new Vec3(24f, 30f, 14f),
                new Color(0xFC, 0xE4, 0xB8), 5.0f);
        fillLight = new PointLight(new Vec3(-14f, 12f, -16f),
                new Color(0x78, 0x90, 0x70), 1.3f);

        ambientColor     = new Color(0x30, 0x30, 0x22);
        ambientIntensity = 0.38f;

        // ---- Terrain-Material (Gras, Ruinen zur&uuml;ckerobert) ----
        terrainMat = new PhongMaterial(
                new Color(0x4C, 0x6C, 0x3A),
                Color.WHITE,
                0.20f, 0.72f, 0.05f, 6f);

        // ---- Dunst (leicht golden, Tiefenhinweis bei Tageslicht) ----
        hazeParams = new FogParams(new Color(0xD8, 0xC4, 0x94), 0.0028f, 18f, 320f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x1C, 0x1A, 0x10));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.6f;
                camera.setDistance(Math.max(8f, Math.min(90f, newDist)));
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
        Thread renderThread = new Thread(this::renderLoop, "RuinCity-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Ruinen-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setRuins(List<PlacedRuin> ruins) {
        this.ruins = ruins;
        markDirty();
    }

    public void setTerrain(Mesh terrain) {
        this.terrain = terrain;
        markDirty();
    }

    public void setFog(FogParams fog) {
        this.hazeParams = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedRuin[] ruinArr = ruins.toArray(new PlacedRuin[0]);

        Snapshot snap = new Snapshot(terrain, ruinArr, snapCam,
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

        // ---- Terrain (&uuml;berwucherter Boden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Ruinenformationen (mit RuinShader) ----
        for (PlacedRuin pr : snap.ruins) {
            float baseY = pr.position.y;
            float ruinH = pr.ruinMesh.actualHeight * pr.scale;

            RuinShader shader = new RuinShader(
                    pr.type, baseY, ruinH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    pr.ruinMesh.mesh,
                    pr.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Dunst ----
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
