package com.dan.rayphong.crystal;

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
 * <b>CrystalViewport</b> — interaktives 3D-Kristallh&ouml;hlen-Panel f&uuml;r den RayPhong-Renderer.
 *
 * <p>Anders als alle bisherigen Biom-Viewports gibt es hier <b>keine</b> Sonne:
 * Ambient und Fackellicht sind bewusst schwach, fast schwarz — die eigentliche
 * Beleuchtung kommt vom Eigenleuchten der Kristalle selbst (siehe {@link
 * CrystalShader}). Ein dichter, fast schwarzer H&ouml;hlennebel schluckt alles
 * jenseits weniger Meter, damit nur die n&auml;chsten Formationen aus dem Dunkel
 * herausleuchten.</p>
 *
 * <p>Architektur ansonsten identisch zu {@link com.dan.rayphong.ice.IceViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}. Das Fackellicht
 * flackert leicht &uuml;ber einen Sinus-Jitter statt konstanter Intensit&auml;t.</p>
 *
 * @author com.dan
 */
public final class CrystalViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh                terrain;
    private volatile List<PlacedCrystal> crystalFormations;

    // ---- Lichter (spärliches Fackellicht, kaum Ambient) ----
    private final PointLight torchLight;
    private final PointLight coolFill;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Terrain-Material ----
    private final PhongMaterial terrainMat;

    // ---- H&ouml;hlennebel ----
    private volatile FogParams caveFog;

    // ---- Himmel (nicht existent — H&ouml;hlendecke, fast schwarz) ----
    private volatile Color skyTop    = new Color(0x06, 0x04, 0x0A);
    private volatile Color skyBottom = new Color(0x02, 0x02, 0x04);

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
        final PlacedCrystal[]     crystal;
        final Camera              cam;
        final FogParams           fog;
        final Color               skyTop, skyBottom;
        final float               torchFlicker;
        final int                 width, height;

        Snapshot(Mesh terrain, PlacedCrystal[] crystal, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom, float torchFlicker,
                 int width, int height) {
            this.terrain      = terrain;
            this.crystal      = crystal;
            this.cam          = cam;
            this.fog          = fog;
            this.skyTop       = skyTop;
            this.skyBottom    = skyBottom;
            this.torchFlicker = torchFlicker;
            this.width        = width;
            this.height       = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain           Statischer Terrain-Mesh (H&ouml;hlenboden)
     * @param crystalFormations Platzierte Formationen aus {@link CrystalFactory}
     */
    public CrystalViewport(Mesh terrain, List<PlacedCrystal> crystalFormations) {
        this.terrain           = terrain;
        this.crystalFormations = crystalFormations;

        // ---- Kamera (niedrig, h&ouml;hlennah — kein Panorama im Dunkeln) ----
        camera.setPitch(8f);
        camera.setYaw(26f);
        camera.setDistance(20f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(54f);
        camera.setFar(120f);

        // ---- Lichter (schwaches Fackellicht, kaum k&uuml;hler Streuschein) ----
        torchLight = new PointLight(new Vec3(6f, 8f, 6f),
                new Color(0xFC, 0xC8, 0x88), 2.6f);
        coolFill   = new PointLight(new Vec3(-8f, 5f, -6f),
                new Color(0x40, 0x50, 0x70), 0.6f);

        ambientColor     = new Color(0x08, 0x06, 0x0C);
        ambientIntensity = 0.18f;

        // ---- Terrain-Material (dunkler H&ouml;hlenfels) ----
        terrainMat = new PhongMaterial(
                new Color(0x1C, 0x18, 0x20),   // fast schwarzer Fels
                Color.WHITE,
                0.10f, 0.55f, 0.10f, 12f);

        // ---- H&ouml;hlennebel (dicht, fast schwarz — schluckt die Ferne) ----
        caveFog = new FogParams(new Color(0x04, 0x03, 0x06), 0.045f, 4f, 60f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x02, 0x02, 0x04));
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
                camera.setDistance(Math.max(4f, Math.min(45f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — langsame Auto-Rotation + Fackel-Flackern ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0005f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Crystal-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Kristall-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setCrystalFormations(List<PlacedCrystal> crystalFormations) {
        this.crystalFormations = crystalFormations;
        markDirty();
    }

    public void setTerrain(Mesh terrain) {
        this.terrain = terrain;
        markDirty();
    }

    public void setFog(FogParams fog) {
        this.caveFog = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedCrystal[] crystalArr = crystalFormations.toArray(new PlacedCrystal[0]);
        float time = (System.nanoTime() - startNanos) / 1_000_000_000f;
        float flicker = 0.85f + 0.15f * (float) Math.sin(time * 6.2f) * (float) Math.sin(time * 2.3f + 1.1f);

        Snapshot snap = new Snapshot(terrain, crystalArr, snapCam,
                caveFog, skyTop, skyBottom, flicker, w, h);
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

        // Himmel-Gradient (H&ouml;hlendecke, praktisch schwarz)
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

        // Fackel flackert leicht in der Intensit&auml;t
        PointLight flickeringTorch = new PointLight(torchLight.position,
                torchLight.color, torchLight.intensity * snap.torchFlicker);
        java.util.List<PointLight> lights = java.util.Arrays.asList(flickeringTorch, coolFill);

        // ---- Terrain (H&ouml;hlenboden) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Kristallformationen (mit CrystalShader, selbstleuchtend) ----
        for (PlacedCrystal cf : snap.crystal) {
            float baseY    = cf.position.y;
            float crystalH = cf.crystalMesh.actualHeight * cf.scale;

            CrystalShader shader = new CrystalShader(
                    cf.type, baseY, crystalH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    cf.crystalMesh.mesh,
                    cf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- H&ouml;hlennebel ----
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
