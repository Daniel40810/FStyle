package com.dan.fphongscatter3d;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.SceneNode;
import com.dan.rayphong.ShadowMap;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 3D-Streudiagramm mit echter Phong-Beleuchtung und Shadow Maps.
 *
 * <p>Jeder Datenpunkt ist eine geschattete Kugel. Damit trägt ein einziges Diagramm
 * <b>fünf</b> Datendimensionen: {@code x}, {@code y} und {@code z} als Position,
 * die Kugelgröße und die Farbe über eine {@link FColorScale}. Die Schatten auf der Bodenebene
 * werden nicht gefaked, sondern aus einer echten {@link ShadowMap} gesampelt — dadurch liest man
 * die Höhe ({@code z}) eines Punktes auch dann ab, wenn die Perspektive mehrdeutig ist.</p>
 *
 * <h3>Achsenkonvention</h3>
 * <p>{@code x}/{@code y} spannen die <b>Bodenebene</b> auf, {@code z} ist die <b>Höhenachse</b>.
 * Intern wird auf Y-Up-Weltkoordinaten abgebildet ({@code worldY = z}), das ist aber ein
 * Implementierungsdetail — die API spricht durchgängig x/y/z.</p>
 *
 * <h3>Interaktion</h3>
 * <ul>
 *   <li>Ziehen mit links: Orbit (Yaw/Pitch)</li>
 *   <li>Mausrad: Zoom</li>
 *   <li>Ziehen mit rechts / Shift+links: Höhe des Kamerafokus verschieben</li>
 *   <li>Hover: Popup mit den Werten des Punktes</li>
 *   <li>Klick: Auswahl, meldet an {@link FScatterSelectionListener}</li>
 * </ul>
 *
 * <p>Gerendert wird synchron auf dem EDT über den Software-Rasterizer aus
 * {@code com.dan.rayphong}. Während des Ziehens fällt die Qualität automatisch eine Stufe ab
 * ({@link #setInteractiveQualityFallback(boolean)}), damit das Orbiten flüssig bleibt.</p>
 *
 * @author com.dan
 */
public class FPhongScatter3D extends JComponent {

    // ---- feste Geometrie des Plot-Volumens (Weltkoordinaten) ----
    private static final float PLOT_SIZE = 4.4f;    // Kantenlänge der Bodenfläche (X/Z)
    private static final float PLOT_HEIGHT = 3.0f;  // Höhe des Plot-Volumens (Y)
    private static final float GRID_LIFT = 0.006f;  // Gitter minimal über dem Boden gegen Z-Fighting
    private static final float NEAR = 0.1f;
    private static final float FAR = 120f;
    private static final float FOV_Y_DEG = 46f;
    private static final int TIMER_INTERVAL_MS = 16;

    // ---- Model & Achsen ----
    private FScatterDataModel model = DefaultFScatterDataModel.sampleClusters(90, 7L);
    private final FScatterAxis xAxis = new FScatterAxis("X");
    private final FScatterAxis yAxis = new FScatterAxis("Y");
    private final FScatterAxis zAxis = new FScatterAxis("Z");
    private final FScatterAxis sizeAxis = new FScatterAxis("Größe");
    private final FScatterAxis colorAxis = new FScatterAxis("Wert");

    // ---- Aussehen ----
    private FColorScale colorScale = FColorScale.WINE_TEAL;
    private FScatterQuality quality = FScatterQuality.MEDIUM;
    private boolean interactiveQualityFallback = true;
    private float minPointRadius = 0.055f;
    private float maxPointRadius = 0.185f;
    private float pointShininess = 96f;
    private float pointSpecular = 0.75f;
    private float ambientIntensity = 0.34f;
    private boolean showGround = true;
    private boolean showShadows = true;
    private boolean showGrid = true;
    private boolean showAxes = true;
    private boolean showTickLabels = true;
    private boolean showDropLines = false;
    private boolean showLegend = true;
    private boolean showTooltip = true;
    private int gridDivisions = 4;
    private int maxShadowCasters = 1200;
    private Color backgroundColor = null;   // null => FTheme.getBackground()
    private Color gridColor = null;         // null => aus FTheme abgeleitet
    private Color textColor = null;         // null => FTheme.getText()

    // ---- Kamera ----
    private float yaw = 0.72f;
    private float pitch = 0.42f;
    private float distance = 9.6f;
    private float focusHeight = PLOT_HEIGHT * 0.42f;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.006f;

    // ---- Laufzeitzustand ----
    private BufferedImage frame;
    private float[] zBuffer;
    private int renderWidth;
    private int renderHeight;
    private Mesh sphereMesh;
    private int sphereMeshStacks = -1;
    private int sphereMeshSlices = -1;

    private float[] screenX = new float[0];
    private float[] screenY = new float[0];
    private float[] screenR = new float[0];
    private float[] screenDepth = new float[0];
    private int projectedCount = 0;

    private int hoverIndex = -1;
    private int selectedIndex = -1;
    private float hoverProgress = 0f;
    private float hoverTarget = 0f;
    private int mouseX = -1;
    private int mouseY = -1;
    private boolean dragging = false;
    private boolean panning = false;
    private int lastMouseX;
    private int lastMouseY;
    private boolean renderPending = false;
    private long lastRenderMillis = 0L;

    private final Timer timer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener dataListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            requestRender();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            requestRender();
        }
    };

    // ============================================================== Konstruktion

    /** JavaBean-Konstruktor: liefert sofort ein sinnvolles Beispiel-Diagramm. */
    public FPhongScatter3D() {
        setOpaque(true);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        zAxis.setLabel("Z");
        model.addPropertyChangeListener(dataListener);
        xAxis.addPropertyChangeListener(dataListener);
        yAxis.addPropertyChangeListener(dataListener);
        zAxis.addPropertyChangeListener(dataListener);
        sizeAxis.addPropertyChangeListener(dataListener);
        colorAxis.addPropertyChangeListener(dataListener);

        timer = new Timer(TIMER_INTERVAL_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                panning = SwingUtilities.isRightMouseButton(e) || e.isShiftDown();
                dragging = true;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                boolean wasDragging = dragging;
                dragging = false;
                panning = false;
                if (wasDragging && interactiveQualityFallback) {
                    requestRender();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                int hit = pickAt(e.getX(), e.getY());
                setSelectedIndex(hit);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                mouseX = e.getX();
                mouseY = e.getY();
                if (panning) {
                    focusHeight = clamp(focusHeight - dy * 0.012f, -PLOT_HEIGHT, PLOT_HEIGHT * 2f);
                } else {
                    yaw += dx * 0.0085f;
                    pitch = clamp(pitch + dy * 0.0075f, -1.35f, 1.45f);
                }
                setHover(-1);
                requestRender();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                setHover(pickAt(e.getX(), e.getY()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseX = -1;
                mouseY = -1;
                setHover(-1);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.09f), 3.5f, 48f);
                requestRender();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                requestRender();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        ensureTimerRunning();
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
        return new Dimension(520, 400);
    }

    // ============================================================== Animation

    private void ensureTimerRunning() {
        if (!timer.isRunning() && (autoRotate || Math.abs(hoverTarget - hoverProgress) > 0.004f)) {
            timer.start();
        }
    }

    private void tick() {
        boolean busy = false;

        if (autoRotate && !dragging) {
            yaw += autoRotateSpeed;
            requestRender();
            busy = true;
        }

        float delta = hoverTarget - hoverProgress;
        if (Math.abs(delta) > 0.004f) {
            hoverProgress += delta * 0.28f;
            repaint();
            busy = true;
        } else if (hoverProgress != hoverTarget) {
            hoverProgress = hoverTarget;
            repaint();
        }

        if (!busy) {
            timer.stop();
        }
    }

    private void setHover(int index) {
        if (index == hoverIndex) {
            if (index >= 0) {
                repaint();
            }
            return;
        }
        hoverIndex = index;
        hoverTarget = index >= 0 ? 1f : 0f;
        ensureTimerRunning();
        repaint();
        fireHovered(index);
    }

    // ============================================================== Render-Steuerung

    /**
     * Fordert einen Renderdurchlauf an. Mehrere Anforderungen innerhalb eines EDT-Zyklus werden
     * zu einem einzigen Frame zusammengefasst.
     */
    public void requestRender() {
        if (renderPending) {
            return;
        }
        renderPending = true;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                renderPending = false;
                renderNow();
            }
        });
    }

    /** Erzwingt einen sofortigen, synchronen Renderdurchlauf (auch headless nutzbar). */
    public void renderNow() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 1 || h <= 1) {
            Dimension d = getPreferredSize();
            w = d.width;
            h = d.height;
        }
        long t0 = System.currentTimeMillis();

        FScatterQuality effective = quality;
        if (interactiveQualityFallback && (dragging || autoRotate)) {
            effective = quality.lower();
        }

        renderScene(w, h, effective);
        lastRenderMillis = System.currentTimeMillis() - t0;
        repaint();
    }

    private void renderScene(int w, int h, FScatterQuality q) {
        FTheme theme = FTheme.getInstance();
        Color bg = backgroundColor != null ? backgroundColor : theme.getBackground();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D bgG = image.createGraphics();
        bgG.setPaint(new GradientPaint(0, 0, FColors.lighten(bg, 0.06f), 0, h, FColors.darken(bg, 0.35f)));
        bgG.fillRect(0, 0, w, h);
        bgG.dispose();

        float[] zb = new float[w * h];
        Rasterizer.clearZBuffer(zb);

        // ---- Achsenbereiche aus den Daten ableiten ----
        int n = model == null ? 0 : model.getPointCount();
        autoScaleAxes(n);

        // ---- Kamera ----
        Vec3 target = new Vec3(0f, focusHeight, 0f);
        float cp = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                target.x + cp * (float) Math.sin(yaw) * distance,
                target.y + (float) Math.sin(pitch) * distance,
                target.z + cp * (float) Math.cos(yaw) * distance);
        Mat4 view = Mat4.lookAt(cameraPos, target, new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), (float) w / h, NEAR, FAR);

        // ---- Punkte in Weltkoordinaten ----
        float[] px = new float[n];
        float[] py = new float[n];
        float[] pz = new float[n];
        float[] pr = new float[n];
        int[] prgb = new int[n];
        for (int i = 0; i < n; i++) {
            FScatterPoint p = model.getPoint(i);
            float nx = xAxis.normalize(p.getX());
            float ny = yAxis.normalize(p.getY());
            float nz = zAxis.normalize(p.getZ());
            float ns = sizeAxis.normalize(p.getSize());
            float nc = colorAxis.normalize(p.getColorValue());

            pr[i] = minPointRadius + (maxPointRadius - minPointRadius) * ns;
            px[i] = (nx - 0.5f) * PLOT_SIZE;
            py[i] = pr[i] + nz * (PLOT_HEIGHT - pr[i]);   // Kugel sitzt nie im Boden
            pz[i] = (ny - 0.5f) * PLOT_SIZE;
            prgb[i] = colorScale.rgbAt(nc);
        }

        // ---- Kugel-Mesh (Einheitsradius, für alle Punkte geteilt) ----
        Mesh sphere = unitSphere(q);

        // ---- Licht + Shadow Map ----
        Vec3 lightPos = new Vec3(PLOT_SIZE * 1.05f, PLOT_HEIGHT * 2.5f, PLOT_SIZE * 0.95f);
        Vec3 sceneCenter = new Vec3(0f, PLOT_HEIGHT * 0.35f, 0f);
        // Intensität bewusst so gewählt, dass atten*intensity am Plot-Zentrum bei ~1.15 landet —
        // darüber brennt vor allem die helle Bodenebene aus (verifiziert per Referenz-Render).
        PointLight keyLight = new PointLight(lightPos, Color.WHITE, 2.0f, 1f, 0.02f, 0.004f);
        PointLight fillLight = new PointLight(
                new Vec3(-PLOT_SIZE, PLOT_HEIGHT * 1.1f, -PLOT_SIZE * 0.7f),
                theme.getPrimary(), 0.65f, 1f, 0.05f, 0.01f);

        List<PointLight> lights = new ArrayList<PointLight>(2);
        lights.add(keyLight);
        lights.add(fillLight);

        List<ShadowMap> shadowMaps = null;
        if (showShadows && n > 0) {
            List<SceneNode> casters = new ArrayList<SceneNode>(Math.min(n, maxShadowCasters));
            int step = n > maxShadowCasters ? (int) Math.ceil((double) n / maxShadowCasters) : 1;
            for (int i = 0; i < n; i += step) {
                casters.add(new SceneNode(sphere, pointModelMatrix(px[i], py[i], pz[i], pr[i])));
            }
            Mat4 lightView = Mat4.lookAt(lightPos, sceneCenter, new Vec3(0, 1, 0));
            Mat4 lightProjection = Mat4.perspective((float) Math.toRadians(60), 1f, 1.0f, 40f);
            int sms = q.getShadowMapSize();
            ShadowMap sm = ShadowMap.render(casters, lightView, lightProjection, sms, sms);
            shadowMaps = Arrays.asList(sm, (ShadowMap) null);
        }

        Color ambient = FColors.blend(theme.getSurface(), Color.WHITE, 0.12f);

        // ---- Boden ----
        if (showGround) {
            Mesh ground = MeshFactory.plane(PLOT_SIZE * 1.34f, PLOT_SIZE * 1.34f);
            PhongMaterial groundMat = new PhongMaterial(
                    FColors.lighten(theme.getSurface(), 0.18f), Color.WHITE, 0.5f, 0.62f, 0.06f, 6f);
            PhongShader groundShader = new PhongShader(groundMat, cameraPos, lights, shadowMaps,
                    ambient, ambientIntensity);
            Rasterizer.render(ground, Mat4.identity(), view, projection, image, zb, groundShader);
        }

        // ---- Punkte ----
        for (int i = 0; i < n; i++) {
            PhongMaterial mat = new PhongMaterial(new Color(prgb[i]), Color.WHITE,
                    0.14f, 0.72f, pointSpecular, pointShininess);
            PhongShader shader = new PhongShader(mat, cameraPos, lights, shadowMaps,
                    ambient, ambientIntensity);
            Rasterizer.render(sphere, pointModelMatrix(px[i], py[i], pz[i], pr[i]),
                    view, projection, image, zb, shader);
        }

        // ---- Bildschirmprojektion der Punkte merken (Hover-Picking & Overlay) ----
        ensureProjectionArrays(n);
        Vec3 camRight = new Vec3(
                (float) Math.cos(yaw), 0f, (float) -Math.sin(yaw)).normalize();
        projectedCount = n;
        for (int i = 0; i < n; i++) {
            Vec3 center = new Vec3(px[i], py[i], pz[i]);
            float[] s = project(center, view, projection, w, h);
            if (s == null) {
                screenX[i] = Float.NaN;
                screenY[i] = Float.NaN;
                screenR[i] = 0f;
                screenDepth[i] = Float.POSITIVE_INFINITY;
                continue;
            }
            float[] edge = project(center.add(camRight.scale(pr[i])), view, projection, w, h);
            screenX[i] = s[0];
            screenY[i] = s[1];
            screenDepth[i] = s[2];
            screenR[i] = edge == null ? 3f : Math.max(2.5f, Math.abs(edge[0] - s[0]));
        }

        // ---- Gitter, Achsen, Ticks (mit Tiefentest gegen den Z-Buffer) ----
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (showDropLines) {
            paintDropLines(g2, px, py, pz, prgb, n, view, projection, zb, w, h);
        }
        if (showGrid) {
            paintGrid(g2, view, projection, zb, w, h);
        }
        if (showAxes) {
            paintAxes(g2, view, projection, zb, w, h, cameraPos);
        }
        g2.dispose();

        this.frame = image;
        this.zBuffer = zb;
        this.renderWidth = w;
        this.renderHeight = h;
    }

    private Mat4 pointModelMatrix(float x, float y, float z, float r) {
        return Mat4.translation(x, y, z).multiply(Mat4.scale(r, r, r));
    }

    private Mesh unitSphere(FScatterQuality q) {
        if (sphereMesh == null || sphereMeshStacks != q.getStacks() || sphereMeshSlices != q.getSlices()) {
            sphereMesh = MeshFactory.sphere(1f, q.getStacks(), q.getSlices());
            sphereMeshStacks = q.getStacks();
            sphereMeshSlices = q.getSlices();
        }
        return sphereMesh;
    }

    private void ensureProjectionArrays(int n) {
        if (screenX.length < n) {
            screenX = new float[n];
            screenY = new float[n];
            screenR = new float[n];
            screenDepth = new float[n];
        }
    }

    private void autoScaleAxes(int n) {
        if (n <= 0) {
            return;
        }
        double xMin = Double.MAX_VALUE, xMax = -Double.MAX_VALUE;
        double yMin = Double.MAX_VALUE, yMax = -Double.MAX_VALUE;
        double zMin = Double.MAX_VALUE, zMax = -Double.MAX_VALUE;
        double sMin = Double.MAX_VALUE, sMax = -Double.MAX_VALUE;
        double cMin = Double.MAX_VALUE, cMax = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            FScatterPoint p = model.getPoint(i);
            xMin = Math.min(xMin, p.getX());
            xMax = Math.max(xMax, p.getX());
            yMin = Math.min(yMin, p.getY());
            yMax = Math.max(yMax, p.getY());
            zMin = Math.min(zMin, p.getZ());
            zMax = Math.max(zMax, p.getZ());
            sMin = Math.min(sMin, p.getSize());
            sMax = Math.max(sMax, p.getSize());
            cMin = Math.min(cMin, p.getColorValue());
            cMax = Math.max(cMax, p.getColorValue());
        }
        xAxis.applyAutoRange(xMin, xMax);
        yAxis.applyAutoRange(yMin, yMax);
        zAxis.applyAutoRange(zMin, zMax);
        sizeAxis.applyAutoRange(sMin, sMax);
        colorAxis.applyAutoRange(cMin, cMax);
    }

    // ============================================================== Projektion & Tiefentest

    /** @return {@code {screenX, screenY, ndcZ}} oder {@code null}, wenn hinter der Kamera. */
    private static float[] project(Vec3 world, Mat4 view, Mat4 projection, int w, int h) {
        Vec3 viewPos = view.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 1e-5f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        return new float[]{
                (ndc.x * 0.5f + 0.5f) * w,
                (1f - (ndc.y * 0.5f + 0.5f)) * h,
                ndc.z
        };
    }

    /**
     * Zeichnet eine Weltraum-Linie und respektiert dabei den Z-Buffer der 3D-Szene: Abschnitte,
     * die hinter einer Kugel liegen, werden weggelassen. Dadurch wirkt das Gitter Teil der Szene
     * statt wie ein aufgeklebtes 2D-Overlay.
     */
    private static void drawDepthTestedLine(Graphics2D g2, Vec3 a, Vec3 b,
                                            Mat4 view, Mat4 projection, float[] zb, int w, int h) {
        float[] pa = project(a, view, projection, w, h);
        float[] pb = project(b, view, projection, w, h);
        if (pa == null || pb == null) {
            return;
        }
        float dist = (float) Math.hypot(pb[0] - pa[0], pb[1] - pa[1]);
        int steps = Math.max(2, Math.min(600, Math.round(dist / 3f)));

        float runStartX = Float.NaN;
        float runStartY = 0f;
        float prevX = 0f;
        float prevY = 0f;
        boolean prevVisible = false;

        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            Vec3 p = Vec3.lerp(a, b, t);
            float[] s = project(p, view, projection, w, h);
            boolean visible = false;
            if (s != null) {
                int sx = (int) s[0];
                int sy = (int) s[1];
                if (sx >= 0 && sy >= 0 && sx < w && sy < h) {
                    visible = s[2] <= zb[sy * w + sx];
                }
            }
            if (visible && !prevVisible) {
                runStartX = s[0];
                runStartY = s[1];
            } else if (!visible && prevVisible && !Float.isNaN(runStartX)) {
                g2.drawLine(Math.round(runStartX), Math.round(runStartY),
                        Math.round(prevX), Math.round(prevY));
                runStartX = Float.NaN;
            }
            if (s != null) {
                prevX = s[0];
                prevY = s[1];
            }
            prevVisible = visible;
        }
        if (prevVisible && !Float.isNaN(runStartX)) {
            g2.drawLine(Math.round(runStartX), Math.round(runStartY),
                    Math.round(prevX), Math.round(prevY));
        }
    }

    // ============================================================== Szenen-Overlay (ins Bild)

    private Color effectiveGridColor() {
        if (gridColor != null) {
            return gridColor;
        }
        return FColors.withAlpha(FColors.blend(FTheme.getInstance().getTextMuted(),
                FTheme.getInstance().getPrimary(), 0.35f), 110);
    }

    private Color effectiveTextColor() {
        return textColor != null ? textColor : FTheme.getInstance().getText();
    }

    private void paintGrid(Graphics2D g2, Mat4 view, Mat4 projection, float[] zb, int w, int h) {
        float half = PLOT_SIZE / 2f;
        Color base = effectiveGridColor();
        g2.setStroke(new BasicStroke(1f));

        int div = Math.max(1, gridDivisions);
        for (int i = 0; i <= div; i++) {
            float t = (float) i / div;
            float c = -half + PLOT_SIZE * t;
            boolean edge = (i == 0 || i == div);
            g2.setColor(edge ? FColors.scaleAlpha(base, 1.6f) : base);
            drawDepthTestedLine(g2, new Vec3(c, GRID_LIFT, -half), new Vec3(c, GRID_LIFT, half),
                    view, projection, zb, w, h);
            drawDepthTestedLine(g2, new Vec3(-half, GRID_LIFT, c), new Vec3(half, GRID_LIFT, c),
                    view, projection, zb, w, h);
        }
    }

    private void paintDropLines(Graphics2D g2, float[] px, float[] py, float[] pz, int[] rgb, int n,
                                Mat4 view, Mat4 projection, float[] zb, int w, int h) {
        g2.setStroke(new BasicStroke(1f));
        for (int i = 0; i < n; i++) {
            g2.setColor(FColors.withAlpha(new Color(rgb[i]), 120));
            drawDepthTestedLine(g2, new Vec3(px[i], GRID_LIFT, pz[i]), new Vec3(px[i], py[i], pz[i]),
                    view, projection, zb, w, h);
        }
    }

    private void paintAxes(Graphics2D g2, Mat4 view, Mat4 projection, float[] zb, int w, int h,
                           Vec3 cameraPos) {
        float half = PLOT_SIZE / 2f;
        float nearZ = cameraPos.z >= 0 ? half : -half;   // vordere Kante für die X-Achse
        float nearX = cameraPos.x >= 0 ? half : -half;   // vordere Kante für die Y-Achse
        float farZ = -nearZ;
        float farX = -nearX;

        Color axisCol = FColors.withAlpha(effectiveTextColor(), 200);
        Color tickCol = FColors.withAlpha(effectiveTextColor(), 150);
        g2.setStroke(new BasicStroke(1.6f));

        // X-Achse entlang der vorderen Kante
        if (xAxis.isVisible()) {
            g2.setColor(axisCol);
            drawDepthTestedLine(g2, new Vec3(-half, GRID_LIFT, nearZ), new Vec3(half, GRID_LIFT, nearZ),
                    view, projection, zb, w, h);
        }
        // Y-Achse entlang der seitlichen Kante
        if (yAxis.isVisible()) {
            g2.setColor(axisCol);
            drawDepthTestedLine(g2, new Vec3(nearX, GRID_LIFT, -half), new Vec3(nearX, GRID_LIFT, half),
                    view, projection, zb, w, h);
        }
        // Z-Achse (Höhe) an der hinteren Ecke
        if (zAxis.isVisible()) {
            g2.setColor(axisCol);
            drawDepthTestedLine(g2, new Vec3(farX, GRID_LIFT, farZ), new Vec3(farX, PLOT_HEIGHT, farZ),
                    view, projection, zb, w, h);
        }

        if (!showTickLabels) {
            return;
        }

        Font font = FTheme.getInstance().getFont(FFontRole.CAPTION);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();

        // Ticks X
        if (xAxis.isVisible()) {
            int tc = xAxis.getTickCount();
            for (int i = 0; i < tc; i++) {
                float t = (float) i / (tc - 1);
                Vec3 at = new Vec3(-half + PLOT_SIZE * t, GRID_LIFT, nearZ);
                Vec3 out = new Vec3(-half + PLOT_SIZE * t, GRID_LIFT, nearZ + Math.signum(nearZ) * 0.28f);
                drawTick(g2, fm, at, out, xAxis.formatTick(xAxis.denormalize(t)), tickCol,
                        view, projection, w, h);
            }
            drawAxisTitle(g2, fm, new Vec3(0, GRID_LIFT, nearZ + Math.signum(nearZ) * 0.95f),
                    xAxis.getLabel(), view, projection, w, h);
        }
        // Ticks Y
        if (yAxis.isVisible()) {
            int tc = yAxis.getTickCount();
            for (int i = 0; i < tc; i++) {
                float t = (float) i / (tc - 1);
                Vec3 at = new Vec3(nearX, GRID_LIFT, -half + PLOT_SIZE * t);
                Vec3 out = new Vec3(nearX + Math.signum(nearX) * 0.28f, GRID_LIFT, -half + PLOT_SIZE * t);
                drawTick(g2, fm, at, out, yAxis.formatTick(yAxis.denormalize(t)), tickCol,
                        view, projection, w, h);
            }
            drawAxisTitle(g2, fm, new Vec3(nearX + Math.signum(nearX) * 0.95f, GRID_LIFT, 0),
                    yAxis.getLabel(), view, projection, w, h);
        }
        // Ticks Z (Höhe)
        if (zAxis.isVisible()) {
            int tc = zAxis.getTickCount();
            for (int i = 0; i < tc; i++) {
                float t = (float) i / (tc - 1);
                Vec3 at = new Vec3(farX, PLOT_HEIGHT * t, farZ);
                Vec3 out = new Vec3(farX + Math.signum(farX) * 0.3f, PLOT_HEIGHT * t,
                        farZ + Math.signum(farZ) * 0.3f);
                drawTick(g2, fm, at, out, zAxis.formatTick(zAxis.denormalize(t)), tickCol,
                        view, projection, w, h);
            }
            drawAxisTitle(g2, fm, new Vec3(farX * 1.28f, PLOT_HEIGHT * 1.20f, farZ * 1.28f),
                    zAxis.getLabel(), view, projection, w, h);
        }
    }

    private void drawTick(Graphics2D g2, FontMetrics fm, Vec3 at, Vec3 out, String text, Color col,
                          Mat4 view, Mat4 projection, int w, int h) {
        float[] pa = project(at, view, projection, w, h);
        float[] pb = project(out, view, projection, w, h);
        if (pa == null || pb == null) {
            return;
        }
        g2.setColor(col);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(Math.round(pa[0]), Math.round(pa[1]), Math.round(pb[0]), Math.round(pb[1]));

        int tw = fm.stringWidth(text);
        float dx = pb[0] - pa[0];
        float dy = pb[1] - pa[1];
        float len = Math.max(1e-3f, (float) Math.hypot(dx, dy));
        float lx = pb[0] + dx / len * (tw * 0.55f + 4f);
        float ly = pb[1] + dy / len * (fm.getAscent() * 0.6f + 3f);
        drawPlatedString(g2, fm, text, lx - tw / 2f, ly + fm.getAscent() * 0.35f, col);
    }

    /**
     * Zeichnet Text mit einer dezenten, abgerundeten Unterlegung. Ohne die Platte gehen
     * Tick-Werte je nach Kamerawinkel mal in der hellen Bodenebene, mal in den Kugeln unter —
     * die Beschriftung wird sonst genau dann unlesbar, wenn man sie braucht.
     */
    private void drawPlatedString(Graphics2D g2, FontMetrics fm, String text,
                                  float x, float baseline, Color fg) {
        int tw = fm.stringWidth(text);
        float py = baseline - fm.getAscent();
        Color plate = backgroundColor != null ? backgroundColor : FTheme.getInstance().getBackground();
        g2.setColor(FColors.withAlpha(plate, 155));
        g2.fill(new RoundRectangle2D.Float(x - 3f, py - 1f, tw + 6f, fm.getAscent() + fm.getDescent() + 2f,
                5f, 5f));
        g2.setColor(fg);
        g2.drawString(text, Math.round(x), Math.round(baseline));
    }

    private void drawAxisTitle(Graphics2D g2, FontMetrics fm, Vec3 at, String text,
                               Mat4 view, Mat4 projection, int w, int h) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float[] p = project(at, view, projection, w, h);
        if (p == null) {
            return;
        }
        Font old = g2.getFont();
        g2.setFont(FTheme.getInstance().getFont(FFontRole.LABEL));
        FontMetrics f2 = g2.getFontMetrics();
        int tw = f2.stringWidth(text);
        drawPlatedString(g2, f2, text, p[0] - tw / 2f, p[1] + f2.getAscent() * 0.35f,
                FColors.withAlpha(FTheme.getInstance().getPrimary(), 240));
        g2.setFont(old);
    }

    // ============================================================== Swing-Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (frame != null) {
            g2.drawImage(frame, 0, 0, getWidth(), getHeight(), null);
        } else {
            g2.setColor(backgroundColor != null ? backgroundColor : FTheme.getInstance().getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        paintSelectionRings(g2);
        if (showLegend) {
            paintLegend(g2);
        }
        if (showTooltip && hoverIndex >= 0 && hoverProgress > 0.02f) {
            paintTooltip(g2);
        }
        g2.dispose();
    }

    private void paintSelectionRings(Graphics2D g2) {
        if (selectedIndex >= 0 && selectedIndex < projectedCount) {
            paintRing(g2, selectedIndex, FTheme.getInstance().getAccent(), 1f, 2.4f);
        }
        if (hoverIndex >= 0 && hoverIndex < projectedCount && hoverIndex != selectedIndex) {
            paintRing(g2, hoverIndex, FTheme.getInstance().getPrimary(), hoverProgress, 1.8f);
        }
    }

    private void paintRing(Graphics2D g2, int index, Color color, float alpha, float stroke) {
        float sx = screenX[index];
        float sy = screenY[index];
        if (Float.isNaN(sx)) {
            return;
        }
        float r = screenR[index] + 5f + 3f * alpha;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(alpha, 0f, 1f)));
        g2.setColor(FColors.withAlpha(color, 60));
        g2.setStroke(new BasicStroke(stroke + 4f));
        g2.drawOval(Math.round(sx - r), Math.round(sy - r), Math.round(r * 2), Math.round(r * 2));
        g2.setColor(color);
        g2.setStroke(new BasicStroke(stroke));
        g2.drawOval(Math.round(sx - r), Math.round(sy - r), Math.round(r * 2), Math.round(r * 2));
        g2.setComposite(AlphaComposite.SrcOver);
    }

    private void paintLegend(Graphics2D g2) {
        int barW = 14;
        int barH = Math.min(170, Math.max(70, getHeight() / 3));
        int x = getWidth() - barW - 58;
        int y = 22;
        if (x < 10) {
            return;
        }

        Font font = FTheme.getInstance().getFont(FFontRole.CAPTION);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();

        // Farbverlauf in Streifen (Enum liefert Stützfarben, kein AWT-Paint)
        for (int i = 0; i < barH; i++) {
            float t = 1f - (float) i / (barH - 1);
            g2.setColor(colorScale.colorAt(t));
            g2.fillRect(x, y + i, barW, 1);
        }
        g2.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 190));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(x, y, barW, barH);

        g2.setColor(FColors.withAlpha(effectiveTextColor(), 210));
        String top = colorAxis.formatTick(colorAxis.getMax());
        String bot = colorAxis.formatTick(colorAxis.getMin());
        g2.drawString(top, x + barW + 5, y + fm.getAscent() - 1);
        g2.drawString(bot, x + barW + 5, y + barH);

        String title = colorAxis.getLabel();
        if (title != null && !title.isEmpty()) {
            g2.setColor(FColors.withAlpha(FTheme.getInstance().getPrimary(), 235));
            g2.drawString(title, x - Math.max(0, fm.stringWidth(title) - barW) - 2, y - 5);
        }
    }

    private void paintTooltip(Graphics2D g2) {
        FScatterPoint p = model.getPoint(hoverIndex);
        List<String> lines = new ArrayList<String>(5);
        if (p.getLabel() != null && !p.getLabel().isEmpty()) {
            lines.add(p.getLabel());
        }
        lines.add(axisLine(xAxis, p.getX()));
        lines.add(axisLine(yAxis, p.getY()));
        lines.add(axisLine(zAxis, p.getZ()));
        lines.add(axisLine(sizeAxis, p.getSize()));
        lines.add(axisLine(colorAxis, p.getColorValue()));

        Font titleFont = FTheme.getInstance().getFont(FFontRole.LABEL);
        Font bodyFont = FTheme.getInstance().getFont(FFontRole.CAPTION);
        boolean hasTitle = p.getLabel() != null && !p.getLabel().isEmpty();

        FontMetrics tfm = g2.getFontMetrics(titleFont);
        FontMetrics bfm = g2.getFontMetrics(bodyFont);
        int padX = 11;
        int padY = 9;
        int lineH = bfm.getHeight();
        int wMax = 0;
        for (int i = 0; i < lines.size(); i++) {
            FontMetrics fm = (i == 0 && hasTitle) ? tfm : bfm;
            wMax = Math.max(wMax, fm.stringWidth(lines.get(i)));
        }
        int boxW = wMax + padX * 2;
        int boxH = padY * 2 + (hasTitle ? tfm.getHeight() : 0) + lineH * (lines.size() - (hasTitle ? 1 : 0));

        int bx = mouseX + 16;
        int by = mouseY + 14;
        if (bx + boxW > getWidth() - 4) {
            bx = mouseX - boxW - 16;
        }
        if (by + boxH > getHeight() - 4) {
            by = getHeight() - boxH - 4;
        }
        if (bx < 4) {
            bx = 4;
        }
        if (by < 4) {
            by = 4;
        }

        float a = clamp(hoverProgress, 0f, 1f);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));

        FTheme theme = FTheme.getInstance();
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(bx, by, boxW, boxH, 12f, 12f);

        // Schatten
        g2.setColor(FColors.withAlpha(theme.getShadow(), 110));
        g2.fill(new RoundRectangle2D.Float(bx + 2, by + 3, boxW, boxH, 12f, 12f));
        // Glaskörper
        g2.setPaint(new GradientPaint(bx, by, FColors.withAlpha(FColors.lighten(theme.getSurface(), 0.12f), 246),
                bx, by + boxH, FColors.withAlpha(FColors.darken(theme.getSurface(), 0.25f), 246)));
        g2.fill(shape);
        // Rim
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), 200));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(shape);
        // Shine
        g2.setColor(FColors.withAlpha(theme.getGlassHighlight(), 60));
        g2.fill(new RoundRectangle2D.Float(bx + 1.5f, by + 1.5f, boxW - 3f, boxH * 0.38f, 10f, 10f));
        // Akzentstreifen in der Punktfarbe
        g2.setColor(colorScale.colorAt(colorAxis.normalize(p.getColorValue())));
        g2.fillRect(bx + 1, by + boxH - 4, boxW - 2, 3);

        int ty = by + padY;
        for (int i = 0; i < lines.size(); i++) {
            boolean isTitle = (i == 0 && hasTitle);
            g2.setFont(isTitle ? titleFont : bodyFont);
            FontMetrics fm = isTitle ? tfm : bfm;
            g2.setColor(isTitle ? theme.getText() : FColors.withAlpha(theme.getTextMuted(), 235));
            ty += fm.getAscent();
            g2.drawString(lines.get(i), bx + padX, ty);
            ty += fm.getDescent() + (isTitle ? 2 : 0);
        }

        g2.setComposite(AlphaComposite.SrcOver);
    }

    private static String axisLine(FScatterAxis axis, double value) {
        String label = axis.getLabel();
        return (label == null || label.isEmpty() ? "" : label + ": ") + axis.formatTick(value);
    }

    // ============================================================== Picking

    /**
     * Ermittelt den Punkt unter der Bildschirmposition — bei Überlappung gewinnt der vorderste.
     *
     * @return Index im Model oder {@code -1}
     */
    public int pickAt(int x, int y) {
        int best = -1;
        float bestDepth = Float.POSITIVE_INFINITY;
        for (int i = 0; i < projectedCount; i++) {
            float sx = screenX[i];
            if (Float.isNaN(sx)) {
                continue;
            }
            float dx = x - sx;
            float dy = y - screenY[i];
            float r = screenR[i] + 2f;
            if (dx * dx + dy * dy <= r * r && screenDepth[i] < bestDepth) {
                bestDepth = screenDepth[i];
                best = i;
            }
        }
        return best;
    }

    // ============================================================== Kamera-API

    /** Setzt die Kamera auf die Standard-Schrägansicht zurück. */
    public void resetView() {
        yaw = 0.72f;
        pitch = 0.42f;
        distance = 9.6f;
        focusHeight = PLOT_HEIGHT * 0.42f;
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
        this.pitch = clamp(pitch, -1.35f, 1.45f);
        requestRender();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 3.5f, 48f);
        requestRender();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        if (autoRotate) {
            ensureTimerRunning();
        } else {
            requestRender();
        }
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    /** Dauer des letzten Renderdurchlaufs in Millisekunden — nützlich für Statuszeilen. */
    public long getLastRenderMillis() {
        return lastRenderMillis;
    }

    // ============================================================== Model & Achsen

    public FScatterDataModel getModel() {
        return model;
    }

    public void setModel(FScatterDataModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(dataListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(dataListener);
        }
        hoverIndex = -1;
        selectedIndex = -1;
        projectedCount = 0;
        requestRender();
    }

    public FScatterAxis getXAxis() {
        return xAxis;
    }

    public FScatterAxis getYAxis() {
        return yAxis;
    }

    /** Höhenachse — die Dimension, die der Bodenschatten sichtbar macht. */
    public FScatterAxis getZAxis() {
        return zAxis;
    }

    /** Achse für die Abbildung {@link FScatterPoint#getSize()} &rarr; Kugelradius. */
    public FScatterAxis getSizeAxis() {
        return sizeAxis;
    }

    /** Achse für die Abbildung {@link FScatterPoint#getColorValue()} &rarr; {@link FColorScale}. */
    public FScatterAxis getColorAxis() {
        return colorAxis;
    }

    /** Bequemlichkeit: setzt die drei Achsenbeschriftungen in einem Aufruf. */
    public void setAxisLabels(String x, String y, String z) {
        xAxis.setLabel(x);
        yAxis.setLabel(y);
        zAxis.setLabel(z);
    }

    // ============================================================== Aussehen (Bean-Properties)

    public FColorScale getColorScale() {
        return colorScale;
    }

    public void setColorScale(FColorScale colorScale) {
        this.colorScale = colorScale == null ? FColorScale.WINE_TEAL : colorScale;
        requestRender();
    }

    public FScatterQuality getQuality() {
        return quality;
    }

    public void setQuality(FScatterQuality quality) {
        this.quality = quality == null ? FScatterQuality.MEDIUM : quality;
        requestRender();
    }

    /** Ob während Maus-Orbit automatisch eine Qualitätsstufe tiefer gerendert wird. */
    public boolean isInteractiveQualityFallback() {
        return interactiveQualityFallback;
    }

    public void setInteractiveQualityFallback(boolean interactiveQualityFallback) {
        this.interactiveQualityFallback = interactiveQualityFallback;
    }

    public float getMinPointRadius() {
        return minPointRadius;
    }

    public void setMinPointRadius(float minPointRadius) {
        this.minPointRadius = Math.max(0.005f, minPointRadius);
        requestRender();
    }

    public float getMaxPointRadius() {
        return maxPointRadius;
    }

    public void setMaxPointRadius(float maxPointRadius) {
        this.maxPointRadius = Math.max(0.01f, maxPointRadius);
        requestRender();
    }

    public float getPointShininess() {
        return pointShininess;
    }

    public void setPointShininess(float pointShininess) {
        this.pointShininess = Math.max(1f, pointShininess);
        requestRender();
    }

    public float getPointSpecular() {
        return pointSpecular;
    }

    public void setPointSpecular(float pointSpecular) {
        this.pointSpecular = clamp(pointSpecular, 0f, 2f);
        requestRender();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = clamp(ambientIntensity, 0f, 1.5f);
        requestRender();
    }

    public boolean isShowGround() {
        return showGround;
    }

    public void setShowGround(boolean showGround) {
        this.showGround = showGround;
        requestRender();
    }

    public boolean isShowShadows() {
        return showShadows;
    }

    public void setShowShadows(boolean showShadows) {
        this.showShadows = showShadows;
        requestRender();
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        requestRender();
    }

    public boolean isShowAxes() {
        return showAxes;
    }

    public void setShowAxes(boolean showAxes) {
        this.showAxes = showAxes;
        requestRender();
    }

    public boolean isShowTickLabels() {
        return showTickLabels;
    }

    public void setShowTickLabels(boolean showTickLabels) {
        this.showTickLabels = showTickLabels;
        requestRender();
    }

    /** Senkrechte Hilfslinie von jedem Punkt zur Bodenebene. */
    public boolean isShowDropLines() {
        return showDropLines;
    }

    public void setShowDropLines(boolean showDropLines) {
        this.showDropLines = showDropLines;
        requestRender();
    }

    public boolean isShowLegend() {
        return showLegend;
    }

    public void setShowLegend(boolean showLegend) {
        this.showLegend = showLegend;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
        repaint();
    }

    public int getGridDivisions() {
        return gridDivisions;
    }

    public void setGridDivisions(int gridDivisions) {
        this.gridDivisions = Math.max(1, Math.min(24, gridDivisions));
        requestRender();
    }

    /** Obergrenze für Schattenwerfer; darüber wird die Punktmenge für den Schatten-Pass gesampelt. */
    public int getMaxShadowCasters() {
        return maxShadowCasters;
    }

    public void setMaxShadowCasters(int maxShadowCasters) {
        this.maxShadowCasters = Math.max(1, maxShadowCasters);
        requestRender();
    }

    /** {@code null} = Hintergrund aus {@link FTheme}. */
    public Color getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(Color backgroundColor) {
        this.backgroundColor = backgroundColor;
        requestRender();
    }

    /** {@code null} = Gitterfarbe aus {@link FTheme} ableiten. */
    public Color getGridColor() {
        return gridColor;
    }

    public void setGridColor(Color gridColor) {
        this.gridColor = gridColor;
        requestRender();
    }

    /** {@code null} = Textfarbe aus {@link FTheme}. */
    public Color getTextColor() {
        return textColor;
    }

    public void setTextColor(Color textColor) {
        this.textColor = textColor;
        requestRender();
    }

    // ============================================================== Auswahl & Listener

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        if (index == selectedIndex) {
            return;
        }
        selectedIndex = (index >= 0 && model != null && index < model.getPointCount()) ? index : -1;
        repaint();
        fireSelected(selectedIndex);
    }

    /** Test-Hook: derselbe Weg wie ein Klick mit der linken Maustaste. */
    public void simulateClickForTest(int x, int y) {
        setSelectedIndex(pickAt(x, y));
    }

    /**
     * Wo ein Punkt in der letzten Zeichnung liegt, oder {@code null}, wenn er
     * nicht im Bild ist oder noch nichts gezeichnet wurde.
     */
    public java.awt.geom.Point2D.Float getPointLocation(int index) {
        if (index < 0 || index >= projectedCount || Float.isNaN(screenX[index])) {
            return null;
        }
        return new java.awt.geom.Point2D.Float(screenX[index], screenY[index]);
    }

    /** Der aktuell ausgewählte Punkt, oder {@code null}. */
    public FScatterPoint getSelectedPoint() {
        return selectedIndex >= 0 ? model.getPoint(selectedIndex) : null;
    }

    public int getHoverIndex() {
        return hoverIndex;
    }

    public void addFScatterSelectionListener(FScatterSelectionListener l) {
        listenerList.add(FScatterSelectionListener.class, l);
    }

    public void removeFScatterSelectionListener(FScatterSelectionListener l) {
        listenerList.remove(FScatterSelectionListener.class, l);
    }

    private void fireHovered(int index) {
        FScatterPoint p = (index >= 0 && model != null && index < model.getPointCount())
                ? model.getPoint(index) : null;
        for (FScatterSelectionListener l : listenerList.getListeners(FScatterSelectionListener.class)) {
            l.pointHovered(index, p);
        }
    }

    private void fireSelected(int index) {
        FScatterPoint p = (index >= 0 && model != null && index < model.getPointCount())
                ? model.getPoint(index) : null;
        for (FScatterSelectionListener l : listenerList.getListeners(FScatterSelectionListener.class)) {
            l.pointSelected(index, p);
        }
    }

    // ============================================================== Export

    /**
     * Rendert das Diagramm in der angegebenen Größe und Qualität in ein Bild — unabhängig von der
     * Komponentengröße und ohne sichtbares Fenster. Nützlich für Reports und Screenshots.
     */
    public BufferedImage renderToImage(int width, int height, FScatterQuality exportQuality) {
        // Kompletten Renderzustand sichern — inklusive der Bildschirmprojektion, sonst zeigt das
        // Hover-Picking nach einem Export auf die Koordinaten der Exportauflösung.
        BufferedImage previous = frame;
        float[] previousZ = zBuffer;
        int pw = renderWidth;
        int ph = renderHeight;
        float[] sx = screenX;
        float[] sy = screenY;
        float[] sr = screenR;
        float[] sd = screenDepth;
        int pc = projectedCount;

        screenX = new float[0];
        screenY = new float[0];
        screenR = new float[0];
        screenDepth = new float[0];

        renderScene(Math.max(16, width), Math.max(16, height),
                exportQuality == null ? FScatterQuality.HIGH : exportQuality);
        BufferedImage result = frame;

        frame = previous;
        zBuffer = previousZ;
        renderWidth = pw;
        renderHeight = ph;
        screenX = sx;
        screenY = sy;
        screenR = sr;
        screenDepth = sd;
        projectedCount = pc;
        return result;
    }

    // ============================================================== Hilfsmittel

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
