package com.dan.ficebergchart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.sky.Atmosphere;
import com.dan.rayphong.sky.StarField;
import com.dan.rayphong.water.FresnelWaterShader;
import com.dan.rayphong.water.LightShafts;
import com.dan.rayphong.water.SeaGlitter;
import com.dan.rayphong.water.UnderwaterShader;
import com.dan.rayphong.water.WaterSurface;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>FIcebergChart</b> &mdash; zeigt Wertepaare als schwimmende Eisberge: der
 * sichtbare Anteil ragt heraus, der verborgene liegt darunter im Wasser.
 *
 * <h3>Was die Komponente beantwortet</h3>
 * <p>Nicht "wie gro&szlig; ist der Wert", sondern "wie viel davon sehe ich
 * eigentlich". Balken, Torten und Punktwolken k&ouml;nnen beide Zahlen nebeneinander
 * zeigen; keine von ihnen macht sp&uuml;rbar, dass die eine die andere verdeckt. Hier
 * ist genau das die Bedienung: Man <b>neigt die Kamera unter die Wasserlinie</b>
 * und die verborgene Masse kommt zum Vorschein.</p>
 *
 * <h3>Wie das Bild entsteht</h3>
 * <p>In zwei Durchl&auml;ufen, die pro Pixel nach Tiefe zusammengesetzt werden
 * (siehe {@code compose}):</p>
 * <ol>
 *   <li><b>Eis</b> &mdash; beide H&auml;lften aller K&ouml;rper in einen gemeinsamen
 *       Z-Puffer, damit sie sich untereinander korrekt verdecken. Alles
 *       unterhalb {@code y = 0} l&auml;uft zus&auml;tzlich durch einen
 *       {@link UnderwaterShader}: Absorption mit der Tiefe, wandernde
 *       Kaustiken.</li>
 *   <li><b>Wasseroberfl&auml;che</b> &mdash; eigener Puffer, beschattet mit
 *       {@link FresnelWaterShader}, dessen Deckkraft dem Blickwinkel folgt.</li>
 * </ol>
 * <p>Weil die Wasserfl&auml;che teildurchl&auml;ssig gerendert wird, entscheidet der
 * <i>Blickwinkel</i> dar&uuml;ber, wie viel von unten durchkommt &mdash; flach
 * dar&uuml;bergeschaut wird sie zum Spiegel, von oben schaut man hindurch. Das ist
 * kein Effekt, sondern die Fresnel-Gleichung, und es ist der Grund, warum das
 * Kippen der Kamera sich richtig anf&uuml;hlt.</p>
 *
 * <h3>Aufgabentrennung</h3>
 * <p>Daten kommen aus dem {@link FIcebergChartModel}, das Aussehen aus einem
 * {@link FIcebergChartStyler}, Wasser und Atmosph&auml;re aus
 * {@code com.dan.rayphong.water} bzw. {@code com.dan.rayphong.sky} &mdash; die
 * Komponente selbst h&auml;lt nur den Live-Zustand.</p>
 *
 * @author com.dan
 */
public class FIcebergChart extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int TICK_MS = 33;
    private static final long RENDER_BUDGET_MS = 45;

    private static final float MIN_PITCH = -58f;
    private static final float MAX_PITCH = 76f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");
    private static final DecimalFormat PERCENT_FORMAT = new DecimalFormat("#,##0.#");

    // ------------------------------------------------------------ Bausteine

    private FIcebergChartModel model = new DefaultFIcebergChartModel();
    private final WaterSurface water = new WaterSurface();
    private final Atmosphere atmosphere = new Atmosphere();
    private final StarField stars = new StarField();
    private final SeaGlitter glitter = new SeaGlitter();
    private final LightShafts shafts = new LightShafts();
    private final Camera camera = new Camera();

    // ------------------------------------------------------------ Szene

    private float fieldSize = 13f;
    private float waterExtent = 4.5f;
    private float horizonReach = 12f;
    private int waterResolution = 56;

    private float bergRadius = 1.35f;
    private int bergRings = 7;
    private int bergSlices = 20;
    private float roughness = 0.26f;
    private float bobbing = 0.55f;

    // ------------------------------------------------------------ Licht

    private float sunIntensity = 1.9f;
    private float skyIntensity = 0.5f;
    private float rimIntensity = 0.7f;
    private float ambientIntensity = 0.3f;

    // ------------------------------------------------------------ Wasser

    private float waterGloss = 0.9f;
    private float waterReflectivity = 0.4f;
    private float waterClarity = 0.72f;
    private float turbidity = 0.12f;
    private float depthAbsorption = 0.17f;
    private float distanceAbsorption = 0.03f;
    private float causticStrength = 0.34f;

    private boolean showGlitter = true;
    private boolean showLightShafts = true;
    private boolean showStars = true;
    private boolean showHorizon = true;
    private boolean showWaterline = true;
    private boolean showLabels = true;
    private boolean showTooltip = true;

    // ------------------------------------------------------------ Farben

    private Color iceColor;
    private Color deepIceColor;
    private Color waterColor;
    private Color horizonColor;
    private Color deepColor;
    private Color sunColor;

    // ------------------------------------------------------------ Verhalten

    private boolean animated = true;
    private boolean interactive = true;
    private boolean autoOrbit = false;
    private float autoOrbitSpeed = 5f;
    private float renderScale = 0.85f;

    // ------------------------------------------------------------ Live-Zustand

    private float waveTime = 0f;
    private transient float adaptiveScale = 1f;
    private transient long lastTickNanos = System.nanoTime();
    private transient boolean dirty = true;
    private transient boolean lastUnderwater;

    private transient BufferedImage geoFrame;
    private transient BufferedImage waterFrame;
    private transient BufferedImage composedFrame;
    private transient float[] zGeo;
    private transient float[] zWater;
    /** Eigenständiger Tiefenpuffer für den abschließenden Spitzen-Pass. */
    private transient float[] zPeaks;
    private transient int zW = -1;
    private transient int zH = -1;

    private transient float lastHorizonY;
    private transient int lastTriangles;
    private transient List<SeaGlitter.Spark> sparks = new ArrayList<SeaGlitter.Spark>();
    private transient final List<ScreenBerg> screenBergs = new ArrayList<ScreenBerg>();
    private transient final Map<Long, FIcebergMeshFactory.Berg> meshCache =
            new HashMap<Long, FIcebergMeshFactory.Berg>();

    private transient int hoverIndex = -1;
    private transient int selectedIndex = -1;
    private transient float hoverProgress = 0f;
    private transient boolean dragging;
    private transient int dragX, dragY;

    private transient Timer timer;
    private transient Map<String, Integer> categoryIndex;

    private transient final List<FIcebergChartListener> listeners =
            new ArrayList<FIcebergChartListener>();

    private transient final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            categoryIndex = null;
            meshCache.clear();
            markDirty();
        }
    };

    private transient final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            markDirty();
        }
    };

    // ============================================================== Aufbau

    public FIcebergChart() {
        setOpaque(true);
        setDoubleBuffered(true);
        water.setAmplitude(0.13f);
        water.setWavelength(5.8f);
        water.setChoppiness(0.55f);
        atmosphere.setSunAzimuth(212f);
        atmosphere.setSunElevation(6.5f);
        model.addPropertyChangeListener(modelListener);
        installMouse();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                markDirty();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        if (timer == null) {
            timer = new Timer(TICK_MS, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    tick();
                }
            });
            timer.setCoalesce(true);
        }
        timer.start();
    }

    @Override
    public void removeNotify() {
        if (timer != null) {
            timer.stop();
        }
        FTheme.getInstance().removeThemeListener(themeListener);
        super.removeNotify();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.isPreferredSizeSet() ? super.getPreferredSize() : null;
        return d != null ? d : new Dimension(760, 460);
    }

    // ============================================================== Properties

    public FIcebergChartModel getModel() {
        return model;
    }

    public void setModel(FIcebergChartModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        this.categoryIndex = null;
        this.hoverIndex = -1;
        this.selectedIndex = -1;
        meshCache.clear();
        markDirty();
    }

    /** Direkter Zugriff auf das Wellenfeld (Seegang feinjustieren). */
    public WaterSurface getWaterSurface() {
        return water;
    }

    /** Direkter Zugriff auf Himmel, Sonne und Dunst. */
    public Atmosphere getAtmosphere() {
        return atmosphere;
    }

    public StarField getStarField() {
        return stars;
    }

    public SeaGlitter getSeaGlitter() {
        return glitter;
    }

    public LightShafts getLightShafts() {
        return shafts;
    }

    public Camera getCamera() {
        return camera;
    }

    // ---- Kamera

    public float getYaw() { return camera.getYaw(); }

    public void setYaw(float degrees) {
        camera.setYaw(degrees);
        markDirty();
    }

    public float getPitch() { return camera.getPitch(); }

    /**
     * Nickwinkel in Grad. <b>Negative Werte tauchen die Kamera unter die
     * Wasserlinie</b> &mdash; das ist der zentrale Bedienweg dieser Komponente und
     * bewusst kein Sonderfall, sondern das untere Ende desselben Reglers.
     */
    public void setPitch(float degrees) {
        camera.setPitch(clamp(degrees, MIN_PITCH, MAX_PITCH));
        markDirty();
    }

    public float getDistance() { return camera.getDistance(); }

    public void setDistance(float distance) {
        camera.setDistance(clamp(distance, 3f, 90f));
        markDirty();
    }

    public boolean isAutoOrbit() { return autoOrbit; }

    public void setAutoOrbit(boolean autoOrbit) {
        this.autoOrbit = autoOrbit;
        markDirty();
    }

    public float getAutoOrbitSpeed() { return autoOrbitSpeed; }

    public void setAutoOrbitSpeed(float degreesPerSecond) {
        this.autoOrbitSpeed = degreesPerSecond;
    }

    /** {@code true}, solange die Kamera unter der Wasserlinie steht. */
    public boolean isUnderwater() {
        return camera.computePosition().y < 0f;
    }

    // ---- Szene

    public float getFieldSize() { return fieldSize; }

    public void setFieldSize(float v) {
        this.fieldSize = Math.max(1f, v);
        markDirty();
    }

    public float getWaterExtent() { return waterExtent; }

    public void setWaterExtent(float v) {
        this.waterExtent = clamp(v, 1f, 12f);
        markDirty();
    }

    public float getHorizonReach() { return horizonReach; }

    public void setHorizonReach(float v) {
        this.horizonReach = clamp(v, 1f, 40f);
        markDirty();
    }

    public int getWaterResolution() { return waterResolution; }

    public void setWaterResolution(int v) {
        this.waterResolution = (int) clamp(v, 8, 220);
        markDirty();
    }

    public float getBergRadius() { return bergRadius; }

    /** Wasserlinienradius des gr&ouml;&szlig;ten Eisbergs. Kleinere werden dagegen normiert. */
    public void setBergRadius(float v) {
        this.bergRadius = clamp(v, 0.1f, 12f);
        meshCache.clear();
        markDirty();
    }

    public int getBergRings() { return bergRings; }

    public void setBergRings(int v) {
        this.bergRings = (int) clamp(v, 3, 40);
        meshCache.clear();
        markDirty();
    }

    public int getBergSlices() { return bergSlices; }

    public void setBergSlices(int v) {
        this.bergSlices = (int) clamp(v, 8, 96);
        meshCache.clear();
        markDirty();
    }

    public float getRoughness() { return roughness; }

    /** Zerkl&uuml;ftung der Eisk&ouml;rper, 0 (glatt) bis 0.45 (zerbrochen). */
    public void setRoughness(float v) {
        this.roughness = clamp(v, 0f, 0.45f);
        meshCache.clear();
        markDirty();
    }

    public float getBobbing() { return bobbing; }

    /** Wie stark die K&ouml;rper der D&uuml;nung folgen, 0..1. */
    public void setBobbing(float v) {
        this.bobbing = clamp(v, 0f, 1f);
        markDirty();
    }

    // ---- Licht

    public float getSunAzimuth() { return atmosphere.getSunAzimuth(); }

    public void setSunAzimuth(float degrees) {
        atmosphere.setSunAzimuth(degrees);
        markDirty();
    }

    public float getSunElevation() { return atmosphere.getSunElevation(); }

    public void setSunElevation(float degrees) {
        atmosphere.setSunElevation(degrees);
        markDirty();
    }

    public float getSunIntensity() { return sunIntensity; }

    public void setSunIntensity(float v) {
        this.sunIntensity = Math.max(0f, v);
        markDirty();
    }

    public float getSkyIntensity() { return skyIntensity; }

    public void setSkyIntensity(float v) {
        this.skyIntensity = Math.max(0f, v);
        markDirty();
    }

    public float getRimIntensity() { return rimIntensity; }

    public void setRimIntensity(float v) {
        this.rimIntensity = Math.max(0f, v);
        markDirty();
    }

    public float getAmbientIntensity() { return ambientIntensity; }

    public void setAmbientIntensity(float v) {
        this.ambientIntensity = Math.max(0f, v);
        markDirty();
    }

    // ---- Wasser

    public float getWaterGloss() { return waterGloss; }

    public void setWaterGloss(float v) {
        this.waterGloss = clamp(v, 0f, 3f);
        markDirty();
    }

    public float getWaterReflectivity() { return waterReflectivity; }

    public void setWaterReflectivity(float v) {
        this.waterReflectivity = clamp(v, 0f, 1f);
        markDirty();
    }

    public float getWaterClarity() { return waterClarity; }

    /**
     * Klarheit der Oberfl&auml;che, 0..1. 1 hei&szlig;t: senkrecht von oben schaut man
     * ungehindert auf die verborgene Masse, flach dar&uuml;ber bleibt sie trotzdem
     * verspiegelt &mdash; die Winkelabh&auml;ngigkeit selbst kommt aus der
     * Fresnel-Gleichung und ist nicht einstellbar.
     */
    public void setWaterClarity(float v) {
        this.waterClarity = clamp(v, 0f, 1f);
        markDirty();
    }

    public float getTurbidity() { return turbidity; }

    /** Tr&uuml;bung: verschleiert die Tiefe unabh&auml;ngig vom Blickwinkel. */
    public void setTurbidity(float v) {
        this.turbidity = clamp(v, 0f, 1f);
        markDirty();
    }

    public float getDepthAbsorption() { return depthAbsorption; }

    public void setDepthAbsorption(float v) {
        this.depthAbsorption = clamp(v, 0f, 2f);
        markDirty();
    }

    public float getDistanceAbsorption() { return distanceAbsorption; }

    public void setDistanceAbsorption(float v) {
        this.distanceAbsorption = clamp(v, 0f, 1f);
        markDirty();
    }

    public float getCausticStrength() { return causticStrength; }

    public void setCausticStrength(float v) {
        this.causticStrength = clamp(v, 0f, 2f);
        markDirty();
    }

    // ---- Schalter

    public boolean isShowGlitter() { return showGlitter; }

    public void setShowGlitter(boolean b) { this.showGlitter = b; markDirty(); }

    public boolean isShowLightShafts() { return showLightShafts; }

    public void setShowLightShafts(boolean b) { this.showLightShafts = b; repaint(); }

    public boolean isShowStars() { return showStars; }

    public void setShowStars(boolean b) { this.showStars = b; repaint(); }

    public boolean isShowHorizon() { return showHorizon; }

    public void setShowHorizon(boolean b) { this.showHorizon = b; repaint(); }

    public boolean isShowWaterline() { return showWaterline; }

    /** Zeichnet die Wasserlinie als d&uuml;nne helle Trennkante &uuml;ber jedem K&ouml;rper. */
    public void setShowWaterline(boolean b) { this.showWaterline = b; repaint(); }

    public boolean isShowLabels() { return showLabels; }

    public void setShowLabels(boolean b) { this.showLabels = b; repaint(); }

    public boolean isShowTooltip() { return showTooltip; }

    public void setShowTooltip(boolean b) { this.showTooltip = b; repaint(); }

    public boolean isAnimated() { return animated; }

    public void setAnimated(boolean b) { this.animated = b; markDirty(); }

    public boolean isInteractive() { return interactive; }

    public void setInteractive(boolean b) { this.interactive = b; }

    public float getRenderScale() { return renderScale; }

    /** Aufl&ouml;sung des 3D-Durchlaufs relativ zur Komponente, 0.2..1. */
    public void setRenderScale(float v) {
        this.renderScale = clamp(v, 0.2f, 1f);
        markDirty();
    }

    // ---- Farben

    public Color getIceColor() { return iceColor; }

    public void setIceColor(Color c) { this.iceColor = c; markDirty(); }

    public Color getDeepIceColor() { return deepIceColor; }

    /** Farbe der Eismasse unter Wasser, bevor die Absorption sie einf&auml;rbt. */
    public void setDeepIceColor(Color c) { this.deepIceColor = c; markDirty(); }

    public Color getWaterColor() { return waterColor; }

    public void setWaterColor(Color c) { this.waterColor = c; markDirty(); }

    public Color getHorizonColor() { return horizonColor; }

    public void setHorizonColor(Color c) { this.horizonColor = c; markDirty(); }

    public Color getDeepColor() { return deepColor; }

    public void setDeepColor(Color c) { this.deepColor = c; markDirty(); }

    public Color getSunColor() { return sunColor; }

    public void setSunColor(Color c) { this.sunColor = c; markDirty(); }

    // ---- Zustand

    public float getWaveTime() { return waveTime; }

    public void setWaveTime(float seconds) {
        this.waveTime = seconds;
        markDirty();
    }

    public int getHoveredIndex() { return hoverIndex; }

    public int getSelectedIndex() { return selectedIndex; }

    public void setSelectedIndex(int index) {
        this.selectedIndex = (index >= 0 && index < model.getIcebergCount()) ? index : -1;
        repaint();
    }

    public int getLastTriangleCount() { return lastTriangles; }

    public void addFIcebergChartListener(FIcebergChartListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFIcebergChartListener(FIcebergChartListener l) {
        listeners.remove(l);
    }

    /** Erzwingt beim n&auml;chsten Tick einen neuen 3D-Durchlauf. */
    public void markDirty() {
        dirty = true;
        repaint();
    }

    // ============================================================== Animation

    private void tick() {
        long now = System.nanoTime();
        float dt = (float) ((now - lastTickNanos) / 1e9);
        lastTickNanos = now;
        if (dt <= 0 || dt > 0.25f) {
            dt = TICK_MS / 1000f;
        }

        if (animated) {
            waveTime += dt;
            dirty = true;
        }
        if (autoOrbit && !dragging) {
            camera.setYawRadians(camera.getYawRadians() + (float) Math.toRadians(autoOrbitSpeed) * dt);
            dirty = true;
        }

        float target = (hoverIndex >= 0) ? 1f : 0f;
        if (Math.abs(target - hoverProgress) > 0.004f) {
            hoverProgress += (target - hoverProgress) * 0.25f;
            dirty = true;
        } else if (hoverProgress != target) {
            hoverProgress = target;
            dirty = true;
        }

        if (dirty) {
            renderNow();
        }
        repaint();
    }

    // ============================================================== Rendering

    /** Erzwingt einen sofortigen, synchronen Durchlauf (auch headless nutzbar). */
    public void renderNow() {
        int cw = getWidth() > 1 ? getWidth() : getPreferredSize().width;
        int ch = getHeight() > 1 ? getHeight() : getPreferredSize().height;

        float eff = clamp(renderScale * adaptiveScale, 0.2f, 1f);
        int rw = Math.max(32, Math.round(cw * eff));
        int rh = Math.max(32, Math.round(ch * eff));

        long t0 = System.nanoTime();

        camera.update(rw, rh);
        Vec3 cameraPos = camera.getPosition();
        boolean underwater = cameraPos.y < 0f;
        if (underwater != lastUnderwater) {
            lastUnderwater = underwater;
            fireWaterlineCrossed(underwater);
        }
        this.lastHorizonY = camera.horizonScreenY(ch);

        BufferedImage geo = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        BufferedImage wat = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zGeo == null || zWater == null || zPeaks == null || zW != rw || zH != rh) {
            zGeo = new float[rw * rh];
            zWater = new float[rw * rh];
            zPeaks = new float[rw * rh];
            zW = rw;
            zH = rh;
        }
        Arrays.fill(zGeo, Float.POSITIVE_INFINITY);
        Arrays.fill(zWater, Float.POSITIVE_INFINITY);
        Arrays.fill(zPeaks, Float.POSITIVE_INFINITY);

        List<PointLight> lights = buildLights();
        int triangles = 0;

        // ---- Durchlauf 1: die untergetauchten Haelften in EINEN Z-Puffer.
        // So verdecken sich die verborgenen Koerper untereinander korrekt.
        triangles += renderSubmerged(geo, cameraPos, buildSubmergedLights());

        // ---- Durchlauf 2: die Wasseroberflaeche in eine eigene Lage mit eigenem Puffer
        Mesh surface = water.buildMesh(fieldSize * waterExtent, waterResolution, waveTime, horizonReach);
        PhongShader waterPhong = new PhongShader(waterMaterial(), cameraPos, lights,
                Color.WHITE, ambientIntensity);
        FresnelWaterShader waterShader = new FresnelWaterShader(waterPhong, cameraPos)
                .minAlpha(1f - waterClarity)
                .turbidity(turbidity, FColors.darken(effectiveWater(), 0.2f));
        Rasterizer.render(surface, Mat4.identity(), camera.getView(), camera.getProjection(),
                wat, zWater, waterShader);
        triangles += surface.triangleCount();

        this.geoFrame = geo;
        this.waterFrame = wat;
        this.composedFrame = compose(geo, wat, zGeo, zWater, rw, rh);

        // Oberhalb der Wasserlinie liegende Eisflächen müssen nach der
        // Wasserkomposition gezeichnet werden. Andernfalls kann die große,
        // transparente Wasserfläche sie wegen ihres eigenen Tiefenwerts
        // überblenden (sichtbar waren dann nur noch die Spitzen am Horizont).
        // Von unten bleibt die Wasserfläche dagegen bewusst vor den Spitzen.
        if (!underwater) {
            triangles += renderPeaks(composedFrame, cameraPos, lights, zPeaks);
        }
        this.dirty = false;

        rebuildScreenBergs(cw, ch);
        this.sparks = (showGlitter && !underwater)
                ? glitter.build(water, waveTime, fieldSize * waterExtent,
                        atmosphere.sunDirection(), camera, cw, ch)
                : new ArrayList<SeaGlitter.Spark>();

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        this.lastTriangles = triangles;
        fireChartRendered(triangles, millis);
    }

    /**
     * Setzt Eis und Wasser tiefenrichtig zusammen.
     *
     * <p><b>Das Kernproblem der Komponente</b>, in zw&ouml;lf Zeilen gel&ouml;st: Die
     * Wasseroberfl&auml;che ist teildurchl&auml;ssig, ein Z-Puffer kennt aber nur
     * "davor" oder "dahinter" und w&uuml;rde alles Untergetauchte schlicht
     * wegschneiden. Getrennte Puffer allein reichen ebenso wenig &mdash; dann l&auml;ge
     * das Wasser blind vor jeder Spitze, was von unten oder bei bewegter See
     * sofort falsch aussieht.</p>
     *
     * <p>Also werden beide Durchl&auml;ufe mit ihren Tiefen aufgehoben und hier pro
     * Pixel verglichen: Liegt das Wasser vorn, wird es mit seiner
     * Fresnel-Deckkraft &uuml;ber das Eis geblendet; liegt das Eis vorn, gewinnt es.
     * Ein vollwertiger, tiefensortierter Transparenzdurchgang &mdash; nur eben f&uuml;r
     * genau eine durchsichtige Fl&auml;che, und deshalb ohne Sortieraufwand.</p>
     */
    private BufferedImage compose(BufferedImage geo, BufferedImage wat,
                                   float[] zg, float[] zw, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] gp = ((java.awt.image.DataBufferInt) geo.getRaster().getDataBuffer()).getData();
        int[] wp = ((java.awt.image.DataBufferInt) wat.getRaster().getDataBuffer()).getData();
        int[] op = ((java.awt.image.DataBufferInt) out.getRaster().getDataBuffer()).getData();

        for (int i = 0; i < op.length; i++) {
            int g = gp[i];
            int s = wp[i];
            boolean hasG = (g >>> 24) != 0;
            boolean hasW = (s >>> 24) != 0;

            if (!hasW) {
                op[i] = g;
            } else if (!hasG || zw[i] < zg[i]) {
                op[i] = srcOver(s, hasG ? g : 0);
            } else {
                op[i] = g;   // Eis liegt vor dem Wasser und ist deckend
            }
        }
        return out;
    }

    /** Standard source-over von {@code src} auf {@code dst}, beide nicht vormultipliziert. */
    private static int srcOver(int src, int dst) {
        int sa = src >>> 24;
        if (sa == 255 || (dst >>> 24) == 0) {
            return src;
        }
        int da = dst >>> 24;
        int oa = sa + da * (255 - sa) / 255;
        if (oa == 0) {
            return 0;
        }
        int r = blendChannel((src >> 16) & 0xFF, sa, (dst >> 16) & 0xFF, da, oa);
        int gg = blendChannel((src >> 8) & 0xFF, sa, (dst >> 8) & 0xFF, da, oa);
        int b = blendChannel(src & 0xFF, sa, dst & 0xFF, da, oa);
        return (oa << 24) | (r << 16) | (gg << 8) | b;
    }

    private static int blendChannel(int sc, int sa, int dc, int da, int oa) {
        int v = (sc * sa + dc * da * (255 - sa) / 255) / oa;
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /** Rendert alle Rumpfteile unterhalb der Wasserlinie. */
    private int renderSubmerged(BufferedImage target, Vec3 cameraPos, List<PointLight> lights) {
        int n = model.getIcebergCount();
        int triangles = 0;
        for (int i = 0; i < n; i++) {
            FIceberg b = model.getIceberg(i);
            FIcebergMeshFactory.Berg mesh = meshFor(b);
            Mat4 place = placementOf(b);

            Color base = FColors.blend(colorFor(b, i), effectiveDeepIce(), 0.55f);
            float heat = (i == hoverIndex) ? hoverProgress : 0f;
            if (heat > 0.01f) {
                base = FColors.lighten(base, 0.28f * heat);
            }
            // Unter Wasser bewusst fast glanzlos: Ein Glanzpunkt setzt eine
            // Luft-Grenzflaeche voraus, die es hier nicht gibt. Mit Specular sieht
            // die Wasserlinien-Schnittflaeche sofort nach lackiertem Blech aus.
            PhongMaterial mat = new PhongMaterial(
                    base, new Color(0xD8, 0xF3, 0xFF),
                    0.46f + 0.25f * heat, 0.95f, 0.10f, 12f);

            UnderwaterShader shader = new UnderwaterShader(
                    new PhongShader(mat, cameraPos, lights, Color.WHITE, ambientIntensity), cameraPos)
                    .deepColor(effectiveDeep())
                    .surfaceY(0f)
                    .depthAbsorption(depthAbsorption)
                    .distanceAbsorption(distanceAbsorption)
                    .caustics(causticStrength, 1.4f, 0.6f)
                    .time(waveTime);

            Rasterizer.render(mesh.below, place, camera.getView(), camera.getProjection(),
                    target, zGeo, shader);
            triangles += mesh.below.triangleCount();
        }
        return triangles;
    }

    /** Rendert die Spitzen &uuml;ber der bereits gezeichneten Wasseroberfl&auml;che. */
    private int renderPeaks(BufferedImage target, Vec3 cameraPos, List<PointLight> lights,
                            float[] zBuffer) {
        int n = model.getIcebergCount();
        int triangles = 0;
        for (int i = 0; i < n; i++) {
            FIceberg b = model.getIceberg(i);
            FIcebergMeshFactory.Berg mesh = meshFor(b);
            Mat4 place = placementOf(b);

            // Ueber Wasser ist Eis vor allem weiss. Die Kategorie- bzw.
            // Verhaeltnisfarbe bleibt als Tonung erhalten, uebernimmt aber nicht -
            // sonst liest sich der Koerper als gefaerbter Kegel und nicht als Eis.
            Color base = FColors.blend(colorFor(b, i), effectiveIce(), 0.72f);
            float heat = (i == hoverIndex) ? hoverProgress : 0f;
            if (heat > 0.01f) {
                base = FColors.lighten(base, 0.3f * heat);
            }
            // Eis ist kaum diffus und stark streuend: hohes Ambient, harter kleiner
            // Glanzpunkt. Ein "normal" beleuchtetes Weiss saehe nach Gips aus.
            PhongMaterial mat = new PhongMaterial(
                    base, Color.WHITE,
                    0.52f + 0.3f * heat, 0.72f, 0.85f, 72f)
                    .withReflection(null, 0.18f, 0.06f);

            Rasterizer.render(mesh.above, place, camera.getView(), camera.getProjection(),
                    target, zBuffer, new PhongShader(mat, cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += mesh.above.triangleCount();
        }
        return triangles;
    }

    /**
     * Modellmatrix eines Eisbergs: Position auf der Welle plus Drehung um die
     * Hochachse.
     *
     * <p>Anders als eine Boje kippt ein Eisberg nicht mit der Wellenflanke &mdash;
     * seine Masse liegt tief unter der Oberfl&auml;che, die D&uuml;nung bewegt ihn kaum.
     * Er hebt und senkt sich nur, und zwar ged&auml;mpft ({@link #setBobbing}). W&uuml;rde
     * er wie eine Boje schaukeln, w&uuml;rde die Darstellung ihre eigene Aussage
     * untergraben: dass da unten sehr viel mehr h&auml;ngt, als man sieht.</p>
     */
    private Mat4 placementOf(FIceberg b) {
        float x = b.getX();
        float z = b.getZ();
        float y = water.heightAt(x, z, waveTime) * bobbing;
        Mat4 m = Mat4.translation(x, y, z);
        if (b.getHeadingDegrees() != 0f) {
            m = m.multiply(Mat4.rotationY((float) Math.toRadians(b.getHeadingDegrees())));
        }
        return m;
    }

    /**
     * Holt oder baut das Meshpaar eines Eisbergs.
     *
     * <p>Der Schl&uuml;ssel enth&auml;lt Form<i>saat</i> und gerundetes Wertverh&auml;ltnis:
     * Solange sich das Verh&auml;ltnis nicht sp&uuml;rbar &auml;ndert, wird nicht neu gebaut.
     * Ohne diesen Cache entst&uuml;nde bei jedem Frame f&uuml;r jeden Posten ein neues
     * Netz &mdash; das Teuerste, was diese Komponente tun k&ouml;nnte.</p>
     */
    private FIcebergMeshFactory.Berg meshFor(FIceberg b) {
        double maxTotal = model.getMaxTotal();
        float sizeNorm = (float) Math.cbrt(Math.max(1e-6, b.total() / maxTotal));
        float r = bergRadius * sizeNorm * b.getScale();

        int ratioKey = (int) Math.round(b.hiddenRatio() * 200);
        int sizeKey = Math.round(r * 100);
        long key = b.getSeed() * 1000003L + ratioKey * 4093L + sizeKey;

        FIcebergMeshFactory.Berg cached = meshCache.get(Long.valueOf(key));
        if (cached == null) {
            cached = FIcebergMeshFactory.build(b.getVisibleValue(), b.getHiddenValue(), r,
                    bergRings, bergSlices, roughness, b.getSeed());
            if (meshCache.size() > 256) {
                meshCache.clear();
            }
            meshCache.put(Long.valueOf(key), cached);
        }
        return cached;
    }

    private PhongMaterial waterMaterial() {
        // Basisfarbe dunkel und mit wenig Diffuse: Wasser ist kaum diffus, fast
        // alles Sichtbare ist Glanz und Spiegelung.
        return new PhongMaterial(
                effectiveWater(), new Color(0xDF, 0xF6, 0xFF),
                0.5f, 0.4f, 1.1f * waterGloss, 150f,
                null, null, null, 1f,
                null, waterReflectivity, 0.02f);
    }

    private List<PointLight> buildLights() {
        FTheme theme = FTheme.getInstance();
        Vec3 sun = atmosphere.sunDirection();
        List<PointLight> lights = new ArrayList<PointLight>(3);

        // Sonne: weit weg, ohne Abstandsdaempfung - praktisch paralleles Licht.
        lights.add(new PointLight(sun.scale(140f), effectiveSun(), sunIntensity, 1f, 0f, 0f));
        // Himmelslicht senkrecht von oben, entsaettigt: gibt dem Eis seine kalte
        // Oberseite, ohne auf dem Wasser einen harten farbigen Fleck zu setzen.
        lights.add(new PointLight(new Vec3(0, 280f, 0),
                FColors.blend(theme.getPrimary(), Color.WHITE, 0.5f),
                skyIntensity, 1f, 0f, 0f));
        // Gegenlicht aus der Sonnengegenrichtung, tief stehend - trennt die
        // Silhouette vom Himmel. Der Akzentton wird kraeftig zur Sonnenfarbe hin
        // aufgehellt: Auf farbigen Bojen traegt reines Weinrot, auf weissem Eis
        // legt es einen blutigen Saum genau dorthin, wo der Blick die Wasserlinie
        // sucht. Aufgehellt liest sich dieselbe Lichtquelle als flach
        // einfallendes Abendlicht.
        lights.add(new PointLight(new Vec3(-sun.x * 100f, 26f, -sun.z * 100f),
                FColors.lighten(FColors.blend(theme.getAccent(), effectiveSun(), 0.62f), 0.2f),
                rimIntensity, 1f, 0f, 0f));
        return lights;
    }

    /**
     * Eigener Lichtsatz f&uuml;r alles unter der Wasserlinie.
     *
     * <p>Der warme Gegenlicht-Akzent, der &uuml;ber Wasser die Silhouette vom Himmel
     * trennt, hat unter Wasser kein Vorbild &mdash; dort gibt es keine tief
     * stehende zweite Lichtquelle. Verwendet man trotzdem denselben Satz, legt
     * sich auf jeder abw&auml;rts gerichteten Fl&auml;che ein warmer Saum, und der
     * Rumpf bekommt genau unterhalb der Wasserlinie einen roten Ring, den
     * niemand erkl&auml;ren kann.</p>
     *
     * <p>Stattdessen: das Sonnenlicht ged&auml;mpft und k&uuml;hler, das Himmelslicht von
     * oben, und eine schwache Aufhellung aus der Tiefe f&uuml;r das von unten
     * zur&uuml;ckgestreute Licht.</p>
     */
    private List<PointLight> buildSubmergedLights() {
        Vec3 sun = atmosphere.sunDirection();
        List<PointLight> lights = new ArrayList<PointLight>(3);
        lights.add(new PointLight(sun.scale(140f),
                FColors.blend(effectiveSun(), Color.WHITE, 0.55f),
                sunIntensity * 0.55f, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(0, 280f, 0),
                FColors.lighten(effectiveDeepIce(), 0.35f),
                skyIntensity * 1.6f, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(0, -220f, 0),
                FColors.darken(effectiveDeep(), 0.1f),
                0.5f, 1f, 0f, 0f));
        return lights;
    }

    private void adjustAdaptiveScale(long millis) {
        if (millis > RENDER_BUDGET_MS * 1.6f) {
            adaptiveScale = Math.max(0.35f, adaptiveScale * 0.88f);
        } else if (millis < RENDER_BUDGET_MS * 0.55f && adaptiveScale < 1f) {
            adaptiveScale = Math.min(1f, adaptiveScale * 1.06f);
        }
    }

    // ============================================================== Projektion

    /** Ein Eisberg in Komponenten-Bildschirmkoordinaten. */
    private static final class ScreenBerg {
        int index;
        FIceberg berg;
        float waterX, waterY;
        float peakX, peakY;
        float keelX, keelY;
        float radius;
        float depth;
        Color color;
    }

    private void rebuildScreenBergs(int cw, int ch) {
        screenBergs.clear();
        int n = model.getIcebergCount();
        if (n == 0 || cw <= 0 || ch <= 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            FIceberg b = model.getIceberg(i);
            FIcebergMeshFactory.Berg mesh = meshFor(b);
            Mat4 place = placementOf(b);

            Vec3 waterPoint = Camera.transformPoint(place, 0, 0, 0);
            Vec3 peak = Camera.transformPoint(place, 0, mesh.freeboard, 0);
            Vec3 keel = Camera.transformPoint(place, 0, -mesh.draft, 0);
            Vec3 edge = Camera.transformPoint(place, mesh.maxRadius, 0, 0);

            float[] w = camera.project(waterPoint, cw, ch);
            float[] p = camera.project(peak, cw, ch);
            float[] k = camera.project(keel, cw, ch);
            float[] e = camera.project(edge, cw, ch);
            if (w == null || p == null || k == null || e == null) {
                continue;
            }
            ScreenBerg sb = new ScreenBerg();
            sb.index = i;
            sb.berg = b;
            sb.waterX = w[0];
            sb.waterY = w[1];
            sb.peakX = p[0];
            sb.peakY = p[1];
            sb.keelX = k[0];
            sb.keelY = k[1];
            sb.depth = w[2];
            sb.color = colorFor(b, i);
            float dx = e[0] - w[0];
            float dy = e[1] - w[1];
            sb.radius = Math.max(3f, (float) Math.sqrt(dx * dx + dy * dy));
            screenBergs.add(sb);
        }
        screenBergs.sort(new Comparator<ScreenBerg>() {
            @Override
            public int compare(ScreenBerg a, ScreenBerg b) {
                return Float.compare(b.depth, a.depth);
            }
        });
    }

    // ============================================================== Painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            boolean underwater = lastUnderwater;

            syncAtmosphereColors();

            if (underwater) {
                atmosphere.paintUnderwaterBackdrop(g2, w, h, lastHorizonY);
                // Das Snell-Fenster: der helle Fleck, durch den von unten die Sonne
                // zu sehen ist. Vor der Geometrie gezeichnet, damit die Koerper es
                // verdecken - genau das macht ihre Masse ablesbar.
                if (showHorizon) {
                    atmosphere.paintSunDisc(g2, w, h, camera);
                }
            } else {
                atmosphere.paintBackdrop(g2, w, h, lastHorizonY);
                if (showStars) {
                    float night = clamp((6f - atmosphere.getSunElevation()) / 12f, 0f, 1f);
                    stars.paint(g2, w, h, lastHorizonY, night, waveTime);
                }
                // Der Dunst liegt hinter der Szene. Nach dem Eis gezeichnet
                // wuerde das Band ab der Horizontlinie auch die sichtbaren
                // Eisanteile ueberdecken.
                if (showHorizon) {
                    atmosphere.paintFogBand(g2, w, h, lastHorizonY);
                }
            }

            if (composedFrame != null) {
                g2.drawImage(composedFrame, 0, 0, w, h, null);
            }
            // Lichtschaechte liegen als Streulicht VOR allem, was im Wasser steht -
            // deshalb nach der Geometrie und nicht dazwischen.
            // Lichtschaechte sind ein Unterwasserphaenomen. Ueber der Oberflaeche
            // gezeichnet wirken sie wie Kratzer auf dem Bild, nicht wie Licht.
            if (showLightShafts && underwater) {
                paintShafts(g2, w, h);
            }

            if (!underwater) {
                if (showHorizon) {
                    atmosphere.paintSunDisc(g2, w, h, camera);
                }
                if (showGlitter) {
                    glitter.paint(g2, sparks, FColors.lighten(effectiveSun(), 0.45f));
                }
            }

            paintBergOverlay(g2, underwater);
            if (showTooltip && hoverIndex >= 0 && hoverProgress > 0.02f) {
                paintTooltip(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }

    /**
     * Zeichnet die Lichtsch&auml;chte f&uuml;r eine Kamera unter Wasser.
     *
     * <p>Sie setzen am oberen Bildrand an, nicht an der Horizontlinie: Von unten
     * gesehen liegt die Wasseroberfl&auml;che <i>&uuml;ber</i> dem Betrachter und f&uuml;llt
     * alles oberhalb des Horizonts &mdash; bei aufw&auml;rts gerichteter Kamera also
     * das ganze Bild. An der Horizontlinie anzusetzen w&uuml;rde sie genau dorthin
     * schieben, wo sie nicht hingeh&ouml;ren, und bei steilem Aufblick ganz aus dem
     * Bild schieben.</p>
     */
    private void paintShafts(Graphics2D g2, int w, int h) {
        float[] sun = camera.project(atmosphere.sunDirection().scale(200f), w, h);
        float originX = (sun != null) ? sun[0] : w * 0.5f;
        shafts.paint(g2, w, h, originX, 0f, waveTime);
    }

    /** Wasserlinien-Schimmer, Statusring, Auswahl und Beschriftung. */
    private void paintBergOverlay(Graphics2D g2, boolean underwater) {
        if (screenBergs.isEmpty()) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        Graphics2D gg = (Graphics2D) g2.create();
        List<float[]> taken = new ArrayList<float[]>();
        try {
            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm = gg.getFontMetrics();

            for (int i = 0; i < screenBergs.size(); i++) {
                ScreenBerg sb = screenBergs.get(i);
                boolean hot = (sb.index == hoverIndex);
                boolean sel = (sb.index == selectedIndex);
                float heat = hot ? hoverProgress : 0f;

                if (showWaterline && !underwater) {
                    // Duenne helle Ellipse genau auf der Wasserlinie: sie trennt die
                    // beiden Anteile optisch, ohne eine Achse zu behaupten.
                    float rx = sb.radius * 0.82f;
                    float ry = Math.max(1.6f, sb.radius * 0.22f);
                    gg.setStroke(new BasicStroke(1.1f));
                    gg.setColor(FColors.withAlpha(FColors.lighten(sb.color, 0.55f), 90 + Math.round(70 * heat)));
                    gg.draw(new Ellipse2D.Float(sb.waterX - rx, sb.waterY - ry, rx * 2, ry * 2));
                }

                if (sel || heat > 0.01f) {
                    float r = sb.radius * (1.05f + 0.12f * heat);
                    gg.setStroke(new BasicStroke(sel ? 1.8f : 1.2f));
                    gg.setColor(FColors.withAlpha(sb.berg.getStatus().getColor(),
                            sel ? 200 : Math.round(150 * heat)));
                    gg.draw(new Ellipse2D.Float(sb.waterX - r, sb.waterY - r * 0.28f,
                            r * 2, r * 0.56f));
                    // Lotlinie vom Kiel zur Spitze - macht die verborgene Tiefe
                    // auch dann ablesbar, wenn das Wasser gerade spiegelt.
                    gg.setColor(FColors.withAlpha(sb.berg.getStatus().getColor(),
                            Math.round(110 * Math.max(heat, sel ? 0.8f : 0f))));
                    gg.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            1f, new float[] { 3f, 4f }, 0f));
                    gg.draw(new Line2D.Float(sb.peakX, sb.peakY, sb.keelX, sb.keelY));
                }

                if (showLabels) {
                    String text = sb.berg.displayName();
                    int tw = fm.stringWidth(text);
                    float lx = sb.peakX - tw * 0.5f;
                    float ly = sb.peakY - 8f;
                    // Ueberdeckte Beschriftungen nach oben ausweichen lassen. Bewusst
                    // erst nach oben und dann gar nicht: Ein Name, der sich weit von
                    // seiner Spitze entfernt, ist schlimmer als gar kein Name.
                    ly = dodge(taken, lx - 4, ly - fm.getAscent() - 2, tw + 8, fm.getHeight())
                            + fm.getAscent() + 2;
                    if (Float.isNaN(ly)) {
                        continue;
                    }
                    int alpha = 150 + Math.round(105 * heat);
                    gg.setColor(FColors.withAlpha(theme.getBackground(), Math.round(alpha * 0.55f)));
                    gg.fill(new RoundRectangle2D.Float(lx - 4, ly - fm.getAscent() - 2,
                            tw + 8, fm.getHeight(), 6, 6));
                    gg.setColor(FColors.withAlpha(theme.getText(), alpha));
                    gg.drawString(text, lx, ly);

                    float dot = 2.6f;
                    gg.setColor(sb.berg.getStatus().getColor());
                    gg.fill(new Ellipse2D.Float(lx - 9, ly - fm.getAscent() * 0.5f - dot,
                            dot * 2, dot * 2));
                }
            }
        } finally {
            gg.dispose();
        }
    }

    /**
     * Sucht ein freies Y f&uuml;r ein Beschriftungsfeld, indem es schrittweise nach
     * oben ausweicht, und vermerkt den belegten Platz.
     *
     * @return das gefundene Y oder {@link Float#NaN}, wenn kein Platz frei ist
     */
    private static float dodge(List<float[]> taken, float x, float y, float w, float h) {
        for (int attempt = 0; attempt < 6; attempt++) {
            float ty = y - attempt * (h + 2f);
            boolean free = true;
            for (int i = 0; i < taken.size(); i++) {
                float[] r = taken.get(i);
                if (x < r[0] + r[2] && x + w > r[0] && ty < r[1] + r[3] && ty + h > r[1]) {
                    free = false;
                    break;
                }
            }
            if (free) {
                taken.add(new float[] { x, ty, w, h });
                return ty;
            }
        }
        return Float.NaN;
    }

    private void paintTooltip(Graphics2D g2, int w, int h) {
        ScreenBerg sb = findScreenBerg(hoverIndex);
        if (sb == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FIceberg b = sb.berg;
        String unit = model.getValueUnit() == null ? "" : " " + model.getValueUnit();

        List<String> lines = new ArrayList<String>();
        lines.add(b.displayName());
        if (b.getCategory() != null && !b.getCategory().isEmpty()) {
            lines.add(b.getCategory() + " – " + b.getStatus().getLabel());
        } else {
            lines.add(b.getStatus().getLabel());
        }
        lines.add("Sichtbar: " + VALUE_FORMAT.format(b.getVisibleValue()) + unit);
        lines.add("Verborgen: " + VALUE_FORMAT.format(b.getHiddenValue()) + unit
                + "  (" + PERCENT_FORMAT.format(b.hiddenRatio() * 100) + " %)");
        if (b.getInfo() != null && !b.getInfo().isEmpty()) {
            lines.add(b.getInfo());
        }

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm = gg.getFontMetrics();
            int pad = 9;
            int lh = fm.getHeight();
            int tw = 0;
            for (int i = 0; i < lines.size(); i++) {
                tw = Math.max(tw, fm.stringWidth(lines.get(i)));
            }
            int bw = tw + pad * 2;
            int bh = lh * lines.size() + pad * 2;

            float bx = clamp(sb.peakX + 16, 4, Math.max(4, w - bw - 4));
            float by = clamp(sb.peakY - bh - 10, 4, Math.max(4, h - bh - 4));

            gg.setColor(FColors.withAlpha(theme.getBackground(), 232));
            gg.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 10, 10));
            gg.setColor(FColors.withAlpha(b.getStatus().getColor(), 190));
            gg.setStroke(new BasicStroke(1.2f));
            gg.draw(new RoundRectangle2D.Float(bx, by, bw, bh, 10, 10));

            float ty = by + pad + fm.getAscent();
            for (int i = 0; i < lines.size(); i++) {
                gg.setColor(i == 0 ? theme.getText() : theme.getTextMuted());
                gg.drawString(lines.get(i), bx + pad, ty);
                ty += lh;
            }
        } finally {
            gg.dispose();
        }
    }

    // ============================================================== Interaktion

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                dragging = true;
                dragX = e.getX();
                dragY = e.getY();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                handleClick(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!interactive || !dragging) {
                    return;
                }
                int dx = e.getX() - dragX;
                int dy = e.getY() - dragY;
                dragX = e.getX();
                dragY = e.getY();
                camera.setYaw(camera.getYaw() + dx * 0.35f);
                camera.setPitch(clamp(camera.getPitch() - dy * 0.28f, MIN_PITCH, MAX_PITCH));
                markDirty();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (interactive) {
                    updateHover(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                updateHover(-1000, -1000);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (!interactive) {
                    return;
                }
                setDistance(camera.getDistance() * (float) Math.pow(1.1, e.getPreciseWheelRotation()));
            }
        });
    }

    private void updateHover(int x, int y) {
        int idx = pickIceberg(x, y);
        if (idx != hoverIndex) {
            hoverIndex = idx;
            fireIcebergHovered(idx, idx >= 0 ? model.getIceberg(idx) : null);
            markDirty();
        }
    }

    /**
     * Findet den Eisberg an einer Bildschirmposition.
     *
     * <p>Getestet wird gegen einen aufrechten Streifen zwischen Kiel und Spitze
     * mit der projizierten Breite des K&ouml;rpers &mdash; also gegen die gesamte
     * Silhouette, nicht nur den sichtbaren Teil. Wer auf die verborgene Masse
     * unter Wasser klickt, meint denselben Posten.</p>
     *
     * @return Index im Model oder -1
     */
    public int pickIceberg(int x, int y) {
        int best = -1;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < screenBergs.size(); i++) {
            ScreenBerg sb = screenBergs.get(i);
            float top = Math.min(sb.peakY, sb.keelY);
            float bottom = Math.max(sb.peakY, sb.keelY);
            if (y < top - 6 || y > bottom + 6) {
                continue;
            }
            if (Math.abs(x - sb.waterX) > sb.radius) {
                continue;
            }
            if (sb.depth < bestDepth) {
                bestDepth = sb.depth;
                best = sb.index;
            }
        }
        return best;
    }

    private void handleClick(int x, int y) {
        int idx = pickIceberg(x, y);
        selectedIndex = idx;
        if (idx >= 0) {
            fireIcebergSelected(idx, model.getIceberg(idx));
        }
        repaint();
    }

    /**
     * Wo ein Eisberg nach dem letzten Bild auf dem Schirm steht (an der
     * Wasserlinie), in Komponenten-Koordinaten; {@code null}, wenn er nicht im
     * Bild ist oder noch nicht gerendert wurde.
     */
    public java.awt.Point getIcebergLocation(int index) {
        ScreenBerg sb = findScreenBerg(index);
        return sb == null ? null : new java.awt.Point(Math.round(sb.waterX), Math.round(sb.waterY));
    }

    /** F&uuml;r Tests: ein Klick an dieser Stelle, wie mit der Maus. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    private ScreenBerg findScreenBerg(int index) {
        for (int i = 0; i < screenBergs.size(); i++) {
            if (screenBergs.get(i).index == index) {
                return screenBergs.get(i);
            }
        }
        return null;
    }

    // ============================================================== Farben

    /**
     * Farbe eines Eisbergs: ausdr&uuml;cklich gesetzt, sonst nach Kategorie, sonst
     * nach dem verborgenen Anteil.
     *
     * <p>Der letzte Fall ist der interessante: Je mehr unter Wasser liegt, desto
     * weiter wandert die Farbe von K&uuml;hlwei&szlig; ins Tiefe. Damit ist die Kernaussage
     * schon aus einer Kachelvorschau ablesbar, in der man die Proportionen kaum
     * erkennt.</p>
     */
    public Color colorFor(FIceberg b, int index) {
        if (b.getColor() != null) {
            return b.getColor();
        }
        String cat = b.getCategory();
        if (cat != null && !cat.isEmpty()) {
            Map<String, Integer> idx = ensureCategoryIndex();
            Integer pos = idx.get(cat);
            if (pos != null) {
                int n = Math.max(1, idx.size());
                return rampColor(n == 1 ? 0.5f : pos.floatValue() / (n - 1));
            }
        }
        return rampColor((float) b.hiddenRatio());
    }

    /** Farbrampe von hellem Eis &uuml;ber T&uuml;rkis zum Tiefblau des Themes. */
    public Color rampColor(float t) {
        FTheme theme = FTheme.getInstance();
        float k = clamp(t, 0f, 1f);
        Color pale = effectiveIce();
        Color mid = FColors.blend(theme.getPrimary(), Color.WHITE, 0.4f);
        Color deep = FColors.blend(theme.getPrimary(), theme.getBackground(), 0.55f);
        return (k < 0.5f)
                ? FColors.blend(pale, mid, k * 2f)
                : FColors.blend(mid, deep, (k - 0.5f) * 2f);
    }

    private Map<String, Integer> ensureCategoryIndex() {
        if (categoryIndex != null) {
            return categoryIndex;
        }
        Map<String, Integer> map = new HashMap<String, Integer>();
        int next = 0;
        for (int i = 0; i < model.getIcebergCount(); i++) {
            String c = model.getIceberg(i).getCategory();
            if (c != null && !c.isEmpty() && !map.containsKey(c)) {
                map.put(c, Integer.valueOf(next++));
            }
        }
        categoryIndex = map;
        return map;
    }

    /** Legt die Themefarben auf die Atmosph&auml;re, soweit nicht ausdr&uuml;cklich gesetzt. */
    private void syncAtmosphereColors() {
        atmosphere.setSkyTop(FTheme.getInstance().getBackground());
        atmosphere.setHorizonColor(effectiveHorizon());
        atmosphere.setDeepColor(effectiveDeep());
        atmosphere.setSunColor(effectiveSun());
    }

    private Color effectiveIce() {
        return iceColor != null ? iceColor : new Color(0xE8, 0xF6, 0xFA);
    }

    private Color effectiveDeepIce() {
        return deepIceColor != null ? deepIceColor : new Color(0x7C, 0xD4, 0xDB);
    }

    private Color effectiveWater() {
        if (waterColor != null) {
            return waterColor;
        }
        FTheme theme = FTheme.getInstance();
        return FColors.darken(FColors.blend(theme.getPrimary(), theme.getBackground(), 0.68f), 0.12f);
    }

    private Color effectiveHorizon() {
        if (horizonColor != null) {
            return horizonColor;
        }
        FTheme theme = FTheme.getInstance();
        return FColors.blend(FColors.blend(theme.getPrimary(), Color.WHITE, 0.34f),
                theme.getBackground(), 0.42f);
    }

    private Color effectiveDeep() {
        if (deepColor != null) {
            return deepColor;
        }
        FTheme theme = FTheme.getInstance();
        return FColors.darken(FColors.blend(theme.getPrimary(), theme.getBackground(), 0.5f), 0.42f);
    }

    private Color effectiveSun() {
        return sunColor != null ? sunColor : new Color(0xFF, 0xD9, 0x9E);
    }

    // ============================================================== Events

    private void fireChartRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).chartRendered(tris, millis);
        }
    }

    private void fireIcebergSelected(int index, FIceberg b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).icebergSelected(index, b);
        }
    }

    private void fireIcebergHovered(int index, FIceberg b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).icebergHovered(index, b);
        }
    }

    private void fireWaterlineCrossed(boolean underwater) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).waterlineCrossed(underwater);
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
