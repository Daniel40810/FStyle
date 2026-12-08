package com.dan.flighthousemonitor;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.TerrainFactory;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.sky.StarField;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * <h2>FLighthouseMonitor — Leuchtturm als Alarmzentrale</h2>
 *
 * Ein Phong-beleuchteter Leuchtturm auf einer Felsklippe, dessen rotierender
 * Lichtkegel als echter Volumenstrahl über eine Nachtszene streicht. Datenpunkte
 * liegen als Objekte im Umkreis — der Lichtkegel enthüllt sie beim Vorbeistreichen.
 * Die Blinkfrequenz kodiert den Systemzustand (ruhig = langsames Blinken,
 * kritisch = hektisches Rot). Ein Nebel-Layer verdichtet sich bei schlechten
 * Kennzahlen. Ein Monitoring-Dashboard, das man aus zehn Metern Entfernung liest.
 *
 * <h3>Architektur</h3>
 * <ul>
 *   <li><b>3D-Pass (gecacht):</b> Geometrie wird über den Software-Rasterizer aus
 *       {@code com.dan.rayphong} in ein {@link BufferedImage} gerendert — aber nur,
 *       wenn sich Kamera, Größe, Qualität oder Model ändern. Das hält den
 *       Dauerbetrieb billig.</li>
 *   <li><b>2D-Overlay (pro Frame):</b> Volumenstrahl, Lichtpfütze auf dem Wasser,
 *       Nebelbänder, Enthüllungs-Glow, Beschriftungen und HUD werden über das
 *       gecachte Bild gemalt. Nur dieser Teil animiert.</li>
 * </ul>
 *
 * <p>Ein einziger 16-ms-{@link Timer} treibt alle Animationen. Ohne Bewegungsbedarf
 * ({@code animated == false}) steht er still.</p>
 *
 * @author com.dan
 */
public class FLighthouseMonitor extends JComponent {

    // ---- Weltgeometrie (Konstanten, in Weltkoordinaten) ---------------------

    private static final float SEA_Y = -2.0f;
    private static final float CLIFF_TOP_RADIUS = 1.75f;
    private static final float CLIFF_BOTTOM_RADIUS = 2.55f;
    private static final float CLIFF_DEPTH = 2.6f;

    private static final float TOWER_HEIGHT = 3.30f;
    private static final float TOWER_R_BOTTOM = 0.62f;
    private static final float TOWER_R_TOP = 0.42f;
    private static final float GALLERY_Y = TOWER_HEIGHT;
    private static final float LANTERN_Y = TOWER_HEIGHT + 0.10f;
    private static final float LANTERN_H = 0.72f;
    private static final float LANTERN_R = 0.38f;
    private static final float ROOF_H = 0.52f;

    /** Weltposition der Lampe — Ursprung des Volumenstrahls. */
    private static final Vec3 LAMP_POS =
            new Vec3(0f, LANTERN_Y + LANTERN_H * 0.5f, 0f);

    private static final float NEAR = 0.2f;
    private static final float FAR = 120f;
    private static final float FOV_Y_DEG = 46f;

    /** Ein Umlauf des Lichtkegels bei {@code rotationSpeed == 1} in Sekunden. */
    private static final float BASE_ROTATION_PERIOD_S = 6.0f;

    // ---- Model / Zustand ----------------------------------------------------

    private FLighthouseModel model = new DefaultFLighthouseModel();
    private FLighthouseStatus statusOverride = null;

    // ---- Bean-Properties ----------------------------------------------------

    private boolean animated = true;
    private float cameraYaw = 0.62f;
    private float cameraPitch = 0.34f;
    private float cameraDistance = 13.0f;
    private boolean orbitEnabled = true;

    private float beamHalfAngleDeg = 7.5f;
    private float beamLength = 8.5f;
    private float beamIntensity = 1.0f;
    private boolean twinBeam = true;
    private float beamTiltDeg = 6.0f;

    private boolean fogEnabled = true;
    private int fogLayers = 6;
    /** &lt; 0 = automatisch aus dem Status ableiten. */
    private float fogDensityOverride = -1f;

    private boolean showDataPoints = true;
    private boolean showLabels = true;
    private boolean showHud = true;
    private boolean showStars = true;

    private float renderQuality = 0.62f;
    private float ambientIntensity = 0.20f;
    private Color skyTopColor = new Color(0x05, 0x0A, 0x14);
    private Color skyHorizonColor = new Color(0x0E, 0x1E, 0x2C);
    private Color seaColor = new Color(0x07, 0x12, 0x1B);
    private Color rockColor = new Color(0x2A, 0x2F, 0x36);
    private Color towerColor = new Color(0xD6, 0xDC, 0xE2);
    private Color towerBandColor = new Color(0x8B, 0x00, 0x24);

    // ---- Laufzeit -----------------------------------------------------------

    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private long lastTickNanos = 0L;
    private double beamAngleRad = 0d;
    private double clockMs = 0d;
    private float lampPulse = 0f;
    private float fogPhase = 0f;

    private float[] reveal = new float[0];
    private boolean[] lit = new boolean[0];
    private int hoverIndex = -1;
    private FLighthouseStatus lastNotifiedStatus = null;

    private BufferedImage sceneImage;
    private float[] zBuffer;
    private boolean sceneDirty = true;
    private final Camera camera = new Camera();
    private final StarField stars = new StarField();
    private Mat4 viewMatrix;
    private Mat4 projMatrix;
    private int sceneW = 0;
    private int sceneH = 0;

    private boolean dragging = false;
    private int lastMouseX, lastMouseY;

    // Mesh-Cache (Geometrie ändert sich nie)
    private Mesh cliffMesh;
    private Mesh towerMesh;
    private Mesh bandMesh;
    private Mesh galleryMesh;
    private Mesh lanternMesh;
    private Mesh roofMesh;
    private Mesh lampMesh;
    private Mesh seaMesh;
    private Mesh nodeMesh;
    private Mesh postMesh;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            syncRevealArrays();
            sceneDirty = true;
            repaint();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            sceneDirty = true;
            repaint();
        }
    };

    // ------------------------------------------------------------- Konstruktor

    public FLighthouseMonitor() {
        setOpaque(true);
        setFocusable(true);
        setPreferredSize(new Dimension(720, 460));
        setMinimumSize(new Dimension(240, 180));
        setBackground(skyTopColor);

        model.addPropertyChangeListener(modelListener);
        syncRevealArrays();

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = orbitEnabled;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging) return;
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                setCameraYaw(cameraYaw + dx * 0.008f);
                setCameraPitch(cameraPitch + dy * 0.006f);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = hitTest(e.getX(), e.getY());
                if (idx != hoverIndex) {
                    hoverIndex = idx;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = hitTest(e.getX(), e.getY());
                if (idx >= 0) {
                    fireDataPointClicked(model.getDataPoint(idx));
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                setCameraDistance(cameraDistance * (1f + e.getWheelRotation() * 0.09f));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                sceneDirty = true;
                repaint();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        lastTickNanos = System.nanoTime();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        timer.stop();
        super.removeNotify();
    }

    // ------------------------------------------------------------- Animation

    private void ensureRunning() {
        if (animated && isDisplayable() && !timer.isRunning()) {
            lastTickNanos = System.nanoTime();
            timer.start();
        }
    }

    private void tick() {
        long now = System.nanoTime();
        float dt = (float) ((now - lastTickNanos) / 1_000_000_000d);
        lastTickNanos = now;
        if (dt <= 0f || dt > 0.25f) {
            dt = 0.016f;   // Sprung nach Fenster-Minimierung abfangen
        }
        clockMs += dt * 1000d;

        FLighthouseStatus st = getEffectiveStatus();
        if (st != lastNotifiedStatus) {
            lastNotifiedStatus = st;
            fireStatusChanged(st);
        }

        // Rotation des Lichtkegels
        double omega = 2 * Math.PI / (BASE_ROTATION_PERIOD_S / Math.max(0.05f, st.getRotationSpeed()));
        beamAngleRad = (beamAngleRad + omega * dt) % (2 * Math.PI);

        // Blink-Puls: gleiche Formel für alle Zustände, nur Periode und Schärfe
        // hängen am Status — ruhig atmet weich, kritisch zuckt hart.
        double phase = (clockMs % st.getBlinkPeriodMs()) / st.getBlinkPeriodMs();
        double raw = 0.5 + 0.5 * Math.cos(2 * Math.PI * phase);
        float sharpness = st.isAlarming() ? 5.5f : 2.2f;
        lampPulse = (float) Math.pow(raw, sharpness);

        fogPhase += dt * (0.09f + st.getFogDensity() * 0.22f);

        updateReveal(dt, st);
        repaint();
    }

    private void updateReveal(float dt, FLighthouseStatus st) {
        syncRevealArrays();
        int n = model.getDataPointCount();
        double half = Math.toRadians(beamHalfAngleDeg) * 1.9;  // Erfassungskeule etwas breiter als der sichtbare Kegel
        for (int i = 0; i < n; i++) {
            double az = Math.toRadians(model.getDataPoint(i).getAzimuthDeg());
            double d = wrapPi(az - beamAngleRad);
            boolean inside = Math.abs(d) < half;
            boolean insideTwin = twinBeam && Math.abs(wrapPi(az - beamAngleRad - Math.PI)) < half;

            if (inside || insideTwin) {
                reveal[i] = 1f;
                if (!lit[i]) {
                    lit[i] = true;
                    fireDataPointRevealed(model.getDataPoint(i));
                }
            } else {
                lit[i] = false;
                // kritische Punkte glimmen länger nach — sie sollen auffallen
                float decay = model.getDataPoint(i).getStatus().isAlarming() ? 0.55f : 1.05f;
                reveal[i] -= dt * decay;
                if (reveal[i] < 0f) reveal[i] = 0f;
            }
        }
    }

    private void syncRevealArrays() {
        int n = model.getDataPointCount();
        if (reveal.length != n) {
            float[] nr = new float[n];
            boolean[] nl = new boolean[n];
            System.arraycopy(reveal, 0, nr, 0, Math.min(reveal.length, n));
            System.arraycopy(lit, 0, nl, 0, Math.min(lit.length, n));
            reveal = nr;
            lit = nl;
        }
    }

    private static double wrapPi(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }

    // --------------------------------------------------------------- 3D-Pass

    private void ensureMeshes() {
        if (cliffMesh != null) return;
        cliffMesh = TerrainFactory.cliff(
                CLIFF_TOP_RADIUS, CLIFF_BOTTOM_RADIUS, CLIFF_DEPTH, 8, 30, 0.26f, 7L);
        towerMesh = MeshFactory.frustum(
                TOWER_R_BOTTOM, TOWER_R_TOP, TOWER_HEIGHT, 28, false, false);
        bandMesh = MeshFactory.frustum(
                TOWER_R_BOTTOM * 0.86f, TOWER_R_BOTTOM * 0.80f, TOWER_HEIGHT * 0.22f, 28, false, false);
        galleryMesh = MeshFactory.frustum(
                LANTERN_R * 1.55f, LANTERN_R * 1.55f, 0.10f, 24, true, true);
        lanternMesh = MeshFactory.frustum(
                LANTERN_R, LANTERN_R * 0.92f, LANTERN_H, 20, false, false);
        roofMesh = MeshFactory.cone(LANTERN_R * 1.25f, ROOF_H, 20);
        lampMesh = MeshFactory.sphere(0.20f, 10, 14);
        seaMesh = MeshFactory.plane(80f, 80f);
        nodeMesh = MeshFactory.sphere(0.17f, 8, 12);
        postMesh = MeshFactory.cylinder(0.030f, 0.55f, 8);
    }

    private void renderScene(int w, int h) {
        ensureMeshes();
        if (sceneImage == null || sceneW != w || sceneH != h) {
            sceneImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            zBuffer = new float[w * h];
            sceneW = w;
            sceneH = h;
        }

        FLighthouseStatus st = getEffectiveStatus();
        paintSky(sceneImage, w, h);
        Rasterizer.clearZBuffer(zBuffer);

        camera.setTarget(new Vec3(0f, 0.9f, 0f));
        camera.setYawRadians(cameraYaw);
        camera.setPitchRadians(cameraPitch);
        camera.setDistance(cameraDistance);
        camera.setFovY(FOV_Y_DEG);
        camera.setNear(NEAR);
        camera.setFar(FAR);
        camera.update(w, Math.max(1, h));
        Vec3 eye = camera.getPosition();
        viewMatrix = camera.getView();
        projMatrix = camera.getProjection();

        // Mondlicht (kühl, hoch von hinten links) + warmes Streulicht der Laterne.
        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(new Vec3(-14f, 18f, -10f),
                new Color(0xAE, 0xC6, 0xFF), 4.2f, 1f, 0.006f, 0.0008f));
        lights.add(new PointLight(LAMP_POS, st.getBeamColor(), 2.6f, 1f, 0.08f, 0.03f));
        // schwaches Gegenlicht vom Horizont, damit Silhouetten nicht absaufen
        lights.add(new PointLight(new Vec3(10f, 3f, 14f),
                new Color(0x2A, 0x4A, 0x66), 0.85f, 1f, 0.03f, 0.006f));

        Color ambient = FColors.blend(skyHorizonColor, st.getBeamColor(), 0.16f);

        // --- See ---
        drawMesh(seaMesh, Mat4.translation(0f, SEA_Y, 0f),
                new PhongMaterial(seaColor, new Color(0x6E, 0x9E, 0xC0), 0.30f, 0.32f, 0.20f, 130f),
                eye, lights, ambient);

        // --- Felsklippe ---
        drawMesh(cliffMesh, Mat4.identity(),
                new PhongMaterial(rockColor, new Color(0x60, 0x6A, 0x76), 0.24f, 0.85f, 0.16f, 10f),
                eye, lights, ambient);

        // --- Turmschaft + Signalband ---
        drawMesh(towerMesh, Mat4.identity(),
                new PhongMaterial(towerColor, Color.WHITE, 0.22f, 0.86f, 0.30f, 34f),
                eye, lights, ambient);
        drawMesh(bandMesh, Mat4.translation(0f, TOWER_HEIGHT * 0.42f, 0f),
                new PhongMaterial(towerBandColor, new Color(0xFF, 0x88, 0xA0), 0.26f, 0.80f, 0.34f, 40f),
                eye, lights, ambient);

        // --- Galerie, Laternenhaus, Dach ---
        drawMesh(galleryMesh, Mat4.translation(0f, GALLERY_Y, 0f),
                new PhongMaterial(new Color(0x3A, 0x44, 0x4E), new Color(0x9F, 0xB4, 0xC6),
                        0.22f, 0.70f, 0.45f, 50f),
                eye, lights, ambient);
        drawMesh(lanternMesh, Mat4.translation(0f, LANTERN_Y, 0f),
                new PhongMaterial(FColors.blend(st.getBeamColor(), Color.WHITE, 0.45f),
                        Color.WHITE, 0.55f, 0.55f, 0.85f, 90f),
                eye, lights, ambient);
        drawMesh(roofMesh, Mat4.translation(0f, LANTERN_Y + LANTERN_H, 0f),
                new PhongMaterial(new Color(0x24, 0x2B, 0x34), new Color(0x8E, 0xA2, 0xB4),
                        0.20f, 0.65f, 0.55f, 60f),
                eye, lights, ambient);

        // --- Lampe: emissiv, nicht beleuchtet ---
        final Color lampColor = FColors.blend(st.getBeamColor(), Color.WHITE, 0.55f);
        Rasterizer.render(lampMesh, Mat4.translation(LAMP_POS.x, LAMP_POS.y, LAMP_POS.z),
                viewMatrix, projMatrix, sceneImage, zBuffer, new EmissiveShader(lampColor));

        // --- Datenpunkte als Objekte im Umkreis ---
        if (showDataPoints) {
            int n = model.getDataPointCount();
            for (int i = 0; i < n; i++) {
                FLighthouseDataPoint dp = model.getDataPoint(i);
                Vec3 p = nodeWorldPos(dp);
                drawMesh(postMesh, Mat4.translation(p.x, SEA_Y, p.z),
                        new PhongMaterial(new Color(0x1C, 0x26, 0x30), new Color(0x60, 0x80, 0x98),
                                0.30f, 0.60f, 0.30f, 24f),
                        eye, lights, ambient);
                Color base = FColors.blend(dp.getStatus().getBeamColor(), new Color(0x10, 0x18, 0x20), 0.55f);
                drawMesh(nodeMesh, Mat4.translation(p.x, p.y, p.z),
                        new PhongMaterial(base, Color.WHITE, 0.35f, 0.70f, 0.60f, 55f),
                        eye, lights, ambient);
            }
        }

        sceneDirty = false;
    }

    private void drawMesh(Mesh mesh, Mat4 modelMat, PhongMaterial mat,
                          Vec3 eye, List<PointLight> lights, Color ambient) {
        PhongShader shader = new PhongShader(mat, eye, lights, ambient, ambientIntensity);
        Rasterizer.render(mesh, modelMat, viewMatrix, projMatrix, sceneImage, zBuffer, shader);
    }

    /** Weltposition der Datenpunkt-Kugel. */
    private Vec3 nodeWorldPos(FLighthouseDataPoint dp) {
        double a = Math.toRadians(dp.getAzimuthDeg());
        float d = dp.getDistance();
        return new Vec3((float) Math.sin(a) * d, SEA_Y + 0.55f, (float) Math.cos(a) * d);
    }

    private void paintSky(BufferedImage img, int w, int h) {
        Graphics2D g = img.createGraphics();
        try {
            g.setPaint(new GradientPaint(0, 0, skyTopColor, 0, h, skyHorizonColor));
            g.fillRect(0, 0, w, h);
            if (showStars) {
                // Funkeln bleibt ausgeschaltet: Das Bild wird bei jeder Bewegung neu
                // gerendert, ein zeitabhaengiger Stern wuerde dabei flackern statt
                // zu funkeln.
                stars.paint(g, w, h, h * 0.62f, 1f, 0f);
            }
        } finally {
            g.dispose();
        }
    }

    /** Emissiver Shader für die Lampe — Farbe unabhängig von Licht und Normale. */
    private static final class EmissiveShader implements Rasterizer.FragmentShader {
        private final int argb;

        EmissiveShader(Color c) {
            this.argb = c.getRGB();
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal) {
            return argb;
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
            return argb;
        }
    }

    // --------------------------------------------------------- Projektion 2D

    /**
     * Projiziert einen Weltpunkt in Komponenten-Koordinaten.
     *
     * @return {@code {x, y, sichtbar}} — {@code sichtbar &gt; 0}, wenn der Punkt
     *         vor der Near-Plane liegt; sonst sind x/y bedeutungslos.
     */
    private float[] project(Vec3 p, int compW, int compH) {
        if (viewMatrix == null || projMatrix == null || sceneW == 0) {
            return new float[]{0f, 0f, 0f};
        }
        Vec3 viewPos = viewMatrix.transform(p, 1f).toVec3PerspectiveDivide();
        com.dan.rayphong.Vec4 clip = projMatrix.transform(viewPos, 1f);
        if (clip.w <= 1e-4f) {
            return new float[]{0f, 0f, 0f};
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        float sx = (ndc.x * 0.5f + 0.5f) * sceneW;
        float sy = (1f - (ndc.y * 0.5f + 0.5f)) * sceneH;
        float kx = (float) compW / sceneW;
        float ky = (float) compH / sceneH;
        return new float[]{sx * kx, sy * ky, 1f};
    }

    private int hitTest(int mx, int my) {
        if (!showDataPoints || viewMatrix == null) return -1;
        int w = getWidth();
        int h = getHeight();
        int best = -1;
        double bestD = 26 * 26;
        int n = model.getDataPointCount();
        for (int i = 0; i < n; i++) {
            float[] s = project(nodeWorldPos(model.getDataPoint(i)), w, h);
            if (s[2] <= 0f) continue;
            double d = (s[0] - mx) * (s[0] - mx) + (s[1] - my) * (s[1] - my);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    // ------------------------------------------------------------- 2D-Overlay

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int iw = Math.max(80, Math.round(w * clamp(renderQuality, 0.25f, 1f)));
        int ih = Math.max(60, Math.round(h * clamp(renderQuality, 0.25f, 1f)));
        if (sceneDirty || sceneImage == null || sceneW != iw || sceneH != ih) {
            renderScene(iw, ih);
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g2.drawImage(sceneImage, 0, 0, w, h, null);

            FLighthouseStatus st = getEffectiveStatus();
            float fog = fogDensityOverride >= 0f ? fogDensityOverride : st.getFogDensity();

            paintBeam(g2, w, h, st, beamAngleRad);
            if (twinBeam) {
                paintBeam(g2, w, h, st, beamAngleRad + Math.PI);
            }
            if (fogEnabled) {
                paintFog(g2, w, h, st, fog);
            }
            paintLampGlow(g2, w, h, st);
            if (showDataPoints) {
                paintDataPoints(g2, w, h, st);
            }
            paintVignette(g2, w, h, fog);
            if (showHud) {
                paintHud(g2, w, h, st);
            }
        } finally {
            g2.dispose();
        }
    }

    /**
     * Volumenstrahl: der Lichtkegel wird als Weltraum-Keil aufgebaut (Ursprung
     * Lampe, Bogen am fernen Ende), in den Bildschirmraum projiziert und in
     * mehreren, zunehmend transparenten Lagen gefüllt. Dadurch bleibt der Strahl
     * perspektivisch korrekt und wirkt trotzdem wie streuende Luft.
     */
    private void paintBeam(Graphics2D g2, int w, int h, FLighthouseStatus st, double angle) {
        float[] o = project(LAMP_POS, w, h);
        if (o[2] <= 0f) return;

        float tilt = (float) Math.toRadians(beamTiltDeg);
        Color beam = st.getBeamColor();
        // Der Puls moduliert die Deckkraft — nie ganz aus, damit der Strahl
        // auch in der dunklen Phase als Achse lesbar bleibt.
        float energy = clamp((0.28f + 0.72f * lampPulse) * beamIntensity, 0f, 1.6f);

        // Weicher Rand: die Keule reicht deutlich über den nominellen Halbwinkel
        // hinaus, wird dort aber praktisch durchsichtig.
        float half = (float) Math.toRadians(beamHalfAngleDeg) * 2.4f;

        final int slices = 30;
        double step = 2 * half / slices;

        // Alle Endpunkte EINMAL projizieren und geteilt verwenden: benachbarte
        // Keilscheiben teilen sich dadurch exakt dieselbe Kante. Ohne das (und
        // ohne abgeschaltetes Antialiasing) entstehen entweder helle Streifen
        // durch doppelte Deckung oder dunkle Nähte durch Lücken.
        float[][] tip = new float[slices + 1][];
        for (int i = 0; i <= slices; i++) {
            tip[i] = project(beamTip(angle - half + step * i, tilt, beamLength), w, h);
        }

        float[] axis = tip[slices / 2];
        float radius = axis[2] > 0f
                ? Math.max(30f, (float) Math.hypot(axis[0] - o[0], axis[1] - o[1])) * 1.15f
                : Math.max(w, h) * 0.7f;
        java.awt.geom.Point2D.Float focus = new java.awt.geom.Point2D.Float(o[0], o[1]);

        Object aa = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        try {
            for (int i = 0; i < slices; i++) {
                if (tip[i][2] <= 0f || tip[i + 1][2] <= 0f) continue;

                // Querprofil: in der Mitte voll, zum Rand mit cos^n weich auslaufend
                double rel = (i + 0.5) / slices * 2d - 1d;   // -1 .. +1
                float fall = (float) Math.pow(Math.max(0d, Math.cos(rel * Math.PI * 0.5)), 3.0);
                float alpha = clamp(energy * 0.30f * fall, 0f, 0.8f);
                if (alpha <= 0.004f) continue;

                Path2D.Float wedge = new Path2D.Float();
                wedge.moveTo(o[0], o[1]);
                wedge.lineTo(tip[i][0], tip[i][1]);
                wedge.lineTo(tip[i + 1][0], tip[i + 1][1]);
                wedge.closePath();

                g2.setPaint(new RadialGradientPaint(focus, radius,
                        new float[]{0f, 0.28f, 1f},
                        new Color[]{
                                FColors.withAlpha(FColors.lighten(beam, 0.55f), alpha),
                                FColors.withAlpha(beam, alpha * 0.72f),
                                FColors.withAlpha(beam, 0f)}));
                g2.fill(wedge);
            }
        } finally {
            if (aa != null) {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa);
            }
        }

        // Kein zusätzlicher "Kernstrahl": eine gezeichnete Linie entlang der
        // Achse liest sich in dunklen Phasen wie ein Laser-Artefakt. Die Mitte
        // ist durch das cos^3-Querprofil ohnehin am hellsten.

        // Lichtpfütze dort, wo der Kegel das Wasser trifft
        paintSeaPool(g2, w, h, st, angle, energy);
    }

    /** Punkt auf der Strahlachse im Winkel {@code a}, um {@code tilt} geneigt. */
    private Vec3 beamTip(double a, float tilt, float len) {
        float ct = (float) Math.cos(tilt);
        return new Vec3(
                LAMP_POS.x + (float) Math.sin(a) * ct * len,
                LAMP_POS.y - (float) Math.sin(tilt) * len,
                LAMP_POS.z + (float) Math.cos(a) * ct * len);
    }

    /**
     * Lichtpfütze auf der Wasseroberfläche — ein Gitter aus Winkel- und
     * Abstandsscheiben mit weichem Querprofil und Ausblenden in die Ferne.
     * Wie beim Strahl werden die Gitterpunkte geteilt, damit weder Streifen
     * noch Nähte entstehen.
     */
    private void paintSeaPool(Graphics2D g2, int w, int h, FLighthouseStatus st,
                              double angle, float energy) {
        float half = (float) Math.toRadians(beamHalfAngleDeg) * 2.0f;
        float rIn = CLIFF_BOTTOM_RADIUS + 0.4f;
        float rOut = Math.max(rIn + 1f, beamLength * 1.15f);
        Color c = st.getBeamColor();

        final int slices = 20;
        final int rings = 6;
        float[][][] grid = new float[slices + 1][rings + 1][];
        for (int i = 0; i <= slices; i++) {
            double a = angle - half + 2 * half * i / slices;
            for (int r = 0; r <= rings; r++) {
                float d = rIn + (rOut - rIn) * ((float) r / rings);
                grid[i][r] = project(seaPoint(a, d), w, h);
            }
        }

        Object aa = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        try {
            for (int i = 0; i < slices; i++) {
                double rel = (i + 0.5) / slices * 2d - 1d;
                float fall = (float) Math.pow(Math.max(0d, Math.cos(rel * Math.PI * 0.5)), 2.4);
                if (fall <= 0.004f) continue;
                for (int r = 0; r < rings; r++) {
                    float t = (r + 0.5f) / rings;
                    float depthFade = (1f - t) * (1f - t * 0.5f);
                    float alpha = clamp(energy * 0.16f * fall * depthFade, 0f, 0.5f);
                    if (alpha <= 0.004f) continue;

                    float[] q0 = grid[i][r];
                    float[] q1 = grid[i + 1][r];
                    float[] q2 = grid[i + 1][r + 1];
                    float[] q3 = grid[i][r + 1];
                    if (q0[2] <= 0f || q1[2] <= 0f || q2[2] <= 0f || q3[2] <= 0f) continue;

                    Path2D.Float quad = new Path2D.Float();
                    quad.moveTo(q0[0], q0[1]);
                    quad.lineTo(q1[0], q1[1]);
                    quad.lineTo(q2[0], q2[1]);
                    quad.lineTo(q3[0], q3[1]);
                    quad.closePath();
                    g2.setColor(FColors.withAlpha(c, alpha));
                    g2.fill(quad);
                }
            }
        } finally {
            if (aa != null) {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa);
            }
        }
    }

    private Vec3 seaPoint(double a, float d) {
        return new Vec3((float) Math.sin(a) * d, SEA_Y + 0.03f, (float) Math.cos(a) * d);
    }

    /**
     * Nebel-Layer: mehrere horizontale Bänder, die mit steigender Dichte höher
     * reichen, dichter werden und sich gegenläufig verschieben. Bei
     * {@code density -> 1} schluckt der Nebel die Szene fast vollständig — genau
     * das ist die beabsichtigte Fernwirkung schlechter Kennzahlen.
     */
    private void paintFog(Graphics2D g2, int w, int h, FLighthouseStatus st, float density) {
        if (density <= 0.001f) return;
        Color tint = FColors.blend(skyHorizonColor, st.getBeamColor(), 0.22f);

        int layers = Math.max(1, fogLayers);
        for (int i = 0; i < layers; i++) {
            float t = (float) i / layers;
            // untere Bänder sind dichter, obere dünner
            float bandY = h * (0.42f + 0.58f * t);
            float bandH = h * (0.16f + 0.10f * (1f - t));
            float drift = (float) Math.sin(fogPhase * (0.6f + t * 0.8f) + i) * w * 0.06f;
            float a = density * (0.30f - 0.20f * t);
            if (a <= 0.002f) continue;

            // Dreistufiger Verlauf: durchsichtig → dicht → durchsichtig. Ein
            // zweistufiger Verlauf würde am unteren Rechteckrand auf die
            // Endfarbe klemmen und eine sichtbare Kante quer durchs Bild ziehen.
            float y0 = bandY - bandH;
            float y1 = bandY + bandH;
            if (y1 - y0 < 1f) continue;
            g2.setPaint(new java.awt.LinearGradientPaint(
                    new java.awt.geom.Point2D.Float(0, y0),
                    new java.awt.geom.Point2D.Float(0, y1),
                    new float[]{0f, 0.5f, 1f},
                    new Color[]{FColors.withAlpha(tint, 0f),
                            FColors.withAlpha(tint, a),
                            FColors.withAlpha(tint, 0f)}));
            g2.fillRect((int) drift - w, (int) y0, w * 3, (int) (y1 - y0));
        }

        // Grunddunst über der gesamten Szene
        g2.setPaint(new GradientPaint(0, h * 0.35f, FColors.withAlpha(tint, density * 0.10f),
                0, h, FColors.withAlpha(tint, density * 0.42f)));
        g2.fillRect(0, 0, w, h);
    }

    private void paintLampGlow(Graphics2D g2, int w, int h, FLighthouseStatus st) {
        float[] s = project(LAMP_POS, w, h);
        if (s[2] <= 0f) return;
        float r = Math.max(18f, Math.min(w, h) * (0.05f + 0.06f * lampPulse));
        Color c = FColors.lighten(st.getBeamColor(), 0.35f);
        g2.setPaint(new RadialGradientPaint(
                new java.awt.geom.Point2D.Float(s[0], s[1]), r,
                new float[]{0f, 0.30f, 1f},
                new Color[]{FColors.withAlpha(Color.WHITE, 0.55f + 0.40f * lampPulse),
                        FColors.withAlpha(c, 0.45f * (0.4f + 0.6f * lampPulse)),
                        FColors.withAlpha(c, 0f)}));
        g2.fill(new Ellipse2D.Float(s[0] - r, s[1] - r, r * 2, r * 2));
    }

    private void paintDataPoints(Graphics2D g2, int w, int h, FLighthouseStatus st) {
        syncRevealArrays();
        Font labelFont = FTheme.getInstance().getFont(FFontRole.LABEL);
        if (labelFont == null) labelFont = getFont();
        if (labelFont == null) labelFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

        int n = model.getDataPointCount();
        for (int i = 0; i < n; i++) {
            FLighthouseDataPoint dp = model.getDataPoint(i);
            float[] s = project(nodeWorldPos(dp), w, h);
            if (s[2] <= 0f) continue;

            float rv = reveal[i];
            boolean hovered = (i == hoverIndex);
            if (rv <= 0.01f && !hovered) continue;

            float vis = hovered ? Math.max(rv, 0.85f) : rv;
            Color dc = dp.getStatus().getBeamColor();

            // Enthüllungs-Halo
            float r = 10f + 26f * vis;
            g2.setPaint(new RadialGradientPaint(
                    new java.awt.geom.Point2D.Float(s[0], s[1]), r,
                    new float[]{0f, 0.45f, 1f},
                    new Color[]{FColors.withAlpha(FColors.lighten(dc, 0.5f), 0.75f * vis),
                            FColors.withAlpha(dc, 0.35f * vis),
                            FColors.withAlpha(dc, 0f)}));
            g2.fill(new Ellipse2D.Float(s[0] - r, s[1] - r, r * 2, r * 2));

            // Kern
            g2.setColor(FColors.withAlpha(FColors.lighten(dc, 0.6f), 0.55f + 0.45f * vis));
            g2.fill(new Ellipse2D.Float(s[0] - 3.2f, s[1] - 3.2f, 6.4f, 6.4f));

            if (!showLabels) continue;

            // Beschriftung als Glas-Pille, am Rand eingeklemmt
            String line1 = dp.getLabel();
            String line2 = dp.getFormattedValue();
            g2.setFont(labelFont);
            FontMetrics fm = g2.getFontMetrics();
            int tw = Math.max(fm.stringWidth(line1), fm.stringWidth(line2));
            int thh = fm.getHeight() * 2 + 8;
            int pw = tw + 18;
            float px = clamp(s[0] + 14f, 4f, w - pw - 4f);
            float py = clamp(s[1] - thh - 12f, 4f, h - thh - 4f);

            float pa = 0.85f * vis;
            RoundRectangle2D.Float pill =
                    new RoundRectangle2D.Float(px, py, pw, thh, 12f, 12f);
            g2.setColor(FColors.withAlpha(new Color(0x0A, 0x12, 0x1A), pa * 0.82f));
            g2.fill(pill);
            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(FColors.withAlpha(dc, pa * 0.85f));
            g2.draw(pill);

            g2.setColor(FColors.withAlpha(new Color(0xC8, 0xD4, 0xDE), pa));
            g2.drawString(line1, px + 9, py + fm.getAscent() + 4);
            g2.setColor(FColors.withAlpha(FColors.lighten(dc, 0.45f), pa));
            g2.drawString(line2, px + 9, py + fm.getAscent() + fm.getHeight() + 4);

            // Verbindungslinie Punkt → Pille
            g2.setColor(FColors.withAlpha(dc, pa * 0.5f));
            g2.drawLine((int) s[0], (int) s[1], (int) px, (int) (py + thh));
        }
    }

    private void paintVignette(Graphics2D g2, int w, int h, float fog) {
        float r = Math.max(w, h) * 0.78f;
        g2.setPaint(new RadialGradientPaint(
                new java.awt.geom.Point2D.Float(w * 0.5f, h * 0.5f), r,
                new float[]{0.55f, 1f},
                new Color[]{new Color(0, 0, 0, 0),
                        new Color(0, 0, 0, (int) (110 + 60 * fog))}));
        g2.fillRect(0, 0, w, h);
    }

    /**
     * HUD: Zustandstext, Blink-Punkt (synchron zur Laterne) und Gesundheitsbalken.
     * Bewusst groß und kontrastreich — das ist der Teil, den man aus zehn Metern
     * Entfernung noch entziffern soll.
     */
    private void paintHud(Graphics2D g2, int w, int h, FLighthouseStatus st) {
        Color c = st.getBeamColor();
        int pad = 16;
        int baseY = h - pad;

        Font title = FTheme.getInstance().getFont(FFontRole.TITLE);
        if (title == null) title = new Font(Font.SANS_SERIF, Font.BOLD, 20);
        title = title.deriveFont(Font.BOLD, Math.max(16f, Math.min(30f, h * 0.055f)));

        // Blink-Punkt
        float dot = Math.max(8f, h * 0.018f);
        float dx = pad + dot;
        float dy = baseY - dot * 1.4f;
        float ga = 0.25f + 0.75f * lampPulse;
        g2.setPaint(new RadialGradientPaint(
                new java.awt.geom.Point2D.Float(dx, dy), dot * 2.6f,
                new float[]{0f, 1f},
                new Color[]{FColors.withAlpha(c, 0.38f * ga), FColors.withAlpha(c, 0f)}));
        g2.fill(new Ellipse2D.Float(dx - dot * 2.6f, dy - dot * 2.6f, dot * 5.2f, dot * 5.2f));
        g2.setColor(FColors.withAlpha(FColors.lighten(c, 0.4f), 0.35f + 0.65f * lampPulse));
        g2.fill(new Ellipse2D.Float(dx - dot * 0.5f, dy - dot * 0.5f, dot, dot));

        // Zustandstext
        g2.setFont(title);
        FontMetrics fm = g2.getFontMetrics();
        String text = st.getLabel().toUpperCase();
        float tx = dx + dot * 2.2f;
        g2.setColor(FColors.withAlpha(Color.BLACK, 0.55f));
        g2.drawString(text, tx + 1.5f, dy + fm.getAscent() * 0.36f + 1.5f);
        g2.setColor(FColors.lighten(c, 0.35f));
        g2.drawString(text, tx, dy + fm.getAscent() * 0.36f);

        // Gesundheitsbalken
        float bw = Math.min(w * 0.34f, 260f);
        float bh = Math.max(5f, h * 0.011f);
        float bx = w - pad - bw;
        float by = baseY - bh * 2f;
        double health = model.getSystemHealth();
        g2.setColor(new Color(0xFF, 0xFF, 0xFF, 34));
        g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
        g2.setPaint(new GradientPaint(bx, by, FColors.darken(c, 0.25f), bx + bw, by, FColors.lighten(c, 0.35f)));
        g2.fill(new RoundRectangle2D.Float(bx, by, bw * clamp((float) health, 0f, 1f), bh, bh, bh));

        Font small = title.deriveFont(Font.PLAIN, Math.max(10f, title.getSize2D() * 0.48f));
        g2.setFont(small);
        FontMetrics sfm = g2.getFontMetrics();
        String hs = Math.round(health * 100d) + " % Systemgesundheit";
        g2.setColor(new Color(0xA8, 0xB6, 0xC2));
        g2.drawString(hs, bx + bw - sfm.stringWidth(hs), by - 6);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ------------------------------------------------------- Bean-Properties

    public FLighthouseModel getModel() {
        return model;
    }

    public void setModel(FLighthouseModel model) {
        if (model == null) throw new IllegalArgumentException("model == null");
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        syncRevealArrays();
        sceneDirty = true;
        repaint();
    }

    /** Erzwungener Zustand, überschreibt den Model-Zustand. {@code null} = Model folgen. */
    public FLighthouseStatus getStatusOverride() {
        return statusOverride;
    }

    public void setStatusOverride(FLighthouseStatus status) {
        this.statusOverride = status;
        sceneDirty = true;
        repaint();
    }

    /** Tatsächlich wirksamer Zustand (Override oder Model). */
    public FLighthouseStatus getEffectiveStatus() {
        return statusOverride != null ? statusOverride : model.getStatus();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (animated) {
            ensureRunning();
        } else {
            timer.stop();
        }
        repaint();
    }

    public float getCameraYaw() { return cameraYaw; }

    public void setCameraYaw(float yaw) {
        this.cameraYaw = yaw;
        sceneDirty = true;
        repaint();
    }

    public float getCameraPitch() { return cameraPitch; }

    public void setCameraPitch(float pitch) {
        this.cameraPitch = clamp(pitch, -0.25f, 1.15f);
        sceneDirty = true;
        repaint();
    }

    public float getCameraDistance() { return cameraDistance; }

    public void setCameraDistance(float d) {
        this.cameraDistance = clamp(d, 5f, 40f);
        sceneDirty = true;
        repaint();
    }

    public boolean isOrbitEnabled() { return orbitEnabled; }

    public void setOrbitEnabled(boolean b) { this.orbitEnabled = b; }

    /** Halber Öffnungswinkel des sichtbaren Lichtkegels in Grad. */
    public float getBeamHalfAngleDeg() { return beamHalfAngleDeg; }

    public void setBeamHalfAngleDeg(float deg) {
        this.beamHalfAngleDeg = clamp(deg, 1f, 45f);
        repaint();
    }

    public float getBeamLength() { return beamLength; }

    public void setBeamLength(float len) {
        this.beamLength = clamp(len, 1f, 40f);
        repaint();
    }

    public float getBeamIntensity() { return beamIntensity; }

    public void setBeamIntensity(float v) {
        this.beamIntensity = clamp(v, 0f, 2f);
        repaint();
    }

    /** Zweiter, um 180° versetzter Strahl (klassische Doppeloptik). */
    public boolean isTwinBeam() { return twinBeam; }

    public void setTwinBeam(boolean b) {
        this.twinBeam = b;
        repaint();
    }

    /** Neigung des Strahls nach unten in Grad. */
    public float getBeamTiltDeg() { return beamTiltDeg; }

    public void setBeamTiltDeg(float deg) {
        this.beamTiltDeg = clamp(deg, -20f, 40f);
        repaint();
    }

    public boolean isFogEnabled() { return fogEnabled; }

    public void setFogEnabled(boolean b) {
        this.fogEnabled = b;
        repaint();
    }

    public int getFogLayers() { return fogLayers; }

    public void setFogLayers(int n) {
        this.fogLayers = Math.max(1, Math.min(16, n));
        repaint();
    }

    /** Nebeldichte 0..1; negativ = automatisch aus dem Status. */
    public float getFogDensityOverride() { return fogDensityOverride; }

    public void setFogDensityOverride(float d) {
        this.fogDensityOverride = d < 0f ? -1f : clamp(d, 0f, 1f);
        repaint();
    }

    public boolean isShowDataPoints() { return showDataPoints; }

    public void setShowDataPoints(boolean b) {
        this.showDataPoints = b;
        sceneDirty = true;
        repaint();
    }

    public boolean isShowLabels() { return showLabels; }

    public void setShowLabels(boolean b) {
        this.showLabels = b;
        repaint();
    }

    public boolean isShowHud() { return showHud; }

    public void setShowHud(boolean b) {
        this.showHud = b;
        repaint();
    }

    public boolean isShowStars() { return showStars; }

    public void setShowStars(boolean b) {
        this.showStars = b;
        sceneDirty = true;
        repaint();
    }

    /**
     * Interne Render-Auflösung als Anteil der Komponentengröße (0.25 … 1.0).
     * Kleinere Werte = deutlich schnellerer 3D-Pass, weichere Kanten.
     */
    public float getRenderQuality() { return renderQuality; }

    public void setRenderQuality(float q) {
        this.renderQuality = clamp(q, 0.25f, 1f);
        sceneDirty = true;
        repaint();
    }

    public float getAmbientIntensity() { return ambientIntensity; }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 1f);
        sceneDirty = true;
        repaint();
    }

    public Color getSkyTopColor() { return skyTopColor; }

    public void setSkyTopColor(Color c) {
        this.skyTopColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getSkyHorizonColor() { return skyHorizonColor; }

    public void setSkyHorizonColor(Color c) {
        this.skyHorizonColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getSeaColor() { return seaColor; }

    public void setSeaColor(Color c) {
        this.seaColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getRockColor() { return rockColor; }

    public void setRockColor(Color c) {
        this.rockColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getTowerColor() { return towerColor; }

    public void setTowerColor(Color c) {
        this.towerColor = c;
        sceneDirty = true;
        repaint();
    }

    public Color getTowerBandColor() { return towerBandColor; }

    public void setTowerBandColor(Color c) {
        this.towerBandColor = c;
        sceneDirty = true;
        repaint();
    }

    /** Aktueller Winkel des Lichtkegels in Grad (nur lesend, animiert). */
    public float getBeamAngleDeg() {
        return (float) Math.toDegrees(beamAngleRad);
    }

    public void setBeamAngleDeg(float deg) {
        this.beamAngleRad = Math.toRadians(deg);
        repaint();
    }

    // ------------------------------------------------------------- Listener

    public void addFLighthouseMonitorListener(FLighthouseMonitorListener l) {
        listenerList.add(FLighthouseMonitorListener.class, l);
    }

    public void removeFLighthouseMonitorListener(FLighthouseMonitorListener l) {
        listenerList.remove(FLighthouseMonitorListener.class, l);
    }

    private void fireDataPointRevealed(FLighthouseDataPoint dp) {
        FLighthouseMonitorListener[] ls =
                listenerList.getListeners(FLighthouseMonitorListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].dataPointRevealed(this, dp);
        }
    }

    private void fireDataPointClicked(FLighthouseDataPoint dp) {
        FLighthouseMonitorListener[] ls =
                listenerList.getListeners(FLighthouseMonitorListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].dataPointClicked(this, dp);
        }
    }

    private void fireStatusChanged(FLighthouseStatus st) {
        FLighthouseMonitorListener[] ls =
                listenerList.getListeners(FLighthouseMonitorListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].statusChanged(this, st);
        }
    }
}
