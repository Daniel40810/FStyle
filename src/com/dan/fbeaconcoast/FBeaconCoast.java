package com.dan.fbeaconcoast;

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
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.sky.Atmosphere;
import com.dan.rayphong.sky.StarField;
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
import java.awt.geom.Point2D;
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
 * <b>FBeaconCoast</b> &mdash; eine Bucht voller Leuchtfeuer, eines je System.
 *
 * <h3>Zwei Kennzahlen, zwei Sinne</h3>
 * <p>Jedes Feuer tr&auml;gt zwei unabh&auml;ngige Werte, und sie sprechen verschiedene
 * Wahrnehmungen an:</p>
 * <ul>
 *   <li><b>Auslastung &rarr; Drehzahl.</b> Bewegungsgeschwindigkeit ist die
 *       einzige Gr&ouml;&szlig;e, die man ohne Bezugsma&szlig;stab und aus dem Augenwinkel
 *       richtig einsch&auml;tzt. Ein rasendes Feuer ist &Uuml;berlast, bevor irgendwer
 *       eine Legende gelesen hat.</li>
 *   <li><b>Durchsatz &rarr; Reichweite und Helligkeit des Strahls.</b> Ein weit
 *       hinausgreifender Strahl bedeutet viel bewegte Menge.</li>
 * </ul>
 * <p>Das Zusammenspiel ergibt die vier F&auml;lle, um die es geht: weit und langsam
 * (gesund), kurz und schnell (Engpass), weit und schnell (am Limit), kurz und
 * langsam (leerlaufend) &mdash; unterscheidbar auf einen Blick, ohne Zahlenvergleich.</p>
 *
 * <h3>Warum eine Bucht</h3>
 * <p>Die Feuer stehen auf einem Kreisbogen, dessen Mittelpunkt die Kamera ist.
 * Damit haben alle denselben Abstand und dieselbe Gr&ouml;&szlig;e &mdash; kein System ist
 * durch seine Lage bevorzugt, keines verschwindet hinter einem anderen. Eine
 * gerade K&uuml;ste k&ouml;nnte das nicht: dort staffeln sich die entfernten T&uuml;rme
 * hintereinander, und wer zuf&auml;llig am Ende steht, wird nie gesehen.</p>
 *
 * <h3>Die Kennung</h3>
 * <p>{@link FBeaconRhythm} tr&auml;gt bewusst <b>keine</b> Kennzahl. An einer echten
 * K&uuml;ste ist der Rhythmus die Identit&auml;t eines Feuers; w&uuml;rde er mit einem
 * Messwert schwanken, verl&ouml;re man die Wiedererkennung &uuml;ber Tage hinweg. Genau
 * dieses Prinzip ist &uuml;bernommen.</p>
 *
 * @author com.dan
 */
public class FBeaconCoast extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final int TICK_MS = 25;
    private static final long RENDER_BUDGET_MS = 40;

    private static final float MIN_PITCH_DEG = 1.5f;
    private static final float MAX_PITCH_DEG = 62f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");
    private static final DecimalFormat PCT_FORMAT = new DecimalFormat("#,##0");

    // ------------------------------------------------------------ Bausteine

    private FBeaconCoastModel model = new DefaultFBeaconCoastModel();
    private final WaterSurface water = new WaterSurface();
    private final Atmosphere atmosphere = new Atmosphere();
    private final StarField stars = new StarField();
    private final Camera camera = new Camera();

    // ------------------------------------------------------------ Bucht

    private float bayRadius = 9.5f;
    private float arcDegrees = 150f;
    private float shoreWidth = 9f;
    private float crestHeight = 3.2f;
    private float shoreRoughness = 0.45f;
    private int shoreRings = 7;
    private int shoreSlices = 64;

    private float waterExtent = 9f;
    private float horizonReach = 14f;
    private int waterResolution = 52;

    // ------------------------------------------------------------ T&uuml;rme

    private float towerScale = 1f;
    private int towerSlices = 18;
    private float headlandRadius = 0.85f;
    private boolean showHeadlands = true;

    // ------------------------------------------------------------ Feuer

    private float slowPeriodSeconds = 12f;
    private float fastPeriodSeconds = 2.2f;
    private float beamLength = 9f;
    private float beamHalfAngleDeg = 7f;
    private float beamIntensity = 1f;
    private float beamTiltDeg = 3.5f;
    private boolean twinBeam = true;
    private int beamLayers = 4;
    private boolean showBeams = true;
    private float lampGlow = 1f;

    // ------------------------------------------------------------ Licht

    private float moonAzimuth = 214f;
    private float moonElevation = 24f;
    private float moonIntensity = 1.5f;
    private float skyIntensity = 0.35f;
    private float rimIntensity = 0.5f;
    private float ambientIntensity = 0.22f;

    // ------------------------------------------------------------ Schalter

    private boolean showStars = true;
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

    private Color towerColor;
    private Color bandColor;
    private Color rockColor;
    private Color waterColor;
    private Color horizonColor;
    private Color deepColor;
    private Color moonColor;

    // ------------------------------------------------------------ Live-Zustand

    private float time = 0f;
    private transient float adaptiveScale = 1f;
    private transient long lastTickNanos = System.nanoTime();
    private transient boolean dirty = true;

    private transient BufferedImage frame;
    private transient float[] zBuffer;
    private transient int zW = -1;
    private transient int zH = -1;

    private transient float lastHorizonY;
    private transient int lastTriangles;

    private transient Mesh shoreMesh;
    private transient Mesh headlandMesh;
    private transient final Map<Integer, FBeaconMeshFactory.Tower> towerCache =
            new HashMap<Integer, FBeaconMeshFactory.Tower>();

    private transient final List<ScreenBeacon> screenBeacons = new ArrayList<ScreenBeacon>();
    private transient float[] beamAngles = new float[0];
    private transient float[] sweepSign = new float[0];

    private transient int hoverIndex = -1;
    private transient int selectedIndex = -1;
    private transient float hoverProgress = 0f;
    private transient boolean dragging;
    private transient int dragX, dragY;

    private transient Timer timer;
    private transient Map<String, Integer> categoryIndex;

    private transient final List<FBeaconCoastListener> listeners =
            new ArrayList<FBeaconCoastListener>();

    private transient final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            categoryIndex = null;
            syncBeamArrays();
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

    public FBeaconCoast() {
        setOpaque(true);
        setDoubleBuffered(true);

        camera.setFovY(44f);
        camera.setNear(0.08f);
        camera.setFar(600f);
        camera.setYaw(0f);
        camera.setPitch(13f);
        camera.setDistance(20f);
        // Zielpunkt in Richtung Bucht verschoben und leicht angehoben: Der Blick
        // liegt damit auf den Laternen, nicht auf dem leeren Wasser davor.
        camera.setTarget(new Vec3(0f, 1.6f, -bayRadius * 0.45f));

        water.setAmplitude(0.10f);
        water.setWavelength(6.4f);
        water.setChoppiness(0.5f);
        water.setSpeed(0.85f);

        atmosphere.setSunAzimuth(moonAzimuth);
        atmosphere.setSunElevation(moonElevation);
        atmosphere.setSunHaloScale(0.24f);
        atmosphere.setFogStrength(0.75f);
        stars.setCount(200);
        stars.setTwinkleSpeed(0.9f);

        model.addPropertyChangeListener(modelListener);
        syncBeamArrays();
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
        return isPreferredSizeSet() ? super.getPreferredSize() : new Dimension(880, 500);
    }

    // ============================================================== Properties

    public FBeaconCoastModel getModel() {
        return model;
    }

    public void setModel(FBeaconCoastModel model) {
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
        syncBeamArrays();
        markDirty();
    }

    /** Der Seegang der Bucht. */
    public WaterSurface getWaterSurface() { return water; }

    /** Himmel, Mondstand und Horizontdunst. */
    public Atmosphere getAtmosphere() { return atmosphere; }

    public StarField getStarField() { return stars; }

    public Camera getCamera() { return camera; }

    // ---- Kamera

    public float getYaw() { return camera.getYaw(); }

    public void setYaw(float degrees) {
        camera.setYaw(degrees);
        markDirty();
    }

    public float getPitch() { return camera.getPitch(); }

    /** Blickwinkel über dem Wasser in Grad, geklemmt auf 1.5..62. */
    public void setPitch(float degrees) {
        camera.setPitch(clamp(degrees, MIN_PITCH_DEG, MAX_PITCH_DEG));
        markDirty();
    }

    public float getDistance() { return camera.getDistance(); }

    public void setDistance(float distance) {
        camera.setDistance(clamp(distance, 3f, 60f));
        markDirty();
    }

    public boolean isAutoOrbit() { return autoOrbit; }

    public void setAutoOrbit(boolean b) { this.autoOrbit = b; markDirty(); }

    public float getAutoOrbitSpeed() { return autoOrbitSpeed; }

    public void setAutoOrbitSpeed(float degreesPerSecond) { this.autoOrbitSpeed = degreesPerSecond; }

    // ---- Bucht

    public float getBayRadius() { return bayRadius; }

    /** Abstand der Feuer vom Betrachter. */
    public void setBayRadius(float v) {
        this.bayRadius = clamp(v, 3f, 40f);
        camera.setTarget(new Vec3(0f, 1.6f, -this.bayRadius * 0.45f));
        shoreMesh = null;
        markDirty();
    }

    public float getArcDegrees() { return arcDegrees; }

    /** &Ouml;ffnungswinkel der Bucht in Grad. */
    public void setArcDegrees(float v) {
        this.arcDegrees = clamp(v, 30f, 340f);
        shoreMesh = null;
        markDirty();
    }

    public float getShoreWidth() { return shoreWidth; }

    public void setShoreWidth(float v) {
        this.shoreWidth = clamp(v, 0.5f, 40f);
        shoreMesh = null;
        markDirty();
    }

    public float getCrestHeight() { return crestHeight; }

    /** H&ouml;he des Landr&uuml;ckens hinter der Uferlinie. */
    public void setCrestHeight(float v) {
        this.crestHeight = clamp(v, 0f, 20f);
        shoreMesh = null;
        markDirty();
    }

    public float getShoreRoughness() { return shoreRoughness; }

    public void setShoreRoughness(float v) {
        this.shoreRoughness = clamp(v, 0f, 1f);
        shoreMesh = null;
        markDirty();
    }

    public int getShoreRings() { return shoreRings; }

    public void setShoreRings(int v) {
        this.shoreRings = (int) clamp(v, 3, 40);
        shoreMesh = null;
        markDirty();
    }

    public int getShoreSlices() { return shoreSlices; }

    public void setShoreSlices(int v) {
        this.shoreSlices = (int) clamp(v, 12, 220);
        shoreMesh = null;
        markDirty();
    }

    public float getWaterExtent() { return waterExtent; }

    public void setWaterExtent(float v) { this.waterExtent = clamp(v, 1f, 30f); markDirty(); }

    public float getHorizonReach() { return horizonReach; }

    public void setHorizonReach(float v) { this.horizonReach = clamp(v, 1f, 40f); markDirty(); }

    public int getWaterResolution() { return waterResolution; }

    public void setWaterResolution(int v) {
        this.waterResolution = (int) clamp(v, 8, 220);
        markDirty();
    }

    // ---- T&uuml;rme

    public float getTowerScale() { return towerScale; }

    public void setTowerScale(float v) { this.towerScale = clamp(v, 0.2f, 5f); markDirty(); }

    public int getTowerSlices() { return towerSlices; }

    public void setTowerSlices(int v) {
        this.towerSlices = (int) clamp(v, 8, 64);
        towerCache.clear();
        markDirty();
    }

    public float getHeadlandRadius() { return headlandRadius; }

    public void setHeadlandRadius(float v) {
        this.headlandRadius = clamp(v, 0.1f, 6f);
        headlandMesh = null;
        markDirty();
    }

    public boolean isShowHeadlands() { return showHeadlands; }

    /** Einzelne Felsen unter den T&uuml;rmen. Aus, wenn die K&uuml;ste allein tragen soll. */
    public void setShowHeadlands(boolean b) { this.showHeadlands = b; markDirty(); }

    // ---- Feuer

    public float getSlowPeriodSeconds() { return slowPeriodSeconds; }

    /** Umlaufdauer bei Auslastung 0. */
    public void setSlowPeriodSeconds(float v) { this.slowPeriodSeconds = clamp(v, 1f, 120f); }

    public float getFastPeriodSeconds() { return fastPeriodSeconds; }

    /** Umlaufdauer bei Auslastung 1 &mdash; unter etwa 1.5&nbsp;s wird Drehung zu Flackern. */
    public void setFastPeriodSeconds(float v) { this.fastPeriodSeconds = clamp(v, 0.6f, 60f); }

    public float getBeamLength() { return beamLength; }

    /** Reichweite des Strahls beim gr&ouml;&szlig;ten Durchsatz im Datensatz. */
    public void setBeamLength(float v) { this.beamLength = clamp(v, 1f, 60f); markDirty(); }

    public float getBeamHalfAngleDeg() { return beamHalfAngleDeg; }

    public void setBeamHalfAngleDeg(float v) { this.beamHalfAngleDeg = clamp(v, 0.5f, 45f); repaint(); }

    public float getBeamIntensity() { return beamIntensity; }

    public void setBeamIntensity(float v) { this.beamIntensity = clamp(v, 0f, 3f); repaint(); }

    public float getBeamTiltDeg() { return beamTiltDeg; }

    /** Neigung des Strahls nach unten &mdash; ein waagerechter Strahl trifft nie das Wasser. */
    public void setBeamTiltDeg(float v) { this.beamTiltDeg = clamp(v, -20f, 40f); repaint(); }

    public boolean isTwinBeam() { return twinBeam; }

    /** Zweiter Strahl gegen&uuml;ber &mdash; wie bei einer echten Doppeloptik. */
    public void setTwinBeam(boolean b) { this.twinBeam = b; repaint(); }

    public int getBeamLayers() { return beamLayers; }

    /** Anzahl der &uuml;bereinandergelegten Strahlkeile; mehr = weicher. */
    public void setBeamLayers(int v) { this.beamLayers = (int) clamp(v, 1, 12); repaint(); }

    public boolean isShowBeams() { return showBeams; }

    public void setShowBeams(boolean b) { this.showBeams = b; repaint(); }

    public float getLampGlow() { return lampGlow; }

    public void setLampGlow(float v) { this.lampGlow = clamp(v, 0f, 3f); repaint(); }

    // ---- Licht

    public float getMoonAzimuth() { return moonAzimuth; }

    public void setMoonAzimuth(float degrees) {
        this.moonAzimuth = degrees;
        atmosphere.setSunAzimuth(degrees);
        markDirty();
    }

    public float getMoonElevation() { return moonElevation; }

    public void setMoonElevation(float degrees) {
        this.moonElevation = degrees;
        atmosphere.setSunElevation(degrees);
        markDirty();
    }

    public float getMoonIntensity() { return moonIntensity; }

    public void setMoonIntensity(float v) { this.moonIntensity = Math.max(0f, v); markDirty(); }

    public float getSkyIntensity() { return skyIntensity; }

    public void setSkyIntensity(float v) { this.skyIntensity = Math.max(0f, v); markDirty(); }

    public float getRimIntensity() { return rimIntensity; }

    public void setRimIntensity(float v) { this.rimIntensity = Math.max(0f, v); markDirty(); }

    public float getAmbientIntensity() { return ambientIntensity; }

    public void setAmbientIntensity(float v) { this.ambientIntensity = Math.max(0f, v); markDirty(); }

    // ---- Schalter

    public boolean isShowStars() { return showStars; }

    public void setShowStars(boolean b) { this.showStars = b; repaint(); }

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

    public Color getTowerColor() { return towerColor; }

    public void setTowerColor(Color c) { this.towerColor = c; markDirty(); }

    public Color getBandColor() { return bandColor; }

    public void setBandColor(Color c) { this.bandColor = c; markDirty(); }

    public Color getRockColor() { return rockColor; }

    public void setRockColor(Color c) { this.rockColor = c; markDirty(); }

    public Color getWaterColor() { return waterColor; }

    public void setWaterColor(Color c) { this.waterColor = c; markDirty(); }

    public Color getHorizonColor() { return horizonColor; }

    public void setHorizonColor(Color c) { this.horizonColor = c; markDirty(); }

    public Color getDeepColor() { return deepColor; }

    public void setDeepColor(Color c) { this.deepColor = c; markDirty(); }

    public Color getMoonColor() { return moonColor; }

    public void setMoonColor(Color c) { this.moonColor = c; markDirty(); }

    // ---- Zustand

    public float getTime() { return time; }

    public void setTime(float seconds) { this.time = seconds; markDirty(); }

    public int getHoveredIndex() { return hoverIndex; }

    public int getSelectedIndex() { return selectedIndex; }

    public void setSelectedIndex(int index) {
        this.selectedIndex = (index >= 0 && index < model.getBeaconCount()) ? index : -1;
        repaint();
    }

    public int getLastTriangleCount() { return lastTriangles; }

    /** Aktueller Drehwinkel eines Feuers in Grad &mdash; f&uuml;r Tests und Kopplungen. */
    public float getBeamAngle(int index) {
        return (index >= 0 && index < beamAngles.length)
                ? (float) Math.toDegrees(beamAngles[index]) : 0f;
    }

    /** Umlaufdauer eines Feuers in Sekunden, abgeleitet aus seiner Auslastung. */
    public float periodOf(FBeacon b) {
        float k = clamp(b.getLoad(), 0f, 1f);
        // Quadratisch: Der spuerbare Sprung soll im oberen Lastbereich liegen,
        // wo er zaehlt - zwischen 20 und 30 Prozent interessiert niemanden.
        return slowPeriodSeconds + (fastPeriodSeconds - slowPeriodSeconds) * (k * k);
    }

    public void addFBeaconCoastListener(FBeaconCoastListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFBeaconCoastListener(FBeaconCoastListener l) {
        listeners.remove(l);
    }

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
            time += dt;
            advanceBeams(dt);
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
     * Dreht alle Feuer weiter und meldet, wenn ein Strahl den Betrachter
     * &uuml;berstreicht.
     *
     * <p>Die Winkel werden <b>schrittweise</b> fortgeschrieben und nicht aus der
     * absoluten Zeit berechnet. Nur so bleibt die Drehung stetig, wenn sich die
     * Auslastung &auml;ndert: Bei einer Formel {@code 2*pi*t/periode} w&uuml;rde jedes
     * neue Messintervall das Feuer sichtbar springen lassen, weil dieselbe Zeit
     * pl&ouml;tzlich zu einem anderen Winkel geh&ouml;rt.</p>
     */
    private void advanceBeams(float dt) {
        int n = model.getBeaconCount();
        syncBeamArrays();
        Vec3 cam = camera.computePosition();
        for (int i = 0; i < n; i++) {
            FBeacon b = model.getBeacon(i);
            float period = Math.max(0.2f, periodOf(b));
            beamAngles[i] += (float) (2 * Math.PI) * dt / period;
            if (beamAngles[i] > Math.PI * 2) {
                beamAngles[i] -= (float) (Math.PI * 2);
            }
            if (!b.getStatus().isLit()) {
                continue;
            }
            // Vorzeichen des Kreuzprodukts zwischen Strahl- und Betrachterrichtung:
            // Ein Wechsel bedeutet, dass der Strahl die Sichtlinie gekreuzt hat.
            Vec3 pos = beaconPosition(b);
            float dx = cam.x - pos.x;
            float dz = cam.z - pos.z;
            float bx = (float) Math.sin(beamAngles[i]);
            float bz = (float) Math.cos(beamAngles[i]);
            float cross = bx * dz - bz * dx;
            float sign = cross >= 0 ? 1f : -1f;
            boolean toward = (bx * dx + bz * dz) > 0f;
            if (sweepSign[i] != 0f && sign != sweepSign[i] && toward) {
                fireBeamSwept(i, b);
            }
            sweepSign[i] = sign;
        }
    }

    private void syncBeamArrays() {
        int n = model.getBeaconCount();
        if (beamAngles.length == n) {
            return;
        }
        float[] a = new float[n];
        float[] s = new float[n];
        int keep = Math.min(n, beamAngles.length);
        System.arraycopy(beamAngles, 0, a, 0, keep);
        System.arraycopy(sweepSign, 0, s, 0, keep);
        // Neue Feuer bekommen einen festen Versatz, damit nicht alle im Gleichtakt
        // stehen - das saehe nach Zahnrad aus, nicht nach Kueste.
        for (int i = keep; i < n; i++) {
            a[i] = (float) (i * 2.399963);   // goldener Winkel: streut ohne Muster
        }
        beamAngles = a;
        sweepSign = s;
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

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zBuffer == null || zW != rw || zH != rh) {
            zBuffer = new float[rw * rh];
            zW = rw;
            zH = rh;
        }
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);

        List<PointLight> lights = buildLights(cameraPos);
        int triangles = 0;

        // ---- Wasser
        Mesh surface = water.buildMesh(bayRadius * waterExtent, waterResolution, time, horizonReach);
        Rasterizer.render(surface, Mat4.identity(), camera.getView(), camera.getProjection(),
                image, zBuffer, new PhongShader(waterMaterial(), cameraPos, lights,
                        Color.WHITE, ambientIntensity));
        triangles += surface.triangleCount();

        // ---- Kuestenbogen
        ensureShore();
        Rasterizer.render(shoreMesh, Mat4.identity(), camera.getView(), camera.getProjection(),
                image, zBuffer, new PhongShader(
                        new PhongMaterial(effectiveRock(), new Color(0x5A, 0x66, 0x74),
                                0.26f, 0.9f, 0.14f, 10f),
                        cameraPos, lights, Color.WHITE, ambientIntensity));
        triangles += shoreMesh.triangleCount();

        // ---- Tuerme
        triangles += renderTowers(image, cameraPos, lights);

        this.frame = image;
        this.dirty = false;

        rebuildScreenBeacons(cw, ch);

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        this.lastTriangles = triangles;
        fireCoastRendered(triangles, millis);
    }

    private int renderTowers(BufferedImage image, Vec3 cameraPos, List<PointLight> lights) {
        int n = model.getBeaconCount();
        int triangles = 0;
        FTheme theme = FTheme.getInstance();

        for (int i = 0; i < n; i++) {
            FBeacon b = model.getBeacon(i);
            FBeaconMeshFactory.Tower t = towerFor(b);
            Vec3 p = beaconPosition(b);
            float s = towerScale * b.getScale();

            float heat = (i == hoverIndex) ? hoverProgress : 0f;
            boolean sel = (i == selectedIndex);
            float lit = b.getStatus().isLit()
                    ? Math.max(b.getRhythm().intensityAt(time, phaseOf(i)),
                               b.getStatus().pulseAt(time) * 0.5f)
                    : 0f;

            Mat4 base = Mat4.translation(p.x, p.y, p.z)
                    .multiply(Mat4.rotationY((float) Math.toRadians(-bearingOf(b, i))))
                    .multiply(Mat4.scale(s, s, s));

            if (showHeadlands) {
                ensureHeadland();
                Rasterizer.render(headlandMesh, Mat4.translation(p.x, p.y, p.z),
                        camera.getView(), camera.getProjection(), image, zBuffer,
                        new PhongShader(new PhongMaterial(effectiveRock(), new Color(0x50, 0x5C, 0x68),
                                0.24f, 0.88f, 0.12f, 8f),
                                cameraPos, lights, Color.WHITE, ambientIntensity));
                triangles += headlandMesh.triangleCount();
            }

            Color tower = effectiveTower();
            if (heat > 0.01f) {
                tower = FColors.lighten(tower, 0.22f * heat);
            }
            Rasterizer.render(t.shaft, base, camera.getView(), camera.getProjection(),
                    image, zBuffer, new PhongShader(
                            new PhongMaterial(tower, Color.WHITE, 0.22f + 0.2f * heat, 0.86f, 0.3f, 34f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += t.shaft.triangleCount();

            // Das Signalband traegt die Statusfarbe - der einzige Ort, an dem der
            // Status auch bei erloschenem Feuer noch ablesbar ist.
            Color bandCol = (bandColor != null) ? bandColor : b.getStatus().getColor();
            Rasterizer.render(t.band, base.multiply(Mat4.translation(0, t.bandY, 0)),
                    camera.getView(), camera.getProjection(), image, zBuffer,
                    new PhongShader(new PhongMaterial(bandCol, new Color(0xFF, 0xB8, 0xC8),
                            0.28f, 0.82f, 0.34f, 40f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += t.band.triangleCount();

            Color metal = FColors.blend(theme.getSurface(), tower, 0.25f);
            Rasterizer.render(t.gallery, base.multiply(Mat4.translation(0, t.galleryY, 0)),
                    camera.getView(), camera.getProjection(), image, zBuffer,
                    new PhongShader(new PhongMaterial(metal, new Color(0x9F, 0xB4, 0xC6),
                            0.22f, 0.7f, 0.45f, 50f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += t.gallery.triangleCount();

            Color glass = FColors.blend(colorFor(b, i), Color.WHITE, 0.35f + 0.45f * lit);
            Rasterizer.render(t.lantern, base.multiply(Mat4.translation(0, t.lanternY, 0)),
                    camera.getView(), camera.getProjection(), image, zBuffer,
                    new PhongShader(new PhongMaterial(glass, Color.WHITE,
                            0.45f + 1.6f * lit, 0.55f, 0.85f, 90f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += t.lantern.triangleCount();

            Rasterizer.render(t.roof, base.multiply(Mat4.translation(0, t.roofY, 0)),
                    camera.getView(), camera.getProjection(), image, zBuffer,
                    new PhongShader(new PhongMaterial(FColors.darken(metal, 0.35f),
                            new Color(0x8E, 0xA2, 0xB4), 0.2f, 0.65f, 0.55f, 60f),
                            cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += t.roof.triangleCount();

            // Die Optik selbst: emissiv, damit sie unabhaengig vom Mondlicht
            // leuchtet. Ein per Phong beleuchteter "Lichtkoerper" ist ein
            // Widerspruch in sich - er waere auf der Schattenseite dunkel.
            Color lampCol = FColors.blend(colorFor(b, i), Color.WHITE, 0.35f + 0.5f * lit);
            Rasterizer.render(t.lamp, base.multiply(Mat4.translation(0, t.lampPos.y, 0)),
                    camera.getView(), camera.getProjection(), image, zBuffer,
                    new EmissiveShader(lampCol, 0.35f + 0.65f * lit + (sel ? 0.1f : 0f)));
            triangles += t.lamp.triangleCount();
        }
        return triangles;
    }

    /** Emissiver Shader: Farbe unabh&auml;ngig von Licht und Normale. */
    private static final class EmissiveShader implements Rasterizer.FragmentShader {
        private final int argb;

        EmissiveShader(Color c, float gain) {
            float g = gain < 0f ? 0f : (gain > 1f ? 1f : gain);
            int r = Math.round(c.getRed() * (0.35f + 0.65f * g));
            int gg = Math.round(c.getGreen() * (0.35f + 0.65f * g));
            int b = Math.round(c.getBlue() * (0.35f + 0.65f * g));
            this.argb = 0xFF000000 | (clamp255(r) << 16) | (clamp255(gg) << 8) | clamp255(b);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal) {
            return argb;
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
            return argb;
        }

        private static int clamp255(int v) {
            return v < 0 ? 0 : (v > 255 ? 255 : v);
        }
    }

    /**
     * Weltposition eines Feuers auf dem Bogen der Bucht.
     *
     * <p>Der Bogen liegt auf der <b>abgewandten</b> Seite ({@code -Z}), damit die
     * Kamera in ihrer Grundstellung ({@code yaw = 0}) &uuml;ber das Wasser hinweg in
     * die Bucht hineinsieht. L&auml;ge er auf der Kameraseite, st&uuml;nde man zwischen
     * den T&uuml;rmen statt ihnen gegen&uuml;ber &mdash; und genau das Gegen&uuml;ber ist der
     * Sinn einer Bucht.</p>
     */
    public Vec3 beaconPosition(FBeacon b) {
        int idx = indexOf(b);
        float a = (float) Math.toRadians(bearingOf(b, idx));
        return new Vec3((float) Math.sin(a) * bayRadius, shoreBaseY(), -(float) Math.cos(a) * bayRadius);
    }

    private int indexOf(FBeacon b) {
        for (int i = 0; i < model.getBeaconCount(); i++) {
            if (model.getBeacon(i) == b) {
                return i;
            }
        }
        return 0;
    }

    /** Peilung eines Feuers; ohne eigene Vorgabe gleichm&auml;&szlig;ig auf dem Bogen verteilt. */
    private float bearingOf(FBeacon b, int index) {
        if (b.hasBearing()) {
            return b.getBearing();
        }
        int n = Math.max(1, model.getBeaconCount());
        float step = arcDegrees / n;
        return -arcDegrees * 0.5f + step * 0.5f + step * index;
    }

    /** Innerer Rand des Landbandes &mdash; die Wasserkante der Bucht. */
    private float shoreInnerRadius() {
        return bayRadius * 0.82f;
    }

    /**
     * H&ouml;he des Ufers dort, wo die T&uuml;rme stehen.
     *
     * <p>Die Feuer sitzen damit <b>auf</b> der K&uuml;ste, knapp &uuml;ber der Wasserlinie,
     * und nicht als freischwebende Pf&auml;hle davor. Genommen wird das gegl&auml;ttete
     * Profil ohne Rauschen: Ein Turm, der jeder Gel&auml;ndebeule folgt, steht mal
     * h&ouml;her, mal tiefer als sein Nachbar, und der Gr&ouml;&szlig;envergleich, auf den die
     * ganze Darstellung baut, w&auml;re dahin.</p>
     */
    private float shoreBaseY() {
        return FBeaconMeshFactory.shoreHeightAt(shoreInnerRadius(), shoreWidth, crestHeight, bayRadius);
    }

    private void ensureShore() {
        if (shoreMesh == null) {
            // Das Land reicht ein Stueck ueber die aeusseren Feuer hinaus, damit die
            // Turmreihe nicht auf derselben Linie endet wie die Kueste. Weiter darf
            // es nicht laufen: Ab etwa einem Halbkreis schoebe sich der Bogen
            // zwischen Kamera und Bucht, und man saehe Land statt Wasser. Die
            // Schnittkanten erledigt stattdessen die Endabsenkung in shoreline().
            shoreMesh = FBeaconMeshFactory.shoreline(shoreInnerRadius(), shoreWidth,
                    Math.min(300f, arcDegrees + 52f), crestHeight,
                    shoreRings, shoreSlices, shoreRoughness, 4711L);
        }
    }

    private void ensureHeadland() {
        if (headlandMesh == null) {
            headlandMesh = FBeaconMeshFactory.headland(headlandRadius, 1.4f, 99L);
        }
    }

    private FBeaconMeshFactory.Tower towerFor(FBeacon b) {
        int key = Math.round(b.getHeight() * 20f) * 100 + towerSlices;
        FBeaconMeshFactory.Tower t = towerCache.get(Integer.valueOf(key));
        if (t == null) {
            t = FBeaconMeshFactory.tower(b.getHeight(), towerSlices);
            if (towerCache.size() > 64) {
                towerCache.clear();
            }
            towerCache.put(Integer.valueOf(key), t);
        }
        return t;
    }

    private PhongMaterial waterMaterial() {
        return new PhongMaterial(effectiveWater(), new Color(0xC8, 0xE4, 0xF4),
                0.42f, 0.35f, 0.9f, 140f, null, null, null, 1f, null, 0.35f, 0.02f);
    }

    private List<PointLight> buildLights(Vec3 cameraPos) {
        FTheme theme = FTheme.getInstance();
        Vec3 moon = atmosphere.sunDirection();
        List<PointLight> lights = new ArrayList<PointLight>(4);

        lights.add(new PointLight(moon.scale(160f), effectiveMoon(), moonIntensity, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(0, 300f, 0),
                FColors.blend(theme.getPrimary(), Color.WHITE, 0.5f), skyIntensity, 1f, 0f, 0f));
        lights.add(new PointLight(new Vec3(-moon.x * 120f, 20f, -moon.z * 120f),
                FColors.lighten(FColors.blend(theme.getAccent(), effectiveMoon(), 0.55f), 0.15f),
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

    /** Ein Feuer in Komponenten-Bildschirmkoordinaten. */
    private static final class ScreenBeacon {
        int index;
        FBeacon beacon;
        float baseX, baseY;
        float lampX, lampY;
        float topX, topY;
        float radius;
        float depth;
        Vec3 lampWorld;
        Color color;
    }

    private void rebuildScreenBeacons(int cw, int ch) {
        screenBeacons.clear();
        int n = model.getBeaconCount();
        if (n == 0 || cw <= 0 || ch <= 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            FBeacon b = model.getBeacon(i);
            FBeaconMeshFactory.Tower t = towerFor(b);
            Vec3 p = beaconPosition(b);
            float s = towerScale * b.getScale();

            Vec3 lamp = new Vec3(p.x, p.y + t.lampPos.y * s, p.z);
            Vec3 top = new Vec3(p.x, p.y + (t.totalHeight + 0.1f) * s, p.z);
            Vec3 edge = new Vec3(p.x + 0.32f * s, p.y, p.z);

            float[] sb = camera.project(p, cw, ch);
            float[] sl = camera.project(lamp, cw, ch);
            float[] st = camera.project(top, cw, ch);
            float[] se = camera.project(edge, cw, ch);
            if (sb == null || sl == null || st == null || se == null) {
                continue;
            }
            ScreenBeacon x = new ScreenBeacon();
            x.index = i;
            x.beacon = b;
            x.baseX = sb[0];
            x.baseY = sb[1];
            x.lampX = sl[0];
            x.lampY = sl[1];
            x.topX = st[0];
            x.topY = st[1];
            x.depth = sb[2];
            x.lampWorld = lamp;
            x.color = colorFor(b, i);
            float dx = se[0] - sb[0];
            float dy = se[1] - sb[1];
            x.radius = Math.max(4f, (float) Math.sqrt(dx * dx + dy * dy));
            screenBeacons.add(x);
        }
        screenBeacons.sort(new Comparator<ScreenBeacon>() {
            @Override
            public int compare(ScreenBeacon a, ScreenBeacon b) {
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
            if (showStars) {
                stars.paint(g2, w, h, lastHorizonY, 1f, time);
            }
            if (frame != null) {
                g2.drawImage(frame, 0, 0, w, h, null);
            }
            if (showHorizon) {
                atmosphere.paintFogBand(g2, w, h, lastHorizonY);
                atmosphere.paintSunDisc(g2, w, h, camera);
            }
            if (showBeams) {
                paintBeams(g2, w, h);
            }
            paintLampGlows(g2);
            if (showLabels) {
                paintLabels(g2);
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

    /**
     * Die Lichtkegel.
     *
     * <p>Gemalt statt gerastert: Ein Strahl ist Streulicht in feuchter Luft,
     * also ein Volumen ohne Oberfl&auml;che. Ihn als Geometrie zu bauen hie&szlig;e, eine
     * Fl&auml;che zu erfinden, die es nicht gibt &mdash; und sie w&uuml;rde vom Z-Puffer an
     * jedem Felsen abgeschnitten, statt davor zu liegen. Als additiv
     * &uuml;bereinandergelegte Keile stimmt beides: die Weichheit und die
     * Reihenfolge.</p>
     *
     * <p><b>Der Durchsatz steckt in der Reichweite.</b> Sie geht mit der Wurzel
     * ein: Ein doppelt so weit reichender Strahl deckt die vierfache Fl&auml;che ab
     * und s&auml;he sonst nach viel mehr als dem doppelten Wert aus.</p>
     */
    private void paintBeams(Graphics2D g2, int w, int h) {
        if (screenBeacons.isEmpty() || beamIntensity <= 0.01f) {
            return;
        }
        double maxT = model.getMaxThroughput();
        Vec3 cam = camera.getPosition();

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            for (int k = 0; k < screenBeacons.size(); k++) {
                ScreenBeacon sb = screenBeacons.get(k);
                FBeacon b = sb.beacon;
                if (!b.getStatus().isLit()) {
                    continue;
                }
                float lit = Math.max(b.getRhythm().intensityAt(time, phaseOf(sb.index)),
                        b.getStatus().pulseAt(time) * 0.45f);
                if (lit <= 0.02f) {
                    continue;
                }
                float reach = beamLength
                        * (0.32f + 0.68f * (float) Math.sqrt(Math.min(1d, b.getThroughput() / maxT)));
                float bright = beamIntensity * lit
                        * (0.45f + 0.55f * (float) Math.min(1d, b.getThroughput() / maxT));
                if (sb.index == hoverIndex) {
                    bright *= 1f + 0.4f * hoverProgress;
                }

                float a0 = beamAngles[sb.index];
                paintOneBeam(gg, w, h, sb, a0, reach, bright, cam);
                if (twinBeam) {
                    paintOneBeam(gg, w, h, sb, a0 + (float) Math.PI, reach, bright * 0.9f, cam);
                }
            }
        } finally {
            gg.dispose();
        }
    }

    private void paintOneBeam(Graphics2D gg, int w, int h, ScreenBeacon sb,
                              float angle, float reach, float bright, Vec3 cam) {
        float tilt = (float) Math.toRadians(beamTiltDeg);
        float halfA = (float) Math.toRadians(beamHalfAngleDeg);
        Vec3 lamp = sb.lampWorld;

        // Zum Betrachter hin heller: Ein Kegel, der auf einen zukommt, blickt in
        // seine ganze Laenge hinein - genau der Moment, in dem ein Leuchtturm
        // blendet. Ohne diese Modulation wirkt die Drehung tot.
        float dx = cam.x - lamp.x;
        float dz = cam.z - lamp.z;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        float facing = 0f;
        if (len > 1e-4f) {
            facing = ((float) Math.sin(angle) * dx + (float) Math.cos(angle) * dz) / len;
        }
        // Bewusst OHNE scharfe Blendspitze: Ein Keil, der zum Betrachter zeigt,
        // wird sonst flaechendeckend hell und liest sich als graue Planke statt
        // als Licht. Die Spitze gehoert an die Laterne, nicht an den Kegel --
        // dort ist sie das Blenden, hier waere sie nur Farbe.
        float towardGain = 0.30f + 0.70f * Math.max(0f, facing);
        float alphaBase = clamp(bright * towardGain, 0f, 1f);
        if (alphaBase < 0.02f) {
            return;
        }

        Color col = FColors.blend(sb.color, Color.WHITE, 0.4f);
        for (int layer = 0; layer < beamLayers; layer++) {
            float f = (layer + 1f) / beamLayers;          // 1 = voller Kegel
            float aw = halfA * f;
            float rr = reach * (0.55f + 0.45f * f);
            float la = alphaBase * (0.42f / beamLayers) * (1.3f - 0.6f * f);

            Vec3 e1 = beamPoint(lamp, angle - aw, tilt, rr);
            Vec3 e2 = beamPoint(lamp, angle + aw, tilt, rr);
            float[] p1 = camera.project(e1, w, h);
            float[] p2 = camera.project(e2, w, h);
            if (p1 == null || p2 == null) {
                continue;
            }
            GeneralPath path = new GeneralPath();
            path.moveTo(sb.lampX, sb.lampY);
            path.lineTo(p1[0], p1[1]);
            path.lineTo(p2[0], p2[1]);
            path.closePath();

            // Verlauf entlang der Strahlachse: an der Optik dicht, zur Spitze hin
            // auf null. Streulicht nimmt mit der Entfernung ab - eine gleichmaessig
            // gefuellte Flaeche behauptet das Gegenteil und wirkt wie Pappe.
            float mx = (p1[0] + p2[0]) * 0.5f;
            float my = (p1[1] + p2[1]) * 0.5f;
            if (Math.abs(mx - sb.lampX) < 0.5f && Math.abs(my - sb.lampY) < 0.5f) {
                continue;
            }
            int a0 = Math.round(clamp(la, 0f, 1f) * 255);
            gg.setPaint(new java.awt.LinearGradientPaint(
                    new Point2D.Float(sb.lampX, sb.lampY), new Point2D.Float(mx, my),
                    new float[] { 0f, 0.35f, 1f },
                    new Color[] { FColors.withAlpha(col, a0),
                                  FColors.withAlpha(col, Math.round(a0 * 0.45f)),
                                  FColors.withAlpha(col, 0) }));
            gg.fill(path);
        }
    }

    /**
     * Zusatzhelligkeit der Laterne, wenn ihr Strahl gerade auf den Betrachter
     * zeigt &mdash; das kurze Blenden beim Vorbeistreichen.
     */
    private float facingFlare(ScreenBeacon sb, Vec3 cam) {
        float dx = cam.x - sb.lampWorld.x;
        float dz = cam.z - sb.lampWorld.z;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-4f) {
            return 0f;
        }
        float a = beamAngles[sb.index];
        float facing = ((float) Math.sin(a) * dx + (float) Math.cos(a) * dz) / len;
        float back = -facing;   // die Gegenoptik zaehlt mit
        float f = Math.max((float) Math.pow(Math.max(0f, facing), 26),
                twinBeam ? (float) Math.pow(Math.max(0f, back), 26) : 0f);
        return clamp(f, 0f, 1f);
    }

    private Vec3 beamPoint(Vec3 lamp, float angle, float tiltRad, float reach) {
        float cos = (float) Math.cos(tiltRad);
        return new Vec3(
                lamp.x + (float) Math.sin(angle) * cos * reach,
                lamp.y - (float) Math.sin(tiltRad) * reach,
                lamp.z + (float) Math.cos(angle) * cos * reach);
    }

    private void paintLampGlows(Graphics2D g2) {
        if (screenBeacons.isEmpty() || lampGlow <= 0.01f) {
            return;
        }
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            for (int i = 0; i < screenBeacons.size(); i++) {
                ScreenBeacon sb = screenBeacons.get(i);
                FBeacon b = sb.beacon;
                float lit = b.getStatus().isLit()
                        ? Math.max(b.getRhythm().intensityAt(time, phaseOf(sb.index)),
                                   b.getStatus().pulseAt(time) * 0.45f)
                        : 0f;
                if (lit <= 0.02f) {
                    continue;
                }
                float flare = showBeams ? facingFlare(sb, camera.getPosition()) : 0f;
                float r = Math.max(6f, sb.radius * (1.6f + 2.6f * lit + 3.4f * flare) * lampGlow);
                Color warm = FColors.blend(sb.color, Color.WHITE, 0.45f + 0.4f * flare);
                float glowA = clamp(lit * (1f + 0.6f * flare), 0f, 1f);
                gg.setPaint(new RadialGradientPaint(
                        new Point2D.Float(sb.lampX, sb.lampY), r,
                        new float[] { 0f, 0.22f, 1f },
                        new Color[] { FColors.withAlpha(warm, Math.round(215 * glowA)),
                                      FColors.withAlpha(warm, Math.round(75 * glowA)),
                                      FColors.withAlpha(warm, 0) }));
                gg.fill(new Ellipse2D.Float(sb.lampX - r, sb.lampY - r, r * 2, r * 2));
            }
        } finally {
            gg.dispose();
        }
    }

    private void paintLabels(Graphics2D g2) {
        if (screenBeacons.isEmpty()) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(theme.getFont(FFontRole.CAPTION));
            FontMetrics fm = gg.getFontMetrics();
            for (int i = 0; i < screenBeacons.size(); i++) {
                ScreenBeacon sb = screenBeacons.get(i);
                boolean hot = (sb.index == hoverIndex);
                boolean sel = (sb.index == selectedIndex);
                float heat = hot ? hoverProgress : 0f;

                String text = sb.beacon.displayName();
                int tw = fm.stringWidth(text);
                float lx = sb.topX - tw * 0.5f;
                float ly = sb.topY - 6f;
                int alpha = 160 + Math.round(95 * heat);

                gg.setColor(FColors.withAlpha(theme.getBackground(), Math.round(alpha * 0.6f)));
                gg.fill(new RoundRectangle2D.Float(lx - 5, ly - fm.getAscent() - 2,
                        tw + 10, fm.getHeight(), 6, 6));
                gg.setColor(FColors.withAlpha(theme.getText(), alpha));
                gg.drawString(text, lx, ly);

                // Kennung als Seekarten-Kuerzel unter dem Namen: das, was einen
                // Turm identifiziert, steht direkt an ihm.
                String chart = sb.beacon.getRhythm().getChartSymbol();
                int cw2 = fm.stringWidth(chart);
                gg.setColor(FColors.withAlpha(sb.beacon.getStatus().getColor(), 190));
                gg.drawString(chart, sb.topX - cw2 * 0.5f, ly + fm.getHeight());

                if (sel || heat > 0.01f) {
                    float r = sb.radius * (1.4f + 0.3f * heat);
                    gg.setStroke(new BasicStroke(sel ? 1.6f : 1.1f));
                    gg.setColor(FColors.withAlpha(sb.beacon.getStatus().getColor(),
                            sel ? 190 : Math.round(140 * heat)));
                    gg.draw(new Ellipse2D.Float(sb.baseX - r, sb.baseY - r * 0.34f, r * 2, r * 0.68f));
                }
            }
        } finally {
            gg.dispose();
        }
    }

    /** Kopfzeile: Gesamtlage der Bucht in einem Satz und einem Balken. */
    private void paintHud(Graphics2D g2, int w, int h) {
        int n = model.getBeaconCount();
        if (n == 0) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        int outages = 0;
        int warnings = 0;
        float loadSum = 0f;
        double thru = 0;
        for (int i = 0; i < n; i++) {
            FBeacon b = model.getBeacon(i);
            loadSum += b.getLoad();
            if (b.getStatus() == FBeaconStatus.OUTAGE) {
                outages++;
            } else if (b.getStatus() == FBeaconStatus.WARNING) {
                warnings++;
            }
            if (b.getStatus().isLit()) {
                thru += b.getThroughput();
            }
        }
        float avg = loadSum / n;
        FBeaconStatus worst = outages > 0 ? FBeaconStatus.OUTAGE
                : (warnings > 0 ? FBeaconStatus.WARNING : FBeaconStatus.OPERATIONAL);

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
            String unit = model.getThroughputUnit() == null ? "" : " " + model.getThroughputUnit();
            String line = n + " Feuer · " + PCT_FORMAT.format(avg * 100) + " % Auslastung · "
                    + VALUE_FORMAT.format(thru) + unit;
            gg.setColor(theme.getTextMuted());
            gg.drawString(line, w - 22 - fc.stringWidth(line), y);

            // Auslastungsbalken direkt darunter, in der Farbe des schlechtesten Status
            float bw = Math.min(260f, w * 0.28f);
            float bx = w - 22 - bw;
            float by = y + 8;
            gg.setColor(FColors.withAlpha(theme.getSurface(), 180));
            gg.fill(new RoundRectangle2D.Float(bx, by, bw, 4, 4, 4));
            gg.setColor(FColors.withAlpha(worst.getColor(), 230));
            gg.fill(new RoundRectangle2D.Float(bx, by, bw * clamp(avg, 0f, 1f), 4, 4, 4));
        } finally {
            gg.dispose();
        }
    }

    private void paintTooltip(Graphics2D g2, int w, int h) {
        ScreenBeacon sb = findScreen(hoverIndex);
        if (sb == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FBeacon b = sb.beacon;
        String unit = model.getThroughputUnit() == null ? "" : " " + model.getThroughputUnit();

        List<String> lines = new ArrayList<String>();
        lines.add(b.displayName());
        String sub = (b.getCategory() != null && !b.getCategory().isEmpty())
                ? b.getCategory() + " – " + b.getStatus().getLabel()
                : b.getStatus().getLabel();
        lines.add(sub);
        lines.add("Auslastung: " + PCT_FORMAT.format(b.getLoadPercent()) + " %"
                + "  (Umlauf " + VALUE_FORMAT.format(periodOf(b)) + " s)");
        lines.add("Durchsatz: " + VALUE_FORMAT.format(b.getThroughput()) + unit);
        lines.add("Kennung: " + b.getRhythm().getChartSymbol()
                + "  (" + VALUE_FORMAT.format(b.getRhythm().getPeriodSeconds()) + " s)");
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
            float bx = clamp(sb.lampX + 18, 4, Math.max(4, w - bw - 4));
            float by = clamp(sb.lampY - bh - 8, 4, Math.max(4, h - bh - 4));

            gg.setColor(FColors.withAlpha(theme.getBackground(), 234));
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
                int idx = pickBeacon(e.getX(), e.getY());
                selectedIndex = idx;
                if (idx >= 0) {
                    fireBeaconSelected(idx, model.getBeacon(idx));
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
                updateHover(-1000, -1000);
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
        int idx = pickBeacon(x, y);
        if (idx != hoverIndex) {
            hoverIndex = idx;
            fireBeaconHovered(idx, idx >= 0 ? model.getBeacon(idx) : null);
            markDirty();
        }
    }

    /**
     * Findet das Feuer an einer Bildschirmposition.
     *
     * <p>Getroffen wird der ganze Turm vom Fu&szlig; bis &uuml;ber die Laterne, nicht nur
     * das Licht: Ein erloschenes Feuer muss anklickbar bleiben &mdash; es ist
     * gerade das interessanteste.</p>
     *
     * @return Index im Model oder -1
     */
    public int pickBeacon(int x, int y) {
        int best = -1;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < screenBeacons.size(); i++) {
            ScreenBeacon sb = screenBeacons.get(i);
            float top = Math.min(sb.topY, sb.baseY) - 10;
            float bottom = Math.max(sb.topY, sb.baseY) + 6;
            if (y < top || y > bottom) {
                continue;
            }
            if (Math.abs(x - sb.baseX) > sb.radius * 1.6f) {
                continue;
            }
            if (sb.depth < bestDepth) {
                bestDepth = sb.depth;
                best = sb.index;
            }
        }
        return best;
    }

    private ScreenBeacon findScreen(int index) {
        for (int i = 0; i < screenBeacons.size(); i++) {
            if (screenBeacons.get(i).index == index) {
                return screenBeacons.get(i);
            }
        }
        return null;
    }

    // ============================================================== Farben

    /**
     * Farbe eines Feuers: ausdr&uuml;cklich gesetzt, sonst nach Kategorie, sonst nach
     * Status.
     *
     * <p>Der Status ist die letzte Instanz und nicht die erste: Wer seine Systeme
     * in Gruppen denkt, will die Gruppen wiedererkennen. Der Status ist ohnehin
     * &uuml;ber Signalband, Kennung und HUD pr&auml;sent.</p>
     */
    public Color colorFor(FBeacon b, int index) {
        if (b.getColor() != null) {
            return b.getColor();
        }
        String cat = b.getCategory();
        if (cat != null && !cat.isEmpty()) {
            Map<String, Integer> idx = ensureCategoryIndex();
            Integer pos = idx.get(cat);
            if (pos != null) {
                int n = Math.max(1, idx.size());
                return rampColor(n == 1 ? 0.35f : pos.floatValue() / (n - 1));
            }
        }
        return b.getStatus().getColor();
    }

    /** Farbrampe von T&uuml;rkis &uuml;ber Warmwei&szlig; bis Bernstein. */
    public Color rampColor(float t) {
        FTheme theme = FTheme.getInstance();
        float k = clamp(t, 0f, 1f);
        Color a = FColors.blend(theme.getPrimary(), Color.WHITE, 0.25f);
        Color m = new Color(0xEC, 0xF3, 0xF6);
        Color z = new Color(0xF0, 0xC0, 0x6A);
        return (k < 0.5f) ? FColors.blend(a, m, k * 2f) : FColors.blend(m, z, (k - 0.5f) * 2f);
    }

    private Map<String, Integer> ensureCategoryIndex() {
        if (categoryIndex != null) {
            return categoryIndex;
        }
        Map<String, Integer> map = new HashMap<String, Integer>();
        int next = 0;
        for (int i = 0; i < model.getBeaconCount(); i++) {
            String c = model.getBeacon(i).getCategory();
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
        atmosphere.setDeepColor(effectiveDeep());
        atmosphere.setSunColor(effectiveMoon());
    }

    private Color effectiveTower() {
        return towerColor != null ? towerColor : new Color(0xD8, 0xDE, 0xE4);
    }

    private Color effectiveRock() {
        return rockColor != null ? rockColor : new Color(0x3A, 0x43, 0x4E);
    }

    private Color effectiveWater() {
        if (waterColor != null) {
            return waterColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(FColors.blend(t.getBackground(), t.getPrimary(), 0.18f),
                new Color(0x06, 0x1E, 0x3A), 0.5f);
    }

    private Color effectiveHorizon() {
        if (horizonColor != null) {
            return horizonColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(FColors.blend(t.getBackground(), t.getPrimary(), 0.3f),
                new Color(0x1E, 0x30, 0x46), 0.5f);
    }

    private Color effectiveDeep() {
        if (deepColor != null) {
            return deepColor;
        }
        return FColors.darken(effectiveWater(), 0.3f);
    }

    private Color effectiveMoon() {
        return moonColor != null ? moonColor : new Color(0xC8, 0xDA, 0xF2);
    }

    // ============================================================== Events

    private void fireCoastRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).coastRendered(tris, millis);
        }
    }

    private void fireBeaconSelected(int index, FBeacon b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).beaconSelected(index, b);
        }
    }

    private void fireBeaconHovered(int index, FBeacon b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).beaconHovered(index, b);
        }
    }

    private void fireBeamSwept(int index, FBeacon b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).beamSweptViewer(index, b);
        }
    }

    /** Blinkversatz eines Feuers, damit nicht alle gleichzeitig blitzen. */
    private static float phaseOf(int index) {
        return index * 1.7f;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
