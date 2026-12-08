package com.dan.rayphong.lod;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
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
import java.util.List;

/**
 * <b>LodViewport</b> — Animiertes 3D-Viewport für das Level-of-Detail-System.
 *
 * <h3>Render-Reihenfolge</h3>
 * <ol>
 *   <li>Himmel-Gradient (hellblau)</li>
 *   <li>Terrain ({@link PhongShader})</li>
 *   <li>LOD-Objekte ({@link LodRenderer#renderAll})</li>
 *   <li>LOD-Debug-Overlay (farbige Dots + Legende per {@link Graphics2D})</li>
 * </ol>
 *
 * <h3>Steuerung</h3>
 * <ul>
 *   <li>Linke Maustaste + Ziehen → Kamera drehen</li>
 *   <li>Mausrad → Zoom</li>
 *   <li>{@link #setLodScale(float)} → LOD-Schwellwert-Skala</li>
 *   <li>{@link #setShowOverlay(boolean)} → Overlay ein/aus</li>
 * </ul>
 *
 * @author com.dan
 */
public final class LodViewport extends JPanel {

    // ---------------------------------------------------------------- Konstanten

    private static final Color  SKY_TOP    = new Color(0x5A, 0x8A, 0xC8);
    private static final Color  SKY_BOT    = new Color(0xB8, 0xD4, 0xF0);
    private static final Color  AMB_COLOR  = new Color(0x28, 0x38, 0x50);
    private static final float  AMB_I      = 0.45f;

    // ---------------------------------------------------------------- Szene

    private final Mesh           terrain;
    private final List<LodObject> objects;
    private final PhongMaterial  terrainMat;

    // Statische Lichtquellen (Sonne + Fülllicht)
    private final List<PointLight> lights;

    // ---------------------------------------------------------------- Kamera + LOD

    private final Camera   camera = new Camera();
    private volatile float lodScale    = 1.0f;
    private volatile boolean showOverlay = true;

    // ---------------------------------------------------------------- Render-Loop

    private volatile BufferedImage frontBuffer;
    private volatile boolean       running  = true;
    private          boolean        dirty    = false;
    private volatile Snapshot       pendingSnapshot;

    private int lastMouseX, lastMouseY;

    // ---------------------------------------------------------------- Snapshot

    private static final class Snapshot {
        final Mesh           terrain;
        final List<LodObject> objects;
        final LodLevel[]     levels;
        final List<PointLight> lights;
        final Camera         cam;
        final int            width, height;
        final boolean        showOverlay;

        Snapshot(Mesh terrain, List<LodObject> objects, LodLevel[] levels,
                 List<PointLight> lights, Camera cam,
                 int width, int height, boolean showOverlay) {
            this.terrain     = terrain;
            this.objects     = objects;
            this.levels      = levels;
            this.lights      = lights;
            this.cam         = cam;
            this.width       = width;
            this.height      = height;
            this.showOverlay = showOverlay;
        }
    }

    // ---------------------------------------------------------------- Konstruktor

    /**
     * Erstellt ein LOD-Viewport mit Terrain und LOD-Objekten.
     *
     * @param terrain Statischer Terrain-Mesh (darf {@code null} sein)
     * @param objects Zu rendernde LOD-Objekte (nicht {@code null})
     */
    public LodViewport(Mesh terrain, List<LodObject> objects) {
        this.terrain = terrain;
        this.objects = (objects != null) ? objects : new ArrayList<LodObject>();

        // ---- Kamera ----------------------------------------------------------
        camera.setPitch(30f);
        camera.setYaw(35f);
        camera.setDistance(80f);
        camera.setTarget(new Vec3(0, 2f, 0));
        camera.setFovY(50f);
        camera.setFar(500f);

        // ---- Terrain-Material ------------------------------------------------
        terrainMat = new PhongMaterial(
                new Color(0x5A, 0x4A, 0x30),   // sandig-braun
                Color.WHITE,
                0.25f, 0.70f, 0.04f, 8f);

        // ---- Lichtquellen: Sonne + Fülllicht ---------------------------------
        lights = new ArrayList<PointLight>();
        lights.add(new PointLight(new Vec3(20f, 40f, 15f),
                new Color(0xFF, 0xF0, 0xD8), 1.10f));
        lights.add(new PointLight(new Vec3(-15f, 20f, -10f),
                new Color(0x80, 0xA0, 0xFF), 0.35f));

        // ---- Swing -----------------------------------------------------------
        setOpaque(true);
        setBackground(SKY_BOT);
        setPreferredSize(new Dimension(1100, 700));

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
                camera.setYawRadians(camera.getYawRadians() - dx * 0.010f);
                float pitch = camera.getPitchRadians() + dy * 0.010f;
                float lim   = (float) Math.toRadians(85.0);
                camera.setPitchRadians(Math.max(-lim, Math.min(lim, pitch)));
                markDirty();
            }
        });
        addMouseWheelListener(new MouseWheelListener() {
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                float d = camera.getDistance() + (float) e.getWheelRotation() * 2.5f;
                camera.setDistance(Math.max(5f, Math.min(200f, d)));
                markDirty();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { markDirty(); }
        });

        // ---- Animations-Timer (EDT, 16 ms) -----------------------------------
        new Timer(16, e -> markDirty()).start();

        // ---- Render-Thread ---------------------------------------------------
        Thread rt = new Thread(this::renderLoop, "LOD-Render");
        rt.setDaemon(true);
        rt.start();
    }

    // ---------------------------------------------------------------- API

    /** Setzt den LOD-Skalierungsfaktor. Thread-sicher. */
    public void setLodScale(float scale)       { this.lodScale    = Math.max(0.05f, scale); }

    /** Schaltet das LOD-Debug-Overlay ein oder aus. Thread-sicher. */
    public void setShowOverlay(boolean show)   { this.showOverlay = show; }

    // ---------------------------------------------------------------- Render-Steuerung

    private void markDirty() {
        final int w = Math.max(64, getWidth());
        final int h = Math.max(64, getHeight());

        Camera snapCam = cloneCamera(camera, w, h);
        Vec3   eye     = snapCam.getPosition();
        float  ls      = lodScale;
        boolean ov     = showOverlay;

        // LOD-Stufen auf dem EDT berechnen (thread-sicher, da objects unveränderlich)
        LodLevel[] levels = new LodLevel[objects.size()];
        for (int i = 0; i < objects.size(); i++) {
            levels[i] = LodSelector.select(objects.get(i).worldCenter, eye, ls);
        }

        Snapshot snap = new Snapshot(
                terrain,
                new ArrayList<LodObject>(objects),
                levels,
                new ArrayList<PointLight>(lights),
                snapCam, w, h, ov);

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
            SwingUtilities.invokeLater(new Runnable() {
                @Override public void run() {
                    frontBuffer = img;
                    repaint();
                }
            });
        }
    }

    // ---------------------------------------------------------------- Haupt-Render

    private BufferedImage renderSnapshot(Snapshot snap) {
        final int W = snap.width;
        final int H = snap.height;

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);

        // ---- 1. Himmel-Gradient ---------------------------------------------
        Graphics2D g2bg = img.createGraphics();
        g2bg.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, H, SKY_BOT));
        g2bg.fillRect(0, 0, W, H);
        g2bg.dispose();

        // ---- Z-Buffer --------------------------------------------------------
        float[] zBuf = new float[W * H];
        Arrays.fill(zBuf, Float.POSITIVE_INFINITY);

        Mat4 view = snap.cam.getView();
        Mat4 proj = snap.cam.getProjection();
        Vec3 eye  = snap.cam.getPosition();

        // ---- 2. Terrain -------------------------------------------------------
        if (snap.terrain != null) {
            Rasterizer.render(snap.terrain, Mat4.identity(),
                    view, proj, img, zBuf,
                    new PhongShader(terrainMat, eye, snap.lights, AMB_COLOR, AMB_I));
        }

        // ---- 3. LOD-Objekte --------------------------------------------------
        LodRenderer.renderAll(
                snap.objects, snap.levels,
                view, proj, eye,
                snap.lights, AMB_COLOR, AMB_I,
                img, zBuf);

        // ---- 4. LOD-Debug-Overlay --------------------------------------------
        if (snap.showOverlay) {
            drawLodOverlay(img, snap, view, proj);
        }

        return img;
    }

    // ---------------------------------------------------------------- LOD-Overlay

    /**
     * Zeichnet farbige Dots für jedes Objekt (nach aktiver Detailstufe gefärbt)
     * und eine Legende mit Stufenzähler und Dreieckssummen.
     */
    private static void drawLodOverlay(BufferedImage img, Snapshot snap,
                                        Mat4 view, Mat4 proj) {
        final int W = snap.width;
        final int H = snap.height;

        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // ---- Farbige Dots pro Objekt ----------------------------------------
        for (int i = 0; i < snap.objects.size(); i++) {
            LodObject obj   = snap.objects.get(i);
            LodLevel  level = snap.levels[i];
            int[] sc = project(obj.worldCenter, view, proj, W, H);
            if (sc == null) continue;

            g2.setColor(level.debugColor);
            g2.fillOval(sc[0] - 5, sc[1] - 5, 10, 10);
            g2.setColor(new Color(0, 0, 0, 140));
            g2.drawOval(sc[0] - 5, sc[1] - 5, 10, 10);
        }

        // ---- Legende ---------------------------------------------------------
        drawLegend(g2, snap, W, H);

        g2.dispose();
    }

    private static void drawLegend(Graphics2D g2, Snapshot snap, int W, int H) {
        LodLevel[] allLevels = LodLevel.values();
        int[]      counts    = new int[allLevels.length];
        int[]      triSums   = new int[allLevels.length];

        for (int i = 0; i < snap.objects.size(); i++) {
            LodLevel l = snap.levels[i];
            counts[l.ordinal()]++;
            triSums[l.ordinal()] += snap.objects.get(i).lodMesh.getTriangleCount(l);
        }

        // Hintergrund-Panel
        final int LEGEND_X   = W - 220;
        final int LEGEND_Y   = 10;
        final int LINE_H     = 22;
        final int PANEL_H    = allLevels.length * LINE_H + 10;

        g2.setColor(new Color(0, 0, 0, 168));
        g2.fillRoundRect(LEGEND_X - 6, LEGEND_Y - 4, 216, PANEL_H, 10, 10);

        g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        for (int i = 0; i < allLevels.length; i++) {
            LodLevel lv = allLevels[i];
            int y = LEGEND_Y + i * LINE_H + LINE_H / 2 + 2;

            // Farb-Chip
            g2.setColor(lv.debugColor);
            g2.fillOval(LEGEND_X, y - 5, 11, 11);
            g2.setColor(Color.BLACK);
            g2.drawOval(LEGEND_X, y - 5, 11, 11);

            // Text: Name, Anzahl, Dreieckssumme
            g2.setColor(Color.WHITE);
            g2.drawString(
                    String.format("%-8s %3d  %6d tri",
                            lv.name(), counts[i], triSums[i]),
                    LEGEND_X + 16, y + 4);
        }
    }

    /**
     * Projiziert einen Weltpunkt in Bildschirmkoordinaten.
     *
     * @return {@code int[]{sx, sy}} oder {@code null} wenn hinter der Kamera
     */
    private static int[] project(Vec3 world, Mat4 view, Mat4 proj, int W, int H) {
        Vec4 viewH   = view.transform(world, 1f);
        Vec3 viewPos = viewH.toVec3PerspectiveDivide();
        if (-viewPos.z <= 0f) return null;

        Vec4  clip = proj.transform(viewPos, 1f);
        if (clip.w <= 0f) return null;

        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        if (ndcX < -1.05f || ndcX > 1.05f || ndcY < -1.05f || ndcY > 1.05f) return null;

        int sx = (int)((ndcX *  0.5f + 0.5f)        * W);
        int sy = (int)((1f - (ndcY * 0.5f + 0.5f))  * H);
        return new int[]{sx, sy};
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
