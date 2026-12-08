package com.dan.rayphong.jungle;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.particles.ParticleSystem;
import com.dan.rayphong.particles.ParticlesRenderer;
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
 * <b>JungleViewport</b> — animiertes 3D-Panel f&uuml;r den Nebeldschungel.
 *
 * <p>Wie im Namen gefordert eine direkte Kombination aus {@code forest} und
 * {@code weather}: die Baum-Animation l&auml;uft &uuml;ber {@link
 * com.dan.rayphong.forest.WindField} + {@link JungleAnimator} exakt wie in
 * {@link com.dan.rayphong.forest.ForestViewport}, w&auml;hrend die namensgebende
 * Nebelstimmung direkt &uuml;ber {@link com.dan.rayphong.weather.FogParams}/
 * {@link com.dan.rayphong.weather.FogRenderer} (dichter, bodennaher
 * Post-Process-Dunst) plus einen {@link MistWispEmitter}-{@link
 * ParticleSystem} (treibende Nebelschwaden zwischen den St&auml;mmen) erzeugt
 * wird — beides unver&auml;ndert aus dem Weather-System &uuml;bernommen, nicht
 * neu erfunden.</p>
 *
 * <p>Materialien bleiben bewusst so einfach wie bei Forest: {@link
 * PhongMaterial} pro Typ statt eines eigenen {@code FragmentShader} — dieses
 * Biom lebt von der Atmosph&auml;re, nicht von Oberfl&auml;chendetail.</p>
 *
 * @author com.dan
 */
public final class JungleViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private final Mesh terrain;
    private volatile List<PlacedJungleTree> trees;
    private final WindField wind;
    private final ParticleSystem mistSystem;

    // ---- Lichter (ged&auml;mpftes, gr&uuml;nlich gefiltertes Kronendach-Licht) ----
    private final PointLight sunLight;
    private final PointLight fillLight;
    private final Color      ambientColor;
    private final float      ambientIntensity;

    // ---- Materialien ----
    private final PhongMaterial terrainMat;

    // ---- Dunst (dicht, bodennah — das Signature-Merkmal des Bioms) ----
    private volatile FogParams hazeParams;

    // ---- Himmel ----
    private volatile Color skyTop    = new Color(0x28, 0x38, 0x2C);
    private volatile Color skyBottom = new Color(0x8C, 0x9C, 0x84);

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    private float timeSeconds = 0f;
    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh                   terrain;
        final Mesh[]                 animatedTrees;
        final PlacedJungleTree[]     placedTrees;
        final ParticleSystem         mistSystem;
        final Camera                 cam;
        final FogParams              haze;
        final Color                  skyTop, skyBottom;
        final int                    width, height;

        Snapshot(Mesh terrain, Mesh[] animatedTrees, PlacedJungleTree[] placedTrees,
                 ParticleSystem mistSystem, Camera cam, FogParams haze,
                 Color skyTop, Color skyBottom, int width, int height) {
            this.terrain       = terrain;
            this.animatedTrees = animatedTrees;
            this.placedTrees   = placedTrees;
            this.mistSystem    = mistSystem;
            this.cam           = cam;
            this.haze          = haze;
            this.skyTop        = skyTop;
            this.skyBottom     = skyBottom;
            this.width         = width;
            this.height        = height;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param terrain    Statischer Terrain-Mesh (Waldboden)
     * @param trees      Platzierte Pflanzen aus {@link JungleFactory}
     * @param areaHalf   Halbe Seitenl&auml;nge des Dschungelgebiets (f&uuml;r Nebel-Spawn)
     */
    public JungleViewport(Mesh terrain, List<PlacedJungleTree> trees, float areaHalf) {
        this.terrain = terrain;
        this.trees   = trees;

        // ---- Kamera ----
        camera.setPitch(16f);
        camera.setYaw(28f);
        camera.setDistance(24f);
        camera.setTarget(new Vec3(0, 2.5f, 0));
        camera.setFovY(50f);
        camera.setFar(300f);

        // ---- Wind (sanft — schwere, feuchte Kronen schwingen tr&auml;ge) ----
        wind = new WindField(35f, 0.25f, 0x4A17_9BEEL);

        // ---- Nebelschwaden (MistWispEmitter, siehe Klassenjavadoc) ----
        MistWispEmitter mistEmitter = new MistWispEmitter(
                0, 0, areaHalf * 0.9f,
                0.3f, 3.2f,
                40f, 0.3f,
                0xB0_C8_D8_C0, 3.5f, 7.0f,
                50f, 90f,
                0.35f, 0x9BEE_4A17L);
        mistSystem = new ParticleSystem(mistEmitter, 60);

        // ---- Lichter ----
        sunLight  = new PointLight(new Vec3(10f, 26f, 8f),
                new Color(0xC8, 0xD8, 0xB0), 2.4f);
        fillLight = new PointLight(new Vec3(-10f, 9f, -8f),
                new Color(0x70, 0x94, 0x7C), 1.2f);

        ambientColor     = new Color(0x18, 0x24, 0x1C);
        ambientIntensity = 0.44f;

        // ---- Terrain-Material (feuchter Dschungelboden) ----
        terrainMat = new PhongMaterial(
                new Color(0x24, 0x40, 0x20),
                Color.WHITE,
                0.20f, 0.72f, 0.04f, 6f);

        // ---- Dunst (dicht, bodennah) ----
        hazeParams = new FogParams(new Color(0xA8, 0xB8, 0xA0), 0.020f, 4f, 90f);

        // ---- Swing ----
        setOpaque(true);
        setBackground(new Color(0x14, 0x1C, 0x14));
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
                camera.setYawRadians(camera.getYawRadians() - dx * 0.01f);
                float newPitch = camera.getPitchRadians() + dy * 0.01f;
                float limit = (float) Math.toRadians(80);
                camera.setPitchRadians(Math.max(-limit, Math.min(limit, newPitch)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float newDist = camera.getDistance() + e.getWheelRotation() * 1.0f;
                camera.setDistance(Math.max(4f, Math.min(60f, newDist)));
                markDirty();
            }
        });
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                markDirty();
            }
        });

        // ---- 16 ms Timer — treibt Wind-Zeit + Nebelschwaden ----
        Timer animTimer = new Timer(16, e -> {
            timeSeconds += 0.016f;
            mistSystem.update(0.016f, timeSeconds);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ----
        Thread renderThread = new Thread(this::renderLoop, "Jungle-Render");
        renderThread.setDaemon(true);
        renderThread.start();
    }

    // ---------------------------------------------------------------- &Ouml;ffentliche Setter

    /** Tauscht die Vegetations-Szene aus (Hot-Swap). EDT-Aufruf. */
    public void setTrees(List<PlacedJungleTree> trees) {
        this.trees = trees;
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

        List<PlacedJungleTree> currentTrees = trees;
        Mesh[]             animated = JungleAnimator.animateAll(currentTrees, wind, timeSeconds);
        PlacedJungleTree[] placed   = currentTrees.toArray(new PlacedJungleTree[0]);

        Camera snapCam = cloneCamera(camera, w, h);

        Snapshot snap = new Snapshot(terrain, animated, placed, mistSystem,
                snapCam, hazeParams, skyTop, skyBottom, w, h);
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

        // ---- Terrain ----
        Rasterizer.render(
                snap.terrain,
                Mat4.identity(),
                view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambientColor, ambientIntensity));

        // ---- Vegetation ----
        for (int i = 0; i < snap.animatedTrees.length; i++) {
            PlacedJungleTree pt    = snap.placedTrees[i];
            Mesh             aMesh = snap.animatedTrees[i];

            PhongMaterial mat = crownMat(pt.type);

            Rasterizer.render(
                    aMesh,
                    pt.modelMatrix,
                    view, proj, img, zBuf,
                    new PhongShader(mat, eye, lights, ambientColor, ambientIntensity));
        }

        // ---- Nebelschwaden (Partikel, &uuml;ber der soliden Geometrie) ----
        if (snap.mistSystem != null) {
            ParticlesRenderer.render(snap.mistSystem, eye, view, proj, img, zBuf);
        }

        // ---- Dunst (Post-Process, ganz zuletzt) ----
        if (snap.haze != null) {
            FogRenderer.apply(img, zBuf, snap.haze, cam.getNear(), cam.getFar());
        }

        return img;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private PhongMaterial crownMat(JungleTreeType type) {
        return new PhongMaterial(
                type.crownColor,
                Color.WHITE,
                0.16f, 0.70f, 0.04f, 8f);
    }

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
