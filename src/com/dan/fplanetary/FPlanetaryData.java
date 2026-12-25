package com.dan.fplanetary;

import com.dan.fstyle.FColors;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;
import com.dan.rayphong.texture.Texture;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Planetensystem-Dashboard mit echtem Phong-Rendering: jeder KPI ist eine geschattete Kugel
 * auf einer physikalisch korrekten Keplerbahn um ein zentrales Gestirn.
 *
 * <p><b>Das Material erzählt die Geschichte.</b> Die Zielerreichung eines KPI (0..1) steuert
 * den Glanzexponenten — von staubig-matt bis spiegelnd lackiert (siehe {@link FMaterialFinish}
 * und {@link FPlanetaryStyler}). Das Gewicht steuert den Kugelradius, die Kategorie die Farbe.
 * Die Sonne wirft echte Schatten zwischen den Planeten ({@link FSphereShadowSource}).</p>
 *
 * <p>Rendering läuft komplett in Software über {@link Rasterizer} in ein {@link BufferedImage}
 * (skalierbar über {@link #setRenderScale(float)}), Overlays — Bahnlinien, Labels, Tooltip,
 * Legende — werden im Glas-Look darüber gemalt. Ein einziger 16 ms-Timer treibt Simulation,
 * Hover- und Selektions-Easing.</p>
 *
 * <p>Interaktion: Ziehen orbitiert die Kamera, Mausrad zoomt, Hover zeigt das Tooltip-Overlay,
 * Klick feuert {@link FPlanetSelectionListener}.</p>
 */
public class FPlanetaryData extends JPanel {

    private static final long serialVersionUID = 1L;

    // --- Daten -----------------------------------------------------------------

    private FPlanetaryModel model;
    private FPlanetaryStyler styler = new FPlanetaryStyler();
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            sceneDirty = true;
            ensureRunning();
            repaint();
        }
    };

    // --- Simulation ------------------------------------------------------------

    private boolean animated = true;
    private double simulationTime = 0d;
    private float timeScale = 0.55f; // Simulationszeit-Einheiten pro Sekunde

    // --- Kamera ----------------------------------------------------------------

    private float cameraDistance = 0f; // <=0 => automatisch aus der äußersten Bahn
    private float cameraYaw = 0.55f;
    private float cameraPitch = 0.42f;
    private float fieldOfView = 42f;
    private boolean cameraInteractive = true;

    // --- Licht -----------------------------------------------------------------

    private float sunIntensity = 1.55f;
    private Color ambientColor = new Color(0x6E, 0x8A, 0xA8);
    private float ambientIntensity = 0.32f;
    private boolean shadowsEnabled = true;
    private float shadowSoftness = 0.10f;
    private float fillLightIntensity = 0.38f;
    private Color fillLightColor = new Color(0x9C, 0xC4, 0xE0);
    private float sunBloom = 1.0f;

    // --- Darstellung -----------------------------------------------------------

    private float renderScale = 0.8f;
    private boolean texturesEnabled = true;
    private boolean showOrbits = true;
    private boolean showLabels = true;
    private boolean showLegend = true;
    private boolean showStarfield = true;
    private boolean showTooltip = true;
    private Color backgroundTop = new Color(0x0B, 0x11, 0x18);
    private Color backgroundBottom = new Color(0x05, 0x08, 0x0C);
    private Color orbitColor = new Color(0x4E, 0xD9, 0xD2);
    private float orbitAlpha = 0.30f;
    private Color labelColor = new Color(0xDA, 0xE6, 0xEE);
    private Color glassRim = new Color(0x5A, 0xD6, 0xCE);
    private int cornerArc = 16;

    // --- Interaktion / Animation -----------------------------------------------

    private int hoverIndex = -1;
    private int selectedIndex = -1;
    private float hoverProgress = 0f;
    private float hoverTarget = 0f;
    private float selectProgress = 0f;
    private float selectTarget = 0f;
    private float animationSpeed = 0.22f;

    private Timer timer;
    private int dragLastX;
    private int dragLastY;
    private boolean dragging;
    private int mouseX = -1;
    private int mouseY = -1;

    private final List<FPlanetSelectionListener> selectionListeners =
            new ArrayList<FPlanetSelectionListener>();

    // --- Render-Caches ---------------------------------------------------------

    private transient BufferedImage frameBuffer;
    private transient float[] zBuffer;
    private transient Mesh sphereMesh;
    private transient int sphereMeshStacks = -1;
    private transient boolean sceneDirty = true;
    private transient PhongMaterial[] materials = new PhongMaterial[0];
    private transient Texture[] textures = new Texture[0];
    private transient float[] planetRadii = new float[0];
    private transient float[] orbitAxes = new float[0];
    private transient Vec3[] planetPositions = new Vec3[0];
    private transient float[] screenX = new float[0];
    private transient float[] screenY = new float[0];
    private transient float[] screenR = new float[0];
    private transient boolean[] screenVisible = new boolean[0];
    private transient boolean[] occludedBySun = new boolean[0];
    private transient int[] starSeeds;
    private transient float sunScreenX;
    private transient float sunScreenY;
    private transient float sunScreenR = 20f;
    private transient boolean sunScreenVisible;

    // ==========================================================================
    // Konstruktion
    // ==========================================================================

    public FPlanetaryData() {
        setOpaque(false);
        setPreferredSize(new Dimension(720, 460));
        setBackground(backgroundBottom);
        setModel(createSampleModel());
        installInput();
        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
        ensureRunning();
    }

    private static FPlanetaryModel createSampleModel() {
        DefaultFPlanetaryModel m = new DefaultFPlanetaryModel();
        m.setCenterName("Gesamtscore");
        String[] names = {"Umsatz", "Marge", "Retention", "NPS", "Time-to-Market", "Qualität"};
        double[] values = {0.94d, 0.71d, 0.52d, 0.33d, 0.86d, 0.16d};
        double[] weights = {1.0d, 0.75d, 0.6d, 0.45d, 0.55d, 0.7d};
        for (int i = 0; i < names.length; i++) {
            FPlanetKPI k = new FPlanetKPI(names[i], values[i], weights[i], null);
            k.setUnit("%");
            k.setRawValue(Math.round(values[i] * 1000d) / 10d);
            k.setTargetValue(100d);
            k.setEccentricity(0.05d + 0.04d * i);
            k.setInclination(Math.toRadians(-9d + 4.0d * i));
            k.setAscendingNode(i * 0.9d);
            k.setMeanAnomalyEpoch(i * 1.7d);
            m.add(k);
        }
        return m;
    }

    private void installInput() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragLastX = e.getX();
                dragLastY = e.getY();
                dragging = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!cameraInteractive) {
                    return;
                }
                dragging = true;
                int dx = e.getX() - dragLastX;
                int dy = e.getY() - dragLastY;
                dragLastX = e.getX();
                dragLastY = e.getY();
                cameraYaw += dx * 0.008f;
                cameraPitch += dy * 0.006f;
                float lim = 1.45f;
                if (cameraPitch > lim) {
                    cameraPitch = lim;
                } else if (cameraPitch < -lim) {
                    cameraPitch = -lim;
                }
                ensureRunning();
                repaint();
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
                setHoverIndex(-1);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    dragging = false;
                    return;
                }
                int hit = pickAt(e.getX(), e.getY());
                setSelectedIndex(hit == selectedIndex ? -1 : hit);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (!cameraInteractive) {
                    return;
                }
                float d = effectiveCameraDistance();
                d *= (float) Math.pow(1.12d, e.getPreciseWheelRotation());
                float min = 2f;
                float max = 300f;
                cameraDistance = d < min ? min : (d > max ? max : d);
                ensureRunning();
                repaint();
            }
        });
    }

    // ==========================================================================
    // Animation (ein Timer für alles)
    // ==========================================================================

    private void tick() {
        boolean busy = false;

        if (animated) {
            simulationTime += timeScale * 0.016d;
            busy = true;
        }

        if (Math.abs(hoverTarget - hoverProgress) > 0.004f) {
            hoverProgress += (hoverTarget - hoverProgress) * animationSpeed;
            busy = true;
        } else {
            hoverProgress = hoverTarget;
        }

        if (Math.abs(selectTarget - selectProgress) > 0.004f) {
            selectProgress += (selectTarget - selectProgress) * animationSpeed;
            busy = true;
        } else {
            selectProgress = selectTarget;
        }

        repaint();
        if (!busy) {
            stopIfIdle();
        }
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    private void stopIfIdle() {
        if (timer != null && timer.isRunning() && !animated
                && hoverProgress == hoverTarget && selectProgress == selectTarget) {
            timer.stop();
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    // ==========================================================================
    // Szenen-Aufbau
    // ==========================================================================

    private void rebuildSceneIfNeeded() {
        int n = model == null ? 0 : model.getPlanetCount();

        if (sphereMesh == null || sphereMeshStacks != styler.sphereStacks) {
            int stacks = Math.max(6, styler.sphereStacks);
            sphereMesh = MeshFactory.sphere(1f, stacks, stacks * 2);
            sphereMeshStacks = styler.sphereStacks;
        }

        if (!sceneDirty && materials.length == n) {
            return;
        }

        materials = new PhongMaterial[n];
        textures = new Texture[n];
        planetRadii = new float[n];
        orbitAxes = new float[n];
        planetPositions = new Vec3[n];
        screenX = new float[n];
        screenY = new float[n];
        screenR = new float[n];
        screenVisible = new boolean[n];
        occludedBySun = new boolean[n];

        for (int i = 0; i < n; i++) {
            FPlanetKPI k = model.getPlanet(i);
            textures[i] = texturesEnabled ? FPlanetTextureFactory.planetTexture(k) : null;
            materials[i] = styler.materialFor(k, i, textures[i]);
            planetRadii[i] = styler.radiusFor(k);
            orbitAxes[i] = styler.orbitRadiusFor(k, i);
        }
        sceneDirty = false;
    }

    private float effectiveCameraDistance() {
        if (cameraDistance > 0f) {
            return cameraDistance;
        }
        float outer = 6f;
        for (int i = 0; i < orbitAxes.length; i++) {
            float a = orbitAxes[i] * 1.25f;
            if (a > outer) {
                outer = a;
            }
        }
        return outer * 2.15f;
    }

    private Vec3 cameraPosition() {
        float d = effectiveCameraDistance();
        float cp = (float) Math.cos(cameraPitch);
        return new Vec3(
                (float) (d * cp * Math.sin(cameraYaw)),
                (float) (d * Math.sin(cameraPitch)),
                (float) (d * cp * Math.cos(cameraYaw)));
    }

    private void updatePositions() {
        for (int i = 0; i < planetPositions.length; i++) {
            planetPositions[i] = FOrbitSolver.positionAt(model.getPlanet(i), orbitAxes[i], simulationTime);
        }
    }

    // ==========================================================================
    // Painting
    // ==========================================================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        rebuildSceneIfNeeded();
        updatePositions();

        int rw = Math.max(16, Math.round(w * clamp(renderScale, 0.25f, 1f)));
        int rh = Math.max(16, Math.round(h * clamp(renderScale, 0.25f, 1f)));
        ensureBuffers(rw, rh);

        Vec3 camPos = cameraPosition();
        Mat4 view = Mat4.lookAt(camPos, Vec3.ZERO, new Vec3(0, 1, 0));
        Mat4 proj = Mat4.perspective((float) Math.toRadians(fieldOfView),
                rw / (float) rh, 0.15f, 900f);

        paintBackdrop(rw, rh);
        if (showOrbits) {
            paintOrbits(view, proj, rw, rh);
        }
        renderScene(view, proj, camPos, rw, rh);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Shape clip = new RoundRectangle2D.Float(0, 0, w, h, cornerArc, cornerArc);
            Shape oldClip = g2.getClip();
            g2.clip(clip);
            g2.drawImage(frameBuffer, 0, 0, w, h, null);

            computeScreenProjection(view, proj, w, h);
            if (sunBloom > 0.01f) {
                paintSunBloom(g2, w, h);
            }
            if (showLabels) {
                paintLabels(g2, w, h);
            }
            if (showLegend) {
                paintLegend(g2, w, h);
            }
            if (showTooltip) {
                paintTooltip(g2, w, h);
            }

            g2.setClip(oldClip);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(FColors.withAlpha(glassRim, 70));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, cornerArc, cornerArc));
        } finally {
            g2.dispose();
        }
    }

    private void ensureBuffers(int rw, int rh) {
        if (frameBuffer == null || frameBuffer.getWidth() != rw || frameBuffer.getHeight() != rh) {
            frameBuffer = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_RGB);
            zBuffer = new float[rw * rh];
        }
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);
    }

    private void paintBackdrop(int rw, int rh) {
        Graphics2D bg = frameBuffer.createGraphics();
        try {
            bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            bg.setPaint(new GradientPaint(0, 0, backgroundTop, 0, rh, backgroundBottom));
            bg.fillRect(0, 0, rw, rh);

            if (showStarfield) {
                if (starSeeds == null || starSeeds.length == 0) {
                    starSeeds = new int[260];
                    for (int i = 0; i < starSeeds.length; i++) {
                        starSeeds[i] = i * 0x9E3779B1 + 12345;
                    }
                }
                for (int i = 0; i < starSeeds.length; i++) {
                    int s = starSeeds[i];
                    float fx = frac(s * 0.0001357f);
                    float fy = frac(s * 0.0007913f + 0.37f);
                    float fa = frac(s * 0.0003331f + 0.11f);
                    int x = (int) (fx * rw);
                    int y = (int) (fy * rh);
                    int alpha = 22 + (int) (fa * 120f);
                    bg.setColor(new Color(200, 226, 240, alpha));
                    int size = fa > 0.86f ? 2 : 1;
                    bg.fillRect(x, y, size, size);
                }
            }

            // Sonnen-Halo im Zentrum (2D-Glow, damit die Punktlichtquelle sichtbar "brennt")
            double cv = model == null ? 0.5d : model.getCenterValue();
            Color sun = styler.sunColorFor(cv);
            float cx = rw * 0.5f;
            float cy = rh * 0.5f;
            float rad = Math.max(rw, rh) * 0.34f;
            bg.setPaint(new RadialGradientPaint(cx, cy, rad,
                    new float[]{0f, 0.28f, 1f},
                    new Color[]{FColors.withAlpha(sun, 120),
                                FColors.withAlpha(sun, 42),
                                FColors.withAlpha(sun, 0)}));
            bg.fillRect(0, 0, rw, rh);
        } finally {
            bg.dispose();
        }
    }

    private void paintOrbits(Mat4 view, Mat4 proj, int rw, int rh) {
        Graphics2D og = frameBuffer.createGraphics();
        try {
            og.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Mat4 vp = proj.multiply(view);
            int n = orbitAxes.length;
            for (int i = 0; i < n; i++) {
                Vec3[] pts = FOrbitSolver.orbitPolyline(model.getPlanet(i), orbitAxes[i], 128);
                Path2D.Float path = new Path2D.Float();
                boolean started = false;
                boolean broke = false;
                for (int p = 0; p <= pts.length; p++) {
                    Vec3 wp = pts[p % pts.length];
                    Vec4 clip = vp.transform(wp, 1f);
                    if (clip.w <= 0.05f) {
                        broke = true;
                        started = false;
                        continue;
                    }
                    float sx = (clip.x / clip.w * 0.5f + 0.5f) * rw;
                    float sy = (1f - (clip.y / clip.w * 0.5f + 0.5f)) * rh;
                    if (!started) {
                        path.moveTo(sx, sy);
                        started = true;
                    } else {
                        path.lineTo(sx, sy);
                    }
                }
                if (broke && !started) {
                    continue;
                }

                boolean highlighted = (i == hoverIndex) || (i == selectedIndex);
                Color base = model.getPlanet(i).getColor() != null
                        ? styler.colorFor(model.getPlanet(i), i) : orbitColor;
                int alpha = (int) (255 * clamp(orbitAlpha, 0f, 1f));
                if (highlighted) {
                    alpha = Math.min(255, alpha + 130);
                }
                og.setStroke(new BasicStroke(highlighted ? 1.8f : 1.0f));
                og.setColor(FColors.withAlpha(base, alpha));
                og.draw(path);
            }
        } finally {
            og.dispose();
        }
    }

    private void renderScene(Mat4 view, Mat4 proj, Vec3 camPos, int rw, int rh) {
        int n = planetPositions.length;

        double cv = model == null ? 0.5d : model.getCenterValue();
        Color sunColor = styler.sunColorFor(cv);

        // Abstandsdämpfung auf die Szenengröße normieren: bei mittlerem Bahnradius ist
        // die Dämpfung exakt 1, damit innere und äußere Planeten beide korrekt belichtet
        // sind — unabhängig von den Styler-Abständen.
        float meanOrbit = 1f;
        if (n > 0) {
            float sum = 0f;
            for (int i = 0; i < n; i++) {
                sum += orbitAxes[i];
            }
            meanOrbit = Math.max(0.5f, sum / n);
        }
        float linear = 0.55f / meanOrbit;

        List<PointLight> lights = new ArrayList<PointLight>(2);
        lights.add(new PointLight(Vec3.ZERO, sunColor, sunIntensity, 0.45f, linear, 0f));

        // Kamera-Fülllicht: hebt die Nachtseite gerade so weit an, dass Farbe und —
        // wichtiger — der Glanzpunkt des Materials lesbar bleiben. Wirft keinen Schatten,
        // damit die Sonne die einzige Schattenquelle bleibt.
        boolean useFill = fillLightIntensity > 0.001f;
        if (useFill) {
            lights.add(new PointLight(camPos, fillLightColor, fillLightIntensity, 1f, 0f, 0f));
        }

        List<ShadowSource> shadows = null;
        if (shadowsEnabled && n > 0) {
            float[] radii = new float[n];
            for (int i = 0; i < n; i++) {
                radii[i] = planetRadii[i] * hoverScale(i);
            }
            shadows = new ArrayList<ShadowSource>(2);
            shadows.add(new FSphereShadowSource(Vec3.ZERO, planetPositions, radii, shadowSoftness));
            if (useFill) {
                shadows.add(null); // Fülllicht wirft bewusst keinen Schatten
            }
        }

        // Zentralgestirn: emissiv (Ambient = Weiß bei voller Intensität), wirft selbst
        // keinen Schatten und empfängt keinen.
        float sunRadius = Math.max(0.8f, styler.maxRadius * 1.55f);
        PhongMaterial sunMat = styler.sunMaterialFor(cv);
        PhongShader sunShader = new PhongShader(sunMat, camPos, lights, null, Color.WHITE, 1.0f);
        Rasterizer.render(sphereMesh, Mat4.scale(sunRadius, sunRadius, sunRadius),
                view, proj, frameBuffer, zBuffer, sunShader);

        for (int i = 0; i < n; i++) {
            Vec3 p = planetPositions[i];
            float r = planetRadii[i] * hoverScale(i);
            Mat4 modelMat = Mat4.translation(p.x, p.y, p.z).multiply(Mat4.scale(r, r, r));

            PhongMaterial mat = materials[i];
            if (i == hoverIndex || i == selectedIndex) {
                mat = boostAmbient(mat, i == selectedIndex ? 0.22f : 0.12f);
            }
            PhongShader shader = new PhongShader(mat, camPos, lights, shadows,
                    ambientColor, ambientIntensity);
            Rasterizer.render(sphereMesh, modelMat, view, proj, frameBuffer, zBuffer, shader);
        }
    }

    private float hoverScale(int i) {
        float s = 1f;
        if (i == hoverIndex) {
            s += 0.14f * hoverProgress;
        }
        if (i == selectedIndex) {
            s += 0.10f * selectProgress;
        }
        return s;
    }

    private static PhongMaterial boostAmbient(PhongMaterial m, float extra) {
        return new PhongMaterial(m.baseColor, m.specularColor,
                m.ambientK + extra, m.diffuseK, m.specularK, m.shininess,
                m.diffuseMap, m.specularMap, m.normalMap, m.normalMapStrength,
                m.environmentMap, m.reflectivity, m.fresnelF0);
    }

    // ==========================================================================
    // Overlays
    // ==========================================================================

    private void computeScreenProjection(Mat4 view, Mat4 proj, int w, int h) {
        Mat4 vp = proj.multiply(view);
        Vec3 camPos = cameraPosition();

        // Sonne (Weltursprung) für den Bloom mitprojizieren
        Vec4 sunClip = vp.transform(Vec3.ZERO, 1f);
        if (sunClip.w > 0.05f) {
            sunScreenVisible = true;
            sunScreenX = (sunClip.x / sunClip.w * 0.5f + 0.5f) * w;
            sunScreenY = (1f - (sunClip.y / sunClip.w * 0.5f + 0.5f)) * h;
            float sunRadius = Math.max(0.8f, styler.maxRadius * 1.55f);
            Vec4 sunEdge = vp.transform(new Vec3(0, sunRadius, 0), 1f);
            if (sunEdge.w > 0.05f) {
                float ey = (1f - (sunEdge.y / sunEdge.w * 0.5f + 0.5f)) * h;
                sunScreenR = Math.abs(ey - sunScreenY);
            } else {
                sunScreenR = 20f;
            }
        } else {
            sunScreenVisible = false;
        }

        for (int i = 0; i < planetPositions.length; i++) {
            Vec3 p = planetPositions[i];
            Vec4 clip = vp.transform(p, 1f);
            if (clip.w <= 0.05f) {
                screenVisible[i] = false;
                occludedBySun[i] = false;
                continue;
            }
            screenVisible[i] = true;
            screenX[i] = (clip.x / clip.w * 0.5f + 0.5f) * w;
            screenY[i] = (1f - (clip.y / clip.w * 0.5f + 0.5f)) * h;

            // Bildschirmradius: Kugelrand quer zur Blickrichtung mitprojizieren
            float r = planetRadii[i] * hoverScale(i);
            Vec3 toCam = camPos.sub(p);
            Vec3 right = toCam.cross(new Vec3(0, 1, 0));
            if (right.length() < 1e-4f) {
                right = new Vec3(1, 0, 0);
            }
            right = right.normalize().scale(r);
            Vec4 edge = vp.transform(p.add(right), 1f);
            if (edge.w <= 0.05f) {
                screenR[i] = 6f;
            } else {
                float ex = (edge.x / edge.w * 0.5f + 0.5f) * w;
                float ey = (1f - (edge.y / edge.w * 0.5f + 0.5f)) * h;
                screenR[i] = (float) Math.sqrt((ex - screenX[i]) * (ex - screenX[i])
                        + (ey - screenY[i]) * (ey - screenY[i]));
            }

            // Verdeckung durch das Zentralgestirn: im Bildschirmraum innerhalb der
            // Sonnenscheibe UND weiter von der Kamera entfernt als diese.
            occludedBySun[i] = false;
            if (sunScreenVisible) {
                float ddx = screenX[i] - sunScreenX;
                float ddy = screenY[i] - sunScreenY;
                float screenDist = (float) Math.sqrt(ddx * ddx + ddy * ddy);
                if (screenDist < sunScreenR + screenR[i] * 0.35f
                        && toCam.length() > camPos.length()) {
                    occludedBySun[i] = true;
                }
            }
        }
    }

    /**
     * Additiver Glow um das Zentralgestirn. Wird im Bildschirmraum nach dem 3D-Pass gemalt,
     * damit die Sonne "brennt" statt als flache Scheibe zu wirken — der Software-Rasterizer
     * kennt keinen HDR-Overflow, den man sonst abgreifen könnte.
     */
    private void paintSunBloom(Graphics2D g2, int w, int h) {
        if (!sunScreenVisible) {
            return;
        }
        double cv = model == null ? 0.5d : model.getCenterValue();
        Color sun = styler.sunColorFor(cv);

        java.awt.Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                clamp(sunBloom, 0f, 1f)));

        float rad = Math.max(24f, sunScreenR * 4.2f);
        g2.setPaint(new RadialGradientPaint(sunScreenX, sunScreenY, rad,
                new float[]{0f, 0.16f, 0.42f, 1f},
                new Color[]{new Color(255, 255, 255, 205),
                            FColors.withAlpha(FColors.lighten(sun, 0.45f), 150),
                            FColors.withAlpha(sun, 52),
                            FColors.withAlpha(sun, 0)}));
        g2.fillOval((int) (sunScreenX - rad), (int) (sunScreenY - rad),
                (int) (rad * 2), (int) (rad * 2));

        g2.setComposite(old);
    }

    private void paintLabels(Graphics2D g2, int w, int h) {
        Font f = getFont() != null ? getFont().deriveFont(Font.PLAIN, 11f)
                : new Font("SansSerif", Font.PLAIN, 11);
        g2.setFont(f);
        for (int i = 0; i < planetPositions.length; i++) {
            if (!screenVisible[i]) {
                continue;
            }
            if (occludedBySun[i]) {
                continue; // Planet steht hinter dem Gestirn — Label wäre irreführend
            }
            FPlanetKPI k = model.getPlanet(i);
            String text = k.getName();
            int tw = g2.getFontMetrics().stringWidth(text);
            float lx = screenX[i] - tw / 2f;
            float ly = screenY[i] - screenR[i] - 7f;
            if (ly < 12f) {
                ly = screenY[i] + screenR[i] + 14f;
            }
            boolean hot = (i == hoverIndex || i == selectedIndex);

            // Dunkles Kissen hinter dem Text — sonst geht die Beschriftung im
            // Sonnen-Glow oder auf hellen Planeten verloren.
            int ascent = g2.getFontMetrics().getAscent();
            g2.setColor(new Color(0x06, 0x0A, 0x0F, hot ? 190 : 150));
            g2.fill(new RoundRectangle2D.Float(lx - 4f, ly - ascent - 1f,
                    tw + 8f, ascent + 5f, 7f, 7f));

            g2.setColor(hot ? styler.colorFor(k, i)
                    : FColors.withAlpha(labelColor, 215));
            g2.drawString(text, lx, ly);
        }
    }

    private void paintLegend(Graphics2D g2, int w, int h) {
        FMaterialFinish[] all = FMaterialFinish.values();
        int pad = 10;
        int rowH = 16;
        int headH = 22;
        int boxW = 158;
        int boxH = pad * 2 + headH + rowH * all.length;
        int x = pad;
        int y = h - boxH - pad;

        paintGlassPanel(g2, x, y, boxW, boxH);

        Font f = getFont() != null ? getFont().deriveFont(Font.PLAIN, 10.5f)
                : new Font("SansSerif", Font.PLAIN, 11);
        g2.setFont(f);
        g2.setColor(FColors.withAlpha(labelColor, 235));
        g2.drawString("Material = Zielerreichung", x + pad, y + pad + 10);

        for (int i = 0; i < all.length; i++) {
            FMaterialFinish fin = all[i];
            int ry = y + pad + headH + 8 + i * rowH;
            float t = i / (float) Math.max(1, all.length - 1);
            Color swatch = FColors.blend(new Color(0x6B, 0x1C, 0x2C), new Color(0x7F, 0xF2, 0xEA), t);
            g2.setColor(FColors.withAlpha(swatch, 90 + (int) (120 * t)));
            g2.fill(new Ellipse2D.Float(x + pad, ry - 7f, 9f, 9f));
            g2.setColor(new Color(255, 255, 255, 30 + (int) (190 * t)));
            g2.fill(new Ellipse2D.Float(x + pad + 2.2f, ry - 5.6f, 3.0f * t + 1.2f, 3.0f * t + 1.2f));
            g2.setColor(FColors.withAlpha(labelColor, 190));
            g2.drawString(fin.label, x + pad + 16, ry + 1);
        }
    }

    private void paintTooltip(Graphics2D g2, int w, int h) {
        int idx = hoverIndex >= 0 ? hoverIndex : selectedIndex;
        if (idx < 0 || idx >= model.getPlanetCount()) {
            return;
        }
        float alpha = hoverIndex >= 0 ? hoverProgress : selectProgress;
        if (alpha <= 0.02f) {
            return;
        }

        FPlanetKPI k = model.getPlanet(idx);
        FMaterialFinish fin = FMaterialFinish.forValue(k.getValue());

        String l1 = k.getName();
        String l2 = String.format("Zielerreichung  %.0f %%", k.getValue() * 100d);
        String l3 = "Material  " + fin.label + "  (Glanz " + Math.round(styler.shininessFor(k)) + ")";
        String l4 = "Gewicht  " + Math.round(k.getWeight() * 100d) + " %"
                + "   Bahn a=" + String.format("%.1f", orbitAxes[idx])
                + "  e=" + String.format("%.2f", k.getEccentricity());
        String l5 = "Umlaufzeit  " + String.format("%.1f", FOrbitSolver.period(orbitAxes[idx]));
        String[] lines = {l2, l3, l4, l5};

        Font title = getFont() != null ? getFont().deriveFont(Font.BOLD, 12.5f)
                : new Font("SansSerif", Font.BOLD, 13);
        Font body = getFont() != null ? getFont().deriveFont(Font.PLAIN, 11f)
                : new Font("SansSerif", Font.PLAIN, 11);

        g2.setFont(title);
        int tw = g2.getFontMetrics().stringWidth(l1);
        g2.setFont(body);
        for (int i = 0; i < lines.length; i++) {
            tw = Math.max(tw, g2.getFontMetrics().stringWidth(lines[i]));
        }

        int pad = 11;
        int boxW = tw + pad * 2 + 14;
        int boxH = pad * 2 + 18 + lines.length * 15;

        float ax = screenVisible[idx] ? screenX[idx] + screenR[idx] + 12f : w * 0.5f;
        float ay = screenVisible[idx] ? screenY[idx] - boxH * 0.5f : h * 0.5f;
        if (ax + boxW > w - 6) {
            ax = (screenVisible[idx] ? screenX[idx] - screenR[idx] - 12f : w * 0.5f) - boxW;
        }
        if (ax < 6) {
            ax = 6;
        }
        if (ay < 6) {
            ay = 6;
        }
        if (ay + boxH > h - 6) {
            ay = h - 6 - boxH;
        }

        java.awt.Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(alpha, 0f, 1f)));

        paintGlassPanel(g2, (int) ax, (int) ay, boxW, boxH);

        Color accent = styler.colorFor(k, idx);
        g2.setColor(FColors.withAlpha(accent, 220));
        g2.fillRect((int) ax + 1, (int) ay + 1, 3, boxH - 2);

        g2.setFont(title);
        g2.setColor(FColors.withAlpha(labelColor, 245));
        g2.drawString(l1, (int) ax + pad + 6, (int) ay + pad + 11);

        g2.setFont(body);
        for (int i = 0; i < lines.length; i++) {
            g2.setColor(FColors.withAlpha(labelColor, i == 0 ? 225 : 180));
            g2.drawString(lines[i], (int) ax + pad + 6, (int) ay + pad + 28 + i * 15);
        }

        g2.setComposite(oldComp);
    }

    /** Glas-Panel im F-Stil: Schatten, Glasfüllung, Rim, Shine. */
    private void paintGlassPanel(Graphics2D g2, int x, int y, int w, int h) {
        Stroke oldStroke = g2.getStroke();

        for (int i = 4; i >= 1; i--) {
            g2.setColor(new Color(0, 0, 0, 12));
            g2.fill(new RoundRectangle2D.Float(x - i, y - i + 2, w + i * 2f, h + i * 2f, 14, 14));
        }

        RoundRectangle2D.Float body = new RoundRectangle2D.Float(x, y, w, h, 12, 12);
        g2.setPaint(new GradientPaint(x, y, new Color(0x14, 0x1D, 0x26, 232),
                                      x, y + h, new Color(0x0A, 0x11, 0x18, 242)));
        g2.fill(body);

        g2.setPaint(new GradientPaint(x, y, new Color(255, 255, 255, 26),
                                      x, y + h * 0.45f, new Color(255, 255, 255, 0)));
        g2.fill(new RoundRectangle2D.Float(x + 1, y + 1, w - 2, h * 0.45f, 11, 11));

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(FColors.withAlpha(glassRim, 90));
        g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1f, h - 1f, 12, 12));

        g2.setStroke(oldStroke);
    }

    // ==========================================================================
    // Picking / Selektion
    // ==========================================================================

    /** Index des Planeten unter (x, y) oder -1. Nutzt die Projektion des letzten Frames. */
    public int pickAt(int x, int y) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < screenX.length; i++) {
            if (!screenVisible[i] || occludedBySun[i]) {
                continue;
            }
            float dx = x - screenX[i];
            float dy = y - screenY[i];
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            float hit = Math.max(7f, screenR[i] + 3f);
            if (d <= hit && d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    private void updateHover() {
        setHoverIndex(pickAt(mouseX, mouseY));
    }

    private void setHoverIndex(int idx) {
        if (idx == hoverIndex) {
            return;
        }
        hoverIndex = idx;
        hoverTarget = idx >= 0 ? 1f : 0f;
        if (idx < 0) {
            hoverProgress = 0f;
        }
        setCursor(java.awt.Cursor.getPredefinedCursor(
                idx >= 0 ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
        ensureRunning();
        repaint();
    }

    public void addPlanetSelectionListener(FPlanetSelectionListener l) {
        if (l != null) {
            selectionListeners.add(l);
        }
    }

    public void removePlanetSelectionListener(FPlanetSelectionListener l) {
        selectionListeners.remove(l);
    }

    private void fireSelection(int idx) {
        FPlanetKPI k = (idx >= 0 && model != null && idx < model.getPlanetCount())
                ? model.getPlanet(idx) : null;
        for (int i = 0; i < selectionListeners.size(); i++) {
            selectionListeners.get(i).planetSelected(this, k, idx);
        }
    }

    // ==========================================================================
    // JavaBean-Properties
    // ==========================================================================

    public FPlanetaryModel getModel() {
        return model;
    }

    public void setModel(FPlanetaryModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        selectedIndex = -1;
        hoverIndex = -1;
        sceneDirty = true;
        ensureRunning();
        repaint();
    }

    public FPlanetaryStyler getStyler() {
        return styler;
    }

    public void setStyler(FPlanetaryStyler styler) {
        this.styler = styler == null ? new FPlanetaryStyler() : styler;
        sceneDirty = true;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (animated) {
            ensureRunning();
        } else {
            stopIfIdle();
        }
        repaint();
    }

    /** Simulationszeit-Einheiten pro Sekunde Echtzeit. */
    public float getTimeScale() {
        return timeScale;
    }

    public void setTimeScale(float timeScale) {
        this.timeScale = timeScale;
    }

    /** Aktuelle Simulationszeit — setzbar für Standbilder/Reports. */
    public double getSimulationTime() {
        return simulationTime;
    }

    public void setSimulationTime(double t) {
        this.simulationTime = t;
        repaint();
    }

    /** Kameraabstand; {@code <= 0} = automatisch aus der äußersten Bahn. */
    public float getCameraDistance() {
        return cameraDistance;
    }

    public void setCameraDistance(float d) {
        this.cameraDistance = d;
        repaint();
    }

    public float getCameraYaw() {
        return cameraYaw;
    }

    public void setCameraYaw(float radians) {
        this.cameraYaw = radians;
        repaint();
    }

    public float getCameraPitch() {
        return cameraPitch;
    }

    public void setCameraPitch(float radians) {
        this.cameraPitch = clamp(radians, -1.45f, 1.45f);
        repaint();
    }

    public boolean isCameraInteractive() {
        return cameraInteractive;
    }

    public void setCameraInteractive(boolean b) {
        this.cameraInteractive = b;
    }

    public float getFieldOfView() {
        return fieldOfView;
    }

    public void setFieldOfView(float degrees) {
        this.fieldOfView = clamp(degrees, 12f, 100f);
        repaint();
    }

    public float getSunIntensity() {
        return sunIntensity;
    }

    public void setSunIntensity(float v) {
        this.sunIntensity = v;
        repaint();
    }

    public Color getAmbientColor() {
        return ambientColor;
    }

    public void setAmbientColor(Color c) {
        this.ambientColor = c;
        repaint();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = v;
        repaint();
    }

    /**
     * Stärke des Kamera-Fülllichts (0 = aus). Es wirft keinen Schatten und dient nur der
     * Lesbarkeit der Nachtseiten und Glanzpunkte.
     */
    public float getFillLightIntensity() {
        return fillLightIntensity;
    }

    public void setFillLightIntensity(float v) {
        this.fillLightIntensity = Math.max(0f, v);
        repaint();
    }

    public Color getFillLightColor() {
        return fillLightColor;
    }

    public void setFillLightColor(Color c) {
        this.fillLightColor = c;
        repaint();
    }

    /** Stärke des additiven Sonnen-Glows im Bildschirmraum (0 = aus). */
    public float getSunBloom() {
        return sunBloom;
    }

    public void setSunBloom(float v) {
        this.sunBloom = clamp(v, 0f, 1f);
        repaint();
    }

    public boolean isShadowsEnabled() {
        return shadowsEnabled;
    }

    public void setShadowsEnabled(boolean b) {
        this.shadowsEnabled = b;
        repaint();
    }

    /** Relative Halbschattenbreite der Planetenschatten (0 = harte Kante). */
    public float getShadowSoftness() {
        return shadowSoftness;
    }

    public void setShadowSoftness(float v) {
        this.shadowSoftness = clamp(v, 0f, 0.9f);
        repaint();
    }

    /** Render-Auflösung relativ zur Komponentengröße (0.25–1.0). */
    public float getRenderScale() {
        return renderScale;
    }

    public void setRenderScale(float s) {
        this.renderScale = clamp(s, 0.25f, 1f);
        frameBuffer = null;
        repaint();
    }

    public boolean isTexturesEnabled() {
        return texturesEnabled;
    }

    public void setTexturesEnabled(boolean b) {
        this.texturesEnabled = b;
        sceneDirty = true;
        repaint();
    }

    public boolean isShowOrbits() {
        return showOrbits;
    }

    public void setShowOrbits(boolean b) {
        this.showOrbits = b;
        repaint();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean b) {
        this.showLabels = b;
        repaint();
    }

    public boolean isShowLegend() {
        return showLegend;
    }

    public void setShowLegend(boolean b) {
        this.showLegend = b;
        repaint();
    }

    public boolean isShowStarfield() {
        return showStarfield;
    }

    public void setShowStarfield(boolean b) {
        this.showStarfield = b;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean b) {
        this.showTooltip = b;
        repaint();
    }

    public Color getBackgroundTop() {
        return backgroundTop;
    }

    public void setBackgroundTop(Color c) {
        this.backgroundTop = c;
        repaint();
    }

    public Color getBackgroundBottom() {
        return backgroundBottom;
    }

    public void setBackgroundBottom(Color c) {
        this.backgroundBottom = c;
        repaint();
    }

    public Color getOrbitColor() {
        return orbitColor;
    }

    public void setOrbitColor(Color c) {
        this.orbitColor = c;
        repaint();
    }

    public float getOrbitAlpha() {
        return orbitAlpha;
    }

    public void setOrbitAlpha(float a) {
        this.orbitAlpha = clamp(a, 0f, 1f);
        repaint();
    }

    public Color getLabelColor() {
        return labelColor;
    }

    public void setLabelColor(Color c) {
        this.labelColor = c;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color c) {
        this.glassRim = c;
        repaint();
    }

    public int getCornerArc() {
        return cornerArc;
    }

    public void setCornerArc(int arc) {
        this.cornerArc = Math.max(0, arc);
        repaint();
    }

    public float getAnimationSpeed() {
        return animationSpeed;
    }

    public void setAnimationSpeed(float s) {
        this.animationSpeed = clamp(s, 0.02f, 1f);
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int idx) {
        int n = model == null ? 0 : model.getPlanetCount();
        int v = (idx >= 0 && idx < n) ? idx : -1;
        if (v == selectedIndex) {
            return;
        }
        selectedIndex = v;
        selectTarget = v >= 0 ? 1f : 0f;
        if (v < 0) {
            selectProgress = 0f;
        }
        ensureRunning();
        repaint();
        fireSelection(v);
    }

    /** Der selektierte KPI oder {@code null}. */
    public FPlanetKPI getSelectedPlanet() {
        return (selectedIndex >= 0 && model != null && selectedIndex < model.getPlanetCount())
                ? model.getPlanet(selectedIndex) : null;
    }

    public int getHoverIndex() {
        return hoverIndex;
    }

    // ==========================================================================
    // Hilfen
    // ==========================================================================

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static float frac(float v) {
        float f = v - (float) Math.floor(v);
        return f < 0f ? f + 1f : f;
    }
}
