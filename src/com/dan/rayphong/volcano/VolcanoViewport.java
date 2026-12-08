package com.dan.rayphong.volcano;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.fire.HeatDistortion;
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
 * <b>VolcanoViewport</b> — interaktives 3D-Vulkanlandschaft-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Rendert Terrain + Vulkanformationen mit dem {@link VolcanoShader} (gl&uuml;hender
 * Kraterboden, Rissadern) unter aschig-verdunkeltem Himmel. &Uuml;ber jedem Krater
 * mit nennenswertem Gl&uuml;hen legt sich zus&auml;tzlich {@link HeatDistortion} —
 * dasselbe Hitzeflimmern, das bereits &uuml;ber offenen Flammen im {@code fire}-Paket
 * verwendet wird, hier &uuml;ber der Kraterspitze statt der Flammenspitze.</p>
 *
 * <p>Architektur ansonsten identisch zu {@link com.dan.rayphong.canyon.CanyonViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class VolcanoViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh                terrain;
    private volatile List<PlacedVolcano> volcanoFormations;

    // ---- Lichter (ged&auml;mpftes, aschig get&ouml;ntes Licht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Aschedunst ----
    private volatile FogParams ashHaze;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x38, 0x2C, 0x28);
    private volatile Color skyBottom = new Color(0xA0, 0x60, 0x38);

    // ---------------------------------------------------------------- Render-Loop

    private final long             startNanos = System.nanoTime();
    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh                terrain;
        final PlacedVolcano[]     volcano;
        final Camera              cam;
        final FogParams           fog;
        final Color               skyTop, skyBottom;
        final float               time;
        final int                 width, height;

        Snapshot(Mesh terrain, PlacedVolcano[] volcano, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom, float time,
                 int width, int height) {
            this.terrain   = terrain;
            this.volcano   = volcano;
            this.cam       = cam;
            this.fog       = fog;
            this.skyTop    = skyTop;
            this.skyBottom = skyBottom;
            this.time      = time;
            this.width     = width;
            this.height    = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain           Statischer Terrain-Mesh (Vulkanboden)
     * @param volcanoFormations Platzierte Formationen aus {@link VolcanoFactory}
     */
    public VolcanoViewport(Mesh terrain, List<PlacedVolcano> volcanoFormations) {
        this.terrain           = terrain;
        this.volcanoFormations = volcanoFormations;

        // ---- Kamera (Panorama f&uuml;r Vulkanlandschaft) ----
        camera.setPitch(14f);
        camera.setYaw(28f);
        camera.setDistance(48f);
        camera.setTarget(new Vec3(0, 4f, 0));
        camera.setFovY(50f);
        camera.setFar(600f);

        // ---- Lichter (ged&auml;mpfte, durch Asche getr&uuml;bte Sonne) ----
        sunLight  = new PointLight(new Vec3(20f, 20f, 12f),
                new Color(0xE8, 0xB0, 0x80), 4.4f);
        fillLight = new PointLight(new Vec3(-14f, 8f, -12f),
                new Color(0xB0, 0x60, 0x48), 1.4f);

        ambientColor     = new Color(0x30, 0x20, 0x1C);
        ambientIntensity = 0.36f;

        // ---- Terrain-Material (erstarrtes Lavagestein) ----
        terrainMat = new PhongMaterial(
                new Color(0x2C, 0x24, 0x20),   // dunkles Basaltgestein
                Color.WHITE,
                0.14f, 0.62f, 0.10f, 12f);

        // ---- Aschedunst (warm-grau, dicht) ----
        ashHaze = new FogParams(new Color(0x70, 0x54, 0x44), 0.010f, 12f, 340f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x18, 0x10, 0x0C));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 2.0f;
                camera.setDistance(Math.max(10f, Math.min(110f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — langsame Auto-Rotation + Hitzeflimmern-Animation ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0004f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Volcano-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Vulkan-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setVolcanoFormations(List<PlacedVolcano> volcanoFormations) {
        this.volcanoFormations = volcanoFormations;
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
        this.ashHaze = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedVolcano[] volcanoArr = volcanoFormations.toArray(new PlacedVolcano[0]);
        float time = (System.nanoTime() - startNanos) / 1_000_000_000f;

        Snapshot snap = new Snapshot(terrain, volcanoArr, snapCam,
                ashHaze, skyTop, skyBottom, time, w, h);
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

        // Himmel-Gradient (aschig verdunkelt, warmer Horizont)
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

        // ---- Terrain (Vulkanboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Vulkanformationen (mit VolcanoShader) ----
        for (PlacedVolcano vf : snap.volcano) {
            float baseY   = vf.position.y;
            float volcanoH = vf.volcanoMesh.actualHeight * vf.scale;

            VolcanoShader shader = new VolcanoShader(
                    vf.type, baseY, volcanoH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    vf.volcanoMesh.mesh,
                    vf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Hitzeflimmern &uuml;ber gl&uuml;henden Kratern ----
        for (PlacedVolcano vf : snap.volcano) {
            if (vf.type.craterGlowStrength > 0.35f) {
                HeatDistortion.apply(
                        img, zBuf,
                        vf.craterPosition(),
                        vf.volcanoMesh.actualHeight * vf.scale * 0.5f,
                        14f * vf.type.craterGlowStrength,
                        view, proj, snap.time);
            }
        }

        // ---- Aschedunst ----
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
