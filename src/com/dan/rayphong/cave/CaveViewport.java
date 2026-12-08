package com.dan.rayphong.cave;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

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
 * <b>CaveViewport</b> — interaktives 3D-H&ouml;hlen-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert den H&ouml;hlen-Tunnel von innen mit dem {@link CaveShader}.
 * Die Kamera steht am Eingang und blickt in den Tunnel hinein. Drei
 * Punktlichter simulieren dramatische H&ouml;hlenbeleuchtung:</p>
 * <ol>
 *   <li><b>Eingangslicht</b> — warmes Tageslicht am Tunnelmund</li>
 *   <li><b>Innenlicht</b> — ged&auml;mpftes Licht in der Tunnelmitte</li>
 *   <li><b>R&uuml;cklicht</b> — schwaches Licht am hinteren Ende</li>
 * </ol>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.rock.RockViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class CaveViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile CaveMesh caveMesh;
    private volatile CaveType caveType;

    // ---- Lichter (werden pro Cave-Typ angepasst) ----
    private volatile PointLight entranceLight;
    private volatile PointLight innerLight;
    private volatile PointLight backLight;

    private final Color ambientColor;
    private final float ambientIntensity;

    // ---- Himmel (Eingangs-Perspektive) ----
    private volatile Color skyTop    = new Color(0x10, 0x14, 0x1C);
    private volatile Color skyBottom = new Color(0x20, 0x28, 0x34);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final CaveMesh           cave;
        final CaveType           type;
        final Camera             cam;
        final PointLight         entrance, inner, back;
        final Color              skyTop, skyBottom;
        final int                width, height;

        Snapshot(CaveMesh cave, CaveType type, Camera cam,
                 PointLight entrance, PointLight inner, PointLight back,
                 Color skyTop, Color skyBottom,
                 int width, int height) {
            this.cave      = cave;
            this.type      = type;
            this.cam       = cam;
            this.entrance  = entrance;
            this.inner     = inner;
            this.back      = back;
            this.skyTop    = skyTop;
            this.skyBottom = skyBottom;
            this.width     = width;
            this.height    = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param cave Initiale H&ouml;hlen-Geometrie
     * @param type Initaler H&ouml;hlentyp
     */
    public CaveViewport(CaveMesh cave, CaveType type) {
        this.caveMesh = cave;
        this.caveType = type;

        // ---- Kamera: am Eingang, leicht erh&ouml;ht, Blick nach innen ----
        camera.setPitch(5f);
        camera.setYaw(180f);   // Blick in −Z (in den Tunnel)
        camera.setDistance(4f);
        camera.setTarget(new Vec3(0, cave.height * 0.4f, cave.length * 0.20f));
        camera.setFovY(58f);
        camera.setNear(0.2f);
        camera.setFar(200f);

        // ---- Lichter ----
        setupLights(cave);

        ambientColor     = new Color(0x0A, 0x0C, 0x12);
        ambientIntensity = 0.35f;

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x08, 0x0A, 0x10));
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
                float limit = (float) Math.toRadians(60);
                camera.setPitchRadians(Math.max(-limit, Math.min(limit, newPitch)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float newDist = camera.getDistance() + e.getWheelRotation() * 0.5f;
                camera.setDistance(Math.max(1f, Math.min(20f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — sehr langsame Auto-Rotation ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0004f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Cave-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- Licht-Setup

    /**
     * Setzt drei Punktlichter passend zur H&ouml;hlenl&auml;nge.
     */
    private void setupLights(CaveMesh cave) {
        float halfLen = cave.length / 2f;
        float midH    = cave.height * 0.5f;

        // Eingang: warmes Tageslicht
        entranceLight = new PointLight(
                new Vec3(0f, midH + 1f, halfLen + 2f),
                new Color(0xFF, 0xF0, 0xD0),
                4.5f);

        // Tunnelmitte: ged&auml;mpftes Licht
        innerLight = new PointLight(
                new Vec3(0f, midH, 0f),
                new Color(0xC0, 0xB8, 0xA0),
                2.0f);

        // Hinten: schwaches Licht
        backLight = new PointLight(
                new Vec3(0f, midH * 0.6f, -halfLen * 0.7f),
                new Color(0x80, 0x78, 0x68),
                1.0f);
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /**
     * Tauscht die H&ouml;hle aus (Hot-Swap bei Typ-Wechsel im Demo).
     * EDT-Aufruf.
     */
    public void setCave(CaveMesh cave, CaveType type) {
        this.caveMesh = cave;
        this.caveType = type;
        setupLights(cave);
        // Kameraziel anpassen
        camera.setTarget(new Vec3(0, cave.height * 0.4f, cave.length * 0.20f));
        markDirty();
    }

    /** Setzt die Himmel-Farben (Tunnel-Hintergrund). EDT-Aufruf. */
    public void setSkyColors(Color top, Color bottom) {
        this.skyTop    = top;
        this.skyBottom = bottom;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);

        Snapshot snap = new Snapshot(caveMesh, caveType, snapCam,
                entranceLight, innerLight, backLight,
                skyTop, skyBottom, w, h);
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

        // Dunkler Hintergrund-Gradient (H&ouml;hle von innen)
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

        List<PointLight> lights = Arrays.asList(
                snap.entrance, snap.inner, snap.back);

        // ---- H&ouml;hlen-Mesh mit CaveShader ----
        CaveShader shader = new CaveShader(
                snap.type, snap.cave.length,
                eye, lights,
                ambientColor, ambientIntensity);

        Rasterizer.render(
                snap.cave.mesh,
                Mat4.identity(),
                view, proj, img, zBuf,
                shader);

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
