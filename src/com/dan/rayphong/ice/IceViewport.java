package com.dan.rayphong.ice;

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
 * <b>IceViewport</b> — interaktives 3D-Gletscherlandschaft-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Eisformationen mit dem {@link IceShader}
 * (Kern/Oberfl&auml;che-Gradient, Frakturlinien, Randglanz, Kristallglanz) und
 * bl&auml;ulich-wei&szlig;em Eisnebel. Kaltes, hartes Licht f&uuml;r arktische Stimmung.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.snow.SnowViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class IceViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh            terrain;
    private volatile List<PlacedIce> iceFormations;

    // ---- Lichter (hartes, kaltes Polarlicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Eisnebel ----
    private volatile FogParams iceFog;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x1C, 0x30, 0x50);
    private volatile Color skyBottom = new Color(0x9C, 0xC0, 0xD8);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedIce[]       ice;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedIce[] ice, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.ice       = ice;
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
     * @param terrain       Statischer Terrain-Mesh (Gletscher-Boden)
     * @param iceFormations Platzierte Eisformationen aus {@link IceFactory}
     */
    public IceViewport(Mesh terrain, List<PlacedIce> iceFormations) {
        this.terrain       = terrain;
        this.iceFormations = iceFormations;

        // ---- Kamera (Panorama f&uuml;r Gletscherlandschaft) ----
        camera.setPitch(16f);
        camera.setYaw(24f);
        camera.setDistance(38f);
        camera.setTarget(new Vec3(0, 2.5f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Lichter (hartes, kaltes Polarlicht, tief stehende Sonne) ----
        sunLight  = new PointLight(new Vec3(24f, 22f, 14f),
                new Color(0xF0, 0xF4, 0xFC), 5.8f);
        fillLight = new PointLight(new Vec3(-14f, 10f, -18f),
                new Color(0x60, 0x80, 0xC0), 2.0f);

        ambientColor     = new Color(0x10, 0x18, 0x2C);
        ambientIntensity = 0.32f;

        // ---- Terrain-Material (kompakter Gletscher-Boden) ----
        terrainMat = new PhongMaterial(
                new Color(0xC4, 0xD4, 0xE4),   // bl&auml;ss-blau-wei&szlig;
                Color.WHITE,
                0.18f, 0.70f, 0.22f, 40f);

        // ---- Eisnebel (bl&auml;ulich-wei&szlig;, klirrend klar) ----
        iceFog = new FogParams(new Color(0xB8, 0xC8, 0xDC), 0.004f, 14f, 320f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x08, 0x0C, 0x16));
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
            camera.setYawRadians(camera.getYawRadians() + 0.0006f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Ice-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Eis-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setIceFormations(List<PlacedIce> iceFormations) {
        this.iceFormations = iceFormations;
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
        this.iceFog = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedIce[] iceArr = iceFormations.toArray(new PlacedIce[0]);

        Snapshot snap = new Snapshot(terrain, iceArr, snapCam,
                iceFog, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (Polarhimmel: dunkelblau oben, blass unten)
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

        // ---- Terrain (Gletscherboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Eisformationen (mit IceShader) ----
        for (PlacedIce pf : snap.ice) {
            float baseY = pf.position.y;
            float iceH  = pf.iceMesh.actualHeight * pf.scale;

            IceShader shader = new IceShader(
                    pf.type, baseY, iceH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    pf.iceMesh.mesh,
                    pf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Eisnebel ----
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
