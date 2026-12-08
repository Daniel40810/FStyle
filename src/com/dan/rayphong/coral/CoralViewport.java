package com.dan.rayphong.coral;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.water.LightShafts;
import com.dan.rayphong.water.UnderwaterShader;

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
 * <b>CoralViewport</b> — interaktives 3D-Korallenriff-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Anders als die bisherigen Biom-Viewports (die klassischen {@link
 * com.dan.rayphong.weather.FogParams}-Nebel &uuml;ber {@link
 * com.dan.rayphong.weather.FogRenderer} legen) nutzt dieses Biom das
 * dedizierte {@link com.dan.rayphong.water}-Paket: jeder Fragment-Shader
 * (Terrain <i>und</i> Korallen) wird in einen {@link UnderwaterShader}
 * eingepackt, der Tiefen-/Distanzabsorption und wandernde Kaustiken pro
 * Pixel physikalisch korrekt berechnet — kein pauschaler Bild-Nebel, sondern
 * echte Wassers&auml;ulen-Optik. Dar&uuml;ber legen sich {@link LightShafts} als
 * atmosph&auml;rische Lichtsch&auml;chte von der (unsichtbaren) Oberfl&auml;che.</p>
 *
 * <p>Architektur ansonsten identisch zu {@link com.dan.rayphong.swamp.SwampViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class CoralViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh              terrain;
    private volatile List<PlacedCoral> coralFormations;

    // ---- Lichter (gefiltertes, blaugr&uuml;nes Unterwasserlicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- Wassers&auml;ule ----
    private static final float   SURFACE_Y   = 22f;
    private volatile Color       deepColor   = new Color(0x0A, 0x2E, 0x3C);
    private volatile LightShafts lightShafts = new LightShafts();

    // ---- Himmel (kaum sichtbar — nur der oberste Bildrand deutet die Oberfl&auml;che an) ----
    private volatile Color skyTop    = new Color(0x0C, 0x30, 0x3C);
    private volatile Color skyBottom = new Color(0x08, 0x1C, 0x28);

    // ---------------------------------------------------------------- Render-Loop

    private final long             startNanos = System.nanoTime();
    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              terrain;
        final PlacedCoral[]     coral;
        final Camera            cam;
        final Color             skyTop, skyBottom;
        final float             time;
        final int               width, height;

        Snapshot(Mesh terrain, PlacedCoral[] coral, Camera cam,
                 Color skyTop, Color skyBottom, float time,
                 int width, int height) {
            this.terrain   = terrain;
            this.coral     = coral;
            this.cam       = cam;
            this.skyTop    = skyTop;
            this.skyBottom = skyBottom;
            this.time      = time;
            this.width     = width;
            this.height    = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain         Statischer Terrain-Mesh (Riffboden)
     * @param coralFormations Platzierte Formationen aus {@link CoralFactory}
     */
    public CoralViewport(Mesh terrain, List<PlacedCoral> coralFormations) {
        this.terrain         = terrain;
        this.coralFormations = coralFormations;

        // ---- Kamera (niedrig, riffnah — kein Panorama unter Wasser) ----
        camera.setPitch(6f);
        camera.setYaw(30f);
        camera.setDistance(22f);
        camera.setTarget(new Vec3(0, 1.8f, 0));
        camera.setFovY(55f);
        camera.setFar(220f);

        // ---- Lichter (von oben gefiltertes, blaugr&uuml;n get&ouml;ntes Sonnenlicht) ----
        sunLight  = new PointLight(new Vec3(10f, 30f, 8f),
                new Color(0xC8, 0xF0, 0xE0), 4.4f);
        fillLight = new PointLight(new Vec3(-10f, 6f, -8f),
                new Color(0x40, 0x90, 0xA0), 1.6f);

        ambientColor     = new Color(0x0C, 0x28, 0x30);
        ambientIntensity = 0.48f;

        // ---- Terrain-Material (Sand-/Kalkboden des Riffs) ----
        terrainMat = new PhongMaterial(
                new Color(0xC8, 0xC0, 0x98),   // heller Riffsand
                Color.WHITE,
                0.20f, 0.70f, 0.14f, 24f);

        // ---- Lichtsch&auml;chte ----
        lightShafts.setCount(7);
        lightShafts.setIntensity(0.45f);
        lightShafts.setColor(new Color(0xB0, 0xE8, 0xE0));

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x04, 0x14, 0x1A));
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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.0f;
                camera.setDistance(Math.max(5f, Math.min(45f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — langsame Auto-Rotation + Kaustik-/Schacht-Animation ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0005f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Coral-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Riff-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setCoralFormations(List<PlacedCoral> coralFormations) {
        this.coralFormations = coralFormations;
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

    public void setDeepColor(Color c) {
        this.deepColor = c;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedCoral[] coralArr = coralFormations.toArray(new PlacedCoral[0]);
        float time = (System.nanoTime() - startNanos) / 1_000_000_000f;

        Snapshot snap = new Snapshot(terrain, coralArr, snapCam,
                skyTop, skyBottom, time, w, h);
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

        // Wassers&auml;ulen-Gradient (kein echter Himmel — nur ein Hauch Helligkeit oben)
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

        // ---- Terrain (Riffboden), unter Wasser gerechnet ----
        Rasterizer.FragmentShader terrainShader = underwater(
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity),
                eye, snap.time);
        Rasterizer.render(snap.terrain, Mat4.identity(), view, proj, img, zBuf, terrainShader);

        // ---- Korallenformationen (mit CoralShader, ebenfalls unter Wasser) ----
        for (PlacedCoral cf : snap.coral) {
            float baseY   = cf.position.y;
            float coralH  = cf.coralMesh.actualHeight * cf.scale;

            Rasterizer.FragmentShader coralShader = underwater(
                    new CoralShader(cf.type, baseY, coralH, eye, lights, ambientColor, ambientIntensity),
                    eye, snap.time);

            Rasterizer.render(cf.coralMesh.mesh, cf.modelMatrix, view, proj, img, zBuf, coralShader);
        }

        // ---- Lichtsch&auml;chte von der (unsichtbaren) Oberfl&auml;che ----
        Graphics2D g2fx = img.createGraphics();
        g2fx.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        lightShafts.paint(g2fx, snap.width, snap.height, snap.width * 0.42f, 0f, snap.time);
        g2fx.dispose();

        return img;
    }

    /** Umh&uuml;llt einen Shader mit der Wassers&auml;ulen-Optik ({@link UnderwaterShader}). */
    private Rasterizer.FragmentShader underwater(Rasterizer.FragmentShader delegate,
                                                  Vec3 eye, float time) {
        return new UnderwaterShader(delegate, eye)
                .deepColor(deepColor)
                .surfaceY(SURFACE_Y)
                .depthAbsorption(0.045f)
                .distanceAbsorption(0.012f)
                .caustics(0.30f, 0.65f, 0.7f)
                .time(time);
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
