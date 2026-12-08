package com.dan.fdatacrystal;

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
import javax.swing.event.EventListenerList;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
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
import java.util.ArrayList;
import java.util.List;

/**
 * <b>FDataCrystal</b> — ein Datensatz als leuchtendes Mineralienkabinett.
 *
 * <p>Jeder Datenpunkt wird zu einem Phong-beleuchteten, facettierten Edelstein
 * ({@link FGemMeshFactory}) auf einer Bodenplatte gerendert (Software-Rasterizer aus
 * {@code com.dan.rayphong}, inkl. echter Shadow-Map). Abbildung:
 * <ul>
 *   <li><b>Größe/Höhe</b> = {@link FCrystalDatum#getValue() Wert} — bei Wertewechsel wächst/schrumpft
 *       der Kristall weich animiert (16 ms-Timer, Easing).</li>
 *   <li><b>Farbe</b> = {@link FCrystalDatum#getCategory() Kategorie} über {@link FCrystalPalette}.</li>
 *   <li><b>Glanz (Shininess/Specular)</b> = {@link FCrystalDatum#getGloss() zweiter Datenwert}.</li>
 * </ul>
 * <b>Hover</b> dreht den Specular des Kristalls unter dem Mauszeiger hoch — er beginnt stärker zu
 * glänzen. Orbit per Ziehen, Zoom per Mausrad.</p>
 *
 * <p>Aufbau nach F-Stil: rendert ausschließlich aus einem {@link FDataCrystalModel}; feste Auswahl
 * (Palette) als Enum; wiederverwendbares Preset als {@link FDataCrystalStyler}.</p>
 */
public class FDataCrystal extends JComponent {

    private static final float NEAR = 0.1f;
    private static final float FAR = 100f;
    private static final float FOV_Y_DEG = 46f;
    private static final float BASE_WIDTH = 0.62f;   // Halbbreite-Skalierung der Kristallbasis
    private static final float SPACING = 1.7f;       // Abstand zwischen Kristallmitten
    private static final float FLOOR_HEIGHT = 0.6f;  // Mindesthöhe (kleinster Wert)
    private static final float PEAK_HEIGHT = 2.0f;   // Höhe des Maximalwerts
    private static final int SHADOW_RES = 1024;

    private FDataCrystalModel model = new DefaultFDataCrystalModel();
    private FCrystalPalette palette = FCrystalPalette.LABORATORY;
    private Color groundColor = new Color(0x141B24);
    private Color backgroundTop = new Color(0x0B1017);
    private Color backgroundBottom = new Color(0x05070B);
    private float ambientIntensity = 0.55f;
    private float minShininess = 12f;
    private float maxShininess = 160f;
    private float hoverSpecularBoost = 1.8f;
    private int gemSides = 8;
    private boolean showGround = true;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.006f;
    private boolean showLabels = true;

    // Kamera (Orbit)
    private float yaw = 0.7f;
    private float pitch = 0.42f;
    private float distance = 7.5f;

    // Interaktion
    private int lastMouseX, lastMouseY;
    private boolean dragging = false;
    private int hoveredIndex = -1;

    // Animationszustand (parallel zu den Kristallen)
    private float[] displayed = new float[0]; // animierte Ist-Werte (Größe)
    private float[] glow = new float[0];      // 0..1 Hover-Glanz pro Kristall

    // Render-Ausgabe + Picking-Cache
    private BufferedImage frame;
    private Rectangle[] pickRects = new Rectangle[0];
    private float[] pickDepth = new float[0]; // Kamera-Abstand (für frontmost-Pick)
    private int[] baseScreenX = new int[0];
    private int[] baseScreenY = new int[0];

    private Mesh gemMesh;
    private int gemMeshSides = -1;

    private final Timer animTimer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            syncArrays();
            ensureRunning();
            renderNow();
        }
    };

    public FDataCrystal() {
        setOpaque(true);
        setFocusable(true);
        model.addPropertyChangeListener(modelListener);

        animTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tickAnimation();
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
                pitch = clamp(pitch + dy * 0.008f, 0.05f, 1.45f);
                renderNow();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                updateHover(-10000, -10000);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.1f), 3f, 30f);
                renderNow();
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                renderNow();
            }
        });

        syncArrays();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (autoRotate) {
            ensureRunning();
        }
        renderNow();
    }

    @Override
    public void removeNotify() {
        animTimer.stop();
        super.removeNotify();
    }

    // ---- Animation ----------------------------------------------------

    private void syncArrays() {
        int n = model.getCrystalCount();
        float[] newDisplayed = new float[n];
        float[] newGlow = new float[n];
        for (int i = 0; i < n; i++) {
            // Bestehende Ist-Werte übernehmen, neue Kristalle bei 0 starten (wachsen herein)
            newDisplayed[i] = i < displayed.length ? displayed[i] : 0f;
            newGlow[i] = i < glow.length ? glow[i] : 0f;
        }
        displayed = newDisplayed;
        glow = newGlow;
        if (hoveredIndex >= n) {
            hoveredIndex = -1;
        }
    }

    private void tickAnimation() {
        boolean moving = false;
        int n = model.getCrystalCount();
        for (int i = 0; i < n && i < displayed.length; i++) {
            float target = (float) Math.max(0.0, model.getCrystal(i).getValue());
            displayed[i] += (target - displayed[i]) * 0.18f;
            if (Math.abs(target - displayed[i]) < 0.004f) {
                displayed[i] = target;
            } else {
                moving = true;
            }

            float glowTarget = (i == hoveredIndex) ? 1f : 0f;
            glow[i] += (glowTarget - glow[i]) * 0.25f;
            if (Math.abs(glowTarget - glow[i]) < 0.004f) {
                glow[i] = glowTarget;
            } else {
                moving = true;
            }
        }
        if (autoRotate && !dragging) {
            yaw += autoRotateSpeed;
            moving = true;
        }
        renderNow();
        if (!moving) {
            animTimer.stop();
        }
    }

    private void ensureRunning() {
        if (!animTimer.isRunning()) {
            animTimer.start();
        }
    }

    private void updateHover(int mx, int my) {
        int found = -1;
        float bestDepth = Float.POSITIVE_INFINITY;
        for (int i = 0; i < pickRects.length; i++) {
            Rectangle r = pickRects[i];
            if (r != null && r.contains(mx, my) && pickDepth[i] < bestDepth) {
                bestDepth = pickDepth[i];
                found = i;
            }
        }
        if (found != hoveredIndex) {
            hoveredIndex = found;
            fireHovered(found);
            ensureRunning();
        }
    }

    // ---- Rendering ----------------------------------------------------

    /** Erzwingt einen sofortigen, synchronen Renderdurchlauf (auch für Headless-Tests nutzbar). */
    public void renderNow() {
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        if (w <= 1 || h <= 1) {
            w = getPreferredSize().width;
            h = getPreferredSize().height;
        }

        long t0 = System.currentTimeMillis();
        int n = model.getCrystalCount();
        if (displayed.length != n) {
            syncArrays();
        }

        Mesh gem = gemMesh();

        // Layout entlang X, zentriert; Kristalle stehen auf y=0 (Bodenplatte).
        float maxValue = 1f;
        for (int i = 0; i < n; i++) {
            maxValue = Math.max(maxValue, (float) model.getCrystal(i).getValue());
        }
        float startX = -(n - 1) * 0.5f * SPACING;

        Mat4[] modelMats = new Mat4[n];
        float[] heights = new float[n];
        for (int i = 0; i < n; i++) {
            float valNorm = maxValue > 0 ? displayed[i] / maxValue : 0f;
            float height = FLOOR_HEIGHT + valNorm * (PEAK_HEIGHT - FLOOR_HEIGHT);
            heights[i] = height;
            float x = startX + i * SPACING;
            modelMats[i] = Mat4.translation(x, 0f, 0f)
                    .multiply(Mat4.scale(BASE_WIDTH, height, BASE_WIDTH));
        }

        // Kamera
        float cy = (float) Math.cos(pitch);
        Vec3 cameraPos = new Vec3(
                cy * (float) Math.sin(yaw) * distance,
                (float) Math.sin(pitch) * distance,
                cy * (float) Math.cos(yaw) * distance);
        Vec3 target = new Vec3(0, PEAK_HEIGHT * 0.35f, 0);
        Mat4 view = Mat4.lookAt(cameraPos, target, new Vec3(0, 1, 0));
        float aspect = (float) w / h;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), aspect, NEAR, FAR);

        // Beleuchtung: Hauptlicht (mit Schatten) + farbiger Fülllichtakzent (ohne Schatten).
        // Attenuation bewusst konstant (1,0,0) → verhält sich wie gerichtetes Studio-Licht, damit
        // die weit oben platzierte Lichtquelle die Kristalle nicht per Distanz-Falloff abdunkelt.
        List<PointLight> lights = new ArrayList<PointLight>();
        lights.add(new PointLight(new Vec3(4.5f, 8.5f, 4.0f), new Color(0xFFF3E0), 1.35f, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(-5.0f, 3.5f, -3.5f), palette.colorFor(0), 0.55f, 1f, 0f, 0f));

        // Shadow-Map: nur die Kristalle werfen Schatten (Boden ist reiner Empfänger).
        List<SceneNode> casters = new ArrayList<SceneNode>();
        for (int i = 0; i < n; i++) {
            casters.add(new SceneNode(gem, modelMats[i]));
        }
        Vec3 lightPos = lights.get(0).position;
        Mat4 lightView = Mat4.lookAt(lightPos, new Vec3(0, PEAK_HEIGHT * 0.3f, 0), new Vec3(0, 1, 0));
        float span = Math.max(4f, n * SPACING * 0.6f + 2f);
        Mat4 lightProjection = Mat4.orthographic(-span, span, -span, span, 0.5f, 40f);
        ShadowMap shadowMap = casters.isEmpty()
                ? null
                : ShadowMap.render(casters, lightView, lightProjection, SHADOW_RES, SHADOW_RES);

        List<ShadowSource> shadowSources = new ArrayList<ShadowSource>();
        shadowSources.add(shadowMap); // parallel zu Licht 0 (kann null sein → kein Schatten)
        shadowSources.add(null);      // Licht 1 wirft keinen Schatten

        // Bild + Z-Buffer
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        paintBackground(image, w, h);
        float[] zBuffer = new float[w * h];
        Rasterizer.clearZBuffer(zBuffer);

        int triangles = 0;

        // Bodenplatte
        if (showGround) {
            float groundSize = Math.max(8f, n * SPACING + 4f);
            Mesh ground = MeshFactory.plane(groundSize, groundSize);
            PhongMaterial groundMat = new PhongMaterial(groundColor, Color.WHITE, 0.28f, 0.8f, 0.08f, 8f);
            PhongShader groundShader = new PhongShader(groundMat, cameraPos, lights, shadowSources,
                    Color.WHITE, ambientIntensity);
            Rasterizer.render(ground, Mat4.identity(), view, projection, image, zBuffer, groundShader);
            triangles += ground.triangleCount();
        }

        // Kristalle
        for (int i = 0; i < n; i++) {
            FCrystalDatum d = model.getCrystal(i);
            Color color = palette.colorFor(d.getCategory());
            float gl = (float) clampD(d.getGloss(), 0.0, 1.0);
            float shininess = minShininess + gl * (maxShininess - minShininess);

            float g = glow[i];
            // Hover: Specular hochdrehen + Glanzpunkt enger (höhere Shininess) + Farbe minimal aufhellen
            float specularK = 0.55f * (1f + (hoverSpecularBoost - 1f) * g);
            float hoverShininess = shininess * (1f + 0.6f * g);
            Color base = g > 0.001f ? lighten(color, 0.12f * g) : color;

            // Höherer Ambient-Anteil (ambientK) lässt die Kristalle in ihrer Eigenfarbe "leuchten",
            // auch in den Schattenpartien — das gewünschte Mineralienkabinett-Glühen.
            PhongMaterial mat = new PhongMaterial(base, Color.WHITE, 0.4f, 0.8f, specularK, hoverShininess);
            PhongShader shader = new PhongShader(mat, cameraPos, lights, shadowSources,
                    Color.WHITE, ambientIntensity);
            Rasterizer.render(gem, modelMats[i], view, projection, image, zBuffer, shader);
            triangles += gem.triangleCount();
        }

        // Picking-/Label-Cache aus denselben Matrizen ableiten
        updatePickCache(n, modelMats, heights, view, projection, cameraPos, w, h);

        this.frame = image;
        long t1 = System.currentTimeMillis();
        fireRendered(triangles, t1 - t0);
        repaint();
    }

    private void updatePickCache(int n, Mat4[] modelMats, float[] heights, Mat4 view, Mat4 projection,
                                 Vec3 cameraPos, int w, int h) {
        pickRects = new Rectangle[n];
        pickDepth = new float[n];
        baseScreenX = new int[n];
        baseScreenY = new int[n];
        float r = 0.5f; // Girdle-Radius im Gem-Space
        for (int i = 0; i < n; i++) {
            Mat4 m = modelMats[i];
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            boolean any = false;
            // 8 Eckpunkte der lokalen Bounding-Box [-r..r] x [0..1(totalHeight)] x [-r..r]
            float[][] corners = {
                    {-r, 0, -r}, {r, 0, -r}, {-r, 0, r}, {r, 0, r},
                    {-r, 1, -r}, {r, 1, -r}, {-r, 1, r}, {r, 1, r}
            };
            for (float[] c : corners) {
                Vec3 world = m.transform(new Vec3(c[0], c[1], c[2]), 1f).toVec3PerspectiveDivide();
                float[] s = project(world, view, projection, w, h);
                if (s == null) {
                    continue;
                }
                any = true;
                minX = Math.min(minX, s[0]);
                maxX = Math.max(maxX, s[0]);
                minY = Math.min(minY, s[1]);
                maxY = Math.max(maxY, s[1]);
            }
            if (any) {
                pickRects[i] = new Rectangle((int) minX, (int) minY,
                        (int) Math.max(1, maxX - minX), (int) Math.max(1, maxY - minY));
            }
            Vec3 baseWorld = m.transform(new Vec3(0, 0, 0), 1f).toVec3PerspectiveDivide();
            pickDepth[i] = baseWorld.sub(cameraPos).length();
            float[] bs = project(baseWorld, view, projection, w, h);
            if (bs != null) {
                baseScreenX[i] = (int) bs[0];
                baseScreenY[i] = (int) bs[1];
            }
        }
    }

    /** Projiziert einen Weltpunkt auf Bildschirmkoordinaten; {@code null} wenn hinter der Kamera. */
    private static float[] project(Vec3 world, Mat4 view, Mat4 projection, int w, int h) {
        Vec3 viewPos = view.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 0.0001f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        float sx = (ndc.x * 0.5f + 0.5f) * w;
        float sy = (1f - (ndc.y * 0.5f + 0.5f)) * h;
        return new float[]{sx, sy};
    }

    private void paintBackground(BufferedImage image, int w, int h) {
        for (int y = 0; y < h; y++) {
            float t = h > 1 ? (float) y / (h - 1) : 0f;
            int rgb = blend(backgroundTop, backgroundBottom, t).getRGB();
            for (int x = 0; x < w; x++) {
                image.setRGB(x, y, rgb);
            }
        }
    }

    private Mesh gemMesh() {
        if (gemMesh == null || gemMeshSides != gemSides) {
            gemMesh = FGemMeshFactory.gem(Math.max(3, gemSides), 0.5f, 0.30f, 0.34f, 1.0f);
            gemMeshSides = gemSides;
        }
        return gemMesh;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (frame != null) {
            g2.drawImage(frame, 0, 0, null);
        } else if (isOpaque()) {
            g2.setColor(backgroundBottom);
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        if (showLabels) {
            paintLabels(g2);
        }
        g2.dispose();
    }

    private void paintLabels(Graphics2D g2) {
        int n = Math.min(model.getCrystalCount(), baseScreenX.length);
        Font font = getFont() != null ? getFont().deriveFont(Font.BOLD, 11f) : new Font("SansSerif", Font.BOLD, 11);
        g2.setFont(font);
        for (int i = 0; i < n; i++) {
            FCrystalDatum d = model.getCrystal(i);
            String label = d.getLabel();
            if (label == null || label.isEmpty()) {
                continue;
            }
            int tw = g2.getFontMetrics().stringWidth(label);
            int cx = baseScreenX[i];
            int cy = baseScreenY[i] + 16;
            boolean hot = (i == hoveredIndex);
            // Textschatten für Lesbarkeit auf dem 3D-Bild
            g2.setColor(new Color(0, 0, 0, 160));
            g2.drawString(label, cx - tw / 2 + 1, cy + 1);
            g2.setColor(hot ? palette.colorFor(d.getCategory()) : new Color(0xD8, 0xDE, 0xE6));
            g2.drawString(label, cx - tw / 2, cy);
        }
    }

    // ---- Bean-Properties ---------------------------------------------

    public FDataCrystalModel getModel() {
        return model;
    }

    public void setModel(FDataCrystalModel model) {
        this.model.removePropertyChangeListener(modelListener);
        this.model = model;
        model.addPropertyChangeListener(modelListener);
        syncArrays();
        ensureRunning();
        renderNow();
    }

    public FCrystalPalette getPalette() {
        return palette;
    }

    public void setPalette(FCrystalPalette palette) {
        this.palette = palette;
        renderNow();
    }

    public Color getGroundColor() {
        return groundColor;
    }

    public void setGroundColor(Color groundColor) {
        this.groundColor = groundColor;
        renderNow();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = ambientIntensity;
        renderNow();
    }

    public float getMinShininess() {
        return minShininess;
    }

    public void setMinShininess(float minShininess) {
        this.minShininess = minShininess;
        renderNow();
    }

    public float getMaxShininess() {
        return maxShininess;
    }

    public void setMaxShininess(float maxShininess) {
        this.maxShininess = maxShininess;
        renderNow();
    }

    public float getHoverSpecularBoost() {
        return hoverSpecularBoost;
    }

    public void setHoverSpecularBoost(float hoverSpecularBoost) {
        this.hoverSpecularBoost = hoverSpecularBoost;
        renderNow();
    }

    public int getGemSides() {
        return gemSides;
    }

    public void setGemSides(int gemSides) {
        this.gemSides = Math.max(3, gemSides);
        gemMesh = null;
        renderNow();
    }

    public boolean isShowGround() {
        return showGround;
    }

    public void setShowGround(boolean showGround) {
        this.showGround = showGround;
        renderNow();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        repaint();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        if (autoRotate) {
            ensureRunning();
        }
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 3f, 30f);
        renderNow();
    }

    /** Wendet ein Aussehens-Preset an (siehe {@link FDataCrystalStyler}). */
    public void applyStyler(FDataCrystalStyler styler) {
        styler.apply(this);
    }

    public int getHoveredIndex() {
        return hoveredIndex;
    }

    public void addFDataCrystalListener(FDataCrystalListener l) {
        listenerList.add(FDataCrystalListener.class, l);
    }

    public void removeFDataCrystalListener(FDataCrystalListener l) {
        listenerList.remove(FDataCrystalListener.class, l);
    }

    private void fireHovered(int index) {
        FCrystalDatum d = (index >= 0 && index < model.getCrystalCount()) ? model.getCrystal(index) : null;
        for (FDataCrystalListener l : listenerList.getListeners(FDataCrystalListener.class)) {
            l.crystalHovered(index, d);
        }
    }

    private void fireRendered(int triangles, long millis) {
        for (FDataCrystalListener l : listenerList.getListeners(FDataCrystalListener.class)) {
            l.rendered(triangles, millis);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(520, 360);
    }

    // ---- kleine Helfer -----------------------------------------------

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double clampD(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(r, g, bl);
    }

    private static Color lighten(Color c, float amt) {
        amt = Math.max(0f, Math.min(1f, amt));
        int r = (int) (c.getRed() + (255 - c.getRed()) * amt);
        int g = (int) (c.getGreen() + (255 - c.getGreen()) * amt);
        int b = (int) (c.getBlue() + (255 - c.getBlue()) * amt);
        return new Color(r, g, b);
    }
}
