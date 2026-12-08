package com.dan.rayphong.weather;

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
 * <b>WeatherViewport</b> — animiertes 3D-Viewport mit vollständigem Wetter-System.
 *
 * <p>Rendert Terrain, optionale Bäume und ein {@link WeatherSystem} (Wolken,
 * Niederschlag, Nebel, Blitze) im RayPhong-Renderer. Architektonisch identisch
 * mit {@code ForestViewport}: 16ms EDT-Timer für Animations-State, Render-Thread
 * für die CPU-intensive 3D-Arbeit (wait/notify-Muster).</p>
 *
 * <h3>Render-Reihenfolge</h3>
 * <ol>
 *   <li>Himmel-Gradient (wetterabhängige Farben)</li>
 *   <li>Terrain (PhongShader)</li>
 *   <li>Bäume (animiert, PhongShader) — optional</li>
 *   <li>Nebel-Pass ({@link FogRenderer})</li>
 *   <li>Wolken ({@link ParticlesRenderer}) — optional</li>
 *   <li>Niederschlag ({@link ParticlesRenderer}) — optional</li>
 *   <li>Blitz-Overlay ({@link LightningBolt#render}) — optional</li>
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
public final class WeatherViewport extends JPanel {

    // ---------------------------------------------------------------- Kamera

    private final Camera camera = new Camera();

    // ---------------------------------------------------------------- Szene

    private final Mesh             terrain;
    private final List<PlacedTree> trees;   // leer = kein Wald
    private final WindField        wind;    // null = kein Wind (statische Szene)

    // ---------------------------------------------------------------- Wetter

    /** Aktuelles Wettersystem; volatile für thread-sicheren Austausch. */
    private volatile WeatherSystem weather;

    // ---- Materialien -------------------------------------------------------
    private final PhongMaterial terrainMat;

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running = true;
    private volatile Snapshot      pendingSnapshot;
    private boolean                dirty   = false;

    /** Simulations-Zeit (EDT-gebunden). */
    private float timeSeconds = 0f;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh          terrain;
        final Mesh[]        animatedTrees;   // null wenn keine Bäume
        final PlacedTree[]  placedTrees;
        final Camera        cam;
        final WeatherSystem weather;
        final int           width, height;

        Snapshot(Mesh terrain, Mesh[] animatedTrees, PlacedTree[] placed,
                 Camera cam, WeatherSystem weather, int w, int h) {
            this.terrain       = terrain;
            this.animatedTrees = animatedTrees;
            this.placedTrees   = placed;
            this.cam           = cam;
            this.weather       = weather;
            this.width         = w;
            this.height        = h;
        }
    }

    // ---------------------------------------------------------------- Konstruktoren

    /**
     * Vollständige Szene mit Wald und Wind.
     *
     * @param terrain Statischer Terrain-Mesh
     * @param trees   Platzierte Bäume (darf leer sein, aber nicht null)
     * @param wind    Wind-Feld für Baum-Animation
     * @param weather Startendes Wetter-System (kann später per {@link #setWeatherSystem} getauscht werden)
     */
    public WeatherViewport(Mesh terrain, List<PlacedTree> trees,
                           WindField wind, WeatherSystem weather) {
        this.terrain = terrain;
        this.trees   = trees != null ? trees : Collections.<PlacedTree>emptyList();
        this.wind    = wind;
        this.weather = weather;

        // ---- Kamera ---------------------------------------------------
        camera.setPitch(22f);
        camera.setYaw(30f);
        camera.setDistance(28f);
        camera.setTarget(new Vec3(0, 1.5f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Terrain-Material (Gras) -----------------------------------
        terrainMat = new PhongMaterial(
                new Color(0x2A, 0x5C, 0x20),
                Color.WHITE,
                0.20f, 0.75f, 0.05f, 8f);

        // ---- Swing --------------------------------------------------------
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
                float p = camera.getPitchRadians() + dy * 0.01f;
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

        // ---- 16ms-Timer (EDT) ------------------------------------------
        Timer animTimer = new Timer(16, e -> {
            float dt = 0.016f;
            timeSeconds += dt;
            WeatherSystem ws = weather;
            if (ws != null) ws.update(dt, timeSeconds);
            markDirty();
        });
        animTimer.start();

        // ---- Render-Thread ---------------------------------------------
        Thread rt = new Thread(this::renderLoop, "Weather-Render");
        rt.setDaemon(true);
        rt.start();
    }

    /**
     * Bequemer Konstruktor ohne Wald (nur Terrain + Wetter).
     */
    public WeatherViewport(Mesh terrain, WindField wind, WeatherSystem weather) {
        this(terrain, Collections.<PlacedTree>emptyList(), wind, weather);
    }

    // ---------------------------------------------------------------- Wetter-API

    /**
     * Tauscht das Wettersystem aus. Thread-sicher; kann jederzeit aufgerufen werden.
     *
     * @param ws Neues Wettersystem, oder {@code null} (dann kein Wetter-Effekt)
     */
    public void setWeatherSystem(WeatherSystem ws) {
        this.weather = ws;
    }

    public WeatherSystem getWeatherSystem() { return weather; }

    // ---------------------------------------------------------------- Render-Steuerung

    public void markDirty() {
        int w = Math.max(64, getWidth());
        int h = Math.max(64, getHeight());

        Mesh[]      animated = null;
        PlacedTree[] placed  = null;
        if (!trees.isEmpty() && wind != null) {
            animated = ForestAnimator.animateAll(trees, wind, timeSeconds);
            placed   = trees.toArray(new PlacedTree[0]);
        }

        Camera snapCam = cloneCamera(camera, w, h);
        Snapshot snap = new Snapshot(terrain, animated, placed, snapCam, weather, w, h);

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

        // ----------------------------------------------------------------
        // 1. Himmel-Gradient (wetterabhängig)
        // ----------------------------------------------------------------
        WeatherType wType = (snap.weather != null) ? snap.weather.getType() : WeatherType.CLEAR;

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

        // ---- Lichter (aus WeatherType angepasst) -------------------------
        float sunI  = wType.sunIntensity;
        float ambI  = wType.ambientIntensity;
        Color ambC  = deriveAmbient(wType);

        // Sonne und Füll-Licht
        PointLight sun  = new PointLight(new Vec3(12f, 22f, 10f), new Color(0xFF, 0xEE, 0xCC), sunI);
        PointLight fill = new PointLight(new Vec3(-8f, 10f, -6f), fillColor(wType),            sunI * 0.30f);
        List<PointLight> lights = java.util.Arrays.asList(sun, fill);

        // ----------------------------------------------------------------
        // 2. Terrain
        // ----------------------------------------------------------------
        Rasterizer.render(snap.terrain, Mat4.identity(), view, proj, img, zBuf,
                new PhongShader(terrainMat, eye, lights, ambC, ambI));

        // ----------------------------------------------------------------
        // 3. Bäume (animiert)
        // ----------------------------------------------------------------
        if (snap.animatedTrees != null) {
            for (int i = 0; i < snap.animatedTrees.length; i++) {
                PlacedTree pt  = snap.placedTrees[i];
                PhongMaterial m = crownMat(pt.type);
                Rasterizer.render(snap.animatedTrees[i], pt.modelMatrix, view, proj, img, zBuf,
                        new PhongShader(m, eye, lights, ambC, ambI));
            }
        }

        // ----------------------------------------------------------------
        // 4. Nebel-Pass
        // ----------------------------------------------------------------
        if (snap.weather != null) {
            FogRenderer.apply(img, zBuf, snap.weather.getFog(), cam.getNear(), cam.getFar());
        }

        // ----------------------------------------------------------------
        // 5. Wolken + Niederschlag (Partikel)
        // ----------------------------------------------------------------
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

        // ----------------------------------------------------------------
        // 6. Blitz-Overlay
        // ----------------------------------------------------------------
        if (snap.weather != null) {
            LightningBolt bolt = snap.weather.getLightning();
            if (bolt != null && bolt.active) {
                bolt.render(img, W, H);
            }
        }

        return img;
    }

    // ---------------------------------------------------------------- Hilfsmethoden

    /** Leitet die Ambient-Farbe aus dem Wettertyp ab. */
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

    /** Füll-Licht-Farbe je nach Wetter. */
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
        return new PhongMaterial(type.crownColor, Color.WHITE, 0.15f, 0.72f, 0.04f, 8f);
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
