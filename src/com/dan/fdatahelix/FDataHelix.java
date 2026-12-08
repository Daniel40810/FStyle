package com.dan.fdatahelix;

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
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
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
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * <b>FDataHelix</b> &mdash; DNA-Doppelhelix als Datenvisualisierung im F-Stil.
 *
 * <p>Zwei verschlungene Spiralen aus Phong-beleuchteten Körpern werden per
 * Software-Rasterizer ({@link com.dan.rayphong}) gerendert und durch Sprossen
 * (Zylinder) verbunden. Jedes Marker-Paar ist genau <i>ein</i> Datenpunkt:
 * Strang&nbsp;{@link FHelixStrand#A} trägt den einen Wert, Strang&nbsp;B den
 * zugehörigen zweiten. Damit bleiben paarweise Reihen &mdash; Soll/Ist,
 * Vorjahr/Aktuell, Plan/Prognose &mdash; visuell verbunden, statt in zwei
 * getrennte Balkenreihen zu zerfallen.</p>
 *
 * <p>Wert-Kodierung steuert {@link FHelixValueEncoding}: Radius, Farbe oder
 * beides. Die Helix dreht sich langsam um die vertikale Achse und wirft
 * Schatten auf eine Rückwand ({@link ShadowMap}). Beleuchtet wird mit einem
 * türkisen Key-Light und einem weinroten Fill-Light aus
 * {@link FTheme#getPrimary()} / {@link FTheme#getAccent()}.</p>
 *
 * <p><b>Bedienung:</b> Mausrad scrollt entlang der Helix-Achse (deshalb sind
 * auch sehr lange Reihen darstellbar), horizontales Ziehen dreht,
 * {@code Strg}+Mausrad zoomt, Klick auf einen Marker feuert
 * {@link FDataHelixListener#pairSelected}.</p>
 *
 * <p><b>Performance:</b> Es läuft genau ein 16&nbsp;ms-{@link Timer}. Der
 * 3D-Durchlauf passiert nur, wenn sich etwas geändert hat; außerhalb des
 * Sichtfensters liegende Paare werden vor dem Rasterisieren verworfen, und die
 * interne Renderauflösung regelt sich adaptiv auf ein Zeitbudget ein
 * ({@link #setRenderScale(float)} setzt die Obergrenze).</p>
 *
 * @author com.dan
 */
public class FDataHelix extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final float FOV_Y_DEG = 42f;
    private static final float NEAR = 0.05f;
    private static final float FAR = 200f;
    private static final float MIN_DISTANCE = 2.2f;
    private static final float MAX_DISTANCE = 24f;
    private static final float MAX_PITCH = (float) Math.toRadians(60);
    private static final int TICK_MS = 16;
    private static final float RENDER_BUDGET_MS = 17f;

    /** Wie weit über den Bildrand hinaus Paare noch mitgerendert werden. */
    private static final float CULL_MARGIN = 1.35f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");
    private static final DecimalFormat PERCENT_FORMAT = new DecimalFormat("+#,##0.0%;-#,##0.0%");

    // ------------------------------------------------------------ Daten

    private FDataHelixModel model = new DefaultFDataHelixModel();

    // ------------------------------------------------------------ Helix-Geometrie

    private float helixRadius = 1f;
    private float riseStep = 0.42f;
    private float twistStep = 34f;          // Grad je Paar
    private float markerMinRadius = 0.085f;
    private float markerMaxRadius = 0.20f;
    private float rungRadius = 0.032f;
    private FHelixMarkerShape markerShape = FHelixMarkerShape.SPHERE;
    private FHelixValueEncoding valueEncoding = FHelixValueEncoding.SIZE_AND_COLOR;

    // ------------------------------------------------------------ Kamera / Bewegung

    private float rotation;                  // Radiant
    private boolean autoRotate = true;
    private float autoRotateSpeed = 14f;     // Grad pro Sekunde
    private float pitch = (float) Math.toRadians(8);
    private float distance = 7f;
    private boolean autoFit = true;
    private double scrollPosition;
    private double scrollTarget;
    private boolean smoothScroll = true;

    // ------------------------------------------------------------ Aussehen

    private Color strandColorA;
    private Color strandColorB;
    private Color highValueColor;
    private Color rungColor;
    private Color backWallColor;
    private boolean showBackWall = true;
    private boolean showShadow = true;
    private float wallDistance = 2.1f;
    private int shadowMapSize = 640;
    private float ambientIntensity = 0.26f;
    private float keyLightIntensity = 1.7f;
    private float fillLightIntensity = 1f;
    private float glowIntensity = 0.8f;
    private boolean showLabels;
    private boolean showTooltip = true;
    private boolean showAxis = true;
    private boolean interactive = true;

    // ------------------------------------------------------------ Render-Auflösung

    private int markerStacks = 14;
    private int markerSlices = 20;
    private int rungSegments = 12;
    private float renderScale = 1f;
    private float adaptiveScale = 1f;

    // ------------------------------------------------------------ Render-Zustand

    private transient Mesh markerMesh;
    private transient Mesh rungMesh;
    private transient Mesh wallMesh;
    private transient float wallMeshW;
    private transient float wallMeshH;
    private transient BufferedImage frame;
    private transient float[] zBuffer;
    private transient int zBufferW;
    private transient int zBufferH;
    private transient boolean dirty = true;

    private transient Mat4 lastView = Mat4.identity();
    private transient Mat4 lastProjection = Mat4.identity();
    private transient Vec3 lastCameraPos = new Vec3(0, 0, 6.2f);

    private final transient List<Marker> markers = new ArrayList<Marker>();
    private final transient List<Rung> rungs = new ArrayList<Rung>();

    // ------------------------------------------------------------ Interaktion

    private transient Timer timer;
    private transient long lastTickNanos;
    private transient Point2D.Float dragStart;
    private transient float dragRotation;
    private transient double dragScroll;
    private transient boolean dragging;
    private transient int hoverIndex = -1;
    private transient FHelixStrand hoverStrand;
    private transient float hoverProgress;
    private transient int mouseX = -1;
    private transient int mouseY = -1;

    private final transient List<FDataHelixListener> listeners = new ArrayList<FDataHelixListener>();

    private final transient PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            clampScroll();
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

    /** Erzeugt eine Helix mit leerem Model und Theme-Farben. */
    public FDataHelix() {
        setOpaque(false);
        setFocusable(true);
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
        return new Dimension(340, 460);
    }

    // ============================================================== Model

    public FDataHelixModel getModel() {
        return model;
    }

    /** Setzt das Datenmodell. {@code null} installiert ein leeres Default-Model. */
    public void setModel(FDataHelixModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = (model != null) ? model : new DefaultFDataHelixModel();
        this.model.addPropertyChangeListener(modelListener);
        hoverIndex = -1;
        hoverStrand = null;
        clampScroll();
        markDirty();
    }

    // ============================================================== Geometrie

    public float getHelixRadius() { return helixRadius; }

    /** Abstand der Stränge von der Drehachse in Weltkoordinaten (0.2..6). */
    public void setHelixRadius(float r) {
        this.helixRadius = clamp(r, 0.2f, 6f);
        wallMesh = null;
        markDirty();
    }

    public float getRiseStep() { return riseStep; }

    /** Höhenzuwachs je Datenpaar &mdash; die Ganghöhe der Helix (0.05..3). */
    public void setRiseStep(float rise) {
        this.riseStep = clamp(rise, 0.05f, 3f);
        markDirty();
    }

    public float getTwistStep() { return twistStep; }

    /**
     * Winkelzuwachs je Datenpaar in Grad. 34&deg; ergibt gut 10 Paare je
     * Umlauf; Werte nahe 180&deg; lassen die Stränge optisch verschmelzen und
     * sind deshalb selten sinnvoll.
     */
    public void setTwistStep(float degrees) {
        this.twistStep = clamp(degrees, -180f, 180f);
        markDirty();
    }

    public float getMarkerMinRadius() { return markerMinRadius; }

    /** Marker-Radius beim kleinsten Messwert (0.01..1). */
    public void setMarkerMinRadius(float r) {
        this.markerMinRadius = clamp(r, 0.01f, 1f);
        markDirty();
    }

    public float getMarkerMaxRadius() { return markerMaxRadius; }

    /** Marker-Radius beim größten Messwert (0.01..1.5). */
    public void setMarkerMaxRadius(float r) {
        this.markerMaxRadius = clamp(r, 0.01f, 1.5f);
        markDirty();
    }

    public float getRungRadius() { return rungRadius; }

    /** Dicke der Sprossen zwischen den Strängen (0.002..0.3). */
    public void setRungRadius(float r) {
        this.rungRadius = clamp(r, 0.002f, 0.3f);
        markDirty();
    }

    public FHelixMarkerShape getMarkerShape() { return markerShape; }

    /** Körperform der Strang-Marker. */
    public void setMarkerShape(FHelixMarkerShape shape) {
        this.markerShape = (shape != null) ? shape : FHelixMarkerShape.SPHERE;
        markerMesh = null;
        markDirty();
    }

    public FHelixValueEncoding getValueEncoding() { return valueEncoding; }

    /** Welche visuellen Kanäle den Messwert kodieren. */
    public void setValueEncoding(FHelixValueEncoding e) {
        this.valueEncoding = (e != null) ? e : FHelixValueEncoding.SIZE_AND_COLOR;
        markDirty();
    }

    // ============================================================== Kamera

    public float getRotation() { return (float) Math.toDegrees(rotation); }

    /** Drehwinkel der Helix um die vertikale Achse in Grad. */
    public void setRotation(float degrees) {
        this.rotation = (float) Math.toRadians(degrees);
        markDirty();
    }

    public boolean isAutoRotate() { return autoRotate; }

    /** Dreht die Helix fortlaufend um die vertikale Achse. */
    public void setAutoRotate(boolean b) {
        this.autoRotate = b;
        markDirty();
    }

    public float getAutoRotateSpeed() { return autoRotateSpeed; }

    /** Drehgeschwindigkeit in Grad pro Sekunde. */
    public void setAutoRotateSpeed(float degreesPerSecond) {
        this.autoRotateSpeed = degreesPerSecond;
    }

    public float getPitch() { return (float) Math.toDegrees(pitch); }

    /** Kameraneigung in Grad, geklemmt auf -60..60. */
    public void setPitch(float degrees) {
        this.pitch = clamp((float) Math.toRadians(degrees), -MAX_PITCH, MAX_PITCH);
        markDirty();
    }

    public float getDistance() { return distance; }

    /**
     * Kameraabstand zur Helix-Achse, geklemmt auf 2.2..24. Bei aktivem
     * {@link #setAutoFit(boolean) Auto-Fit} ist das eine Untergrenze &mdash;
     * schmale Komponenten rücken automatisch weiter weg.
     */
    public void setDistance(float d) {
        this.distance = clamp(d, MIN_DISTANCE, MAX_DISTANCE);
        wallMesh = null;
        markDirty();
    }

    public boolean isAutoFit() { return autoFit; }

    /**
     * Rückt die Kamera so weit zurück, dass die Helix immer vollständig ins
     * Bild passt. Ohne das schneidet eine schmale Komponente die Stränge
     * seitlich ab, weil {@link #setDistance(float)} nur die Höhe berücksichtigt.
     */
    public void setAutoFit(boolean b) {
        this.autoFit = b;
        wallMesh = null;
        markDirty();
    }

    /**
     * Tatsächlich verwendeter Kameraabstand &mdash; mit Auto-Fit die
     * Untergrenze aus {@link #getDistance()}, angehoben auf das, was die
     * aktuelle Komponentenbreite verlangt.
     */
    public float getEffectiveDistance() {
        if (!autoFit) {
            return distance;
        }
        float halfW = (helixRadius + markerMaxRadius) * 1.16f;
        float aspect = (getWidth() > 1 && getHeight() > 1)
                ? (float) getWidth() / getHeight()
                : (float) getPreferredSize().width / getPreferredSize().height;
        float tanHalfFov = (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2.0);
        float needed = halfW / (tanHalfFov * Math.max(aspect, 0.05f));
        return clamp(Math.max(distance, needed), MIN_DISTANCE, MAX_DISTANCE);
    }

    // ============================================================== Scrolling

    /**
     * Die gesetzte Ziel-Position. Bewusst nicht der animierte Ist-Wert: ein
     * JavaBean-Property muss nach {@code set} denselben Wert zurückgeben, sonst
     * springt das NetBeans-Property-Sheet. Der laufende Wert steht in
     * {@link #getCurrentScrollPosition()}.
     */
    public double getScrollPosition() { return scrollTarget; }

    /** Die aktuell gerenderte Position &mdash; schwingt auf {@link #getScrollPosition()} ein. */
    public double getCurrentScrollPosition() { return scrollPosition; }

    /**
     * Setzt die Index-Position, die in der Bildmitte liegt (gebrochene Werte
     * erlaubt). Bei {@link #setSmoothScroll(boolean) weichem Scrollen} ist das
     * das Ziel, auf das die Ansicht einschwingt.
     */
    public void setScrollPosition(double pos) {
        this.scrollTarget = pos;
        clampScroll();
        if (!smoothScroll) {
            this.scrollPosition = this.scrollTarget;
        }
        markDirty();
    }

    /** Springt ohne Animation zur angegebenen Index-Position. */
    public void scrollToIndex(int index) {
        this.scrollTarget = index;
        clampScroll();
        this.scrollPosition = this.scrollTarget;
        fireScrollChanged();
        markDirty();
    }

    public boolean isSmoothScroll() { return smoothScroll; }

    /** Weiches Einschwingen auf die Zielposition statt harter Sprünge. */
    public void setSmoothScroll(boolean b) {
        this.smoothScroll = b;
        if (!b) {
            this.scrollPosition = this.scrollTarget;
            markDirty();
        }
    }

    /**
     * Wie viele Paare bei der aktuellen Kamera und Ganghöhe gleichzeitig ins
     * Bild passen &mdash; abgeleitet, deshalb nur lesbar.
     */
    public double getVisiblePairSpan() {
        return (2.0 * viewHalfHeight()) / Math.max(riseStep, 1e-4f);
    }

    // ============================================================== Aussehen

    public Color getStrandColorA() { return strandColorA; }

    /** Grundfarbe des Strangs A; {@code null} = Theme-Primärfarbe (türkis). */
    public void setStrandColorA(Color c) {
        this.strandColorA = c;
        markDirty();
    }

    public Color getStrandColorB() { return strandColorB; }

    /** Grundfarbe des Strangs B; {@code null} = Theme-Akzentfarbe (weinrot). */
    public void setStrandColorB(Color c) {
        this.strandColorB = c;
        markDirty();
    }

    public Color getHighValueColor() { return highValueColor; }

    /**
     * Zielfarbe der Wertrampe bei {@link FHelixValueEncoding#encodesColor()};
     * {@code null} = aufgehellte Strangfarbe.
     */
    public void setHighValueColor(Color c) {
        this.highValueColor = c;
        markDirty();
    }

    public Color getRungColor() { return rungColor; }

    /** Farbe der Sprossen; {@code null} = aus beiden Strangfarben gemischt. */
    public void setRungColor(Color c) {
        this.rungColor = c;
        markDirty();
    }

    public Color getBackWallColor() { return backWallColor; }

    /** Farbe der Rückwand; {@code null} = aus dem Theme abgeleitet. */
    public void setBackWallColor(Color c) {
        this.backWallColor = c;
        markDirty();
    }

    public boolean isShowBackWall() { return showBackWall; }

    /** Rückwand, auf die die Helix ihren Schatten wirft. */
    public void setShowBackWall(boolean b) {
        this.showBackWall = b;
        markDirty();
    }

    public boolean isShowShadow() { return showShadow; }

    /** Schattenwurf auf die Rückwand (kostet einen zusätzlichen Depth-Pass). */
    public void setShowShadow(boolean b) {
        this.showShadow = b;
        markDirty();
    }

    public float getWallDistance() { return wallDistance; }

    /** Abstand der Rückwand hinter der Helix-Achse (0.2..12). */
    public void setWallDistance(float d) {
        this.wallDistance = clamp(d, 0.2f, 12f);
        markDirty();
    }

    public int getShadowMapSize() { return shadowMapSize; }

    /** Kantenlänge der Shadow-Map in Texeln (128..2048). */
    public void setShadowMapSize(int px) {
        this.shadowMapSize = Math.max(128, Math.min(2048, px));
        markDirty();
    }

    public float getAmbientIntensity() { return ambientIntensity; }

    /** Grundhelligkeit der unbeleuchteten Seite, 0..1. */
    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 1f);
        markDirty();
    }

    public float getKeyLightIntensity() { return keyLightIntensity; }

    /** Stärke des türkisen Key-Lights (links oben vorne), 0..6. */
    public void setKeyLightIntensity(float v) {
        this.keyLightIntensity = clamp(v, 0f, 6f);
        markDirty();
    }

    public float getFillLightIntensity() { return fillLightIntensity; }

    /** Stärke des weinroten Fill-Lights (rechts unten vorne), 0..6. */
    public void setFillLightIntensity(float v) {
        this.fillLightIntensity = clamp(v, 0f, 6f);
        markDirty();
    }

    public float getGlowIntensity() { return glowIntensity; }

    /** Skaliert das aufgemalte Leuchten der Marker, 0..3. */
    public void setGlowIntensity(float v) {
        this.glowIntensity = clamp(v, 0f, 3f);
        repaint();
    }

    public boolean isShowLabels() { return showLabels; }

    /** Blendet die Paar-Labels seitlich neben der Helix ein. */
    public void setShowLabels(boolean b) {
        this.showLabels = b;
        repaint();
    }

    public boolean isShowTooltip() { return showTooltip; }

    /** Glas-Popup beim Überfahren eines Markers. */
    public void setShowTooltip(boolean b) {
        this.showTooltip = b;
        repaint();
    }

    public boolean isShowAxis() { return showAxis; }

    /** Dünne Leuchtlinie entlang der Drehachse. */
    public void setShowAxis(boolean b) {
        this.showAxis = b;
        repaint();
    }

    public boolean isInteractive() { return interactive; }

    /** Schaltet Drehen, Scrollen, Zoomen und Marker-Auswahl per Maus ab. */
    public void setInteractive(boolean b) {
        this.interactive = b;
        setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    // ============================================================== Auflösung

    public int getMarkerStacks() { return markerStacks; }

    /** Meridian-Unterteilungen der Marker-Kugel (4..64). */
    public void setMarkerStacks(int n) {
        this.markerStacks = Math.max(4, Math.min(64, n));
        markerMesh = null;
        markDirty();
    }

    public int getMarkerSlices() { return markerSlices; }

    /** Breitenkreis-Unterteilungen der Marker-Kugel (4..96). */
    public void setMarkerSlices(int n) {
        this.markerSlices = Math.max(4, Math.min(96, n));
        markerMesh = null;
        markDirty();
    }

    public int getRungSegments() { return rungSegments; }

    /** Umfangssegmente der Sprossen-Zylinder (3..48). */
    public void setRungSegments(int n) {
        this.rungSegments = Math.max(3, Math.min(48, n));
        rungMesh = null;
        markDirty();
    }

    public float getRenderScale() { return renderScale; }

    /**
     * Obergrenze der internen Renderauflösung relativ zur Komponentengröße
     * (0.25..1.0). Die tatsächliche Auflösung regelt sich darunter adaptiv ein.
     */
    public void setRenderScale(float scale) {
        this.renderScale = clamp(scale, 0.25f, 1f);
        markDirty();
    }

    // ============================================================== Bequem-API

    /** Index des Markers unter dem Mauszeiger oder -1. */
    public int getHoveredIndex() {
        return hoverIndex;
    }

    /** Strang des Markers unter dem Mauszeiger oder {@code null}. */
    public FHelixStrand getHoveredStrand() {
        return hoverStrand;
    }

    public void addFDataHelixListener(FDataHelixListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFDataHelixListener(FDataHelixListener l) {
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
        float dt = (float) ((now - lastTickNanos) / 1e9);
        lastTickNanos = now;
        if (dt <= 0 || dt > 0.25f) {
            dt = TICK_MS / 1000f;
        }

        if (autoRotate && !dragging) {
            rotation += (float) Math.toRadians(autoRotateSpeed) * dt;
            if (rotation > Math.PI * 2) {
                rotation -= (float) (Math.PI * 2);
            }
            dirty = true;
        }

        if (smoothScroll && Math.abs(scrollTarget - scrollPosition) > 1e-3) {
            scrollPosition += (scrollTarget - scrollPosition) * 0.22;
            dirty = true;
            fireScrollChanged();
        } else if (scrollPosition != scrollTarget) {
            scrollPosition = scrollTarget;
            dirty = true;
            fireScrollChanged();
        }

        float target = (hoverIndex >= 0) ? 1f : 0f;
        if (Math.abs(target - hoverProgress) > 0.004f) {
            hoverProgress += (target - hoverProgress) * 0.25f;
            repaint();
        } else {
            hoverProgress = target;
        }

        if (dirty) {
            renderNow();
            repaint();
        }
    }

    // ============================================================== 3D-Rendering

    /** Erzwingt einen sofortigen, synchronen 3D-Durchlauf (auch headless nutzbar). */
    public void renderNow() {
        int cw = getWidth() > 1 ? getWidth() : getPreferredSize().width;
        int ch = getHeight() > 1 ? getHeight() : getPreferredSize().height;

        float eff = clamp(renderScale * adaptiveScale, 0.2f, 1f);
        int rw = Math.max(32, Math.round(cw * eff));
        int rh = Math.max(32, Math.round(ch * eff));

        Mesh marker = ensureMarkerMesh();
        Mesh rung = ensureRungMesh();

        long t0 = System.nanoTime();

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zBuffer == null || zBufferW != rw || zBufferH != rh) {
            zBuffer = new float[rw * rh];
            zBufferW = rw;
            zBufferH = rh;
        }
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);

        float camDistance = getEffectiveDistance();
        Vec3 cameraPos = new Vec3(0,
                (float) (camDistance * Math.sin(pitch)),
                (float) (camDistance * Math.cos(pitch)));
        Mat4 view = Mat4.lookAt(cameraPos, Vec3.ZERO, new Vec3(0, 1, 0));
        float aspect = (float) rw / rh;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), aspect, NEAR, FAR);

        this.lastView = view;
        this.lastProjection = projection;
        this.lastCameraPos = cameraPos;

        buildScene();

        FTheme theme = FTheme.getInstance();
        // Key-Light türkis von links oben vorne, Fill-Light weinrot von rechts unten
        // vorne. Beide bewusst VOR der Helix: nur so fällt der Schatten nach hinten
        // auf die Rückwand statt zur Kamera hin ins Nichts. Die Richtungen sind
        // deutlich frontlastig (großes Z) — je flacher das Licht einfällt, desto
        // weiter wandert der Schatten seitlich aus dem Bild.
        float lightDist = Math.max(9f, camDistance * 1.9f);
        Vec3 keyPos = new Vec3(-0.38f, 0.55f, 1f).normalize().scale(lightDist);
        Vec3 fillPos = new Vec3(0.72f, -0.30f, 0.90f).normalize().scale(lightDist);
        List<PointLight> lights = new ArrayList<PointLight>(2);
        // Die Lichtfarben sind nur ein Hauch Theme-Farbe auf Weiß. Voll gesättigt
        // multiplizieren sie die Materialfarbe weg: unter reinem Türkis wird der
        // weinrote Strang schwarz — und genau die Unterscheidbarkeit der beiden
        // Stränge ist der Sinn der Komponente.
        Color keyColor = FColors.blend(Color.WHITE, theme.getPrimary(), 0.34f);
        Color fillColor = FColors.blend(Color.WHITE, theme.getAccent(), 0.34f);
        // Fast ohne Abstandsdämpfung: die Szene hat feste Größe, eine physikalische
        // 1/d²-Dämpfung erzeugte nur einen hellen Fleck in der Wandmitte.
        lights.add(new PointLight(keyPos, keyColor, keyLightIntensity, 1f, 0.008f, 0f));
        lights.add(new PointLight(fillPos, fillColor, fillLightIntensity, 1f, 0.008f, 0f));

        // Schattenwurf: nur das Key-Light wirft. Ein zweiter Depth-Pass für das
        // Fill-Light würde die Kosten verdoppeln und im Ergebnis nur einen
        // zweiten, konkurrierenden Schattensatz auf der Wand erzeugen.
        List<ShadowMap> shadowMaps = null;
        if (showShadow && showBackWall && !markers.isEmpty()) {
            List<SceneNode> casters = new ArrayList<SceneNode>(markers.size() + rungs.size());
            for (int i = 0; i < markers.size(); i++) {
                casters.add(new SceneNode(marker, markers.get(i).model));
            }
            for (int i = 0; i < rungs.size(); i++) {
                casters.add(new SceneNode(rung, rungs.get(i).model));
            }
            float coverage = sceneCoverageRadius();
            float fov = (float) (2.0 * Math.asin(Math.min(0.98, coverage / lightDist)) + Math.toRadians(6));
            Mat4 lightView = Mat4.lookAt(keyPos, Vec3.ZERO, new Vec3(0, 1, 0));
            Mat4 lightProj = Mat4.perspective(fov, 1f, Math.max(0.5f, lightDist - coverage * 2f),
                    lightDist + wallDistance + coverage * 2f);
            shadowMaps = Arrays.asList(
                    ShadowMap.render(casters, lightView, lightProj, shadowMapSize, shadowMapSize));
        }

        Color ambient = FColors.lighten(theme.getBackground(), 0.10f);
        int triangles = 0;

        if (showBackWall) {
            Mesh wall = ensureWallMesh();
            PhongMaterial wallMat = PhongMaterial.matte(effectiveWallColor());
            // Die Wand ist selbst kein Schattenwerfer, aber Schattenempfänger —
            // deshalb bekommt sie als einzige Fläche die ShadowMaps mitgegeben.
            PhongShader wallShader = new PhongShader(wallMat, cameraPos, lights, shadowMaps,
                    ambient, ambientIntensity * 1.15f);
            Rasterizer.render(wall, wallModel(), view, projection, image, zBuffer, wallShader);
            triangles += wall.triangleCount();
        }

        for (int i = 0; i < rungs.size(); i++) {
            Rung r = rungs.get(i);
            PhongShader shader = new PhongShader(
                    new PhongMaterial(r.color, FColors.lighten(r.color, 0.7f),
                            0.75f, 0.75f, 0.25f, 44f),
                    cameraPos, lights, ambient, ambientIntensity);
            Rasterizer.render(rung, r.model, view, projection, image, zBuffer, shader);
            triangles += rung.triangleCount();
        }

        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            // diffuseK bewusst unter 1: zwei Lichter mit Intensität > 1 addieren
            // sich sonst über den Weißpunkt und die Marker brennen zu weißen
            // Scheiben aus — die Wertkodierung über Farbe wäre damit weg.
            PhongShader shader = new PhongShader(
                    new PhongMaterial(m.color, new Color(0xE6F6F4),
                            0.75f, 0.80f, 0.45f, 96f),
                    cameraPos, lights, ambient, ambientIntensity);
            Rasterizer.render(marker, m.model, view, projection, image, zBuffer, shader);
            triangles += marker.triangleCount();
        }

        this.frame = image;
        this.dirty = false;

        projectMarkers(cw, ch);

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        fireHelixRendered(triangles, millis);
    }

    // ------------------------------------------------------------ Szenenaufbau

    /** Ein Marker (halbe Sprosse) in Weltkoordinaten plus Bildschirm-Projektion. */
    private static final class Marker {
        int index;
        FHelixStrand strand;
        FHelixPair pair;
        Vec3 world;
        Mat4 model;
        float worldRadius;
        Color color;
        float norm;
        float screenX, screenY, screenRadius, depth;
        boolean onScreen;
    }

    /** Eine halbe Sprosse: von einem Strang bis zur Drehachse. */
    private static final class Rung {
        Mat4 model;
        Color color;
    }

    /**
     * Baut alle sichtbaren Marker und Sprossen auf.
     *
     * <p>Gerendert wird nur das Sichtfenster: Paare, deren Höhe weit außerhalb
     * des Bildausschnitts liegt, werden vor dem Rasterisieren verworfen. Genau
     * das macht beliebig lange Datenreihen bezahlbar &mdash; die Kosten hängen
     * an der Fenstergröße, nicht an der Reihenlänge.</p>
     */
    private void buildScene() {
        markers.clear();
        rungs.clear();

        int n = model.getPairCount();
        if (n == 0) {
            return;
        }
        double min = model.getMinValue();
        double max = model.getMaxValue();
        double span = (max - min) > 1e-9 ? (max - min) : 1.0;

        float halfH = viewHalfHeight() * CULL_MARGIN;
        int first = (int) Math.floor(scrollPosition - halfH / Math.max(riseStep, 1e-4f)) - 1;
        int last = (int) Math.ceil(scrollPosition + halfH / Math.max(riseStep, 1e-4f)) + 1;
        first = Math.max(0, first);
        last = Math.min(n - 1, last);

        float twist = (float) Math.toRadians(twistStep);
        float halfPi = (float) (Math.PI / 2);

        for (int i = first; i <= last; i++) {
            FHelixPair pair = model.getPair(i);
            float y = (float) ((i - scrollPosition) * riseStep);
            float theta = twist * i + rotation;

            addStrand(pair, i, FHelixStrand.A, theta, y, min, span);
            addStrand(pair, i, FHelixStrand.B, theta + (float) Math.PI, y, min, span);

            // Sprosse als zwei Hälften in den jeweiligen Strangfarben — das
            // liest sich wie eine Basenpaarung und macht die Zuordnung
            // Strang <-> Wert auch bei Rückansicht eindeutig.
            Color ca = (rungColor != null) ? rungColor : rungTint(FHelixStrand.A);
            Color cb = (rungColor != null) ? rungColor : rungTint(FHelixStrand.B);
            rungs.add(halfRung(theta, y, halfPi, ca));
            rungs.add(halfRung(theta + (float) Math.PI, y, halfPi, cb));
        }
    }

    private void addStrand(FHelixPair pair, int index, FHelixStrand strand,
                            float theta, float y, double min, double span) {
        double value = pair.getValue(strand);
        float norm = clamp((float) ((value - min) / span), 0f, 1f);

        float radius = valueEncoding.encodesSize()
                ? markerMinRadius + (markerMaxRadius - markerMinRadius) * norm
                : (markerMinRadius + markerMaxRadius) * 0.5f;

        Vec3 world = new Vec3(helixRadius * (float) Math.cos(theta), y,
                              helixRadius * (float) Math.sin(theta));

        Marker m = new Marker();
        m.index = index;
        m.strand = strand;
        m.pair = pair;
        m.world = world;
        m.worldRadius = radius;
        m.norm = norm;
        m.color = markerColor(pair, strand, norm);
        m.model = Mat4.translation(world.x, world.y, world.z)
                .multiply(Mat4.rotationY(-theta))
                .multiply(Mat4.scale(radius, radius, radius));
        markers.add(m);
    }

    /**
     * Halbe Sprosse vom Strang bei {@code theta} bis zur Drehachse.
     *
     * <p>Das Zylinder-Mesh liegt entlang&nbsp;Y. {@code rotationZ(-90°)} kippt
     * es auf&nbsp;+X, {@code rotationY(-theta)} dreht es in die Strangrichtung.
     * Die Skalierung ist absichtlich nur entlang der Zylinderachse
     * ungleichförmig &mdash; für einen Zylinder bleiben die Normalen dabei
     * korrekt, was bei einer allgemeinen ungleichförmigen Skalierung nicht der
     * Fall wäre (die Rasterizer-Normalmatrix ist die reine obere 3&times;3).</p>
     */
    private Rung halfRung(float theta, float y, float halfPi, Color color) {
        float mx = helixRadius * 0.5f * (float) Math.cos(theta);
        float mz = helixRadius * 0.5f * (float) Math.sin(theta);
        Rung r = new Rung();
        r.color = color;
        r.model = Mat4.translation(mx, y, mz)
                .multiply(Mat4.rotationY(-theta))
                .multiply(Mat4.rotationZ(-halfPi))
                .multiply(Mat4.scale(rungRadius, helixRadius, rungRadius));
        return r;
    }

    // ------------------------------------------------------------ Meshes

    private Mesh ensureMarkerMesh() {
        if (markerMesh == null) {
            switch (markerShape) {
                case CUBE:
                    markerMesh = MeshFactory.cube(1.7f);
                    break;
                case TORUS:
                    markerMesh = MeshFactory.torus(0.78f, 0.34f,
                            Math.max(8, markerSlices), Math.max(6, markerStacks));
                    break;
                case SPHERE:
                default:
                    markerMesh = MeshFactory.sphere(1f, markerStacks, markerSlices);
                    break;
            }
        }
        return markerMesh;
    }

    private Mesh ensureRungMesh() {
        if (rungMesh == null) {
            // Einheitszylinder: Radius und Länge kommen ausschließlich aus der
            // Model-Matrix, damit rungRadius ohne Mesh-Neubau änderbar bleibt.
            rungMesh = MeshFactory.cylinder(1f, 1f, rungSegments, true);
        }
        return rungMesh;
    }

    private Mesh ensureWallMesh() {
        float w = Math.max(4f, helixRadius * 4f + viewHalfHeight() * 2.2f);
        float h = Math.max(4f, viewHalfHeight() * 4f);
        if (wallMesh == null || Math.abs(w - wallMeshW) > 0.01f || Math.abs(h - wallMeshH) > 0.01f) {
            wallMesh = MeshFactory.plane(w, h);
            wallMeshW = w;
            wallMeshH = h;
        }
        return wallMesh;
    }

    /**
     * {@link MeshFactory#plane} liegt in der XZ-Ebene mit Normale +Y;
     * {@code rotationX(90°)} stellt sie senkrecht auf und dreht die Normale
     * auf +Z, also der Kamera entgegen.
     */
    private Mat4 wallModel() {
        return Mat4.translation(0, 0, -wallDistance)
                .multiply(Mat4.rotationX((float) (Math.PI / 2)));
    }

    /** Halbe sichtbare Welthöhe in der Ebene z = 0. */
    private float viewHalfHeight() {
        return (float) (getEffectiveDistance() * Math.tan(Math.toRadians(FOV_Y_DEG) / 2.0));
    }

    /** Radius einer Kugel um den Ursprung, die alle Schattenwerfer umschließt. */
    private float sceneCoverageRadius() {
        float halfH = viewHalfHeight() * CULL_MARGIN + markerMaxRadius;
        float r = helixRadius + markerMaxRadius;
        return (float) Math.sqrt(halfH * halfH + r * r);
    }

    private void adjustAdaptiveScale(long millis) {
        if (millis > RENDER_BUDGET_MS * 1.6f) {
            adaptiveScale = Math.max(0.35f, adaptiveScale * 0.88f);
        } else if (millis < RENDER_BUDGET_MS * 0.55f && adaptiveScale < 1f) {
            adaptiveScale = Math.min(1f, adaptiveScale * 1.06f);
        }
    }

    // ------------------------------------------------------------ Projektion

    private void projectMarkers(int cw, int ch) {
        if (cw <= 0 || ch <= 0) {
            return;
        }
        float focal = (float) (ch * 0.5 / Math.tan(Math.toRadians(FOV_Y_DEG) / 2.0));
        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            Vec3 viewPos = lastView.transform(m.world, 1f).toVec3PerspectiveDivide();
            Vec4 clip = lastProjection.transform(viewPos, 1f);
            if (clip.w <= 1e-5f) {
                m.onScreen = false;
                continue;
            }
            Vec3 ndc = clip.toVec3PerspectiveDivide();
            m.screenX = (ndc.x * 0.5f + 0.5f) * cw;
            m.screenY = (1f - (ndc.y * 0.5f + 0.5f)) * ch;
            m.depth = -viewPos.z;
            m.screenRadius = (m.depth > 1e-4f) ? (m.worldRadius * focal / m.depth) : 0f;
            m.onScreen = m.screenX > -80 && m.screenX < cw + 80
                    && m.screenY > -80 && m.screenY < ch + 80;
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

            if (isOpaque()) {
                g2.setColor(FTheme.getInstance().getBackground());
                g2.fillRect(0, 0, w, h);
            }
            if (showAxis) {
                paintAxis(g2, w, h);
            }
            if (frame != null) {
                g2.drawImage(frame, 0, 0, w, h, null);
            }
            if (glowIntensity > 0.01f) {
                paintGlow(g2);
            }
            if (showLabels) {
                paintLabels(g2, w, h);
            }
            if (showTooltip && hoverIndex >= 0 && hoverProgress > 0.02f) {
                paintTooltip(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintAxis(Graphics2D g2, int w, int h) {
        Color c = FColors.withAlpha(FTheme.getInstance().getPrimary(), 40);
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setStroke(new BasicStroke(1.4f));
            gg.setColor(c);
            gg.drawLine(w / 2, 0, w / 2, h);
        } finally {
            gg.dispose();
        }
    }

    /**
     * Additives Leuchten auf die bereits rasterisierten Marker.
     *
     * <p>Bewusst als 2D-Nachbearbeitung und nicht im Shader: ein Glow im
     * Phong-Pass würde vom Z-Buffer beschnitten und wäre an verdeckten Markern
     * hart abgeschnitten statt weich verdeckt.</p>
     */
    private void paintGlow(Graphics2D g2) {
        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            if (!m.onScreen || m.screenRadius < 0.5f) {
                continue;
            }
            boolean hot = (m.index == hoverIndex && m.strand == hoverStrand);
            float glow = m.screenRadius * (hot ? 2.6f : 1.75f) * clamp(glowIntensity, 0.05f, 3f);
            if (glow < 1f) {
                continue;
            }
            int alpha = Math.round(clamp((hot ? 110 : 44) * glowIntensity, 0, 200));
            Graphics2D gg = (Graphics2D) g2.create();
            try {
                gg.setPaint(new RadialGradientPaint(
                        new Point2D.Float(m.screenX, m.screenY), glow,
                        new float[] { 0f, 0.42f, 1f },
                        new Color[] {
                                FColors.withAlpha(m.color, alpha),
                                FColors.withAlpha(m.color, Math.round(alpha * 0.34f)),
                                FColors.withAlpha(m.color, 0) }));
                gg.fill(new Ellipse2D.Float(m.screenX - glow, m.screenY - glow, glow * 2, glow * 2));
            } finally {
                gg.dispose();
            }
        }
    }

    private void paintLabels(Graphics2D g2, int w, int h) {
        FTheme theme = FTheme.getInstance();
        Font font = theme.getFont(FFontRole.CAPTION);
        FontMetrics fm = g2.getFontMetrics(font);
        float centerY = h / 2f;

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setFont(font);
            for (int i = 0; i < markers.size(); i++) {
                Marker m = markers.get(i);
                // Nur ein Label je Paar — Strang A trägt es.
                if (m.strand != FHelixStrand.A || !m.onScreen) {
                    continue;
                }
                String label = m.pair.getLabel();
                if (label == null || label.isEmpty()) {
                    continue;
                }
                // Zur Bildmitte hin einblenden: am Rand würden die Labels sonst
                // mit den nachrückenden Paaren übereinanderlaufen.
                float fade = clamp(1f - Math.abs(m.screenY - centerY) / (h * 0.45f), 0f, 1f);
                if (fade < 0.05f) {
                    continue;
                }
                gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade * 0.9f));
                gg.setColor(theme.getTextMuted());
                int tx = w - 8 - fm.stringWidth(label);
                gg.drawString(label, Math.max(4, tx), Math.round(m.screenY + fm.getAscent() * 0.36f));
            }
        } finally {
            gg.dispose();
        }
    }

    // ------------------------------------------------------------ Glas-Popup

    private void paintTooltip(Graphics2D g2, int w, int h) {
        Marker hot = findMarker(hoverIndex, hoverStrand);
        if (hot == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FHelixPair pair = hot.pair;
        String unit = model.getValueUnit();
        String suffix = (unit != null && !unit.isEmpty()) ? " " + unit : "";

        String title = pair.displayName();
        String lineA = name(FHelixStrand.A) + ": " + VALUE_FORMAT.format(pair.getValueA()) + suffix;
        String lineB = name(FHelixStrand.B) + ": " + VALUE_FORMAT.format(pair.getValueB()) + suffix;
        String lineD = "Δ " + VALUE_FORMAT.format(pair.getDelta()) + suffix
                + "  (" + PERCENT_FORMAT.format(pair.getRelativeDelta()) + ")";

        Font titleFont = theme.getFont(FFontRole.LABEL).deriveFont(Font.BOLD);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);
        FontMetrics fmT = g2.getFontMetrics(titleFont);
        FontMetrics fmB = g2.getFontMetrics(bodyFont);

        int padX = 12;
        int padY = 9;
        int gap = 3;
        int tw = Math.max(fmT.stringWidth(title), Math.max(fmB.stringWidth(lineA),
                 Math.max(fmB.stringWidth(lineB), fmB.stringWidth(lineD))));
        int boxW = tw + padX * 2 + 6;
        int boxH = padY * 2 + fmT.getHeight() + gap + fmB.getHeight() * 3;

        float ax = hot.screenX + 16;
        float ay = hot.screenY - boxH - 10;
        if (ax + boxW > w - 6) ax = hot.screenX - boxW - 16;
        if (ax < 6) ax = 6;
        if (ay < 6) ay = Math.min(h - boxH - 6f, hot.screenY + 16);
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
            // Dunkler Grundkörper: der Glaskörper des Themes ist hell und nur als
            // dünner Schleier gedacht — allein deckend gemalt frisst er den Textkontrast.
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
            gg.setColor(readableOn(effectiveStrandColor(FHelixStrand.A), theme.getBackground()));
            gg.drawString(lineA, tx, ty);

            ty += fmB.getHeight();
            gg.setColor(readableOn(effectiveStrandColor(FHelixStrand.B), theme.getBackground()));
            gg.drawString(lineB, tx, ty);

            ty += fmB.getHeight();
            gg.setColor(theme.getTextMuted());
            gg.drawString(lineD, tx, ty);
        } finally {
            gg.dispose();
        }
    }

    private String name(FHelixStrand strand) {
        String s = model.getSeriesName(strand);
        return (s != null && !s.isEmpty()) ? s : strand.name();
    }

    // ============================================================== Maus

    private void installMouse() {
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                requestFocusInWindow();
                if (SwingUtilities.isLeftMouseButton(e)) {
                    dragStart = new Point2D.Float(e.getX(), e.getY());
                    dragRotation = rotation;
                    dragScroll = scrollTarget;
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
                    Marker m = pick(e.getX(), e.getY());
                    if (m != null) {
                        firePairSelected(m.index, m.pair, m.strand);
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!interactive || dragStart == null) {
                    return;
                }
                float dx = e.getX() - dragStart.x;
                float dy = e.getY() - dragStart.y;
                rotation = dragRotation + dx * (float) Math.toRadians(0.45);
                // Vertikales Ziehen scrollt entlang der Achse: die Pixel-Distanz
                // wird über riseStep in Index-Schritte umgerechnet, damit sich das
                // Ziehen unabhängig von Zoom und Ganghöhe gleich anfühlt.
                double perPixel = (2.0 * viewHalfHeight()) / Math.max(1, getHeight())
                        / Math.max(riseStep, 1e-4f);
                setScrollPosition(dragScroll + dy * perPixel);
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
                if (e.isControlDown()) {
                    setDistance(distance * (float) Math.pow(1.12, e.getPreciseWheelRotation()));
                } else {
                    // Standard ist das Scrollen entlang der Helix-Achse — der
                    // eigentliche Zweck der Komponente bei langen Datenreihen.
                    setScrollPosition(scrollTarget + e.getPreciseWheelRotation() * 1.5);
                }
            }
        });
    }

    private void updateHover() {
        Marker m = (mouseX >= 0) ? pick(mouseX, mouseY) : null;
        int idx = (m != null) ? m.index : -1;
        FHelixStrand strand = (m != null) ? m.strand : null;
        if (idx != hoverIndex || strand != hoverStrand) {
            hoverIndex = idx;
            hoverStrand = strand;
            firePairHovered(idx, (m != null) ? m.pair : null, strand);
            repaint();
        }
    }

    /** Vorderster Marker unter {@code (x, y)} oder {@code null}. */
    private Marker pick(int x, int y) {
        Marker best = null;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            if (!m.onScreen) {
                continue;
            }
            float hit = Math.max(6f, m.screenRadius * 1.15f);
            float dx = x - m.screenX;
            float dy = y - m.screenY;
            if (dx * dx + dy * dy <= hit * hit && m.depth < bestDepth) {
                bestDepth = m.depth;
                best = m;
            }
        }
        return best;
    }

    /** Index und Strang des Markers unter {@code (x, y)}; {@code null} = kein Treffer. */
    public Object[] pickMarker(int x, int y) {
        Marker m = pick(x, y);
        return (m == null) ? null : new Object[] { Integer.valueOf(m.index), m.strand, m.pair };
    }

    private Marker findMarker(int index, FHelixStrand strand) {
        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            if (m.index == index && m.strand == strand) {
                return m;
            }
        }
        return null;
    }

    // ============================================================== Farben

    /** Grundfarbe eines Strangs (ohne Wertkodierung). */
    public Color effectiveStrandColor(FHelixStrand strand) {
        if (strand == FHelixStrand.B) {
            return (strandColorB != null) ? strandColorB : FTheme.getInstance().getAccent();
        }
        return (strandColorA != null) ? strandColorA : FTheme.getInstance().getPrimary();
    }

    /** Farbe eines Markers inklusive Wertkodierung und individueller Paar-Farbe. */
    public Color markerColor(FHelixPair pair, FHelixStrand strand, float norm) {
        Color own = (pair != null) ? pair.getColor(strand) : null;
        if (own != null) {
            return own;
        }
        Color base = effectiveStrandColor(strand);
        if (!valueEncoding.encodesColor()) {
            return base;
        }
        Color hi = (highValueColor != null) ? highValueColor : FColors.lighten(base, 0.62f);
        return FColors.blend(base, hi, clamp(norm, 0f, 1f));
    }

    private Color rungTint(FHelixStrand strand) {
        // Sprossen sollen die Marker nicht überstrahlen: gedämpft und leicht
        // zur Hintergrundfarbe hin gezogen.
        return FColors.blend(effectiveStrandColor(strand),
                FTheme.getInstance().getBackground(), 0.42f);
    }

    private Color effectiveWallColor() {
        if (backWallColor != null) {
            return backWallColor;
        }
        FTheme t = FTheme.getInstance();
        // Etwas heller als der Hintergrund, sonst ist der Schatten darauf nicht
        // zu sehen — eine schwarze Wand kann nicht dunkler werden. Aber deutlich
        // dunkler als die Marker, damit sie die Helix nicht überstrahlt.
        return FColors.darken(FColors.blend(t.getBackground(), t.getSurface(), 0.45f), 0.10f);
    }

    /** Hellt {@code c} so weit auf, dass Text darauf auf {@code bg} lesbar bleibt. */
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

    private void fireHelixRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).helixRendered(tris, millis);
        }
    }

    private void firePairSelected(int index, FHelixPair pair, FHelixStrand strand) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).pairSelected(index, pair, strand);
        }
    }

    private void firePairHovered(int index, FHelixPair pair, FHelixStrand strand) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).pairHovered(index, pair, strand);
        }
    }

    private void fireScrollChanged() {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).scrollChanged(scrollPosition);
        }
    }

    // ============================================================== intern

    private void clampScroll() {
        int n = model.getPairCount();
        double max = Math.max(0, n - 1);
        if (scrollTarget < 0) scrollTarget = 0;
        if (scrollTarget > max) scrollTarget = max;
        if (scrollPosition < 0) scrollPosition = 0;
        if (scrollPosition > max) scrollPosition = max;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
