package com.dan.fdepthsounder;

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
import com.dan.rayphong.water.LightShafts;
import com.dan.rayphong.water.UnderwaterShader;
import com.dan.rayphong.water.WaterSurface;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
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
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>FDepthSounder</b> &mdash; eine Zeitreihe als Echolot-Querschnitt.
 *
 * <h3>Was hier gelesen wird</h3>
 * <p>Nicht "wie hoch ist der Wert", sondern <b>"wie viel Luft ist noch da"</b>.
 * Die Wassers&auml;ule zwischen Grund und Oberfl&auml;che ist die freie Kapazit&auml;t; sie
 * ist als Abstand unmittelbar sichtbar, w&auml;hrend ein Liniendiagramm ihn
 * ausrechnen l&auml;sst.</p>
 * <ul>
 *   <li><b>Grundlast &rarr; Meeresboden.</b> Steigt sie, kommt der Grund herauf.
 *       Eine Untiefe ist ohne Legende lesbar &mdash; dort wird es eng.</li>
 *   <li><b>Spitzen &rarr; Schw&auml;rme</b> &uuml;ber dem Grund. Sie stehen auf dem
 *       Sockel, den die Grundlast bildet, und genau dieses Aufeinander ist die
 *       Aussage: Dieselbe Spitze ist harmlos &uuml;ber tiefem Grund und kritisch
 *       &uuml;ber einer Untiefe.</li>
 * </ul>
 *
 * <h3>Warum mehrere Spuren hintereinander</h3>
 * <p>Der Querschnitt steht im Raum, dahinter gestaffelt die &auml;lteren Profile wie
 * Kielwasserspuren. Damit beantwortet dasselbe Bild zwei Fragen zugleich: wie es
 * jetzt aussieht, und ob der Grund fr&uuml;her tiefer lag. Voraussetzung ist ein
 * <b>gemeinsamer Ma&szlig;stab</b> &mdash; siehe {@link FDepthSounderModel#getScale()};
 * pro Spur normiert w&auml;ren alle B&ouml;den gleich hoch und die Staffelung sinnlos.</p>
 *
 * <h3>Die Kamera steht im Wasser</h3>
 * <p>Ein Querschnitt l&auml;sst sich nur von unterhalb der Oberfl&auml;che betrachten.
 * Damit greift dieselbe Maschinerie, die schon der Eisberg-Tauchblick benutzt:
 * {@link UnderwaterShader} f&uuml;r Absorption und Kaustiken,
 * {@link Atmosphere#paintUnderwaterBackdrop} f&uuml;r die S&auml;ule &uuml;ber dem Bild und
 * {@link LightShafts} f&uuml;r das einfallende Licht.</p>
 *
 * @author com.dan
 */
public class FDepthSounder extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int TICK_MS = 33;
    private static final long RENDER_BUDGET_MS = 45;

    private static final float MIN_PITCH_DEG = -22f;
    private static final float MAX_PITCH_DEG = 46f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");
    private static final DecimalFormat PCT_FORMAT = new DecimalFormat("#,##0");

    // ------------------------------------------------------------ Bausteine

    private FDepthSounderModel model = new DefaultFDepthSounderModel();
    private final Atmosphere atmosphere = new Atmosphere();
    private final LightShafts shafts = new LightShafts();
    private final WaterSurface water = new WaterSurface();
    private final Camera camera = new Camera();

    // ------------------------------------------------------------ Profil

    private float profileLength = 16f;
    private float columnDepth = 6.5f;
    private float trackWidth = 1.5f;
    private float trackGap = 3.2f;
    private int subdiv = 6;
    private int zSteps = 2;
    private float floorRoughness = 0.06f;

    // ------------------------------------------------------------ Schw&auml;rme

    private boolean showSwarms = true;
    private int swarmDetail = 3;
    private int swarmDensity = 4;
    private float swarmSize = 0.16f;
    private float swarmSpread = 0.55f;

    // ------------------------------------------------------------ Wasser

    private float depthAbsorption = 0.12f;
    private float distanceAbsorption = 0.022f;
    private float causticStrength = 0.4f;
    private boolean showShafts = true;

    // ------------------------------------------------------------ Licht

    private float sunAzimuth = 200f;
    private float sunElevation = 52f;
    private float sunIntensity = 1.6f;
    private float fillIntensity = 0.5f;
    private float ambientIntensity = 0.3f;

    // ------------------------------------------------------------ Schalter

    private boolean showWaterline = true;
    private boolean showScale = true;
    private boolean showLabels = true;
    private boolean showTooltip = true;
    private boolean showHud = true;
    private boolean hudShowsWorst = false;
    private boolean animated = true;
    private boolean interactive = true;
    private boolean autoOrbit = false;
    private float autoOrbitSpeed = 3f;
    private float renderScale = 0.85f;

    // ------------------------------------------------------------ Farben

    private Color floorColor;
    private Color swarmColor;
    private Color deepColor;
    private Color surfaceColor;

    // ------------------------------------------------------------ Live-Zustand

    private float time = 0f;
    private transient float adaptiveScale = 1f;
    private transient long lastTickNanos = System.nanoTime();
    private transient boolean dirty = true;

    private transient BufferedImage frame;
    private transient float[] zBuffer;
    private transient int zW = -1;
    private transient int zH = -1;

    private transient int lastTriangles;
    private transient Mesh blobMesh;
    private transient final Map<Integer, Mesh> terraceCache = new HashMap<Integer, Mesh>();
    private transient final List<ScreenSounding> screen = new ArrayList<ScreenSounding>();
    private transient FTrackStatus[] lastStatus = new FTrackStatus[0];

    private transient int hoverTrack = -1;
    private transient int hoverSounding = -1;
    private transient int selTrack = -1;
    private transient int selSounding = -1;
    private transient float hoverProgress = 0f;
    private transient boolean dragging;
    private transient int dragX, dragY;

    private transient Timer timer;

    private transient final List<FDepthSounderListener> listeners =
            new ArrayList<FDepthSounderListener>();

    private transient final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            terraceCache.clear();
            checkStatusChanges();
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

    public FDepthSounder() {
        setOpaque(true);
        setDoubleBuffered(true);

        camera.setFovY(42f);
        camera.setNear(0.08f);
        camera.setFar(500f);
        // Deutlich schraeg statt frontal: Erst aus diesem Winkel sieht man die
        // Staffelung als Staffelung. Frontal liegen die aelteren Profile exakt
        // hinter dem juengsten und sind schlicht nicht da.
        camera.setYaw(22f);
        camera.setPitch(17f);
        camera.setDistance(19f);
        syncTarget();

        atmosphere.setSunAzimuth(sunAzimuth);
        atmosphere.setSunElevation(sunElevation);
        atmosphere.setSunHaloScale(0.3f);
        // Zurueckhaltend dosiert: Die Schaechte sollen die Wassersaeule beleben,
        // nicht das Profil ueberdecken - hier liegen die Daten, nicht dort.
        shafts.setIntensity(0.26f);
        shafts.setCount(7);
        shafts.setSpread(0.95f);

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
        lastTickNanos = System.nanoTime();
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
        return isPreferredSizeSet() ? super.getPreferredSize() : new Dimension(900, 520);
    }

    // ============================================================== Properties

    public FDepthSounderModel getModel() {
        return model;
    }

    public void setModel(FDepthSounderModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        this.hoverTrack = -1;
        this.hoverSounding = -1;
        this.selTrack = -1;
        this.selSounding = -1;
        this.lastStatus = new FTrackStatus[0];
        terraceCache.clear();
        checkStatusChanges();
        markDirty();
    }

    public Atmosphere getAtmosphere() { return atmosphere; }

    public LightShafts getLightShafts() { return shafts; }

    /** Das Wellenfeld der Oberfl&auml;che &mdash; hier nur f&uuml;r die Wasserlinie genutzt. */
    public WaterSurface getWaterSurface() { return water; }

    public Camera getCamera() { return camera; }

    // ---- Kamera

    public float getYaw() { return camera.getYaw(); }

    public void setYaw(float degrees) { camera.setYaw(degrees); markDirty(); }

    public float getPitch() { return camera.getPitch(); }

    /** Blickwinkel in Grad (-22..46); negativ blickt von unten zur Oberfl&auml;che hinauf. */
    public void setPitch(float degrees) {
        camera.setPitch(clamp(degrees, MIN_PITCH_DEG, MAX_PITCH_DEG));
        markDirty();
    }

    public float getDistance() { return camera.getDistance(); }

    public void setDistance(float distance) {
        camera.setDistance(clamp(distance, 4f, 90f));
        markDirty();
    }

    public boolean isAutoOrbit() { return autoOrbit; }

    public void setAutoOrbit(boolean b) { this.autoOrbit = b; markDirty(); }

    public float getAutoOrbitSpeed() { return autoOrbitSpeed; }

    public void setAutoOrbitSpeed(float v) { this.autoOrbitSpeed = v; }

    // ---- Profil

    public float getProfileLength() { return profileLength; }

    /** L&auml;nge der Zeitachse in Weltkoordinaten. */
    public void setProfileLength(float v) {
        this.profileLength = clamp(v, 2f, 120f);
        terraceCache.clear();
        syncTarget();
        markDirty();
    }

    public float getColumnDepth() { return columnDepth; }

    /** Tiefe der Wassers&auml;ule &mdash; die volle Skala von der Oberfl&auml;che bis zum tiefsten Grund. */
    public void setColumnDepth(float v) {
        this.columnDepth = clamp(v, 1f, 60f);
        terraceCache.clear();
        syncTarget();
        markDirty();
    }

    public float getTrackWidth() { return trackWidth; }

    public void setTrackWidth(float v) {
        this.trackWidth = clamp(v, 0.1f, 20f);
        terraceCache.clear();
        markDirty();
    }

    public float getTrackGap() { return trackGap; }

    /** Abstand zwischen zwei gestaffelten Spuren. */
    public void setTrackGap(float v) {
        this.trackGap = clamp(v, 0f, 20f);
        markDirty();
    }

    public int getSubdiv() { return subdiv; }

    /** Zwischenschritte je Messabschnitt &mdash; gl&auml;ttet die Bodenkontur. */
    public void setSubdiv(int v) {
        this.subdiv = (int) clamp(v, 1, 24);
        terraceCache.clear();
        markDirty();
    }

    public int getZSteps() { return zSteps; }

    public void setZSteps(int v) {
        this.zSteps = (int) clamp(v, 1, 12);
        terraceCache.clear();
        markDirty();
    }

    public float getFloorRoughness() { return floorRoughness; }

    public void setFloorRoughness(float v) {
        this.floorRoughness = clamp(v, 0f, 1f);
        terraceCache.clear();
        markDirty();
    }

    // ---- Schw&auml;rme

    public boolean isShowSwarms() { return showSwarms; }

    public void setShowSwarms(boolean b) { this.showSwarms = b; markDirty(); }

    public int getSwarmDetail() { return swarmDetail; }

    public void setSwarmDetail(int v) {
        this.swarmDetail = (int) clamp(v, 2, 8);
        blobMesh = null;
        markDirty();
    }

    public int getSwarmDensity() { return swarmDensity; }

    /** Gr&ouml;&szlig;te Anzahl Brocken je Lotung. */
    public void setSwarmDensity(int v) {
        this.swarmDensity = (int) clamp(v, 1, 12);
        markDirty();
    }

    public float getSwarmSize() { return swarmSize; }

    public void setSwarmSize(float v) { this.swarmSize = clamp(v, 0.02f, 2f); markDirty(); }

    public float getSwarmSpread() { return swarmSpread; }

    /** Wie weit sich ein Schwarm um seinen Lotpunkt verteilt. */
    public void setSwarmSpread(float v) { this.swarmSpread = clamp(v, 0f, 2f); markDirty(); }

    // ---- Wasser

    public float getDepthAbsorption() { return depthAbsorption; }

    public void setDepthAbsorption(float v) { this.depthAbsorption = clamp(v, 0f, 2f); markDirty(); }

    public float getDistanceAbsorption() { return distanceAbsorption; }

    public void setDistanceAbsorption(float v) { this.distanceAbsorption = clamp(v, 0f, 1f); markDirty(); }

    public float getCausticStrength() { return causticStrength; }

    public void setCausticStrength(float v) { this.causticStrength = clamp(v, 0f, 2f); markDirty(); }

    public boolean isShowShafts() { return showShafts; }

    public void setShowShafts(boolean b) { this.showShafts = b; repaint(); }

    // ---- Licht

    public float getSunAzimuth() { return sunAzimuth; }

    public void setSunAzimuth(float degrees) {
        this.sunAzimuth = degrees;
        atmosphere.setSunAzimuth(degrees);
        markDirty();
    }

    public float getSunElevation() { return sunElevation; }

    public void setSunElevation(float degrees) {
        this.sunElevation = degrees;
        atmosphere.setSunElevation(degrees);
        markDirty();
    }

    public float getSunIntensity() { return sunIntensity; }

    public void setSunIntensity(float v) { this.sunIntensity = Math.max(0f, v); markDirty(); }

    public float getFillIntensity() { return fillIntensity; }

    public void setFillIntensity(float v) { this.fillIntensity = Math.max(0f, v); markDirty(); }

    public float getAmbientIntensity() { return ambientIntensity; }

    public void setAmbientIntensity(float v) { this.ambientIntensity = Math.max(0f, v); markDirty(); }

    // ---- Schalter

    public boolean isShowWaterline() { return showWaterline; }

    public void setShowWaterline(boolean b) { this.showWaterline = b; repaint(); }

    public boolean isShowScale() { return showScale; }

    /** Tiefenskala am linken Rand. */
    public void setShowScale(boolean b) { this.showScale = b; repaint(); }

    public boolean isShowLabels() { return showLabels; }

    public void setShowLabels(boolean b) { this.showLabels = b; repaint(); }

    public boolean isShowTooltip() { return showTooltip; }

    public void setShowTooltip(boolean b) { this.showTooltip = b; repaint(); }

    public boolean isShowHud() { return showHud; }

    /**
     * Wovon die Anzeige unten spricht: {@code false} (Vorgabe) von der vordersten
     * Spur; {@code true} von der gew&auml;hlten Spur, ohne Auswahl von der mit dem
     * wenigsten freien Wasser. Das passt, wenn die Spuren nicht &auml;ltere Profile
     * derselben Reihe sind, sondern verschiedene Reihen nebeneinander.
     */
    public boolean isHudShowsWorst() { return hudShowsWorst; }

    public void setHudShowsWorst(boolean b) { this.hudShowsWorst = b; repaint(); }

    public void setShowHud(boolean b) { this.showHud = b; repaint(); }

    public boolean isAnimated() { return animated; }

    public void setAnimated(boolean b) { this.animated = b; markDirty(); }

    public boolean isInteractive() { return interactive; }

    public void setInteractive(boolean b) { this.interactive = b; }

    public float getRenderScale() { return renderScale; }

    public void setRenderScale(float v) { this.renderScale = clamp(v, 0.2f, 1f); markDirty(); }

    // ---- Farben

    public Color getFloorColor() { return floorColor; }

    public void setFloorColor(Color c) { this.floorColor = c; markDirty(); }

    public Color getSwarmColor() { return swarmColor; }

    public void setSwarmColor(Color c) { this.swarmColor = c; markDirty(); }

    public Color getDeepColor() { return deepColor; }

    public void setDeepColor(Color c) { this.deepColor = c; markDirty(); }

    public Color getSurfaceColor() { return surfaceColor; }

    public void setSurfaceColor(Color c) { this.surfaceColor = c; markDirty(); }

    // ---- Zustand

    public float getTime() { return time; }

    public void setTime(float seconds) { this.time = seconds; markDirty(); }

    public int getHoveredTrack() { return hoverTrack; }

    public int getHoveredSounding() { return hoverSounding; }

    public int getSelectedTrack() { return selTrack; }

    public int getSelectedSounding() { return selSounding; }

    /**
     * W&auml;hlt eine Lotung, ohne es den Zuh&ouml;rern zu melden. Mit
     * {@code sounding = -1} gilt die ganze Spur als gew&auml;hlt; {@code track = -1}
     * hebt die Auswahl auf.
     */
    public void setSelection(int track, int sounding) {
        boolean okTrack = track >= 0 && track < model.getTrackCount();
        boolean okSounding = okTrack && sounding >= 0 && sounding < model.getTrack(track).getSoundingCount();
        this.selTrack = okTrack ? track : -1;
        this.selSounding = okSounding ? sounding : -1;
        repaint();
    }

    /**
     * Wo eine Lotung nach dem letzten Bild auf dem Schirm steht (Mitte zwischen
     * Grund und Spitze), in Komponenten-Koordinaten; {@code null}, wenn sie nicht
     * im Bild ist oder noch nicht gerendert wurde.
     */
    public java.awt.Point getSoundingLocation(int track, int sounding) {
        ScreenSounding ss = find(track, sounding);
        if (ss == null) {
            return null;
        }
        return new java.awt.Point(Math.round((ss.floorX + ss.topX) / 2f), Math.round((ss.floorY + ss.topY) / 2f));
    }

    /** F&uuml;r Tests: ein Klick an dieser Stelle, wie mit der Maus. */
    public void simulateClickForTest(int x, int y) {
        handleClick(x, y);
    }

    private void handleClick(int x, int y) {
        ScreenSounding ss = pick(x, y);
        if (ss != null) {
            selTrack = ss.track;
            selSounding = ss.index;
            fireSelected(ss.track, ss.index, ss.sounding);
        } else {
            selTrack = -1;
            selSounding = -1;
        }
        repaint();
    }

    public int getLastTriangleCount() { return lastTriangles; }

    public void addFDepthSounderListener(FDepthSounderListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFDepthSounderListener(FDepthSounderListener l) {
        listeners.remove(l);
    }

    public void markDirty() {
        dirty = true;
        repaint();
    }

    // ============================================================== Geometrie

    /** Weltkoordinate der Wassertiefe f&uuml;r einen normierten Wert 0..1. */
    private float depthOf(double value) {
        double sc = model.getScale();
        float k = (float) clamp((float) (value / (sc < 1e-9 ? 1d : sc)), 0f, 1f);
        return -columnDepth * (1f - k);
    }

    /** Mittlere z-Lage einer Spur; Index 0 liegt vorn. */
    private float trackZ(int index) {
        return -index * (trackWidth + trackGap);
    }

    private float dx() {
        int n = maxSoundings();
        return (n <= 1) ? profileLength : profileLength / (n - 1);
    }

    private int maxSoundings() {
        int n = 0;
        for (int i = 0; i < model.getTrackCount(); i++) {
            n = Math.max(n, model.getTrack(i).getSoundingCount());
        }
        return n;
    }

    private void syncTarget() {
        camera.setTarget(new Vec3(0f, -columnDepth * 0.52f, -profileLength * 0.02f));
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
            time += dt;
            dirty = true;
        }
        if (autoOrbit && !dragging) {
            camera.setYawRadians(camera.getYawRadians() + (float) Math.toRadians(autoOrbitSpeed) * dt);
            dirty = true;
        }

        float target = (hoverSounding >= 0) ? 1f : 0f;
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

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zBuffer == null || zW != rw || zH != rh) {
            zBuffer = new float[rw * rh];
            zW = rw;
            zH = rh;
        }
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);

        List<PointLight> lights = buildLights();
        int triangles = 0;

        // Von hinten nach vorn: der Z-Puffer braucht das nicht, aber bei gleicher
        // Tiefe gewinnt so die juengere Spur - und die soll gewinnen.
        for (int t = model.getTrackCount() - 1; t >= 0; t--) {
            triangles += renderTrack(image, t, cameraPos, lights);
        }

        this.frame = image;
        this.dirty = false;
        rebuildScreen(cw, ch);

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        this.lastTriangles = triangles;
        fireRendered(triangles, millis);
    }

    private int renderTrack(BufferedImage image, int index, Vec3 cameraPos, List<PointLight> lights) {
        FSoundingTrack track = model.getTrack(index);
        int n = track.getSoundingCount();
        if (n < 2) {
            return 0;
        }
        float z = trackZ(index);
        float zFront = z + trackWidth * 0.5f;
        float zBack = z - trackWidth * 0.5f;
        // Nur ein flacher Sockel unter dem Grund. Ein Block bis weit hinunter
        // waere eine Wand, die den halben Bildausschnitt fuellt und dabei nichts
        // aussagt - unter dem Grund gibt es keine Daten mehr.
        float bottom = -columnDepth * 1.06f;
        float step = dx();
        float x0 = -profileLength * 0.5f;

        Mesh terrace = terraceFor(index, track, x0, step, zFront, zBack, bottom);
        Color floor = floorColorFor(index, track);

        UnderwaterShader floorShader = underwater(
                new PhongShader(new PhongMaterial(floor, new Color(0x9F, 0xB6, 0xC4),
                        0.3f, 0.92f, 0.16f, 14f),
                        cameraPos, lights, Color.WHITE, ambientIntensity), cameraPos);
        Rasterizer.render(terrace, Mat4.identity(), camera.getView(), camera.getProjection(),
                image, zBuffer, floorShader);
        int triangles = terrace.triangleCount();

        if (showSwarms) {
            triangles += renderSwarms(image, index, track, x0, step, z, cameraPos, lights);
        }
        return triangles;
    }

    /**
     * Die Schw&auml;rme &uuml;ber dem Grund.
     *
     * <p>Jede Spitze wird zu mehreren kleinen K&ouml;rpern statt zu einem gro&szlig;en.
     * Ein Einzelk&ouml;rper w&uuml;chse mit der dritten Wurzel des Werts und w&auml;re damit
     * ausgerechnet im oberen Bereich kaum noch unterscheidbar; eine Wolke aus
     * mehreren w&auml;chst sichtbar in Anzahl <i>und</i> Ausdehnung. Nebenbei ist es
     * das, was ein Echolot tats&auml;chlich anzeigt.</p>
     */
    private int renderSwarms(BufferedImage image, int index, FSoundingTrack track,
                             float x0, float step, float z, Vec3 cameraPos, List<PointLight> lights) {
        ensureBlob();
        double sc = model.getScale();
        int triangles = 0;
        Color swarm = effectiveSwarm();

        for (int i = 0; i < track.getSoundingCount(); i++) {
            FSounding s = track.getSounding(i);
            float norm = (float) clamp((float) (s.getPeak() / (sc < 1e-9 ? 1d : sc)), 0f, 1f);
            if (norm <= 0.004f) {
                continue;
            }
            int count = 1 + Math.round(norm * (swarmDensity - 1) * 3f);
            count = Math.min(swarmDensity, Math.max(1, count));

            float baseY = depthOf(s.getBaseline());
            float topY = depthOf(s.total());
            float x = x0 + step * i;

            boolean hot = (index == hoverTrack && i == hoverSounding);
            Color col = hot ? FColors.lighten(swarm, 0.35f * hoverProgress) : swarm;
            float glow = 0.35f + 0.4f * norm + (hot ? 0.25f * hoverProgress : 0f);

            PhongMaterial mat = new PhongMaterial(col, Color.WHITE,
                    0.5f + glow, 0.7f, 0.5f, 40f);
            UnderwaterShader sh = underwater(new PhongShader(mat, cameraPos, lights,
                    Color.WHITE, ambientIntensity), cameraPos);

            for (int k = 0; k < count; k++) {
                long key = index * 7919L + i * 131L + k;
                float jx = (hash(key) - 0.5f) * step * swarmSpread;
                float jz = (hash(key * 31 + 7) - 0.5f) * trackWidth * swarmSpread;
                float fy = hash(key * 17 + 3);
                float y = baseY + (topY - baseY) * (0.15f + 0.8f * fy);
                // Sanftes Wandern: ein Schwarm steht nicht still, aber er wandert
                // auch nicht davon - die Auslenkung bleibt unter einem Blobradius.
                float drift = (float) Math.sin(time * 0.7 + key * 0.37) * 0.06f;

                float r = swarmSize * (0.55f + 0.75f * norm) * (0.7f + 0.6f * hash(key * 13 + 5));
                Mat4 m = Mat4.translation(x + jx + drift, y + drift * 0.5f, z + jz)
                        .multiply(Mat4.scale(r, r * 0.75f, r));
                Rasterizer.render(blobMesh, m, camera.getView(), camera.getProjection(),
                        image, zBuffer, sh);
                triangles += blobMesh.triangleCount();
            }
        }
        return triangles;
    }

    private UnderwaterShader underwater(Rasterizer.FragmentShader delegate, Vec3 cameraPos) {
        return new UnderwaterShader(delegate, cameraPos)
                .deepColor(effectiveDeep())
                .surfaceY(0f)
                .depthAbsorption(depthAbsorption)
                .distanceAbsorption(distanceAbsorption)
                .caustics(causticStrength, 1.1f, 0.5f)
                .time(time);
    }

    private Mesh terraceFor(int index, FSoundingTrack track, float x0, float step,
                            float zFront, float zBack, float bottom) {
        int key = index * 1000003 + track.getSoundingCount() * 131 + Math.round(columnDepth * 10);
        Mesh m = terraceCache.get(Integer.valueOf(key));
        if (m != null) {
            return m;
        }
        int n = track.getSoundingCount();
        float[] floor = new float[n];
        for (int i = 0; i < n; i++) {
            floor[i] = depthOf(track.getSounding(i).getBaseline());
        }
        m = FSounderMeshFactory.terrace(floor, x0, step, subdiv, zFront, zBack, zSteps,
                bottom, floorRoughness, 1000L + index * 37L);
        if (terraceCache.size() > 32) {
            terraceCache.clear();
        }
        terraceCache.put(Integer.valueOf(key), m);
        return m;
    }

    private void ensureBlob() {
        if (blobMesh == null) {
            blobMesh = FSounderMeshFactory.blob(swarmDetail);
        }
    }

    private List<PointLight> buildLights() {
        FTheme theme = FTheme.getInstance();
        Vec3 sun = atmosphere.sunDirection();
        List<PointLight> lights = new ArrayList<PointLight>(3);
        // Sonne durch die Oberflaeche: fast senkrecht von oben, kuehl gefaerbt.
        lights.add(new PointLight(sun.scale(120f),
                FColors.blend(effectiveSurface(), Color.WHITE, 0.4f), sunIntensity, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(0, 200f, 0),
                FColors.blend(theme.getPrimary(), Color.WHITE, 0.45f), fillIntensity, 1f, 0f, 0f));
        // Schwaches Ruecklicht aus der Tiefe, damit die Bodenkanten nicht absaufen.
        lights.add(new PointLight(new Vec3(0, -180f, 60f),
                FColors.darken(effectiveDeep(), 0.05f), 0.45f, 1f, 0f, 0f));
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

    private static final class ScreenSounding {
        int track;
        int index;
        FSounding sounding;
        float floorX, floorY;
        float topX, topY;
        float depth;
    }

    private void rebuildScreen(int cw, int ch) {
        screen.clear();
        if (cw <= 0 || ch <= 0) {
            return;
        }
        float step = dx();
        float x0 = -profileLength * 0.5f;
        for (int t = 0; t < model.getTrackCount(); t++) {
            FSoundingTrack track = model.getTrack(t);
            float z = trackZ(t);
            for (int i = 0; i < track.getSoundingCount(); i++) {
                FSounding s = track.getSounding(i);
                float x = x0 + step * i;
                float[] f = camera.project(new Vec3(x, depthOf(s.getBaseline()), z), cw, ch);
                float[] p = camera.project(new Vec3(x, depthOf(s.total()), z), cw, ch);
                if (f == null || p == null) {
                    continue;
                }
                ScreenSounding ss = new ScreenSounding();
                ss.track = t;
                ss.index = i;
                ss.sounding = s;
                ss.floorX = f[0];
                ss.floorY = f[1];
                ss.topX = p[0];
                ss.topY = p[1];
                ss.depth = f[2];
                screen.add(ss);
            }
        }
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

            syncAtmosphere();
            atmosphere.paintUnderwaterBackdrop(g2, w, h, camera.horizonScreenY(h));
            if (frame != null) {
                g2.drawImage(frame, 0, 0, w, h, null);
            }
            if (showShafts) {
                float[] sun = camera.project(atmosphere.sunDirection().scale(150f), w, h);
                shafts.paint(g2, w, h, (sun != null) ? sun[0] : w * 0.5f, 0f, time);
            }
            if (showSwarms) {
                paintSwarmGlow(g2);
            }
            if (showWaterline) {
                paintWaterline(g2, w, h);
            }
            if (selTrack >= 0) {
                paintSelection(g2);
            }
            if (showScale) {
                paintScale(g2, w, h);
            }
            if (showLabels) {
                paintLabels(g2, w, h);
            }
            if (showHud) {
                paintHud(g2, w, h);
            }
            if (showTooltip && hoverSounding >= 0 && hoverProgress > 0.02f) {
                paintTooltip(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }

    /**
     * Die Wasserlinie &uuml;ber dem Profil.
     *
     * <p>Gezeichnet wird die tats&auml;chliche, bewegte Oberfl&auml;che entlang der
     * Zeitachse &mdash; nicht eine gerade Linie am oberen Bildrand. Das ist der
     * Unterschied zwischen einer Skala und einem Ort: Erst wenn die Oberfl&auml;che
     * dort liegt, wo sie im Raum liegt, l&auml;sst sich der Abstand zum Grund als
     * Strecke sehen.</p>
     */
    private void paintWaterline(Graphics2D g2, int w, int h) {
        int n = maxSoundings();
        if (n < 2) {
            return;
        }
        float step = dx();
        float x0 = -profileLength * 0.5f;
        for (int t = 0; t < model.getTrackCount(); t++) {
            float z = trackZ(t) + trackWidth * 0.5f;
            GeneralPath path = new GeneralPath();
            boolean started = false;
            int steps = (n - 1) * 4;
            for (int i = 0; i <= steps; i++) {
                float x = x0 + profileLength * i / steps;
                float y = animated ? water.heightAt(x, z, time) * 0.35f : 0f;
                float[] p = camera.project(new Vec3(x, y, z), w, h);
                if (p == null) {
                    continue;
                }
                if (!started) {
                    path.moveTo(p[0], p[1]);
                    started = true;
                } else {
                    path.lineTo(p[0], p[1]);
                }
            }
            if (!started) {
                continue;
            }
            float a = (t == 0) ? 1f : 0.35f;
            Graphics2D gg = (Graphics2D) g2.create();
            try {
                gg.setStroke(new BasicStroke(t == 0 ? 1.6f : 1f));
                gg.setColor(FColors.withAlpha(effectiveSurface(), Math.round(190 * a)));
                gg.draw(path);
            } finally {
                gg.dispose();
            }
        }
    }

    /**
     * Die Auswahl: eine einzelne Lotung als leuchtendes Lot vom Grund zur
     * Spitze, eine ganze Spur als nachgezogener Grund.
     */
    private void paintSelection(Graphics2D g2) {
        Color c = FTheme.getInstance().getPrimary();
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            if (selSounding >= 0) {
                ScreenSounding ss = find(selTrack, selSounding);
                if (ss == null) {
                    return;
                }
                float top = Math.min(ss.topY, ss.floorY) - 10f;
                for (int k = 0; k < 3; k++) {
                    gg.setStroke(new BasicStroke(6f - k * 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    gg.setColor(FColors.withAlpha(c, 50 + k * 80));
                    gg.draw(new Line2D.Float(ss.floorX, ss.floorY, ss.topX, top));
                }
                gg.setColor(c);
                gg.fill(new Ellipse2D.Float(ss.floorX - 4f, ss.floorY - 4f, 8f, 8f));
                return;
            }
            GeneralPath path = new GeneralPath();
            boolean started = false;
            for (int i = 0; i < screen.size(); i++) {
                ScreenSounding ss = screen.get(i);
                if (ss.track != selTrack) {
                    continue;
                }
                if (!started) {
                    path.moveTo(ss.floorX, ss.floorY);
                    started = true;
                } else {
                    path.lineTo(ss.floorX, ss.floorY);
                }
            }
            if (!started) {
                return;
            }
            float[] widths = {7f, 4f, 2f};
            int[] alphas = {45, 90, 230};
            for (int k = 0; k < widths.length; k++) {
                gg.setStroke(new BasicStroke(widths[k], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                gg.setColor(FColors.withAlpha(c, alphas[k]));
                gg.draw(path);
            }
        } finally {
            gg.dispose();
        }
    }

    /** Weicher Schein um die Schw&auml;rme &mdash; ein Echo hat keine scharfe Kante. */
    private void paintSwarmGlow(Graphics2D g2) {
        if (screen.isEmpty()) {
            return;
        }
        double sc = model.getScale();
        Color col = FColors.blend(effectiveSwarm(), Color.WHITE, 0.3f);
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            for (int i = 0; i < screen.size(); i++) {
                ScreenSounding ss = screen.get(i);
                float norm = (float) clamp((float) (ss.sounding.getPeak() / (sc < 1e-9 ? 1d : sc)), 0f, 1f);
                if (norm <= 0.02f) {
                    continue;
                }
                float fade = (ss.track == 0) ? 1f : 0.45f;
                float cx = (ss.floorX + ss.topX) * 0.5f;
                float cy = (ss.floorY + ss.topY) * 0.5f;
                float r = Math.max(5f, Math.abs(ss.floorY - ss.topY) * 0.85f + 8f * norm);
                int a = Math.round(90 * norm * fade);
                if (a < 4) {
                    continue;
                }
                gg.setPaint(new RadialGradientPaint(
                        new Point2D.Float(cx, cy), r,
                        new float[] { 0f, 0.45f, 1f },
                        new Color[] { FColors.withAlpha(col, a),
                                      FColors.withAlpha(col, Math.round(a * 0.4f)),
                                      FColors.withAlpha(col, 0) }));
                gg.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            }
        } finally {
            gg.dispose();
        }
    }

    /**
     * Tiefenskala am linken Rand.
     *
     * <p>Beschriftet wird in Datenwerten, nicht in Metern: Die Wassers&auml;ule ist
     * die Kennzahl, die Tiefe nur ihr Bild. Eine Achse in "Metern" w&uuml;rde eine
     * Einheit behaupten, die es nicht gibt.</p>
     */
    private void paintScale(Graphics2D g2, int w, int h) {
        double sc = model.getScale();
        String unit = model.getValueUnit() == null ? "" : " " + model.getValueUnit();
        FTheme theme = FTheme.getInstance();
        float step = dx();
        float x0 = -profileLength * 0.5f;
        float zf = trackWidth * 0.5f;

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm = gg.getFontMetrics();
            gg.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    1f, new float[] { 2f, 5f }, 0f));

            for (int k = 0; k <= 4; k++) {
                float frac = k / 4f;
                float y = -columnDepth * frac;
                float[] a = camera.project(new Vec3(x0, y, zf), w, h);
                float[] b = camera.project(new Vec3(x0 + profileLength, y, zf), w, h);
                if (a == null || b == null) {
                    continue;
                }
                gg.setColor(FColors.withAlpha(theme.getTextMuted(), k == 0 ? 90 : 55));
                gg.draw(new Line2D.Float(a[0], a[1], b[0], b[1]));

                // Die Achse laeuft umgekehrt zur Bildhoehe: Der Grund steigt MIT der
                // Last, oben an der Oberflaeche steht also der volle Wert und unten
                // die Null. Das direkt aus frac zu beschriften waere die haeufigste
                // Art, diese Darstellung falsch zu lesen -- und zwar unbemerkt.
                String txt = VALUE_FORMAT.format(sc * (1f - frac)) + unit;
                gg.setColor(FColors.withAlpha(theme.getTextMuted(), 175));
                gg.drawString(txt, a[0] - fm.stringWidth(txt) - 8, a[1] + fm.getAscent() * 0.35f);
            }

            // Zeitmarken an der vordersten Spur
            if (model.getTrackCount() > 0) {
                FSoundingTrack t0 = model.getTrack(0);
                int n = t0.getSoundingCount();
                int every = Math.max(1, n / 6);
                for (int i = 0; i < n; i += every) {
                    String lab = t0.getSounding(i).getLabel();
                    if (lab == null) {
                        continue;
                    }
                    float[] p = camera.project(
                            new Vec3(x0 + step * i, -columnDepth * 1.02f, zf), w, h);
                    if (p == null) {
                        continue;
                    }
                    gg.setColor(FColors.withAlpha(theme.getTextMuted(), 150));
                    gg.drawString(lab, p[0] - fm.stringWidth(lab) * 0.5f, p[1] + fm.getHeight());
                }
            }
        } finally {
            gg.dispose();
        }
    }

    private void paintLabels(Graphics2D g2, int w, int h) {
        FTheme theme = FTheme.getInstance();
        float x0 = -profileLength * 0.5f;
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm = gg.getFontMetrics();
            for (int t = 0; t < model.getTrackCount(); t++) {
                FSoundingTrack track = model.getTrack(t);
                float z = trackZ(t);
                float[] p = camera.project(
                        new Vec3(x0 + profileLength * 1.02f, -columnDepth * 0.5f, z), w, h);
                if (p == null) {
                    continue;
                }
                String name = track.displayName();
                int tw = fm.stringWidth(name);
                float lx = clamp(p[0], 4, Math.max(4, w - tw - 18));
                float ly = p[1];

                int alpha = (t == 0 || t == selTrack) ? 235 : 150;
                RoundRectangle2D box = new RoundRectangle2D.Float(lx - 5, ly - fm.getAscent() - 2,
                        tw + 20, fm.getHeight(), 6, 6);
                gg.setColor(FColors.withAlpha(theme.getBackground(), Math.round(alpha * 0.6f)));
                gg.fill(box);
                if (t == selTrack) {
                    gg.setColor(theme.getPrimary());
                    gg.draw(box);
                }
                float dot = 3f;
                gg.setColor(track.getStatus().getColor());
                gg.fill(new Ellipse2D.Float(lx, ly - fm.getAscent() * 0.5f - dot, dot * 2, dot * 2));
                gg.setColor(FColors.withAlpha(theme.getText(), alpha));
                gg.drawString(name, lx + dot * 2 + 6, ly);
            }
        } finally {
            gg.dispose();
        }
    }

    private void paintHud(Graphics2D g2, int w, int h) {
        int n = model.getTrackCount();
        if (n == 0) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FSoundingTrack front = model.getTrack(0);
        if (hudShowsWorst) {
            if (selTrack >= 0 && selTrack < n) {
                front = model.getTrack(selTrack);
            } else {
                for (int i = 1; i < n; i++) {
                    if (model.getTrack(i).getMinClearance() < front.getMinClearance()) {
                        front = model.getTrack(i);
                    }
                }
            }
        }

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.TITLE).deriveFont(Font.BOLD));
            FontMetrics fm = gg.getFontMetrics();
            String head = front.getStatus().getLabel().toUpperCase();
            float x = 22;
            float y = h - 22;
            float dot = 5f;
            gg.setColor(front.getStatus().getColor());
            gg.fill(new Ellipse2D.Float(x, y - fm.getAscent() * 0.45f - dot, dot * 2, dot * 2));
            gg.setColor(FColors.lighten(front.getStatus().getColor(), 0.35f));
            gg.drawString(head, x + dot * 2 + 10, y);

            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fc = gg.getFontMetrics();
            String unit = model.getValueUnit() == null ? "" : " " + model.getValueUnit();
            String line = n + (n == 1 ? " Spur · " : " Spuren · ")
                    + (hudShowsWorst && n > 1 ? front.displayName() + ": " : "")
                    + PCT_FORMAT.format(front.getMinClearance() * 100) + " % freies Wasser · Skala "
                    + VALUE_FORMAT.format(model.getScale()) + unit;
            gg.setColor(theme.getTextMuted());
            gg.drawString(line, w - 22 - fc.stringWidth(line), y);

            float bw = Math.min(260f, w * 0.28f);
            float bx = w - 22 - bw;
            float by = y + 8;
            gg.setColor(FColors.withAlpha(theme.getSurface(), 180));
            gg.fill(new RoundRectangle2D.Float(bx, by, bw, 4, 4, 4));
            gg.setColor(FColors.withAlpha(front.getStatus().getColor(), 230));
            gg.fill(new RoundRectangle2D.Float(bx, by,
                    bw * clamp(front.getMinClearance(), 0f, 1f), 4, 4, 4));
        } finally {
            gg.dispose();
        }
    }

    private void paintTooltip(Graphics2D g2, int w, int h) {
        ScreenSounding ss = find(hoverTrack, hoverSounding);
        if (ss == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FSoundingTrack track = model.getTrack(ss.track);
        FSounding s = ss.sounding;
        String unit = model.getValueUnit() == null ? "" : " " + model.getValueUnit();
        double sc = model.getScale();
        float free = (float) (1d - s.total() / (sc < 1e-9 ? 1d : sc));

        List<String> lines = new ArrayList<String>();
        lines.add(track.displayName() + (s.getLabel() != null ? " · " + s.getLabel() : ""));
        lines.add("Grundlast: " + VALUE_FORMAT.format(s.getBaseline()) + unit);
        lines.add("Spitze: " + VALUE_FORMAT.format(s.getPeak()) + unit);
        lines.add("Freies Wasser: " + PCT_FORMAT.format(Math.max(0f, free) * 100) + " %");
        if (s.getInfo() != null && !s.getInfo().isEmpty()) {
            lines.add(s.getInfo());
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
            float bx = clamp(ss.topX + 16, 4, Math.max(4, w - bw - 4));
            float by = clamp(ss.topY - bh - 10, 4, Math.max(4, h - bh - 4));

            gg.setColor(FColors.withAlpha(theme.getBackground(), 234));
            gg.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 10, 10));
            gg.setColor(FColors.withAlpha(track.getStatus().getColor(), 190));
            gg.setStroke(new BasicStroke(1.2f));
            gg.draw(new RoundRectangle2D.Float(bx, by, bw, bh, 10, 10));

            float ty = by + pad + fm.getAscent();
            for (int i = 0; i < lines.size(); i++) {
                gg.setColor(i == 0 ? theme.getText() : theme.getTextMuted());
                gg.drawString(lines.get(i), bx + pad, ty);
                ty += lh;
            }

            // Lot vom Grund zur Spitze: macht den Ausschlag als Strecke sichtbar
            gg.setStroke(new BasicStroke(1.4f));
            gg.setColor(FColors.withAlpha(effectiveSwarm(), 210));
            gg.draw(new Line2D.Float(ss.floorX, ss.floorY, ss.topX, ss.topY));
            gg.fill(new Ellipse2D.Float(ss.topX - 3, ss.topY - 3, 6, 6));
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
                camera.setYaw(camera.getYaw() + dx * 0.3f);
                camera.setPitch(clamp(camera.getPitch() - dy * 0.24f, MIN_PITCH_DEG, MAX_PITCH_DEG));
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
                updateHover(-10000, -10000);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (interactive) {
                    setDistance(camera.getDistance() * (float) Math.pow(1.1, e.getPreciseWheelRotation()));
                }
            }
        });
    }

    private void updateHover(int x, int y) {
        ScreenSounding ss = pick(x, y);
        int t = (ss == null) ? -1 : ss.track;
        int i = (ss == null) ? -1 : ss.index;
        if (t != hoverTrack || i != hoverSounding) {
            hoverTrack = t;
            hoverSounding = i;
            fireHovered(t, i, ss == null ? null : ss.sounding);
            markDirty();
        }
    }

    /**
     * Findet die Lotung an einer Bildschirmposition.
     *
     * <p>Getestet wird gegen die <b>Strecke</b> zwischen Grund und Spitze, nicht
     * gegen einen Punkt: Eine Lotung ist im Bild ein senkrechter Abschnitt, und
     * wer irgendwo auf ihn zeigt, meint ihn. Bei Gleichstand gewinnt die
     * vordere Spur &mdash; sie ist die aktuelle.</p>
     */
    private ScreenSounding pick(int x, int y) {
        ScreenSounding best = null;
        float bestD = 18f;
        for (int i = 0; i < screen.size(); i++) {
            ScreenSounding ss = screen.get(i);
            float d = distanceToSegment(x, y, ss.floorX, ss.floorY, ss.topX, ss.topY);
            float bias = ss.track * 6f;      // hintere Spuren nur bei klarem Treffer
            if (d + bias < bestD) {
                bestD = d + bias;
                best = ss;
            }
        }
        return best;
    }

    private ScreenSounding find(int track, int index) {
        for (int i = 0; i < screen.size(); i++) {
            ScreenSounding ss = screen.get(i);
            if (ss.track == track && ss.index == index) {
                return ss;
            }
        }
        return null;
    }

    private static float distanceToSegment(float px, float py,
                                           float ax, float ay, float bx, float by) {
        float vx = bx - ax;
        float vy = by - ay;
        float wx = px - ax;
        float wy = py - ay;
        float len2 = vx * vx + vy * vy;
        float t = (len2 < 1e-6f) ? 0f : (wx * vx + wy * vy) / len2;
        t = clamp(t, 0f, 1f);
        float dx = ax + vx * t - px;
        float dy = ay + vy * t - py;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // ============================================================== Farben

    /**
     * Bodenfarbe einer Spur: vorn kr&auml;ftig, nach hinten in die Tiefenfarbe
     * verblassend.
     *
     * <p>Die Staffelung braucht dieses Gef&auml;lle. Ohne es st&auml;nden alle Profile
     * gleich pr&auml;sent im Bild, und man m&uuml;sste raten, welches das aktuelle ist
     * &mdash; die Absorption allein leistet das nicht, weil die Spuren dicht
     * beieinanderliegen.</p>
     */
    public Color floorColorFor(int index, FSoundingTrack track) {
        if (track.getColor() != null) {
            return track.getColor();
        }
        Color base = effectiveFloor();
        int n = Math.max(1, model.getTrackCount() - 1);
        float k = (model.getTrackCount() <= 1) ? 0f : (float) index / n;
        return FColors.blend(base, effectiveDeep(), 0.55f * k);
    }

    private void syncAtmosphere() {
        atmosphere.setSkyTop(FTheme.getInstance().getBackground());
        atmosphere.setHorizonColor(effectiveSurface());
        atmosphere.setDeepColor(effectiveDeep());
        atmosphere.setSunColor(FColors.lighten(effectiveSurface(), 0.4f));
    }

    private Color effectiveFloor() {
        return floorColor != null ? floorColor : new Color(0x6B, 0x74, 0x66);
    }

    private Color effectiveSwarm() {
        if (swarmColor != null) {
            return swarmColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(t.getPrimary(), new Color(0xFF, 0xE1, 0xA8), 0.35f);
    }

    private Color effectiveDeep() {
        if (deepColor != null) {
            return deepColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.darken(FColors.blend(t.getPrimary(), t.getBackground(), 0.55f), 0.35f);
    }

    private Color effectiveSurface() {
        if (surfaceColor != null) {
            return surfaceColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(FColors.blend(t.getPrimary(), Color.WHITE, 0.45f),
                t.getBackground(), 0.3f);
    }

    // ============================================================== Events

    /** Meldet Zustandswechsel einzelner Spuren. */
    private void checkStatusChanges() {
        int n = model.getTrackCount();
        if (lastStatus.length != n) {
            FTrackStatus[] next = new FTrackStatus[n];
            System.arraycopy(lastStatus, 0, next, 0, Math.min(n, lastStatus.length));
            lastStatus = next;
        }
        for (int i = 0; i < n; i++) {
            FSoundingTrack t = model.getTrack(i);
            FTrackStatus s = t.getStatus();
            if (lastStatus[i] != s) {
                if (lastStatus[i] != null) {
                    fireStatus(i, t, s);
                }
                lastStatus[i] = s;
            }
        }
    }

    private void fireRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).profileRendered(tris, millis);
        }
    }

    private void fireSelected(int t, int i, FSounding s) {
        for (int k = 0; k < listeners.size(); k++) {
            listeners.get(k).soundingSelected(t, i, s);
        }
    }

    private void fireHovered(int t, int i, FSounding s) {
        for (int k = 0; k < listeners.size(); k++) {
            listeners.get(k).soundingHovered(t, i, s);
        }
    }

    private void fireStatus(int i, FSoundingTrack t, FTrackStatus s) {
        for (int k = 0; k < listeners.size(); k++) {
            listeners.get(k).trackStatusChanged(i, t, s);
        }
    }

    /** Deterministischer Pseudo-Zufall in [0,1) aus einem Ganzzahlschl&uuml;ssel. */
    private static float hash(long key) {
        long x = key * 0x9E3779B97F4A7C15L;
        x ^= (x >>> 29);
        x *= 0xBF58476D1CE4E5B9L;
        x ^= (x >>> 32);
        return ((x >>> 40) & 0xFFFF) / 65535f;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
