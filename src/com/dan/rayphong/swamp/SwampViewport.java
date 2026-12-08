package com.dan.rayphong.swamp;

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
 * <b>SwampViewport</b> — interaktives 3D-Sumpf-/Dschungel-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Sumpfformationen mit dem {@link SwampShader}
 * (Moos-Flecken, Schlamm-Wasserlinie, N&auml;sse-Glanz) unter dichtem,
 * gr&uuml;nlichem Dschungeldunst — deutlich dichter als der Wüstenstaub im
 * {@link com.dan.rayphong.canyon.CanyonViewport}.</p>
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.canyon.CanyonViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class SwampViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh              terrain;
    private volatile List<PlacedSwamp> swampFormations;

    // ---- Lichter (ged&auml;mpftes, gr&uuml;nliches Dschungellicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Dschungeldunst ----
    private volatile FogParams jungleFog;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x1C, 0x2C, 0x20);
    private volatile Color skyBottom = new Color(0x6C, 0x84, 0x5C);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedSwamp[]     swamp;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedSwamp[] swamp, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.terrain   = terrain;
            this.swamp     = swamp;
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
     * @param terrain         Statischer Terrain-Mesh (Sumpfboden)
     * @param swampFormations Platzierte Formationen aus {@link SwampFactory}
     */
    public SwampViewport(Mesh terrain, List<PlacedSwamp> swampFormations) {
        this.terrain         = terrain;
        this.swampFormations = swampFormations;

        // ---- Kamera (enger, dichter Blick — Dschungel statt Panorama) ----
        camera.setPitch(10f);
        camera.setYaw(32f);
        camera.setDistance(26f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(52f);
        camera.setFar(300f);

        // ---- Lichter (ged&auml;mpftes, gr&uuml;n gefiltertes Blattdach-Licht) ----
        sunLight  = new PointLight(new Vec3(16f, 26f, 12f),
                new Color(0xC8, 0xE0, 0xA8), 4.0f);
        fillLight = new PointLight(new Vec3(-12f, 8f, -10f),
                new Color(0x60, 0x88, 0x60), 1.4f);

        ambientColor     = new Color(0x14, 0x20, 0x14);
        ambientIntensity = 0.42f;

        // ---- Terrain-Material (feuchter, dunkler Sumpfboden) ----
        terrainMat = new PhongMaterial(
                new Color(0x30, 0x38, 0x20),   // dunkles Moor-Gr&uuml;nbraun
                Color.WHITE,
                0.18f, 0.62f, 0.18f, 14f);

        // ---- Dschungeldunst (dicht, gr&uuml;nlich — deutlich st&auml;rker als W&uuml;stendunst) ----
        jungleFog = new FogParams(new Color(0x74, 0x8C, 0x68), 0.014f, 6f, 140f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x08, 0x10, 0x0A));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.2f;
                camera.setDistance(Math.max(6f, Math.min(60f, newDist)));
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
        Thread renderThread = new Thread(this::renderLoop, "Swamp-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Sumpf-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setSwampFormations(List<PlacedSwamp> swampFormations) {
        this.swampFormations = swampFormations;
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
        this.jungleFog = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedSwamp[] swampArr = swampFormations.toArray(new PlacedSwamp[0]);

        Snapshot snap = new Snapshot(terrain, swampArr, snapCam,
                jungleFog, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (kaum sichtbar durch dichtes Blattdach)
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

        // ---- Terrain (Sumpfboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Sumpfformationen (mit SwampShader) ----
        for (PlacedSwamp sf : snap.swamp) {
            float baseY  = sf.position.y;
            float swampH = sf.swampMesh.actualHeight * sf.scale;

            SwampShader shader = new SwampShader(
                    sf.type, baseY, swampH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    sf.swampMesh.mesh,
                    sf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Dschungeldunst ----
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
