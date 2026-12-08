package com.dan.rayphong.fire;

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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * <b>FireViewport</b> — animiertes 3D-Viewport mit Feuer, Terrain, optionalem
 * Wald und optionalem Wetter-System.
 *
 * <h3>Render-Reihenfolge</h3>
 * <ol>
 *   <li>Himmel-Gradient (wetterabhängig)</li>
 *   <li>Terrain (PhongShader + Feuer-PointLight)</li>
 *   <li>Bäume (PhongShader + Feuer-PointLight, optional)</li>
 *   <li>Hitze-Verzerrung ({@link HeatDistortion}, Screen-Space Post-Process)</li>
 *   <li>Nebel-Pass ({@link FogRenderer}, optional)</li>
 *   <li>Flammen-Partikel</li>
 *   <li>Funken-Partikel</li>
 *   <li>Rauch-Partikel</li>
 *   <li>Wetter-Partikel (Wolken, Niederschlag, optional)</li>
 *   <li>Blitz-Overlay (optional)</li>
 * </ol>
 *
 * <p>Das flackernde Feuer-{@link PointLight} wird in die Lichtliste
 * für Terrain und Bäume eingebunden — so wird die Szene authentisch
 * vom Feuer beleuchtet.</p>
 *
 * @author com.dan
 */
public final class FireViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private final Mesh             terrain;
    private final List<PlacedTree> trees;
    private final WindField        wind;

    // ---------------------------------------------------------------- Feuer + Wetter

    /** Aktuelles Feuersystem; volatile für thread-sicheren Austausch. */
    private volatile FireSystem    fire;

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
        final Mesh[]        animatedTrees;
        final PlacedTree[]  placedTrees;
        final Camera        cam;
        final WeatherSystem weather;

        // Feuer-Zustand (alles auf dem EDT erfasst)
        final PointLight    fireLight;      // null wenn kein Feuer
        final ParticleSystem flameSys;
        final ParticleSystem sparkSys;
        final ParticleSystem smokeSys;
        final Vec3          firePos;        // für HeatDistortion
        final float         flameHeight;
        final float         heatAmplitude;

        final int width, height;

        Snapshot(Mesh terrain, Mesh[] animatedTrees, PlacedTree[] placedTrees,
                 Camera cam, WeatherSystem weather,
                 PointLight fireLight,
                 ParticleSystem flameSys, ParticleSystem sparkSys, ParticleSystem smokeSys,
                 Vec3 firePos, float flameHeight, float heatAmplitude,
                 int w, int h) {
            this.terrain       = terrain;
            this.animatedTrees = animatedTrees;
            this.placedTrees   = placedTrees;
            this.cam           = cam;
            this.weather       = weather;
            this.fireLight     = fireLight;
            this.flameSys      = flameSys;
            this.sparkSys      = sparkSys;
            this.smokeSys      = smokeSys;
            this.firePos       = firePos;
            this.flameHeight   = flameHeight;
            this.heatAmplitude = heatAmplitude;
            this.width         = w;
            this.height        = h;
        }
    }

    // ---------------------------------------------------------------- Konstruktoren

    /**
     * Vollständige Szene mit Feuer, optionalem Wald und optionalem Wetter.
     *
     * @param terrain  Statischer Terrain-Mesh
     * @param trees    Platzierte Bäume (darf leer sein, aber nicht null)
     * @param wind     Wind-Feld für Baum-Animation
     * @param weather  Start-Wettersystem (austauschbar via {@link #setWeatherSystem})
     * @param fire     Start-Feuersystem   (austauschbar via {@link #setFireSystem})
     */
    public FireViewport(Mesh terrain, List<PlacedTree> trees,
                        WindField wind, WeatherSystem weather,
                        FireSystem fire) {
        this.terrain = terrain;
        this.trees   = (trees != null) ? trees : Collections.<PlacedTree>emptyList();
        this.wind    = wind;
        this.weather = weather;
        this.fire    = fire;

        // ---- Kamera (etwas näher und tiefer für Feuer-Perspektive) ----------
        camera.setPitch(18f);
        camera.setYaw(25f);
        camera.setDistance(22f);
        camera.setTarget(new Vec3(0, 1.0f, 0));
        camera.setFovY(55f);
        camera.setFar(500f);

        // ---- Terrain-Material -----------------------------------------------
        terrainMat = new PhongMaterial(
                new Color(0x28, 0x50, 0x1C),
                Color.WHITE,
                0.20f, 0.75f, 0.05f, 8f);

        // ---- Swing ----------------------------------------------------------
        setOpaque(true);
        setBackground(new Color(0x08, 0x0C, 0x14));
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
                camera.setDistance(Math.max(4f, Math.min(70f, d)));
                markDirty();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { markDirty(); }
        });

        // ---- 16ms-Timer (EDT) -----------------------------------------------
        Timer animTimer = new Timer(16, e -> {
            float dt = 0.016f;
            timeSeconds += dt;
            WeatherSystem ws = weather;
            if (ws != null) ws.update(dt, timeSeconds);
            FireSystem fs = fire;
            if (fs != null) fs.update(dt, timeSeconds);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ---------------------------------------------------
        Thread rt = new Thread(this::renderLoop, "Fire-Render");
        rt.setDaemon(true);
        rt.start();
    }

    /**
     * Bequemer Konstruktor ohne Wald.
     */
    public FireViewport(Mesh terrain, WindField wind,
                        WeatherSystem weather, FireSystem fire) {
        this(terrain, Collections.<PlacedTree>emptyList(), wind, weather, fire);
    }

    // ---------------------------------------------------------------- API

    /** Tauscht das Feuersystem aus. Thread-sicher. */
    public void setFireSystem(FireSystem fs)    { this.fire    = fs; }
    public FireSystem getFireSystem()           { return fire;       }

    /** Tauscht das Wettersystem aus. Thread-sicher. */
    public void setWeatherSystem(WeatherSystem ws) { this.weather = ws; }
    public WeatherSystem getWeatherSystem()        { return weather;    }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        // ---- Bäume animieren ------------------------------------------------
        Mesh[]      animTrees = null;
        PlacedTree[] placed   = null;
        if (!trees.isEmpty() && wind != null) {
            animTrees = ForestAnimator.animateAll(trees, wind, timeSeconds);
            placed    = trees.toArray(new PlacedTree[0]);
        }

        // ---- Feuer-Zustand auf dem EDT erfassen (thread-sicher) -------------
        FireSystem   fs           = fire;
        PointLight   fireLight    = null;
        ParticleSystem flameSys   = null;
        ParticleSystem sparkSys   = null;
        ParticleSystem smokeSys   = null;
        Vec3         firePos      = null;
        float        flameHeight  = 0f;
        float        heatAmp      = 0f;

        if (fs != null) {
            fireLight   = fs.getFireLight();
            flameSys    = fs.getFlameSystem();
            sparkSys    = fs.getSparkSystem();
            smokeSys    = fs.getSmokeSystem();
            firePos     = fs.getPosition();
            flameHeight = fs.getType().flameHeight;
            heatAmp     = fs.getType().heatAmplitude;
        }

        Camera   snapCam = cloneCamera(camera, w, h);
        Snapshot snap    = new Snapshot(
                terrain, animTrees, placed, snapCam, weather,
                fireLight, flameSys, sparkSys, smokeSys,
                firePos, flameHeight, heatAmp, w, h);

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

        // --------------------------------------------------------- 1. Himmel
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

        // ---- Lichtliste: Sonne + Füll + Feuer --------------------------------
        float sunI = wType.sunIntensity;
        Color ambC = deriveAmbient(wType);
        float ambI = wType.ambientIntensity;

        PointLight sun  = new PointLight(new Vec3(12f, 22f, 10f),
                new Color(0xFF, 0xEE, 0xCC), sunI);
        PointLight fill = new PointLight(new Vec3(-8f, 10f, -6f),
                fillColor(wType), sunI * 0.30f);

        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(sun);
        lights.add(fill);
        // Feuerlicht flackert mit und beleuchtet Terrain + Bäume
        if (snap.fireLight != null) {
            lights.add(snap.fireLight);
        }

        // --------------------------------------------------------- 2. Terrain
        Rasterizer.render(snap.terrain, Mat4.identity(), view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambC, ambI));

        // --------------------------------------------------------- 3. Bäume
        if (snap.animatedTrees != null) {
            for (int i = 0; i < snap.animatedTrees.length; i++) {
                PlacedTree  pt = snap.placedTrees[i];
                PhongMaterial m = crownMat(pt.type);
                Rasterizer.render(snap.animatedTrees[i], pt.modelMatrix,
                        view, proj, img, zBuf,
                        new PhongShader(m, eye, lights, ambC, ambI));
            }
        }

        // ----------------------------------------- 4. Hitze-Verzerrung (Post-Process)
        if (snap.firePos != null && snap.heatAmplitude >= 0.5f) {
            HeatDistortion.apply(img, zBuf,
                    snap.firePos, snap.flameHeight, snap.heatAmplitude,
                    view, proj, timeSeconds);
        }

        // --------------------------------------------------------- 5. Nebel
        if (snap.weather != null) {
            FogRenderer.apply(img, zBuf, snap.weather.getFog(),
                    cam.getNear(), cam.getFar());
        }

        // --------------------------------------------------------- 6–8. Feuer-Partikel
        if (snap.flameSys != null) {
            ParticlesRenderer.render(snap.flameSys, eye, view, proj, img, zBuf);
        }
        if (snap.sparkSys != null) {
            ParticlesRenderer.render(snap.sparkSys, eye, view, proj, img, zBuf);
        }
        if (snap.smokeSys != null) {
            ParticlesRenderer.render(snap.smokeSys, eye, view, proj, img, zBuf);
        }

        // ----------------------------------------- 9–10. Wetter-Partikel + Blitz
        if (snap.weather != null) {
            ParticleSystem clouds = snap.weather.getCloudSystem();
            if (clouds != null) {
                ParticlesRenderer.render(clouds, eye, view, proj, img, zBuf);
            }
            ParticleSystem precip = snap.weather.getPrecipSystem();
            if (precip != null) {
                ParticlesRenderer.render(precip, eye, view, proj, img, zBuf);
            }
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
            case THUNDERSTORM: return new Color(0x04, 0x06, 0x10);
            case RAIN:         return new Color(0x08, 0x10, 0x1C);
            case OVERCAST:     return new Color(0x12, 0x16, 0x20);
            case FOG:          return new Color(0x1E, 0x22, 0x26);
            case SNOW:
            case BLIZZARD:     return new Color(0x20, 0x26, 0x2E);
            default:           return new Color(0x0E, 0x16, 0x22);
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
