package com.dan.fregattachart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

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
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * <h2>FRegattaChart — Rangliste als Segelregatta</h2>
 *
 * <p>Jeder Datensatz ist ein Phong-schattiertes Segelboot auf einer animierten
 * Wasserfläche. Die Position auf der Bahn entspricht dem Wert, die
 * <b>Blähung der Segel</b> der Änderungsrate: schnelle Aufsteiger segeln mit prallem,
 * stark gewölbtem Tuch und deutlicher Krängung, Nachzügler mit schlaffem, flatterndem
 * Segel. <b>Kielwasser-Spuren</b> zeichnen den bisher gefahrenen Weg, <b>Bojen</b>
 * markieren Meilensteine, und beim Erreichen der Ziellinie läuft eine
 * <b>Zieleinlauf-Animation</b> (Lichtblitz, auslaufende Ringe, Rangabzeichen).</p>
 *
 * <p>Gerendert wird mit dem Software-Rasterizer aus {@code com.dan.rayphong} in einen
 * internen Puffer (Auflösung über {@link #setRenderScale(float)} steuerbar), darüber
 * liegt ein 2D-Overlay im F-Glas-Look mit Rangliste, Beschriftungen und Hover-Tooltip.
 * Ein einziger 16-ms-{@link Timer} treibt sämtliche Animationen; die 3D-Neuberechnung
 * wird auf {@link #setTargetFps(int)} gedrosselt.</p>
 *
 * <p>Interaktion: Ziehen = Orbit, Mausrad = Zoom, Klick = Boot auswählen,
 * Hover = Detail-Tooltip.</p>
 */
public class FRegattaChart extends JComponent {

    private static final float FOV_Y_DEG = 30f;
    private static final float NEAR = 0.25f;
    private static final float FAR = 260f;
    private static final int WAKE_SAMPLES = 88;

    // ---- Model / Daten ------------------------------------------------

    private FRegattaChartModel model = new FRegattaChartModel.DefaultFRegattaChartModel();

    // ---- Bahn ---------------------------------------------------------

    private FRegattaCourse course = FRegattaCourse.STRAIGHT;
    private float courseLength = 24f;
    private float laneWidth = 2.7f;

    // ---- Animation ----------------------------------------------------

    private boolean animated = true;
    private float easeSpeed = 0.085f;
    private float sailBulgeScale = 110f;
    private float minSailBulge = 0.10f;
    private boolean sailFromRanking = true;
    private float heelAngle = 0.30f;
    private float waveAmplitude = 0.22f;
    private float waveSpeed = 1.0f;
    private int targetFps = 24;

    // ---- Darstellung --------------------------------------------------

    private boolean showWater = true;
    private boolean showWake = true;
    private boolean showBuoys = true;
    private boolean showFinishGate = true;
    private boolean showRanking = true;
    private boolean showLabels = true;
    private boolean showShadows = true;
    private boolean showJib = true;
    private float boatScale = 1f;
    private float renderScale = 0.75f;
    private float ambientIntensity = 0.42f;
    private Color waterColor = null;   // null = aus FTheme ableiten

    // ---- Kamera -------------------------------------------------------

    private float yaw = -0.42f;
    private float pitch = 0.30f;
    private float zoom = 1f;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.0035f;

    // ---- Laufzeitzustand ----------------------------------------------

    private BoatState[] states = new BoatState[0];
    private float time = 0f;
    private long lastRenderMs = 0L;
    private BufferedImage frame;
    private int[] framePixels;
    private float[] zBuffer;
    private FWaterSurface water;
    private Mesh hullMesh;
    private Mesh rigMesh;
    private Mesh buoyMesh;
    private Mesh gateMesh;
    private Mesh shadowMesh;
    private Mat4 lastView = Mat4.identity();
    private Mat4 lastProjection = Mat4.identity();
    private Vec3 lastCameraPos = new Vec3(0, 0, 1);
    private final FGlowBuffer glow = new FGlowBuffer();
    private int hoverIndex = -1;
    private int selectedIndex = -1;
    private int finishedCount = 0;
    private int[] lastRanking = new int[0];

    private int lastMouseX, lastMouseY, pressX, pressY;
    private boolean dragging = false;

    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            syncStates();
            requestRender();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            requestRender();
        }
    };

    /** Animations- und Renderzustand eines Boots — bewusst getrennt vom Model. */
    private static final class BoatState {
        double display;
        double previous;
        float rate;
        float bulge;
        float heel;
        float flutter;
        float progress;
        FRegattaPhase phase = FRegattaPhase.IDLE;
        boolean finished;
        int finishRank;
        float finishBurst;
        float rowY = -1f;
        float screenX, screenY;
        boolean onScreen;
        final float[] wx = new float[WAKE_SAMPLES];
        final float[] wz = new float[WAKE_SAMPLES];
        final float[] wy = new float[WAKE_SAMPLES];
        final float[] ww = new float[WAKE_SAMPLES];
    }

    // ==== Konstruktion =================================================

    public FRegattaChart() {
        setOpaque(true);
        setFocusable(true);
        model.addPropertyChangeListener(modelListener);
        syncStates();

        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                lastMouseX = pressX = e.getX();
                lastMouseY = pressY = e.getY();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                int dx = e.getX() - pressX;
                int dy = e.getY() - pressY;
                if (dx * dx + dy * dy < 25) {
                    selectAt(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                yaw += dx * 0.007f;
                pitch = clamp(pitch + dy * 0.006f, 0.05f, 1.25f);
                requestRender();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = boatAt(e.getX(), e.getY());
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
            public void mouseWheelMoved(MouseWheelEvent e) {
                zoom = clamp(zoom * (1f - e.getWheelRotation() * 0.09f), 0.35f, 4f);
                requestRender();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                frame = null;
                requestRender();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        if (animated) {
            timer.start();
        }
        requestRender();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        timer.stop();
        super.removeNotify();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(820, 460);
    }

    // ==== Animationsschleife ===========================================

    private void tick() {
        boolean moving = advance();
        long now = System.currentTimeMillis();
        long minGap = Math.max(8L, 1000L / Math.max(1, targetFps));
        if (now - lastRenderMs >= minGap) {
            renderFrame();
            lastRenderMs = now;
        }
        repaint();
        if (!moving && !autoRotate && !animatedWaterNeeded()) {
            timer.stop();
        }
    }

    private boolean animatedWaterNeeded() {
        return animated && showWater && waveAmplitude > 0.001f && waveSpeed > 0.001f;
    }

    private void ensureRunning() {
        if (animated && !timer.isRunning() && isDisplayable()) {
            timer.start();
        }
    }

    /** Ein Animationsschritt. @return true, solange sich noch etwas bewegt. */
    private boolean advance() {
        time += 0.016f * waveSpeed;
        if (autoRotate && !dragging) {
            yaw += autoRotateSpeed;
        }
        syncStates();

        double max = model.getEffectiveMaxValue();
        boolean moving = false;
        int n = states.length;

        // statischer Blähungsanteil aus der relativen Platzierung
        double best = 0d;
        for (int i = 0; i < n; i++) {
            best = Math.max(best, model.getBoat(i).getValue());
        }

        for (int i = 0; i < n; i++) {
            FRegattaBoat boat = model.getBoat(i);
            BoatState s = states[i];
            s.previous = s.display;
            double target = boat.getValue();
            s.display += (target - s.display) * easeSpeed;
            if (Math.abs(target - s.display) < Math.max(1e-9, max * 0.0004)) {
                s.display = target;
            } else {
                moving = true;
            }

            float delta = (float) ((s.display - s.previous) / max);
            s.rate += (delta - s.rate) * 0.16f;

            float rateBulge = clamp(Math.abs(s.rate) * sailBulgeScale, 0f, 1f);
            float staticBulge = 0f;
            if (sailFromRanking && best > 0d) {
                staticBulge = clamp((float) (boat.getValue() / best) * 0.55f, 0f, 0.55f);
            }
            float wanted = Math.max(minSailBulge, Math.max(rateBulge, staticBulge));
            s.bulge += (wanted - s.bulge) * 0.14f;
            s.heel += (s.bulge * heelAngle - s.heel) * 0.12f;
            s.flutter += 0.30f + (1f - s.bulge) * 0.55f;

            s.progress = clamp((float) (s.display / max), 0f, 1f);

            if (s.finishBurst > 0f) {
                s.finishBurst -= 0.018f;
                if (s.finishBurst < 0f) {
                    s.finishBurst = 0f;
                }
                moving = true;
            }

            boolean atFinish = s.progress >= 0.9985f;
            if (atFinish && !s.finished) {
                s.finished = true;
                s.finishBurst = 1f;
                s.finishRank = ++finishedCount;
                s.phase = FRegattaPhase.FINISHING;
                fireBoatFinished(boat, s.finishRank);
                moving = true;
            } else if (!atFinish && s.finished) {
                s.finished = false;
                finishedCount = Math.max(0, finishedCount - 1);
                s.finishBurst = 0f;
            }

            if (s.finished) {
                s.phase = s.finishBurst > 0f ? FRegattaPhase.FINISHING : FRegattaPhase.FINISHED;
            } else if (s.progress <= 0.0005f) {
                s.phase = FRegattaPhase.IDLE;
            } else {
                s.phase = FRegattaPhase.SAILING;
            }
        }

        // Rangliste (absteigend nach Anzeigewert) inkl. weich einlaufender Zeilenposition
        int[] order = rankingOrder();
        for (int rank = 0; rank < order.length; rank++) {
            BoatState s = states[order[rank]];
            if (s.rowY < 0f) {
                s.rowY = rank;
            } else if (Math.abs(s.rowY - rank) > 0.002f) {
                s.rowY += (rank - s.rowY) * 0.18f;
                moving = true;
            } else {
                s.rowY = rank;
            }
        }
        if (!Arrays.equals(order, lastRanking)) {
            lastRanking = order;
            fireRankingChanged(order);
        }
        return moving;
    }

    private int[] rankingOrder() {
        int n = states.length;
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) {
            idx[i] = Integer.valueOf(i);
        }
        Arrays.sort(idx, new java.util.Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                return Double.compare(states[b.intValue()].display, states[a.intValue()].display);
            }
        });
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = idx[i].intValue();
        }
        return out;
    }

    private void syncStates() {
        int n = model.getBoatCount();
        if (states.length != n) {
            BoatState[] next = new BoatState[n];
            for (int i = 0; i < n; i++) {
                next[i] = i < states.length ? states[i] : new BoatState();
            }
            states = next;
            lastRanking = new int[0];
            finishedCount = 0;
            for (int i = 0; i < n; i++) {
                states[i].finished = false;
            }
        }
    }

    /** Fordert eine sofortige Neuberechnung an (auch ohne laufende Animation). */
    public void requestRender() {
        if (animated && isDisplayable()) {
            ensureRunning();
        } else {
            renderFrame();
        }
        repaint();
    }

    // ==== 3D-Rendering =================================================

    /** Erzwingt einen synchronen Renderdurchlauf — auch headless nutzbar (Tests, Export). */
    public void renderFrame() {
        int cw = Math.max(1, getWidth());
        int ch = Math.max(1, getHeight());
        if (cw <= 1 || ch <= 1) {
            Dimension d = getPreferredSize();
            cw = d.width;
            ch = d.height;
        }
        int w = Math.max(64, Math.round(cw * clamp(renderScale, 0.25f, 1f)));
        int h = Math.max(48, Math.round(ch * clamp(renderScale, 0.25f, 1f)));

        if (frame == null || frame.getWidth() != w || frame.getHeight() != h) {
            frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            framePixels = ((DataBufferInt) frame.getRaster().getDataBuffer()).getData();
            zBuffer = new float[w * h];
        }

        FTheme theme = FTheme.getInstance();
        Rasterizer.clearZBuffer(zBuffer);

        float aspect = (float) cw / ch;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), aspect, NEAR, FAR);
        float distance = cameraDistance(aspect);
        float cp = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                cp * (float) Math.sin(yaw) * distance,
                (float) Math.sin(pitch) * distance,
                cp * (float) Math.cos(yaw) * distance);
        Mat4 view = Mat4.lookAt(cameraPos, Vec3.ZERO, new Vec3(0, 1, 0));
        lastView = view;
        lastProjection = projection;
        lastCameraPos = cameraPos;

        Color waterBase = waterColor != null ? waterColor
                : FColors.blend(theme.getSurface(), theme.getPrimary(), 0.30f);
        paintSkyAndSea(theme, waterBase, w, h, view, projection, cameraPos);

        List<PointLight> lights = new ArrayList<PointLight>(3);
        Color sun = FColors.blend(Color.WHITE, theme.getPrimary(), 0.25f);
        // Sonne: weit entfernt und OHNE Abschwächung -> wirkt praktisch gerichtet und
        // beleuchtet auch die entfernten Teile der Wasserfläche gleichmäßig.
        lights.add(new PointLight(new Vec3(-courseLength * 2.5f, courseLength * 3.2f, courseLength * 2.8f),
                sun, 1.15f, 1f, 0f, 0f));
        // Akzentlicht am Zielbereich, mit Abschwächung für lokale Farbstimmung
        lights.add(new PointLight(new Vec3(courseLength * 0.45f, courseLength * 0.30f, -courseLength * 0.40f),
                theme.getAccent(), 0.9f, 1f, 0.015f, 0.0008f));

        // --- Wasser
        float laneSpan = laneSpan();
        Color base = waterBase;
        if (showWater) {
            if (water == null) {
                water = new FWaterSurface(courseLength * 6.0f,
                        Math.max(laneSpan * 8.0f, courseLength * 6.0f), 84, 64);
            }
            water.update(time, waveAmplitude);
            PhongMaterial waterMat = new PhongMaterial(base,
                    FColors.lighten(base, 0.55f), 0.34f, 0.72f, 0.95f, 90f);
            render(water.getMesh(), Mat4.identity(), view, projection, cameraPos, lights, waterMat);
        }

        // --- Kielwasser
        if (showWake) {
            // bewusst nur wenig heller als das Wasser: die Spur soll als Schaum-Schimmer
            // lesen, nicht als aufgelegtes Band
            Color foam = FColors.lighten(waterBase, 0.20f);
            PhongMaterial foamMat = new PhongMaterial(foam, FColors.lighten(foam, 0.35f),
                    0.50f, 0.50f, 0.12f, 14f);
            for (int i = 0; i < states.length; i++) {
                Mesh wake = buildWake(i);
                if (wake != null) {
                    render(wake, Mat4.identity(), view, projection, cameraPos, lights, foamMat);
                }
            }
        }

        // --- Schatten
        if (showShadows) {
            if (shadowMesh == null) {
                shadowMesh = FRegattaMeshFactory.shadowDisc(1f);
            }
            Color deep = FColors.darken(waterColor != null ? waterColor : theme.getSurface(), 0.45f);
            PhongMaterial shadowMat = new PhongMaterial(deep, deep, 0.55f, 0.25f, 0f, 4f);
            for (int i = 0; i < states.length; i++) {
                Vec3 p = boatPosition(i);
                float r = hullLength() * 0.42f;
                Mat4 m = Mat4.translation(p.x + 0.25f, p.y + 0.012f, p.z + 0.25f)
                        .multiply(Mat4.scale(r, 1f, r * 0.62f));
                render(shadowMesh, m, view, projection, cameraPos, lights, shadowMat);
            }
        }

        // --- Bojen
        if (showBuoys && model.getMilestoneCount() > 0) {
            if (buoyMesh == null) {
                buoyMesh = FRegattaMeshFactory.buoy(0.30f, 0.75f);
            }
            double max = model.getEffectiveMaxValue();
            for (int i = 0; i < model.getMilestoneCount(); i++) {
                FRegattaMilestone ms = model.getMilestone(i);
                float t = clamp((float) (ms.getValue() / max), 0f, 1f);
                float x = -courseLength * 0.5f + t * courseLength;
                PhongMaterial mat = PhongMaterial.glossy(ms.getColor());
                for (int side = -1; side <= 1; side += 2) {
                    float z = side * (laneSpan * 0.5f + laneWidth * 0.75f);
                    float y = FWaterSurface.heightAt(x, z, time, waveAmplitude);
                    render(buoyMesh, Mat4.translation(x, y, z), view, projection, cameraPos, lights, mat);
                }
            }
        }

        // --- Zieltor
        if (showFinishGate) {
            float span = laneSpan * 0.5f + laneWidth * 0.85f;
            if (gateMesh == null) {
                gateMesh = FRegattaMeshFactory.finishGate(span, 3.4f, 0.9f);
            }
            PhongMaterial gateMat = PhongMaterial.glossy(FColors.blend(theme.getAccent(), Color.WHITE, 0.55f));
            renderTwoSided(gateMesh, Mat4.translation(courseLength * 0.5f, 0f, 0f),
                    view, projection, cameraPos, lights, gateMat);
        }

        // --- Boote
        float hl = hullLength();
        if (hullMesh == null) {
            hullMesh = FRegattaMeshFactory.hull(hl, hl * 0.30f, hl * 0.16f, hl * 0.11f, 16, 8);
            rigMesh = FRegattaMeshFactory.rig(hl * 0.16f, hl * 0.11f, hl * 1.15f, hl * 0.62f, hl * 0.022f);
        }
        for (int i = 0; i < states.length; i++) {
            renderBoat(i, view, projection, cameraPos, lights, theme);
        }
    }

    private void renderBoat(int i, Mat4 view, Mat4 projection, Vec3 cameraPos,
                            List<PointLight> lights, FTheme theme) {
        FRegattaBoat boat = model.getBoat(i);
        BoatState s = states[i];
        Vec3 p = boatPosition(i);
        float hl = hullLength();

        float heading = boatHeading(i);
        float slopeX = FWaterSurface.slopeX(p.x, p.z, time, waveAmplitude);
        float slopeZ = FWaterSurface.slopeZ(p.x, p.z, time, waveAmplitude);
        float trim = (float) Math.atan(slopeX) * 0.8f;
        float roll = s.heel + (float) Math.atan(slopeZ) * 0.5f;

        Mat4 m = Mat4.translation(p.x, p.y, p.z)
                .multiply(Mat4.rotationY(heading))
                .multiply(Mat4.rotationX(roll))
                .multiply(Mat4.rotationZ(trim));

        boolean highlighted = (i == hoverIndex || i == selectedIndex);
        Color hullColor = highlighted ? FColors.lighten(boat.getColor(), 0.22f) : boat.getColor();
        PhongMaterial hullMat = new PhongMaterial(hullColor,
                FColors.lighten(hullColor, 0.7f), 0.34f, 0.80f, 0.85f, 70f);
        render(hullMesh, m, view, projection, cameraPos, lights, hullMat);

        PhongMaterial rigMat = PhongMaterial.standard(FColors.darken(theme.getTextMuted(), 0.25f));
        render(rigMesh, m, view, projection, cameraPos, lights, rigMat);

        Color cloth = FColors.blend(Color.WHITE, boat.getColor(), 0.22f);
        if (s.finishBurst > 0f) {
            cloth = FColors.blend(cloth, Color.WHITE, s.finishBurst * 0.8f);
        }
        PhongMaterial sailMat = new PhongMaterial(cloth,
                FColors.lighten(cloth, 0.4f), 0.52f, 0.70f, 0.22f, 14f);

        Mesh main = FRegattaMeshFactory.mainsail(hl * 0.16f, hl * 0.20f, hl * 1.02f, hl * 0.60f,
                s.bulge, s.flutter, 7, 7);
        renderTwoSided(main, m, view, projection, cameraPos, lights, sailMat);

        if (showJib) {
            Mesh fock = FRegattaMeshFactory.jib(hl * 0.48f, hl * 0.16f, hl * 0.16f, hl * 0.95f,
                    s.bulge, s.flutter * 1.15f, 5, 5);
            renderTwoSided(fock, m, view, projection, cameraPos, lights, sailMat);
        }
    }

    private void render(Mesh mesh, Mat4 modelMatrix, Mat4 view, Mat4 projection,
                        Vec3 cameraPos, List<PointLight> lights, PhongMaterial material) {
        PhongShader shader = new PhongShader(material, cameraPos, lights, Color.WHITE, ambientIntensity);
        Rasterizer.render(mesh, modelMatrix, view, projection, frame, zBuffer, shader);
    }

    /** Renderpfad für dünne Flächen (Segel, Banner) — beide Seiten werden beleuchtet. */
    private void renderTwoSided(Mesh mesh, Mat4 modelMatrix, Mat4 view, Mat4 projection,
                                Vec3 cameraPos, List<PointLight> lights, PhongMaterial material) {
        PhongShader shader = new PhongShader(material, cameraPos, lights, Color.WHITE, ambientIntensity);
        Rasterizer.render(mesh, modelMatrix, view, projection, frame, zBuffer,
                new FTwoSidedShader(shader, cameraPos));
    }

    /**
     * Himmel und offenes Meer als reiner Farbverlauf. Der Horizont wird exakt berechnet
     * (Projektion eines sehr weit entfernten Punktes auf der Wasserebene) — deutlich
     * billiger als eine riesige Ozean-Geometrie und ohne deren Beleuchtungsabfall.
     * Das detaillierte Wellengitter wird anschließend darüber gerendert.
     */
    private void paintSkyAndSea(FTheme theme, Color waterBase, int w, int h,
                                Mat4 view, Mat4 projection, Vec3 cameraPos) {
        Color skyTop = FColors.darken(theme.getBackground(), 0.20f);
        Color skyLow = FColors.blend(theme.getBackground(), theme.getPrimary(), 0.30f);
        Color seaFar = FColors.blend(waterBase, skyLow, 0.28f);
        Color seaNear = FColors.darken(waterBase, 0.10f);

        int horizonY = h / 2;
        Vec3 fwd = Vec3.ZERO.sub(cameraPos);
        Vec3 flat = new Vec3(fwd.x, 0f, fwd.z);
        if (flat.length() > 1e-4f) {
            flat = flat.normalize().scale(60000f);
            float[] sp = project(new Vec3(cameraPos.x + flat.x, 0f, cameraPos.z + flat.z),
                    view, projection, w, h);
            if (sp != null) {
                horizonY = Math.max(0, Math.min(h, Math.round(sp[1])));
            }
        }

        for (int y = 0; y < h; y++) {
            int rgb;
            if (y < horizonY) {
                float t = horizonY <= 0 ? 1f : (float) y / horizonY;
                rgb = FColors.blend(skyTop, skyLow, (float) Math.pow(t, 0.65)).getRGB();
            } else {
                int span = Math.max(1, h - horizonY);
                float t = (float) (y - horizonY) / span;
                rgb = FColors.blend(seaFar, seaNear, (float) Math.pow(t, 0.55)).getRGB();
            }
            int row = y * w;
            for (int x = 0; x < w; x++) {
                framePixels[row + x] = rgb;
            }
        }
    }

    // ==== Bahn-Geometrie ===============================================

    private float hullLength() {
        return laneWidth * 0.60f * boatScale;
    }

    private float laneSpan() {
        int n = Math.max(1, model.getBoatCount());
        return (n - 1) * laneWidth;
    }

    /** Weltposition eines Boots inklusive Wellenhöhe. */
    private Vec3 boatPosition(int i) {
        int n = Math.max(1, model.getBoatCount());
        float t = states[i].progress;
        float laneZ = (i - (n - 1) / 2f) * laneWidth;
        float x = -courseLength * 0.5f + t * courseLength;
        float z = laneZ + course.lateralOffset(t, i, n) * laneWidth;
        float y = FWaterSurface.heightAt(x, z, time, waveAmplitude);
        return new Vec3(x, y, z);
    }

    /** Kurswinkel aus der Ableitung der Bahnkurve (Rotation um Y). */
    private float boatHeading(int i) {
        int n = Math.max(1, model.getBoatCount());
        float t = states[i].progress;
        float dt = 0.01f;
        float t0 = Math.max(0f, t - dt);
        float t1 = Math.min(1f, t + dt);
        float dx = (t1 - t0) * courseLength;
        float dz = (course.lateralOffset(t1, i, n) - course.lateralOffset(t0, i, n)) * laneWidth;
        if (Math.abs(dx) < 1e-5f) {
            return 0f;
        }
        // rotationY(theta) bildet +X auf (cos, 0, -sin) ab -> theta = atan2(-dz, dx)
        return (float) Math.atan2(-dz, dx);
    }

    private Mesh buildWake(int i) {
        BoatState s = states[i];
        if (s.progress <= 0.004f) {
            return null;
        }
        int n = Math.max(1, model.getBoatCount());
        float hl = hullLength();
        float laneZ = (i - (n - 1) / 2f) * laneWidth;
        float end = Math.max(0f, s.progress - hl * 0.45f / courseLength);
        for (int k = 0; k < WAKE_SAMPLES; k++) {
            float f = (float) k / (WAKE_SAMPLES - 1);
            float t = f * end;
            float x = -courseLength * 0.5f + t * courseLength;
            float z = laneZ + course.lateralOffset(t, i, n) * laneWidth;
            s.wx[k] = x;
            s.wz[k] = z;
            // deutlich über der Wasserlinie: das Band interpoliert linear zwischen den
            // Stützstellen, die Wellenfläche krümmt sich dazwischen -> zu kleiner Offset
            // ließe die Spur stückweise im Wasser verschwinden
            s.wy[k] = FWaterSurface.heightAt(x, z, time, waveAmplitude)
                    + Math.max(0.05f, waveAmplitude * 0.22f);
            // vorn (am Heck) volle Breite, hinten sanft auf 0 auslaufend = "verwehende" Spur
            float taper = (float) Math.pow(f, 0.55);
            float churn = 1f + 0.12f * (float) Math.sin(x * 2.1 + time * 3.0);
            s.ww[k] = hl * (0.18f + 0.26f * s.bulge) * taper * churn;
        }
        return FRegattaMeshFactory.wake(s.wx, s.wz, s.wy, s.ww);
    }

    private float cameraDistance(float aspect) {
        float halfSpan = laneSpan() * 0.5f + laneWidth * 1.6f;
        float cosY = Math.abs((float) Math.cos(yaw));
        float sinY = Math.abs((float) Math.sin(yaw));
        float halfW = courseLength * 0.56f * cosY + halfSpan * sinY;
        float halfH = halfSpan * 0.5f * Math.abs((float) Math.sin(pitch)) + 2.6f;
        float tanHalf = (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2.0);
        float dH = halfW / Math.max(0.05f, tanHalf * aspect);
        float dV = halfH / Math.max(0.05f, tanHalf);
        return Math.max(dH, dV) * 1.12f / clamp(zoom, 0.2f, 6f);
    }

    // ==== Projektion und Trefferprüfung ================================

    /** Projiziert einen Weltpunkt auf Komponentenkoordinaten. {@code null} = hinter der Kamera. */
    private float[] project(Vec3 world, int w, int h) {
        return project(world, lastView, lastProjection, w, h);
    }

    private static float[] project(Vec3 world, Mat4 view, Mat4 projection, int w, int h) {
        Vec3 viewPos = view.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 1e-4f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        return new float[]{
                (ndc.x * 0.5f + 0.5f) * w,
                (1f - (ndc.y * 0.5f + 0.5f)) * h,
                clip.w
        };
    }

    private int boatAt(int px, int py) {
        int best = -1;
        float bestDist = 42f * 42f;
        for (int i = 0; i < states.length; i++) {
            BoatState s = states[i];
            if (!s.onScreen) {
                continue;
            }
            float dx = s.screenX - px;
            float dy = s.screenY - py;
            float d = dx * dx + dy * dy;
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    private void selectAt(int px, int py) {
        int idx = boatAt(px, py);
        selectedIndex = idx;
        fireBoatSelected(idx >= 0 ? model.getBoat(idx) : null);
        repaint();
    }

    // ==== Zeichnen =====================================================

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (frame == null) {
            renderFrame();
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (frame != null) {
            g2.drawImage(frame, 0, 0, w, h, null);
        } else {
            g2.setColor(FTheme.getInstance().getBackground());
            g2.fillRect(0, 0, w, h);
        }

        updateScreenPositions(w, h);
        paintFinishBursts(g2, w, h);
        if (showLabels) {
            paintMilestoneLabels(g2, w, h);
            paintBoatLabels(g2, w, h);
        }
        if (showRanking) {
            paintRanking(g2, w, h);
        }
        if (hoverIndex >= 0 && hoverIndex < states.length) {
            paintTooltip(g2, w, h, hoverIndex);
        }
        g2.dispose();
    }

    private void updateScreenPositions(int w, int h) {
        for (int i = 0; i < states.length; i++) {
            Vec3 p = boatPosition(i);
            float[] sp = project(new Vec3(p.x, p.y + hullLength() * 0.55f, p.z), w, h);
            if (sp == null) {
                states[i].onScreen = false;
            } else {
                states[i].onScreen = true;
                states[i].screenX = sp[0];
                states[i].screenY = sp[1];
            }
        }
    }

    private void paintFinishBursts(Graphics2D g2, int w, int h) {
        boolean any = false;
        for (int i = 0; i < states.length; i++) {
            if (states[i].finishBurst > 0f && states[i].onScreen) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        glow.resize(w, h);
        glow.clear();
        for (int i = 0; i < states.length; i++) {
            BoatState s = states[i];
            if (s.finishBurst <= 0f || !s.onScreen) {
                continue;
            }
            Color c = model.getBoat(i).getColor();
            glow.addDisc(s.screenX, s.screenY, 40 + (1f - s.finishBurst) * 120f,
                    c.getRed(), c.getGreen(), c.getBlue(), 0.55 * s.finishBurst);
        }
        glow.drawTo(g2);

        // auslaufende Ringe auf dem Wasser
        for (int i = 0; i < states.length; i++) {
            BoatState s = states[i];
            if (s.finishBurst <= 0f || !s.onScreen) {
                continue;
            }
            Color c = model.getBoat(i).getColor();
            for (int ring = 0; ring < 3; ring++) {
                float phase = clamp(s.finishBurst - ring * 0.16f, 0f, 1f);
                if (phase <= 0f) {
                    continue;
                }
                float r = (1f - phase) * 150f + 18f;
                int alpha = (int) (phase * 165);
                g2.setColor(FColors.withAlpha(c, alpha));
                g2.setStroke(new BasicStroke(1f + phase * 2.4f));
                g2.draw(new Ellipse2D.Float(s.screenX - r, s.screenY - r * 0.34f, r * 2f, r * 0.68f));
            }
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintBoatLabels(Graphics2D g2, int w, int h) {
        FTheme theme = FTheme.getInstance();
        Font font = theme.getFont(FFontRole.CAPTION);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int[] order = rankingOrder();
        int[] rankOf = new int[states.length];
        for (int r = 0; r < order.length; r++) {
            rankOf[order[r]] = r + 1;
        }

        // Platzierung: bildschirmnahe Boote (weiter unten) behalten ihre Wunschposition,
        // weiter entfernte weichen nach oben aus -> keine übereinanderliegenden Fähnchen.
        int n = states.length;
        int[] idx = new int[n];
        int cnt = 0;
        for (int i = 0; i < n; i++) {
            if (states[i].onScreen) {
                idx[cnt++] = i;
            }
        }
        for (int a = 0; a < cnt; a++) {
            for (int b = a + 1; b < cnt; b++) {
                if (states[idx[b]].screenY > states[idx[a]].screenY) {
                    int t = idx[a];
                    idx[a] = idx[b];
                    idx[b] = t;
                }
            }
        }

        int bh = fm.getHeight() + 5;
        int[] px = new int[cnt];
        int[] py = new int[cnt];
        int[] pw = new int[cnt];
        int pad = 7;

        for (int k = 0; k < cnt; k++) {
            int i = idx[k];
            BoatState s = states[i];
            String text = model.getBoat(i).getLabel() + "  " + formatValue(s.display);
            int bw = fm.stringWidth(text) + pad * 2 + 14;
            int bx = Math.round(s.screenX) - bw / 2;
            int by = Math.round(s.screenY) - bh - 16;
            bx = Math.max(4, Math.min(w - bw - 4, bx));

            for (int prev = 0; prev < k; prev++) {
                boolean xOverlap = bx < px[prev] + pw[prev] + 4 && bx + bw + 4 > px[prev];
                if (xOverlap && by < py[prev] + bh + 3 && by + bh + 3 > py[prev]) {
                    by = py[prev] - bh - 3;
                }
            }
            by = Math.max(4, Math.min(h - bh - 4, by));
            px[k] = bx;
            py[k] = by;
            pw[k] = bw;
        }

        for (int k = cnt - 1; k >= 0; k--) {
            int i = idx[k];
            BoatState s = states[i];
            FRegattaBoat boat = model.getBoat(i);
            String text = boat.getLabel() + "  " + formatValue(s.display);
            int bx = px[k];
            int by = py[k];
            int bw = pw[k];

            float emphasis = (i == hoverIndex || i == selectedIndex) ? 1f : 0.72f;
            // Führungslinie vom Fähnchen zum Boot
            g2.setColor(FColors.withAlpha(boat.getColor(), (int) (110 * emphasis)));
            g2.drawLine(bx + bw / 2, by + bh, Math.round(s.screenX), Math.round(s.screenY) - 4);

            paintGlassPill(g2, bx, by, bw, bh, emphasis);

            g2.setColor(boat.getColor());
            g2.fill(new RoundRectangle2D.Float(bx + pad - 1, by + bh * 0.5f - 4f, 8f, 8f, 4f, 4f));
            g2.setColor(FColors.withAlpha(theme.getText(), (int) (215 * emphasis + 40)));
            g2.drawString(text, bx + pad + 12, by + bh - fm.getDescent() - 2);

            if (s.finished) {
                g2.setFont(theme.getTypography().getFont(FFontRole.LABEL, Font.BOLD));
                g2.setColor(theme.getAccent());
                g2.drawString(rankOf[i] + ".", bx + bw + 4, by + bh - 5);
                g2.setFont(font);
            }
        }
    }

    private void paintMilestoneLabels(Graphics2D g2, int w, int h) {
        int count = model.getMilestoneCount();
        if (count == 0 || !showBuoys) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        g2.setFont(theme.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();
        double max = model.getEffectiveMaxValue();
        float z = laneSpan() * 0.5f + laneWidth * 0.75f;

        for (int i = 0; i < count; i++) {
            FRegattaMilestone ms = model.getMilestone(i);
            float t = clamp((float) (ms.getValue() / max), 0f, 1f);
            float x = -courseLength * 0.5f + t * courseLength;
            float y = FWaterSurface.heightAt(x, z, time, waveAmplitude) + 1.35f;
            float[] sp = project(new Vec3(x, y, z), w, h);
            if (sp == null) {
                continue;
            }
            String text = ms.getLabel();
            int tw = fm.stringWidth(text);
            int bx = Math.round(sp[0]) - tw / 2 - 6;
            int by = Math.round(sp[1]) - fm.getHeight();
            if (bx < 2 || bx + tw + 12 > w - 2) {
                continue;
            }
            paintGlassPill(g2, bx, by, tw + 12, fm.getHeight() + 3, 0.55f);
            g2.setColor(ms.getColor());
            g2.drawString(text, bx + 6, by + fm.getHeight() - fm.getDescent() + 1);
        }
    }

    private void paintRanking(Graphics2D g2, int w, int h) {
        int n = states.length;
        if (n == 0) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        Font rowFont = theme.getFont(FFontRole.LABEL);
        Font titleFont = theme.getTypography().getFont(FFontRole.CAPTION, Font.BOLD);
        g2.setFont(rowFont);
        FontMetrics fm = g2.getFontMetrics();

        int rowH = fm.getHeight() + 8;
        int padding = 12;
        int labelW = 0;
        for (int i = 0; i < n; i++) {
            labelW = Math.max(labelW, fm.stringWidth(model.getBoat(i).getLabel()));
        }
        int valueW = 0;
        for (int i = 0; i < n; i++) {
            valueW = Math.max(valueW, fm.stringWidth(formatValue(states[i].display)));
        }
        int panelW = Math.min(w - 24, padding * 2 + 26 + 14 + labelW + 16 + valueW);
        int panelH = padding * 2 + 20 + n * rowH;
        int px = 14;
        int py = 14;

        paintGlassPanel(g2, px, py, panelW, panelH, 16f);

        g2.setFont(titleFont);
        g2.setColor(FColors.withAlpha(theme.getTextMuted(), 210));
        g2.drawString("RANGLISTE", px + padding, py + padding + 10);
        g2.setFont(rowFont);

        int top = py + padding + 20;
        for (int i = 0; i < n; i++) {
            BoatState s = states[i];
            FRegattaBoat boat = model.getBoat(i);
            float rowY = top + (s.rowY < 0 ? i : s.rowY) * rowH;
            int baseline = Math.round(rowY) + fm.getAscent() + 3;
            boolean hot = (i == hoverIndex || i == selectedIndex);

            if (hot) {
                g2.setColor(FColors.withAlpha(theme.getPrimary(), 38));
                g2.fill(new RoundRectangle2D.Float(px + 6, rowY + 1, panelW - 12, rowH - 2, 8f, 8f));
            }

            int rank = Math.round(s.rowY < 0 ? i : s.rowY) + 1;
            g2.setColor(FColors.withAlpha(theme.getText(), rank <= 3 ? 235 : 175));
            g2.drawString(rank + ".", px + padding, baseline);

            g2.setColor(boat.getColor());
            g2.fill(new RoundRectangle2D.Float(px + padding + 22, rowY + rowH * 0.5f - 5f, 10f, 10f, 5f, 5f));

            g2.setColor(FColors.withAlpha(theme.getText(), s.finished ? 255 : 225));
            g2.drawString(boat.getLabel(), px + padding + 40, baseline);

            String val = formatValue(s.display);
            g2.setColor(s.finished ? theme.getAccent() : FColors.withAlpha(theme.getText(), 205));
            g2.drawString(val, px + panelW - padding - fm.stringWidth(val), baseline);

            // Segelbalken: visualisiert die Blähung = Änderungsrate
            float barMax = 54f;
            float barX = px + panelW - padding - barMax;
            float barW = Math.max(2f, barMax * s.bulge);
            g2.setColor(FColors.withAlpha(theme.getTextMuted(), 55));
            g2.fill(new RoundRectangle2D.Float(barX, rowY + rowH - 4f, barMax, 2.5f, 2f, 2f));
            g2.setPaint(new GradientPaint(barX, 0, FColors.withAlpha(boat.getColor(), 210),
                    barX + barW, 0, FColors.withAlpha(boat.getColor(), 90)));
            g2.fill(new RoundRectangle2D.Float(barX, rowY + rowH - 4f, barW, 2.5f, 2f, 2f));
        }
    }

    private void paintTooltip(Graphics2D g2, int w, int h, int index) {
        BoatState s = states[index];
        if (!s.onScreen) {
            return;
        }
        FRegattaBoat boat = model.getBoat(index);
        FTheme theme = FTheme.getInstance();
        Font head = theme.getTypography().getFont(FFontRole.LABEL, Font.BOLD);
        Font body = theme.getFont(FFontRole.CAPTION);

        int[] order = rankingOrder();
        int rank = 1;
        for (int r = 0; r < order.length; r++) {
            if (order[r] == index) {
                rank = r + 1;
                break;
            }
        }

        List<String> lines = new ArrayList<String>();
        if (boat.getSublabel() != null) {
            lines.add(boat.getSublabel());
        }
        lines.add("Wert       " + formatValue(s.display));
        lines.add("Fortschritt " + Math.round(s.progress * 100f) + " %");
        lines.add("Platz      " + rank + " von " + states.length);
        lines.add("Segel      " + Math.round(s.bulge * 100f) + " % Blähung");
        lines.add("Status     " + s.phase.getDisplayName());

        g2.setFont(head);
        FontMetrics hm = g2.getFontMetrics();
        g2.setFont(body);
        FontMetrics bm = g2.getFontMetrics();

        int tw = hm.stringWidth(boat.getLabel());
        for (int i = 0; i < lines.size(); i++) {
            tw = Math.max(tw, bm.stringWidth(lines.get(i)));
        }
        int pad = 11;
        int bw = tw + pad * 2;
        int bh = pad * 2 + hm.getHeight() + lines.size() * bm.getHeight() + 4;
        int bx = Math.round(s.screenX) + 22;
        int by = Math.round(s.screenY) - bh / 2;
        bx = Math.max(6, Math.min(w - bw - 6, bx));
        by = Math.max(6, Math.min(h - bh - 6, by));

        paintGlassPanel(g2, bx, by, bw, bh, 13f);
        g2.setColor(boat.getColor());
        g2.fill(new RoundRectangle2D.Float(bx, by + 6, 3f, bh - 12, 2f, 2f));

        g2.setFont(head);
        g2.setColor(theme.getText());
        int y = by + pad + hm.getAscent();
        g2.drawString(boat.getLabel(), bx + pad, y);
        y += 4;
        g2.setFont(body);
        g2.setColor(FColors.withAlpha(theme.getText(), 200));
        for (int i = 0; i < lines.size(); i++) {
            y += bm.getHeight();
            g2.drawString(lines.get(i), bx + pad, y);
        }
    }

    // ---- F-Glas-Look --------------------------------------------------

    private void paintGlassPanel(Graphics2D g2, int x, int y, int w, int h, float arc) {
        FTheme theme = FTheme.getInstance();
        Shape body = new RoundRectangle2D.Float(x, y, w, h, arc, arc);

        g2.setColor(FColors.withAlpha(theme.getShadow(), 90));
        g2.fill(new RoundRectangle2D.Float(x + 2, y + 4, w, h, arc, arc));

        g2.setColor(FColors.withAlpha(theme.getGlassBody(), 215));
        g2.fill(body);

        Shape oldClip = g2.getClip();
        g2.clip(body);
        g2.setPaint(new GradientPaint(x, y, FColors.withAlpha(theme.getGlassHighlight(), 60),
                x, y + h * 0.55f, FColors.withAlpha(theme.getGlassHighlight(), 0)));
        g2.fillRect(x, y, w, h);
        g2.setClip(oldClip);

        g2.setColor(FColors.withAlpha(theme.getGlassRim(), 150));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(body);
        g2.setStroke(new BasicStroke(1f));
    }

    private void paintGlassPill(Graphics2D g2, int x, int y, int w, int h, float emphasis) {
        FTheme theme = FTheme.getInstance();
        Shape body = new RoundRectangle2D.Float(x, y, w, h, h, h);
        g2.setColor(FColors.withAlpha(theme.getShadow(), (int) (70 * emphasis)));
        g2.fill(new RoundRectangle2D.Float(x + 1, y + 2, w, h, h, h));
        g2.setColor(FColors.withAlpha(theme.getGlassBody(), (int) (150 + 75 * emphasis)));
        g2.fill(body);
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), (int) (90 + 70 * emphasis)));
        g2.draw(body);
    }

    private static String formatValue(double v) {
        double a = Math.abs(v);
        if (a >= 1_000_000d) {
            return String.format("%.1fM", v / 1_000_000d);
        }
        if (a >= 10_000d) {
            return String.format("%.1fk", v / 1000d);
        }
        if (a >= 100d) {
            return String.format("%.0f", v);
        }
        return String.format("%.1f", v);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ==== Listener =====================================================

    public void addFRegattaChartListener(FRegattaChartListener l) {
        listenerList.add(FRegattaChartListener.class, l);
    }

    public void removeFRegattaChartListener(FRegattaChartListener l) {
        listenerList.remove(FRegattaChartListener.class, l);
    }

    private void fireBoatFinished(FRegattaBoat boat, int rank) {
        for (FRegattaChartListener l : listenerList.getListeners(FRegattaChartListener.class)) {
            l.boatFinished(boat, rank);
        }
    }

    private void fireRankingChanged(int[] order) {
        if (listenerList.getListenerCount(FRegattaChartListener.class) == 0) {
            return;
        }
        List<FRegattaBoat> ranking = new ArrayList<FRegattaBoat>(order.length);
        for (int i = 0; i < order.length; i++) {
            ranking.add(model.getBoat(order[i]));
        }
        for (FRegattaChartListener l : listenerList.getListeners(FRegattaChartListener.class)) {
            l.rankingChanged(ranking);
        }
    }

    private void fireBoatSelected(FRegattaBoat boat) {
        for (FRegattaChartListener l : listenerList.getListeners(FRegattaChartListener.class)) {
            l.boatSelected(boat);
        }
    }

    // ==== Bean-Properties ==============================================

    public FRegattaChartModel getModel() {
        return model;
    }

    public void setModel(FRegattaChartModel model) {
        if (model == null) {
            return;
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        states = new BoatState[0];
        water = null;
        gateMesh = null;
        finishedCount = 0;
        syncStates();
        requestRender();
    }

    public FRegattaCourse getCourse() {
        return course;
    }

    public void setCourse(FRegattaCourse course) {
        this.course = course == null ? FRegattaCourse.STRAIGHT : course;
        requestRender();
    }

    public float getCourseLength() {
        return courseLength;
    }

    public void setCourseLength(float courseLength) {
        this.courseLength = Math.max(4f, courseLength);
        water = null;
        gateMesh = null;
        requestRender();
    }

    public float getLaneWidth() {
        return laneWidth;
    }

    public void setLaneWidth(float laneWidth) {
        this.laneWidth = Math.max(0.6f, laneWidth);
        water = null;
        gateMesh = null;
        hullMesh = null;
        rigMesh = null;
        requestRender();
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
            renderFrame();
            repaint();
        }
    }

    public float getEaseSpeed() {
        return easeSpeed;
    }

    public void setEaseSpeed(float easeSpeed) {
        this.easeSpeed = clamp(easeSpeed, 0.01f, 1f);
        ensureRunning();
    }

    public float getSailBulgeScale() {
        return sailBulgeScale;
    }

    /** Wie stark die Änderungsrate auf die Segelblähung durchschlägt (Standard 110). */
    public void setSailBulgeScale(float sailBulgeScale) {
        this.sailBulgeScale = Math.max(0f, sailBulgeScale);
        ensureRunning();
    }

    public float getMinSailBulge() {
        return minSailBulge;
    }

    public void setMinSailBulge(float minSailBulge) {
        this.minSailBulge = clamp(minSailBulge, 0f, 1f);
        ensureRunning();
    }

    public boolean isSailFromRanking() {
        return sailFromRanking;
    }

    /** Wenn true, bleiben die Segel im Ruhezustand entsprechend der Platzierung gefüllt. */
    public void setSailFromRanking(boolean sailFromRanking) {
        this.sailFromRanking = sailFromRanking;
        ensureRunning();
    }

    public float getHeelAngle() {
        return heelAngle;
    }

    /** Maximale Krängung (Bogenmaß) bei voll geblähtem Segel. */
    public void setHeelAngle(float heelAngle) {
        this.heelAngle = clamp(heelAngle, 0f, 0.9f);
        ensureRunning();
    }

    public float getWaveAmplitude() {
        return waveAmplitude;
    }

    public void setWaveAmplitude(float waveAmplitude) {
        this.waveAmplitude = Math.max(0f, waveAmplitude);
        requestRender();
    }

    public float getWaveSpeed() {
        return waveSpeed;
    }

    public void setWaveSpeed(float waveSpeed) {
        this.waveSpeed = Math.max(0f, waveSpeed);
        requestRender();
    }

    public int getTargetFps() {
        return targetFps;
    }

    public void setTargetFps(int targetFps) {
        this.targetFps = Math.max(1, Math.min(60, targetFps));
    }

    public boolean isShowWater() {
        return showWater;
    }

    public void setShowWater(boolean showWater) {
        this.showWater = showWater;
        requestRender();
    }

    public boolean isShowWake() {
        return showWake;
    }

    public void setShowWake(boolean showWake) {
        this.showWake = showWake;
        requestRender();
    }

    public boolean isShowBuoys() {
        return showBuoys;
    }

    public void setShowBuoys(boolean showBuoys) {
        this.showBuoys = showBuoys;
        requestRender();
    }

    public boolean isShowFinishGate() {
        return showFinishGate;
    }

    public void setShowFinishGate(boolean showFinishGate) {
        this.showFinishGate = showFinishGate;
        requestRender();
    }

    public boolean isShowRanking() {
        return showRanking;
    }

    public void setShowRanking(boolean showRanking) {
        this.showRanking = showRanking;
        repaint();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        repaint();
    }

    public boolean isShowShadows() {
        return showShadows;
    }

    public void setShowShadows(boolean showShadows) {
        this.showShadows = showShadows;
        requestRender();
    }

    public boolean isShowJib() {
        return showJib;
    }

    public void setShowJib(boolean showJib) {
        this.showJib = showJib;
        requestRender();
    }

    public float getBoatScale() {
        return boatScale;
    }

    public void setBoatScale(float boatScale) {
        this.boatScale = clamp(boatScale, 0.3f, 3f);
        hullMesh = null;
        rigMesh = null;
        requestRender();
    }

    public float getRenderScale() {
        return renderScale;
    }

    /** Interne Renderauflösung relativ zur Komponentengröße (0.25 .. 1.0). */
    public void setRenderScale(float renderScale) {
        this.renderScale = clamp(renderScale, 0.25f, 1f);
        frame = null;
        requestRender();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = clamp(ambientIntensity, 0f, 1.5f);
        requestRender();
    }

    public Color getWaterColor() {
        return waterColor;
    }

    /** {@code null} = Wasserfarbe aus dem aktiven {@link FTheme} ableiten. */
    public void setWaterColor(Color waterColor) {
        this.waterColor = waterColor;
        requestRender();
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
        requestRender();
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = clamp(pitch, 0.05f, 1.25f);
        requestRender();
    }

    public float getZoom() {
        return zoom;
    }

    public void setZoom(float zoom) {
        this.zoom = clamp(zoom, 0.35f, 4f);
        requestRender();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        ensureRunning();
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    public FRegattaBoat getSelectedBoat() {
        return selectedIndex >= 0 && selectedIndex < model.getBoatCount()
                ? model.getBoat(selectedIndex) : null;
    }

    public void setSelectedBoat(FRegattaBoat boat) {
        selectedIndex = -1;
        for (int i = 0; i < model.getBoatCount(); i++) {
            if (model.getBoat(i) == boat) {
                selectedIndex = i;
                break;
            }
        }
        repaint();
    }

    /** Aktuelle Phase eines Boots (Start / Auf Kurs / Zieleinlauf / Im Ziel). */
    public FRegattaPhase getPhase(int boatIndex) {
        if (boatIndex < 0 || boatIndex >= states.length) {
            return FRegattaPhase.IDLE;
        }
        return states[boatIndex].phase;
    }

    /** Aktuelle Segelblähung 0..1 eines Boots — abgeleitet aus der Änderungsrate. */
    public float getSailBulge(int boatIndex) {
        if (boatIndex < 0 || boatIndex >= states.length) {
            return 0f;
        }
        return states[boatIndex].bulge;
    }

    /** Setzt Zieleinläufe und Anzeigewerte zurück — das Rennen startet neu. */
    public void resetRace() {
        finishedCount = 0;
        for (int i = 0; i < states.length; i++) {
            states[i].display = 0d;
            states[i].previous = 0d;
            states[i].rate = 0f;
            states[i].bulge = 0f;
            states[i].heel = 0f;
            states[i].progress = 0f;
            states[i].finished = false;
            states[i].finishBurst = 0f;
            states[i].phase = FRegattaPhase.IDLE;
        }
        requestRender();
    }
}
