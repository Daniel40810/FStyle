package com.dan.fshoal;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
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
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * <b>FShoal</b> &mdash; Datenvisualisierung als Fischschwarm mit echter Boids-Physik.
 *
 * <p>Jeder Datenpunkt eines {@link FShoalModel} wird zu einem Phong-beleuchteten Fisch, der
 * sich nach den drei Reynolds-Regeln bewegt: <i>Separation</i>, <i>Alignment</i>,
 * <i>Cohesion</i>. Gr&ouml;&szlig;e kodiert den Wert, Farbe die Kategorie &mdash; und der
 * Schwarm-Zusammenhalt selbst wird zur Aussage: konsistente Datenpunkte schwimmen dicht im
 * Verband, {@link FShoalQuality#DRIFTING abweichende} h&auml;ngen am Rand,
 * {@link FShoalQuality#OUTLIER Ausrei&szlig;er} scheren aus und schwimmen allein.
 * Datenqualit&auml;t wird so auf einen Blick sichtbar, ohne eine einzige Kennzahl zu lesen.</p>
 *
 * <p>Gerendert wird mit dem hauseigenen Software-Rasterizer aus {@code com.dan.rayphong}
 * (Z-Buffer, perspektivisch korrekte Interpolation, voller Phong-Shader) in ein
 * Offscreen-Bild, das anschlie&szlig;end skaliert und mit Wasser-Gradient, Godrays,
 * Plankton-Partikeln und Vignette im F-Stil &uuml;berlagert wird. Ein Klick friert einen Fisch
 * ein und blendet eine Glas-Detailkarte direkt auf der Canvas ein (kein {@code JWindow}).</p>
 *
 * <h3>Kurzbeispiel</h3>
 * <pre>
 * DefaultFShoalModel m = new DefaultFShoalModel();
 * m.add("A-1", "Auftrag 1", "Nord", 42.0);
 * m.add("A-2", "Auftrag 2", "Süd",  38.5);
 *
 * FShoal shoal = new FShoal();
 * FShoalStyler.reef().apply(shoal);
 * shoal.setBehavior(FShoalBehavior.SCHOOLING);
 * shoal.setModel(m);
 * </pre>
 *
 * @author com.dan
 */
public class FShoal extends JComponent implements FTheme.ThemeListener {

    // ================================================================= Konstanten

    private static final int TICK_MS = 16;
    private static final float PHYSICS_DT = 1f / 60f;
    private static final float FOV_Y_DEG = 46f;
    private static final float NEAR = 0.25f;
    private static final float FAR = 260f;

    /** Anzahl vorgebackener Schwanzschlag-Frames. */
    private static final int TAIL_FRAMES = 10;

    /** Maximale Auslenkung des Schwanzendes im lokalen System. */
    private static final float TAIL_AMPLITUDE = 0.085f;

    // ================================================================= Daten

    private FShoalModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if (FShoalModel.PROPERTY_DATA.equals(evt.getPropertyName())) {
                rebuildShoal();
                repaint();
            }
        }
    };

    private final List<FBoid> boids = new ArrayList<FBoid>();
    private final List<String> categories = new ArrayList<String>();

    private FBoidRules rules = FShoalBehavior.SCHOOLING.toRules();
    private FShoalBehavior behavior = FShoalBehavior.SCHOOLING;

    // ================================================================= Volumen & Kamera

    private float volumeHalfWidth = 8.5f;
    private float volumeHalfHeight = 4.6f;
    private float volumeHalfDepth = 8.5f;

    private float cameraYaw = 0.55f;
    private float cameraPitch = 0.20f;
    private float cameraDistance = 22f;
    private float minCameraDistance = 6f;
    private float maxCameraDistance = 70f;

    // ================================================================= Aussehen

    private Color waterSurfaceColor = new Color(0x10, 0x50, 0x60);
    private Color waterDeepColor = new Color(0x05, 0x0C, 0x16);
    private Color fogColor = new Color(0x07, 0x1E, 0x2A);
    private float fogDensity = 0.42f;

    private Color godrayColor = new Color(0x8E, 0xE6, 0xFF);
    private int godrayCount = 7;
    private float godrayAlpha = 0.16f;
    private float godrayTilt = 0.22f;

    private int particleCount = 90;
    private Color particleColor = new Color(0xC8, 0xF2, 0xFF);

    private Color ambientColor = new Color(0x3E, 0x86, 0xA4);
    private float ambientIntensity = 0.52f;
    private Color keyLightColor = new Color(0xE8, 0xFA, 0xFF);
    private float keyLightIntensity = 1.25f;

    private float minFishScale = 0.55f;
    private float maxFishScale = 1.55f;
    private float fishShininess = 46f;

    private Color[] categoryColors = {
            new Color(0x00, 0xB5, 0xAD),
            new Color(0xF2, 0xA6, 0x23),
            new Color(0x8B, 0x00, 0x24),
            new Color(0x5B, 0x9B, 0xFF),
            new Color(0x39, 0xC6, 0x7A),
            new Color(0xD1, 0x6B, 0xFF)
    };

    private boolean showLegend = true;
    private boolean showGodrays = true;
    private boolean showParticles = true;
    private boolean highlightOutliers = true;
    private boolean animated = true;

    /** Aufl&ouml;sungsfaktor des 3D-Puffers gegen&uuml;ber der Komponente (0.35 .. 1.0). */
    private float renderScale = 0.75f;

    private int meshStacks = FFishMesh.DEFAULT_STACKS;
    private int meshSlices = FFishMesh.DEFAULT_SLICES;

    // ================================================================= Laufzeit

    private transient Mesh[] tailFrames;
    private transient BufferedImage frameBuffer;
    private transient float[] zBuffer;

    private final Timer timer;
    private float time;                 // Sekunden seit Start
    private float fadeIn;               // 0..1 Einblendung
    private float overlayProgress;      // 0..1 Detailkarte
    private FBoid selectedBoid;

    private final Random random = new Random(0x5F15C);
    private float[] particleData;       // je Partikel: x, y, speed, size, wobble

    private final EventListenerList listenerList = new EventListenerList();

    private Point2D.Float dragStart;
    private boolean dragged;

    // ================================================================= Konstruktion

    public FShoal() {
        setOpaque(false);
        setPreferredSize(new Dimension(660, 420));
        setDoubleBuffered(true);
        setFocusable(true);

        timer = new Timer(TICK_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        timer.setCoalesce(true);

        installMouse();
        rebuildParticles();
    }

    /** Bequemer Konstruktor mit Model. */
    public FShoal(FShoalModel model) {
        this();
        setModel(model);
    }

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart = new Point2D.Float(e.getX(), e.getY());
                dragged = false;
                requestFocusInWindow();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart == null) {
                    return;
                }
                float dx = e.getX() - dragStart.x;
                float dy = e.getY() - dragStart.y;
                if (Math.abs(dx) > 2 || Math.abs(dy) > 2) {
                    dragged = true;
                }
                cameraYaw -= dx * 0.008f;
                cameraPitch = clamp(cameraPitch + dy * 0.006f, -1.35f, 1.35f);
                dragStart.setLocation(e.getX(), e.getY());
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!dragged) {
                    handleClick(e.getX(), e.getY());
                }
                dragStart = null;
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                float f = (float) Math.pow(1.12, e.getPreciseWheelRotation());
                setCameraDistance(cameraDistance * f);
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
        if (animated) {
            timer.start();
        }
    }

    @Override
    public void removeNotify() {
        timer.stop();
        FTheme.getInstance().removeThemeListener(this);
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        repaint();
    }

    // ================================================================= Model

    public FShoalModel getModel() {
        return model;
    }

    /** Setzt die Datenquelle; der Schwarm wird sofort neu aufgebaut. */
    public void setModel(FShoalModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        rebuildShoal();
        repaint();
    }

    /**
     * Baut die Boid-Liste aus dem Model neu auf und berechnet je Kategorie Median und MAD,
     * um daraus Qualit&auml;t und Konformit&auml;t jedes Fisches abzuleiten.
     */
    private void rebuildShoal() {
        boids.clear();
        categories.clear();
        setSelectedBoid(null);
        fadeIn = 0f;

        if (model == null || model.getPointCount() == 0) {
            return;
        }

        int n = model.getPointCount();

        // --- Kategorien einsammeln ---
        for (int i = 0; i < n; i++) {
            String c = model.getPoint(i).getCategory();
            if (!categories.contains(c)) {
                categories.add(c);
            }
        }

        // --- Robuste Statistik je Kategorie: Median + MAD ---
        Map<String, double[]> stats = new LinkedHashMap<String, double[]>();
        for (int c = 0; c < categories.size(); c++) {
            String cat = categories.get(c);
            List<Double> vals = new ArrayList<Double>();
            for (int i = 0; i < n; i++) {
                if (cat.equals(model.getPoint(i).getCategory())) {
                    vals.add(model.getPoint(i).getValue());
                }
            }
            double median = median(vals);
            List<Double> dev = new ArrayList<Double>(vals.size());
            for (int i = 0; i < vals.size(); i++) {
                dev.add(Math.abs(vals.get(i) - median));
            }
            double mad = median(dev) * 1.4826;
            if (mad < 1e-9) {
                mad = Math.max(1e-9, Math.abs(median) * 1e-3);
            }
            stats.put(cat, new double[] { median, mad });
        }

        // --- Wertebereich fuer die Groesse ---
        double vMin = Double.MAX_VALUE;
        double vMax = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double v = model.getPoint(i).getValue();
            vMin = Math.min(vMin, v);
            vMax = Math.max(vMax, v);
        }
        double span = (vMax - vMin) < 1e-9 ? 1.0 : (vMax - vMin);

        // --- Boids erzeugen ---
        Random r = new Random(0xF15Cl);
        for (int i = 0; i < n; i++) {
            FShoalDataPoint p = model.getPoint(i);
            FBoid b = new FBoid(p);
            b.categoryIndex = categories.indexOf(p.getCategory());
            b.color = colorForCategory(b.categoryIndex);

            double[] st = stats.get(p.getCategory());
            double z = (p.getValue() - st[0]) / st[1];
            b.robustZ = (float) z;
            b.quality = FShoalQuality.fromRobustZ(z);
            b.conformity = (float) Math.exp(-Math.abs(z) / 2.2);

            float t = (float) ((p.getValue() - vMin) / span);
            b.size = minFishScale + t * (maxFishScale - minFishScale);

            // Startlage: Ausreisser bewusst weiter aussen einsetzen.
            float spread = 0.35f + (1f - b.conformity) * 0.55f;
            b.px = (r.nextFloat() * 2f - 1f) * volumeHalfWidth * spread;
            b.py = (r.nextFloat() * 2f - 1f) * volumeHalfHeight * spread;
            b.pz = (r.nextFloat() * 2f - 1f) * volumeHalfDepth * spread;

            float sp = rules.getMinSpeed() + r.nextFloat() * (rules.getMaxSpeed() - rules.getMinSpeed());
            float yaw = r.nextFloat() * (float) Math.PI * 2f;
            float pit = (r.nextFloat() - 0.5f) * 0.5f;
            b.vx = (float) (Math.sin(yaw) * Math.cos(pit)) * sp;
            b.vy = (float) Math.sin(pit) * sp;
            b.vz = (float) (Math.cos(yaw) * Math.cos(pit)) * sp;

            b.tailPhase = r.nextFloat() * (float) Math.PI * 2f;
            boids.add(b);
        }
        ensureRunning();
    }

    private static double median(List<Double> values) {
        if (values.isEmpty()) {
            return 0;
        }
        double[] a = new double[values.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = values.get(i);
        }
        Arrays.sort(a);
        int m = a.length / 2;
        return (a.length % 2 == 1) ? a[m] : (a[m - 1] + a[m]) * 0.5;
    }

    private Color colorForCategory(int index) {
        if (categoryColors == null || categoryColors.length == 0) {
            return new Color(0x00, 0xB5, 0xAD);
        }
        if (index < 0) {
            return categoryColors[0];
        }
        if (index < categoryColors.length) {
            return categoryColors[index];
        }
        // Ersatzfarbe: Palette rotieren und im Farbton verschieben.
        Color base = categoryColors[index % categoryColors.length];
        float[] hsb = Color.RGBtoHSB(base.getRed(), base.getGreen(), base.getBlue(), null);
        float shift = (index / (float) categoryColors.length) * 0.17f;
        return Color.getHSBColor((hsb[0] + shift) % 1f, hsb[1], hsb[2]);
    }

    // ================================================================= Simulation

    private void tick() {
        time += TICK_MS / 1000f;

        if (fadeIn < 1f) {
            fadeIn = Math.min(1f, fadeIn + 0.035f);
        }

        float target = (selectedBoid != null) ? 1f : 0f;
        overlayProgress += (target - overlayProgress) * 0.22f;
        if (Math.abs(target - overlayProgress) < 0.004f) {
            overlayProgress = target;
        }

        stepPhysics(PHYSICS_DT);
        repaint();
    }

    private void ensureRunning() {
        if (animated && isDisplayable() && !timer.isRunning()) {
            timer.start();
        }
    }

    /**
     * Ein Simulationsschritt. Bewusst als flache O(n&sup2;)-Schleife auf primitiven Feldern:
     * f&uuml;r die hier &uuml;blichen Schwarmgr&ouml;&szlig;en (&lt; 400) ist ein r&auml;umlicher
     * Index teurer als die direkte Auswertung, und es entsteht kein Allokationsdruck.
     */
    private void stepPhysics(float dt) {
        int n = boids.size();
        if (n == 0) {
            return;
        }

        float sepR2 = rules.getSeparationRadius() * rules.getSeparationRadius();
        float nbR2 = rules.getNeighbourRadius() * rules.getNeighbourRadius();
        float affinity = rules.getCategoryAffinity();
        float qInfl = rules.getQualityInfluence();
        float maxForce = rules.getMaxForce();

        for (int i = 0; i < n; i++) {
            FBoid b = boids.get(i);
            b.clearAcceleration();

            float sepX = 0, sepY = 0, sepZ = 0;
            float aliX = 0, aliY = 0, aliZ = 0;
            float cohX = 0, cohY = 0, cohZ = 0;
            float wSum = 0;

            for (int j = 0; j < n; j++) {
                if (j == i) {
                    continue;
                }
                FBoid o = boids.get(j);
                float dx = o.px - b.px;
                float dy = o.py - b.py;
                float dz = o.pz - b.pz;
                float d2 = dx * dx + dy * dy + dz * dz;
                if (d2 > nbR2 || d2 < 1e-8f) {
                    continue;
                }

                // Separation wirkt immer voll - sonst durchdringen sich die Fische.
                if (d2 < sepR2) {
                    float inv = 1f / d2;
                    sepX -= dx * inv;
                    sepY -= dy * inv;
                    sepZ -= dz * inv;
                }

                float w = (o.categoryIndex == b.categoryIndex) ? 1f : affinity;
                if (w <= 0f) {
                    continue;
                }
                aliX += o.vx * w;
                aliY += o.vy * w;
                aliZ += o.vz * w;
                cohX += o.px * w;
                cohY += o.py * w;
                cohZ += o.pz * w;
                wSum += w;
            }

            // Qualitaet skaliert Alignment und Kohaesion: Ausreisser koppeln sich ab.
            float qf = 1f - qInfl * (1f - b.quality.cohesionFactor * (0.35f + 0.65f * b.conformity));

            b.addForce(sepX, sepY, sepZ, rules.getSeparationWeight(), maxForce);

            if (wSum > 0f) {
                float invW = 1f / wSum;
                b.addForce(aliX * invW - b.vx, aliY * invW - b.vy, aliZ * invW - b.vz,
                        rules.getAlignmentWeight() * qf, maxForce);
                b.addForce(cohX * invW - b.px, cohY * invW - b.py, cohZ * invW - b.pz,
                        rules.getCohesionWeight() * qf, maxForce);
            }

            // Wander: Ausreisser wandern staerker.
            float wander = rules.getWanderWeight() * (1f + qInfl * (1f - b.conformity) * 1.8f);
            float ph = b.tailPhase * 0.7f + i * 1.37f;
            b.addForce((float) Math.sin(time * 0.9f + ph),
                    (float) Math.sin(time * 0.63f + ph * 1.7f) * 0.5f,
                    (float) Math.cos(time * 0.77f + ph * 0.9f),
                    wander, maxForce);

            // Weiche Volumengrenzen.
            addBoundsForce(b, maxForce);
        }

        for (int i = 0; i < n; i++) {
            FBoid b = boids.get(i);

            float freezeTarget = b.frozen ? 1f : 0f;
            b.freeze += (freezeTarget - b.freeze) * 0.14f;
            if (Math.abs(freezeTarget - b.freeze) < 0.004f) {
                b.freeze = freezeTarget;
            }
            float mobility = 1f - b.freeze;

            b.vx += b.ax * dt * mobility;
            b.vy += b.ay * dt * mobility;
            b.vz += b.az * dt * mobility;

            float sp = b.speed();
            if (sp > 1e-6f) {
                float lo = rules.getMinSpeed();
                float hi = rules.getMaxSpeed();
                float clamped = sp < lo ? lo : (sp > hi ? hi : sp);
                float k = clamped / sp;
                b.vx *= k;
                b.vy *= k;
                b.vz *= k;
                sp = clamped;
            }

            b.px += b.vx * dt * mobility;
            b.py += b.vy * dt * mobility;
            b.pz += b.vz * dt * mobility;

            // Schwanzschlag laeuft mit der Geschwindigkeit, steht beim Einfrieren still.
            b.tailPhase += (2.2f + sp * 1.35f) * dt * mobility;
            if (b.tailPhase > (float) (Math.PI * 2)) {
                b.tailPhase -= (float) (Math.PI * 2);
            }
        }
    }

    private void addBoundsForce(FBoid b, float maxForce) {
        float margin = 1.6f;
        float fx = 0, fy = 0, fz = 0;
        if (b.px > volumeHalfWidth - margin)  fx -= (b.px - (volumeHalfWidth - margin));
        if (b.px < -volumeHalfWidth + margin) fx += ((-volumeHalfWidth + margin) - b.px);
        if (b.py > volumeHalfHeight - margin)  fy -= (b.py - (volumeHalfHeight - margin));
        if (b.py < -volumeHalfHeight + margin) fy += ((-volumeHalfHeight + margin) - b.py);
        if (b.pz > volumeHalfDepth - margin)  fz -= (b.pz - (volumeHalfDepth - margin));
        if (b.pz < -volumeHalfDepth + margin) fz += ((-volumeHalfDepth + margin) - b.pz);
        if (fx != 0 || fy != 0 || fz != 0) {
            b.addForce(fx, fy, fz, rules.getBoundsWeight(), maxForce);
        }
    }

    // ================================================================= Rendering

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        paintWater(g2, w, h);

        BufferedImage img = renderScene(w, h);
        if (img != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            java.awt.Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(fadeIn, 0f, 1f)));
            g2.drawImage(img, 0, 0, w, h, null);
            g2.setComposite(old);
        }

        if (showGodrays) {
            paintGodrays(g2, w, h);
        }
        if (showParticles) {
            paintParticles(g2, w, h);
        }
        paintOutlierMarkers(g2);
        paintVignette(g2, w, h);
        if (showLegend) {
            paintLegend(g2, w, h);
        }
        paintDetailCard(g2, w, h);

        g2.dispose();
    }

    private void paintWater(Graphics2D g2, int w, int h) {
        g2.setPaint(new GradientPaint(0, 0, waterSurfaceColor, 0, h, waterDeepColor));
        g2.fillRect(0, 0, w, h);
    }

    /** Rendert den Schwarm in den Offscreen-Puffer und liefert ihn zur&uuml;ck. */
    private BufferedImage renderScene(int w, int h) {
        int rw = Math.max(2, Math.round(w * renderScale));
        int rh = Math.max(2, Math.round(h * renderScale));

        if (frameBuffer == null || frameBuffer.getWidth() != rw || frameBuffer.getHeight() != rh) {
            frameBuffer = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
            zBuffer = new float[rw * rh];
        }

        // Puffer leeren (transparent, damit der Wasser-Gradient durchscheint).
        Graphics2D bg = frameBuffer.createGraphics();
        bg.setComposite(AlphaComposite.Clear);
        bg.fillRect(0, 0, rw, rh);
        bg.dispose();
        Rasterizer.clearZBuffer(zBuffer);

        for (int i = 0; i < boids.size(); i++) {
            boids.get(i).screenValid = false;
        }
        if (boids.isEmpty()) {
            return frameBuffer;
        }

        Mesh[] frames = tailMeshes();
        Vec3 eye = cameraPosition();
        Mat4 view = Mat4.lookAt(eye, Vec3.ZERO, new Vec3(0, 1, 0));
        Mat4 proj = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), rw / (float) rh, NEAR, FAR);
        Mat4 viewProj = proj.multiply(view);

        List<PointLight> lights = buildLights();

        for (int i = 0; i < boids.size(); i++) {
            FBoid b = boids.get(i);

            projectToScreen(b, viewProj, rw, rh, w, h);

            int frame = (int) (b.tailPhase / (Math.PI * 2) * frames.length) % frames.length;
            if (frame < 0) {
                frame += frames.length;
            }

            Mat4 modelM = modelMatrix(b);
            PhongMaterial mat = materialFor(b);
            PhongShader phong = new PhongShader(mat, eye, lights, ambientColor, ambientIntensity);
            UnderwaterShader shader = new UnderwaterShader(phong, eye, fogColor, fogDensity);

            Rasterizer.render(frames[frame], modelM, view, proj, frameBuffer, zBuffer, shader);
        }
        return frameBuffer;
    }

    private Mesh[] tailMeshes() {
        if (tailFrames == null) {
            tailFrames = FFishMesh.buildFrames(meshStacks, meshSlices, TAIL_FRAMES, TAIL_AMPLITUDE);
        }
        return tailFrames;
    }

    private Vec3 cameraPosition() {
        float cp = (float) Math.cos(cameraPitch);
        return new Vec3(
                (float) (Math.sin(cameraYaw) * cp) * cameraDistance,
                (float) Math.sin(cameraPitch) * cameraDistance,
                (float) (Math.cos(cameraYaw) * cp) * cameraDistance);
    }

    private List<PointLight> buildLights() {
        List<PointLight> lights = new ArrayList<PointLight>(2);
        // Hauptlicht von oben - die Quelle der Godrays.
        lights.add(new PointLight(new Vec3(volumeHalfWidth * 0.35f, volumeHalfHeight * 4.2f, volumeHalfDepth * 0.25f),
                keyLightColor, keyLightIntensity, 1.0f, 0.012f, 0.0016f));
        // Schwaches Gegenlicht aus der Tiefe fuer Silhouetten-Trennung.
        lights.add(new PointLight(new Vec3(-volumeHalfWidth * 1.4f, -volumeHalfHeight * 1.6f, -volumeHalfDepth * 1.4f),
                ambientColor, keyLightIntensity * 0.42f, 1.0f, 0.02f, 0.003f));
        return lights;
    }

    private Mat4 modelMatrix(FBoid b) {
        float sp = b.speed();
        float yaw = (float) Math.atan2(b.vx, b.vz);
        float pitch = 0f;
        if (sp > 1e-5f) {
            pitch = (float) -Math.asin(clamp(b.vy / sp, -1f, 1f));
        }
        // Schraeglage aus der seitlichen Beschleunigung - verkauft die Kurve.
        float bank = clamp(-(b.ax * (float) Math.cos(yaw) - b.az * (float) Math.sin(yaw)) * 0.07f, -0.7f, 0.7f);

        return Mat4.translation(b.px, b.py, b.pz)
                .multiply(Mat4.rotationY(yaw))
                .multiply(Mat4.rotationX(pitch))
                .multiply(Mat4.rotationZ(bank))
                .multiply(Mat4.scale(b.size, b.size, b.size));
    }

    private PhongMaterial materialFor(FBoid b) {
        Color base = b.color;
        if (b.freeze > 0.02f) {
            base = FColors.blend(base, Color.WHITE, b.freeze * 0.45f);
        }
        // Ausreisser bekommen einen Signal-Glanz statt einer Fremdfarbe -
        // die Kategorie bleibt so eindeutig ablesbar.
        Color spec = highlightOutliers
                ? FColors.blend(Color.WHITE, b.quality.signalColor, 1f - b.quality.cohesionFactor)
                : Color.WHITE;
        return new PhongMaterial(base, spec, 1.0f, 0.92f, 0.55f, fishShininess);
    }

    private void projectToScreen(FBoid b, Mat4 viewProj, int rw, int rh, int w, int h) {
        float focal = (rh * 0.5f) / (float) Math.tan(Math.toRadians(FOV_Y_DEG) * 0.5);
        Vec4 clip = viewProj.transform(new Vec3(b.px, b.py, b.pz), 1f);
        if (clip.w <= 1e-4f) {
            b.screenValid = false;
            return;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        float sx = (ndc.x * 0.5f + 0.5f) * rw;
        float sy = (1f - (ndc.y * 0.5f + 0.5f)) * rh;
        b.screenX = sx / rw * w;
        b.screenY = sy / rh * h;
        b.screenDepth = clip.w;
        // Halbe Fischlaenge (~0.7 * size) perspektivisch in Pixel umrechnen.
        b.screenRadius = clamp((0.70f * b.size) * focal / clip.w * (h / (float) rh), 3f, 400f);
        b.screenValid = ndc.x >= -1.4f && ndc.x <= 1.4f && ndc.y >= -1.4f && ndc.y <= 1.4f;
    }

    // ================================================================= Overlays

    private void paintGodrays(Graphics2D g2, int w, int h) {
        if (godrayCount <= 0 || godrayAlpha <= 0f) {
            return;
        }
        Shape oldClip = g2.getClip();
        g2.clipRect(0, 0, w, h);
        java.awt.Composite old = g2.getComposite();

        for (int i = 0; i < godrayCount; i++) {
            float seed = i * 2.399963f;                      // goldener Winkel -> gleichmaessig
            float baseX = ((seed * 0.618034f) % 1f) * 1.35f - 0.18f;
            float drift = (float) Math.sin(time * 0.13f + seed) * 0.035f;
            float x0 = (baseX + drift) * w;
            float wTop = w * (0.020f + ((seed * 0.31f) % 1f) * 0.030f);
            float wBot = wTop * (2.6f + ((seed * 0.53f) % 1f) * 2.2f);
            float lean = godrayTilt * h;

            Path2D.Float p = new Path2D.Float();
            p.moveTo(x0 - wTop, -h * 0.05f);
            p.lineTo(x0 + wTop, -h * 0.05f);
            p.lineTo(x0 + wBot + lean, h * 1.05f);
            p.lineTo(x0 - wBot + lean, h * 1.05f);
            p.closePath();

            float pulse = 0.72f + 0.28f * (float) Math.sin(time * 0.5f + seed * 1.7f);
            float a = clamp(godrayAlpha * pulse * fadeIn, 0f, 1f);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setPaint(new GradientPaint(
                    0, 0, FColors.withAlpha(godrayColor, 0.85f),
                    0, h * 0.92f, FColors.withAlpha(godrayColor, 0f)));
            g2.fill(p);
        }
        g2.setComposite(old);
        g2.setClip(oldClip);
    }

    private void rebuildParticles() {
        int n = Math.max(0, particleCount);
        particleData = new float[n * 5];
        for (int i = 0; i < n; i++) {
            particleData[i * 5] = random.nextFloat();
            particleData[i * 5 + 1] = random.nextFloat();
            particleData[i * 5 + 2] = 0.008f + random.nextFloat() * 0.028f;
            particleData[i * 5 + 3] = 0.7f + random.nextFloat() * 2.1f;
            particleData[i * 5 + 4] = random.nextFloat() * 6.28f;
        }
    }

    private void paintParticles(Graphics2D g2, int w, int h) {
        if (particleData == null || particleData.length == 0) {
            return;
        }
        java.awt.Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(0.5f * fadeIn, 0f, 1f)));
        for (int i = 0; i < particleData.length / 5; i++) {
            float bx = particleData[i * 5];
            float by = particleData[i * 5 + 1];
            float sp = particleData[i * 5 + 2];
            float sz = particleData[i * 5 + 3];
            float ph = particleData[i * 5 + 4];

            float y = by - time * sp;
            y = y - (float) Math.floor(y);
            float x = bx + (float) Math.sin(time * 0.35f + ph) * 0.012f;
            x = x - (float) Math.floor(x);

            float alpha = 0.25f + 0.55f * (float) Math.abs(Math.sin(time * 0.8f + ph));
            g2.setColor(FColors.withAlpha(particleColor, alpha));
            g2.fill(new Ellipse2D.Float(x * w, y * h, sz, sz));
        }
        g2.setComposite(old);
    }

    /** Zeichnet dezente Ringe um Ausrei&szlig;er &mdash; die Kategoriefarbe bleibt unangetastet. */
    private void paintOutlierMarkers(Graphics2D g2) {
        if (!highlightOutliers) {
            return;
        }
        for (int i = 0; i < boids.size(); i++) {
            FBoid b = boids.get(i);
            if (!b.screenValid || b.quality == FShoalQuality.CONSISTENT) {
                continue;
            }
            // Marker, keine Blase: der Ring folgt der Perspektive, bleibt aber lesbar begrenzt.
            float r = clamp(b.screenRadius * 1.20f + 5f, 9f, 34f);
            float a = (b.quality == FShoalQuality.OUTLIER ? 0.60f : 0.26f) * fadeIn;
            float pulse = 0.75f + 0.25f * (float) Math.sin(time * 2.1f + i);
            g2.setStroke(new BasicStroke(b.quality == FShoalQuality.OUTLIER ? 1.6f : 1.1f));
            g2.setColor(FColors.withAlpha(b.quality.signalColor, clamp(a * pulse, 0f, 1f)));
            g2.draw(new Ellipse2D.Float(b.screenX - r, b.screenY - r, r * 2, r * 2));
        }
    }

    private void paintVignette(Graphics2D g2, int w, int h) {
        float r = Math.max(w, h) * 0.78f;
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Float(w * 0.5f, h * 0.42f), r,
                new float[] { 0.45f, 1f },
                new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 120) }));
        g2.fillRect(0, 0, w, h);
    }

    // ------------------------------------------------------------- Legende

    private void paintLegend(Graphics2D g2, int w, int h) {
        if (categories.isEmpty()) {
            return;
        }
        Font f = FTheme.getInstance().getFont(com.dan.fstyle.FFontRole.CAPTION);
        if (f == null) {
            f = new Font("Segoe UI", Font.PLAIN, 11);
        }
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();

        int pad = 10;
        int lineH = fm.getHeight() + 3;
        int rows = categories.size() + 5;

        int boxW = 0;
        for (int i = 0; i < categories.size(); i++) {
            boxW = Math.max(boxW, fm.stringWidth(categories.get(i)));
        }
        boxW = Math.max(boxW, fm.stringWidth("Ausreißer 000 (0 %)")) + 34;
        int boxH = rows * lineH + pad * 2 + 2;

        int x = pad;
        int y = h - boxH - pad;

        paintGlassPanel(g2, x, y, boxW, boxH, 0.86f * fadeIn);

        int ty = y + pad + fm.getAscent();
        g2.setColor(FColors.withAlpha(new Color(0xE6, 0xF2, 0xFA), 0.92f * fadeIn));
        g2.drawString("Kategorie", x + pad, ty);
        ty += lineH;

        for (int i = 0; i < categories.size(); i++) {
            g2.setColor(FColors.withAlpha(colorForCategory(i), fadeIn));
            g2.fill(new Ellipse2D.Float(x + pad, ty - fm.getAscent() + 2, 8, 8));
            g2.setColor(FColors.withAlpha(new Color(0xC2, 0xD4, 0xE2), 0.9f * fadeIn));
            g2.drawString(categories.get(i), x + pad + 14, ty);
            ty += lineH;
        }

        ty += 4;
        g2.setColor(FColors.withAlpha(new Color(0xE6, 0xF2, 0xFA), 0.92f * fadeIn));
        g2.drawString("Datenqualität", x + pad, ty);
        ty += lineH;

        int total = Math.max(1, boids.size());
        FShoalQuality[] qs = FShoalQuality.values();
        for (int i = 0; i < qs.length; i++) {
            int count = countQuality(qs[i]);
            g2.setColor(FColors.withAlpha(qs[i].signalColor, fadeIn));
            g2.fill(new Ellipse2D.Float(x + pad, ty - fm.getAscent() + 2, 8, 8));
            g2.setColor(FColors.withAlpha(new Color(0xC2, 0xD4, 0xE2), 0.9f * fadeIn));
            g2.drawString(qs[i].displayName + "  " + count + " (" + Math.round(count * 100f / total) + " %)",
                    x + pad + 14, ty);
            ty += lineH;
        }
    }

    private int countQuality(FShoalQuality q) {
        int c = 0;
        for (int i = 0; i < boids.size(); i++) {
            if (boids.get(i).quality == q) {
                c++;
            }
        }
        return c;
    }

    // ------------------------------------------------------------- Detailkarte

    private void paintDetailCard(Graphics2D g2, int w, int h) {
        if (overlayProgress < 0.01f || selectedBoid == null) {
            return;
        }
        FBoid b = selectedBoid;
        FShoalDataPoint p = b.point;

        Font head = FTheme.getInstance().getFont(com.dan.fstyle.FFontRole.TITLE);
        Font body = FTheme.getInstance().getFont(com.dan.fstyle.FFontRole.BODY);
        if (head == null) head = new Font("Segoe UI", Font.BOLD, 13);
        if (body == null) body = new Font("Segoe UI", Font.PLAIN, 12);

        List<String[]> lines = new ArrayList<String[]>();
        lines.add(new String[] { "Kategorie", p.getCategory() });
        lines.add(new String[] { "Wert", trimNumber(p.getValue()) });
        lines.add(new String[] { "Abweichung", String.format("%.2f σ", Math.abs(b.robustZ)) });
        lines.add(new String[] { "Qualität", b.quality.displayName });
        for (Map.Entry<String, String> e : p.getDetails().entrySet()) {
            lines.add(new String[] { e.getKey(), e.getValue() });
        }

        g2.setFont(body);
        FontMetrics fmB = g2.getFontMetrics();
        g2.setFont(head);
        FontMetrics fmH = g2.getFontMetrics();

        int pad = 12;
        int lineH = fmB.getHeight() + 2;
        int keyW = 0;
        int valW = 0;
        for (int i = 0; i < lines.size(); i++) {
            keyW = Math.max(keyW, fmB.stringWidth(lines.get(i)[0]));
            valW = Math.max(valW, fmB.stringWidth(lines.get(i)[1]));
        }
        String title = p.getLabel().isEmpty() ? p.getId() : p.getLabel();
        int cardW = Math.max(fmH.stringWidth(title) + 26, keyW + valW + 24) + pad * 2;
        int cardH = pad * 2 + fmH.getHeight() + 6 + lines.size() * lineH;

        float ax = b.screenValid ? b.screenX : w * 0.5f;
        float ay = b.screenValid ? b.screenY : h * 0.5f;
        int cx = Math.round(clamp(ax + 22, 8, Math.max(8, w - cardW - 8)));
        int cy = Math.round(clamp(ay - cardH * 0.5f, 8, Math.max(8, h - cardH - 8)));

        float a = clamp(overlayProgress, 0f, 1f);

        // Verbindungslinie Fisch -> Karte
        if (b.screenValid) {
            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(FColors.withAlpha(b.color, 0.55f * a));
            g2.drawLine(Math.round(ax), Math.round(ay), cx, Math.round(cy + cardH * 0.5f));
            float r = clamp(b.screenRadius * 1.20f + 4f, 8f, 32f);
            g2.setStroke(new BasicStroke(1.8f));
            g2.setColor(FColors.withAlpha(Color.WHITE, 0.8f * a));
            g2.draw(new Ellipse2D.Float(ax - r, ay - r, r * 2, r * 2));
        }

        paintGlassPanel(g2, cx, cy, cardW, cardH, a);

        // Akzentstreifen in Kategoriefarbe
        g2.setColor(FColors.withAlpha(b.color, 0.95f * a));
        g2.fill(new RoundRectangle2D.Float(cx + 1, cy + 6, 3.5f, cardH - 12, 3, 3));

        int ty = cy + pad + fmH.getAscent();
        g2.setFont(head);
        g2.setColor(FColors.withAlpha(new Color(0xEF, 0xF6, 0xFC), a));
        g2.drawString(title, cx + pad + 8, ty);
        ty += 8;

        g2.setFont(body);
        for (int i = 0; i < lines.size(); i++) {
            ty += lineH;
            g2.setColor(FColors.withAlpha(new Color(0x93, 0xA7, 0xB8), a));
            g2.drawString(lines.get(i)[0], cx + pad + 8, ty);
            g2.setColor(FColors.withAlpha(new Color(0xDD, 0xE9, 0xF3), a));
            int vx = cx + cardW - pad - fmB.stringWidth(lines.get(i)[1]);
            g2.drawString(lines.get(i)[1], vx, ty);
        }
    }

    private static String trimNumber(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.valueOf((long) Math.rint(v));
        }
        return String.format("%.2f", v);
    }

    /** Glaspanel im F-Stil: Schatten, Glask&ouml;rper, Rim, Shine. */
    private void paintGlassPanel(Graphics2D g2, int x, int y, int w, int h, float alpha) {
        float a = clamp(alpha, 0f, 1f);
        if (a <= 0f) {
            return;
        }
        FTheme t = FTheme.getInstance();
        int arc = 14;

        g2.setColor(FColors.withAlpha(t.getShadow() == null ? new Color(0, 0, 0, 110) : t.getShadow(), 0.45f * a));
        g2.fill(new RoundRectangle2D.Float(x + 2, y + 3, w, h, arc, arc));

        g2.setColor(FColors.withAlpha(new Color(0x14, 0x1C, 0x26), 0.90f * a));
        g2.fill(new RoundRectangle2D.Float(x, y, w, h, arc, arc));

        g2.setPaint(new GradientPaint(x, y, FColors.withAlpha(Color.WHITE, 0.10f * a),
                x, y + h * 0.55f, FColors.withAlpha(Color.WHITE, 0f)));
        g2.fill(new RoundRectangle2D.Float(x, y, w, h * 0.55f, arc, arc));

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(new Color(0x8C, 0xC8, 0xFF), 0.42f * a));
        g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, arc, arc));
    }

    // ================================================================= Interaktion

    private void handleClick(int mx, int my) {
        FBoid best = null;
        float bestD2 = Float.MAX_VALUE;
        for (int i = 0; i < boids.size(); i++) {
            FBoid b = boids.get(i);
            if (!b.screenValid) {
                continue;
            }
            float dx = b.screenX - mx;
            float dy = b.screenY - my;
            float d2 = dx * dx + dy * dy;
            float radius = Math.max(11f, b.screenRadius * 1.25f);
            if (d2 < radius * radius && d2 < bestD2) {
                bestD2 = d2;
                best = b;
            }
        }
        setSelectedBoid(best);
    }

    /** Der aktuell eingefrorene Fisch, oder {@code null}. */
    public FBoid getSelectedBoid() {
        return selectedBoid;
    }

    /** Friert einen Fisch ein (bzw. gibt die Auswahl mit {@code null} wieder frei). */
    public void setSelectedBoid(FBoid b) {
        if (selectedBoid == b) {
            return;
        }
        if (selectedBoid != null) {
            selectedBoid.frozen = false;
        }
        selectedBoid = b;
        if (selectedBoid != null) {
            selectedBoid.frozen = true;
            fireFishSelected(selectedBoid);
        } else {
            fireSelectionCleared();
        }
        ensureRunning();
        repaint();
    }

    public void addShoalListener(FShoalListener l) {
        listenerList.add(FShoalListener.class, l);
    }

    public void removeShoalListener(FShoalListener l) {
        listenerList.remove(FShoalListener.class, l);
    }

    private void fireFishSelected(FBoid b) {
        FShoalListener[] ls = listenerList.getListeners(FShoalListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].fishSelected(this, b);
        }
    }

    private void fireSelectionCleared() {
        FShoalListener[] ls = listenerList.getListeners(FShoalListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].selectionCleared(this);
        }
    }

    // ================================================================= Properties

    public FShoalBehavior getBehavior() {
        return behavior;
    }

    /** Wendet ein Verhaltens-Preset an; Kategorie-/Qualit&auml;tsparameter bleiben erhalten. */
    public void setBehavior(FShoalBehavior b) {
        if (b == null) {
            return;
        }
        this.behavior = b;
        b.applyTo(rules);
        ensureRunning();
        repaint();
    }

    public FBoidRules getRules() {
        return rules;
    }

    public void setRules(FBoidRules r) {
        this.rules = (r == null) ? FShoalBehavior.SCHOOLING.toRules() : r;
        ensureRunning();
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean b) {
        this.animated = b;
        if (b) {
            ensureRunning();
        } else {
            timer.stop();
        }
        repaint();
    }

    public float getRenderScale() {
        return renderScale;
    }

    /** Aufl&ouml;sung des 3D-Puffers (0.35 .. 1.0). Kleiner = schneller. */
    public void setRenderScale(float v) {
        this.renderScale = clamp(v, 0.35f, 1f);
        frameBuffer = null;
        repaint();
    }

    public int getMeshStacks() { return meshStacks; }

    public void setMeshStacks(int v) {
        this.meshStacks = Math.max(3, v);
        tailFrames = null;
        repaint();
    }

    public int getMeshSlices() { return meshSlices; }

    public void setMeshSlices(int v) {
        this.meshSlices = Math.max(3, v);
        tailFrames = null;
        repaint();
    }

    public float getVolumeHalfWidth() { return volumeHalfWidth; }
    public void setVolumeHalfWidth(float v) { volumeHalfWidth = Math.max(1f, v); repaint(); }

    public float getVolumeHalfHeight() { return volumeHalfHeight; }
    public void setVolumeHalfHeight(float v) { volumeHalfHeight = Math.max(1f, v); repaint(); }

    public float getVolumeHalfDepth() { return volumeHalfDepth; }
    public void setVolumeHalfDepth(float v) { volumeHalfDepth = Math.max(1f, v); repaint(); }

    public float getCameraYaw() { return cameraYaw; }
    public void setCameraYaw(float v) { cameraYaw = v; repaint(); }

    public float getCameraPitch() { return cameraPitch; }
    public void setCameraPitch(float v) { cameraPitch = clamp(v, -1.35f, 1.35f); repaint(); }

    public float getCameraDistance() { return cameraDistance; }

    public void setCameraDistance(float v) {
        cameraDistance = clamp(v, minCameraDistance, maxCameraDistance);
        repaint();
    }

    public float getMinCameraDistance() { return minCameraDistance; }
    public void setMinCameraDistance(float v) { minCameraDistance = Math.max(0.5f, v); }

    public float getMaxCameraDistance() { return maxCameraDistance; }
    public void setMaxCameraDistance(float v) { maxCameraDistance = Math.max(minCameraDistance, v); }

    public Color getWaterSurfaceColor() { return waterSurfaceColor; }
    public void setWaterSurfaceColor(Color c) { if (c != null) { waterSurfaceColor = c; repaint(); } }

    public Color getWaterDeepColor() { return waterDeepColor; }
    public void setWaterDeepColor(Color c) { if (c != null) { waterDeepColor = c; repaint(); } }

    public Color getFogColor() { return fogColor; }
    public void setFogColor(Color c) { if (c != null) { fogColor = c; repaint(); } }

    public float getFogDensity() { return fogDensity; }
    public void setFogDensity(float v) { fogDensity = clamp(v, 0f, 1f); repaint(); }

    public Color getGodrayColor() { return godrayColor; }
    public void setGodrayColor(Color c) { if (c != null) { godrayColor = c; repaint(); } }

    public int getGodrayCount() { return godrayCount; }
    public void setGodrayCount(int v) { godrayCount = Math.max(0, v); repaint(); }

    public float getGodrayAlpha() { return godrayAlpha; }
    public void setGodrayAlpha(float v) { godrayAlpha = clamp(v, 0f, 1f); repaint(); }

    public float getGodrayTilt() { return godrayTilt; }
    public void setGodrayTilt(float v) { godrayTilt = clamp(v, -1f, 1f); repaint(); }

    public boolean isShowGodrays() { return showGodrays; }
    public void setShowGodrays(boolean b) { showGodrays = b; repaint(); }

    public int getParticleCount() { return particleCount; }

    public void setParticleCount(int v) {
        particleCount = Math.max(0, v);
        rebuildParticles();
        repaint();
    }

    public Color getParticleColor() { return particleColor; }
    public void setParticleColor(Color c) { if (c != null) { particleColor = c; repaint(); } }

    public boolean isShowParticles() { return showParticles; }
    public void setShowParticles(boolean b) { showParticles = b; repaint(); }

    public Color getAmbientColor() { return ambientColor; }
    public void setAmbientColor(Color c) { if (c != null) { ambientColor = c; repaint(); } }

    public float getAmbientIntensity() { return ambientIntensity; }
    public void setAmbientIntensity(float v) { ambientIntensity = Math.max(0f, v); repaint(); }

    public Color getKeyLightColor() { return keyLightColor; }
    public void setKeyLightColor(Color c) { if (c != null) { keyLightColor = c; repaint(); } }

    public float getKeyLightIntensity() { return keyLightIntensity; }
    public void setKeyLightIntensity(float v) { keyLightIntensity = Math.max(0f, v); repaint(); }

    public float getMinFishScale() { return minFishScale; }
    public void setMinFishScale(float v) { minFishScale = Math.max(0.05f, v); rebuildShoal(); repaint(); }

    public float getMaxFishScale() { return maxFishScale; }
    public void setMaxFishScale(float v) { maxFishScale = Math.max(minFishScale, v); rebuildShoal(); repaint(); }

    public float getFishShininess() { return fishShininess; }
    public void setFishShininess(float v) { fishShininess = Math.max(1f, v); repaint(); }

    public Color[] getCategoryColors() { return categoryColors; }

    public void setCategoryColors(Color[] c) {
        if (c != null && c.length > 0) {
            categoryColors = c;
            for (int i = 0; i < boids.size(); i++) {
                FBoid b = boids.get(i);
                b.color = colorForCategory(b.categoryIndex);
            }
            repaint();
        }
    }

    public boolean isShowLegend() { return showLegend; }
    public void setShowLegend(boolean b) { showLegend = b; repaint(); }

    public boolean isHighlightOutliers() { return highlightOutliers; }
    public void setHighlightOutliers(boolean b) { highlightOutliers = b; repaint(); }

    /** Nur-lesend: die Laufzeit-Agenten des Schwarms. */
    public List<FBoid> getBoids() {
        return java.util.Collections.unmodifiableList(boids);
    }

    /** Nur-lesend: die Kategorien in Auftrittsreihenfolge. */
    public List<String> getCategories() {
        return java.util.Collections.unmodifiableList(categories);
    }

    // ================================================================= Hilfen

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /**
     * H&uuml;llt einen {@link PhongShader} und blendet das Ergebnis mit zunehmender
     * Kameradistanz in die Nebelfarbe &mdash; das ist die Tiefenwirkung des Wassers.
     * Alle Overloads werden explizit weitergereicht, damit Texturen, Normal-Maps und
     * Mipmap-Ableitungen nicht verloren gehen.
     */
    private static final class UnderwaterShader implements Rasterizer.FragmentShader {

        private final PhongShader inner;
        private final Vec3 camera;
        private final int fogR, fogG, fogB;
        private final float density;

        UnderwaterShader(PhongShader inner, Vec3 camera, Color fog, float density) {
            this.inner = inner;
            this.camera = camera;
            this.fogR = fog.getRed();
            this.fogG = fog.getGreen();
            this.fogB = fog.getBlue();
            // 0..1 auf einen brauchbaren Extinktionskoeffizienten abbilden
            this.density = density * 0.055f;
        }

        private int fog(int argb, Vec3 worldPos) {
            if (density <= 0f) {
                return argb;
            }
            float d = camera.sub(worldPos).length();
            float f = 1f - (float) Math.exp(-density * d);
            if (f <= 0f) {
                return argb;
            }
            if (f > 1f) {
                f = 1f;
            }
            int a = (argb >>> 24) & 0xFF;
            int r = (argb >> 16) & 0xFF;
            int g = (argb >> 8) & 0xFF;
            int b = argb & 0xFF;
            r = Math.round(r + (fogR - r) * f);
            g = Math.round(g + (fogG - g) * f);
            b = Math.round(b + (fogB - b) * f);
            return (a << 24) | (r << 16) | (g << 8) | b;
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal) {
            return fog(inner.shade(worldPos, worldNormal), worldPos);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
            return fog(inner.shade(worldPos, worldNormal, uv), worldPos);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent) {
            return fog(inner.shade(worldPos, worldNormal, uv, worldTangent), worldPos);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent, Vec2 uvDx, Vec2 uvDy) {
            return fog(inner.shade(worldPos, worldNormal, uv, worldTangent, uvDx, uvDy), worldPos);
        }
    }
}
