package com.dan.rayphong.snow;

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
 * <b>SnowViewport</b> — interaktives 3D-Winterlandschaft-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Schneeformationen mit dem {@link SnowShader}
 * (H&ouml;henzonen Schnee/Eis, Glitzer-Specular, Frost-Muster) und
 * wei&szlig;em Schneenebel. Kaltes Licht f&uuml;r winterliche Stimmung.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.desert.DesertViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class SnowViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh             terrain;
    private volatile List<PlacedSnow> snowFormations;

    // ---- Lichter (kaltes Winterlicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Schneenebel ----
    private volatile FogParams snowFog;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x38, 0x50, 0x70);
    private volatile Color skyBottom = new Color(0xB8, 0xC4, 0xD4);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedSnow[]      snow;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedSnow[] snow, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.snow      = snow;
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
     * @param terrain        Statischer Terrain-Mesh (Schnee-Boden)
     * @param snowFormations Platzierte Schneeformationen aus {@link SnowFactory}
     */
    public SnowViewport(Mesh terrain, List<PlacedSnow> snowFormations) {
        this.terrain        = terrain;
        this.snowFormations = snowFormations;

        // ---- Kamera (Panorama f&uuml;r Winterlandschaft) ----
        camera.setPitch(18f);
        camera.setYaw(20f);
        camera.setDistance(35f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Lichter (kaltes Winterlicht, tief stehende Sonne) ----
        sunLight  = new PointLight(new Vec3(20f, 25f, 18f),
                new Color(0xF8, 0xF0, 0xE0), 5.5f);
        fillLight = new PointLight(new Vec3(-10f, 12f, -16f),
                new Color(0x80, 0x90, 0xB0), 1.8f);

        ambientColor     = new Color(0x18, 0x20, 0x30);
        ambientIntensity = 0.35f;

        // ---- Terrain-Material (Schnee-bedeckter Boden) ----
        terrainMat = new PhongMaterial(
                new Color(0xD0, 0xD8, 0xE4),   // blass-blau-wei&szlig;
                Color.WHITE,
                0.20f, 0.76f, 0.10f, 20f);

        // ---- Schneenebel (wei&szlig;lich, leicht) ----
        snowFog = new FogParams(new Color(0xC8, 0xD0, 0xDC), 0.005f, 12f, 300f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x0C, 0x10, 0x1A));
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
        Thread renderThread = new Thread(this::renderLoop, "Snow-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Schnee-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setSnowFormations(List<PlacedSnow> snowFormations) {
        this.snowFormations = snowFormations;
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
        this.snowFog = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedSnow[] snowArr = snowFormations.toArray(new PlacedSnow[0]);

        Snapshot snap = new Snapshot(terrain, snowArr, snapCam,
                snowFog, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (Winterhimmel: blau-grau oben, blass unten)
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

        // ---- Terrain (Schneeboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Schneeformationen (mit SnowShader) ----
        for (PlacedSnow sf : snap.snow) {
            float baseY = sf.position.y;
            float snowH = sf.snowMesh.actualHeight * sf.scale;

            SnowShader shader = new SnowShader(
                    sf.type, baseY, snowH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    sf.snowMesh.mesh,
                    sf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Schneenebel ----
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
