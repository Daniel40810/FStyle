package com.dan.rayphong.grass;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.forest.ForestAnimator;
import com.dan.rayphong.forest.PlacedTree;
import com.dan.rayphong.forest.TreeType;
import com.dan.rayphong.forest.WindField;
import com.dan.rayphong.particles.ParticleSystem;
import com.dan.rayphong.particles.ParticlesRenderer;
import com.dan.rayphong.weather.FogRenderer;
import com.dan.rayphong.weather.LightningBolt;
import com.dan.rayphong.weather.WeatherSystem;
import com.dan.rayphong.weather.WeatherType;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * <b>GrassViewport</b> — animiertes 3D-Viewport mit Terrain, Gras, optionalem
 * Wald und optionalem Wetter-System.
 *
 * <h3>Render-Reihenfolge</h3>
 * <ol>
 *   <li>Himmel-Gradient (wetterabhängig)</li>
 *   <li>Terrain (PhongShader)</li>
 *   <li>Gras-Mesh (GrassShader, windanimiert)</li>
 *   <li>Bäume (PhongShader, optional)</li>
 *   <li>Nebel-Pass (FogRenderer, optional)</li>
 *   <li>Wolken + Niederschlag (ParticlesRenderer, optional)</li>
 *   <li>Blitz-Overlay (LightningBolt, optional)</li>
 * </ol>
 *
 * <h3>Interaktion</h3>
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera-Orbit</li>
 *   <li>Mausrad → Zoom</li>
 * </ul>
 *
 * @author com.dan
 */
public final class GrassViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private final Mesh             terrain;
    private final List<PlacedTree> trees;
    private final WindField        wind;

    // ---------------------------------------------------------------- Gras

    /** Aktuelles Grasfeld; volatile für thread-sicheren Austausch. */
    private volatile GrassField grassField;

    private final float windDirDeg;
    private final float windStrength;

    // ---------------------------------------------------------------- Wetter

    /** Aktuelles Wettersystem; volatile für thread-sicheren Austausch. */
    private volatile WeatherSystem weather;

    // ---------------------------------------------------------------- Materialien

    private final PhongMaterial terrainMat;

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running  = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty    = false;

    private float timeSeconds = 0f;
    private int   lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh          terrain;
        final Mesh          animatedGrass;    // null wenn kein Gras
        final GrassType     grassType;        // für GrassShader
        final Mesh[]        animatedTrees;    // null wenn keine Bäume
        final PlacedTree[]  placedTrees;
        final Camera        cam;
        final WeatherSystem weather;
        final int           width, height;

        Snapshot(Mesh terrain,
                 Mesh animatedGrass, GrassType grassType,
                 Mesh[] animatedTrees, PlacedTree[] placedTrees,
                 Camera cam, WeatherSystem weather,
                 int w, int h) {
            this.terrain        = terrain;
            this.animatedGrass  = animatedGrass;
            this.grassType      = grassType;
            this.animatedTrees  = animatedTrees;
            this.placedTrees    = placedTrees;
            this.cam            = cam;
            this.weather        = weather;
            this.width          = w;
            this.height         = h;
        }
    }

    // ---------------------------------------------------------------- Konstruktoren

    /**
     * Vollständige Szene mit Gras, Wald, Wind und frei w&auml;hlbarem
     * Terrain-Material.
     *
     * <p>Zus&auml;tzlicher Konstruktor gegen&uuml;ber der urspr&uuml;nglichen Fassung:
     * das satte Gras-Gr&uuml;n war zuvor fest verdrahtet, was f&uuml;r andere Grastypen
     * (z.B. staubig-trockene Savanne, siehe {@code SavannaDemo}) nicht passt.
     * Die beiden &auml;lteren Konstruktoren unten bleiben unver&auml;ndert erhalten
     * und delegieren mit dem alten Gras-Gr&uuml;n als Default.</p>
     *
     * @param terrain      Statischer Terrain-Mesh
     * @param trees        Platzierte Bäume (darf leer sein, aber nicht null)
     * @param wind         Wind-Feld für Baum-Animation
     * @param weather      Start-Wettersystem (austauschbar via {@link #setWeatherSystem})
     * @param grass        Grasfeld (austauschbar via {@link #setGrassField})
     * @param windDirDeg   Windrichtung für Gras-Animation (Grad)
     * @param windStrength Wind-Stärke für Gras-Animation (0–1)
     * @param terrainMat   Terrain-Material (z.B. trockener Erdboden statt Wiesengr&uuml;n)
     */
    public GrassViewport(Mesh terrain, List<PlacedTree> trees,
                         WindField wind, WeatherSystem weather,
                         GrassField grass,
                         float windDirDeg, float windStrength,
                         PhongMaterial terrainMat) {
        this.terrain      = terrain;
        this.trees        = (trees != null) ? trees : Collections.<PlacedTree>emptyList();
        this.wind         = wind;
        this.weather      = weather;
        this.grassField   = grass;
        this.windDirDeg   = windDirDeg;
        this.windStrength = windStrength;

        // ---- Kamera ---------------------------------------------------
        camera.setPitch(22f);
        camera.setYaw(30f);
        camera.setDistance(28f);
        camera.setTarget(new Vec3(0, 1.5f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Terrain-Material ------------------------------------------
        this.terrainMat = terrainMat;

        // ---- Swing ---------------------------------------------------
        setOpaque(true);
        setBackground(new Color(0x0E, 0x16, 0x26));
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
                float p   = camera.getPitchRadians() + dy * 0.01f;
                float lim = (float) Math.toRadians(80);
                camera.setPitchRadians(Math.max(-lim, Math.min(lim, p)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float d = camera.getDistance() + e.getWheelRotation() * 0.8f;
                camera.setDistance(Math.max(5f, Math.min(80f, d)));
                markDirty();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { markDirty(); }
        });

        // ---- 16ms-Timer (EDT) ----------------------------------------
        Timer animTimer = new Timer(16, e -> {
            float dt = 0.016f;
            timeSeconds += dt;
            WeatherSystem ws = weather;
            if (ws != null) ws.update(dt, timeSeconds);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread -------------------------------------------
        Thread rt = new Thread(this::renderLoop, "Grass-Render");
        rt.setDaemon(true);
        rt.start();
    }

    /** Default-Terrain-Material (Wiesengr&uuml;n) — bisheriges festes Terrain-Aussehen. */
    private static final PhongMaterial DEFAULT_TERRAIN_MAT = new PhongMaterial(
            new Color(0x2A, 0x5C, 0x20),
            Color.WHITE,
            0.20f, 0.75f, 0.05f, 8f);

    /**
     * Urspr&uuml;nglicher Konstruktor (vor Einf&uuml;hrung des Terrain-Material-Parameters).
     * Nutzt weiterhin das feste Gras-Gr&uuml;n.
     */
    public GrassViewport(Mesh terrain, List<PlacedTree> trees,
                         WindField wind, WeatherSystem weather,
                         GrassField grass,
                         float windDirDeg, float windStrength) {
        this(terrain, trees, wind, weather, grass, windDirDeg, windStrength,
             DEFAULT_TERRAIN_MAT);
    }

    /**
     * Bequemer Konstruktor ohne Wald.
     */
    public GrassViewport(Mesh terrain, WindField wind, WeatherSystem weather,
                         GrassField grass, float windDirDeg, float windStrength) {
        this(terrain, Collections.<PlacedTree>emptyList(), wind, weather,
             grass, windDirDeg, windStrength, DEFAULT_TERRAIN_MAT);
    }

    // ---------------------------------------------------------------- API

    /**
     * Tauscht das Grasfeld aus. Thread-sicher; kann jederzeit aufgerufen werden.
     */
    public void setGrassField(GrassField gf) { this.grassField = gf; }
    public GrassField getGrassField() { return grassField; }

    /**
     * Tauscht das Wettersystem aus. Thread-sicher.
     */
    public void setWeatherSystem(WeatherSystem ws) { this.weather = ws; }
    public WeatherSystem getWeatherSystem() { return weather; }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        // ---- Bäume animieren ----------------------------------------
        Mesh[]      animTrees  = null;
        PlacedTree[] placed    = null;
        if (!trees.isEmpty() && wind != null) {
            animTrees = ForestAnimator.animateAll(trees, wind, timeSeconds);
            placed    = trees.toArray(new PlacedTree[0]);
        }

        // ---- Gras animieren -----------------------------------------
        Mesh      animGrass = null;
        GrassType grassType = null;
        GrassField gf = grassField;
        if (gf != null && !gf.blades.isEmpty()) {
            animGrass = GrassAnimator.animate(gf, windDirDeg, windStrength, timeSeconds);
            grassType = gf.type;
        }

        Camera   snapCam = cloneCamera(camera, w, h);
        Snapshot snap    = new Snapshot(terrain, animGrass, grassType,
                                        animTrees, placed, snapCam, weather, w, h);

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

    // ---------------------------------------------------------------- Haupt-Render

    private BufferedImage renderSnapshot(Snapshot snap) {
        final int W = snap.width;
        final int H = snap.height;

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);

        // ------------------------------------------------------------ 1. Himmel
        WeatherType wType = (snap.weather != null)
                ? snap.weather.getType() : WeatherType.CLEAR;

        Graphics2D g2bg = img.createGraphics();
        g2bg.setPaint(new GradientPaint(0, 0, wType.skyTop, 0, H, wType.skyBot));
        g2bg.fillRect(0, 0, W, H);
        g2bg.dispose();

        // Z-Buffer
        float[] zBuf = new float[W * H];
        Arrays.fill(zBuf, Float.POSITIVE_INFINITY);

        Camera cam  = snap.cam;
        Mat4   view = cam.getView();
        Mat4   proj = cam.getProjection();
        Vec3   eye  = cam.getPosition();

        // ---- Lichter (wetterabhängig) --------------------------------
        float sunI = wType.sunIntensity;
        Color ambC = deriveAmbient(wType);
        float ambI = wType.ambientIntensity;

        PointLight sun  = new PointLight(new Vec3(12f, 22f, 10f),
                new Color(0xFF, 0xEE, 0xCC), sunI);
        PointLight fill = new PointLight(new Vec3(-8f, 10f, -6f),
                fillColor(wType), sunI * 0.30f);
        List<PointLight> lights = java.util.Arrays.asList(sun, fill);

        // ------------------------------------------------------------ 2. Terrain
        Rasterizer.render(snap.terrain, Mat4.identity(), view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambC, ambI));

        // ------------------------------------------------------------ 3. Gras
        if (snap.animatedGrass != null && snap.grassType != null) {
            GrassShader gs = new GrassShader(snap.grassType, eye, lights, ambC, ambI);
            Rasterizer.render(snap.animatedGrass, Mat4.identity(), view, proj,
                    img, zBuf, gs);
        }

        // ------------------------------------------------------------ 4. Bäume
        if (snap.animatedTrees != null) {
            for (int i = 0; i < snap.animatedTrees.length; i++) {
                PlacedTree  pt = snap.placedTrees[i];
                PhongMaterial m = crownMat(pt.type);
                Rasterizer.render(snap.animatedTrees[i], pt.modelMatrix,
                        view, proj, img, zBuf,
                        new PhongShader(m, eye, lights, ambC, ambI));
            }
        }

        // ------------------------------------------------------------ 5. Nebel
        if (snap.weather != null) {
            FogRenderer.apply(img, zBuf, snap.weather.getFog(),
                    cam.getNear(), cam.getFar());
        }

        // ------------------------------------------------------------ 6. Partikel
        if (snap.weather != null) {
            ParticleSystem clouds = snap.weather.getCloudSystem();
            if (clouds != null) {
                ParticlesRenderer.render(clouds, eye, view, proj, img, zBuf);
            }
            ParticleSystem precip = snap.weather.getPrecipSystem();
            if (precip != null) {
                ParticlesRenderer.render(precip, eye, view, proj, img, zBuf);
            }
        }

        // ------------------------------------------------------------ 7. Blitz
        if (snap.weather != null) {
            LightningBolt bolt = snap.weather.getLightning();
            if (bolt != null && bolt.active) {
                bolt.render(img, W, H);
            }
        }

        return img;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    private static Color deriveAmbient(WeatherType t) {
        switch (t) {
            case THUNDERSTORM: return new Color(0x05, 0x08, 0x14);
            case RAIN:         return new Color(0x0A, 0x12, 0x20);
            case OVERCAST:     return new Color(0x14, 0x18, 0x22);
            case FOG:          return new Color(0x20, 0x24, 0x28);
            case SNOW:
            case BLIZZARD:     return new Color(0x22, 0x28, 0x30);
            default:           return new Color(0x10, 0x18, 0x24);
        }
    }

    private static Color fillColor(WeatherType t) {
        switch (t) {
            case THUNDERSTORM: return new Color(0x44, 0x55, 0xAA);
            case SNOW:
            case BLIZZARD:     return new Color(0xC0, 0xD0, 0xFF);
            case FOG:          return new Color(0xA0, 0xA8, 0xB0);
            default:           return new Color(0x88, 0xAA, 0xFF);
        }
    }

    private PhongMaterial crownMat(TreeType type) {
        return new PhongMaterial(type.crownColor, Color.WHITE,
                0.15f, 0.72f, 0.04f, 8f);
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
