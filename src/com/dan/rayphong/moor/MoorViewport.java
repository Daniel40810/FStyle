package com.dan.rayphong.moor;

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
 * <b>MoorViewport</b> — interaktives 3D-Moor-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Moorformationen mit dem {@link MoorShader}
 * (Heideflecken, Torfriss, Reifrand) unter k&uuml;hlem, diesigem &uuml;berzogenem
 * Licht — deutlich k&uuml;hler und heller-grau als der gr&uuml;nliche Dschungeldunst im
 * {@link com.dan.rayphong.swamp.SwampViewport}, weil ein offenes Hochmoor keine
 * schirmende Baumkrone hat.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.swamp.SwampViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class MoorViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh             terrain;
    private volatile List<PlacedMoor> moorFormations;

    // ---- Lichter (k&uuml;hles, diesiges &uuml;berzogenes Licht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Moordunst ----
    private volatile FogParams moorFog;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x54, 0x5C, 0x5C);
    private volatile Color skyBottom = new Color(0xA8, 0xAC, 0xA0);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedMoor[]      moor;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedMoor[] moor, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.moor      = moor;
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
     * @param terrain        Statischer Terrain-Mesh (Moorboden)
     * @param moorFormations Platzierte Formationen aus {@link MoorFactory}
     */
    public MoorViewport(Mesh terrain, List<PlacedMoor> moorFormations) {
        this.terrain        = terrain;
        this.moorFormations = moorFormations;

        // ---- Kamera (weiter, flacher Blick — offenes Moor statt Dschungel-N&auml;he) ----
        camera.setPitch(9f);
        camera.setYaw(28f);
        camera.setDistance(34f);
        camera.setTarget(new Vec3(0, 1.2f, 0));
        camera.setFovY(50f);
        camera.setFar(320f);

        // ---- Lichter (k&uuml;hles, diesiges Licht — bedeckter Himmel) ----
        sunLight  = new PointLight(new Vec3(14f, 24f, 10f),
                new Color(0xD8, 0xE0, 0xD8), 3.0f);
        fillLight = new PointLight(new Vec3(-10f, 10f, -8f),
                new Color(0x78, 0x84, 0x88), 1.1f);

        ambientColor     = new Color(0x24, 0x28, 0x28);
        ambientIntensity = 0.46f;

        // ---- Terrain-Material (feuchter, dunkler Torfboden) ----
        terrainMat = new PhongMaterial(
                new Color(0x38, 0x34, 0x24),   // dunkles Torfbraun
                Color.WHITE,
                0.20f, 0.62f, 0.16f, 12f);

        // ---- Moordunst (k&uuml;hl, grau-wei&szlig; — deutlich heller/k&auml;lter als Dschungeldunst) ----
        moorFog = new FogParams(new Color(0xB4, 0xBC, 0xB8), 0.016f, 5f, 160f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x1C, 0x20, 0x20));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.4f;
                camera.setDistance(Math.max(6f, Math.min(80f, newDist)));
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
        Thread renderThread = new Thread(this::renderLoop, "Moor-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Moor-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setMoorFormations(List<PlacedMoor> moorFormations) {
        this.moorFormations = moorFormations;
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
        this.moorFog = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedMoor[] moorArr = moorFormations.toArray(new PlacedMoor[0]);

        Snapshot snap = new Snapshot(terrain, moorArr, snapCam,
                moorFog, skyTop, skyBottom, w, h);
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

        // ---- Terrain (Torfboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Moorformationen (mit MoorShader) ----
        for (PlacedMoor mf : snap.moor) {
            float baseY = mf.position.y;
            float moorH = mf.moorMesh.actualHeight * mf.scale;

            MoorShader shader = new MoorShader(
                    mf.type, baseY, moorH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    mf.moorMesh.mesh,
                    mf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Moordunst ----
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
