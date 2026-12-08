package com.dan.fglobechart;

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
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;
import com.dan.rayphong.texture.Texture;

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
import java.util.Comparator;
import java.util.List;

/**
 * <b>FGlobeChart</b> &mdash; beleuchteter Daten-Globus im F-Stil.
 *
 * <p>Eine Phong-geschattete Erdkugel wird per Software-Rasterizer
 * ({@link com.dan.rayphong}) gerendert und von zwei Punktlichtern beleuchtet
 * (türkis als Key-Light, weinrot als Fill-Light &mdash; die Farben stammen aus
 * {@link FTheme#getPrimary()} / {@link FTheme#getAccent()}). Die Landmassen
 * kommen aus eingebetteten Küstenlinien ({@link FCoastlineData}) und werden zu
 * einer äquirektangularen Diffusetextur gebacken &mdash; kein einziges
 * Bild-Asset nötig.</p>
 *
 * <p>Datenpunkte aus dem {@link FGlobeChartModel} erscheinen als leuchtende
 * Pins an ihren Geo-Koordinaten. Pins auf der Rückseite werden per
 * Normalen-Test ausgeblendet, verbleibende Pins von hinten nach vorne
 * gezeichnet, sodass die Tiefenstaffelung stimmt. Hover zeigt ein auf die
 * Canvas gemaltes Glas-Popup (kein {@code JWindow}).</p>
 *
 * <p><b>Bedienung:</b> Ziehen dreht den Globus (horizontal = Polachse,
 * vertikal = Neigung), Mausrad zoomt, Klick auf einen Pin feuert
 * {@link FGlobeChartListener#pointSelected}.</p>
 *
 * <p><b>Performance:</b> Es läuft genau ein 16&nbsp;ms-{@link Timer}. Der
 * 3D-Durchlauf passiert nur, wenn sich etwas geändert hat, und die interne
 * Renderauflösung regelt sich adaptiv auf ein Zeitbudget ein
 * ({@link #setRenderScale(float)} setzt die Obergrenze).</p>
 *
 * @author com.dan
 */
public class FGlobeChart extends JComponent {

    private static final long serialVersionUID = 1L;

    /** Radius der Erdkugel in Weltkoordinaten. */
    public static final float GLOBE_RADIUS = 1f;

    private static final float FOV_Y_DEG = 42f;
    private static final float NEAR = 0.05f;
    private static final float FAR = 100f;
    private static final float MIN_DISTANCE = 1.45f;
    private static final float MAX_DISTANCE = 9f;
    private static final float MAX_PITCH = (float) Math.toRadians(85);
    private static final int TICK_MS = 16;
    private static final float RENDER_BUDGET_MS = 17f;

    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("#,##0.##");

    // ------------------------------------------------------------ Daten

    private FGlobeChartModel model = new DefaultFGlobeChartModel();

    // ------------------------------------------------------------ Kamera / Rotation

    private float yaw = (float) Math.toRadians(20);
    private float pitch = (float) Math.toRadians(18);
    private float distance = 3.2f;
    private boolean autoRotate = true;
    private float autoRotateSpeed = 9f;   // Grad pro Sekunde

    // ------------------------------------------------------------ Aussehen

    private Color oceanColor;
    private Color landColor;
    private Color coastColor;
    private Color graticuleColor;
    private int graticuleStep = 15;
    private boolean showGraticule = true;
    private boolean showAtmosphere = true;
    private float ambientIntensity = 0.30f;
    private float keyLightIntensity = 1.7f;
    private float fillLightIntensity = 1.1f;
    private float glowIntensity = 1f;
    private int textureWidth = 1024;

    // ------------------------------------------------------------ Marker

    private FGlobeMarkerShape markerShape = FGlobeMarkerShape.PIN;
    private float pinHeight = 0.22f;
    private float pinBaseSize = 5.2f;
    private Color lowColor;
    private Color highColor;
    private boolean showTooltip = true;
    private boolean interactive = true;

    // ------------------------------------------------------------ Render-Zustand

    private int sphereStacks = 36;
    private int sphereSlices = 54;
    private float renderScale = 1f;
    private float adaptiveScale = 1f;

    private transient Mesh sphereMesh;
    private transient Texture earthTexture;
    private transient BufferedImage frame;
    private transient float[] zBuffer;
    private transient int zBufferW;
    private transient int zBufferH;
    private transient boolean dirty = true;
    private transient String textureKey;

    private transient Mat4 lastModel = Mat4.identity();
    private transient Mat4 lastView = Mat4.identity();
    private transient Mat4 lastProjection = Mat4.identity();
    private transient Vec3 lastCameraPos = new Vec3(0, 0, 3.2f);
    private transient float lastGlobePixelRadius;

    private final transient List<Marker> markers = new ArrayList<Marker>();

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
    private transient float pulsePhase;

    private final transient List<FGlobeChartListener> listeners = new ArrayList<FGlobeChartListener>();

    private final transient PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            markDirty();
        }
    };

    private final transient FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            textureKey = null;   // Farben stammen aus dem Theme -> Textur neu backen
            markDirty();
        }
    };

    // ============================================================== Konstruktor

    /** Erzeugt einen Globus mit leerem Model und Theme-Farben. */
    public FGlobeChart() {
        setOpaque(false);
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
        return new Dimension(360, 360);
    }

    // ============================================================== Properties

    public FGlobeChartModel getModel() {
        return model;
    }

    /** Setzt das Datenmodell. {@code null} installiert ein leeres Default-Model. */
    public void setModel(FGlobeChartModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = (model != null) ? model : new DefaultFGlobeChartModel();
        this.model.addPropertyChangeListener(modelListener);
        hoverIndex = -1;
        markDirty();
    }

    public boolean isAutoRotate() { return autoRotate; }

    /** Dreht den Globus fortlaufend um die Polachse. */
    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        markDirty();
    }

    public float getAutoRotateSpeed() { return autoRotateSpeed; }

    /** Drehgeschwindigkeit der Auto-Rotation in Grad pro Sekunde. */
    public void setAutoRotateSpeed(float degreesPerSecond) {
        this.autoRotateSpeed = degreesPerSecond;
    }

    public float getYaw() { return (float) Math.toDegrees(yaw); }

    /** Drehung um die Polachse in Grad. */
    public void setYaw(float degrees) {
        this.yaw = (float) Math.toRadians(degrees);
        markDirty();
    }

    public float getPitch() { return (float) Math.toDegrees(pitch); }

    /** Neigung der Polachse in Grad, geklemmt auf -85..85. */
    public void setPitch(float degrees) {
        this.pitch = clamp((float) Math.toRadians(degrees), -MAX_PITCH, MAX_PITCH);
        markDirty();
    }

    public float getDistance() { return distance; }

    /** Kameraabstand zum Erdmittelpunkt (Kugelradius = 1), geklemmt auf 1.45..9. */
    public void setDistance(float distance) {
        this.distance = clamp(distance, MIN_DISTANCE, MAX_DISTANCE);
        markDirty();
    }

    public Color getOceanColor() { return oceanColor; }

    /** Ozeanfarbe; {@code null} = aus dem Theme ableiten. */
    public void setOceanColor(Color c) {
        this.oceanColor = c;
        textureKey = null;
        markDirty();
    }

    public Color getLandColor() { return landColor; }

    /** Landfarbe; {@code null} = aus dem Theme ableiten. */
    public void setLandColor(Color c) {
        this.landColor = c;
        textureKey = null;
        markDirty();
    }

    public Color getCoastColor() { return coastColor; }

    /** Küstenlinienfarbe; {@code null} = aus dem Theme ableiten. */
    public void setCoastColor(Color c) {
        this.coastColor = c;
        textureKey = null;
        markDirty();
    }

    public Color getGraticuleColor() { return graticuleColor; }

    /** Gitternetzfarbe; {@code null} = aus dem Theme ableiten. */
    public void setGraticuleColor(Color c) {
        this.graticuleColor = c;
        textureKey = null;
        markDirty();
    }

    public boolean isShowGraticule() { return showGraticule; }

    /** Blendet das Lat/Lon-Gitternetz auf der Kugel ein oder aus. */
    public void setShowGraticule(boolean b) {
        this.showGraticule = b;
        textureKey = null;
        markDirty();
    }

    public int getGraticuleStep() { return graticuleStep; }

    /** Gitterabstand in Grad (typ. 10, 15 oder 30). */
    public void setGraticuleStep(int degrees) {
        this.graticuleStep = Math.max(1, degrees);
        textureKey = null;
        markDirty();
    }

    public boolean isShowAtmosphere() { return showAtmosphere; }

    /** Weicher Lichtsaum um die Kugelsilhouette. */
    public void setShowAtmosphere(boolean b) {
        this.showAtmosphere = b;
        repaint();
    }

    public float getAmbientIntensity() { return ambientIntensity; }

    /** Grundhelligkeit der unbeleuchteten Seite, 0..1. */
    public void setAmbientIntensity(float v) {
        this.ambientIntensity = clamp(v, 0f, 1f);
        markDirty();
    }

    public float getKeyLightIntensity() { return keyLightIntensity; }

    /** Stärke des türkisen Key-Lights (links oben vorne), 0..4. */
    public void setKeyLightIntensity(float v) {
        this.keyLightIntensity = clamp(v, 0f, 4f);
        markDirty();
    }

    public float getFillLightIntensity() { return fillLightIntensity; }

    /** Stärke des weinroten Fill-Lights (rechts unten hinten), 0..4. */
    public void setFillLightIntensity(float v) {
        this.fillLightIntensity = clamp(v, 0f, 4f);
        markDirty();
    }

    public float getGlowIntensity() { return glowIntensity; }

    /** Skaliert das Leuchten der Pins und der Atmosphäre, 0..3. */
    public void setGlowIntensity(float v) {
        this.glowIntensity = clamp(v, 0f, 3f);
        repaint();
    }

    public int getTextureWidth() { return textureWidth; }

    /** Breite der gebackenen Erdtextur (Höhe = Breite/2), 256..4096. */
    public void setTextureWidth(int px) {
        this.textureWidth = Math.max(256, Math.min(4096, px));
        textureKey = null;
        markDirty();
    }

    public FGlobeMarkerShape getMarkerShape() { return markerShape; }

    /** Darstellungsform der Datenpunkte. */
    public void setMarkerShape(FGlobeMarkerShape shape) {
        this.markerShape = (shape != null) ? shape : FGlobeMarkerShape.PIN;
        repaint();
    }

    public float getPinHeight() { return pinHeight; }

    /** Maximale Pin-Höhe als Vielfaches des Kugelradius. */
    public void setPinHeight(float v) {
        this.pinHeight = clamp(v, 0f, 1.5f);
        repaint();
    }

    public float getPinBaseSize() { return pinBaseSize; }

    /** Basisradius des Pin-Kopfs in Pixeln (vor Wert- und Zoom-Skalierung). */
    public void setPinBaseSize(float px) {
        this.pinBaseSize = Math.max(0.5f, px);
        repaint();
    }

    public Color getLowColor() { return lowColor; }

    /** Farbe für den kleinsten Messwert; {@code null} = Theme-Primärfarbe. */
    public void setLowColor(Color c) {
        this.lowColor = c;
        repaint();
    }

    public Color getHighColor() { return highColor; }

    /** Farbe für den größten Messwert; {@code null} = Theme-Akzentfarbe. */
    public void setHighColor(Color c) {
        this.highColor = c;
        repaint();
    }

    public boolean isShowTooltip() { return showTooltip; }

    /** Glas-Popup beim Überfahren eines Pins. */
    public void setShowTooltip(boolean b) {
        this.showTooltip = b;
        repaint();
    }

    public boolean isInteractive() { return interactive; }

    /** Schaltet Drehen, Zoomen und Pin-Auswahl per Maus ab. */
    public void setInteractive(boolean b) {
        this.interactive = b;
        setCursor(Cursor.getPredefinedCursor(b ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    public int getSphereStacks() { return sphereStacks; }

    /** Meridian-Unterteilungen der Kugel (Detail vs. Rechenzeit), 8..128. */
    public void setSphereStacks(int stacks) {
        this.sphereStacks = Math.max(8, Math.min(128, stacks));
        sphereMesh = null;
        markDirty();
    }

    public int getSphereSlices() { return sphereSlices; }

    /** Breitenkreis-Unterteilungen der Kugel, 8..192. */
    public void setSphereSlices(int slices) {
        this.sphereSlices = Math.max(8, Math.min(192, slices));
        sphereMesh = null;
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

    /** Setzt Rotation und Zoom so, dass die angegebene Koordinate zur Kamera zeigt. */
    public void lookAt(double latDeg, double lonDeg) {
        // Mat4.rotationY(a) dreht einen Punkt von theta nach theta - a (die Matrizen
        // werden spaltenweise angewandt). Damit der Zielpunkt bei +Z landet, also
        // theta' = pi/2 gilt, muss yaw = theta - pi/2 sein; die Neigung entspricht
        // direkt dem Breitengrad. Beides ist per Testfall gegen die Modell-Matrix
        // rotationX(pitch) * rotationY(yaw) verifiziert.
        yaw = (float) (FGeoUtil.toU(lonDeg) * 2.0 * Math.PI - Math.PI / 2.0);
        pitch = clamp((float) Math.toRadians(FGeoUtil.clampLat(latDeg)), -MAX_PITCH, MAX_PITCH);
        markDirty();
    }

    /** Index des Pins unter dem Mauszeiger oder -1. */
    public int getHoveredIndex() {
        return hoverIndex;
    }

    public void addFGlobeChartListener(FGlobeChartListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeFGlobeChartListener(FGlobeChartListener l) {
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
            yaw += (float) Math.toRadians(autoRotateSpeed) * dt;
            if (yaw > Math.PI * 2) {
                yaw -= (float) (Math.PI * 2);
            }
            dirty = true;
        }

        float target = (hoverIndex >= 0) ? 1f : 0f;
        if (Math.abs(target - hoverProgress) > 0.004f) {
            hoverProgress += (target - hoverProgress) * 0.25f;
        } else {
            hoverProgress = target;
        }

        pulsePhase += dt * 2.2f;
        if (pulsePhase > Math.PI * 2) {
            pulsePhase -= (float) (Math.PI * 2);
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

        // Mesh- und Texturaufbau bewusst VOR der Zeitmessung: das einmalige Backen
        // der Erdtextur kostet dreistellige Millisekunden und würde die adaptive
        // Auflösungsregelung sonst dauerhaft nach unten ziehen.
        Mesh mesh = ensureMesh();
        Texture tex = ensureTexture();

        long t0 = System.nanoTime();

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        if (zBuffer == null || zBufferW != rw || zBufferH != rh) {
            zBuffer = new float[rw * rh];
            zBufferW = rw;
            zBufferH = rh;
        }
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);

        Mat4 modelMat = Mat4.rotationX(pitch).multiply(Mat4.rotationY(yaw));
        Vec3 cameraPos = new Vec3(0, 0, distance);
        Mat4 view = Mat4.lookAt(cameraPos, Vec3.ZERO, new Vec3(0, 1, 0));
        float aspect = (float) rw / rh;
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), aspect, NEAR, FAR);

        FTheme theme = FTheme.getInstance();
        List<PointLight> lights = new ArrayList<PointLight>(2);
        // Key-Light türkis von links oben vorne, Fill-Light weinrot von rechts unten hinten.
        // Bewusst fast ohne Abstandsdämpfung: die Szene hat feste Größe (Kugelradius 1),
        // eine physikalische 1/d²-Dämpfung würde die Kugel nur unnötig absaufen lassen.
        lights.add(new PointLight(new Vec3(-2.6f, 2.2f, 2.9f), theme.getPrimary(),
                keyLightIntensity, 1f, 0.02f, 0f));
        lights.add(new PointLight(new Vec3(2.9f, -1.7f, -1.2f), theme.getAccent(),
                fillLightIntensity, 1f, 0.02f, 0f));

        PhongMaterial material = new PhongMaterial(
                Color.WHITE,                       // Basisfarbe kommt aus der Diffusemap
                new Color(0xD8F4F2),               // kühles Specular-Highlight
                0.9f, 1.05f, 0.30f, 72f)           // enges Highlight statt breitem Schleier
                .withDiffuseMap(tex);

        PhongShader shader = new PhongShader(material, cameraPos, lights,
                Color.WHITE, ambientIntensity);
        Rasterizer.render(mesh, modelMat, view, projection, image, zBuffer,
                new PoleSafeShader(shader, (float) tex.height / tex.width));

        this.frame = image;
        this.lastModel = modelMat;
        this.lastView = view;
        this.lastProjection = projection;
        this.lastCameraPos = cameraPos;
        this.lastGlobePixelRadius = projectedGlobeRadius(ch);
        this.dirty = false;

        rebuildMarkers(cw, ch);

        long millis = (long) ((System.nanoTime() - t0) / 1e6);
        adjustAdaptiveScale(millis);
        fireGlobeRendered(mesh.triangleCount(), millis);
    }

    /**
     * Begrenzt die Bildschirmraum-UV-Ableitungen, bevor sie beim
     * {@link PhongShader} landen.
     *
     * <p><b>Warum:</b> Ein äquirektangulares UV-Layout läuft an den Polen auf
     * einen Punkt zusammen — dort ändert sich {@code u} pro Bildschirmpixel um
     * ein Vielfaches der gesamten Texturbreite. Dasselbe passiert an der Naht
     * {@code u=0 / u=1}, wo {@code u} um 1.0 springt. Die Mipmap-Auswahl in
     * {@link com.dan.rayphong.texture.Texture#sampleWithDerivatives} wählt
     * daraufhin die gröbste Stufe und mittelt praktisch die ganze Textur weg:
     * sichtbar als dunkle, verwaschene Scheibe um beide Pole und als
     * senkrechter Strich entlang der Datumsgrenze.</p>
     *
     * <p>Statt eines festen Grenzwerts wird die <i>Anisotropie</i> begrenzt:
     * {@code du} darf nur um einen festen Faktor größer sein als das gut
     * konditionierte {@code dv}. Damit bleibt die Mipmap-Filterung für echte
     * Verkleinerung erhalten (Rückseite, herausgezoomte Kugel), während der
     * Kollaps an den Singularitäten verschwindet.</p>
     */
    private static final class PoleSafeShader implements Rasterizer.FragmentShader {

        /** Wie stark {@code du} (in Texeln) {@code dv} übersteigen darf. */
        private static final float MAX_ANISOTROPY = 2f;

        private final PhongShader delegate;
        /** Texturhöhe / Texturbreite — rechnet dv in dieselbe Texel-Einheit wie du um. */
        private final float texAspect;

        PoleSafeShader(PhongShader delegate, float texAspect) {
            this.delegate = delegate;
            this.texAspect = texAspect;
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal) {
            return delegate.shade(worldPos, worldNormal);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
            return delegate.shade(worldPos, worldNormal, uv);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent) {
            return delegate.shade(worldPos, worldNormal, uv, worldTangent);
        }

        @Override
        public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent,
                          Vec2 uvDx, Vec2 uvDy) {
            float maxDv = Math.max(Math.abs(uvDx.v), Math.abs(uvDy.v));
            float capU = Math.max(MAX_ANISOTROPY * maxDv * texAspect, 1e-6f);
            return delegate.shade(worldPos, worldNormal, uv, worldTangent,
                    limitU(uvDx, capU), limitU(uvDy, capU));
        }

        private static Vec2 limitU(Vec2 d, float capU) {
            float u = clamp(d.u, -capU, capU);
            return (u == d.u) ? d : new Vec2(u, d.v);
        }
    }

    private Mesh ensureMesh() {
        if (sphereMesh == null) {
            sphereMesh = MeshFactory.sphere(GLOBE_RADIUS, sphereStacks, sphereSlices);
        }
        return sphereMesh;
    }

    private Texture ensureTexture() {
        Color ocean = effectiveOcean();
        Color land = effectiveLand();
        Color coast = effectiveCoast();
        Color grat = showGraticule ? effectiveGraticule() : null;

        String key = textureWidth + "|" + ocean.getRGB() + "|" + land.getRGB() + "|"
                + (coast == null ? 0 : coast.getRGB()) + "|"
                + (grat == null ? 0 : grat.getRGB()) + "|" + graticuleStep;
        if (earthTexture == null || !key.equals(textureKey)) {
            earthTexture = FEarthTextureFactory.buildEarthTexture(
                    textureWidth, textureWidth / 2, ocean, land, coast, grat, graticuleStep);
            textureKey = key;
        }
        return earthTexture;
    }

    private void adjustAdaptiveScale(long millis) {
        if (millis > RENDER_BUDGET_MS * 1.6f) {
            adaptiveScale = Math.max(0.35f, adaptiveScale * 0.88f);
        } else if (millis < RENDER_BUDGET_MS * 0.55f && adaptiveScale < 1f) {
            adaptiveScale = Math.min(1f, adaptiveScale * 1.06f);
        }
    }

    /** Radius der Kugelsilhouette in Pixeln bei Komponentenhöhe {@code ch}. */
    private float projectedGlobeRadius(int ch) {
        double d = Math.max(distance, GLOBE_RADIUS + 1e-3);
        double sinAlpha = GLOBE_RADIUS / d;                 // Halbwinkel der Silhouette
        double alpha = Math.asin(Math.min(1, sinAlpha));
        double halfFov = Math.toRadians(FOV_Y_DEG) / 2.0;
        return (float) (ch * 0.5 * Math.tan(alpha) / Math.tan(halfFov));
    }

    // ============================================================== Marker-Projektion

    /** Ein sichtbarer Pin in Bildschirmkoordinaten der Komponente. */
    private static final class Marker {
        int index;
        FGlobePoint point;
        float baseX, baseY;
        float tipX, tipY;
        float depth;          // View-Raum-Tiefe, größer = weiter weg
        float facing;         // 0..1, wie frontal der Punkt zur Kamera steht
        float norm;           // Wert normiert auf 0..1
        Color color;
    }

    private void rebuildMarkers(int cw, int ch) {
        markers.clear();
        int n = model.getPointCount();
        if (n == 0 || cw <= 0 || ch <= 0) {
            return;
        }
        double min = model.getMinValue();
        double max = model.getMaxValue();
        double span = (max - min) > 1e-9 ? (max - min) : 1.0;

        for (int i = 0; i < n; i++) {
            FGlobePoint p = model.getPoint(i);
            Vec3 localNormal = FGeoUtil.normalAt(p.getLatitude(), p.getLongitude());
            Vec3 worldNormal = lastModel.transformDirection(localNormal).normalize();
            Vec3 basePos = worldNormal.scale(GLOBE_RADIUS * 1.002f);

            Vec3 toCam = lastCameraPos.sub(basePos).normalize();
            float facing = worldNormal.dot(toCam);
            if (facing <= 0.02f) {
                continue; // Rückseite
            }

            float norm = (float) ((p.getValue() - min) / span);
            norm = clamp(norm, 0f, 1f);
            float h = (markerShape == FGlobeMarkerShape.DOT || markerShape == FGlobeMarkerShape.RING)
                    ? 0f
                    : pinHeight * (0.35f + 0.65f * norm);
            Vec3 tipPos = worldNormal.scale(GLOBE_RADIUS * 1.002f + h);

            float[] baseScreen = project(basePos, cw, ch);
            float[] tipScreen = project(tipPos, cw, ch);
            if (baseScreen == null || tipScreen == null) {
                continue;
            }

            Marker m = new Marker();
            m.index = i;
            m.point = p;
            m.baseX = baseScreen[0];
            m.baseY = baseScreen[1];
            m.tipX = tipScreen[0];
            m.tipY = tipScreen[1];
            m.depth = baseScreen[2];
            m.facing = facing;
            m.norm = norm;
            m.color = (p.getColor() != null) ? p.getColor() : rampColor(norm);
            markers.add(m);
        }

        // Hinten zuerst zeichnen, damit vordere Pins oben liegen.
        markers.sort(new Comparator<Marker>() {
            @Override
            public int compare(Marker a, Marker b) {
                return Float.compare(b.depth, a.depth);
            }
        });
    }

    /** Projiziert eine Weltposition auf Komponenten-Pixel; {@code null} hinter der Kamera. */
    private float[] project(Vec3 world, int cw, int ch) {
        Vec3 viewPos = lastView.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = lastProjection.transform(viewPos, 1f);
        if (clip.w <= 1e-5f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        float sx = (ndc.x * 0.5f + 0.5f) * cw;
        float sy = (1f - (ndc.y * 0.5f + 0.5f)) * ch;
        return new float[] { sx, sy, -viewPos.z };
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

            if (showAtmosphere) {
                paintAtmosphere(g2, w, h);
            }
            if (frame != null) {
                g2.drawImage(frame, 0, 0, w, h, null);
            }
            paintMarkers(g2);
            if (showTooltip && hoverIndex >= 0 && hoverProgress > 0.02f) {
                paintTooltip(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintAtmosphere(Graphics2D g2, int w, int h) {
        float r = lastGlobePixelRadius > 1 ? lastGlobePixelRadius : Math.min(w, h) * 0.35f;
        float halo = r * 1.42f;
        if (halo <= 1) {
            return;
        }
        Color primary = FTheme.getInstance().getPrimary();
        int a = Math.round(clamp(88 * glowIntensity, 0, 255));
        Color inner = FColors.withAlpha(primary, a);
        Color mid = FColors.withAlpha(primary, Math.round(a * 0.30f));
        Color outer = FColors.withAlpha(primary, 0);

        // Innen konstant (wird ohnehin von der Kugel verdeckt), ab der Silhouette
        // weich nach außen ausblenden. Ein zu spät gesetzter Stop erzeugt einen
        // sichtbaren Hartkantenring — deshalb rf deutlich unter 1 halten.
        float rf = clamp(r / halo, 0.05f, 0.86f);
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setPaint(new RadialGradientPaint(
                    new Point2D.Float(w / 2f, h / 2f), halo,
                    new float[] { 0f, rf, rf + (1f - rf) * 0.40f, 1f },
                    new Color[] { inner, inner, mid, outer }));
            gg.fill(new Ellipse2D.Float(w / 2f - halo, h / 2f - halo, halo * 2, halo * 2));
        } finally {
            gg.dispose();
        }
    }

    private void paintMarkers(Graphics2D g2) {
        if (markers.isEmpty()) {
            return;
        }
        float zoom = clamp(3.2f / Math.max(distance, 0.01f), 0.5f, 2.4f);

        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            boolean hot = (m.index == hoverIndex);
            float fade = clamp((m.facing - 0.02f) / 0.28f, 0f, 1f); // Randbereich weich ausblenden
            float size = pinBaseSize * zoom * (0.65f + 0.85f * m.norm)
                    * (1f + 0.45f * (hot ? hoverProgress : 0f));

            switch (markerShape) {
                case DOT:
                    paintGlowDot(g2, m.baseX, m.baseY, size, m.color, fade, hot);
                    break;
                case RING:
                    paintRing(g2, m, size, fade, hot);
                    break;
                case BEACON:
                    paintGroundRing(g2, m, size, fade);
                    paintStem(g2, m, fade, hot);
                    paintGlowDot(g2, m.tipX, m.tipY, size, m.color, fade, hot);
                    break;
                case PIN:
                default:
                    paintStem(g2, m, fade, hot);
                    paintGlowDot(g2, m.tipX, m.tipY, size, m.color, fade, hot);
                    break;
            }
        }
    }

    private void paintStem(Graphics2D g2, Marker m, float fade, boolean hot) {
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    clamp(fade * (hot ? 1f : 0.82f), 0f, 1f)));
            gg.setStroke(new BasicStroke(hot ? 2.4f : 1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            gg.setColor(FColors.withAlpha(m.color, 120));
            gg.drawLine(Math.round(m.baseX), Math.round(m.baseY),
                        Math.round(m.tipX), Math.round(m.tipY));
            gg.setStroke(new BasicStroke(hot ? 1.2f : 0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            gg.setColor(FColors.withAlpha(FColors.lighten(m.color, 0.5f), 210));
            gg.drawLine(Math.round(m.baseX), Math.round(m.baseY),
                        Math.round(m.tipX), Math.round(m.tipY));
        } finally {
            gg.dispose();
        }
    }

    private void paintGlowDot(Graphics2D g2, float cx, float cy, float size, Color color,
                               float fade, boolean hot) {
        float glow = Math.max(1.5f, size * 3.9f * clamp(glowIntensity, 0.05f, 3f));
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(fade, 0f, 1f)));
            gg.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), glow,
                    new float[] { 0f, 0.32f, 1f },
                    new Color[] {
                            FColors.withAlpha(color, hot ? 205 : 175),
                            FColors.withAlpha(color, 86),
                            FColors.withAlpha(color, 0) }));
            gg.fill(new Ellipse2D.Float(cx - glow, cy - glow, glow * 2, glow * 2));

            gg.setColor(FColors.withAlpha(color, 235));
            gg.fill(new Ellipse2D.Float(cx - size, cy - size, size * 2, size * 2));

            float core = Math.max(0.7f, size * 0.42f);
            gg.setColor(FColors.withAlpha(FColors.lighten(color, 0.72f), 240));
            gg.fill(new Ellipse2D.Float(cx - core, cy - core, core * 2, core * 2));
        } finally {
            gg.dispose();
        }
    }

    private void paintRing(Graphics2D g2, Marker m, float size, float fade, boolean hot) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(pulsePhase + m.index * 0.7f);
        float r = size * (1.4f + 1.5f * pulse);
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    clamp(fade * (1f - pulse * 0.75f), 0f, 1f)));
            gg.setStroke(new BasicStroke(hot ? 2.4f : 1.5f));
            gg.setColor(FColors.withAlpha(m.color, 220));
            gg.draw(new Ellipse2D.Float(m.baseX - r, m.baseY - r, r * 2, r * 2));
        } finally {
            gg.dispose();
        }
        paintGlowDot(g2, m.baseX, m.baseY, size * 0.7f, m.color, fade, hot);
    }

    private void paintGroundRing(Graphics2D g2, Marker m, float size, float fade) {
        float r = size * 1.5f;
        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(fade * 0.8f, 0f, 1f)));
            gg.setStroke(new BasicStroke(1.2f));
            gg.setColor(FColors.withAlpha(m.color, 160));
            gg.draw(new Ellipse2D.Float(m.baseX - r, m.baseY - r * 0.42f, r * 2, r * 0.84f));
        } finally {
            gg.dispose();
        }
    }

    // ------------------------------------------------------------ Glas-Popup

    private void paintTooltip(Graphics2D g2, int w, int h) {
        Marker hot = findMarker(hoverIndex);
        if (hot == null) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        FGlobePoint p = hot.point;

        String title = p.displayName();
        String unit = model.getValueUnit();
        String value = VALUE_FORMAT.format(p.getValue()) + (unit != null && !unit.isEmpty() ? " " + unit : "");
        String coords = FGeoUtil.format(p.getLatitude(), p.getLongitude());

        Font titleFont = theme.getFont(FFontRole.LABEL).deriveFont(Font.BOLD);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);
        FontMetrics fmT = g2.getFontMetrics(titleFont);
        FontMetrics fmB = g2.getFontMetrics(bodyFont);

        int padX = 12;
        int padY = 9;
        int gap = 3;
        int tw = Math.max(fmT.stringWidth(title),
                 Math.max(fmB.stringWidth(value), fmB.stringWidth(coords)));
        int boxW = tw + padX * 2 + 6;
        int boxH = padY * 2 + fmT.getHeight() + gap + fmB.getHeight() * 2 + gap;

        float ax = hot.tipX + 14;
        float ay = hot.tipY - boxH - 10;
        if (ax + boxW > w - 6) ax = hot.tipX - boxW - 14;
        if (ax < 6) ax = 6;
        if (ay < 6) ay = Math.min(h - boxH - 6f, hot.tipY + 14);
        if (ay < 6) ay = 6;

        float alpha = clamp(hoverProgress, 0f, 1f);
        float lift = (1f - alpha) * 6f;

        Graphics2D gg = (Graphics2D) g2.create();
        try {
            gg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            gg.translate(0, lift);

            RoundRectangle2D.Float box = new RoundRectangle2D.Float(ax, ay, boxW, boxH, 12, 12);

            // Schatten
            gg.setColor(FColors.withAlpha(theme.getShadow(), 110));
            gg.fill(new RoundRectangle2D.Float(ax + 2, ay + 3, boxW, boxH, 12, 12));
            // Dunkler Grundkörper (der Glaskörper des Themes ist hell und nur als
            // dünner Schleier gedacht — allein deckend gemalt frisst er den Textkontrast)
            gg.setColor(FColors.withAlpha(FColors.darken(theme.getBackground(), 0.15f), 242));
            gg.fill(box);
            // Glasschleier darüber
            gg.setColor(theme.getGlassBody());
            gg.fill(box);
            // Rim
            gg.setStroke(new BasicStroke(1f));
            gg.setColor(FColors.withAlpha(theme.getGlassRim(), 190));
            gg.draw(box);
            // Akzentstreifen links in Pin-Farbe
            gg.setColor(FColors.withAlpha(hot.color, 220));
            gg.fillRect(Math.round(ax) + 1, Math.round(ay) + 4, 3, boxH - 8);
            // Shine oben
            gg.setColor(FColors.withAlpha(theme.getGlassHighlight(), 26));
            gg.fill(new RoundRectangle2D.Float(ax + 1, ay + 1, boxW - 2, boxH * 0.42f, 11, 11));

            int tx = Math.round(ax) + padX;
            int ty = Math.round(ay) + padY + fmT.getAscent();
            gg.setFont(titleFont);
            gg.setColor(theme.getText());
            gg.drawString(title, tx, ty);

            ty += gap + fmB.getAscent() + (fmT.getHeight() - fmT.getAscent());
            gg.setFont(bodyFont);
            gg.setColor(readableOn(hot.color, theme.getBackground()));
            gg.drawString(value, tx, ty);

            ty += fmB.getHeight();
            gg.setColor(theme.getTextMuted());
            gg.drawString(coords, tx, ty);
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
                    dragYaw = yaw;
                    dragPitch = pitch;
                    dragging = true;
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                boolean wasClick = dragStart != null
                        && dragStart.distance(e.getX(), e.getY()) < 4;
                dragging = false;
                dragStart = null;
                if (wasClick) {
                    int idx = pickMarker(e.getX(), e.getY());
                    if (idx >= 0) {
                        firePointSelected(idx, model.getPoint(idx));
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
                float perPixel = (float) Math.toRadians(0.42);
                yaw = dragYaw + dx * perPixel;
                pitch = clamp(dragPitch + dy * perPixel, -MAX_PITCH, MAX_PITCH);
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
                float factor = (float) Math.pow(1.12, e.getPreciseWheelRotation());
                setDistance(distance * factor);
            }
        });
    }

    private void updateHover() {
        int idx = (mouseX >= 0) ? pickMarker(mouseX, mouseY) : -1;
        if (idx != hoverIndex) {
            hoverIndex = idx;
            firePointHovered(idx, idx >= 0 ? model.getPoint(idx) : null);
            repaint();
        }
    }

    /** Index des Pins unter {@code (x, y)} oder -1. Nimmt den vordersten Treffer. */
    public int pickMarker(int x, int y) {
        float zoom = clamp(3.2f / Math.max(distance, 0.01f), 0.5f, 2.4f);
        int best = -1;
        float bestDepth = Float.MAX_VALUE;
        for (int i = 0; i < markers.size(); i++) {
            Marker m = markers.get(i);
            float size = pinBaseSize * zoom * (0.65f + 0.85f * m.norm);
            float hit = Math.max(7f, size * 2.1f);
            float cx = (markerShape == FGlobeMarkerShape.DOT || markerShape == FGlobeMarkerShape.RING)
                    ? m.baseX : m.tipX;
            float cy = (markerShape == FGlobeMarkerShape.DOT || markerShape == FGlobeMarkerShape.RING)
                    ? m.baseY : m.tipY;
            float dx = x - cx;
            float dy = y - cy;
            if (dx * dx + dy * dy <= hit * hit && m.depth < bestDepth) {
                bestDepth = m.depth;
                best = m.index;
            }
        }
        return best;
    }

    private Marker findMarker(int index) {
        for (int i = 0; i < markers.size(); i++) {
            if (markers.get(i).index == index) {
                return markers.get(i);
            }
        }
        return null;
    }

    // ============================================================== Farben

    private Color effectiveOcean() {
        if (oceanColor != null) {
            return oceanColor;
        }
        FTheme t = FTheme.getInstance();
        // Tiefes Marineblau: die Kugel wird von türkisem Licht beleuchtet, ein
        // ebenfalls türkiser Ozean würde optisch mit dem Land verschmelzen.
        return FColors.blend(
                FColors.blend(t.getBackground(), t.getPrimary(), 0.24f),
                new Color(0x0F, 0x3A, 0x7A), 0.35f);
    }

    private Color effectiveLand() {
        if (landColor != null) {
            return landColor;
        }
        FTheme t = FTheme.getInstance();
        // Deutlich heller als der Ozean — sonst verschwinden die Kontinente
        // in der ohnehin dunklen Labor-Palette.
        return FColors.lighten(FColors.blend(t.getPrimary(), t.getSurface(), 0.15f), 0.20f);
    }

    private Color effectiveCoast() {
        if (coastColor != null) {
            return coastColor;
        }
        return FColors.withAlpha(FColors.lighten(FTheme.getInstance().getPrimary(), 0.55f), 235);
    }

    private Color effectiveGraticule() {
        if (graticuleColor != null) {
            return graticuleColor;
        }
        return FColors.withAlpha(FTheme.getInstance().getPrimary(), 46);
    }

    /**
     * Hellt {@code c} so weit auf, dass der Text auf {@code bg} lesbar bleibt.
     * Ohne das versinkt z. B. das weinrote Ende der Rampe im dunklen Popup.
     */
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

    /** Farbe der Wertrampe für einen normierten Wert 0..1. */
    public Color rampColor(float norm) {
        FTheme t = FTheme.getInstance();
        Color lo = (lowColor != null) ? lowColor : t.getPrimary();
        Color hi = (highColor != null) ? highColor : t.getAccent();
        return FColors.blend(lo, hi, clamp(norm, 0f, 1f));
    }

    // ============================================================== Events

    private void fireGlobeRendered(int tris, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).globeRendered(tris, millis);
        }
    }

    private void firePointSelected(int index, FGlobePoint p) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).pointSelected(index, p);
        }
    }

    private void firePointHovered(int index, FGlobePoint p) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).pointHovered(index, p);
        }
    }

    // ============================================================== intern

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
