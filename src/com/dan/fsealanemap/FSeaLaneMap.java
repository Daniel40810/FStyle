package com.dan.fsealanemap;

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
import com.dan.rayphong.water.SeaGlitter;
import com.dan.rayphong.water.WaterSurface;

import javax.swing.JComponent;
import javax.swing.Timer;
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
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>FSeaLaneMap</b> &mdash; Schiffsverkehr auf laufender See: jeder Auftrag ein
 * Schiff, jede Verbindung eine Fahrrinne.
 *
 * <h3>Was diese Komponente kann, was die anderen nicht k&ouml;nnen</h3>
 * <p>Sie zeigt <b>Bewegung &uuml;ber Zeit</b>, und zwar in derselben Ansicht, in der
 * auch die Momentaufnahme steht. Ein Balken zeigt, wo etwas steht; hier sieht
 * man zus&auml;tzlich, woher es kam und wie schnell es dorthin gelangt ist &mdash; am
 * Kielwasser. Wo sich Spuren h&auml;ufen, war Stau: viele Schiffe sind dort langsam
 * durch, ihre Spuren blieben lange stehen. Das ist eine Aussage, die in keiner
 * Zahl steht und die man auch nicht ablesen muss.</p>
 *
 * <h3>Position: Meldung plus Koppelnavigation</h3>
 * <p>Meldungen kommen in Abst&auml;nden, Bewegung ist stetig. Deshalb l&auml;uft jedes
 * Schiff zwischen zwei Meldungen mit seiner gemeldeten Geschwindigkeit weiter
 * und wird beim n&auml;chsten Stand sanft korrigiert (siehe
 * {@link #setCorrectionRate}). Der Preis ist offen benannt: Zwischen den
 * Meldungen zeigt das Bild eine Position, die niemand gemessen hat.
 * {@link FVessel#getDrift()} macht die Abweichung pr&uuml;fbar, und wer sie nicht
 * will, dreht die Korrekturrate auf ihren H&ouml;chstwert &mdash; dann sitzt jedes
 * Schiff exakt auf seiner Meldung.</p>
 *
 * <p>Ankunftsereignisse h&auml;ngen bewusst am <b>gemeldeten</b> Fortschritt: Eine
 * Ankunft ist eine Tatsache und darf nicht davon abh&auml;ngen, wie weit die
 * Sch&auml;tzung gerade vorausgelaufen ist.</p>
 *
 * <h3>Zwei Bildlagen</h3>
 * <p>Wasser und Molen kommen in eine Lage, die Schiffe in eine zweite. Dazwischen
 * werden Fahrrinnen und Kielwasser gemalt &mdash; so liegen sie &uuml;ber dem Wasser,
 * aber unter den Schiffen, ohne dass daf&uuml;r ein einziger Tiefenvergleich n&ouml;tig
 * w&auml;re.</p>
 *
 * @author com.dan
 */
public class FSeaLaneMap extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int TICK_MS = 25;
    private static final long RENDER_BUDGET_MS = 42;

    private static final float MIN_PITCH_DEG = 8f;
    private static final float MAX_PITCH_DEG = 84f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");
    private static final DecimalFormat PCT_FORMAT = new DecimalFormat("#,##0");

    // ------------------------------------------------------------ Bausteine

    private FSeaLaneMapModel model = new DefaultFSeaLaneMapModel();
    private final WaterSurface water = new WaterSurface();
    private final Atmosphere atmosphere = new Atmosphere();
    private final SeaGlitter glitter = new SeaGlitter();
    private final Camera camera = new Camera();

    // ------------------------------------------------------------ Karte

    private float mapSize = 14f;
    private float waterExtent = 4.2f;
    private float horizonReach = 12f;
    private int waterResolution = 54;

    // ------------------------------------------------------------ Flotte

    private float vesselScale = 1f;
    private float vesselLength = 1.15f;
    private float vesselBeam = 0.42f;
    private int hullStations = 9;
    private float bobbing = 0.7f;
    private float correctionRate = 0.9f;

    // ------------------------------------------------------------ Kielwasser

    private boolean showWakes = true;
    private int wakeCapacity = 48;
    private float wakeLifetime = 9f;
    private float wakeWidth = 0.32f;
    private float wakeIntensity = 1f;

    // ------------------------------------------------------------ Routen und H&auml;fen

    private boolean showLanes = true;
    private float laneIntensity = 0.55f;
    private boolean showPorts = true;
    private float quayRadius = 0.62f;

    // ------------------------------------------------------------ Licht

    private float sunIntensity = 2f;
    private float skyIntensity = 0.45f;
    private float rimIntensity = 0.7f;
    private float ambientIntensity = 0.3f;
    private float waterGloss = 0.85f;
    private float waterReflectivity = 0.4f;

    // ------------------------------------------------------------ Schalter

    private boolean showGlitter = true;
    private boolean showHorizon = true;
    private boolean showLabels = true;
    private boolean showTooltip = true;
    private boolean showHud = true;
    private boolean animated = true;
    private boolean interactive = true;
    private boolean autoOrbit = false;
    private float autoOrbitSpeed = 3f;
    private float renderScale = 0.85f;

    // ------------------------------------------------------------ Farben

    private Color hullColor;
    private Color quayColor;
    private Color waterColor;
    private Color horizonColor;
    private Color sunColor;

    // ------------------------------------------------------------ Live-Zustand

    private float time = 0f;
    private transient float adaptiveScale = 1f;
    private transient long lastTickNanos = System.nanoTime();
    private transient boolean dirty = true;

    private transient BufferedImage seaFrame;
    private transient BufferedImage fleetFrame;
    private transient float[] zSea;
    private transient float[] zFleet;
    private transient int zW = -1;
    private transient int zH = -1;

    private transient float lastHorizonY;
    private transient int lastTriangles;
    private transient List<SeaGlitter.Spark> sparks = new ArrayList<SeaGlitter.Spark>();

    private transient Mesh quayMesh;
    private transient FVesselMeshFactory.Hull hullCache;
    private transient final Map<FVessel, FWake> wakes = new IdentityHashMap<FVessel, FWake>();
    private transient final Map<FVessel, Boolean> arrived = new IdentityHashMap<FVessel, Boolean>();
    private transient final List<ScreenVessel> screen = new ArrayList<ScreenVessel>();
    private transient Map<String, Integer> categoryIndex;

    private transient int hoverIndex = -1;
    private transient int selectedIndex = -1;
    private transient float hoverProgress = 0f;
    private transient boolean dragging;
    private transient int dragX, dragY;

    private transient Timer timer;

    private transient final List<FSeaLaneMapListener> listeners =
            new ArrayList<FSeaLaneMapListener>();

    private transient final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if (FSeaLaneMapModel.PROP_TOPOLOGY.equals(evt.getPropertyName())) {
                quayMesh = null;
            }
            categoryIndex = null;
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

    public FSeaLaneMap() {
        setOpaque(true);
        setDoubleBuffered(true);

        camera.setFovY(42f);
        camera.setNear(0.08f);
        camera.setFar(700f);
        camera.setYaw(20f);
        camera.setPitch(42f);
        camera.setDistance(22f);

        water.setAmplitude(0.09f);
        water.setWavelength(5.2f);
        water.setChoppiness(0.5f);
        water.setSpeed(1f);
        atmosphere.setSunAzimuth(208f);
        atmosphere.setSunElevation(14f);
        glitter.setExponent(900f);
        glitter.setDensity(56);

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
        return isPreferredSizeSet() ? super.getPreferredSize() : new Dimension(920, 540);
    }

    // ============================================================== Properties

    public FSeaLaneMapModel getModel() {
        return model;
    }

    public void setModel(FSeaLaneMapModel model) {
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
        wakes.clear();
        arrived.clear();
        quayMesh = null;
        markDirty();
    }

    public WaterSurface getWaterSurface() { return water; }

    public Atmosphere getAtmosphere() { return atmosphere; }

    public SeaGlitter getSeaGlitter() { return glitter; }

    public Camera getCamera() { return camera; }

    // ---- Kamera

    public float getYaw() { return camera.getYaw(); }

    public void setYaw(float degrees) { camera.setYaw(degrees); markDirty(); }

    public float getPitch() { return camera.getPitch(); }

    /** Blickwinkel &uuml;ber dem Wasser in Grad (8..84); gro&szlig; = Karte von oben. */
    public void setPitch(float degrees) {
        camera.setPitch(clamp(degrees, MIN_PITCH_DEG, MAX_PITCH_DEG));
        markDirty();
    }

    public float getDistance() { return camera.getDistance(); }

    public void setDistance(float distance) {
        camera.setDistance(clamp(distance, 4f, 120f));
        markDirty();
    }

    public boolean isAutoOrbit() { return autoOrbit; }

    public void setAutoOrbit(boolean b) { this.autoOrbit = b; markDirty(); }

    public float getAutoOrbitSpeed() { return autoOrbitSpeed; }

    public void setAutoOrbitSpeed(float v) { this.autoOrbitSpeed = v; }

    // ---- Karte

    public float getMapSize() { return mapSize; }

    /** Kantenl&auml;nge des Seegebiets &mdash; Bezug f&uuml;r Hafenkreis und Wassernetz. */
    public void setMapSize(float v) { this.mapSize = clamp(v, 2f, 200f); markDirty(); }

    public float getWaterExtent() { return waterExtent; }

    public void setWaterExtent(float v) { this.waterExtent = clamp(v, 1f, 12f); markDirty(); }

    public float getHorizonReach() { return horizonReach; }

    public void setHorizonReach(float v) { this.horizonReach = clamp(v, 1f, 40f); markDirty(); }

    public int getWaterResolution() { return waterResolution; }

    public void setWaterResolution(int v) {
        this.waterResolution = (int) clamp(v, 8, 220);
        markDirty();
    }

    // ---- Flotte

    public float getVesselScale() { return vesselScale; }

    public void setVesselScale(float v) { this.vesselScale = clamp(v, 0.2f, 6f); markDirty(); }

    public float getVesselLength() { return vesselLength; }

    public void setVesselLength(float v) {
        this.vesselLength = clamp(v, 0.2f, 12f);
        hullCache = null;
        markDirty();
    }

    public float getVesselBeam() { return vesselBeam; }

    public void setVesselBeam(float v) {
        this.vesselBeam = clamp(v, 0.05f, 6f);
        hullCache = null;
        markDirty();
    }

    public int getHullStations() { return hullStations; }

    /** Anzahl Spanten des Rumpfs &mdash; mehr ergibt einen runderen Bug. */
    public void setHullStations(int v) {
        this.hullStations = (int) clamp(v, 5, 40);
        hullCache = null;
        markDirty();
    }

    public float getBobbing() { return bobbing; }

    /** Wie stark die Schiffe der D&uuml;nung folgen, 0..1. */
    public void setBobbing(float v) { this.bobbing = clamp(v, 0f, 1f); markDirty(); }

    public float getCorrectionRate() { return correctionRate; }

    /**
     * Wie schnell die gezeichnete Position auf die gemeldete zur&uuml;ckgezogen wird
     * (Anteil pro Sekunde, 0..1).
     *
     * <p>0 hei&szlig;t reine Koppelnavigation &mdash; das Bild l&auml;uft frei weiter und
     * kann beliebig weit danebenliegen. 1 hei&szlig;t: sofort auf die Meldung, also
     * ruckartige Spr&uuml;nge, daf&uuml;r zeigt das Bild nie etwas Ungemessenes. Der
     * Vorgabewert liegt bewusst hoch: Lieber eine Sekunde weiches Nachziehen als
     * eine glaubw&uuml;rdig aussehende Falschposition.</p>
     */
    public void setCorrectionRate(float v) { this.correctionRate = clamp(v, 0f, 1f); }

    // ---- Kielwasser

    public boolean isShowWakes() { return showWakes; }

    public void setShowWakes(boolean b) { this.showWakes = b; repaint(); }

    public int getWakeCapacity() { return wakeCapacity; }

    /** L&auml;nge der Spur in Punkten. */
    public void setWakeCapacity(int v) {
        this.wakeCapacity = (int) clamp(v, 4, 400);
        wakes.clear();
        markDirty();
    }

    public float getWakeLifetime() { return wakeLifetime; }

    /** Lebensdauer eines Spurpunkts in Sekunden. */
    public void setWakeLifetime(float v) {
        this.wakeLifetime = clamp(v, 0.5f, 120f);
        for (FWake w : wakes.values()) {
            w.setLifetime(this.wakeLifetime);
        }
        repaint();
    }

    public float getWakeWidth() { return wakeWidth; }

    public void setWakeWidth(float v) { this.wakeWidth = clamp(v, 0.02f, 5f); repaint(); }

    public float getWakeIntensity() { return wakeIntensity; }

    public void setWakeIntensity(float v) { this.wakeIntensity = clamp(v, 0f, 3f); repaint(); }

    // ---- Routen und H&auml;fen

    public boolean isShowLanes() { return showLanes; }

    public void setShowLanes(boolean b) { this.showLanes = b; repaint(); }

    public float getLaneIntensity() { return laneIntensity; }

    public void setLaneIntensity(float v) { this.laneIntensity = clamp(v, 0f, 2f); repaint(); }

    public boolean isShowPorts() { return showPorts; }

    public void setShowPorts(boolean b) { this.showPorts = b; markDirty(); }

    public float getQuayRadius() { return quayRadius; }

    public void setQuayRadius(float v) {
        this.quayRadius = clamp(v, 0.05f, 5f);
        quayMesh = null;
        markDirty();
    }

    // ---- Licht

    public float getSunAzimuth() { return atmosphere.getSunAzimuth(); }

    public void setSunAzimuth(float degrees) { atmosphere.setSunAzimuth(degrees); markDirty(); }

    public float getSunElevation() { return atmosphere.getSunElevation(); }

    public void setSunElevation(float degrees) { atmosphere.setSunElevation(degrees); markDirty(); }

    public float getSunIntensity() { return sunIntensity; }

    public void setSunIntensity(float v) { this.sunIntensity = Math.max(0f, v); markDirty(); }

    public float getSkyIntensity() { return skyIntensity; }

    public void setSkyIntensity(float v) { this.skyIntensity = Math.max(0f, v); markDirty(); }

    public float getRimIntensity() { return rimIntensity; }

    public void setRimIntensity(float v) { this.rimIntensity = Math.max(0f, v); markDirty(); }

    public float getAmbientIntensity() { return ambientIntensity; }

    public void setAmbientIntensity(float v) { this.ambientIntensity = Math.max(0f, v); markDirty(); }

    public float getWaterGloss() { return waterGloss; }

    public void setWaterGloss(float v) { this.waterGloss = clamp(v, 0f, 3f); markDirty(); }

    public float getWaterReflectivity() { return waterReflectivity; }

    public void setWaterReflectivity(float v) { this.waterReflectivity = clamp(v, 0f, 1f); markDirty(); }

    // ---- Schalter

    public boolean isShowGlitter() { return showGlitter; }

    public void setShowGlitter(boolean b) { this.showGlitter = b; markDirty(); }

    public boolean isShowHorizon() { return showHorizon; }

    public void setShowHorizon(boolean b) { this.showHorizon = b; repaint(); }

    public boolean isShowLabels() { return showLabels; }

    public void setShowLabels(boolean b) { this.showLabels = b; repaint(); }

    public boolean isShowTooltip() { return showTooltip; }

    public void setShowTooltip(boolean b) { this.showTooltip = b; repaint(); }

    public boolean isShowHud() { return showHud; }

    public void setShowHud(boolean b) { this.showHud = b; repaint(); }

    public boolean isAnimated() { return animated; }

    public void setAnimated(boolean b) { this.animated = b; markDirty(); }

    public boolean isInteractive() { return interactive; }

    public void setInteractive(boolean b) { this.interactive = b; }

    public float getRenderScale() { return renderScale; }

    public void setRenderScale(float v) { this.renderScale = clamp(v, 0.2f, 1f); markDirty(); }

    // ---- Farben

    public Color getHullColor() { return hullColor; }

    public void setHullColor(Color c) { this.hullColor = c; markDirty(); }

    public Color getQuayColor() { return quayColor; }

    public void setQuayColor(Color c) { this.quayColor = c; markDirty(); }

    public Color getWaterColor() { return waterColor; }

    public void setWaterColor(Color c) { this.waterColor = c; markDirty(); }

    public Color getHorizonColor() { return horizonColor; }

    public void setHorizonColor(Color c) { this.horizonColor = c; markDirty(); }

    public Color getSunColor() { return sunColor; }

    public void setSunColor(Color c) { this.sunColor = c; markDirty(); }

    // ---- Zustand

    public float getTime() { return time; }

    public void setTime(float seconds) { this.time = seconds; markDirty(); }

    public int getHoveredIndex() { return hoverIndex; }

    public int getSelectedIndex() { return selectedIndex; }

    public void setSelectedIndex(int index) {
        this.selectedIndex = (index >= 0 && index < model.getVesselCount()) ? index : -1;
        repaint();
    }

    public int getLastTriangleCount() { return lastTriangles; }

    public void addFSeaLaneMapListener(FSeaLaneMapListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFSeaLaneMapListener(FSeaLaneMapListener l) {
        listeners.remove(l);
    }

    public void markDirty() {
        dirty = true;
        repaint();
    }

    /** Verwirft alle Kielwasserspuren &mdash; etwa nach einem Sprung in der Zeit. */
    public void clearWakes() {
        for (FWake w : wakes.values()) {
            w.clear();
        }
        repaint();
    }

    // ============================================================== Geometrie

    private Vec3 portPos(int index) {
        if (index < 0 || index >= model.getPortCount()) {
            return Vec3.ZERO;
        }
        FPort p = model.getPort(index);
        return new Vec3(p.getX(), 0f, p.getZ());
    }

    /** Fortschritt eines Schiffs in Routenrichtung &mdash; ber&uuml;cksichtigt Gegenverkehr. */
    private float laneT(FVessel v, float progress) {
        return v.isInbound() ? (1f - progress) : progress;
    }

    /** Weltposition eines Schiffs auf seiner Route. */
    public Vec3 vesselPosition(FVessel v) {
        if (v.getLane() < 0 || v.getLane() >= model.getLaneCount()) {
            return Vec3.ZERO;
        }
        FLane lane = model.getLane(v.getLane());
        Vec3 a = portPos(lane.getFromPort());
        Vec3 b = portPos(lane.getToPort());
        Vec3 p = lane.pointAt(a, b, laneT(v, v.getProgress()));
        float y = water.heightAt(p.x, p.z, time) * bobbing;
        return new Vec3(p.x, y, p.z);
    }

    /** Fahrtrichtung eines Schiffs. */
    public Vec3 vesselHeading(FVessel v) {
        if (v.getLane() < 0 || v.getLane() >= model.getLaneCount()) {
            return new Vec3(0, 0, 1);
        }
        FLane lane = model.getLane(v.getLane());
        Vec3 a = portPos(lane.getFromPort());
        Vec3 b = portPos(lane.getToPort());
        Vec3 t = lane.tangentAt(a, b, laneT(v, v.getProgress()));
        return v.isInbound() ? t.negate() : t;
    }

    private FWake wakeOf(FVessel v) {
        FWake w = wakes.get(v);
        if (w == null) {
            w = new FWake(wakeCapacity);
            w.setLifetime(wakeLifetime);
            w.setMinStep(Math.max(0.05f, vesselLength * vesselScale * 0.22f));
            wakes.put(v, w);
        }
        return w;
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
            advanceFleet(dt);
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

    /**
     * Koppelnavigation: F&auml;hrt jedes Schiff weiter und zieht es zugleich auf
     * seine Meldung zur&uuml;ck.
     *
     * <p>Die Korrektur ist ein exponentielles Nachziehen mit
     * {@code 1 - exp(-rate*dt)} statt eines linearen Anteils. Das ist nicht
     * Zierde: Der lineare Ausdruck {@code rate*dt} h&auml;ngt an der Bildrate &mdash; bei
     * doppelt so vielen Ticks korrigiert er doppelt so schnell, dieselben Daten
     * s&auml;hen auf einem schnelleren Rechner also anders aus.</p>
     */
    private void advanceFleet(float dt) {
        int n = model.getVesselCount();
        float k = 1f - (float) Math.exp(-correctionRate * 6f * dt);
        for (int i = 0; i < n; i++) {
            FVessel v = model.getVessel(i);
            float p = v.getProgress();

            if (v.getStatus().isMoving()) {
                p += v.getSpeed() * dt;
            }
            p += (v.getReportedProgress() - p) * k;
            v.setProgress(clamp(p, 0f, 1f));

            // Ankunft am gemeldeten Stand, nicht am gezeichneten.
            boolean isThere = v.getReportedProgress() >= 0.999f;
            Boolean was = arrived.get(v);
            if (isThere && (was == null || !was.booleanValue())) {
                FLane lane = (v.getLane() >= 0 && v.getLane() < model.getLaneCount())
                        ? model.getLane(v.getLane()) : null;
                int portIdx = (lane == null) ? -1
                        : (v.isInbound() ? lane.getFromPort() : lane.getToPort());
                FPort port = (portIdx >= 0 && portIdx < model.getPortCount())
                        ? model.getPort(portIdx) : null;
                fireArrived(i, v, port);
            }
            arrived.put(v, Boolean.valueOf(isThere));

            if (showWakes && v.getStatus().isMoving()) {
                wakeOf(v).record(vesselPosition(v), time);
            }
        }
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
        this.lastHorizonY = camera.horizonScreenY(ch);

        BufferedImage sea = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        BufferedImage fleet = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zSea == null || zW != rw || zH != rh) {
            zSea = new float[rw * rh];
            zFleet = new float[rw * rh];
            zW = rw;
            zH = rh;
        }
        Arrays.fill(zSea, Float.POSITIVE_INFINITY);
        Arrays.fill(zFleet, Float.POSITIVE_INFINITY);

        List<PointLight> lights = buildLights();
        int triangles = 0;

        // ---- Lage 1: Wasser und Molen
        Mesh surface = water.buildMesh(mapSize * waterExtent, waterResolution, time, horizonReach);
        Rasterizer.render(surface, Mat4.identity(), camera.getView(), camera.getProjection(),
                sea, zSea, new PhongShader(waterMaterial(), cameraPos, lights,
                        Color.WHITE, ambientIntensity));
        triangles += surface.triangleCount();

        if (showPorts) {
            triangles += renderPorts(sea, cameraPos, lights);
        }

        // ---- Lage 2: die Flotte
        triangles += renderFleet(fleet, cameraPos, lights);

        this.seaFrame = sea;
        this.fleetFrame = fleet;
        this.dirty = false;

        rebuildScreen(cw, ch);
        this.sparks = showGlitter
                ? glitter.build(water, time, mapSize * waterExtent,
                        atmosphere.sunDirection(), camera, cw, ch)
                : new ArrayList<SeaGlitter.Spark>();

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        this.lastTriangles = triangles;
        fireRendered(triangles, millis);
    }

    private int renderPorts(BufferedImage image, Vec3 cameraPos, List<PointLight> lights) {
        ensureQuay();
        int triangles = 0;
        for (int i = 0; i < model.getPortCount(); i++) {
            FPort p = model.getPort(i);
            Vec3 pos = portPos(i);
            // Die Mole steckt bewusst tief: Ihr Sockel reicht unter die Wellentaeler,
            // sonst sieht man bei Seegang unter ihr hindurch.
            Mat4 m = Mat4.translation(pos.x, -0.5f, pos.z);
            Rasterizer.render(quayMesh, m, camera.getView(), camera.getProjection(),
                    image, zSea, new PhongShader(
                            new PhongMaterial(effectiveQuay(), new Color(0x8E, 0x9A, 0xA6),
                                    0.28f, 0.86f, 0.22f, 22f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += quayMesh.triangleCount();
        }
        return triangles;
    }

    private int renderFleet(BufferedImage image, Vec3 cameraPos, List<PointLight> lights) {
        ensureHull();
        FVesselMeshFactory.Hull h = hullCache;
        double maxCargo = model.getMaxCargo();
        int triangles = 0;

        for (int i = 0; i < model.getVesselCount(); i++) {
            FVessel v = model.getVessel(i);
            Vec3 pos = vesselPosition(v);
            Vec3 dir = vesselHeading(v);
            float yaw = (float) Math.atan2(dir.x, dir.z);

            // Groesse waechst mit der dritten Wurzel der Ladung: Ein Schiff ist ein
            // Volumen, und doppelte Ladung heisst nicht doppelte Laenge.
            float load = (float) Math.cbrt(Math.max(0.05, v.getCargo() / maxCargo));
            float s = vesselScale * v.getScale() * (0.65f + 0.5f * load);

            boolean hot = (i == hoverIndex);
            float heat = hot ? hoverProgress : 0f;
            Color base = colorFor(v, i);
            if (heat > 0.01f) {
                base = FColors.lighten(base, 0.3f * heat);
            }

            Mat4 place = Mat4.translation(pos.x, pos.y, pos.z)
                    .multiply(Mat4.rotationY(yaw))
                    .multiply(Mat4.scale(s, s, s));

            PhongMaterial hullMat = new PhongMaterial(base, new Color(0xE6, 0xF2, 0xF6),
                    0.26f + 0.3f * heat, 0.9f, 0.5f, 44f);
            Rasterizer.render(h.body, place, camera.getView(), camera.getProjection(),
                    image, zFleet, new PhongShader(hullMat, cameraPos, lights,
                            Color.WHITE, ambientIntensity));
            triangles += h.body.triangleCount();

            // Das Deck bekommt ein eigenes, helleres Material. Von oben - und so
            // sieht man eine Karte an - ist es die einzige sichtbare Flaeche des
            // Schiffs; hat es die Farbe der Bordwand, bleibt vom Rumpf ein Strich.
            Color deckTone = FColors.blend(base, Color.WHITE, 0.42f);
            Rasterizer.render(h.deck, place, camera.getView(), camera.getProjection(),
                    image, zFleet, new PhongShader(
                            new PhongMaterial(deckTone, new Color(0xF2, 0xF8, 0xFF),
                                    0.3f + 0.3f * heat, 0.92f, 0.35f, 30f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += h.deck.triangleCount();

            triangles += renderDeckLoad(image, cameraPos, lights, h, v, place, load);

            Color deck = FColors.blend(base, Color.WHITE, 0.62f);
            Mat4 houseM = place.multiply(Mat4.translation(0, h.houseY, h.houseZ))
                    .multiply(Mat4.scale(h.beam * 0.66f, h.beam * 0.48f, h.length * 0.12f))
                    .multiply(Mat4.translation(0, 0.5f, 0));
            Rasterizer.render(h.house, houseM, camera.getView(), camera.getProjection(),
                    image, zFleet, new PhongShader(
                            new PhongMaterial(deck, Color.WHITE, 0.3f, 0.85f, 0.55f, 60f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += h.house.triangleCount();

            // Der Schornstein traegt die Statusfarbe: klein, aber der einzige Fleck,
            // der auch aus der Ferne noch als Farbe durchkommt.
            Mat4 funnelM = place.multiply(Mat4.translation(0, h.freeboard, h.houseZ - h.length * 0.05f))
                    .multiply(Mat4.scale(h.beam * 0.3f, h.beam * 0.75f, h.beam * 0.3f));
            Rasterizer.render(h.funnel, funnelM, camera.getView(), camera.getProjection(),
                    image, zFleet, new PhongShader(
                            new PhongMaterial(v.getStatus().getColor(), Color.WHITE,
                                    0.36f, 0.8f, 0.5f, 50f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += h.funnel.triangleCount();
        }
        return triangles;
    }

    /**
     * Die Deckslast: ein paar Bl&ouml;cke im Laderaum.
     *
     * <p>Ihre <b>Anzahl</b> ist die Ladung. Das ist der Unterschied zu einer
     * Gr&ouml;&szlig;en&auml;nderung des Rumpfs: Bl&ouml;cke kann man z&auml;hlen, auch aus der
     * Entfernung und auch dann noch, wenn zwei Schiffe verschieden weit weg sind
     * &mdash; eine perspektivisch verkleinerte Rumpfl&auml;nge kann man das nicht.
     * Ein leeres Schiff f&auml;hrt sichtbar leer.</p>
     *
     * <p>Die H&ouml;he der Stapel variiert mit der Formsaat des Schiffs, damit nicht
     * alle Decks gleich aussehen &mdash; das ist Schmuck und tr&auml;gt bewusst keine
     * Information.</p>
     */
    private int renderDeckLoad(BufferedImage image, Vec3 cameraPos, List<PointLight> lights,
                               FVesselMeshFactory.Hull h, FVessel v, Mat4 place, float load) {
        if (load <= 0.06f) {
            return 0;
        }
        int bays = Math.max(1, Math.round(load * 5f));
        float span = h.holdFore - h.holdAft;
        if (span <= 0f) {
            return 0;
        }
        float bayLen = span / 5f * 0.82f;
        long seed = v.getSeed();
        int triangles = 0;
        Color[] tones = deckLoadTones();

        for (int b = 0; b < bays; b++) {
            float z = h.holdAft + span * ((b + 0.5f) / 5f);
            // Deterministisch aus Saat und Bucht: dasselbe Schiff sieht in jedem
            // Frame gleich aus, verschiedene Schiffe verschieden.
            long r = seed * 6364136223846793005L + (b + 1) * 1442695040888963407L;
            int hi = (int) ((r >>> 33) & 0xFFFF);
            float tiers = 0.6f + ((hi % 7) / 7f) * 0.7f;
            // An der schmalsten Stelle der Bucht messen, nicht in der Mitte:
            // sonst haengt die vordere Kante des Blocks ueber die Bordwand.
            float room = Math.min(h.halfBeamAt(z - bayLen * 0.5f),
                                  h.halfBeamAt(z + bayLen * 0.5f)) * 2f;
            float wide = Math.min(h.beam * 0.78f, room * 0.86f)
                    * (0.86f + ((hi >>> 3) % 5) / 5f * 0.14f);

            Mat4 m = place.multiply(Mat4.translation(0, h.freeboard, z))
                    .multiply(Mat4.scale(wide, h.beam * 0.42f * tiers, bayLen))
                    .multiply(Mat4.translation(0, 0.5f, 0));
            Rasterizer.render(h.cargoBlock, m, camera.getView(), camera.getProjection(),
                    image, zFleet, new PhongShader(
                            new PhongMaterial(tones[(hi >>> 6) % tones.length], Color.WHITE,
                                    0.26f, 0.9f, 0.3f, 26f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += h.cargoBlock.triangleCount();
        }
        return triangles;
    }

    private Color[] deckLoadTones() {
        FTheme theme = FTheme.getInstance();
        return new Color[] {
                FColors.darken(theme.getPrimary(), 0.15f),
                FColors.blend(theme.getAccent(), Color.BLACK, 0.35f),
                new Color(0x7A, 0x50, 0x3A),
                new Color(0x3E, 0x52, 0x60),
                new Color(0x8A, 0x8F, 0x86)
        };
    }

    private void ensureQuay() {
        if (quayMesh == null) {
            quayMesh = FVesselMeshFactory.quay(quayRadius, 0.34f);
        }
    }

    private void ensureHull() {
        if (hullCache == null) {
            // Freibord bewusst niedriger als der Tiefgang: Ein beladener Frachter
            // liegt tief im Wasser. Ein hohes Freibord macht aus dem Rumpf eine
            // Mauer, und von schraeg oben sieht man dann nur noch Bordwand.
            hullCache = FVesselMeshFactory.hull(vesselLength, vesselBeam,
                    vesselBeam * 0.46f, vesselBeam * 0.32f, hullStations);
        }
    }

    private PhongMaterial waterMaterial() {
        return new PhongMaterial(effectiveWater(), new Color(0xDF, 0xF6, 0xFF),
                0.5f, 0.4f, 1.1f * waterGloss, 150f,
                null, null, null, 1f, null, waterReflectivity, 0.02f);
    }

    private List<PointLight> buildLights() {
        FTheme theme = FTheme.getInstance();
        Vec3 sun = atmosphere.sunDirection();
        List<PointLight> lights = new ArrayList<PointLight>(3);
        lights.add(new PointLight(sun.scale(140f), effectiveSun(), sunIntensity, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(0, 280f, 0),
                FColors.blend(theme.getPrimary(), Color.WHITE, 0.45f), skyIntensity, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(-sun.x * 110f, 24f, -sun.z * 110f),
                FColors.lighten(FColors.blend(theme.getAccent(), effectiveSun(), 0.6f), 0.15f),
                rimIntensity, 1f, 0f, 0f));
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

    private static final class ScreenVessel {
        int index;
        FVessel vessel;
        float x, y;
        float radius;
        float depth;
        Color color;
    }

    private void rebuildScreen(int cw, int ch) {
        screen.clear();
        int n = model.getVesselCount();
        if (n == 0 || cw <= 0 || ch <= 0) {
            return;
        }
        double maxCargo = model.getMaxCargo();
        for (int i = 0; i < n; i++) {
            FVessel v = model.getVessel(i);
            Vec3 pos = vesselPosition(v);
            float load = (float) Math.cbrt(Math.max(0.05, v.getCargo() / maxCargo));
            float s = vesselScale * v.getScale() * (0.65f + 0.5f * load);

            float[] p = camera.project(pos, cw, ch);
            float[] e = camera.project(new Vec3(pos.x + vesselLength * s * 0.5f, pos.y, pos.z), cw, ch);
            if (p == null || e == null) {
                continue;
            }
            ScreenVessel sv = new ScreenVessel();
            sv.index = i;
            sv.vessel = v;
            sv.x = p[0];
            sv.y = p[1];
            sv.depth = p[2];
            sv.color = colorFor(v, i);
            float dx = e[0] - p[0];
            float dy = e[1] - p[1];
            sv.radius = Math.max(5f, (float) Math.sqrt(dx * dx + dy * dy));
            screen.add(sv);
        }
        screen.sort(new Comparator<ScreenVessel>() {
            @Override
            public int compare(ScreenVessel a, ScreenVessel b) {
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

            syncAtmosphere();
            atmosphere.paintBackdrop(g2, w, h, lastHorizonY);
            if (seaFrame != null) {
                g2.drawImage(seaFrame, 0, 0, w, h, null);
            }
            if (showHorizon) {
                atmosphere.paintFogBand(g2, w, h, lastHorizonY);
                atmosphere.paintSunDisc(g2, w, h, camera);
            }
            // Zwischen den Lagen: Fahrrinnen und Kielwasser liegen auf dem Wasser,
            // aber unter den Schiffen - ganz ohne Tiefenvergleich.
            if (showLanes) {
                paintLanes(g2, w, h);
            }
            if (showWakes) {
                paintWakes(g2, w, h);
            }
            if (fleetFrame != null) {
                g2.drawImage(fleetFrame, 0, 0, w, h, null);
            }
            if (showGlitter) {
                glitter.paint(g2, sparks, FColors.lighten(effectiveSun(), 0.45f));
            }
            if (showLabels) {
                paintLabels(g2, w, h);
            }
            if (showHud) {
                paintHud(g2, w, h);
            }
            if (showTooltip && hoverIndex >= 0 && hoverProgress > 0.02f) {
                paintTooltip(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }

    /** Die Fahrrinnen als d&uuml;nne Bahnen auf dem Wasser. */
    private void paintLanes(Graphics2D g2, int w, int h) {
        int n = model.getLaneCount();
        if (n == 0 || laneIntensity <= 0.01f) {
            return;
        }
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[] { 5f, 7f }, 0f));
            Color col = FColors.lighten(effectiveWater(), 0.55f);
            int alpha = Math.round(110 * clamp(laneIntensity, 0f, 1f));
            gg.setColor(FColors.withAlpha(col, alpha));

            for (int i = 0; i < n; i++) {
                FLane lane = model.getLane(i);
                Vec3 a = portPos(lane.getFromPort());
                Vec3 b = portPos(lane.getToPort());
                GeneralPath path = new GeneralPath();
                boolean started = false;
                for (int k = 0; k <= 28; k++) {
                    float t = k / 28f;
                    Vec3 p = lane.pointAt(a, b, t);
                    float[] sp = camera.project(new Vec3(p.x, 0.02f, p.z), w, h);
                    if (sp == null) {
                        continue;
                    }
                    if (!started) {
                        path.moveTo(sp[0], sp[1]);
                        started = true;
                    } else {
                        path.lineTo(sp[0], sp[1]);
                    }
                }
                if (started) {
                    gg.draw(path);
                }
            }
        } finally {
            gg.dispose();
        }
    }

    /**
     * Das Kielwasser: ein verblassendes Band entlang des zur&uuml;ckgelegten Wegs.
     *
     * <p>Gemalt als Folge einzelner Vierecke statt als ein Polygon &mdash; nur so
     * kann jedes St&uuml;ck seine eigene Deckkraft tragen. Ein Polygon mit
     * Farbverlauf s&auml;he &auml;hnlich aus, k&ouml;nnte aber keine Kurve verblassen lassen,
     * und Kurven sind hier der Normalfall.</p>
     */
    private void paintWakes(Graphics2D g2, int w, int h) {
        if (wakes.isEmpty() || wakeIntensity <= 0.01f) {
            return;
        }
        double maxCargo = model.getMaxCargo();
        // Gischt, nicht aufgehelltes Wasser: Ein nur aufgehellter Wasserton ist grau
        // und liest sich als Fahrbahn. Schaum ist fast weiss und behaelt nur einen
        // Hauch der Wasserfarbe.
        Color foam = FColors.blend(FColors.lighten(effectiveWater(), 0.6f), Color.WHITE, 0.72f);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            for (int i = 0; i < model.getVesselCount(); i++) {
                FVessel v = model.getVessel(i);
                FWake wk = wakes.get(v);
                if (wk == null || wk.size() < 2) {
                    continue;
                }
                float load = (float) Math.cbrt(Math.max(0.05, v.getCargo() / maxCargo));
                float halfW = wakeWidth * (0.45f + 0.75f * load) * vesselScale * 0.5f;
                boolean hot = (i == hoverIndex);

                for (int k = 0; k + 1 < wk.size(); k++) {
                    Vec3 p0 = wk.point(k);
                    Vec3 p1 = wk.point(k + 1);
                    if (p0 == null || p1 == null) {
                        continue;
                    }
                    float f0 = wk.freshness(k, time);
                    float f1 = wk.freshness(k + 1, time);
                    if (f0 <= 0.01f && f1 <= 0.01f) {
                        continue;
                    }
                    float dx = p1.x - p0.x;
                    float dz = p1.z - p0.z;
                    float len = (float) Math.sqrt(dx * dx + dz * dz);
                    if (len < 1e-5f) {
                        continue;
                    }
                    // Senkrechte in der XZ-Ebene; die Spur weitet sich nach hinten,
                    // wie eine echte Bugwelle es tut.
                    float nx = -dz / len;
                    float nz = dx / len;
                    float w0 = halfW * (1.1f - 0.45f * f0);
                    float w1 = halfW * (1.1f - 0.45f * f1);

                    float[] a = camera.project(new Vec3(p0.x + nx * w0, 0.03f, p0.z + nz * w0), w, h);
                    float[] b = camera.project(new Vec3(p0.x - nx * w0, 0.03f, p0.z - nz * w0), w, h);
                    float[] c = camera.project(new Vec3(p1.x - nx * w1, 0.03f, p1.z - nz * w1), w, h);
                    float[] d = camera.project(new Vec3(p1.x + nx * w1, 0.03f, p1.z + nz * w1), w, h);
                    if (a == null || b == null || c == null || d == null) {
                        continue;
                    }
                    GeneralPath q = new GeneralPath();
                    q.moveTo(a[0], a[1]);
                    q.lineTo(b[0], b[1]);
                    q.lineTo(c[0], c[1]);
                    q.lineTo(d[0], d[1]);
                    q.closePath();

                    // Verlauf entlang des Abschnitts statt einer Stufe je Quad.
                    // Mit einer Farbe je Abschnitt zerf&auml;llt die Spur sichtbar in
                    // Bausteine - und der Betrachter sieht dann die Bauweise
                    // statt der Bewegung.
                    float boost = hot ? 1.35f : 1f;
                    int a0 = Math.round(clamp(f0 * f0 * wakeIntensity * boost, 0f, 1f) * 125);
                    int a1 = Math.round(clamp(f1 * f1 * wakeIntensity * boost, 0f, 1f) * 125);
                    if (a0 <= 1 && a1 <= 1) {
                        continue;
                    }
                    float mx0 = (a[0] + b[0]) * 0.5f;
                    float my0 = (a[1] + b[1]) * 0.5f;
                    float mx1 = (c[0] + d[0]) * 0.5f;
                    float my1 = (c[1] + d[1]) * 0.5f;
                    if (Math.abs(mx1 - mx0) < 0.01f && Math.abs(my1 - my0) < 0.01f) {
                        gg.setColor(FColors.withAlpha(foam, (a0 + a1) / 2));
                    } else {
                        gg.setPaint(new GradientPaint(mx0, my0, FColors.withAlpha(foam, a0),
                                mx1, my1, FColors.withAlpha(foam, a1)));
                    }
                    gg.fill(q);
                }
            }
        } finally {
            gg.dispose();
        }
    }

    private void paintLabels(Graphics2D g2, int w, int h) {
        FTheme theme = FTheme.getInstance();
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm = gg.getFontMetrics();
            List<Rectangle2D.Float> taken = new ArrayList<Rectangle2D.Float>();

            // Haefen zuerst - sie liegen fest und sollen von Schiffen ueberdeckt werden
            if (showPorts) {
                for (int i = 0; i < model.getPortCount(); i++) {
                    FPort p = model.getPort(i);
                    float[] sp = camera.project(new Vec3(p.getX(), 0.4f, p.getZ()), w, h);
                    if (sp == null) {
                        continue;
                    }
                    String name = p.displayName();
                    int tw = fm.stringWidth(name);
                    Rectangle2D.Float box = place(taken, sp[0] - tw * 0.5f - 5,
                            sp[1] - fm.getAscent() - 2, tw + 10, fm.getHeight());
                    if (box == null) {
                        continue;
                    }
                    gg.setColor(FColors.withAlpha(theme.getBackground(), 150));
                    gg.fill(new RoundRectangle2D.Float(box.x, box.y, box.width, box.height, 6, 6));
                    gg.setColor(FColors.withAlpha(theme.getTextMuted(), 220));
                    gg.drawString(name, box.x + 5, box.y + 2 + fm.getAscent());
                }
            }

            for (int i = 0; i < screen.size(); i++) {
                ScreenVessel sv = screen.get(i);
                boolean hot = (sv.index == hoverIndex);
                boolean sel = (sv.index == selectedIndex);
                float heat = hot ? hoverProgress : 0f;

                if (sel || heat > 0.01f) {
                    float r = sv.radius * (1.5f + 0.4f * heat);
                    gg.setStroke(new BasicStroke(sel ? 1.6f : 1.1f));
                    gg.setColor(FColors.withAlpha(sv.vessel.getStatus().getColor(),
                            sel ? 200 : Math.round(150 * heat)));
                    gg.draw(new Ellipse2D.Float(sv.x - r, sv.y - r * 0.5f, r * 2, r));
                }

                String name = sv.vessel.displayName();
                int tw = fm.stringWidth(name);
                float ly = sv.y - sv.radius * 0.8f - 6;
                Rectangle2D.Float box = place(taken, sv.x - tw * 0.5f - 5,
                        ly - fm.getAscent() - 2, tw + 10, fm.getHeight());
                if (box == null && !(sel || hot)) {
                    continue;   // Kein Platz - lieber nichts als Buchstabensalat
                }
                if (box == null) {
                    // Ausgewaehltes oder beruehrtes Schiff hat Vorrang und wird
                    // notfalls ueber ein anderes Schild gelegt.
                    box = new Rectangle2D.Float(sv.x - tw * 0.5f - 5,
                            ly - fm.getAscent() - 2, tw + 10, fm.getHeight());
                    taken.add(box);
                }
                int alpha = 150 + Math.round(105 * heat);
                gg.setColor(FColors.withAlpha(theme.getBackground(), Math.round(alpha * 0.55f)));
                gg.fill(new RoundRectangle2D.Float(box.x, box.y, box.width, box.height, 6, 6));
                gg.setColor(FColors.withAlpha(theme.getText(), alpha));
                gg.drawString(name, box.x + 5, box.y + 2 + fm.getAscent());
            }
        } finally {
            gg.dispose();
        }
    }

    /**
     * Sucht einen freien Platz f&uuml;r ein Schild, beginnend an der Wunschstelle
     * und dann stufenweise nach oben.
     *
     * <p>Ein Bild mit &uuml;bereinandergedruckten Namen ist nicht dichter beschriftet
     * &mdash; es ist unbeschriftet, weil keiner der Namen mehr lesbar ist. Wenn
     * kein Platz da ist, ist die ehrliche Antwort {@code null}; der Tooltip
     * liefert den Namen dann auf Nachfrage.</p>
     *
     * @return das belegte Rechteck, oder {@code null}, wenn nichts frei war
     */
    private static Rectangle2D.Float place(List<Rectangle2D.Float> taken,
                                           float x, float y, float w, float h) {
        float step = h + 2f;
        for (int attempt = 0; attempt < 5; attempt++) {
            Rectangle2D.Float box = new Rectangle2D.Float(x, y - attempt * step, w, h);
            boolean free = true;
            for (int i = 0; i < taken.size(); i++) {
                if (taken.get(i).intersects(box)) {
                    free = false;
                    break;
                }
            }
            if (free) {
                taken.add(box);
                return box;
            }
        }
        return null;
    }

    private void paintHud(Graphics2D g2, int w, int h) {
        int n = model.getVesselCount();
        if (n == 0) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        int held = 0;
        int delayed = 0;
        double cargo = 0;
        for (int i = 0; i < n; i++) {
            FVessel v = model.getVessel(i);
            if (v.getStatus() == FVesselStatus.HELD) {
                held++;
            } else if (v.getStatus() == FVesselStatus.DELAYED) {
                delayed++;
            }
            if (v.getStatus().isMoving()) {
                cargo += v.getCargo();
            }
        }
        FVesselStatus worst = held > 0 ? FVesselStatus.HELD
                : (delayed > 0 ? FVesselStatus.DELAYED : FVesselStatus.UNDERWAY);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.TITLE).deriveFont(Font.BOLD));
            FontMetrics fm = gg.getFontMetrics();
            String head = worst.getLabel().toUpperCase();
            float x = 22;
            float y = h - 22;
            float dot = 5f;
            gg.setColor(worst.getColor());
            gg.fill(new Ellipse2D.Float(x, y - fm.getAscent() * 0.45f - dot, dot * 2, dot * 2));
            gg.setColor(FColors.lighten(worst.getColor(), 0.35f));
            gg.drawString(head, x + dot * 2 + 10, y);

            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fc = gg.getFontMetrics();
            String unit = model.getCargoUnit() == null ? "" : " " + model.getCargoUnit();
            String line = n + " Schiffe · " + held + " fest · " + delayed + " verzögert · "
                    + VALUE_FORMAT.format(cargo) + unit + " unterwegs";
            gg.setColor(theme.getTextMuted());
            gg.drawString(line, w - 22 - fc.stringWidth(line), y);
        } finally {
            gg.dispose();
        }
    }

    private void paintTooltip(Graphics2D g2, int w, int h) {
        ScreenVessel sv = find(hoverIndex);
        if (sv == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FVessel v = sv.vessel;
        String unit = model.getCargoUnit() == null ? "" : " " + model.getCargoUnit();
        FLane lane = (v.getLane() >= 0 && v.getLane() < model.getLaneCount())
                ? model.getLane(v.getLane()) : null;

        List<String> lines = new ArrayList<String>();
        lines.add(v.displayName());
        if (lane != null) {
            FPort a = model.getPort(v.isInbound() ? lane.getToPort() : lane.getFromPort());
            FPort b = model.getPort(v.isInbound() ? lane.getFromPort() : lane.getToPort());
            lines.add(a.displayName() + " → " + b.displayName() + " · " + v.getStatus().getLabel());
        } else {
            lines.add(v.getStatus().getLabel());
        }
        lines.add("Fortschritt: " + PCT_FORMAT.format(v.getReportedProgress() * 100) + " %");
        lines.add("Ladung: " + VALUE_FORMAT.format(v.getCargo()) + unit);
        float drift = v.getDrift();
        if (Math.abs(drift) > 0.004f) {
            lines.add("Koppelabweichung: " + (drift > 0 ? "+" : "")
                    + PCT_FORMAT.format(drift * 100) + " %");
        }
        if (v.getInfo() != null && !v.getInfo().isEmpty()) {
            lines.add(v.getInfo());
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
            float bx = clamp(sv.x + 16, 4, Math.max(4, w - bw - 4));
            float by = clamp(sv.y - bh - 12, 4, Math.max(4, h - bh - 4));

            gg.setColor(FColors.withAlpha(theme.getBackground(), 234));
            gg.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 10, 10));
            gg.setColor(FColors.withAlpha(v.getStatus().getColor(), 190));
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
                int idx = pickVessel(e.getX(), e.getY());
                selectedIndex = idx;
                if (idx >= 0) {
                    fireSelected(idx, model.getVessel(idx));
                }
                repaint();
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
                camera.setPitch(clamp(camera.getPitch() - dy * 0.25f, MIN_PITCH_DEG, MAX_PITCH_DEG));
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
        int idx = pickVessel(x, y);
        if (idx != hoverIndex) {
            hoverIndex = idx;
            fireHovered(idx, idx >= 0 ? model.getVessel(idx) : null);
            markDirty();
        }
    }

    /**
     * Findet das Schiff an einer Bildschirmposition. Bei Gleichstand gewinnt das
     * n&auml;here &mdash; es liegt auch im Bild vorn.
     *
     * @return Index im Model oder -1
     */
    public int pickVessel(int x, int y) {
        int best = -1;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < screen.size(); i++) {
            ScreenVessel sv = screen.get(i);
            float dx = x - sv.x;
            float dy = y - sv.y;
            float r = sv.radius * 1.3f;
            if (dx * dx + dy * dy > r * r) {
                continue;
            }
            if (sv.depth < bestDepth) {
                bestDepth = sv.depth;
                best = sv.index;
            }
        }
        return best;
    }

    private ScreenVessel find(int index) {
        for (int i = 0; i < screen.size(); i++) {
            if (screen.get(i).index == index) {
                return screen.get(i);
            }
        }
        return null;
    }

    // ============================================================== Farben

    /** Farbe eines Schiffs: gesetzt, sonst nach Kategorie, sonst nach Status. */
    public Color colorFor(FVessel v, int index) {
        if (v.getColor() != null) {
            return v.getColor();
        }
        String cat = v.getCategory();
        if (cat != null && !cat.isEmpty()) {
            Map<String, Integer> idx = ensureCategoryIndex();
            Integer pos = idx.get(cat);
            if (pos != null) {
                int n = Math.max(1, idx.size());
                return rampColor(n == 1 ? 0.4f : pos.floatValue() / (n - 1));
            }
        }
        return FColors.blend(effectiveHull(), v.getStatus().getColor(), 0.3f);
    }

    /** Farbrampe f&uuml;r Kategorien. */
    public Color rampColor(float t) {
        FTheme theme = FTheme.getInstance();
        float k = clamp(t, 0f, 1f);
        Color a = FColors.blend(theme.getPrimary(), Color.WHITE, 0.3f);
        Color m = effectiveHull();
        Color z = new Color(0xE0, 0xA8, 0x62);
        return (k < 0.5f) ? FColors.blend(a, m, k * 2f) : FColors.blend(m, z, (k - 0.5f) * 2f);
    }

    private Map<String, Integer> ensureCategoryIndex() {
        if (categoryIndex != null) {
            return categoryIndex;
        }
        Map<String, Integer> map = new HashMap<String, Integer>();
        int next = 0;
        for (int i = 0; i < model.getVesselCount(); i++) {
            String c = model.getVessel(i).getCategory();
            if (c != null && !c.isEmpty() && !map.containsKey(c)) {
                map.put(c, Integer.valueOf(next++));
            }
        }
        categoryIndex = map;
        return map;
    }

    private void syncAtmosphere() {
        atmosphere.setSkyTop(FTheme.getInstance().getBackground());
        atmosphere.setHorizonColor(effectiveHorizon());
        atmosphere.setDeepColor(effectiveWater());
        atmosphere.setSunColor(effectiveSun());
    }

    private Color effectiveHull() {
        return hullColor != null ? hullColor : new Color(0xC6, 0xD2, 0xDA);
    }

    private Color effectiveQuay() {
        return quayColor != null ? quayColor : new Color(0x3E, 0x47, 0x52);
    }

    private Color effectiveWater() {
        if (waterColor != null) {
            return waterColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(FColors.blend(t.getBackground(), t.getPrimary(), 0.2f),
                new Color(0x08, 0x2A, 0x52), 0.55f);
    }

    private Color effectiveHorizon() {
        if (horizonColor != null) {
            return horizonColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(FColors.blend(t.getBackground(), t.getPrimary(), 0.34f),
                new Color(0x2A, 0x3E, 0x58), 0.45f);
    }

    private Color effectiveSun() {
        return sunColor != null ? sunColor : new Color(0xFF, 0xD9, 0x92);
    }

    // ============================================================== Events

    private void fireRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).mapRendered(tris, millis);
        }
    }

    private void fireSelected(int index, FVessel v) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).vesselSelected(index, v);
        }
    }

    private void fireHovered(int index, FVessel v) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).vesselHovered(index, v);
        }
    }

    private void fireArrived(int index, FVessel v, FPort p) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).vesselArrived(index, v, p);
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
