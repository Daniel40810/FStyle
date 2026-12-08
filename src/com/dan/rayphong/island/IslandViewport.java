package com.dan.rayphong.island;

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
 * <b>IslandViewport</b> — interaktives 3D-Panel f&uuml;r schwebende Inseln im
 * RayPhong-Renderer.
 *
 * <p>Anders als {@link com.dan.rayphong.crystal.CrystalViewport} (dunkle
 * H&ouml;hle, kein Himmel) ist dies eine helle Freiluftszene: eine Sonne als
 * ferner {@link PointLight}, k&uuml;hles Himmelslicht als F&uuml;lllicht, und statt
 * eines Terrains eine ferne, leicht wellige Wolkendecke tief unter den
 * Inseln — sie verhindert, dass die Kamera ins Bodenlose blickt, ohne dass
 * es einen tats&auml;chlichen Boden g&auml;be. Ein leichter Dunst blendet die
 * Wolkendecke zur Horizontfarbe hin aus, damit sie nicht wie eine harte
 * Fl&auml;che wirkt.</p>
 *
 * <p>Architektur ansonsten identisch zu {@code CrystalViewport}: EDT-Timer
 * → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class IslandViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh               cloudFloor;
    private volatile List<PlacedIsland> islands;

    // ---- Lichter (Sonne + k&uuml;hles Himmels-F&uuml;lllicht) ----
    private final PointLight sunLight;
    private final PointLight skyFill;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Himmelsr&uuml;ckwurf f&uuml;r Inselunterseiten ----
    private final Color skyBounceColor;
    private final float skyBounceStrength;

    // ---- Wolkendecken-Material ----
    private final PhongMaterial cloudMat;

    // ---- Dunst ----
    private volatile FogParams haze;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x5A, 0x8C, 0xE0);
    private volatile Color skyBottom = new Color(0xD8, 0xE8, 0xF4);

    // ---------------------------------------------------------------- Render-Loop

    private final long             startNanos = System.nanoTime();
    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              cloudFloor;
        final PlacedIsland[]    islands;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh cloudFloor, PlacedIsland[] islands, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.cloudFloor = cloudFloor;
            this.islands    = islands;
            this.cam        = cam;
            this.fog        = fog;
            this.skyTop     = skyTop;
            this.skyBottom  = skyBottom;
            this.width      = width;
            this.height     = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param cloudFloor Statischer, ferner Wolkendecken-Mesh (oder {@code null})
     * @param islands    Platzierte Inseln aus {@link IslandFactory}
     */
    public IslandViewport(Mesh cloudFloor, List<PlacedIsland> islands) {
        this.cloudFloor = cloudFloor;
        this.islands    = islands;

        // ---- Kamera (erh&ouml;ht, Panoramablick &uuml;ber die Inselgruppe) ----
        camera.setPitch(14f);
        camera.setYaw(28f);
        camera.setDistance(34f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(50f);
        camera.setFar(400f);

        // ---- Lichter (warme Sonne, k&uuml;hles Himmels-F&uuml;lllicht) ----
        sunLight = new PointLight(new Vec3(40f, 60f, 20f),
                new Color(0xFF, 0xF4, 0xD8), 2.2f,
                1.0f, 0.002f, 0.0f);
        skyFill  = new PointLight(new Vec3(-20f, 15f, -30f),
                new Color(0x90, 0xB8, 0xE8), 0.9f,
                1.0f, 0.01f, 0.0f);

        ambientColor     = new Color(0xB8, 0xCC, 0xE8);
        ambientIntensity = 0.55f;

        skyBounceColor    = new Color(0xA0, 0xC4, 0xE8);
        skyBounceStrength = 0.16f;

        // ---- Wolkendecken-Material (weich, matt, kaum Glanz) ----
        cloudMat = new PhongMaterial(
                new Color(0xF0, 0xF4, 0xFA),
                Color.WHITE,
                0.55f, 0.45f, 0.04f, 6f);

        // ---- Dunst (blendet ferne Wolken/Inseln zur Horizontfarbe hin aus) ----
        haze = new FogParams(skyBottom, 0.010f, 8f, 220f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(skyBottom);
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
                camera.setDistance(Math.max(6f, Math.min(80f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — sehr langsame Auto-Rotation, wie treibende Wolken ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0003f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Island-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Insel-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setIslands(List<PlacedIsland> islands) {
        this.islands = islands;
        markDirty();
    }

    public void setCloudFloor(Mesh cloudFloor) {
        this.cloudFloor = cloudFloor;
        markDirty();
    }

    public void setHaze(FogParams haze) {
        this.haze = haze;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedIsland[] islandArr = islands.toArray(new PlacedIsland[0]);

        Snapshot snap = new Snapshot(cloudFloor, islandArr, snapCam,
                haze, skyTop, skyBottom, w, h);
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

        java.util.List<PointLight> lights = java.util.Arrays.asList(sunLight, skyFill);

        // ---- Wolkendecke (weit unten, verhindert den Blick ins Nichts) ----
        if (snap.cloudFloor != null) {
            Rasterizer.render(
                    snap.cloudFloor,
                    Mat4.identity(),
                    view, proj, img, zBuf,
                    new PhongShader(cloudMat, eye, lights, ambientColor, ambientIntensity));
        }

        // ---- Inseln (mit IslandShader, Gras/Erdreich/Fels + Himmelsr&uuml;ckwurf) ----
        for (PlacedIsland pi : snap.islands) {
            float baseY   = pi.position.y;
            float islandH = pi.islandMesh.actualHeight * pi.scale;

            IslandShader shader = new IslandShader(
                    pi.type, baseY, islandH,
                    eye, lights, ambientColor, ambientIntensity,
                    skyBounceColor, skyBounceStrength);

            Rasterizer.render(
                    pi.islandMesh.mesh,
                    pi.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Dunst ----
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
