package com.dan.rayphong.rock;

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
 * <b>RockViewport</b> — interaktives 3D-Fels-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Felsen mit Phong-Beleuchtung (Sonne + F&uuml;ll-Licht) in
 * einem eigenen Hintergrund-Thread. Kamera-Orbit per Mausziehen, Zoom per Mausrad.
 * Langsame Auto-Rotation f&uuml;r &auml;sthetischen Effekt.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.forest.ForestViewport}:
 * EDT-Timer (16 ms) → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class RockViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh             terrain;
    private volatile List<PlacedRock> rocks;

    // ---- Licht (Sonne + F&uuml;ll-Licht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Optionaler Nebel ----
    private volatile FogParams fogParams;

    // ---- Himmel-Farben ----
    private volatile Color skyTop    = new Color(0x28, 0x4A, 0x72);
    private volatile Color skyBottom = new Color(0x6A, 0x8A, 0x5A);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private float timeSeconds = 0f;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh             terrain;
        final PlacedRock[]     rocks;
        final Camera           cam;
        final FogParams        fog;
        final Color            skyTop, skyBottom;
        final int              width, height;

        Snapshot(Mesh terrain, PlacedRock[] rocks, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.rocks     = rocks;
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
     * @param terrain Statischer Terrain-Mesh
     * @param rocks   Platzierte Felsen aus {@link RockFactory}
     */
    public RockViewport(Mesh terrain, List<PlacedRock> rocks) {
        this.terrain = terrain;
        this.rocks   = rocks;

        // ---- Kamera ----
        camera.setPitch(20f);
        camera.setYaw(35f);
        camera.setDistance(22f);
        camera.setTarget(new Vec3(0, 1.0f, 0));
        camera.setFovY(48f);
        camera.setFar(500f);

        // ---- Lichter ----
        sunLight  = new PointLight(new Vec3(14f, 20f, 8f),  new Color(0xFF, 0xF0, 0xD0), 5.0f);
        fillLight = new PointLight(new Vec3(-6f, 8f, -10f), new Color(0x80, 0x9A, 0xCC), 1.6f);

        ambientColor     = new Color(0x14, 0x1A, 0x22);
        ambientIntensity = 0.30f;

        // ---- Terrain-Material (erdiger Boden) ----
        terrainMat = new PhongMaterial(
                new Color(0x3E, 0x52, 0x2A),   // dunkelgr&uuml;n-braun
                Color.WHITE,
                0.18f, 0.75f, 0.05f, 8f);

        // ---- Leichter Nebel ----
        fogParams = new FogParams(new Color(0x8A, 0x92, 0x9E), 0.006f);

        // ---- Swing ----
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
                camera.setDistance(Math.max(5f, Math.min(60f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Animations-Timer (EDT) — langsame Auto-Rotation ----
        Timer animTimer = new Timer(16, e -> {
            timeSeconds += 0.016f;
            camera.setYawRadians(camera.getYawRadians() + 0.001f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Rock-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /**
     * Tauscht die Felsen-Szene aus (Hot-Swap bei Typ-Wechsel im Demo).
     * Muss auf dem EDT aufgerufen werden.
     */
    public void setRocks(List<PlacedRock> rocks) {
        this.rocks = rocks;
        markDirty();
    }

    /** Setzt den Terrain-Mesh (Hot-Swap). EDT-Aufruf. */
    public void setTerrain(Mesh terrain) {
        this.terrain = terrain;
        markDirty();
    }

    /** Setzt die Himmel-Farben. EDT-Aufruf. */
    public void setSkyColors(Color top, Color bottom) {
        this.skyTop    = top;
        this.skyBottom = bottom;
        markDirty();
    }

    /** Setzt oder deaktiviert Nebel ({@code null} = kein Nebel). EDT-Aufruf. */
    public void setFog(FogParams fog) {
        this.fogParams = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedRock[] rockArr = rocks.toArray(new PlacedRock[0]);

        Snapshot snap = new Snapshot(terrain, rockArr, snapCam,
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

        // ---- Felsen ----
        for (PlacedRock rock : snap.rocks) {
            PhongMaterial mat = rockMat(rock.type);
            Rasterizer.render(
                    rock.rockMesh.mesh,
                    rock.modelMatrix,
                    view, proj, img, zBuf,
                    new PhongShader(mat, eye, lights, ambientColor, ambientIntensity));
        }

        // ---- Nebel ----
        if (snap.fog != null) {
            FogRenderer.apply(img, zBuf, snap.fog, cam.getNear(), cam.getFar());
        }

        return img;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    /**
     * Erzeugt ein Phong-Material aus den Typ-Feldern.
     * Die baseColor wird als Diffuse-Farbe genutzt.
     */
    private PhongMaterial rockMat(RockType type) {
        return new PhongMaterial(
                type.baseColor,
                type.accentColor,
                type.ambientK,
                type.diffuseK,
                type.specularK,
                type.shininess);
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
