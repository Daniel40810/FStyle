package com.dan.rayphong.salt;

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
 * <b>SaltFlatViewport</b> — interaktives 3D-Panel f&uuml;r die Salzw&uuml;ste im
 * RayPhong-Renderer.
 *
 * <p>Architektur identisch zu {@link com.dan.rayphong.desert.DesertViewport}
 * (EDT-Timer → Snapshot → Render-Thread → {@code repaint()}), aber mit
 * einer entscheidend anderen Lichtstimmung: statt eines warmen,
 * goldbraunen D&uuml;nendunstes ein fast entf&auml;rbter, gleiskender Himmel mit
 * harter, hoher Sonne — das Licht einer Salzfl&auml;che ist gnadenlos hell und
 * praktisch schattenlos, weil die wei&szlig;e Kruste selbst wie ein riesiger
 * Reflektor wirkt (hier &uuml;ber eine ungew&ouml;hnlich hohe {@link
 * #ambientIntensity} angen&auml;hert). Der Boden wird mit dem eigenst&auml;ndigen
 * {@link SaltGroundShader} gerendert, nicht mit einem einfachen
 * {@link com.dan.rayphong.PhongMaterial} wie beim W&uuml;stenterrain — erst
 * dadurch entstehen die charakteristischen Krustenrisse und der
 * N&auml;sseschimmer auf der riesigen freien Fl&auml;che.</p>
 *
 * @author com.dan
 */
public final class SaltFlatViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile Mesh                       ground;
    private volatile List<PlacedSaltFormation>  formations;

    // ---- Lichter ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    /** Sonnenrichtung (normiert) f&uuml;r {@link SaltShader}/{@link SaltGroundShader}. */
    private final Vec3 sunDirection;

    // ---- Bodenmaterial-Parameter (fest — die Salzfl&auml;che selbst wechselt nicht) ----
    private final Color groundPrimary  = new Color(0xFA, 0xFA, 0xF6);
    private final Color groundMineral  = new Color(0x9C, 0x94, 0x84);
    private final float groundCrack    = 0.75f;
    private final float groundSheen    = 0.30f;

    // ---- Dunst (bewusst schwach — Salzflächen wirken oft randlos bis zum Horizont) ----
    private volatile FogParams hazeParams;

    // ---- Himmel (blass, fast entf&auml;rbt) ----
    private volatile Color skyTop    = new Color(0x78, 0x9C, 0xD8);
    private volatile Color skyBottom = new Color(0xF4, 0xF6, 0xF8);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh                     ground;
        final PlacedSaltFormation[]    formations;
        final Camera                   cam;
        final FogParams                haze;
        final Color                    skyTop, skyBottom;
        final int                      width, height;

        Snapshot(Mesh ground, PlacedSaltFormation[] formations, Camera cam,
                 FogParams haze, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.ground     = ground;
            this.formations = formations;
            this.cam        = cam;
            this.haze       = haze;
            this.skyTop     = skyTop;
            this.skyBottom  = skyBottom;
            this.width      = width;
            this.height     = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param ground     Statischer Boden-Mesh (Salzkruste)
     * @param formations Platzierte Formationen aus {@link SaltFactory}
     */
    public SaltFlatViewport(Mesh ground, List<PlacedSaltFormation> formations) {
        this.ground     = ground;
        this.formations = formations;

        // ---- Kamera (Panorama, niedrig — die Weite der Fl&auml;che ist der Punkt) ----
        camera.setPitch(10f);
        camera.setYaw(25f);
        camera.setDistance(42f);
        camera.setTarget(new Vec3(0, 1f, 0));
        camera.setFovY(52f);
        camera.setFar(700f);

        // ---- Lichter (harte, hohe Sonne; kaum F&auml;rbung) ----
        sunLight  = new PointLight(new Vec3(20f, 55f, 18f),
                new Color(0xFF, 0xFC, 0xF4), 8.5f);
        fillLight = new PointLight(new Vec3(-15f, 12f, -18f),
                new Color(0xC8, 0xD4, 0xE0), 1.2f);

        sunDirection = new Vec3(20f, 55f, 18f).normalize();

        // Sehr hohe Ambient-Intensit&auml;t: die wei&szlig;e Kruste streut Licht
        // fast wie ein Reflektor, echte Schlagschatten wirken auf einer
        // Salzfl&auml;che nie so hart wie in Wüstensand.
        ambientColor     = new Color(0xE8, 0xEE, 0xF4);
        ambientIntensity = 0.62f;

        // ---- Dunst (schwach, fast neutral — der Horizont soll nicht verschwimmen) ----
        hazeParams = new FogParams(new Color(0xF0, 0xF2, 0xF4), 0.0022f, 15f, 500f);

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
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.5f;
                camera.setDistance(Math.max(6f, Math.min(120f, newDist)));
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
        Thread renderThread = new Thread(this::renderLoop, "SaltFlat-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Formations-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setFormations(List<PlacedSaltFormation> formations) {
        this.formations = formations;
        markDirty();
    }

    public void setGround(Mesh ground) {
        this.ground = ground;
        markDirty();
    }

    public void setHaze(FogParams haze) {
        this.hazeParams = haze;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedSaltFormation[] formArr = formations.toArray(new PlacedSaltFormation[0]);

        Snapshot snap = new Snapshot(ground, formArr, snapCam,
                hazeParams, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (blass, fast wei&szlig; am Horizont)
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

        // ---- Boden (Salzkruste, mit Rissmuster + N&auml;sseschimmer) ----
        Rasterizer.render(
                snap.ground,
                Mat4.identity(),
                view, proj, img, zBuf,
                new SaltGroundShader(
                        groundPrimary, groundMineral, groundCrack, groundSheen,
                        sunDirection, eye, lights, ambientColor, ambientIntensity,
                        0.24f, 0.70f, 0.10f, 20f));

        // ---- Formationen (mit SaltShader) ----
        for (PlacedSaltFormation pf : snap.formations) {
            float baseY = pf.position.y;
            float formH = pf.moundMesh.actualHeight * pf.scale;

            SaltShader shader = new SaltShader(
                    pf.type, baseY, formH,
                    sunDirection,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    pf.moundMesh.mesh,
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
