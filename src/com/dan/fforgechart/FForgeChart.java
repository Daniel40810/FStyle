package com.dan.fforgechart;

import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FGlowBuffer;
import com.dan.fstyle.FTheme;
import com.dan.ftooltip.FTooltipContent;
import com.dan.ftooltip.FTooltipManager;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.SceneNode;
import com.dan.rayphong.ShadowMap;
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;
import com.dan.rayphong.texture.Texture;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * <b>Glühende Barren auf dem Amboss.</b> Ein 3D-Balkendiagramm, dessen Datenbalken als
 * Metallbarren auf einer Werkbank-Bodenplatte stehen und je nach Wert unterschiedlich stark
 * glühen — von kaltem, dunklem Stahl bis zu orange-weißer Schmiedehitze.
 *
 * <p>Gerendert wird mit dem Software-Rasterizer aus {@code com.dan.rayphong}: Phong-Beleuchtung
 * mit zwei Punktlichtern, Shadow Map für die Schlagschatten auf der Bodenplatte und dem
 * <b>Emissions-Term</b> des Materials für die Glut. Emission ist bewusst licht- und
 * schattenunabhängig — ein heißer Barren leuchtet auch dort, wo ihn kein Licht trifft.</p>
 *
 * <p>Über dem 3D-Bild liegt ein additiver {@link FGlowBuffer} als 2D-Schicht: er trägt den
 * Hitzeschleier über den Barren und die Funken, die bei jedem Wertewechsel aufsteigen.
 * Beides im Bildraum zu machen ist um Größenordnungen billiger als echte Partikelgeometrie
 * und passt zum Leuchtvokabular der F-Bibliothek.</p>
 *
 * <p>Hover-Erkennung läuft ohne ID-Buffer: nach jedem Renderdurchlauf wird die projizierte
 * Bildschirm-Bounding-Box jedes Barrens gespeichert und beim Mausereignis von vorn nach
 * hinten getestet. Der Rasterizer bleibt dadurch unangetastet.</p>
 *
 * <h3>Typische Verwendung</h3>
 * <pre>
 * FForgeChart chart = new FForgeChart();
 * DefaultFForgeChartModel model = new DefaultFForgeChartModel();
 * model.add("Ofen 1", 820);
 * model.add("Ofen 2", 415);
 * chart.setModel(model);
 * new FForgeChartStyler().apply(chart);
 * model.setValue(0, 1180);   // Barren glüht auf, Funken fliegen
 * </pre>
 *
 * @author com.dan
 */
public class FForgeChart extends JComponent {

    // ---- Render-Konstanten ---------------------------------------------
    private static final float NEAR = 0.35f;
    private static final float FAR = 160f;
    private static final float FOV_Y_DEG = 42f;
    private static final int TICK_MS = 16;
    /** Weltmaß, über das eine Bodenkachel läuft. */
    private static final float GROUND_TILE = 1.7f;

    // ---- Daten ----------------------------------------------------------
    private FForgeChartModel model = new DefaultFForgeChartModel();
    private boolean autoScale = true;
    private double minValue = 0d;
    private double maxValue = 1d;

    // ---- Geometrie ------------------------------------------------------
    private FForgeBarShape barShape = FForgeBarShape.INGOT;
    private float barWidth = 0.62f;
    private float barDepth = 0.62f;
    private float barGap = 0.34f;
    private float maxBarHeight = 2.4f;
    private int rodSegments = 20;

    // ---- Bodenplatte ----------------------------------------------------
    private boolean showGround = true;
    private float groundPadding = 1.8f;
    private int groundTextureSize = 512;
    private int groundGridCells = 8;
    private float groundRustiness = 0.35f;

    // ---- Licht & Schatten ----------------------------------------------
    private boolean showShadows = true;
    private int shadowMapSize = 640;
    private float ambientIntensity = 0.30f;
    private float keyLightIntensity = 1.15f;
    private float fillLightIntensity = 0.55f;

    // ---- Glut & Funken --------------------------------------------------
    private FForgeHeatRamp heatRamp = FForgeHeatRamp.FORGE;
    private float glowIntensity = 1f;
    private float hoverBoost = 0.85f;
    private boolean sparksEnabled = true;
    private int sparkBurstCount = 26;
    private int sparkLifeMs = 900;

    // ---- Kamera ---------------------------------------------------------
    private float yaw = 0.62f;
    private float pitch = 0.38f;
    private float distance = 8.5f;
    private boolean autoFrame = true;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 8f; // Grad pro Sekunde

    // ---- Verhalten & Beschriftung ---------------------------------------
    private boolean interactive = true;
    private boolean showLabels = true;
    private boolean showValues = true;
    private boolean showTooltip = true;
    private boolean animated = true;
    private float animationSpeed = 0.20f;
    private float overshoot = 0.16f;
    private float renderScale = 0.75f;
    /**
     * Mindestabstand zwischen zwei 3D-Durchläufen während einer Animation. Der
     * Software-Rasterizer läuft synchron auf dem EDT; ihn 60-mal pro Sekunde über die
     * volle Fläche zu schicken würde die Oberfläche blockieren. Die 2D-Glutschicht mit
     * den Funken wird trotzdem bei jedem Tick neu gemalt — die Bewegung bleibt flüssig,
     * nur die Geometrie aktualisiert etwas gröber.
     */
    private int minRenderIntervalMs = 33;
    private String valueFormat = "#,##0.##";
    private Color baseMetalColor; // null = aus der Heat-Ramp

    // ---- Laufzeitzustand -------------------------------------------------
    private float[] anim = new float[0];      // aktuell dargestellte Höhe, normiert
    private float[] targetHeight = new float[0];
    private float[] velocity = new float[0];  // für Overshoot-Einschwingen
    private float[] hover = new float[0];
    private double[] lastValues = new double[0];
    private int hoveredIndex = -1;

    private final List<Spark> sparks = new ArrayList<Spark>();
    private final Random random = new Random(20260808L);

    private BufferedImage frame;
    private final FGlowBuffer glow = new FGlowBuffer();

    /** Bildschirm-Bounding-Boxen der Barren in Komponentenkoordinaten (Hover-Picking). */
    private float[] boxMinX = new float[0];
    private float[] boxMinY = new float[0];
    private float[] boxMaxX = new float[0];
    private float[] boxMaxY = new float[0];
    private float[] boxDepth = new float[0];
    private float[] topScreenX = new float[0];
    private float[] topScreenY = new float[0];
    private float[] topScreenR = new float[0];
    private float[] baseScreenX = new float[0];
    private float[] baseScreenY = new float[0];
    private boolean[] boxValid = new boolean[0];

    private Mat4 lastView = Mat4.identity();
    private Mat4 lastProjection = Mat4.identity();
    private float lastRenderToComponent = 1f;

    private Texture groundDiffuse;
    private Texture groundSpecular;
    private String groundCacheKey = "";

    private boolean dirty3d = true;
    private long lastRenderMillis;
    private long lastTickNanos;
    private int lastMouseX;
    private int lastMouseY;
    private boolean dragging;

    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            syncToModel(true);
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            groundCacheKey = ""; // Bodenton kommt aus dem Theme -> Textur neu backen
            dirty3d = true;
            renderNow();
        }
    };

    // ====================================================================
    // Konstruktion
    // ====================================================================

    public FForgeChart() {
        setOpaque(true);
        setFocusable(true);

        // Timer VOR der ersten Model-Synchronisation anlegen: syncToModel() ruft am Ende
        // ensureRunning(), das den Timer bereits braucht.
        timer = new Timer(TICK_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        model.addPropertyChangeListener(modelListener);
        syncToModel(false);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                dragging = true;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = barAt(e.getX(), e.getY());
                if (idx >= 0) {
                    fireBarClicked(idx);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                yaw += dx * 0.009f;
                pitch = clamp(pitch + dy * 0.007f, 0.02f, 1.35f);
                dirty3d = true;
                renderNow();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                updateHover(-1, -1);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (!interactive) {
                    return;
                }
                autoFrame = false;
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.09f), 2.5f, 60f);
                dirty3d = true;
                renderNow();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                dirty3d = true;
                renderNow();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        installTooltip();
        lastTickNanos = System.nanoTime();
        dirty3d = true;
        renderNow();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        FTooltipManager.getInstance().uninstall(this);
        timer.stop();
        super.removeNotify();
    }

    private void installTooltip() {
        FTooltipManager mgr = FTooltipManager.getInstance();
        mgr.uninstall(this);
        if (!showTooltip) {
            return;
        }
        mgr.install(this, new FTooltipManager.ContentSupplier() {
            @Override
            public FTooltipContent getContent(MouseEvent e) {
                if (e == null) {
                    return null;
                }
                int idx = barAt(e.getX(), e.getY());
                if (idx < 0 || idx >= model.getBarCount()) {
                    return null;
                }
                FForgeBar bar = model.getBar(idx);
                float t = normalized(bar.getValue());
                String unit = bar.getUnit() == null ? "" : " " + bar.getUnit();
                return FTooltipContent.of(formatValue(bar.getValue()) + unit)
                        .withHeader(bar.getLabel())
                        .withAccent(heatRamp.glowAt(t))
                        .addLine("Glut " + Math.round(t * 100f) + " %");
            }
        });
    }

    // ====================================================================
    // Model-Anbindung
    // ====================================================================

    /**
     * Gleicht die Zustandsarrays an die Model-Größe an und ermittelt per Wertevergleich,
     * welche Barren sich geändert haben — daraus entsteht der Funkenflug. Der Vergleich
     * hier statt Index-Events im Model hält den Model-Vertrag schlank und funktioniert
     * auch bei fremden {@link FForgeChartModel}-Implementierungen.
     */
    private void syncToModel(boolean allowSparks) {
        int n = model == null ? 0 : model.getBarCount();

        if (anim.length != n) {
            anim = resize(anim, n);
            targetHeight = resize(targetHeight, n);
            velocity = resize(velocity, n);
            hover = resize(hover, n);
            boxMinX = resize(boxMinX, n);
            boxMinY = resize(boxMinY, n);
            boxMaxX = resize(boxMaxX, n);
            boxMaxY = resize(boxMaxY, n);
            boxDepth = resize(boxDepth, n);
            topScreenX = resize(topScreenX, n);
            topScreenY = resize(topScreenY, n);
            topScreenR = resize(topScreenR, n);
            baseScreenX = resize(baseScreenX, n);
            baseScreenY = resize(baseScreenY, n);
            boxValid = Arrays.copyOf(boxValid, n);
            lastValues = Arrays.copyOf(lastValues, n);
            allowSparks = false; // Strukturänderung ist kein Wertewechsel
        }

        updateAutoScale();

        for (int i = 0; i < n; i++) {
            double v = model.getBar(i).getValue();
            if (allowSparks && sparksEnabled && v != lastValues[i]) {
                spawnSparks(i, v - lastValues[i]);
            }
            lastValues[i] = v;
            targetHeight[i] = normalized(v);
            if (!animated) {
                anim[i] = targetHeight[i];
                velocity[i] = 0f;
            }
        }

        if (hoveredIndex >= n) {
            hoveredIndex = -1;
        }
        dirty3d = true;
        renderNow();
        ensureRunning();
    }

    private void updateAutoScale() {
        if (!autoScale || model == null || model.getBarCount() == 0) {
            return;
        }
        double lo = Double.POSITIVE_INFINITY;
        double hi = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < model.getBarCount(); i++) {
            double v = model.getBar(i).getValue();
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        // Nullbasiert, solange alle Werte positiv sind — sonst wirkt der kleinste Barren
        // wie "kein Wert", obwohl er einer ist.
        minValue = Math.min(0d, lo);
        maxValue = hi > minValue ? hi : minValue + 1d;
    }

    /** Wert → normierte Höhe/Hitze in [0,1]. */
    private float normalized(double value) {
        double span = maxValue - minValue;
        if (span <= 1e-9) {
            return 0f;
        }
        return clamp((float) ((value - minValue) / span), 0f, 1f);
    }

    private static float[] resize(float[] src, int n) {
        return Arrays.copyOf(src, n);
    }

    // ====================================================================
    // Animation
    // ====================================================================

    private void ensureRunning() {
        if (timer != null && !timer.isRunning() && needsTicking()) {
            lastTickNanos = System.nanoTime();
            timer.start();
        }
    }

    private boolean needsTicking() {
        if (autoRotate || !sparks.isEmpty()) {
            return true;
        }
        for (int i = 0; i < anim.length; i++) {
            if (Math.abs(targetHeight[i] - anim[i]) > 0.0015f || Math.abs(velocity[i]) > 0.0015f) {
                return true;
            }
            float target = (i == hoveredIndex) ? 1f : 0f;
            if (Math.abs(target - hover[i]) > 0.004f) {
                return true;
            }
        }
        return false;
    }

    private void tick() {
        long now = System.nanoTime();
        float dt = (float) ((now - lastTickNanos) / 1_000_000_000d);
        lastTickNanos = now;
        if (dt <= 0f || dt > 0.25f) {
            dt = TICK_MS / 1000f;
        }

        boolean geometryChanged = false;

        if (autoRotate && !dragging) {
            yaw += (float) Math.toRadians(autoRotateSpeed) * dt;
            geometryChanged = true;
        }

        // Höhen-Einschwingen mit Overshoot: Feder-Dämpfer statt reinem Lerp, damit der
        // Barren beim Hochglühen kurz über das Ziel hinausschießt und sich dann setzt.
        for (int i = 0; i < anim.length; i++) {
            float diff = targetHeight[i] - anim[i];
            if (Math.abs(diff) > 0.0008f || Math.abs(velocity[i]) > 0.0008f) {
                velocity[i] += diff * animationSpeed * (1f + overshoot * 3f);
                velocity[i] *= (1f - Math.min(0.9f, animationSpeed * 2f + 0.35f));
                anim[i] += velocity[i];
                if (Math.abs(targetHeight[i] - anim[i]) < 0.0015f && Math.abs(velocity[i]) < 0.0015f) {
                    anim[i] = targetHeight[i];
                    velocity[i] = 0f;
                }
                geometryChanged = true;
            }

            float hTarget = (i == hoveredIndex) ? 1f : 0f;
            float hDiff = hTarget - hover[i];
            if (Math.abs(hDiff) > 0.004f) {
                hover[i] += hDiff * 0.24f;
                geometryChanged = true;
            } else if (hover[i] != hTarget) {
                hover[i] = hTarget;
                geometryChanged = true;
            }
        }

        boolean sparksAlive = advanceSparks(dt);
        boolean settled = !needsTicking();

        if (geometryChanged) {
            dirty3d = true;
            long nowMs = System.currentTimeMillis();
            // Gedrosselt neu rendern — aber immer dann, wenn die Animation zur Ruhe kommt,
            // damit das letzte (exakte) Bild garantiert gezeichnet wird.
            if (settled || nowMs - lastRenderMillis >= minRenderIntervalMs) {
                renderNow();
            } else {
                repaint(); // Glut/Funken-Overlay läuft weiter mit voller Bildrate
            }
        } else if (sparksAlive) {
            repaint();
        }

        if (settled) {
            timer.stop();
        }
    }

    // ====================================================================
    // Funken
    // ====================================================================

    /** Ein Funke lebt im Weltraum und wird erst beim Malen ins Bild projiziert. */
    private static final class Spark {
        float x, y, z;
        float vx, vy, vz;
        float age;
        float life;
        float heat;
        float size;
    }

    private void spawnSparks(int index, double delta) {
        if (!sparksEnabled || index < 0 || index >= model.getBarCount()) {
            return;
        }
        Vec3 top = barTopWorld(index, normalized(model.getBar(index).getValue()));
        float heat = normalized(model.getBar(index).getValue());
        // Größerer Sprung => mehr Funken, aber gedeckelt.
        double span = Math.max(1e-9, maxValue - minValue);
        float magnitude = (float) Math.min(1.6, Math.abs(delta) / span * 3.0 + 0.35);
        int count = Math.max(4, Math.round(sparkBurstCount * magnitude));

        for (int i = 0; i < count; i++) {
            Spark s = new Spark();
            float a = random.nextFloat() * (float) (Math.PI * 2);
            float radial = 0.35f + random.nextFloat() * 0.9f;
            s.x = top.x + (random.nextFloat() - 0.5f) * barWidth * 0.7f;
            s.y = top.y + 0.02f;
            s.z = top.z + (random.nextFloat() - 0.5f) * barDepth * 0.7f;
            s.vx = (float) Math.cos(a) * radial;
            s.vz = (float) Math.sin(a) * radial;
            s.vy = 1.9f + random.nextFloat() * 2.6f;
            s.life = (sparkLifeMs / 1000f) * (0.55f + random.nextFloat() * 0.75f);
            s.age = 0f;
            s.heat = clamp(heat + 0.25f + random.nextFloat() * 0.2f, 0f, 1f);
            s.size = 1.4f + random.nextFloat() * 2.6f;
            sparks.add(s);
        }
        ensureRunning();
    }

    /** @return {@code true}, wenn danach noch Funken leben. */
    private boolean advanceSparks(float dt) {
        if (sparks.isEmpty()) {
            return false;
        }
        final float gravity = 6.4f;
        final float drag = 0.86f;
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.age += dt;
            if (s.age >= s.life) {
                sparks.remove(i);
                continue;
            }
            s.vy -= gravity * dt;
            // Luftwiderstand zeitschrittunabhängig: drag ist der Faktor pro Sekunde.
            float d = (float) Math.pow(drag, dt);
            s.vx *= d;
            s.vz *= d;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.z += s.vz * dt;
            if (s.y < 0.02f) {
                // Auf der Bodenplatte abprallen und schnell verglimmen.
                s.y = 0.02f;
                s.vy = -s.vy * 0.32f;
                s.age = Math.max(s.age, s.life * 0.72f);
            }
        }
        return !sparks.isEmpty();
    }

    /** Löst den Funkenflug eines Barrens manuell aus (z. B. für Demos). */
    public void burstSparks(int index) {
        spawnSparks(index, maxValue - minValue);
        repaint();
    }

    // ====================================================================
    // Szenenaufbau
    // ====================================================================

    private float sceneWidth() {
        int n = Math.max(1, model == null ? 0 : model.getBarCount());
        return n * barWidth + (n - 1) * barGap;
    }

    private float barX(int index) {
        return -sceneWidth() / 2f + barWidth / 2f + index * (barWidth + barGap);
    }

    private Vec3 sceneCenter() {
        return new Vec3(0f, maxBarHeight * 0.40f, 0f);
    }

    private Vec3 barTopWorld(int index, float heightNorm) {
        return new Vec3(barX(index), Math.max(0.04f, heightNorm * maxBarHeight), 0f);
    }

    private float effectiveDistance() {
        if (!autoFrame) {
            return distance;
        }
        float span = Math.max(sceneWidth(), maxBarHeight * 1.6f);
        return Math.max(4.5f, span * 1.45f);
    }

    // ====================================================================
    // Rendering
    // ====================================================================

    /** Erzwingt einen sofortigen, synchronen Renderdurchlauf (auch headless nutzbar). */
    public void renderNow() {
        int cw = getWidth();
        int ch = getHeight();
        if (cw <= 1 || ch <= 1) {
            Dimension pref = getPreferredSize();
            cw = pref.width;
            ch = pref.height;
        }
        int rw = Math.max(1, Math.round(cw * clamp(renderScale, 0.25f, 1f)));
        int rh = Math.max(1, Math.round(ch * clamp(renderScale, 0.25f, 1f)));

        long t0 = System.currentTimeMillis();
        FTheme theme = FTheme.getInstance();

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        paintBackdrop(image, theme, rw, rh);

        float[] zBuffer = new float[rw * rh];
        Rasterizer.clearZBuffer(zBuffer);

        Vec3 center = sceneCenter();
        float dist = effectiveDistance();
        float cp = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                center.x + cp * (float) Math.sin(yaw) * dist,
                center.y + (float) Math.sin(pitch) * dist,
                center.z + cp * (float) Math.cos(yaw) * dist);

        Mat4 view = Mat4.lookAt(cameraPos, center, new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), (float) rw / rh, NEAR, FAR);

        // ---- Lichter -----------------------------------------------------
        Vec3 keyPos = new Vec3(center.x + dist * 0.55f, center.y + dist * 0.85f, center.z + dist * 0.62f);
        Vec3 fillPos = new Vec3(center.x - dist * 0.72f, center.y + dist * 0.42f, center.z - dist * 0.55f);

        List<PointLight> lights = new ArrayList<PointLight>(2);
        lights.add(new PointLight(keyPos, warmKeyColor(theme),
                keyLightIntensity * attenuationCompensation(keyPos, center)));
        lights.add(new PointLight(fillPos, theme.getPrimary(),
                fillLightIntensity * attenuationCompensation(fillPos, center)));

        // ---- Barren-Geometrie -------------------------------------------
        int n = model == null ? 0 : model.getBarCount();
        Mesh[] barMeshes = new Mesh[n];
        Mat4[] barModels = new Mat4[n];
        float[] heights = new float[n];

        for (int i = 0; i < n; i++) {
            float hNorm = clamp(anim.length > i ? anim[i] : 0f, 0f, 1.25f);
            float h = Math.max(0.035f, hNorm * maxBarHeight);
            heights[i] = h;
            barMeshes[i] = FIngotMeshFactory.forShape(barShape, barWidth, h, barDepth, rodSegments);
            barModels[i] = Mat4.translation(barX(i), 0f, 0f);
        }

        // ---- Shadow Map (nur die Barren werfen) --------------------------
        List<ShadowSource> shadowSources = new ArrayList<ShadowSource>(2);
        if (showShadows && n > 0) {
            List<SceneNode> casters = new ArrayList<SceneNode>(n);
            for (int i = 0; i < n; i++) {
                casters.add(new SceneNode(barMeshes[i], barModels[i]));
            }
            float lightDist = keyPos.sub(center).length();
            Mat4 lightView = Mat4.lookAt(keyPos, center, new Vec3(0, 1, 0));
            Mat4 lightProjection = Mat4.perspective((float) Math.toRadians(70), 1f,
                    Math.max(0.4f, lightDist * 0.15f), lightDist * 3.2f);
            int sm = Math.max(128, shadowMapSize);
            shadowSources.add(ShadowMap.render(casters, lightView, lightProjection, sm, sm));
        } else {
            shadowSources.add(null);
        }
        shadowSources.add(null); // Fill-Light wirft bewusst keinen zweiten Schatten

        // ---- Bodenplatte -------------------------------------------------
        if (showGround) {
            float gw = Math.max(sceneWidth() + groundPadding * 2f, maxBarHeight * 1.5f);
            float gd = Math.max(barDepth + groundPadding * 2f, gw * 0.55f);
            ensureGroundTexture(theme);
            float tiles = Math.max(1f, gw / GROUND_TILE);
            float tilesD = Math.max(1f, gd / GROUND_TILE);
            Mesh ground = MeshFactory.plane(gw, gd, tiles, tilesD);
            PhongMaterial groundMat = new PhongMaterial(theme.getSurface(), Color.WHITE,
                    0.26f, 0.72f, 0.42f, 24f, groundDiffuse, groundSpecular);
            PhongShader groundShader = new PhongShader(groundMat, cameraPos, lights, shadowSources,
                    Color.WHITE, ambientIntensity);
            Rasterizer.render(ground, Mat4.identity(), view, projection, image, zBuffer, groundShader);
        }

        // ---- Barren ------------------------------------------------------
        for (int i = 0; i < n; i++) {
            PhongMaterial mat = barMaterial(i);
            PhongShader shader = new PhongShader(mat, cameraPos, lights, shadowSources,
                    Color.WHITE, ambientIntensity);
            Rasterizer.render(barMeshes[i], barModels[i], view, projection, image, zBuffer, shader);
        }

        // ---- Projektionen für Hover, Labels und Glut-Halo ----------------
        this.lastView = view;
        this.lastProjection = projection;
        this.lastRenderToComponent = (float) cw / rw;
        projectBars(heights, view, projection, rw, rh, cameraPos);

        this.frame = image;
        this.dirty3d = false;
        this.lastRenderMillis = System.currentTimeMillis();
        fireRendered(n, this.lastRenderMillis - t0);
        repaint();
    }

    /** Material eines Barrens inklusive Glut und Hover-Aufglühen. */
    private PhongMaterial barMaterial(int index) {
        float t = clamp(anim.length > index ? anim[index] : 0f, 0f, 1f);
        float h = hover.length > index ? hover[index] : 0f;

        FForgeBar bar = model.getBar(index);
        Color metal = bar.getOverrideColor() != null ? bar.getOverrideColor() : heatRamp.metalAt(t);
        if (bar.getOverrideColor() == null && baseMetalColor != null) {
            metal = mix(baseMetalColor, heatRamp.metalAt(t), 0.45f);
        }

        // Hover schiebt den Barren ein Stück die Hitzeskala hoch statt nur heller zu werden —
        // dadurch wandert die Glut auch farblich Richtung Orange/Weiß.
        float hot = clamp(t + 0.16f * h, 0f, 1f);
        Color emission = heatRamp.emissionAt(hot);
        float strength = heatRamp.emissionStrengthAt(t) * glowIntensity * (1f + hoverBoost * h)
                + 0.09f * h;

        return new PhongMaterial(metal, Color.WHITE, 0.14f, 0.58f, 0.80f, 46f)
                .withReflection(null, 0.28f, 0.58f)   // metallisches Fresnel-Schimmern
                .withEmission(emission, strength);
    }

    /** Hintergrund: dunkler Vertikalverlauf, damit die Werkbank nicht im Nichts steht. */
    private void paintBackdrop(BufferedImage image, FTheme theme, int w, int h) {
        Graphics2D g2 = image.createGraphics();
        try {
            Color bg = theme.getBackground();
            Color top = darken(bg, 0.55f);
            g2.setPaint(new GradientPaint(0, 0, top, 0, h, bg));
            g2.fillRect(0, 0, w, h);
        } finally {
            g2.dispose();
        }
    }

    private void ensureGroundTexture(FTheme theme) {
        String key = theme.getSurface().getRGB() + "/" + groundTextureSize + "/"
                + groundGridCells + "/" + groundRustiness;
        if (key.equals(groundCacheKey) && groundDiffuse != null) {
            return;
        }
        int size = Math.max(64, groundTextureSize);
        groundDiffuse = FAnvilTextureFactory.workbench(size, darken(theme.getSurface(), 0.85f),
                groundGridCells, groundRustiness, 7L);
        groundSpecular = FAnvilTextureFactory.workbenchSpecular(size, groundGridCells, groundRustiness, 7L);
        groundCacheKey = key;
    }

    /**
     * Kompensiert die quadratische Abstandsdämpfung, sodass {@code keyLightIntensity == 1}
     * "volle Helligkeit im Szenenzentrum" bedeutet — unabhängig davon, wie weit die Kamera
     * (und damit die mitgeführten Lichter) gerade weg ist.
     */
    private static float attenuationCompensation(Vec3 lightPos, Vec3 target) {
        float d = lightPos.sub(target).length();
        return 1f + 0.09f * d + 0.032f * d * d;
    }

    private static Color warmKeyColor(FTheme theme) {
        // Schmiedelicht ist warm; das Theme-Accent nur beimischen, damit die Familie
        // farblich zusammenbleibt.
        return mix(new Color(0xFF, 0xE2, 0xC0), theme.getAccent(), 0.18f);
    }

    // ====================================================================
    // Projektion / Picking
    // ====================================================================

    private void projectBars(float[] heights, Mat4 view, Mat4 projection, int rw, int rh, Vec3 cameraPos) {
        int n = heights.length;
        float scale = lastRenderToComponent;

        for (int i = 0; i < n; i++) {
            float x = barX(i);
            float hw = barWidth / 2f;
            float hd = barDepth / 2f;
            float h = heights[i];

            float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            boolean valid = true;

            for (int c = 0; c < 8; c++) {
                float px = x + ((c & 1) == 0 ? -hw : hw);
                float py = (c & 2) == 0 ? 0f : h;
                float pz = (c & 4) == 0 ? -hd : hd;
                float[] s = project(new Vec3(px, py, pz), view, projection, rw, rh);
                if (s == null) {
                    valid = false;
                    break;
                }
                minX = Math.min(minX, s[0]);
                maxX = Math.max(maxX, s[0]);
                minY = Math.min(minY, s[1]);
                maxY = Math.max(maxY, s[1]);
            }

            boxValid[i] = valid;
            if (!valid) {
                continue;
            }
            boxMinX[i] = minX * scale;
            boxMaxX[i] = maxX * scale;
            boxMinY[i] = minY * scale;
            boxMaxY[i] = maxY * scale;
            boxDepth[i] = new Vec3(x, h * 0.5f, 0f).sub(cameraPos).length();

            float[] top = project(new Vec3(x, h, 0f), view, projection, rw, rh);
            float[] base = project(new Vec3(x, 0f, 0f), view, projection, rw, rh);
            if (top != null) {
                topScreenX[i] = top[0] * scale;
                topScreenY[i] = top[1] * scale;
                // Halo-Radius aus der projizierten Barrenbreite ableiten: weit entfernte
                // Barren bekommen automatisch einen kleineren Hitzeschleier.
                topScreenR[i] = Math.max(4f, (maxX - minX) * scale * 0.55f);
            }
            if (base != null) {
                baseScreenX[i] = base[0] * scale;
                baseScreenY[i] = base[1] * scale;
            }
        }
    }

    /** Weltpunkt → Bildschirmkoordinaten der Renderauflösung, oder {@code null} hinter der Kamera. */
    private static float[] project(Vec3 p, Mat4 view, Mat4 projection, int w, int h) {
        Vec3 viewPos = view.transform(p, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 1e-5f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        // Gleiche Abbildung wie im Rasterizer, damit Overlay und 3D-Bild exakt deckungsgleich sind.
        return new float[] {
                (ndc.x * 0.5f + 0.5f) * w,
                (1f - (ndc.y * 0.5f + 0.5f)) * h
        };
    }

    /**
     * Barren unter dem Mauszeiger, oder -1. Ohne ID-Buffer: die gespeicherten Bounding-Boxen
     * werden getestet und bei Überlappung der kameranächste gewählt.
     */
    public int barAt(int x, int y) {
        int best = -1;
        float bestDepth = Float.POSITIVE_INFINITY;
        for (int i = 0; i < boxValid.length; i++) {
            if (!boxValid[i]) {
                continue;
            }
            if (x >= boxMinX[i] && x <= boxMaxX[i] && y >= boxMinY[i] && y <= boxMaxY[i]) {
                if (boxDepth[i] < bestDepth) {
                    bestDepth = boxDepth[i];
                    best = i;
                }
            }
        }
        return best;
    }

    private void updateHover(int x, int y) {
        int idx = (interactive && x >= 0) ? barAt(x, y) : -1;
        if (idx == hoveredIndex) {
            return;
        }
        hoveredIndex = idx;
        fireBarHovered(idx);
        ensureRunning();
        repaint();
    }

    /** Index des aktuell überfahrenen Barrens, oder -1. */
    public int getHoveredIndex() {
        return hoveredIndex;
    }

    // ====================================================================
    // Malen
    // ====================================================================

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        // Bewusst NUR bei fehlendem Bild rendern, nicht bei dirty3d: sonst würde jeder
        // repaint() der Funkenschicht die Render-Drosselung in tick() wieder aushebeln.
        if (frame == null) {
            renderNow();
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (frame != null) {
                g2.drawImage(frame, 0, 0, w, h, null);
            } else {
                g2.setColor(FTheme.getInstance().getBackground());
                g2.fillRect(0, 0, w, h);
            }

            paintGlowOverlay(g2, w, h);
            paintCaptions(g2);
        } finally {
            g2.dispose();
        }
    }

    /**
     * Additive 2D-Schicht: Hitzeschleier über den Barren plus Funken. Läuft über den
     * {@link FGlowBuffer}, weil tausende halbtransparente Kreise einzeln über
     * {@code Graphics2D} zu malen zu langsam wäre.
     */
    private void paintGlowOverlay(Graphics2D g2, int w, int h) {
        glow.resize(w, h);
        glow.clear();

        int n = Math.min(topScreenX.length, model == null ? 0 : model.getBarCount());
        for (int i = 0; i < n; i++) {
            if (!boxValid[i]) {
                continue;
            }
            float t = clamp(anim.length > i ? anim[i] : 0f, 0f, 1f);
            float hv = hover.length > i ? hover[i] : 0f;
            float strength = heatRamp.emissionStrengthAt(t) * glowIntensity * (1f + hoverBoost * hv);
            if (strength <= 0.02f) {
                continue;
            }
            Color c = heatRamp.glowAt(clamp(t + 0.16f * hv, 0f, 1f));
            float radius = topScreenR[i] * (1.5f + 0.9f * strength + 0.5f * hv);
            glow.addDisc(topScreenX[i], topScreenY[i], radius,
                    c.getRed(), c.getGreen(), c.getBlue(), Math.min(0.62, 0.42 * strength + 0.20 * hv));
            // Enger, heller Kern direkt auf der Deckfläche.
            glow.addDisc(topScreenX[i], topScreenY[i], topScreenR[i] * (0.65f + 0.25f * hv),
                    c.getRed(), c.getGreen(), c.getBlue(), Math.min(0.75, 0.50 * strength));
        }

        for (int i = 0; i < sparks.size(); i++) {
            Spark s = sparks.get(i);
            float[] p = project(new Vec3(s.x, s.y, s.z), lastView, lastProjection, w, h);
            if (p == null) {
                continue;
            }
            float lifeLeft = 1f - s.age / s.life;
            // Funken kühlen im Flug ab: Farbe wandert die Hitzerampe hinunter.
            Color c = heatRamp.glowAt(s.heat * (0.35f + 0.65f * lifeLeft));
            double intensity = 0.85 * lifeLeft * lifeLeft;
            glow.addDisc(p[0], p[1], s.size * (0.6f + 1.4f * lifeLeft),
                    c.getRed(), c.getGreen(), c.getBlue(), intensity);
        }

        glow.drawTo(g2);
    }

    private void paintCaptions(Graphics2D g2) {
        if (!showLabels && !showValues) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        Font font = theme.getFont(FFontRole.CAPTION);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();

        int n = Math.min(baseScreenX.length, model == null ? 0 : model.getBarCount());
        for (int i = 0; i < n; i++) {
            if (!boxValid[i]) {
                continue;
            }
            FForgeBar bar = model.getBar(i);
            float hv = hover.length > i ? hover[i] : 0f;

            if (showLabels && bar.getLabel().length() > 0) {
                String label = bar.getLabel();
                int tw = fm.stringWidth(label);
                float x = baseScreenX[i] - tw / 2f;
                float y = baseScreenY[i] + fm.getAscent() + 6f;
                g2.setColor(blend(theme.getTextMuted(), theme.getText(), hv));
                g2.drawString(label, x, y);
            }

            if (showValues) {
                String value = formatValue(bar.getValue());
                if (bar.getUnit() != null) {
                    value = value + " " + bar.getUnit();
                }
                int tw = fm.stringWidth(value);
                float x = topScreenX[i] - tw / 2f;
                float y = topScreenY[i] - 8f - topScreenR[i] * 0.35f;
                float t = clamp(anim.length > i ? anim[i] : 0f, 0f, 1f);
                g2.setColor(blend(theme.getText(), heatRamp.glowAt(t), 0.35f + 0.5f * hv));
                g2.drawString(value, x, y);
            }
        }
    }

    private String formatValue(double v) {
        try {
            return new DecimalFormat(valueFormat).format(v);
        } catch (IllegalArgumentException ex) {
            return String.valueOf(v);
        }
    }

    // ====================================================================
    // Bean-Properties
    // ====================================================================

    public FForgeChartModel getModel() {
        return model;
    }

    public void setModel(FForgeChartModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model == null ? new DefaultFForgeChartModel() : model;
        this.model.addPropertyChangeListener(modelListener);
        this.hoveredIndex = -1;
        syncToModel(false);
    }

    public FForgeBarShape getBarShape() {
        return barShape;
    }

    public void setBarShape(FForgeBarShape barShape) {
        this.barShape = barShape == null ? FForgeBarShape.INGOT : barShape;
        invalidate3d();
    }

    public FForgeHeatRamp getHeatRamp() {
        return heatRamp;
    }

    public void setHeatRamp(FForgeHeatRamp heatRamp) {
        this.heatRamp = heatRamp == null ? FForgeHeatRamp.FORGE : heatRamp;
        invalidate3d();
    }

    public float getBarWidth() {
        return barWidth;
    }

    public void setBarWidth(float barWidth) {
        this.barWidth = Math.max(0.05f, barWidth);
        invalidate3d();
    }

    public float getBarDepth() {
        return barDepth;
    }

    public void setBarDepth(float barDepth) {
        this.barDepth = Math.max(0.05f, barDepth);
        invalidate3d();
    }

    public float getBarGap() {
        return barGap;
    }

    public void setBarGap(float barGap) {
        this.barGap = Math.max(0f, barGap);
        invalidate3d();
    }

    public float getMaxBarHeight() {
        return maxBarHeight;
    }

    public void setMaxBarHeight(float maxBarHeight) {
        this.maxBarHeight = Math.max(0.2f, maxBarHeight);
        invalidate3d();
    }

    public int getRodSegments() {
        return rodSegments;
    }

    public void setRodSegments(int rodSegments) {
        this.rodSegments = Math.max(3, rodSegments);
        invalidate3d();
    }

    public boolean isShowGround() {
        return showGround;
    }

    public void setShowGround(boolean showGround) {
        this.showGround = showGround;
        invalidate3d();
    }

    public float getGroundPadding() {
        return groundPadding;
    }

    public void setGroundPadding(float groundPadding) {
        this.groundPadding = Math.max(0f, groundPadding);
        invalidate3d();
    }

    public int getGroundTextureSize() {
        return groundTextureSize;
    }

    public void setGroundTextureSize(int groundTextureSize) {
        this.groundTextureSize = Math.max(64, groundTextureSize);
        groundCacheKey = "";
        invalidate3d();
    }

    public int getGroundGridCells() {
        return groundGridCells;
    }

    public void setGroundGridCells(int groundGridCells) {
        this.groundGridCells = Math.max(0, groundGridCells);
        groundCacheKey = "";
        invalidate3d();
    }

    public float getGroundRustiness() {
        return groundRustiness;
    }

    public void setGroundRustiness(float groundRustiness) {
        this.groundRustiness = clamp(groundRustiness, 0f, 1f);
        groundCacheKey = "";
        invalidate3d();
    }

    public boolean isShowShadows() {
        return showShadows;
    }

    public void setShowShadows(boolean showShadows) {
        this.showShadows = showShadows;
        invalidate3d();
    }

    public int getShadowMapSize() {
        return shadowMapSize;
    }

    public void setShadowMapSize(int shadowMapSize) {
        this.shadowMapSize = Math.max(128, shadowMapSize);
        invalidate3d();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = clamp(ambientIntensity, 0f, 2f);
        invalidate3d();
    }

    public float getKeyLightIntensity() {
        return keyLightIntensity;
    }

    public void setKeyLightIntensity(float keyLightIntensity) {
        this.keyLightIntensity = Math.max(0f, keyLightIntensity);
        invalidate3d();
    }

    public float getFillLightIntensity() {
        return fillLightIntensity;
    }

    public void setFillLightIntensity(float fillLightIntensity) {
        this.fillLightIntensity = Math.max(0f, fillLightIntensity);
        invalidate3d();
    }

    public float getGlowIntensity() {
        return glowIntensity;
    }

    public void setGlowIntensity(float glowIntensity) {
        this.glowIntensity = clamp(glowIntensity, 0f, 3f);
        invalidate3d();
    }

    public float getHoverBoost() {
        return hoverBoost;
    }

    public void setHoverBoost(float hoverBoost) {
        this.hoverBoost = clamp(hoverBoost, 0f, 3f);
        invalidate3d();
    }

    public boolean isSparksEnabled() {
        return sparksEnabled;
    }

    public void setSparksEnabled(boolean sparksEnabled) {
        this.sparksEnabled = sparksEnabled;
        if (!sparksEnabled) {
            sparks.clear();
        }
        repaint();
    }

    public int getSparkBurstCount() {
        return sparkBurstCount;
    }

    public void setSparkBurstCount(int sparkBurstCount) {
        this.sparkBurstCount = Math.max(0, sparkBurstCount);
    }

    public int getSparkLifeMs() {
        return sparkLifeMs;
    }

    public void setSparkLifeMs(int sparkLifeMs) {
        this.sparkLifeMs = Math.max(50, sparkLifeMs);
    }

    public float getYaw() {
        return (float) Math.toDegrees(yaw);
    }

    public void setYaw(float degrees) {
        this.yaw = (float) Math.toRadians(degrees);
        invalidate3d();
    }

    public float getPitch() {
        return (float) Math.toDegrees(pitch);
    }

    public void setPitch(float degrees) {
        this.pitch = clamp((float) Math.toRadians(degrees), 0.02f, 1.35f);
        invalidate3d();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 2.5f, 60f);
        this.autoFrame = false;
        invalidate3d();
    }

    public boolean isAutoFrame() {
        return autoFrame;
    }

    public void setAutoFrame(boolean autoFrame) {
        this.autoFrame = autoFrame;
        invalidate3d();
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

    public boolean isInteractive() {
        return interactive;
    }

    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (!interactive) {
            updateHover(-1, -1);
        }
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        repaint();
    }

    public boolean isShowValues() {
        return showValues;
    }

    public void setShowValues(boolean showValues) {
        this.showValues = showValues;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
        if (isDisplayable()) {
            installTooltip();
        }
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            for (int i = 0; i < anim.length; i++) {
                anim[i] = targetHeight[i];
                velocity[i] = 0f;
            }
            invalidate3d();
        } else {
            ensureRunning();
        }
    }

    public float getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(float animationSpeed) {
        this.animationSpeed = clamp(animationSpeed, 0.02f, 0.8f);
    }

    public float getOvershoot() {
        return overshoot;
    }

    public void setOvershoot(float overshoot) {
        this.overshoot = clamp(overshoot, 0f, 0.8f);
    }

    public float getRenderScale() {
        return renderScale;
    }

    public void setRenderScale(float renderScale) {
        this.renderScale = clamp(renderScale, 0.25f, 1f);
        invalidate3d();
    }

    public int getMinRenderIntervalMs() {
        return minRenderIntervalMs;
    }

    public void setMinRenderIntervalMs(int minRenderIntervalMs) {
        this.minRenderIntervalMs = Math.max(0, minRenderIntervalMs);
    }

    public String getValueFormat() {
        return valueFormat;
    }

    public void setValueFormat(String valueFormat) {
        this.valueFormat = valueFormat == null ? "#,##0.##" : valueFormat;
        repaint();
    }

    /** {@code null} = Metallton vollständig aus der Heat-Ramp (Standard). */
    public Color getBaseMetalColor() {
        return baseMetalColor;
    }

    public void setBaseMetalColor(Color baseMetalColor) {
        this.baseMetalColor = baseMetalColor;
        invalidate3d();
    }

    public boolean isAutoScale() {
        return autoScale;
    }

    public void setAutoScale(boolean autoScale) {
        this.autoScale = autoScale;
        syncToModel(false);
    }

    public double getMinValue() {
        return minValue;
    }

    public void setMinValue(double minValue) {
        this.minValue = minValue;
        this.autoScale = false;
        syncToModel(false);
    }

    public double getMaxValue() {
        return maxValue;
    }

    public void setMaxValue(double maxValue) {
        this.maxValue = maxValue;
        this.autoScale = false;
        syncToModel(false);
    }

    // ====================================================================
    // Listener
    // ====================================================================

    public void addFForgeChartListener(FForgeChartListener l) {
        listenerList.add(FForgeChartListener.class, l);
    }

    public void removeFForgeChartListener(FForgeChartListener l) {
        listenerList.remove(FForgeChartListener.class, l);
    }

    private void fireBarHovered(int index) {
        FForgeBar bar = (index >= 0 && index < model.getBarCount()) ? model.getBar(index) : null;
        for (FForgeChartListener l : listenerList.getListeners(FForgeChartListener.class)) {
            l.barHovered(index, bar);
        }
    }

    private void fireBarClicked(int index) {
        FForgeBar bar = (index >= 0 && index < model.getBarCount()) ? model.getBar(index) : null;
        for (FForgeChartListener l : listenerList.getListeners(FForgeChartListener.class)) {
            l.barClicked(index, bar);
        }
    }

    private void fireRendered(int barCount, long millis) {
        for (FForgeChartListener l : listenerList.getListeners(FForgeChartListener.class)) {
            l.rendered(barCount, millis);
        }
    }

    // ====================================================================
    // Hilfen
    // ====================================================================

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(520, 320);
    }

    /** Markiert das 3D-Bild als veraltet und rendert neu, sobald die Komponente sichtbar ist. */
    private void invalidate3d() {
        dirty3d = true;
        if (isDisplayable() || frame != null) {
            renderNow();
        } else {
            repaint();
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Color mix(Color a, Color b, float f) {
        float t = clamp(f, 0f, 1f);
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static Color blend(Color a, Color b, float f) {
        return mix(a, b, f);
    }

    private static Color darken(Color c, float factor) {
        float f = clamp(factor, 0f, 4f);
        return new Color(
                Math.min(255, Math.round(c.getRed() * f)),
                Math.min(255, Math.round(c.getGreen() * f)),
                Math.min(255, Math.round(c.getBlue() * f)));
    }
}
