package com.dan.faquarium;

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
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.AlphaComposite;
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
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <h2>FDataAquarium — Unterwasser-Datenbecken</h2>
 *
 * Ein Glaskasten mit Phong-Reflexion, in dem beleuchtete Koerper (Kugeln, Oktaeder,
 * Wuerfel, Ikosaeder) als Datenpunkte schweben. Licht faellt von oben ein und wirft
 * Schatten auf den Sandboden, Blasen steigen auf, die Objekte driften mit
 * Stroemungsphysik. Hover bremst ein Objekt ab und blendet seine Details ein.
 *
 * <h3>Renderpipeline (Reihenfolge ist zwingend)</h3>
 * <ol>
 *   <li><b>Physik.</b> {@link FAquariumCurrent} und {@link FBubbleSystem} werden mit der
 *       tatsaechlich vergangenen Zeit fortgeschrieben, nicht mit einem festen dt — sonst
 *       laeuft die Simulation auf schnellen Rechnern schneller.</li>
 *   <li><b>Wasser-Hintergrund</b> als vertikaler Verlauf direkt ins Bild.</li>
 *   <li><b>Shadow-Map</b> aus Sicht des Deckenlichts ueber alle Datenpunkte.</li>
 *   <li><b>Opaker Pass:</b> Sandboden ({@link FSandShader}) und Datenpunkte
 *       ({@code PhongShader}) fuellen Farb- und Z-Buffer.</li>
 *   <li><b>Blasen</b> als projizierte Java2D-Kreise mit Tiefentest gegen den Z-Buffer —
 *       eine Blase hinter einer Kugel darf nicht davor erscheinen.</li>
 *   <li><b>Glas-Pass:</b> {@link FAlphaRasterizer} blendet die Waende back-to-front
 *       darueber, ohne den Z-Buffer zu beschreiben.</li>
 *   <li><b>Overlay</b> in {@code paintComponent}: Vignette und Hover-Popup.</li>
 * </ol>
 *
 * <p>Der gesamte 3D-Teil laeuft synchron auf dem EDT ueber den Software-Rasterizer aus
 * {@code com.dan.rayphong} — genau wie beim {@code FThreeDViewer}. Ein einziger
 * 16&nbsp;ms-Timer treibt Physik und Neuzeichnen; er stoppt, sobald die Komponente nicht
 * mehr angezeigt wird.</p>
 */
public class FDataAquarium extends JComponent {

    private static final float NEAR = 0.1f;
    private static final float FAR = 100f;
    private static final float FOV_Y_DEG = 46f;
    private static final int SHADOW_MAP_SIZE = 512;

    // ---- Daten & Simulation -------------------------------------------

    private FDataAquariumModel model = new DefaultFDataAquariumModel();
    private final FAquariumCurrent current = new FAquariumCurrent();
    private final FBubbleSystem bubbleSystem = new FBubbleSystem();

    // ---- Becken-Geometrie ---------------------------------------------

    private float tankWidth = 4.4f;
    private float tankHeight = 3.0f;
    private float tankDepth = 3.2f;

    // ---- Optik ---------------------------------------------------------

    private Color waterTopColor = new Color(0x0E2A33);
    private Color waterBottomColor = new Color(0x061218);
    private Color sandColor = new Color(0x9A8B6B);
    private Color glassTint = new Color(0x7FD9D4);
    private float glassOpacity = 0.62f;
    private float glassFresnelPower = 2.6f;
    private float ambientIntensity = 0.32f;
    private boolean showGlass = true;
    private boolean showSand = true;
    private boolean showShadows = true;
    private boolean showCaustics = true;
    private boolean showBubbles = true;
    private boolean showVignette = true;

    // ---- Kamera --------------------------------------------------------

    private float yaw = 0.42f;
    private float pitch = 0.22f;
    private float distance = 8.2f;
    private float minDistance = 4f;
    private float maxDistance = 20f;

    // ---- Laufzeit ------------------------------------------------------

    private final Timer timer;
    private boolean animated = true;
    private long lastTickNanos;

    private BufferedImage frame;
    private float[] zBuffer;
    private int bufferWidth = -1;
    private int bufferHeight = -1;

    /** Bildschirmprojektion je Datenpunkt aus dem letzten Frame — Basis fuer das Hover-Picking. */
    private float[] screenX = new float[0];
    private float[] screenY = new float[0];
    private float[] screenR = new float[0];
    private float[] screenDepth = new float[0];

    private int hoveredIndex = -1;
    private int mouseX = -1;
    private int mouseY = -1;

    private boolean dragging;
    private int lastMouseX;
    private int lastMouseY;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            reseed();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            repaint();
        }
    };

    public FDataAquarium() {
        setOpaque(true);
        setFocusable(true);

        applyTankBounds();
        model.addPropertyChangeListener(modelListener);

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
                lastMouseX = e.getX();
                lastMouseY = e.getY();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                yaw += dx * 0.008f;
                pitch = clamp(pitch + dy * 0.008f, -0.6f, 1.2f);
                mouseX = e.getX();
                mouseY = e.getY();
                renderNow();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                updateHover();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseX = -1;
                mouseY = -1;
                hoveredIndex = -1;
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.08f), minDistance, maxDistance);
                renderNow();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                renderNow();
            }
        });
    }

    // ---- Lebenszyklus --------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        reseed();
        lastTickNanos = System.nanoTime();
        if (animated) {
            timer.start();
        }
        renderNow();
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
        return new Dimension(560, 380);
    }

    // ---- Simulationsschritt --------------------------------------------

    private void tick() {
        long now = System.nanoTime();
        float dt = (now - lastTickNanos) / 1_000_000_000f;
        lastTickNanos = now;

        current.update(model.getPoints(), dt);
        bubbleSystem.update(current, dt);
        animateHoverStates(dt);
        renderNow();
    }

    /**
     * Faehrt Bremse und Hervorhebung des beruehrten Objekts weich hoch und die aller
     * anderen wieder herunter. Der harte Sprung auf 1/0 waere technisch einfacher, wuerde
     * aber ein sichtbares Ruckeln erzeugen, sobald der Mauszeiger die Kante streift.
     */
    private void animateHoverStates(float dt) {
        List<FAquariumPoint> points = model.getPoints();
        float rate = Math.min(1f, dt * 8f);
        for (int i = 0; i < points.size(); i++) {
            FAquariumPoint p = points.get(i);
            float target = (i == hoveredIndex) ? 1f : 0f;
            p.setBrake(p.getBrake() + (target - p.getBrake()) * rate);
            p.setHighlight(p.getHighlight() + (target - p.getHighlight()) * rate);
        }
    }

    /** Verteilt alle Punkte neu im Becken. Wird bei Modell- oder Groessenaenderung gerufen. */
    public void reseed() {
        applyTankBounds();
        current.seed(model.getPoints());
        int n = model.getPointCount();
        if (screenX.length != n) {
            screenX = new float[n];
            screenY = new float[n];
            screenR = new float[n];
            screenDepth = new float[n];
        }
        hoveredIndex = -1;
        renderNow();
    }

    private void applyTankBounds() {
        float hw = tankWidth / 2f;
        float hh = tankHeight / 2f;
        float hd = tankDepth / 2f;
        current.setBounds(hw, hh, hd);
        bubbleSystem.setBounds(hw, hh, hd);
    }

    // ---- Rendering -----------------------------------------------------

    /** Erzwingt einen sofortigen, synchronen Renderdurchlauf (auch headless nutzbar). */
    public void renderNow() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 1 || h <= 1) {
            w = getPreferredSize().width;
            h = getPreferredSize().height;
        }
        renderScene(w, h);
        repaint();
    }

    private void renderScene(int w, int h) {
        ensureBuffers(w, h);

        FTheme theme = FTheme.getInstance();
        BufferedImage image = frame;

        paintWaterBackground(image, w, h);
        Rasterizer.clearZBuffer(zBuffer);

        // --- Kamera ---
        float cy = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                cy * (float) Math.sin(yaw) * distance,
                (float) Math.sin(pitch) * distance,
                cy * (float) Math.cos(yaw) * distance);
        Vec3 up = new Vec3(0, 1, 0);
        Mat4 view = Mat4.lookAt(cameraPos, Vec3.ZERO, up);
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), (float) w / h, NEAR, FAR);
        Mat4 viewProj = projection.multiply(view);

        float hh = tankHeight / 2f;

        // --- Licht: Hauptlicht senkrecht von oben (wirft die Schatten), zwei Fuellichter ---
        List<PointLight> lights = new ArrayList<PointLight>(3);
        PointLight keyLight = new PointLight(new Vec3(0.6f, hh * 3.4f, 0.9f),
                FColors.blend(Color.WHITE, theme.getPrimary(), 0.25f), 1.55f, 1f, 0.02f, 0.006f);
        lights.add(keyLight);
        // Fuellichter bewusst WEIT ausserhalb und OBERHALB des Beckens: sitzt ein Punktlicht
        // nah am Sandboden, brennt seine Abschwaechungskeule dort ein weisses Loch. Grosser
        // Abstand plus kleine Intensitaet ergibt weiches Seitenlicht statt Hotspot.
        lights.add(new PointLight(new Vec3(-tankWidth * 1.6f, hh * 2.2f, tankDepth * 1.8f),
                theme.getAccent(), 0.65f, 1f, 0.05f, 0.010f));
        lights.add(new PointLight(new Vec3(tankWidth * 1.5f, hh * 1.8f, -tankDepth * 1.8f),
                theme.getPrimary(), 0.5f, 1f, 0.05f, 0.010f));

        // --- Shadow-Map aus Sicht des Deckenlichts ---
        List<ShadowSource> shadowSources = new ArrayList<ShadowSource>(3);
        shadowSources.add(showShadows ? buildShadowMap(keyLight) : null);
        shadowSources.add(null);
        shadowSources.add(null);

        // --- Sandboden ---
        if (showSand) {
            Mesh floor = MeshFactory.plane(tankWidth, tankDepth);
            PhongMaterial sandMat = new PhongMaterial(sandColor, new Color(0x5A6A70),
                    0.42f, 0.95f, 0.12f, 12f);
            PhongShader sandPhong = new PhongShader(sandMat, cameraPos, lights, shadowSources,
                    theme.getPrimary(), ambientIntensity);
            FSandShader sandShader = new FSandShader(sandPhong, 3.4f, 0.14f,
                    showCaustics ? 0.26f : 0f, current.getTime());
            Rasterizer.render(floor, Mat4.translation(0, -hh + 0.001f, 0), view, projection,
                    image, zBuffer, sandShader);
        }

        // --- Datenpunkte ---
        List<FAquariumPoint> points = model.getPoints();
        ensurePickArrays(points.size());
        for (int i = 0; i < points.size(); i++) {
            FAquariumPoint p = points.get(i);
            Mesh mesh = FAquariumMeshes.unitMesh(p.getShape());

            // Der Hover-Zustand vergroessert das Objekt minimal und macht es glaenzender —
            // subtil genug, um nicht zu springen, deutlich genug, um es zu finden.
            float scaleUp = 1f + p.getHighlight() * 0.12f;
            float r = p.getRadius() * scaleUp;

            Mat4 modelMat = Mat4.translation(p.getPosition().x, p.getPosition().y, p.getPosition().z)
                    .multiply(Mat4.rotationY(p.getSpinY()))
                    .multiply(Mat4.rotationX(p.getSpinX()))
                    .multiply(Mat4.rotationZ(p.getSpinZ()))
                    .multiply(Mat4.scale(r, r, r));

            Color base = p.getColor();
            if (p.getHighlight() > 0.01f) {
                base = FColors.lighten(base, p.getHighlight() * 0.28f);
            }
            PhongMaterial mat = new PhongMaterial(base, Color.WHITE,
                    0.30f, 0.85f, 0.75f + p.getHighlight() * 0.35f, 48f + p.getHighlight() * 40f);
            PhongShader shader = new PhongShader(mat, cameraPos, lights, shadowSources,
                    theme.getPrimary(), ambientIntensity);
            Rasterizer.render(mesh, modelMat, view, projection, image, zBuffer, shader);

            projectPoint(p.getPosition(), r, viewProj, cameraPos, up, w, h, i);
        }

        // --- Blasen (zwischen opakem Pass und Glas, mit Tiefentest) ---
        if (showBubbles && bubbleSystem.isEnabled()) {
            drawBubbles(image, viewProj, cameraPos, up, w, h);
        }

        // --- Glaswaende ---
        if (showGlass) {
            Mesh walls = FAquariumMeshes.tankWalls(tankWidth, tankHeight, tankDepth);
            FGlassShader glass = new FGlassShader(glassTint, Color.WHITE, cameraPos, lights,
                    46f, 0.16f, glassFresnelPower);
            glass.setEdge(0.03f, 0.95f);
            FAlphaRasterizer.render(walls, Mat4.identity(), view, projection,
                    image, zBuffer, glass, glassOpacity);
        }
    }

    private void ensureBuffers(int w, int h) {
        if (frame == null || bufferWidth != w || bufferHeight != h) {
            frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            zBuffer = new float[w * h];
            bufferWidth = w;
            bufferHeight = h;
        }
    }

    private void ensurePickArrays(int n) {
        if (screenX.length != n) {
            screenX = new float[n];
            screenY = new float[n];
            screenR = new float[n];
            screenDepth = new float[n];
        }
    }

    /** Vertikaler Wasserverlauf plus ein Lichtkegel von oben — der "Schein von der Decke". */
    private void paintWaterBackground(BufferedImage image, int w, int h) {
        Graphics2D g = image.createGraphics();
        try {
            g.setPaint(new GradientPaint(0, 0, waterTopColor, 0, h, waterBottomColor));
            g.fillRect(0, 0, w, h);

            // Lichtschacht von oben: breite, sehr schwache Radialaufhellung.
            float radius = Math.max(w, h) * 0.75f;
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(w * 0.5f, -h * 0.12f), radius,
                    new float[]{0f, 1f},
                    new Color[]{FColors.withAlpha(waterTopColor.brighter(), 90),
                            FColors.withAlpha(waterTopColor, 0)}));
            g.fillRect(0, 0, w, h);
        } finally {
            g.dispose();
        }
    }

    /**
     * Projiziert einen Weltpunkt in Bildschirmkoordinaten und merkt sich Position, Radius
     * und Tiefe fuer das Hover-Picking.
     *
     * <p>Der Bildschirmradius wird nicht analytisch aus der Projektionsmatrix hergeleitet,
     * sondern durch Projektion eines zweiten Punktes {@code center + kameraRechts * radius}
     * gemessen. Das ist zwei Matrixmultiplikationen teurer und dafuer immun gegen jede
     * spaetere Aenderung an FOV oder Aspect-Handling.</p>
     */
    private void projectPoint(Vec3 world, float radius, Mat4 viewProj, Vec3 cameraPos, Vec3 up,
                               int w, int h, int index) {
        Vec3 forward = Vec3.ZERO.sub(cameraPos).normalize();
        Vec3 right = forward.cross(up).normalize();

        float[] c = projectToScreen(world, viewProj, w, h);
        float[] e = projectToScreen(world.add(right.scale(radius)), viewProj, w, h);

        if (c == null || e == null) {
            screenX[index] = Float.NaN;
            screenY[index] = Float.NaN;
            screenR[index] = 0f;
            screenDepth[index] = Float.POSITIVE_INFINITY;
            return;
        }
        screenX[index] = c[0];
        screenY[index] = c[1];
        screenDepth[index] = c[2];
        float dx = e[0] - c[0];
        float dy = e[1] - c[1];
        screenR[index] = (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** @return {@code {sx, sy, ndcZ}} oder {@code null}, wenn der Punkt hinter der Kamera liegt */
    private static float[] projectToScreen(Vec3 world, Mat4 viewProj, int w, int h) {
        Vec4 clip = viewProj.transform(world, 1f);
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
     * Blasen als Java2D-Kreise mit Rand und Glanzpunkt, tiefengetestet gegen den Z-Buffer
     * des opaken Passes. Der Test erfolgt pro Blase am Mittelpunkt statt pro Pixel: eine
     * Blase ist klein genug, dass eine Teilverdeckung nicht auffaellt, und ein
     * Pixel-Tiefentest waere hier reine Rechenzeit ohne sichtbaren Gewinn.
     */
    private void drawBubbles(BufferedImage image, Mat4 viewProj, Vec3 cameraPos, Vec3 up, int w, int h) {
        Vec3 forward = Vec3.ZERO.sub(cameraPos).normalize();
        Vec3 right = forward.cross(up).normalize();

        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            List<FBubbleSystem.Bubble> bubbles = bubbleSystem.getBubbles();

            for (int i = 0; i < bubbles.size(); i++) {
                FBubbleSystem.Bubble b = bubbles.get(i);
                float[] c = projectToScreen(b.position, viewProj, w, h);
                if (c == null) {
                    continue;
                }
                int px = (int) c[0];
                int py = (int) c[1];
                if (px < 0 || py < 0 || px >= w || py >= h) {
                    continue;
                }
                if (c[2] >= zBuffer[py * w + px]) {
                    continue; // liegt hinter einem opaken Objekt
                }

                float[] e = projectToScreen(b.position.add(right.scale(b.radius)), viewProj, w, h);
                if (e == null) {
                    continue;
                }
                float rPix = (float) Math.sqrt((e[0] - c[0]) * (e[0] - c[0]) + (e[1] - c[1]) * (e[1] - c[1]));
                if (rPix < 0.6f) {
                    continue;
                }

                float a = Math.max(0f, Math.min(1f, b.alpha));
                Ellipse2D.Float circle = new Ellipse2D.Float(c[0] - rPix, c[1] - rPix, rPix * 2f, rPix * 2f);

                // Blasenkoerper: sehr schwach, damit man hindurchsieht.
                g.setColor(FColors.withAlpha(glassTint, (int) (34 * a)));
                g.fill(circle);

                // Rand: das eigentliche Erkennungsmerkmal einer Blase.
                g.setStroke(new BasicStroke(Math.max(0.8f, rPix * 0.22f)));
                g.setColor(FColors.withAlpha(Color.WHITE, (int) (150 * a)));
                g.draw(circle);

                // Glanzpunkt oben links.
                if (rPix > 2.2f) {
                    float hr = rPix * 0.3f;
                    g.setColor(FColors.withAlpha(Color.WHITE, (int) (190 * a)));
                    g.fill(new Ellipse2D.Float(c[0] - rPix * 0.42f - hr * 0.5f,
                            c[1] - rPix * 0.42f - hr * 0.5f, hr, hr));
                }
            }
        } finally {
            g.dispose();
        }
    }

    // ---- Hover ---------------------------------------------------------

    /**
     * Picking rein im Bildschirmraum: der Punkt, dessen projizierter Kreis den Mauszeiger
     * enthaelt und dabei am weitesten vorne liegt, gewinnt.
     *
     * <p>Bewusst kein ID-Buffer im Rasterizer: der waere pixelgenau, wuerde aber einen
     * zweiten Renderpass oder einen Eingriff in {@code rayphong.Rasterizer} erfordern. Bei
     * konvexen, ungefaehr kugelfoermigen Objekten liegt der Kreistest praktisch immer
     * richtig — und er kostet nichts.</p>
     */
    private void updateHover() {
        int found = -1;
        float bestDepth = Float.POSITIVE_INFINITY;

        for (int i = 0; i < screenX.length; i++) {
            if (Float.isNaN(screenX[i]) || screenR[i] <= 0f) {
                continue;
            }
            float dx = mouseX - screenX[i];
            float dy = mouseY - screenY[i];
            float rr = screenR[i] * 1.15f; // kleine Toleranz, damit der Rand nicht flackert
            if (dx * dx + dy * dy <= rr * rr && screenDepth[i] < bestDepth) {
                bestDepth = screenDepth[i];
                found = i;
            }
        }

        if (found != hoveredIndex) {
            hoveredIndex = found;
            repaint();
        }
    }

    /** Der aktuell beruehrte Datenpunkt oder {@code null}. */
    public FAquariumPoint getHoveredPoint() {
        List<FAquariumPoint> points = model.getPoints();
        if (hoveredIndex < 0 || hoveredIndex >= points.size()) {
            return null;
        }
        return points.get(hoveredIndex);
    }

    // ---- Zeichnen ------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g0) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (frame == null || bufferWidth != w || bufferHeight != h) {
            renderScene(w, h);
        }

        Graphics2D g = (Graphics2D) g0.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g.drawImage(frame, 0, 0, null);

            if (showVignette) {
                paintVignette(g, w, h);
            }
            paintHoverPopup(g, w, h);
        } finally {
            g.dispose();
        }
    }

    /** Abdunkelung zu den Raendern — laesst das Becken wie beleuchtet statt flach wirken. */
    private void paintVignette(Graphics2D g, int w, int h) {
        float radius = (float) Math.sqrt(w * w + h * h) * 0.62f;
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(w * 0.5f, h * 0.45f), radius,
                new float[]{0.45f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 130)}));
        g.fillRect(0, 0, w, h);
    }

    /**
     * Detail-Popup im Glas-Look, direkt auf die Canvas gemalt (kein JWindow) — so gibt es
     * kein Fokus- oder Z-Order-Flackern und das Popup wird sauber am Rand geklemmt.
     */
    private void paintHoverPopup(Graphics2D g, int w, int h) {
        FAquariumPoint p = getHoveredPoint();
        if (p == null || mouseX < 0) {
            return;
        }

        FTheme theme = FTheme.getInstance();
        Font titleFont = theme.getFont(FFontRole.TITLE);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);

        List<String> lines = new ArrayList<String>();
        lines.add("Wert: " + formatValue(p.getValue()));
        lines.add("Form: " + p.getShape().getDisplayName());
        for (Map.Entry<String, String> e : p.getDetails().entrySet()) {
            lines.add(e.getKey() + ": " + e.getValue());
        }

        FontMetrics titleFm = g.getFontMetrics(titleFont);
        FontMetrics bodyFm = g.getFontMetrics(bodyFont);

        int pad = 12;
        int lineGap = 3;
        int textW = titleFm.stringWidth(p.getLabel());
        for (int i = 0; i < lines.size(); i++) {
            textW = Math.max(textW, bodyFm.stringWidth(lines.get(i)));
        }
        int boxW = textW + pad * 2;
        int boxH = pad * 2 + titleFm.getHeight() + 4
                + lines.size() * (bodyFm.getHeight() + lineGap);

        // Am Cursor ausrichten, aber innerhalb der Komponente halten.
        int bx = (int) clamp(mouseX + 18, 6, Math.max(6, w - boxW - 6));
        int by = (int) clamp(mouseY - boxH / 2f, 6, Math.max(6, h - boxH - 6));

        // Verbindungslinie zum Objekt — macht klar, welches Objekt gemeint ist.
        if (hoveredIndex >= 0 && hoveredIndex < screenX.length && !Float.isNaN(screenX[hoveredIndex])) {
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(FColors.withAlpha(theme.getPrimary(), 130));
            g.drawLine((int) screenX[hoveredIndex], (int) screenY[hoveredIndex], bx, by + boxH / 2);
            g.setColor(FColors.withAlpha(theme.getPrimary(), 200));
            int hr = (int) Math.max(4f, screenR[hoveredIndex] * 1.25f);
            g.drawOval((int) screenX[hoveredIndex] - hr, (int) screenY[hoveredIndex] - hr, hr * 2, hr * 2);
        }

        RoundRectangle2D.Float box = new RoundRectangle2D.Float(bx, by, boxW, boxH, 14, 14);

        // Schatten
        g.setColor(new Color(0, 0, 0, 110));
        g.fill(new RoundRectangle2D.Float(bx + 2, by + 3, boxW, boxH, 14, 14));

        // Deckende Basis, DANN Glasfuellung. Ohne die Basis scheint das bewegte Becken durch
        // den halbtransparenten glassBody-Ton hindurch und der Popup-Text wird unlesbar,
        // sobald ein helles Objekt dahinter vorbeitreibt.
        g.setColor(FColors.blend(theme.getBackground(), theme.getSurface(), 0.75f));
        g.fill(box);

        // Glasfuellung
        g.setPaint(new GradientPaint(bx, by, FColors.withAlpha(theme.getGlassBody(), 235),
                bx, by + boxH, FColors.withAlpha(theme.getSurface(), 245)));
        g.fill(box);

        // Rim + Shine
        g.setStroke(new BasicStroke(1.4f));
        g.setColor(FColors.withAlpha(theme.getGlassRim(), 190));
        g.draw(box);
        java.awt.Composite oldComposite = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        g.setPaint(new GradientPaint(bx, by, FColors.withAlpha(theme.getGlassHighlight(), 120),
                bx, by + boxH * 0.45f, FColors.withAlpha(theme.getGlassHighlight(), 0)));
        g.fill(new RoundRectangle2D.Float(bx + 1, by + 1, boxW - 2, boxH * 0.45f, 13, 13));
        g.setComposite(oldComposite);

        // Farbmarke des Datenpunktes
        g.setColor(p.getColor());
        g.fillRoundRect(bx + pad - 4, by + pad - 2, 3, titleFm.getHeight() - 2, 3, 3);

        int ty = by + pad + titleFm.getAscent();
        g.setFont(titleFont);
        g.setColor(theme.getText());
        g.drawString(p.getLabel(), bx + pad + 4, ty);

        ty += 4 + bodyFm.getAscent();
        g.setFont(bodyFont);
        for (int i = 0; i < lines.size(); i++) {
            g.setColor(i == 0 ? theme.getPrimary()
                    : FColors.blend(theme.getTextMuted(), theme.getText(), 0.45f));
            g.drawString(lines.get(i), bx + pad + 4, ty);
            ty += bodyFm.getHeight() + lineGap;
        }
    }

    private static String formatValue(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15) {
            return String.valueOf((long) v);
        }
        return String.format("%.2f", Double.valueOf(v));
    }

    // ---- Shadow-Map ----------------------------------------------------

    /**
     * Depth-Pass aus Sicht des Deckenlichts ueber alle Datenpunkte.
     *
     * <p>Die Lichtkamera blickt senkrecht nach unten. Als Up-Vektor dient deshalb
     * {@code (0,0,-1)} und nicht {@code (0,1,0)} — bei paralleler Blick- und Up-Richtung
     * waere die lookAt-Matrix entartet und die gesamte Shadow-Map wuerde zu NaN.</p>
     */
    private ShadowMap buildShadowMap(PointLight light) {
        List<FAquariumPoint> points = model.getPoints();
        if (points.isEmpty()) {
            return null;
        }
        List<SceneNode> casters = new ArrayList<SceneNode>(points.size());
        for (int i = 0; i < points.size(); i++) {
            FAquariumPoint p = points.get(i);
            float r = p.getRadius() * (1f + p.getHighlight() * 0.12f);
            Mat4 m = Mat4.translation(p.getPosition().x, p.getPosition().y, p.getPosition().z)
                    .multiply(Mat4.rotationY(p.getSpinY()))
                    .multiply(Mat4.rotationX(p.getSpinX()))
                    .multiply(Mat4.rotationZ(p.getSpinZ()))
                    .multiply(Mat4.scale(r, r, r));
            casters.add(new SceneNode(FAquariumMeshes.unitMesh(p.getShape()), m));
        }

        Mat4 lightView = Mat4.lookAt(light.position, new Vec3(0, -tankHeight / 2f, 0), new Vec3(0, 0, -1));
        float extent = Math.max(tankWidth, tankDepth) * 0.62f;
        Mat4 lightProj = Mat4.orthographic(-extent, extent, -extent, extent, 0.1f, tankHeight * 6f);
        return ShadowMap.render(casters, lightView, lightProj, SHADOW_MAP_SIZE, SHADOW_MAP_SIZE);
    }

    // ---- Bean-Properties -----------------------------------------------

    public FDataAquariumModel getModel() {
        return model;
    }

    public void setModel(FDataAquariumModel model) {
        if (model == null) {
            return;
        }
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        reseed();
    }

    /** Direkter Zugriff auf die Stroemungsparameter (Staerke, Daempfung, Auftrieb …). */
    public FAquariumCurrent getCurrent() {
        return current;
    }

    /** Direkter Zugriff auf das Blasensystem (Anzahl, Groesse, Aufstiegsgeschwindigkeit). */
    public FBubbleSystem getBubbleSystem() {
        return bubbleSystem;
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (animated) {
            lastTickNanos = System.nanoTime();
            if (isDisplayable()) {
                timer.start();
            }
        } else {
            timer.stop();
        }
    }

    public float getTankWidth() {
        return tankWidth;
    }

    public void setTankWidth(float v) {
        this.tankWidth = Math.max(0.5f, v);
        reseed();
    }

    public float getTankHeight() {
        return tankHeight;
    }

    public void setTankHeight(float v) {
        this.tankHeight = Math.max(0.5f, v);
        reseed();
    }

    public float getTankDepth() {
        return tankDepth;
    }

    public void setTankDepth(float v) {
        this.tankDepth = Math.max(0.5f, v);
        reseed();
    }

    public Color getWaterTopColor() {
        return waterTopColor;
    }

    public void setWaterTopColor(Color c) {
        this.waterTopColor = c;
        renderNow();
    }

    public Color getWaterBottomColor() {
        return waterBottomColor;
    }

    public void setWaterBottomColor(Color c) {
        this.waterBottomColor = c;
        renderNow();
    }

    public Color getSandColor() {
        return sandColor;
    }

    public void setSandColor(Color c) {
        this.sandColor = c;
        renderNow();
    }

    public Color getGlassTint() {
        return glassTint;
    }

    public void setGlassTint(Color c) {
        this.glassTint = c;
        renderNow();
    }

    public float getGlassOpacity() {
        return glassOpacity;
    }

    public void setGlassOpacity(float v) {
        this.glassOpacity = clamp(v, 0f, 1f);
        renderNow();
    }

    public float getGlassFresnelPower() {
        return glassFresnelPower;
    }

    public void setGlassFresnelPower(float v) {
        this.glassFresnelPower = Math.max(0.5f, v);
        renderNow();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 2f);
        renderNow();
    }

    public boolean isShowGlass() {
        return showGlass;
    }

    public void setShowGlass(boolean b) {
        this.showGlass = b;
        renderNow();
    }

    public boolean isShowSand() {
        return showSand;
    }

    public void setShowSand(boolean b) {
        this.showSand = b;
        renderNow();
    }

    public boolean isShowShadows() {
        return showShadows;
    }

    public void setShowShadows(boolean b) {
        this.showShadows = b;
        renderNow();
    }

    public boolean isShowCaustics() {
        return showCaustics;
    }

    public void setShowCaustics(boolean b) {
        this.showCaustics = b;
        renderNow();
    }

    public boolean isShowBubbles() {
        return showBubbles;
    }

    public void setShowBubbles(boolean b) {
        this.showBubbles = b;
        renderNow();
    }

    public boolean isShowVignette() {
        return showVignette;
    }

    public void setShowVignette(boolean b) {
        this.showVignette = b;
        repaint();
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
        renderNow();
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = clamp(pitch, -0.6f, 1.2f);
        renderNow();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float d) {
        this.distance = clamp(d, minDistance, maxDistance);
        renderNow();
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
