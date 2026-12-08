package com.dan.rayphong.toxic;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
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
 * <b>ToxicSwampViewport</b> — interaktives 3D-Panel f&uuml;r den Giftsumpf im
 * RayPhong-Renderer.
 *
 * <p>Rendert einen d&uuml;steren Giftschlamm-Boden ({@link ToxicGroundShader})
 * mit pulsierend leuchtenden Formationen ({@link ToxicShader}) unter trübem,
 * gr&uuml;nlich verf&auml;rbtem Licht und dichtem, giftigem Dunst. Anders als alle
 * bisherigen Viewports h&auml;lt dieser eine eigene, monoton fortlaufende
 * {@code time}-Uhr — pro Timer-Tick ein fester Schritt, unabh&auml;ngig von der
 * echten Systemzeit (wie die Auto-Rotation der Kamera in den anderen Bio‑
 * men) — die den additiven Gl&uuml;h-Puls in {@link ToxicShader} und {@link
 * ToxicGroundShader} treibt.</p>
 *
 * <p>Architektur ansonsten identisch zu {@link
 * com.dan.rayphong.ruins.RuinCityViewport}: EDT-Timer → Snapshot →
 * Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class ToxicSwampViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh                       terrain;
    private volatile List<PlacedToxicFormation> formations;

    // ---- Lichter (tr&uuml;bes, gr&uuml;nlich verf&auml;rbtes Sumpflicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Dunst (dicht, giftig-tr&uuml;b) ----
    private volatile FogParams hazeParams;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x30, 0x38, 0x28);
    private volatile Color skyBottom = new Color(0x5C, 0x60, 0x3C);

    // ---- Animationszeit (treibt das pulsierende Leuchten) ----
    private volatile float time = 0f;

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh                       terrain;
        final PlacedToxicFormation[]     formations;
        final Camera                     cam;
        final FogParams                  haze;
        final Color                      skyTop, skyBottom;
        final float                      time;
        final int                        width, height;

        Snapshot(Mesh terrain, PlacedToxicFormation[] formations, Camera cam,
                 FogParams haze, Color skyTop, Color skyBottom, float time,
                 int width, int height) {
            this.terrain    = terrain;
            this.formations = formations;
            this.cam        = cam;
            this.haze       = haze;
            this.skyTop     = skyTop;
            this.skyBottom  = skyBottom;
            this.time       = time;
            this.width      = width;
            this.height     = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain    Statischer Terrain-Mesh (Giftschlamm-Boden)
     * @param formations Platzierte Formationen aus {@link ToxicFactory}
     */
    public ToxicSwampViewport(Mesh terrain, List<PlacedToxicFormation> formations) {
        this.terrain    = terrain;
        this.formations = formations;

        // ---- Kamera ----
        camera.setPitch(14f);
        camera.setYaw(24f);
        camera.setDistance(30f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(50f);
        camera.setFar(400f);

        // ---- Lichter (tr&uuml;bes, gr&uuml;nliches D&auml;mmerlicht) ----
        sunLight  = new PointLight(new Vec3(16f, 22f, 10f),
                new Color(0xB8, 0xC8, 0x94), 2.6f);
        fillLight = new PointLight(new Vec3(-12f, 8f, -14f),
                new Color(0x60, 0x8C, 0x60), 1.1f);

        ambientColor     = new Color(0x1C, 0x24, 0x18);
        ambientIntensity = 0.42f;

        // ---- Dunst (dicht, giftig-tr&uuml;b, kurze Sichtweite) ----
        hazeParams = new FogParams(new Color(0x4C, 0x5C, 0x38), 0.0065f, 10f, 220f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x10, 0x14, 0x0C));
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
                camera.setDistance(Math.max(6f, Math.min(70f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — langsame Auto-Rotation + Puls-Uhr ----
        Timer animTimer = new Timer(16, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0004f);
            time += 0.016f;
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "ToxicSwamp-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Formations-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setFormations(List<PlacedToxicFormation> formations) {
        this.formations = formations;
        markDirty();
    }

    public void setTerrain(Mesh terrain) {
        this.terrain = terrain;
        markDirty();
    }

    public void setFog(FogParams fog) {
        this.hazeParams = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedToxicFormation[] formArr = formations.toArray(new PlacedToxicFormation[0]);

        Snapshot snap = new Snapshot(terrain, formArr, snapCam,
                hazeParams, skyTop, skyBottom, time, w, h);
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

        // ---- Boden (Giftschlamm, mit leise pulsierenden Gasblasen) ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new ToxicGroundShader(eye, lights, ambientColor, ambientIntensity, snap.time));

        // ---- Giftsumpf-Formationen (mit ToxicShader) ----
        for (PlacedToxicFormation pf : snap.formations) {
            float baseY = pf.position.y;
            float formH = pf.toxicMesh.actualHeight * pf.scale;

            ToxicShader shader = new ToxicShader(
                    pf.type, baseY, formH,
                    eye, lights, ambientColor, ambientIntensity, snap.time);

            Rasterizer.render(
                    pf.toxicMesh.mesh,
                    pf.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Dunst ----
        if (snap.haze != null) {
            FogRenderer.apply(img, zBuf, snap.haze, cam.getNear(), cam.getFar());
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
