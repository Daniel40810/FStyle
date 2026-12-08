package com.dan.rayphong.fjord;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.water.WaterSurface;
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
 * <b>FjordViewport</b> — interaktives 3D-Panel f&uuml;r die Fjordk&uuml;ste im
 * RayPhong-Renderer.
 *
 * <p>Rendert Kliffformationen mit dem {@link FjordShader} (Gesteinsb&auml;nder,
 * Kronen, Wasserlinien-Sheen) beidseits eines ruhigen Wasserkanals, dessen
 * Oberfl&auml;che &uuml;ber {@link WaterSurface} als kleine, ged&auml;mpfte
 * Gerstner-See animiert wird — fjordtypisch nur ein sanftes Kr&auml;useln,
 * keine Brandung wie an einer offenen K&uuml;ste. Anders als bei allen
 * bisherigen Wasser-Demos wird die Oberfl&auml;che hier <b>nicht</b> mit
 * {@link com.dan.rayphong.water.FresnelWaterShader} transparent gerendert
 * (das br&auml;uchte zwei getrennte Renderdurchg&auml;nge, siehe dessen
 * Javadoc), sondern bewusst einfach mit einem stark reflektierenden,
 * blickdichten {@link PhongMaterial} — bei einem dunklen, tiefen Fjord
 * sieht man ohnehin nicht auf den Grund, nur den gespiegelten Himmel.</p>
 *
 * <p>Architektur ansonsten identisch zu {@link com.dan.rayphong.canyon.CanyonViewport}:
 * EDT-Timer → Snapshot → Render-Thread → {@code repaint()}.</p>
 *
 * @author com.dan
 */
public final class FjordViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private volatile List<PlacedCliff> cliffs;

    // ---- Wasser ----
    private final WaterSurface water = new WaterSurface();
    private final float        waterSize;
    private static final int   WATER_RES = 46;

    // ---- Lichter (k&uuml;hles, bedecktes Nordlicht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Wassermaterial (dunkel, stark reflektierend statt transparent) ----
    private final PhongMaterial waterMat;

    // ---- Nebel/Dunst (Fjorde sind selten klar) ----
    private volatile FogParams mistParams;

    // ---- Himmel (bedeckt, k&uuml;hl) ----
    private volatile Color skyTop    = new Color(0x6C, 0x78, 0x84);
    private volatile Color skyBottom = new Color(0xB8, 0xC4, 0xCC);

    // ---------------------------------------------------------------- Render-Loop

    private final long             startNanos = System.nanoTime();
    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh              waterMesh;
        final PlacedCliff[]     cliffs;
        final Camera            cam;
        final FogParams         fog;
        final Color             skyTop, skyBottom;
        final int               width, height;

        Snapshot(Mesh waterMesh, PlacedCliff[] cliffs, Camera cam,
                 FogParams fog, Color skyTop, Color skyBottom,
                 int width, int height) {
            this.waterMesh = waterMesh;
            this.cliffs    = cliffs;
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
     * @param waterSize Seitenl&auml;nge des Wasserfelds (typ. {@code areaLength} der Szene)
     * @param cliffs    Platzierte Formationen aus {@link FjordFactory}
     */
    public FjordViewport(float waterSize, List<PlacedCliff> cliffs) {
        this.waterSize = waterSize;
        this.cliffs    = cliffs;

        // ---- Wasser: ruhige Fjord-See, kaum Seegang ----
        water.setAmplitude(0.10f);
        water.setWavelength(7.0f);
        water.setChoppiness(0.30f);
        water.setSpeed(0.55f);
        water.setWindDirection(20f);
        water.setSpread(30f);
        water.setWaveCount(4);
        water.setSeed(0xF30D_1234L);

        // ---- Kamera (leicht erh&ouml;ht, l&auml;ngs durch den Kanal blickend) ----
        camera.setPitch(12f);
        camera.setYaw(15f);
        camera.setDistance(38f);
        camera.setTarget(new Vec3(0, 3f, 0));
        camera.setFovY(50f);
        camera.setFar(700f);

        // ---- Lichter (bedecktes, diffuses Nordlicht — kaum harte Schlagschatten) ----
        sunLight  = new PointLight(new Vec3(15f, 40f, -10f),
                new Color(0xE8, 0xEC, 0xF0), 3.2f);
        fillLight = new PointLight(new Vec3(-18f, 14f, 20f),
                new Color(0x90, 0xA0, 0xAC), 1.4f);

        ambientColor     = new Color(0x60, 0x6C, 0x78);
        ambientIntensity = 0.46f;

        // ---- Wassermaterial (dunkel, spiegelnd — kein Blick auf den Grund) ----
        waterMat = PhongMaterial.glossy(new Color(0x14, 0x28, 0x30))
                .withReflection(0.38f);

        // ---- Nebel (feucht, k&uuml;hl — typisch f&uuml;r einen Fjord) ----
        mistParams = new FogParams(new Color(0xA8, 0xB8, 0xC0), 0.0060f, 12f, 260f);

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
                camera.setDistance(Math.max(8f, Math.min(100f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 33 ms Timer — Wasseranimation braucht h&ouml;here Taktrate als reine Kamerarotation ----
        Timer animTimer = new Timer(33, e -> {
            camera.setYawRadians(camera.getYawRadians() + 0.0003f);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Fjord-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Kliff-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setCliffs(List<PlacedCliff> cliffs) {
        this.cliffs = cliffs;
        markDirty();
    }

    public void setFog(FogParams fog) {
        this.mistParams = fog;
        markDirty();
    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        float t = (System.nanoTime() - startNanos) / 1_000_000_000f;
        Mesh waterMesh = water.buildMesh(waterSize, WATER_RES, t, 1.6f);

        Camera snapCam = cloneCamera(camera, w, h);
        PlacedCliff[] cliffArr = cliffs.toArray(new PlacedCliff[0]);

        Snapshot snap = new Snapshot(waterMesh, cliffArr, snapCam,
                mistParams, skyTop, skyBottom, w, h);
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

        // Himmel-Gradient (bedeckt, k&uuml;hl)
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

        // ---- Wasserkanal ----
        Rasterizer.render(
                snap.waterMesh,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(waterMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Kliffformationen (mit FjordShader) ----
        for (PlacedCliff pc : snap.cliffs) {
            float baseY  = pc.position.y;
            float cliffH = pc.cliffMesh.actualHeight * pc.scale;

            FjordShader shader = new FjordShader(
                    pc.type, baseY, cliffH,
                    eye, lights, ambientColor, ambientIntensity);

            Rasterizer.render(
                    pc.cliffMesh.mesh,
                    pc.modelMatrix,
                    view, proj, img, zBuf,
                    shader);
        }

        // ---- Nebel ----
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
