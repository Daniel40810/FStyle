package com.dan.fbuoyfield;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;
import com.dan.rayphong.sky.Atmosphere;
import com.dan.rayphong.water.SeaGlitter;
import com.dan.rayphong.water.WaterSurface;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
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
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>FBuoyField</b> &mdash; Bojenfeld auf bewegter See im F-Stil.
 *
 * <p>Die Wasseroberfläche ist kein gemalter Effekt, sondern echte Geometrie:
 * {@link FWaveField} überlagert mehrere Gerstner-Wellenzüge zu einem Netz, das
 * jeden Frame neu entsteht und vom Software-Rasterizer
 * ({@link com.dan.rayphong}) Phong-beschattet wird &mdash; inklusive
 * Fresnel-Spiegelung des Himmels an flach angeschnittenen Wellenflanken. Auf
 * dieser See schaukeln Bojen aus Schwimmkörper (Kugel), Gerüstaufbau (Kegel)
 * und Laterne. Jede Boje folgt der Wellenhöhe an ihrer Position und legt sich
 * dabei exakt in den lokalen Normalenvektor &mdash; sie neigt sich also mit der
 * Flanke, statt stur senkrecht zu stehen.</p>
 *
 * <p><b>Die drei Datenkanäle:</b></p>
 * <ul>
 *   <li><b>Tiefgang</b> &mdash; {@link FBuoy#getValue()}. Schwer beladene Bojen
 *       liegen tiefer im Wasser, leichte tänzeln obenauf; ohne Wert
 *       ({@code NaN}) liegt eine Boje ganz oben. Linear oder logarithmisch
 *       ({@link #setLogScale(boolean)}).</li>
 *   <li><b>Farbe</b> &mdash; {@link FBuoy#getCategory()}. Kategorien bekommen
 *       automatisch Farben aus der Feldrampe.</li>
 *   <li><b>Blinkkennung</b> &mdash; {@link FBuoy#getRhythm()}. Vom ruhigen
 *       Festfeuer bis zum Gruppenblitz, siehe {@link FBuoyRhythm}.</li>
 * </ul>
 *
 * <p>Die Sonne steht als eigenes Licht in der Szene und zeichnet einen
 * Glitzerpfad auf das Wasser: An jeder Stelle, deren Wellennormale die Sonne
 * genau ins Auge des Betrachters spiegelt, blitzt ein Funken auf. Weil die
 * Normalen aus derselben Wellenformel stammen wie das Mesh, wandert der Pfad
 * physikalisch korrekt mit Sonnenstand, Blickwinkel und Seegang.</p>
 *
 * <p><b>Bedienung:</b> Ziehen schwenkt die Kamera um das Feld, Mausrad zoomt,
 * Hover lässt eine Boje aufleuchten und öffnet ein auf die Canvas gemaltes
 * Glas-Popup, Klick wählt eine Boje (Ring und Name, {@link #getSelectedIndex()})
 * und feuert {@link FBuoyFieldListener#buoySelected}; ein Klick aufs Wasser hebt
 * die Wahl auf ({@link FBuoyFieldListener#selectionCleared}).</p>
 *
 * <p><b>Performance:</b> Genau ein 16&nbsp;ms-{@link Timer}. Die interne
 * Renderauflösung regelt sich adaptiv auf ein Zeitbudget ein;
 * {@link #setRenderScale(float)} setzt die Obergrenze,
 * {@link #setWaterResolution(int)} die Netzfeinheit, {@link #setFrameRate(int)}
 * die Zahl der Durchläufe je Sekunde. Solange die Komponente nicht zu sehen ist,
 * rendert sie nicht.</p>
 *
 * @author com.dan
 */
public class FBuoyField extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final float FOV_Y_DEG = 40f;
    private static final float NEAR = 0.05f;
    private static final float FAR = 400f;
    private static final float MIN_PITCH_DEG = 4f;
    private static final float MAX_PITCH_DEG = 78f;
    private static final int TICK_MS = 16;
    private static final float RENDER_BUDGET_MS = 17f;

    /** Lokale Bojengeometrie in Vielfachen des Schwimmkörper-Radius. */
    private static final float MAST_BASE = 0.42f;
    private static final float MAST_RADIUS = 0.52f;
    private static final float MAST_HEIGHT = 1.75f;
    private static final float LAMP_RADIUS = 0.20f;

    /**
     * Glanzexponent des Glitzerpfads. So hoch, dass nur Wellenflanken innerhalb
     * von rund 2° um den exakten Spiegelwinkel aufblitzen — ein weicherer Wert
     * ergibt statt einzelner Funken einen milchigen Lichtfleck.
     */
    private static final int GLITTER_EXPONENT = 900;

    /** Tiefe des Dunstbandes unter dem Horizont, als Anteil der Komponentenhöhe. */
    private static final float FOG_DEPTH = 0.42f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");

    // ------------------------------------------------------------ Daten

    private FBuoyFieldModel model = new DefaultFBuoyFieldModel();

    /**
     * Wasserfläche, Atmosphäre und Glitzerpfad kommen seit der Auslagerung aus
     * {@code com.dan.rayphong} und werden hier nur noch parametriert. Was früher
     * als eigene Wellenklasse und drei Malmethoden in dieser Datei stand, ist
     * jetzt dieselbe Mathematik an einem Ort, den auch andere Komponenten
     * benutzen — siehe {@code FIcebergChart}.
     */
    private final WaterSurface water = new WaterSurface();
    private final Atmosphere atmosphere = new Atmosphere();
    private final SeaGlitter glitter = new SeaGlitter();
    private final Camera camera = new Camera();

    // ------------------------------------------------------------ Kamera

    private boolean autoOrbit = false;
    private float autoOrbitSpeed = 4f;      // Grad pro Sekunde

    // ------------------------------------------------------------ Feld

    private float fieldSize = 13f;
    private float waterExtent = 4.5f;        // Wassernetz relativ zur Feldgröße
    private float horizonReach = 12f;        // Randdehnung des Netzes bis zum Dunst
    private int waterResolution = 60;

    // ------------------------------------------------------------ Licht

    // Standard: Sonne dem Betrachter gegenüber (yaw + 180) und flach über dem
    // Horizont — nur so entsteht überhaupt ein Glitzerpfad, denn er verlangt,
    // dass Sonne und Blickrichtung auf gegenüberliegenden Seiten des Wassers
    // liegen.
    private float sunIntensity = 2.1f;
    private float skyIntensity = 0.45f;      // türkises Himmelslicht
    private float rimIntensity = 0.85f;      // weinrotes Gegenlicht
    private float ambientIntensity = 0.28f;
    private Color sunColor;

    // ------------------------------------------------------------ Wasser

    private Color waterColor;
    private Color horizonColor;
    private float waterGloss = 0.9f;
    private float waterReflectivity = 0.42f;
    private boolean showGlitter = true;
    private boolean showHorizon = true;

    // ------------------------------------------------------------ Bojen

    private float buoyScale = 0.42f;
    private float draftDepth = 0.85f;
    private float maxTilt = 34f;
    private Color lowColor;
    private Color midColor;
    private Color highColor;
    private boolean showLights = true;
    private float lightGlow = 1f;

    // ------------------------------------------------------------ Verhalten

    private boolean animated = true;
    private int frameRate = 60;
    private boolean logScale;
    private boolean interactive = true;
    private boolean showTooltip = true;
    private float renderScale = 0.85f;

    // ------------------------------------------------------------ Render-Zustand

    private transient float adaptiveScale = 1f;
    private transient BufferedImage frame;
    private transient float[] zBuffer;
    private transient int zBufferW;
    private transient int zBufferH;
    private transient boolean dirty = true;
    private transient float waveTime;

    private transient Mesh bodyMesh;
    private transient Mesh mastMesh;
    private transient Mesh lampMesh;

    private transient float lastHorizonY;
    private transient int lastTriangles;

    private final transient List<ScreenBuoy> screenBuoys = new ArrayList<ScreenBuoy>();
    private transient List<SeaGlitter.Spark> sparkles = new ArrayList<SeaGlitter.Spark>();
    private transient Map<String, Integer> categoryIndex;

    // ------------------------------------------------------------ Interaktion

    private transient Timer timer;
    private transient long lastTickNanos;
    private transient Point2D.Float dragStart;
    private transient float dragYaw;
    private transient float dragPitch;
    private transient boolean dragging;
    private transient int hoverIndex = -1;
    private transient float hoverProgress;
    private transient int mouseX = -1;
    private transient int mouseY = -1;
    private transient int selectedIndex = -1;
    private transient long lastFrameNanos;

    private final transient List<FBuoyFieldListener> listeners = new ArrayList<FBuoyFieldListener>();

    private final transient PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            categoryIndex = null;
            markDirty();
        }
    };

    private final transient FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            markDirty();
        }
    };

    // ============================================================== Konstruktor

    /** Erzeugt ein leeres Bojenfeld mit Theme-Farben und mittlerer See. */
    public FBuoyField() {
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        camera.setFovY(FOV_Y_DEG);
        camera.setNear(NEAR);
        camera.setFar(FAR);
        camera.setYaw(24f);
        camera.setPitch(14f);
        camera.setDistance(17f);
        atmosphere.setSunAzimuth(204f);
        atmosphere.setSunElevation(3.5f);
        atmosphere.setFogStrength(0.9f);
        glitter.setExponent(GLITTER_EXPONENT);
        glitter.setDensity(64);
        model.addPropertyChangeListener(modelListener);
        installMouse();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                markDirty();
            }
        });
    }

    // ============================================================== Lifecycle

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
            timer.setRepeats(true);
        }
        timer.start();
        markDirty();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        if (timer != null) {
            timer.stop();
        }
        super.removeNotify();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(560, 340);
    }

    // ============================================================== Properties

    public FBuoyFieldModel getModel() {
        return model;
    }

    /** Setzt das Datenmodell. {@code null} installiert ein leeres Default-Model. */
    public void setModel(FBuoyFieldModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = (model != null) ? model : new DefaultFBuoyFieldModel();
        this.model.addPropertyChangeListener(modelListener);
        this.categoryIndex = null;
        hoverIndex = -1;
        selectedIndex = -1;
        markDirty();
    }

    /** Die Wellenmaschine des Feldes — Amplitude, Wellenlänge, Windrichtung usw. */
    public WaterSurface getWaterSurface() {
        return water;
    }

    /** Himmel, Sonnenstand und Horizontdunst. */
    public Atmosphere getAtmosphere() {
        return atmosphere;
    }

    /** Der Glitzerpfad auf dem Wasser. */
    public SeaGlitter getSeaGlitter() {
        return glitter;
    }

    /** Die Orbit-Kamera des Feldes. */
    public Camera getCamera() {
        return camera;
    }

    // ---- Kamera

    public float getYaw() { return camera.getYaw(); }

    /** Kameraschwenk um das Feld in Grad. */
    public void setYaw(float degrees) {
        camera.setYaw(degrees);
        markDirty();
    }

    public float getPitch() { return camera.getPitch(); }

    /** Blickwinkel über dem Wasser in Grad, geklemmt auf 4..78. */
    public void setPitch(float degrees) {
        camera.setPitch(clamp(degrees, MIN_PITCH_DEG, MAX_PITCH_DEG));
        markDirty();
    }

    public float getDistance() { return camera.getDistance(); }

    /** Kameraabstand zur Feldmitte, geklemmt auf 4..90. */
    public void setDistance(float distance) {
        camera.setDistance(clamp(distance, 4f, 90f));
        markDirty();
    }

    public boolean isAutoOrbit() { return autoOrbit; }

    /** Lässt die Kamera langsam um das Feld kreisen. */
    public void setAutoOrbit(boolean autoOrbit) {
        this.autoOrbit = autoOrbit;
        markDirty();
    }

    public float getAutoOrbitSpeed() { return autoOrbitSpeed; }

    /** Geschwindigkeit der Kamerakreisung in Grad pro Sekunde. */
    public void setAutoOrbitSpeed(float degreesPerSecond) {
        this.autoOrbitSpeed = degreesPerSecond;
    }

    // ---- Feld

    public float getFieldSize() { return fieldSize; }

    /**
     * Kantenlänge des Bojenfeldes in Weltkoordinaten. Bojenpositionen sollten
     * zwischen {@code -fieldSize/2} und {@code +fieldSize/2} liegen.
     */
    public void setFieldSize(float fieldSize) {
        this.fieldSize = Math.max(1f, fieldSize);
        markDirty();
    }

    public float getWaterExtent() { return waterExtent; }

    /**
     * Wie weit das Wassernetz über das Bojenfeld hinausreicht (Vielfaches der
     * Feldgröße). Größere Werte schieben die Netzkante aus dem Bild, kosten bei
     * gleicher Auflösung aber Wellendetail.
     */
    public void setWaterExtent(float waterExtent) {
        this.waterExtent = clamp(waterExtent, 1f, 8f);
        markDirty();
    }

    public float getHorizonReach() { return horizonReach; }

    /**
     * Wie weit sich der äußere Rand des Wassernetzes über {@link #setWaterExtent}
     * hinaus dehnt (1..40). Der Kern behält dabei seine volle Auflösung; nur die
     * äußersten Ringe strecken sich bis in den Horizontdunst, damit die Netzkante
     * nicht als Riss zwischen Wasser und Himmel sichtbar wird.
     */
    public void setHorizonReach(float horizonReach) {
        this.horizonReach = clamp(horizonReach, 1f, 40f);
        markDirty();
    }

    public int getWaterResolution() { return waterResolution; }

    /** Unterteilungen des Wassernetzes pro Kante, geklemmt auf 8..200. */
    public void setWaterResolution(int waterResolution) {
        this.waterResolution = (int) clamp(waterResolution, 8, 200);
        markDirty();
    }

    // ---- Licht

    public float getSunAzimuth() { return atmosphere.getSunAzimuth(); }

    /** Himmelsrichtung der Sonne in Grad (0 = entlang +Z, 90 = entlang +X). */
    public void setSunAzimuth(float degrees) {
        atmosphere.setSunAzimuth(degrees);
        markDirty();
    }

    public float getSunElevation() { return atmosphere.getSunElevation(); }

    /** Sonnenhöhe über dem Horizont in Grad, geklemmt auf 1..88. Flach = langer Glitzerpfad. */
    public void setSunElevation(float degrees) {
        atmosphere.setSunElevation(clamp(degrees, 1f, 88f));
        markDirty();
    }

    public float getSunIntensity() { return sunIntensity; }

    /** Stärke des Sonnenlichts (0..5). */
    public void setSunIntensity(float v) {
        this.sunIntensity = Math.max(0f, v);
        markDirty();
    }

    public float getSkyIntensity() { return skyIntensity; }

    /** Stärke des türkisen Himmelslichts von oben (0..4). */
    public void setSkyIntensity(float v) {
        this.skyIntensity = Math.max(0f, v);
        markDirty();
    }

    public float getRimIntensity() { return rimIntensity; }

    /** Stärke des weinroten Gegenlichts (0..4). */
    public void setRimIntensity(float v) {
        this.rimIntensity = Math.max(0f, v);
        markDirty();
    }

    public float getAmbientIntensity() { return ambientIntensity; }

    /** Grundhelligkeit unbeleuchteter Flächen (0..1). */
    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 1f);
        markDirty();
    }

    public Color getSunColor() { return sunColor; }

    /** Farbe des Sonnenlichts; {@code null} = warmes Gold. */
    public void setSunColor(Color c) {
        this.sunColor = c;
        markDirty();
    }

    // ---- Wasser

    public Color getWaterColor() { return waterColor; }

    /** Grundfarbe des Wassers; {@code null} = aus dem Theme ableiten. */
    public void setWaterColor(Color c) {
        this.waterColor = c;
        markDirty();
    }

    public Color getHorizonColor() { return horizonColor; }

    /** Farbe von Himmel und Dunst am Horizont; {@code null} = aus dem Theme ableiten. */
    public void setHorizonColor(Color c) {
        this.horizonColor = c;
        markDirty();
    }

    public float getWaterGloss() { return waterGloss; }

    /** Glanzstärke der Wasseroberfläche (0..2). */
    public void setWaterGloss(float v) {
        this.waterGloss = clamp(v, 0f, 2f);
        markDirty();
    }

    public float getWaterReflectivity() { return waterReflectivity; }

    /** Stärke der Fresnel-Himmelsspiegelung (0..1). */
    public void setWaterReflectivity(float v) {
        this.waterReflectivity = clamp(v, 0f, 1f);
        markDirty();
    }

    public boolean isShowGlitter() { return showGlitter; }

    /** Sonnenreflexion als Glitzerpfad auf dem Wasser. */
    public void setShowGlitter(boolean b) {
        this.showGlitter = b;
        repaint();
    }

    public float getGlitterIntensity() { return glitter.getIntensity(); }

    /** Helligkeit der Glitzerfunken (0..3). */
    public void setGlitterIntensity(float v) {
        glitter.setIntensity(clamp(v, 0f, 3f));
        repaint();
    }

    public int getGlitterDensity() { return glitter.getDensity(); }

    /** Abtastdichte des Glitzerpfads pro Kante, geklemmt auf 8..140. */
    public void setGlitterDensity(int v) {
        glitter.setDensity((int) clamp(v, 8, 140));
        markDirty();
    }

    public boolean isShowHorizon() { return showHorizon; }

    /** Himmelsverlauf und Dunstband am Horizont. */
    public void setShowHorizon(boolean b) {
        this.showHorizon = b;
        repaint();
    }

    public float getFogStrength() { return atmosphere.getFogStrength(); }

    /** Dichte des Horizontdunstes (0..1); verdeckt zugleich die Netzkante. */
    public void setFogStrength(float v) {
        atmosphere.setFogStrength(clamp(v, 0f, 1f));
        repaint();
    }

    // ---- Bojen

    public float getBuoyScale() { return buoyScale; }

    /** Radius des Schwimmkörpers in Weltkoordinaten, geklemmt auf 0.05..4. */
    public void setBuoyScale(float v) {
        this.buoyScale = clamp(v, 0.05f, 4f);
        markDirty();
    }

    public float getDraftDepth() { return draftDepth; }

    /**
     * Wie viel tiefer die schwerste Boje liegt als die leichteste, in Vielfachen
     * des Schwimmkörper-Radius (0..2).
     */
    public void setDraftDepth(float v) {
        this.draftDepth = clamp(v, 0f, 2f);
        markDirty();
    }

    public float getMaxTilt() { return maxTilt; }

    /**
     * Maximale Krängung einer Boje in Grad (0..80). Echte Seezeichen sind
     * ballastiert und richten sich immer wieder auf; ohne diese Grenze würden
     * sie sich bei schwerer See in extrem steile Wellenflanken legen und dabei
     * fast waagerecht kippen.
     */
    public void setMaxTilt(float degrees) {
        this.maxTilt = clamp(degrees, 0f, 80f);
        markDirty();
    }

    public Color getLowColor() { return lowColor; }

    /** Erster Farbstopp der Kategorierampe; {@code null} = Theme-Primärfarbe. */
    public void setLowColor(Color c) {
        this.lowColor = c;
        markDirty();
    }

    public Color getMidColor() { return midColor; }

    /** Mittlerer Farbstopp der Kategorierampe; {@code null} = warmes Bernstein. */
    public void setMidColor(Color c) {
        this.midColor = c;
        markDirty();
    }

    public Color getHighColor() { return highColor; }

    /** Letzter Farbstopp der Kategorierampe; {@code null} = Theme-Akzentfarbe. */
    public void setHighColor(Color c) {
        this.highColor = c;
        markDirty();
    }

    public boolean isShowLights() { return showLights; }

    /** Blinkende Laternen auf den Bojen. */
    public void setShowLights(boolean b) {
        this.showLights = b;
        repaint();
    }

    public float getLightGlow() { return lightGlow; }

    /** Leuchtkraft der Bojenlichter (0..3). */
    public void setLightGlow(float v) {
        this.lightGlow = clamp(v, 0f, 3f);
        repaint();
    }

    // ---- Verhalten

    public boolean isAnimated() { return animated; }

    /** Lässt die See laufen. Ausgeschaltet friert das Bild ein und spart CPU. */
    public void setAnimated(boolean animated) {
        this.animated = animated;
        markDirty();
    }

    public boolean isInteractive() { return interactive; }

    /** Schwenken, Zoomen und Bojenauswahl per Maus. */
    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
    }

    public boolean isShowTooltip() { return showTooltip; }

    /** Glas-Popup beim Überfahren einer Boje. */
    public void setShowTooltip(boolean b) {
        this.showTooltip = b;
        repaint();
    }

    public float getRenderScale() { return renderScale; }

    /** Obergrenze der internen Renderauflösung relativ zur Komponentengröße (0.2..1). */
    public void setRenderScale(float v) {
        this.renderScale = clamp(v, 0.2f, 1f);
        markDirty();
    }

    /** Index der Boje unter dem Mauszeiger oder -1. */
    public int getHoveredIndex() {
        return hoverIndex;
    }

    public int getFrameRate() { return frameRate; }

    /**
     * Höchstens so viele 3D-Durchläufe je Sekunde (1..60). Weniger spart CPU;
     * die See läuft dann etwas ruckiger, die Blinkkennungen bleiben im Takt.
     */
    public void setFrameRate(int fps) {
        this.frameRate = Math.max(1, Math.min(60, fps));
    }

    public boolean isLogScale() { return logScale; }

    /**
     * Tiefgang logarithmisch statt linear: Bei Werten über mehrere
     * Größenordnungen (Zeilen einer Tabelle, Dateigrößen) liegen kleine Bojen
     * dann nicht alle gleich hoch. Erwartet Werte ab 0.
     */
    public void setLogScale(boolean logScale) {
        this.logScale = logScale;
        markDirty();
    }

    /** Index der gewählten Boje oder -1. */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    /**
     * Wählt eine Boje (ein Ring auf dem Wasser und ihr Name über der Laterne)
     * oder hebt die Wahl mit -1 auf. Meldet nichts an die Zuhörer.
     */
    public void setSelectedIndex(int index) {
        int i = index >= 0 && index < model.getBuoyCount() ? index : -1;
        if (i != selectedIndex) {
            selectedIndex = i;
            markDirty();
        }
    }

    /**
     * Ein Punkt auf einer Boje, wie sie der letzte Durchlauf gezeichnet hat:
     * die Mitte zwischen Wasserlinie und Laterne, wenn dort keine nähere Boje
     * davor liegt, sonst die Laterne oder die Wasserlinie. {@code null}, wenn
     * sie nicht im Bild ist oder noch nicht gezeichnet wurde.
     */
    public java.awt.Point getBuoyLocation(int index) {
        ScreenBuoy sb = findScreenBuoy(index);
        if (sb == null) {
            return null;
        }
        java.awt.Point[] tries = {
            new java.awt.Point(Math.round((sb.bodyX + sb.lampX) / 2f), Math.round((sb.bodyY + sb.lampY) / 2f)),
            new java.awt.Point(Math.round(sb.lampX), Math.round(sb.lampY)),
            new java.awt.Point(Math.round(sb.bodyX), Math.round(sb.bodyY))};
        for (java.awt.Point p : tries) {
            if (pickBuoy(p.x, p.y) == index) {
                return p;
            }
        }
        return tries[0];
    }

    /** Nur für Tests: ein Klick an dieser Stelle, wie ihn die Maus auslöst. */
    public void simulateClickForTest(int x, int y) {
        click(x, y);
    }

    private void click(int x, int y) {
        int idx = pickBuoy(x, y);
        if (idx >= 0) {
            setSelectedIndex(idx);
            fireBuoySelected(idx, model.getBuoy(idx));
        } else if (selectedIndex >= 0) {
            setSelectedIndex(-1);
            fireSelectionCleared();
        }
    }

    /** Tiefgang 0..1 eines Werts zwischen kleinstem und größtem Wert des Models. */
    private float normOf(double value, double min, double max) {
        if (Double.isNaN(value)) {
            return 0f;          // ohne Wert: die Boje liegt obenauf
        }
        double v = value;
        double lo = min;
        double hi = max;
        if (logScale) {
            v = Math.log10(1 + Math.max(0, v));
            lo = Math.log10(1 + Math.max(0, lo));
            hi = Math.log10(1 + Math.max(0, hi));
        }
        double span = (hi - lo) > 1e-9 ? (hi - lo) : 1.0;
        return clamp((float) ((v - lo) / span), 0f, 1f);
    }

    /** Laufende Wellenzeit in Sekunden. */
    public float getWaveTime() {
        return waveTime;
    }

    /** Setzt die Wellenzeit — für reproduzierbare Standbilder und Tests. */
    public void setWaveTime(float seconds) {
        this.waveTime = seconds;
        markDirty();
    }

    public void addFBuoyFieldListener(FBuoyFieldListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFBuoyFieldListener(FBuoyFieldListener l) {
        listeners.remove(l);
    }

    /** Erzwingt beim nächsten Tick einen neuen 3D-Durchlauf. */
    public void markDirty() {
        dirty = true;
        repaint();
    }

    // ============================================================== Animation

    private void tick() {
        long now = System.nanoTime();
        if (!isShowing()) {
            // verdeckt (etwa ein Reiter im Hintergrund): keine 3D-Durchläufe, die niemand sieht
            lastTickNanos = now;
            return;
        }
        if (frameRate < 60 && now - lastFrameNanos < 1_000_000_000L / frameRate) {
            return;
        }
        lastFrameNanos = now;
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

    // ============================================================== 3D-Rendering

    /** Erzwingt einen sofortigen, synchronen 3D-Durchlauf (auch headless nutzbar). */
    public void renderNow() {
        int cw = getWidth() > 1 ? getWidth() : getPreferredSize().width;
        int ch = getHeight() > 1 ? getHeight() : getPreferredSize().height;

        float eff = clamp(renderScale * adaptiveScale, 0.2f, 1f);
        int rw = Math.max(32, Math.round(cw * eff));
        int rh = Math.max(32, Math.round(ch * eff));

        long t0 = System.nanoTime();

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zBuffer == null || zBufferW != rw || zBufferH != rh) {
            zBuffer = new float[rw * rh];
            zBufferW = rw;
            zBufferH = rh;
        }
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);

        camera.update(rw, rh);
        Vec3 cameraPos = camera.getPosition();
        Mat4 view = camera.getView();
        Mat4 projection = camera.getProjection();
        this.lastHorizonY = camera.horizonScreenY(ch);

        List<PointLight> lights = buildLights(cameraPos);
        int triangles = 0;

        // ---- Wasser
        Mesh surface = water.buildMesh(fieldSize * waterExtent, waterResolution, waveTime, horizonReach);
        PhongShader waterShader = new PhongShader(waterMaterial(), cameraPos, lights,
                Color.WHITE, ambientIntensity);
        Rasterizer.render(surface, Mat4.identity(), view, projection, image, zBuffer, waterShader);
        triangles += surface.triangleCount();

        // ---- Bojen
        triangles += renderBuoys(image, view, projection, cameraPos, lights);

        this.frame = image;
        this.dirty = false;

        rebuildScreenBuoys(cw, ch);
        this.sparkles = showGlitter
                ? glitter.build(water, waveTime, fieldSize * waterExtent,
                        atmosphere.sunDirection(), camera, cw, ch)
                : new ArrayList<SeaGlitter.Spark>();

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        this.lastTriangles = triangles;
        fireFieldRendered(triangles, millis);
    }

    /**
     * Rendert alle Bojen. Der Z-Buffer erledigt dabei kostenlos etwas, das sonst
     * aufwendig wäre: Der untergetauchte Teil des Schwimmkörpers verschwindet
     * automatisch hinter der Wasseroberfläche, weil diese aus Kamerasicht davor
     * liegt. Der Tiefgang ist damit echte Geometrie, kein gemalter Trick.
     */
    private int renderBuoys(BufferedImage image, Mat4 view, Mat4 projection,
                             Vec3 cameraPos, List<PointLight> lights) {
        int n = model.getBuoyCount();
        if (n == 0) {
            return 0;
        }
        ensureBuoyMeshes();

        double min = model.getMinValue();
        double max = model.getMaxValue();

        int triangles = 0;
        for (int i = 0; i < n; i++) {
            FBuoy b = model.getBuoy(i);
            float norm = normOf(b.getValue(), min, max);
            Mat4 place = placementOf(b, norm);
            float s = buoyScale * b.getScale();

            Color base = colorFor(b, i);
            boolean hot = (i == hoverIndex);
            float heat = hot ? hoverProgress : 0f;
            if (i == selectedIndex) {
                heat = Math.max(heat, 0.55f);
            }

            // Schwimmkörper
            Color bodyColor = (heat > 0.01f) ? FColors.lighten(base, 0.30f * heat) : base;
            PhongMaterial bodyMat = new PhongMaterial(
                    bodyColor, new Color(0xEAF7F6),
                    0.26f + 0.35f * heat, 0.95f, 0.55f, 46f)
                    .withReflection(null, 0.16f, 0.05f);
            Rasterizer.render(bodyMesh, place.multiply(Mat4.scale(s, s, s)),
                    view, projection, image, zBuffer,
                    new PhongShader(bodyMat, cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += bodyMesh.triangleCount();

            // Gerüstaufbau
            Color mastColor = FColors.blend(base, FTheme.getInstance().getSurface(), 0.45f);
            if (heat > 0.01f) {
                mastColor = FColors.lighten(mastColor, 0.35f * heat);
            }
            PhongMaterial mastMat = new PhongMaterial(
                    mastColor, new Color(0xF2FAFA),
                    0.24f + 0.30f * heat, 0.80f, 0.70f, 68f);
            Rasterizer.render(mastMesh,
                    place.multiply(Mat4.translation(0, MAST_BASE * s, 0)).multiply(Mat4.scale(s, s, s)),
                    view, projection, image, zBuffer,
                    new PhongShader(mastMat, cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += mastMesh.triangleCount();

            // Laterne — leuchtet über hohes Ambient, unabhängig von der Sonne
            float blink = b.getRhythm().intensityAt(waveTime, phaseOf(b, i));
            Color glass = FColors.blend(FColors.lighten(base, 0.45f), Color.WHITE, 0.35f * blink);
            PhongMaterial lampMat = new PhongMaterial(
                    glass, Color.WHITE,
                    0.55f + 1.9f * blink, 0.55f, 0.9f, 90f);
            Rasterizer.render(lampMesh,
                    place.multiply(Mat4.translation(0, (MAST_BASE + MAST_HEIGHT) * s, 0))
                         .multiply(Mat4.scale(LAMP_RADIUS * s, LAMP_RADIUS * s, LAMP_RADIUS * s)),
                    view, projection, image, zBuffer,
                    new PhongShader(lampMat, cameraPos, lights, Color.WHITE, ambientIntensity));
            triangles += lampMesh.triangleCount();
        }
        return triangles;
    }

    /**
     * Modellmatrix einer Boje: Position auf der Welle plus Neigung in deren
     * Normalenvektor.
     *
     * <p>Die Ausrichtung ist exakt, nicht genähert: Gesucht ist die Rotation, die
     * die lokale Y-Achse auf die Wellennormale {@code n} dreht. Mit
     * {@code R = rotationX(tx) * rotationZ(tz)} wird aus {@code (0,1,0)} der
     * Vektor {@code (-sin tz, cos tz cos tx, cos tz sin tx)}. Der Vergleich mit
     * {@code n} liefert direkt {@code tz = asin(-n.x)} und
     * {@code tx = atan2(n.z, n.y)} &mdash; damit kommt die Komponente ohne eine
     * allgemeine Matrixkonstruktion aus, die {@link Mat4} gar nicht anbietet.</p>
     */
    private Mat4 placementOf(FBuoy b, float norm) {
        float x = b.getX();
        float z = b.getZ();
        float s = buoyScale * b.getScale();

        Vec3 surface = water.displace(x, z, waveTime);
        Vec3 n = limitTilt(water.normalAt(x, z, waveTime));

        float lift = (0.34f - draftDepth * norm) * s;
        float tz = (float) Math.asin(clamp(-n.x, -1f, 1f));
        float tx = (float) Math.atan2(n.z, n.y);

        return Mat4.translation(surface.x, surface.y + lift, surface.z)
                .multiply(Mat4.rotationX(tx))
                .multiply(Mat4.rotationZ(tz));
    }

    /**
     * Kippt eine Wellennormale auf {@link #maxTilt} zurück: Der Anteil quer zur
     * Senkrechten bleibt in seiner Richtung erhalten, sein Winkel wird aber auf
     * das Maximum begrenzt. Die Boje behält damit die Neigungs<i>richtung</i> der
     * Flanke, ohne umzukippen.
     */
    private Vec3 limitTilt(Vec3 n) {
        float maxRad = (float) Math.toRadians(maxTilt);
        float angle = (float) Math.acos(clamp(n.y, -1f, 1f));
        if (angle <= maxRad) {
            return n;
        }
        float hx = n.x;
        float hz = n.z;
        float hl = (float) Math.sqrt(hx * hx + hz * hz);
        if (hl < 1e-6f) {
            return new Vec3(0, 1, 0);
        }
        float sin = (float) Math.sin(maxRad);
        float cos = (float) Math.cos(maxRad);
        return new Vec3(hx / hl * sin, cos, hz / hl * sin);
    }

    private void ensureBuoyMeshes() {
        if (bodyMesh == null) {
            bodyMesh = MeshFactory.sphere(1f, 10, 14);
        }
        if (mastMesh == null) {
            mastMesh = MeshFactory.cone(MAST_RADIUS, MAST_HEIGHT, 12);
        }
        if (lampMesh == null) {
            lampMesh = MeshFactory.sphere(1f, 6, 8);
        }
    }

    private PhongMaterial waterMaterial() {
        Color deep = effectiveWater();
        // Basisfarbe bewusst dunkel und mit wenig Diffuse: Wasser ist kaum diffus,
        // fast alles Sichtbare ist Glanz und Spiegelung. Ein hell eingestelltes
        // "Diffuse-Wasser" sieht sofort nach lackiertem Kunststoff aus.
        return new PhongMaterial(
                deep, new Color(0xDFF6FF),
                0.55f, 0.42f, 1.15f * waterGloss, 150f,
                null, null, null, 1f,
                null, waterReflectivity, 0.02f);
    }

    private List<PointLight> buildLights(Vec3 cameraPos) {
        FTheme theme = FTheme.getInstance();
        Vec3 sun = sunDirection();
        List<PointLight> lights = new ArrayList<PointLight>(3);

        // Sonne: weit weg, ohne Abstandsdämpfung — praktisch paralleles Licht.
        lights.add(new PointLight(sun.scale(120f), effectiveSun(), sunIntensity, 1f, 0f, 0f));
        // Türkises Himmelslicht senkrecht von oben. Bewusst entsättigt und sehr
        // weit oben: ein nahes, kräftig gefärbtes Punktlicht setzt auf der stark
        // glänzenden Wasseroberfläche einen harten türkisen Glanzfleck, der über
        // die Wellenflanken hinweg in einzelne grelle Sprenkel zerfällt.
        lights.add(new PointLight(new Vec3(0, 260f, 0),
                FColors.blend(theme.getPrimary(), Color.WHITE, 0.42f),
                skyIntensity, 1f, 0f, 0f));
        // Weinrotes Gegenlicht aus der Gegenrichtung der Sonne, tief stehend.
        lights.add(new PointLight(new Vec3(-sun.x * 90f, 22f, -sun.z * 90f),
                theme.getAccent(), rimIntensity, 1f, 0f, 0f));
        return lights;
    }

    /** Einheitsvektor vom Feld zur Sonne. */
    public Vec3 sunDirection() {
        return atmosphere.sunDirection();
    }


    private void adjustAdaptiveScale(long millis) {
        // Bei weniger Durchläufen je Sekunde darf jeder länger dauern
        float budget = frameRate >= 60 ? RENDER_BUDGET_MS : Math.min(40f, 600f / frameRate);
        if (millis > budget * 1.6f) {
            adaptiveScale = Math.max(0.35f, adaptiveScale * 0.88f);
        } else if (millis < budget * 0.55f && adaptiveScale < 1f) {
            adaptiveScale = Math.min(1f, adaptiveScale * 1.06f);
        }
    }

    // ============================================================== Projektion

    /** Eine Boje in Bildschirmkoordinaten der Komponente. */
    private static final class ScreenBuoy {
        int index;
        FBuoy buoy;
        float bodyX, bodyY;
        float lampX, lampY;
        float radius;      // projizierter Schwimmkörper-Radius in Pixeln
        float depth;       // View-Raum-Tiefe, größer = weiter weg
        float norm;
        float blink;
        Color color;
    }

    private void rebuildScreenBuoys(int cw, int ch) {
        screenBuoys.clear();
        int n = model.getBuoyCount();
        if (n == 0 || cw <= 0 || ch <= 0) {
            return;
        }
        double min = model.getMinValue();
        double max = model.getMaxValue();

        for (int i = 0; i < n; i++) {
            FBuoy b = model.getBuoy(i);
            float norm = normOf(b.getValue(), min, max);
            float s = buoyScale * b.getScale();
            Mat4 place = placementOf(b, norm);

            Vec3 body = transformPoint(place, 0, 0, 0);
            Vec3 lamp = transformPoint(place, 0, (MAST_BASE + MAST_HEIGHT + LAMP_RADIUS) * s, 0);
            Vec3 edge = transformPoint(place, 0, s, 0);

            float[] bodyScreen = project(body, cw, ch);
            float[] lampScreen = project(lamp, cw, ch);
            float[] edgeScreen = project(edge, cw, ch);
            if (bodyScreen == null || lampScreen == null || edgeScreen == null) {
                continue;
            }

            ScreenBuoy sb = new ScreenBuoy();
            sb.index = i;
            sb.buoy = b;
            sb.bodyX = bodyScreen[0];
            sb.bodyY = bodyScreen[1];
            sb.lampX = lampScreen[0];
            sb.lampY = lampScreen[1];
            sb.depth = bodyScreen[2];
            sb.norm = norm;
            sb.color = colorFor(b, i);
            sb.blink = b.getRhythm().intensityAt(waveTime, phaseOf(b, i));
            float dx = edgeScreen[0] - bodyScreen[0];
            float dy = edgeScreen[1] - bodyScreen[1];
            sb.radius = Math.max(2f, (float) Math.sqrt(dx * dx + dy * dy));
            screenBuoys.add(sb);
        }

        // Hinten zuerst, damit vordere Lichter und Halos oben liegen.
        screenBuoys.sort(new Comparator<ScreenBuoy>() {
            @Override
            public int compare(ScreenBuoy a, ScreenBuoy b) {
                return Float.compare(b.depth, a.depth);
            }
        });
    }

    private Vec3 transformPoint(Mat4 m, float x, float y, float z) {
        return Camera.transformPoint(m, x, y, z);
    }

    /** Projiziert eine Weltposition auf Komponenten-Pixel; {@code null} hinter der Kamera. */
    private float[] project(Vec3 world, int cw, int ch) {
        return camera.project(world, cw, ch);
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
            if (frame != null) {
                g2.drawImage(frame, 0, 0, w, h, null);
            }
            if (showHorizon) {
                atmosphere.paintFogBand(g2, w, h, lastHorizonY);
                // Sonnenschein bewusst NACH dem Dunst: ihr Halo blüht dann auch
                // über das Wasser, statt an der Wasserlinie hart abzureißen.
                atmosphere.paintSunDisc(g2, w, h, camera);
            }
            if (showGlitter) {
                glitter.paint(g2, sparkles, FColors.lighten(effectiveSun(), 0.45f));
            }
            paintBuoyOverlay(g2);
            if (showTooltip && hoverIndex >= 0 && hoverProgress > 0.02f) {
                paintTooltip(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }

    /** Blinklichter, Hover-Aureole und Wasserlinien-Schimmer über dem 3D-Bild. */
    private void paintBuoyOverlay(Graphics2D g2) {
        if (screenBuoys.isEmpty()) {
            return;
        }
        for (int i = 0; i < screenBuoys.size(); i++) {
            ScreenBuoy sb = screenBuoys.get(i);
            boolean hot = (sb.index == hoverIndex);
            float heat = hot ? hoverProgress : 0f;

            if (heat > 0.01f) {
                float r = sb.radius * (3.4f + 1.6f * heat);
                Graphics2D gg = (Graphics2D) g2.create();
                try {
                    gg.setPaint(new RadialGradientPaint(
                            new Point2D.Float(sb.bodyX, sb.bodyY), r,
                            new float[] { 0f, 0.42f, 1f },
                            new Color[] { FColors.withAlpha(sb.color, Math.round(120 * heat)),
                                          FColors.withAlpha(sb.color, Math.round(46 * heat)),
                                          FColors.withAlpha(sb.color, 0) }));
                    gg.fill(new Ellipse2D.Float(sb.bodyX - r, sb.bodyY - r, r * 2, r * 2));

                    gg.setStroke(new BasicStroke(1.4f));
                    gg.setColor(FColors.withAlpha(FColors.lighten(sb.color, 0.6f),
                            Math.round(190 * heat)));
                    float rr = sb.radius * 1.9f;
                    gg.draw(new Ellipse2D.Float(sb.bodyX - rr, sb.bodyY - rr * 0.42f,
                            rr * 2, rr * 0.84f));
                } finally {
                    gg.dispose();
                }
            }

            if (showLights && sb.blink > 0.01f) {
                paintLamp(g2, sb, heat);
            }
        }
        ScreenBuoy sel = findScreenBuoy(selectedIndex);
        if (sel != null) {
            paintSelection(g2, sel);
        }
    }

    /** Die gewählte Boje: ein Ring auf dem Wasser und ihr Name über der Laterne. */
    private void paintSelection(Graphics2D g2, ScreenBuoy sb) {
        FTheme theme = FTheme.getInstance();
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            float rr = sb.radius * 2.3f;
            Color ring = FColors.lighten(sb.color, 0.55f);
            gg.setStroke(new BasicStroke(2.2f));
            gg.setColor(FColors.withAlpha(ring, 230));
            gg.draw(new Ellipse2D.Float(sb.bodyX - rr, sb.bodyY - rr * 0.40f, rr * 2, rr * 0.80f));
            gg.setStroke(new BasicStroke(1f));
            gg.setColor(FColors.withAlpha(ring, 110));
            float r2 = rr * 1.35f;
            gg.draw(new Ellipse2D.Float(sb.bodyX - r2, sb.bodyY - r2 * 0.40f, r2 * 2, r2 * 0.80f));

            String name = sb.buoy.displayName();
            if (name != null && !name.isEmpty()) {
                gg.setFont(theme.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD));
                FontMetrics fm = gg.getFontMetrics();
                int tw = fm.stringWidth(name);
                float bw = tw + 14;
                float bh = fm.getHeight() + 4;
                float bx = clamp(sb.lampX - bw / 2f, 4, Math.max(4, getWidth() - bw - 4));
                float by = Math.max(4, sb.lampY - sb.radius * 1.2f - bh - 6);
                RoundRectangle2D.Float pill = new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh);
                gg.setColor(FColors.withAlpha(FColors.darken(theme.getBackground(), 0.1f), 225));
                gg.fill(pill);
                gg.setColor(FColors.withAlpha(ring, 200));
                gg.draw(pill);
                gg.setColor(theme.getText());
                gg.drawString(name, bx + 7, by + 2 + fm.getAscent());
            }
        } finally {
            gg.dispose();
        }
    }

    private void paintLamp(Graphics2D g2, ScreenBuoy sb, float heat) {
        float a = clamp(sb.blink, 0f, 1f);
        Color lit = FColors.lighten(sb.color, 0.55f);
        // Kern deckungsgleich mit der gerenderten Laterne (Radius LAMP_RADIUS des
        // Schwimmkörpers), damit der Schein aus dem Glas kommt und nicht daneben.
        float core = Math.max(1.1f, sb.radius * (LAMP_RADIUS + 0.04f)) * (1f + 0.35f * heat);
        float glow = core * (3.0f + 2.4f * a) * clamp(lightGlow, 0.05f, 3f);

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setPaint(new RadialGradientPaint(
                    new Point2D.Float(sb.lampX, sb.lampY), glow,
                    new float[] { 0f, 0.22f, 1f },
                    new Color[] { FColors.withAlpha(lit, Math.round(200 * a)),
                                  FColors.withAlpha(lit, Math.round(72 * a)),
                                  FColors.withAlpha(lit, 0) }));
            gg.fill(new Ellipse2D.Float(sb.lampX - glow, sb.lampY - glow, glow * 2, glow * 2));

            gg.setColor(FColors.withAlpha(FColors.blend(lit, Color.WHITE, 0.55f),
                    Math.round(245 * a)));
            gg.fill(new Ellipse2D.Float(sb.lampX - core, sb.lampY - core, core * 2, core * 2));
        } finally {
            gg.dispose();
        }
    }

    // ------------------------------------------------------------ Glas-Popup

    private void paintTooltip(Graphics2D g2, int w, int h) {
        ScreenBuoy hot = findScreenBuoy(hoverIndex);
        if (hot == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FBuoy b = hot.buoy;

        String title = b.displayName();
        String unit = model.getValueUnit();
        String value = Double.isNaN(b.getValue()) ? "kein Wert"
                : VALUE_FORMAT.format(b.getValue()) + (unit != null && !unit.isEmpty() ? " " + unit : "");

        List<String> lines = new ArrayList<String>(4);
        lines.add(value);
        if (b.getCategory() != null && !b.getCategory().isEmpty()) {
            lines.add(b.getCategory());
        }
        lines.add("Kennung: " + b.getRhythm().getDisplayName());
        if (b.getInfo() != null && !b.getInfo().isEmpty()) {
            lines.add(b.getInfo());
        }

        Font titleFont = theme.getFont(FFontRole.LABEL).deriveFont(Font.BOLD);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);
        FontMetrics fmT = g2.getFontMetrics(titleFont);
        FontMetrics fmB = g2.getFontMetrics(bodyFont);

        int padX = 12;
        int padY = 9;
        int gap = 3;
        int tw = fmT.stringWidth(title);
        for (int i = 0; i < lines.size(); i++) {
            tw = Math.max(tw, fmB.stringWidth(lines.get(i)));
        }
        int boxW = tw + padX * 2 + 6;
        int boxH = padY * 2 + fmT.getHeight() + gap + fmB.getHeight() * lines.size();

        float ax = hot.lampX + 16;
        float ay = hot.lampY - boxH - 10;
        if (ax + boxW > w - 6) ax = hot.lampX - boxW - 16;
        if (ax < 6) ax = 6;
        if (ay < 6) ay = Math.min(h - boxH - 6f, hot.lampY + 16);
        if (ay < 6) ay = 6;

        float alpha = clamp(hoverProgress, 0f, 1f);
        float lift = (1f - alpha) * 6f;

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            gg.translate(0, lift);

            RoundRectangle2D.Float box = new RoundRectangle2D.Float(ax, ay, boxW, boxH, 12, 12);

            gg.setColor(FColors.withAlpha(theme.getShadow(), 110));
            gg.fill(new RoundRectangle2D.Float(ax + 2, ay + 3, boxW, boxH, 12, 12));
            gg.setColor(FColors.withAlpha(FColors.darken(theme.getBackground(), 0.15f), 242));
            gg.fill(box);
            gg.setColor(theme.getGlassBody());
            gg.fill(box);
            gg.setStroke(new BasicStroke(1f));
            gg.setColor(FColors.withAlpha(theme.getGlassRim(), 190));
            gg.draw(box);
            gg.setColor(FColors.withAlpha(hot.color, 220));
            gg.fillRect(Math.round(ax) + 1, Math.round(ay) + 4, 3, boxH - 8);
            gg.setColor(FColors.withAlpha(theme.getGlassHighlight(), 26));
            gg.fill(new RoundRectangle2D.Float(ax + 1, ay + 1, boxW - 2, boxH * 0.42f, 11, 11));

            int tx = Math.round(ax) + padX;
            int ty = Math.round(ay) + padY + fmT.getAscent();
            gg.setFont(titleFont);
            gg.setColor(theme.getText());
            gg.drawString(title, tx, ty);

            ty += gap + fmB.getAscent() + (fmT.getHeight() - fmT.getAscent());
            gg.setFont(bodyFont);
            for (int i = 0; i < lines.size(); i++) {
                gg.setColor(i == 0 ? readableOn(hot.color, theme.getBackground()) : theme.getTextMuted());
                gg.drawString(lines.get(i), tx, ty);
                ty += fmB.getHeight();
            }
        } finally {
            gg.dispose();
        }
    }

    // ============================================================== Maus

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) {
                    dragStart = new Point2D.Float(e.getX(), e.getY());
                    dragYaw = camera.getYaw();
                    dragPitch = camera.getPitch();
                    dragging = true;
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                boolean wasClick = dragStart != null && dragStart.distance(e.getX(), e.getY()) < 4;
                dragging = false;
                dragStart = null;
                if (wasClick) {
                    click(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!interactive || dragStart == null) {
                    return;
                }
                float dx = e.getX() - dragStart.x;
                float dy = e.getY() - dragStart.y;
                float perDegree = 0.38f;
                camera.setYaw(dragYaw - dx * perDegree);
                camera.setPitch(clamp(dragPitch + dy * perDegree, MIN_PITCH_DEG, MAX_PITCH_DEG));
                markDirty();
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
                updateHover();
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
                setDistance(camera.getDistance() * (float) Math.pow(1.11, e.getPreciseWheelRotation()));
            }
        });
    }

    private void updateHover() {
        int idx = (mouseX >= 0) ? pickBuoy(mouseX, mouseY) : -1;
        if (idx != hoverIndex) {
            hoverIndex = idx;
            fireBuoyHovered(idx, idx >= 0 ? model.getBuoy(idx) : null);
            markDirty();
        }
    }

    /**
     * Index der Boje unter {@code (x, y)} oder -1.
     *
     * <p>Getroffen wird der gesamte Aufbau von der Wasserlinie bis zur Laterne,
     * nicht nur der Schwimmkörper — sonst wäre eine tief liegende Boje kaum
     * anklickbar. Bei Überdeckung gewinnt die vorderste.</p>
     */
    public int pickBuoy(int x, int y) {
        int best = -1;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < screenBuoys.size(); i++) {
            ScreenBuoy sb = screenBuoys.get(i);
            float hit = Math.max(8f, sb.radius * 1.5f);
            float dist = distanceToSegment(x, y, sb.bodyX, sb.bodyY, sb.lampX, sb.lampY);
            if (dist <= hit && sb.depth < bestDepth) {
                bestDepth = sb.depth;
                best = sb.index;
            }
        }
        return best;
    }

    private ScreenBuoy findScreenBuoy(int index) {
        for (int i = 0; i < screenBuoys.size(); i++) {
            if (screenBuoys.get(i).index == index) {
                return screenBuoys.get(i);
            }
        }
        return null;
    }

    private static float distanceToSegment(float px, float py, float ax, float ay, float bx, float by) {
        float vx = bx - ax;
        float vy = by - ay;
        float len2 = vx * vx + vy * vy;
        float t = (len2 < 1e-6f) ? 0f : clamp(((px - ax) * vx + (py - ay) * vy) / len2, 0f, 1f);
        float dx = px - (ax + vx * t);
        float dy = py - (ay + vy * t);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // ============================================================== Farben

    /** Farbe einer Boje: eigene Farbe, sonst die Farbe ihrer Kategorie. */
    public Color colorFor(FBuoy b, int index) {
        if (b.getColor() != null) {
            return b.getColor();
        }
        String cat = b.getCategory();
        if (cat == null || cat.isEmpty()) {
            return rampColor(0.5f);
        }
        Map<String, Integer> idx = ensureCategoryIndex();
        Integer pos = idx.get(cat);
        int n = idx.size();
        if (pos == null || n <= 1) {
            return rampColor(0.5f);
        }
        return rampColor(pos.intValue() / (float) (n - 1));
    }

    /**
     * Farbe der Kategorierampe für {@code t} in 0..1.
     *
     * <p>Bewusst dreistufig: Ein direkter Verlauf von Türkis nach Weinrot läuft
     * in der Mitte durch ein schlammiges Braun, in dem sich benachbarte
     * Kategorien nicht mehr unterscheiden lassen. Der warme Zwischenstopp hält
     * die Rampe über die gesamte Länge farbig getrennt.</p>
     */
    public Color rampColor(float t) {
        FTheme theme = FTheme.getInstance();
        Color lo = (lowColor != null) ? lowColor : theme.getPrimary();
        Color mid = (midColor != null) ? midColor : new Color(0xF2, 0xA6, 0x23);
        Color hi = (highColor != null) ? highColor : theme.getAccent();
        float v = clamp(t, 0f, 1f);
        return (v < 0.5f)
                ? FColors.blend(lo, mid, v * 2f)
                : FColors.blend(mid, hi, (v - 0.5f) * 2f);
    }

    private Map<String, Integer> ensureCategoryIndex() {
        Map<String, Integer> idx = categoryIndex;
        if (idx != null) {
            return idx;
        }
        idx = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < model.getBuoyCount(); i++) {
            String c = model.getBuoy(i).getCategory();
            if (c != null && !c.isEmpty() && !idx.containsKey(c)) {
                idx.put(c, Integer.valueOf(idx.size()));
            }
        }
        categoryIndex = idx;
        return idx;
    }

    /**
     * Reicht die aus dem Theme abgeleiteten Farben an die Atmosphäre durch.
     *
     * <p>Nötig, weil {@code null} hier "aus dem Theme ableiten" bedeutet, die
     * Atmosphäre aber immer mit konkreten Farben rechnet. Die Ableitung bleibt
     * damit in der Komponente, wo sie hingehört, und die Atmosphäre bleibt frei
     * von jeder Theme-Abhängigkeit.</p>
     */
    private void syncAtmosphere() {
        atmosphere.setSkyTop(FTheme.getInstance().getBackground());
        atmosphere.setHorizonColor(effectiveHorizon());
        atmosphere.setDeepColor(effectiveWater());
        atmosphere.setSunColor(effectiveSun());
    }

    private Color effectiveWater() {
        if (waterColor != null) {
            return waterColor;
        }
        FTheme t = FTheme.getInstance();
        // Tiefes Marineblau mit einem Hauch Theme-Türkis — reines Türkis ließe
        // die Bojen im Wasser verschwinden.
        return FColors.blend(
                FColors.blend(t.getBackground(), t.getPrimary(), 0.20f),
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
        return (sunColor != null) ? sunColor : new Color(0xFF, 0xD9, 0x92);
    }

    /** Hellt {@code c} so weit auf, dass Text auf {@code bg} lesbar bleibt. */
    private static Color readableOn(Color c, Color bg) {
        Color out = FColors.lighten(c, 0.25f);
        int guard = 0;
        while (luminance(out) - luminance(bg) < 0.45f && guard++ < 12) {
            out = FColors.lighten(out, 0.18f);
        }
        return out;
    }

    private static float luminance(Color c) {
        return (0.2126f * c.getRed() + 0.7152f * c.getGreen() + 0.0722f * c.getBlue()) / 255f;
    }

    // ============================================================== Events

    private void fireFieldRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).fieldRendered(tris, millis);
        }
    }

    private void fireBuoySelected(int index, FBuoy b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).buoySelected(index, b);
        }
    }

    private void fireSelectionCleared() {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).selectionCleared();
        }
    }

    private void fireBuoyHovered(int index, FBuoy b) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).buoyHovered(index, b);
        }
    }

    /** Dreiecke des letzten Renderdurchlaufs. */
    public int getLastTriangleCount() {
        return lastTriangles;
    }

    // ============================================================== intern

    /** Blinkversatz einer Boje; 0 heißt "automatisch aus dem Index ableiten". */
    private static float phaseOf(FBuoy b, int index) {
        float p = b.getPhaseOffset();
        return (p != 0f) ? p : index * 0.37f;
    }

    /** Deterministischer Pseudo-Zufall in 0..1 aus einem Integer-Schlüssel. */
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
