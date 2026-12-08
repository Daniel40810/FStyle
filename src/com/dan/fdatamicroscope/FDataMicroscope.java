package com.dan.fdatamicroscope;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ftooltip.FTooltipContent;
import com.dan.ftooltip.FTooltipManager;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.MeshFactory;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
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
import java.awt.Point;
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
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;

/**
 * <b>FDataMicroscope</b> &mdash; Daten-Petrischale unter dem Mikroskop, im F-Stil
 * (ReagenzglasBar / Laboratory Dark).
 *
 * <p>Die Komponente zeigt einen kreisrunden Objektiv-Viewport. Darin liegt,
 * von oben betrachtet, eine Petrischale mit Phong-beleuchteten Zellen. Die
 * Zellen sind echte Kugel-Meshes, die vom Software-Rasterizer aus
 * {@link com.dan.rayphong} gerendert werden &mdash; kein gefaketes 2D-Gradient,
 * sondern richtige Glanzpunkte aus zwei Punktlichtern (tuerkises Key-Light,
 * weinrotes Fill-Light, beide aus {@link FTheme}).</p>
 *
 * <h3>Datenkodierung</h3>
 * <ul>
 *   <li><b>Groesse</b> = {@link FCell#getValue()} (Wurzelkennlinie zwischen
 *       {@link #getMinCellRadius()} und {@link #getMaxCellRadius()}, damit die
 *       <i>Flaeche</i> proportional zum Wert bleibt)</li>
 *   <li><b>Farbe</b> = {@link FCell#getCategory()} ueber die Kategoriepalette</li>
 *   <li><b>Oberflaeche</b> (matt/glaenzend) = {@link FCell#getStatus()}</li>
 * </ul>
 *
 * <h3>Optik</h3>
 * <p>Zellen ausserhalb der Fokusebene werden pro Zelle einzeln weichgezeichnet
 * &mdash; jede Zelle wird in eine eigene kleine Kachel gerendert, dort mit
 * ihrem individuellen Unschaerferadius gefaltet und anschliessend von hinten
 * nach vorne komponiert. Die Schaerfentiefe schrumpft mit steigender
 * Vergroesserung, genau wie bei einem echten Objektiv.</p>
 *
 * <p>Zum Schluss laeuft ueber das ganze Bild eine tonnenfoermige
 * Linsenverzerrung mit leichter chromatischer Aberration am Rand, danach
 * Vignette, Glasring und HUD (Strichplatte, Massstab, Fokusanzeige).</p>
 *
 * <h3>Bedienung</h3>
 * <ul>
 *   <li><b>Mausrad</b> &mdash; Vergroesserung; die Schaerfentiefe wird dabei
 *       automatisch flacher (Fokusebene-Shift)</li>
 *   <li><b>Shift + Mausrad</b> &mdash; Fokusebene durch das Medium fahren</li>
 *   <li><b>Ziehen</b> &mdash; Petrischale verschieben</li>
 *   <li><b>Doppelklick</b> &mdash; Ansicht zuruecksetzen</li>
 *   <li><b>Klick auf eine Zelle</b> &mdash;
 *       {@link FDataMicroscopeListener#cellSelected(int, FCell)}</li>
 * </ul>
 *
 * <h3>Zellteilung</h3>
 * <p>Trifft ueber {@link FDataMicroscopeModel#PROP_DATA} eine Zelle ein, die
 * die Komponente noch nicht kennt (Objektidentitaet), spielt sie eine
 * Mitose-Animation ab: aus der Tochterzelle schnuert sich ein Mutterrest ab,
 * der verblasst, waehrend ein tuerkiser Teilungsring aufleuchtet. Die
 * allererste Befuellung des Models bleibt bewusst ruhig.</p>
 *
 * @author com.dan
 */
public class FDataMicroscope extends JComponent {

    private static final long serialVersionUID = 1L;

    // ====================================================== Szenenkonstanten

    /** Radius der Petrischale in Weltkoordinaten. */
    private static final float DISH_RADIUS = 1f;

    /** Hoehe der Medienschicht, in der die Zellen schweben. */
    private static final float MEDIUM_DEPTH = 0.17f;

    /** Unterkante der Medienschicht ueber dem Schalenboden. */
    private static final float MEDIUM_FLOOR = 0.015f;

    /** Vertikales Sichtfeld des Objektivs in Grad. */
    private static final float FOV_Y_DEG = 34f;

    /** Kamerahoehe bei Vergroesserung 1 (so, dass die Schale gerade hineinpasst). */
    private static final float BASE_HEIGHT = 3.86f;

    private static final float NEAR = 0.05f;
    private static final float FAR = 40f;

    /** Aufloesungsfaktor des Schalenbodens — er ist glatt und vertraegt Unterabtastung. */
    private static final float FLOOR_SCALE = 0.55f;

    /** Obergrenze fuer den Unschaerferadius einer Zelle in Pixeln. */
    private static final int MAX_BLUR_PX = 16;

    /** Standardpalette der Kategorien (Laboratory Dark). */
    private static final Color[] DEFAULT_PALETTE = {
            new Color(0x00, 0xB5, 0xAD),   // Tuerkis
            new Color(0xE2, 0x4B, 0x4A),   // Signalrot
            new Color(0xF2, 0xA6, 0x23),   // Bernstein
            new Color(0x39, 0xC6, 0x7A),   // Kulturgruen
            new Color(0x5B, 0x8D, 0xEF),   // Reagenzblau
            new Color(0xC4, 0x6B, 0xE0),   // Violett
            new Color(0x8B, 0x00, 0x24),   // Weinrot
            new Color(0x7F, 0xD6, 0xC9)    // Minze
    };

    // ============================================================ Properties

    private FDataMicroscopeModel model;

    private float magnification = 1.6f;
    private float focusPlane = 0f;
    private float depthOfField = 0.45f;
    private float lensDistortion = 0.22f;
    private float chromaticAberration = 0.35f;
    private float vignette = 0.62f;

    private float ambientIntensity = 0.34f;
    private float keyLightIntensity = 1.30f;
    private float fillLightIntensity = 0.60f;

    private float minCellRadius = 0.013f;
    private float maxCellRadius = 0.055f;
    private int cellDetail = 14;
    private boolean showShadows = true;
    private int divisionAnimationMs = 780;

    private boolean showGrid = true;
    private boolean showSpeckles = true;
    private boolean showReticle = true;
    private boolean showScaleBar = true;
    private boolean showFocusIndicator = true;

    private boolean interactive = true;
    private boolean showTooltip = true;
    private boolean animated = true;

    private float renderScale = 1f;
    private float panX = 0f;
    private float panY = 0f;

    private Color dishColor;
    private Color mediumColor;
    private Color rimColor;
    private Color gridColor;
    private Color[] categoryPalette = DEFAULT_PALETTE.clone();

    // ========================================================= Renderzustand

    private transient BufferedImage frame;          // fertiges, verzerrtes Bild
    private transient BufferedImage sceneBuffer;    // Bild vor der Verzerrung
    private transient BufferedImage floorBuffer;
    private transient float[] floorZ;
    private transient BufferedImage backgroundBuffer;   // Boden + Gitter + Korn, gecacht
    private transient String backgroundKey;
    private transient BufferedImage shadowSprite;       // vorgerenderter Kontaktschatten
    private transient Mesh[] meshCache;
    private transient int meshCacheCap = -1;

    private transient int bufferSize;               // Kantenlaenge des quadratischen Puffers
    private transient boolean dirty = true;
    private transient float adaptiveScale = 1f;
    private transient int slowFrames;

    /** Bildschirmposition (Pufferkoordinaten) und Radius je Zelle — fuer Hit-Tests. */
    private transient float[] cellSx = new float[0];
    private transient float[] cellSy = new float[0];
    private transient float[] cellSr = new float[0];
    private transient int projectedCount;

    private transient int hoverIndex = -1;
    private transient float hoverProgress = 0f;
    private transient int selectedIndex = -1;

    private transient Point dragAnchor;
    private transient boolean dragged;

    private transient Timer timer;
    private transient long lastTickNanos;

    private transient final List<Division> divisions = new ArrayList<Division>();
    private transient IdentityHashMap<FCell, Boolean> knownCells = new IdentityHashMap<FCell, Boolean>();
    private transient boolean firstPopulation = true;

    private transient final List<FDataMicroscopeListener> listeners =
            new ArrayList<FDataMicroscopeListener>();

    private transient final DecimalFormat valueFormat = new DecimalFormat("#,##0.##");

    private final transient PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if (FDataMicroscopeModel.PROP_DATA.equals(evt.getPropertyName())) {
                syncCells();
                dirty = true;
                ensureRunning();
                repaint();
            }
        }
    };

    private final transient FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            dirty = true;
            repaint();
        }
    };

    // ========================================================== Konstruktion

    public FDataMicroscope() {
        this(new DefaultFDataMicroscopeModel());
    }

    public FDataMicroscope(FDataMicroscopeModel model) {
        setOpaque(false);
        setPreferredSize(new Dimension(460, 460));
        setModel(model);
        installMouse();
        FTheme.getInstance().addThemeListener(themeListener);
        updateTooltipInstallation();
    }

    // ================================================================= Model

    public FDataMicroscopeModel getModel() {
        return model;
    }

    public final void setModel(FDataMicroscopeModel model) {
        if (this.model == model) {
            return;
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = (model != null) ? model : new DefaultFDataMicroscopeModel();
        this.model.addPropertyChangeListener(modelListener);
        this.knownCells = new IdentityHashMap<FCell, Boolean>();
        this.divisions.clear();
        this.firstPopulation = true;
        this.hoverIndex = -1;
        this.selectedIndex = -1;
        syncCells();
        dirty = true;
        repaint();
    }

    /**
     * Gleicht die bekannten Zellen mit dem Model ab und startet fuer neu
     * eingetroffene Zellen die Teilungsanimation.
     */
    private void syncCells() {
        IdentityHashMap<FCell, Boolean> now = new IdentityHashMap<FCell, Boolean>();
        int n = model.getCellCount();
        boolean first = firstPopulation;
        for (int i = 0; i < n; i++) {
            FCell c = model.getCell(i);
            now.put(c, Boolean.TRUE);
            if (!first && !knownCells.containsKey(c) && divisionAnimationMs > 0 && animated) {
                float[] origin = guessParentPosition(c, i);
                divisions.add(new Division(c, System.nanoTime(), origin[0], origin[1]));
            }
        }
        knownCells = now;
        if (n > 0) {
            firstPopulation = false;
        }
        // Animationen fuer zwischenzeitlich entfernte Zellen aufraeumen.
        for (int i = divisions.size() - 1; i >= 0; i--) {
            if (!now.containsKey(divisions.get(i).cell)) {
                divisions.remove(i);
            }
        }
    }

    /**
     * Schaetzt, aus welcher Zelle die neue Zelle hervorgegangen ist: die
     * naechstgelegene bereits bekannte Zelle in Reichweite.
     *
     * <p>Das Model muss dafuer keine Elternbeziehung fuehren — bei einer
     * echten Mitose liegt die Tochter ohnehin direkt neben der Mutter. Findet
     * sich nichts in Reichweite, waechst die Zelle einfach an Ort und Stelle
     * auf (z. B. bei frisch eingesaeten Einzelzellen).</p>
     *
     * @return Weltposition {@code {x, z}} des Knospungsursprungs
     */
    private float[] guessParentPosition(FCell child, int childIndex) {
        float cx = (float) child.getDishX() * DISH_RADIUS;
        float cz = (float) child.getDishY() * DISH_RADIUS;
        float bestD2 = Float.MAX_VALUE;
        float bx = cx;
        float bz = cz;
        float maxD2 = (0.30f * DISH_RADIUS) * (0.30f * DISH_RADIUS);
        for (int i = 0, n = model.getCellCount(); i < n; i++) {
            if (i == childIndex) {
                continue;
            }
            FCell o = model.getCell(i);
            if (!knownCells.containsKey(o)) {
                continue; // ebenfalls neu -> keine plausible Mutter
            }
            float dx = (float) o.getDishX() * DISH_RADIUS - cx;
            float dz = (float) o.getDishY() * DISH_RADIUS - cz;
            float d2 = dx * dx + dz * dz;
            if (d2 < bestD2 && d2 <= maxD2) {
                bestD2 = d2;
                bx = cx + dx;
                bz = cz + dz;
            }
        }
        return new float[] { bx, bz };
    }

    // ============================================================ Interaktion

    private void installMouse() {
        MouseAdapter ma = new MouseAdapter() {

            @Override
            public void mousePressed(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                dragAnchor = e.getPoint();
                dragged = false;
                requestFocusInWindow();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!interactive || dragAnchor == null) {
                    return;
                }
                int dx = e.getX() - dragAnchor.x;
                int dy = e.getY() - dragAnchor.y;
                if (dx != 0 || dy != 0) {
                    dragged = true;
                }
                float perPixel = worldPerComponentPixel();
                // Die Schale soll dem Zeiger folgen -> die Kamera wandert entgegengesetzt.
                setPan(panX - dx * perPixel, panY - dy * perPixel);
                dragAnchor = e.getPoint();
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragAnchor = null;
                updateCursor();
                if (!interactive || dragged) {
                    return;
                }
                int idx = cellAt(e.getX(), e.getY());
                if (idx >= 0) {
                    selectedIndex = idx;
                    fireCellSelected(idx, model.getCell(idx));
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (interactive && e.getClickCount() == 2) {
                    resetView();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (!interactive) {
                    return;
                }
                int idx = cellAt(e.getX(), e.getY());
                if (idx != hoverIndex) {
                    hoverIndex = idx;
                    fireCellHovered(idx, idx >= 0 ? model.getCell(idx) : null);
                    updateCursor();
                    ensureRunning();
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    fireCellHovered(-1, null);
                    ensureRunning();
                    repaint();
                }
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
                float steps = -e.getWheelRotation();
                if (e.isShiftDown()) {
                    setFocusPlane(focusPlane + steps * 0.10f);
                } else {
                    setMagnification(magnification * (float) Math.pow(1.16d, steps));
                }
            }
        });
    }

    private void updateCursor() {
        if (!interactive) {
            setCursor(Cursor.getDefaultCursor());
        } else if (hoverIndex >= 0) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else {
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }
    }

    /** Setzt Vergroesserung, Fokus und Verschiebung auf die Ausgangswerte zurueck. */
    public void resetView() {
        panX = 0f;
        panY = 0f;
        focusPlane = 0f;
        magnification = 1.6f;
        dirty = true;
        fireFocusChanged();
        repaint();
    }

    /**
     * Index der Zelle unter dem Komponentenpunkt {@code (x, y)} oder {@code -1}.
     *
     * <p>Rechnet den Punkt in Pufferkoordinaten um und wendet dieselbe
     * Linsenabbildung an, die auch das Bild verzerrt hat &mdash; sonst zeigt
     * der Tooltip am Rand auf die falsche Zelle.</p>
     */
    public int cellAt(int x, int y) {
        if (frame == null || bufferSize <= 0 || projectedCount == 0) {
            return -1;
        }
        float r = viewportRadius();
        float cx = getWidth() * 0.5f;
        float cy = getHeight() * 0.5f;
        float nx = (x - cx) / r;              // -1..1 im Viewport
        float ny = (y - cy) / r;
        float rd = (float) Math.sqrt(nx * nx + ny * ny);
        if (rd > 1f) {
            return -1;
        }
        float scale = distortionScale(rd);    // dest -> src
        float sxPx = (nx * scale * 0.5f + 0.5f) * bufferSize;
        float syPx = (ny * scale * 0.5f + 0.5f) * bufferSize;

        int best = -1;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < projectedCount; i++) {
            float rr = cellSr[i];
            if (rr <= 0f) {
                continue;
            }
            float dx = sxPx - cellSx[i];
            float dy = syPx - cellSy[i];
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            // Grosszuegiger Trefferbereich fuer sehr kleine Zellen.
            float hit = Math.max(rr, 4f * bufferSize / Math.max(1f, 2f * viewportRadius()));
            if (d <= hit && d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    // ============================================================= Animation

    private void ensureRunning() {
        if (!animated || !isDisplayable()) {
            return;
        }
        if (timer == null) {
            timer = new Timer(FTheme.getInstance().getAnimationConfig().timerIntervalMs, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    tick();
                }
            });
            timer.setCoalesce(true);
        }
        if (!timer.isRunning()) {
            lastTickNanos = System.nanoTime();
            timer.start();
        }
    }

    private void stopTimer() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
    }

    private void tick() {
        long now = System.nanoTime();
        lastTickNanos = now;

        boolean busy = false;

        float target = (hoverIndex >= 0) ? 1f : 0f;
        if (Math.abs(target - hoverProgress) > 0.004f) {
            hoverProgress += (target - hoverProgress) * 0.25f;
            busy = true;
        } else {
            hoverProgress = target;
        }

        if (!divisions.isEmpty()) {
            busy = true;
            dirty = true;
            for (int i = divisions.size() - 1; i >= 0; i--) {
                Division d = divisions.get(i);
                float p = (float) ((now - d.startNanos) / 1e6d / Math.max(1, divisionAnimationMs));
                if (p >= 1f) {
                    divisions.remove(i);
                    fireCellDivided(indexOf(d.cell), d.cell);
                }
            }
        }

        if (dirty) {
            renderNow();
        }
        repaint();

        if (!busy && !dirty) {
            stopTimer();
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        dirty = true;
        if (animated) {
            ensureRunning();
        }
    }

    @Override
    public void removeNotify() {
        stopTimer();
        super.removeNotify();
    }

    // ================================================================ Render

    /**
     * Erzwingt einen sofortigen, synchronen Renderdurchlauf. Auch headless
     * nutzbar (z. B. fuer Tests oder Bild-Export).
     */
    public void renderNow() {
        int side = Math.max(64, Math.round(2f * viewportRadius() * clamp(renderScale * adaptiveScale, 0.25f, 1f)));
        long t0 = System.nanoTime();

        if (sceneBuffer == null || sceneBuffer.getWidth() != side) {
            sceneBuffer = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        }
        bufferSize = side;

        Graphics2D g = sceneBuffer.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.setColor(new Color(0, 0, 0, 0));
            g.fillRect(0, 0, side, side);
            g.setComposite(AlphaComposite.SrcOver);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g.drawImage(ensureBackground(side), 0, 0, null);
            renderCells(g, side);
            paintMedium(g, side);
        } finally {
            g.dispose();
        }

        frame = applyLens(sceneBuffer);
        dirty = false;

        long millis = (long) ((System.nanoTime() - t0) / 1e6d);
        adjustAdaptiveScale(millis);
        fireDishRendered(projectedCount, millis);
    }

    // ---------------------------------------------------------- Schalenboden

    /**
     * Liefert den Hintergrund (Phong-Boden + Gitter + Korn + Schalenwand) aus
     * dem Cache und baut ihn nur neu, wenn sich Kamera, Licht oder Farben
     * geaendert haben.
     *
     * <p>Das ist der wichtigste Performance-Hebel der Komponente: waehrend
     * einer Zellteilungs-Animation steht die Kamera still, der Boden ist also
     * konstant &mdash; ohne Cache wuerde jeder Frame ~125.000 Phong-Pixel
     * umsonst schattieren.</p>
     */
    private BufferedImage ensureBackground(int side) {
        String key = side + "|" + panX + "|" + panY + "|" + magnification
                + "|" + ambientIntensity + "|" + keyLightIntensity + "|" + fillLightIntensity
                + "|" + effectiveDish().getRGB() + "|" + effectiveGrid().getRGB()
                + "|" + effectiveRim().getRGB() + "|" + showGrid + "|" + showSpeckles;
        if (backgroundBuffer != null && backgroundBuffer.getWidth() == side && key.equals(backgroundKey)) {
            return backgroundBuffer;
        }
        backgroundBuffer = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        backgroundKey = key;

        Graphics2D bg = backgroundBuffer.createGraphics();
        try {
            bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            bg.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            renderFloor(bg, side);
            paintDishFurniture(bg, side);
        } finally {
            bg.dispose();
        }
        return backgroundBuffer;
    }

    private void renderFloor(Graphics2D g, int side) {
        int fw = Math.max(32, Math.round(side * FLOOR_SCALE));
        if (floorBuffer == null || floorBuffer.getWidth() != fw) {
            floorBuffer = new BufferedImage(fw, fw, BufferedImage.TYPE_INT_ARGB);
            floorZ = new float[fw * fw];
        }
        Graphics2D fg = floorBuffer.createGraphics();
        fg.setComposite(AlphaComposite.Src);
        fg.setColor(new Color(0, 0, 0, 0));
        fg.fillRect(0, 0, fw, fw);
        fg.dispose();
        Arrays.fill(floorZ, Float.POSITIVE_INFINITY);

        Mat4 view = viewMatrix();
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), 1f, NEAR, FAR);
        // Agar ist matt und dunkel: kraeftiges Ambient, wenig Diffuse, kaum Specular —
        // sonst konkurriert der Boden mit den Zellen um die Aufmerksamkeit.
        PhongMaterial material = new PhongMaterial(effectiveDish(), new Color(0x9F, 0xE8, 0xE2),
                0.40f, 0.55f, 0.05f, 10f);
        PhongShader shader = new PhongShader(material, cameraPos(), lights(),
                Color.WHITE, ambientIntensity);
        Rasterizer.render(MeshFactory.plane(7f, 7f), Mat4.identity(), view, projection,
                floorBuffer, floorZ, shader);

        g.drawImage(floorBuffer, 0, 0, side, side, null);
    }

    /** Gitter, Kornstruktur des Agars und der Schalenrand — alles in Schalenebene. */
    private void paintDishFurniture(Graphics2D g, int side) {
        float k = floorPixelsPerUnit(side);
        float cx = side * 0.5f - panX * k;
        float cy = side * 0.5f - panY * k;
        float rDish = DISH_RADIUS * k;

        // Agar dunkelt zum Schalenrand hin ab.
        if (rDish > 2f) {
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), rDish * 1.35f,
                    new float[] { 0.55f, 0.78f, 1f },
                    new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 70), new Color(0, 0, 0, 165) }));
            g.fillRect(0, 0, side, side);
        }

        if (showSpeckles) {
            Random rnd = new Random(9182736455L);
            g.setColor(FColors.withAlpha(effectiveGrid(), 34));
            for (int i = 0; i < 260; i++) {
                double rr = 0.995d * Math.sqrt(rnd.nextDouble());
                double aa = rnd.nextDouble() * Math.PI * 2d;
                float px = cx + (float) (rr * Math.cos(aa)) * rDish;
                float py = cy + (float) (rr * Math.sin(aa)) * rDish;
                float s = 0.6f + rnd.nextFloat() * 1.5f;
                if (px < -4 || py < -4 || px > side + 4 || py > side + 4) {
                    continue;
                }
                g.fill(new Ellipse2D.Float(px - s, py - s, s * 2f, s * 2f));
            }
        }

        if (showGrid) {
            g.setStroke(new BasicStroke(Math.max(0.6f, side * 0.0016f)));
            g.setColor(FColors.withAlpha(effectiveGrid(), 40));
            for (int i = 1; i <= 4; i++) {
                float rr = rDish * (i / 4f);
                g.draw(new Ellipse2D.Float(cx - rr, cy - rr, rr * 2f, rr * 2f));
            }
            g.draw(new Line2D.Float(cx - rDish, cy, cx + rDish, cy));
            g.draw(new Line2D.Float(cx, cy - rDish, cx, cy + rDish));
        }

        // Glaswand der Schale.
        g.setStroke(new BasicStroke(Math.max(1.2f, side * 0.005f)));
        g.setColor(FColors.withAlpha(effectiveRim(), 110));
        g.draw(new Ellipse2D.Float(cx - rDish, cy - rDish, rDish * 2f, rDish * 2f));
        g.setStroke(new BasicStroke(Math.max(0.7f, side * 0.002f)));
        g.setColor(FColors.withAlpha(Color.WHITE, 45));
        float ri = rDish * 0.985f;
        g.draw(new Ellipse2D.Float(cx - ri, cy - ri, ri * 2f, ri * 2f));
    }

    // ----------------------------------------------------------------- Zellen

    private void renderCells(Graphics2D g, int side) {
        int n = model.getCellCount();
        if (cellSx.length < n) {
            cellSx = new float[n];
            cellSy = new float[n];
            cellSr = new float[n];
        }
        Arrays.fill(cellSr, 0, cellSx.length, 0f);
        projectedCount = n;
        if (n == 0) {
            return;
        }

        Mat4 view = viewMatrix();
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), 1f, NEAR, FAR);
        Vec3 camera = cameraPos();
        List<PointLight> lights = lights();

        float camY = cameraHeight();
        float tanHalf = (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2d);
        float focusY = focusWorldY();
        float sharp = sharpHalfRange();

        double min = model.getMinValue();
        double max = model.getMaxValue();

        // Von hinten nach vorne: tiefer liegende Zellen zuerst.
        Integer[] order = new Integer[n];
        final float[] heights = new float[n];
        for (int i = 0; i < n; i++) {
            order[i] = Integer.valueOf(i);
            heights[i] = worldY(model.getCell(i));
        }
        Arrays.sort(order, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                return Float.compare(heights[a.intValue()], heights[b.intValue()]);
            }
        });

        // Kontaktschatten zuerst, damit keine Zelle den Schatten einer anderen ueberdeckt.
        if (showShadows) {
            float k = floorPixelsPerUnit(side);
            float fx = side * 0.5f - panX * k;
            float fy = side * 0.5f - panY * k;
            for (int oi = 0; oi < n; oi++) {
                int i = order[oi].intValue();
                FCell cell = model.getCell(i);
                float r = cellRadius(cell, min, max);
                float wy = heights[i];
                float sx = fx + (float) cell.getDishX() * DISH_RADIUS * k;
                float sy = fy + (float) cell.getDishY() * DISH_RADIUS * k;
                float sr = r * k * (1f + wy * 1.9f);
                float alpha = 0.42f / (1f + wy * 5.5f);
                paintShadow(g, sx + sr * 0.16f, sy + sr * 0.22f, sr * 1.25f, alpha);
            }
        }

        for (int oi = 0; oi < n; oi++) {
            int i = order[oi].intValue();
            FCell cell = model.getCell(i);
            float r = cellRadius(cell, min, max);
            float wy = heights[i];
            float wx = (float) cell.getDishX() * DISH_RADIUS;
            float wz = (float) cell.getDishY() * DISH_RADIUS;

            float[] p = project(view, projection, wx, wy, wz, side);
            if (p == null) {
                continue;
            }
            float screenR = r * (side * 0.5f) / Math.max(0.05f, (camY - wy) * tanHalf);
            cellSx[i] = p[0];
            cellSy[i] = p[1];
            cellSr[i] = screenR;

            // Unschaerfe aus dem Abstand zur Fokusebene.
            float defocus = Math.abs(wy - focusY) / MEDIUM_DEPTH;
            float over = Math.max(0f, defocus / Math.max(1e-3f, sharp) - 1f);
            float blurNorm = Math.min(1f, over);
            float blurPx = blurNorm * Math.min(MAX_BLUR_PX, Math.max(2f, screenR * 0.9f));
            float fade = 1f - 0.30f * blurNorm;

            // Mitose: die Tochter knospt aus der Mutterzelle heraus. Sie startet
            // klein an deren Position und waechst waehrend des Abschnuerens auf
            // ihre endgueltige Groesse und Lage.
            Division div = divisionOf(cell);
            float dwx = wx;
            float dwz = wz;
            float rFactor = 1f;
            float divP = 1f;
            if (div != null) {
                divP = div.progress(divisionAnimationMs);
                float ease = easeOutCubic(divP);
                dwx = div.originX + (wx - div.originX) * ease;
                dwz = div.originZ + (wz - div.originZ) * ease;
                rFactor = 0.34f + 0.66f * ease;
            }

            PhongMaterial material = materialFor(cell, i);
            drawSphere(g, view, projection, camera, lights, material,
                    dwx, wy, dwz, r * rFactor, side, blurPx, fade);

            if (div != null && divP < 1f) {
                // Teilungsfurche: kurzer Lichtring am Abschnuerpunkt zwischen
                // Mutter und Tochter, der mit dem Abstand mitwaechst und dann
                // schnell erlischt.
                float[] mp = project(view, projection,
                        (div.originX + dwx) * 0.5f, wy, (div.originZ + dwz) * 0.5f, side);
                int a = (int) (215 * Math.pow(Math.sin(Math.PI * divP), 1.7d) * fade);
                if (mp != null && a > 4) {
                    float ringR = screenR * (0.55f + 0.70f * divP);
                    g.setStroke(new BasicStroke(Math.max(1f, screenR * 0.13f)));
                    g.setColor(FColors.withAlpha(FTheme.getInstance().getPrimary(), a));
                    g.draw(new Ellipse2D.Float(mp[0] - ringR, mp[1] - ringR, ringR * 2f, ringR * 2f));
                }
            }

            if (i == hoverIndex || i == selectedIndex) {
                paintCellMarker(g, p[0], p[1], screenR, i == selectedIndex);
            }
        }
    }

    /**
     * Rendert eine Kugel in eine eigene Kachel, zeichnet sie bei Bedarf weich
     * und komponiert sie in das Szenenbild.
     *
     * <p>Der Kachel-Ansatz ist der Kern der Fokus-Optik: nur so bekommt jede
     * Zelle ihren <i>eigenen</i> Unschaerferadius, ohne dass das ganze Bild
     * mehrfach gefiltert werden muss.</p>
     */
    private void drawSphere(Graphics2D g, Mat4 view, Mat4 projection,
                            Vec3 camera, List<PointLight> lights, PhongMaterial material,
                            float wx, float wy, float wz, float radius,
                            int side, float blurPx, float alpha) {
        if (radius <= 1e-4f || alpha <= 0.01f) {
            return;
        }
        float[] p = project(view, projection, wx, wy, wz, side);
        if (p == null) {
            return;
        }
        float tanHalf = (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2d);
        float screenR = radius * (side * 0.5f) / Math.max(0.05f, (cameraHeight() - wy) * tanHalf);

        int blur = Math.round(blurPx);
        int pad = blur * 2 + 3;
        int half = (int) Math.ceil(screenR * 1.28f) + pad;
        int x0 = Math.round(p[0]) - half;
        int y0 = Math.round(p[1]) - half;
        int tw = half * 2;
        int th = half * 2;
        if (tw < 2 || th < 2) {
            return;
        }
        // Komplett ausserhalb des Puffers -> nichts zu tun.
        if (x0 + tw < 0 || y0 + th < 0 || x0 > side || y0 > side) {
            return;
        }
        // Absurd grosse Kacheln (extremer Zoom) auf die Puffergroesse begrenzen.
        if (tw > side * 3 || th > side * 3) {
            tw = Math.min(tw, side * 3);
            th = Math.min(th, side * 3);
        }

        BufferedImage tile = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
        float[] z = new float[tw * th];
        Arrays.fill(z, Float.POSITIVE_INFINITY);

        Mat4 tileProj = tileProjection(projection, side, side, x0, y0, tw, th);
        Mat4 modelMat = Mat4.translation(wx, wy, wz).multiply(Mat4.scale(radius, radius, radius));
        PhongShader shader = new PhongShader(material, camera, lights, Color.WHITE, ambientIntensity);
        Rasterizer.render(meshFor(screenR), modelMat, view, tileProj, tile, z, shader);

        if (blur > 0) {
            blurArgb(tile, blur);
        }

        java.awt.Composite old = g.getComposite();
        if (alpha < 0.999f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(alpha, 0f, 1f)));
        }
        g.drawImage(tile, x0, y0, null);
        g.setComposite(old);
    }

    /**
     * Weicher Kontaktschatten. Statt pro Zelle einen {@link RadialGradientPaint}
     * aufzubauen (bei einigen hundert Zellen der teuerste Einzelposten im Frame)
     * wird ein einziges Graustufen-Sprite einmal gerendert und danach nur noch
     * skaliert und mit passender Deckkraft gezeichnet.
     */
    private void paintShadow(Graphics2D g, float cx, float cy, float r, float alpha) {
        if (r < 0.6f || alpha < 0.02f) {
            return;
        }
        if (shadowSprite == null) {
            int n = 64;
            shadowSprite = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = shadowSprite.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            sg.setPaint(new RadialGradientPaint(
                    new Point2D.Float(n * 0.5f, n * 0.5f), n * 0.5f,
                    new float[] { 0f, 0.55f, 1f },
                    new Color[] { new Color(0, 0, 0, 255), new Color(0, 0, 0, 115), new Color(0, 0, 0, 0) }));
            sg.fill(new Ellipse2D.Float(0, 0, n, n));
            sg.dispose();
        }
        java.awt.Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp(alpha, 0f, 0.8f)));
        g.drawImage(shadowSprite, Math.round(cx - r), Math.round(cy - r),
                Math.round(r * 2f), Math.round(r * 2f), null);
        g.setComposite(old);
    }

    private void paintCellMarker(Graphics2D g, float cx, float cy, float r, boolean selected) {
        float rr = r * (selected ? 1.55f : 1.38f) + 3f;
        Color c = selected ? FTheme.getInstance().getPrimary() : FColors.lighten(FTheme.getInstance().getPrimary(), 0.2f);
        int a = selected ? 220 : (int) (90 + 110 * hoverProgress);
        g.setStroke(new BasicStroke(Math.max(1f, r * 0.14f)));
        g.setColor(FColors.withAlpha(c, a));
        if (selected) {
            // Vier Eckwinkel statt geschlossenem Ring — Messmarke statt Deko.
            double[] base = { -Math.PI * 0.75, -Math.PI * 0.25, Math.PI * 0.25, Math.PI * 0.75 };
            for (int i = 0; i < 4; i++) {
                double a0 = base[i] - 0.28;
                g.draw(new java.awt.geom.Arc2D.Double(cx - rr, cy - rr, rr * 2, rr * 2,
                        -Math.toDegrees(a0), -32, java.awt.geom.Arc2D.OPEN));
            }
        } else {
            g.draw(new Ellipse2D.Float(cx - rr, cy - rr, rr * 2f, rr * 2f));
        }
    }

    /** Leichte Truebung des Mediums ueber allem, damit die Tiefe lesbar bleibt. */
    private void paintMedium(Graphics2D g, int side) {
        Color m = effectiveMedium();
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(side * 0.5f, side * 0.42f), side * 0.72f,
                new float[] { 0f, 1f },
                new Color[] { FColors.withAlpha(m, 16), FColors.withAlpha(m, 54) }));
        g.fillRect(0, 0, side, side);
    }

    // ------------------------------------------------------- Linsenverzerrung

    /**
     * Tonnenverzerrung mit chromatischer Aberration zum Rand hin.
     *
     * <p>Gerechnet wird als Gather: fuer jedes Zielpixel im Radius {@code rd}
     * wird die Quelle bei {@code rd * distortionScale(rd)} bilinear abgetastet.
     * Die Skala ist so normiert, dass der Bildrand stehen bleibt und nur die
     * Mitte vergroessert wird &mdash; genau der Eindruck eines Objektivs.</p>
     */
    private BufferedImage applyLens(BufferedImage src) {
        int n = src.getWidth();
        boolean distort = lensDistortion > 0.005f;
        boolean chroma = chromaticAberration > 0.005f;
        if (!distort && !chroma) {
            return src;
        }
        BufferedImage dst = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        int[] s = ((DataBufferInt) src.getRaster().getDataBuffer()).getData();
        int[] d = ((DataBufferInt) dst.getRaster().getDataBuffer()).getData();

        float c = (n - 1) * 0.5f;
        float caAmt = chromaticAberration * 0.020f;

        for (int y = 0; y < n; y++) {
            float ny = (y - c) / c;
            for (int x = 0; x < n; x++) {
                float nx = (x - c) / c;
                float rd = (float) Math.sqrt(nx * nx + ny * ny);
                if (rd > 1.001f) {
                    continue; // ausserhalb des runden Viewports
                }
                float scale = distortionScale(rd);
                int idx = y * n + x;
                // Der Farbsaum waechst mit rd² — innen ist er kleiner als ein
                // halbes Pixel und die zwei Zusatzabtastungen waeren verschenkt.
                if (!chroma || caAmt * rd * rd * c < 0.4f) {
                    d[idx] = sampleBilinear(s, n, c + nx * scale * c, c + ny * scale * c);
                } else {
                    float k = caAmt * rd * rd;
                    int pr = sampleBilinear(s, n, c + nx * scale * (1f + k) * c, c + ny * scale * (1f + k) * c);
                    int pg = sampleBilinear(s, n, c + nx * scale * c, c + ny * scale * c);
                    int pb = sampleBilinear(s, n, c + nx * scale * (1f - k) * c, c + ny * scale * (1f - k) * c);
                    int a = Math.max((pr >>> 24), Math.max((pg >>> 24), (pb >>> 24)));
                    d[idx] = (a << 24) | ((pr >> 16) & 0xFF) << 16 | ((pg >> 8) & 0xFF) << 8 | (pb & 0xFF);
                }
            }
        }
        return dst;
    }

    /**
     * Abbildung Ziel-&gt;Quelle der Tonnenverzerrung, normiert auf
     * {@code scale(1) == 1} (der Bildrand bleibt stehen).
     */
    private float distortionScale(float rd) {
        if (lensDistortion <= 0.005f) {
            return 1f;
        }
        float k = lensDistortion * 0.42f;
        return (1f + k * rd * rd) / (1f + k);
    }

    private static int sampleBilinear(int[] src, int n, float fx, float fy) {
        if (fx < 0f) {
            fx = 0f;
        }
        if (fy < 0f) {
            fy = 0f;
        }
        if (fx > n - 1.001f) {
            fx = n - 1.001f;
        }
        if (fy > n - 1.001f) {
            fy = n - 1.001f;
        }
        int x0 = (int) fx;
        int y0 = (int) fy;
        int x1 = Math.min(x0 + 1, n - 1);
        int y1 = Math.min(y0 + 1, n - 1);
        float tx = fx - x0;
        float ty = fy - y0;

        int p00 = src[y0 * n + x0];
        int p10 = src[y0 * n + x1];
        int p01 = src[y1 * n + x0];
        int p11 = src[y1 * n + x1];

        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            float v0 = ((p00 >>> shift) & 0xFF) * (1 - tx) + ((p10 >>> shift) & 0xFF) * tx;
            float v1 = ((p01 >>> shift) & 0xFF) * (1 - tx) + ((p11 >>> shift) & 0xFF) * tx;
            int v = (int) (v0 * (1 - ty) + v1 * ty + 0.5f);
            out |= (v & 0xFF) << shift;
        }
        return out;
    }

    // ------------------------------------------------------------- Weichzeichner

    /**
     * Separabler Box-Blur auf einem ARGB-Bild, gerechnet in vormultipliziertem
     * Alpha (sonst franst jede Zelle mit dunklen Halos aus).
     *
     * <p>Bewusst nur <i>ein</i> Durchgang statt zweier: ein echtes Objektiv
     * erzeugt als Zerstreuungskreis eine Scheibe, keine Gaussglocke. Der
     * einfache Kasten kommt dem naeher als die zweifach gefaltete Variante —
     * und kostet die Haelfte.</p>
     */
    static void blurArgb(BufferedImage img, int radius) {
        if (radius < 1) {
            return;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();

        float[] a = new float[w * h];
        float[] r = new float[w * h];
        float[] gg = new float[w * h];
        float[] b = new float[w * h];
        for (int i = 0; i < px.length; i++) {
            int v = px[i];
            float av = (v >>> 24) / 255f;
            a[i] = av;
            r[i] = ((v >> 16) & 0xFF) * av;
            gg[i] = ((v >> 8) & 0xFF) * av;
            b[i] = (v & 0xFF) * av;
        }
        float[] ta = new float[w * h];
        float[] tr = new float[w * h];
        float[] tg = new float[w * h];
        float[] tb = new float[w * h];

        boxH(a, ta, w, h, radius);
        boxH(r, tr, w, h, radius);
        boxH(gg, tg, w, h, radius);
        boxH(b, tb, w, h, radius);
        boxV(ta, a, w, h, radius);
        boxV(tr, r, w, h, radius);
        boxV(tg, gg, w, h, radius);
        boxV(tb, b, w, h, radius);

        for (int i = 0; i < px.length; i++) {
            float av = a[i];
            int ai = (int) (av * 255f + 0.5f);
            if (ai <= 0) {
                px[i] = 0;
                continue;
            }
            if (ai > 255) {
                ai = 255;
            }
            int ri = clampByte(r[i] / av);
            int gi = clampByte(gg[i] / av);
            int bi = clampByte(b[i] / av);
            px[i] = (ai << 24) | (ri << 16) | (gi << 8) | bi;
        }
    }

    private static void boxH(float[] src, float[] dst, int w, int h, int radius) {
        float inv = 1f / (radius * 2 + 1);
        for (int y = 0; y < h; y++) {
            int row = y * w;
            float sum = 0f;
            for (int i = -radius; i <= radius; i++) {
                sum += src[row + clampIdx(i, w)];
            }
            for (int x = 0; x < w; x++) {
                dst[row + x] = sum * inv;
                sum += src[row + clampIdx(x + radius + 1, w)] - src[row + clampIdx(x - radius, w)];
            }
        }
    }

    private static void boxV(float[] src, float[] dst, int w, int h, int radius) {
        float inv = 1f / (radius * 2 + 1);
        for (int x = 0; x < w; x++) {
            float sum = 0f;
            for (int i = -radius; i <= radius; i++) {
                sum += src[clampIdx(i, h) * w + x];
            }
            for (int y = 0; y < h; y++) {
                dst[y * w + x] = sum * inv;
                sum += src[clampIdx(y + radius + 1, h) * w + x] - src[clampIdx(y - radius, h) * w + x];
            }
        }
    }

    private static int clampIdx(int i, int n) {
        return i < 0 ? 0 : (i >= n ? n - 1 : i);
    }

    private static int clampByte(float v) {
        int i = (int) (v + 0.5f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }

    // =============================================================== Zeichnen

    @Override
    protected void paintComponent(Graphics gr) {
        Graphics2D g = (Graphics2D) gr.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float r = viewportRadius();

            if (dirty || frame == null) {
                renderNow();
            }

            // Aussenflaeche: das Gehaeuse rund um das Objektiv.
            FTheme theme = FTheme.getInstance();
            g.setColor(FColors.darken(theme.getBackground(), 0.35f));
            g.fillRect(0, 0, w, h);

            Shape lens = new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f);
            Graphics2D lg = (Graphics2D) g.create();
            lg.clip(lens);
            lg.drawImage(frame, Math.round(cx - r), Math.round(cy - r),
                    Math.round(r * 2f), Math.round(r * 2f), null);
            paintVignette(lg, cx, cy, r);
            if (showReticle) {
                paintReticle(lg, cx, cy, r);
            }
            lg.dispose();

            paintObjectiveRing(g, cx, cy, r);
            paintHud(g, cx, cy, r);
        } finally {
            g.dispose();
        }
    }

    private void paintVignette(Graphics2D g, float cx, float cy, float r) {
        if (vignette <= 0.01f) {
            return;
        }
        int outer = (int) clamp(215f * vignette, 0f, 240f);
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, cy), r,
                new float[] { 0.52f, 0.80f, 1f },
                new Color[] { new Color(0, 0, 0, 0),
                        new Color(0, 0, 0, (int) (outer * 0.30f)),
                        new Color(0, 0, 0, outer) }));
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));
    }

    private void paintReticle(Graphics2D g, float cx, float cy, float r) {
        Color c = FColors.withAlpha(FTheme.getInstance().getPrimary(), 70);
        g.setColor(c);
        g.setStroke(new BasicStroke(1f));
        float gap = r * 0.045f;
        float arm = r * 0.14f;
        g.draw(new Line2D.Float(cx - gap - arm, cy, cx - gap, cy));
        g.draw(new Line2D.Float(cx + gap, cy, cx + gap + arm, cy));
        g.draw(new Line2D.Float(cx, cy - gap - arm, cx, cy - gap));
        g.draw(new Line2D.Float(cx, cy + gap, cx, cy + gap + arm));

        // Strichplatte: feine Teilung entlang der Horizontalen.
        g.setColor(FColors.withAlpha(FTheme.getInstance().getPrimary(), 45));
        for (int i = -8; i <= 8; i++) {
            if (i == 0) {
                continue;
            }
            float x = cx + i * r * 0.075f;
            float len = (i % 5 == 0) ? r * 0.030f : r * 0.016f;
            g.draw(new Line2D.Float(x, cy - len, x, cy + len));
        }
    }

    private void paintObjectiveRing(Graphics2D g, float cx, float cy, float r) {
        FTheme theme = FTheme.getInstance();
        // Glasfase des Objektivs.
        g.setStroke(new BasicStroke(Math.max(2.4f, r * 0.030f)));
        g.setColor(FColors.withAlpha(effectiveRim(), 190));
        g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f));

        g.setStroke(new BasicStroke(Math.max(1f, r * 0.010f)));
        g.setColor(FColors.withAlpha(Color.WHITE, 60));
        float ri = r - Math.max(2.4f, r * 0.030f) * 0.5f;
        g.draw(new Ellipse2D.Float(cx - ri, cy - ri, ri * 2f, ri * 2f));

        // Aussenglow.
        float go = r * 1.10f;
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, cy), go,
                new float[] { 0.90f, 1f },
                new Color[] { FColors.withAlpha(theme.getGlow(), 60), FColors.withAlpha(theme.getGlow(), 0) }));
        g.fill(new Ellipse2D.Float(cx - go, cy - go, go * 2f, go * 2f));
    }

    private void paintHud(Graphics2D g, float cx, float cy, float r) {
        FTheme theme = FTheme.getInstance();
        Font small = theme.getFont(FFontRole.CAPTION);
        g.setFont(small);
        FontMetrics fm = g.getFontMetrics();

        // Vergroesserung oben links im Gehaeuse.
        String magText = new DecimalFormat("0.0").format(magnification) + "×";
        drawChip(g, 10, 10, magText, theme.getPrimary());

        if (showScaleBar) {
            paintScaleBar(g, cx, cy, r, fm);
        }
        if (showFocusIndicator) {
            paintFocusIndicator(g, cx, cy, r);
        }

        // Zellzahl unten links.
        String cells = model.getCellCount() + " Zellen";
        int th = fm.getHeight();
        drawChip(g, 10, getHeight() - th - 14, cells, theme.getTextMuted());
    }

    private void drawChip(Graphics2D g, int x, int y, String text, Color accent) {
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        int th = fm.getHeight();
        int padX = 8;
        int padY = 4;
        RoundRectangle2D chip = new RoundRectangle2D.Float(x, y, tw + padX * 2, th + padY * 2, 9, 9);
        g.setColor(FColors.withAlpha(FTheme.getInstance().getSurface(), 190));
        g.fill(chip);
        g.setStroke(new BasicStroke(1f));
        g.setColor(FColors.withAlpha(accent, 120));
        g.draw(chip);
        g.setColor(FTheme.getInstance().getText());
        g.drawString(text, x + padX, y + padY + fm.getAscent());
    }

    /** Massstab: Laenge einer 0,2-Schalenradius-Strecke bei aktueller Vergroesserung. */
    private void paintScaleBar(Graphics2D g, float cx, float cy, float r, FontMetrics fm) {
        float k = 2f * r / (2f * cameraHeight() * (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2d));
        float unit = 0.2f;
        float px = unit * DISH_RADIUS * k;
        // Auf eine gut ablesbare Balkenlaenge einschwingen.
        while (px > r * 0.7f) {
            unit *= 0.5f;
            px *= 0.5f;
        }
        while (px < r * 0.18f) {
            unit *= 2f;
            px *= 2f;
        }
        float bx = cx + r * 0.62f - px;
        float by = cy + r * 0.80f;
        if (bx < 6) {
            bx = 6;
        }
        g.setStroke(new BasicStroke(2f));
        g.setColor(FColors.withAlpha(FTheme.getInstance().getText(), 190));
        g.draw(new Line2D.Float(bx, by, bx + px, by));
        g.draw(new Line2D.Float(bx, by - 4, bx, by + 4));
        g.draw(new Line2D.Float(bx + px, by - 4, bx + px, by + 4));
        String label = new DecimalFormat("0.##").format(unit) + " R";
        g.drawString(label, bx + px * 0.5f - fm.stringWidth(label) * 0.5f, by - 7);
    }

    /** Senkrechter Fokusbalken: wo im Medium liegt die Schaerfeebene? */
    private void paintFocusIndicator(Graphics2D g, float cx, float cy, float r) {
        FTheme theme = FTheme.getInstance();
        float barH = r * 0.72f;
        // Bewusst innerhalb des Objektivkreises: bei quadratischer Komponente
        // gibt es keinen Rand, in dem der Balken sonst Platz haette.
        float x = cx + r * 0.855f;
        float y0 = cy - barH * 0.5f;

        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(FColors.withAlpha(theme.getSurface(), 200));
        g.draw(new Line2D.Float(x, y0, x, y0 + barH));

        // Schaerfentiefe als heller Abschnitt.
        float sharp = clamp(sharpHalfRange(), 0.01f, 1f);
        float centerT = (1f - (focusPlane * 0.5f + 0.5f));
        float half = sharp * 0.5f;
        float t0 = clamp(centerT - half, 0f, 1f);
        float t1 = clamp(centerT + half, 0f, 1f);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(FColors.withAlpha(theme.getPrimary(), 150));
        g.draw(new Line2D.Float(x, y0 + barH * t0, x, y0 + barH * t1));

        // Fokusebene selbst.
        float fy = y0 + barH * centerT;
        g.setStroke(new BasicStroke(2f));
        g.setColor(theme.getPrimary());
        g.draw(new Line2D.Float(x - 7, fy, x + 7, fy));

        // Endmarken statt Beschriftung: Text wuerde hier im Bildfeld liegen und
        // die Praeparatansicht zukleistern.
        g.setStroke(new BasicStroke(1.4f));
        g.setColor(FColors.withAlpha(theme.getTextMuted(), 170));
        g.draw(new Line2D.Float(x - 4, y0, x + 4, y0));
        g.draw(new Line2D.Float(x - 4, y0 + barH, x + 4, y0 + barH));
    }

    // ============================================================= Geometrie

    private float viewportRadius() {
        int w = Math.max(2, getWidth() > 1 ? getWidth() : getPreferredSize().width);
        int h = Math.max(2, getHeight() > 1 ? getHeight() : getPreferredSize().height);
        return Math.max(24f, Math.min(w, h) * 0.5f - 8f);
    }

    private float cameraHeight() {
        return BASE_HEIGHT / Math.max(0.2f, magnification);
    }

    private Vec3 cameraPos() {
        return new Vec3(panX, cameraHeight(), panY);
    }

    private Mat4 viewMatrix() {
        Vec3 eye = cameraPos();
        // up = -Z, damit +Z auf dem Bildschirm nach unten zeigt (Draufsicht).
        return Mat4.lookAt(eye, new Vec3(panX, 0f, panY), new Vec3(0f, 0f, -1f));
    }

    /**
     * Key- und Fill-Light der Mikroskop-Beleuchtung.
     *
     * <p>Die Lichtfarben sind bewusst nur <i>angehauchtes</i> Tuerkis bzw.
     * Weinrot und nicht die vollen Themefarben: bei gesaettigten Lichtern
     * multipliziert sich die Lichtfarbe mit der Zellfarbe und alle Kategorien
     * sehen gleich tuerkis aus. Mit ueberwiegend neutralem Licht bleibt die
     * Kategoriefarbe lesbar, waehrend die Szene trotzdem im F-Stil getoent
     * ist.</p>
     *
     * <p>Feste Lichthoehen relativ zur Schale halten die Ausleuchtung ueber
     * alle Zoomstufen konstant. Kaum Abstandsdaempfung — die Szene ist nur
     * ~2 Einheiten breit, physikalisches 1/d² wuerde sie absaufen lassen.</p>
     */
    private List<PointLight> lights() {
        FTheme theme = FTheme.getInstance();
        Color key = FColors.blend(theme.getPrimary(), Color.WHITE, 0.62f);
        Color fill = FColors.blend(theme.getAccent(), Color.WHITE, 0.50f);
        List<PointLight> l = new ArrayList<PointLight>(2);
        l.add(new PointLight(new Vec3(panX - 1.35f, 1.55f, panY - 1.15f), key,
                keyLightIntensity, 1f, 0.02f, 0f));
        l.add(new PointLight(new Vec3(panX + 1.45f, 1.05f, panY + 1.25f), fill,
                fillLightIntensity, 1f, 0.02f, 0f));
        return l;
    }

    /** Pixel pro Welteinheit in der Schalenebene (y = 0). */
    private float floorPixelsPerUnit(int side) {
        return (side * 0.5f) / (cameraHeight() * (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2d));
    }

    /** Welteinheiten pro Komponentenpixel in der Schalenebene — fuer das Verschieben. */
    private float worldPerComponentPixel() {
        float r = viewportRadius();
        return (cameraHeight() * (float) Math.tan(Math.toRadians(FOV_Y_DEG) / 2d)) / r;
    }

    private float worldY(FCell cell) {
        return MEDIUM_FLOOR + (float) ((cell.getDepth() + 1d) * 0.5d) * MEDIUM_DEPTH;
    }

    private float focusWorldY() {
        return MEDIUM_FLOOR + (focusPlane * 0.5f + 0.5f) * MEDIUM_DEPTH;
    }

    /**
     * Halbe Breite des scharfen Bereichs, normiert auf die Medienhoehe. Die
     * Schaerfentiefe faellt mit der Vergroesserung (Exponent 0,7 kommt der
     * realen Objektivkennlinie nahe genug und fuehlt sich richtig an).
     */
    private float sharpHalfRange() {
        return clamp(depthOfField / (float) Math.pow(Math.max(0.2f, magnification), 0.7d), 0.01f, 2f);
    }

    private float cellRadius(FCell cell, double min, double max) {
        double span = max - min;
        double t = (span > 1e-9d) ? (cell.getValue() - min) / span : 0.5d;
        t = t < 0d ? 0d : (t > 1d ? 1d : t);
        // Wurzelkennlinie: die Kreisflaeche waechst linear mit dem Messwert.
        float f = (float) Math.sqrt(t);
        return minCellRadius + (maxCellRadius - minCellRadius) * f;
    }

    private Color colorFor(FCell cell, int index) {
        if (cell.getColor() != null) {
            return cell.getColor();
        }
        Color[] pal = (categoryPalette != null && categoryPalette.length > 0) ? categoryPalette : DEFAULT_PALETTE;
        int ci = model.indexOfCategory(cell.getCategory());
        if (ci < 0) {
            ci = index;
        }
        return pal[Math.abs(ci) % pal.length];
    }

    private PhongMaterial materialFor(FCell cell, int index) {
        return cell.getStatus().material(colorFor(cell, index),
                FColors.lighten(FTheme.getInstance().getPrimary(), 0.72f));
    }

    /**
     * Kugelnetz passend zur Bildschirmgroesse der Zelle (Level of Detail).
     *
     * <p>Eine Zelle mit 5 px Radius braucht kein 14x21-Netz — bei einigen
     * hundert Zellen macht das den Unterschied zwischen fluessig und zaeh. Die
     * Netze werden pro Detailstufe zwischengespeichert, {@link #cellDetail}
     * bleibt die Obergrenze.</p>
     */
    private Mesh meshFor(float screenRadius) {
        int cap = Math.max(6, Math.min(48, cellDetail));
        int detail = (int) Math.round(Math.sqrt(Math.max(1f, screenRadius)) * 3.4d);
        detail = Math.max(6, Math.min(cap, detail));
        detail = (detail + 1) & ~1; // gerade Stufen -> weniger Cache-Eintraege
        if (meshCache == null || meshCacheCap != cap) {
            meshCache = new Mesh[49];
            meshCacheCap = cap;
        }
        Mesh m = meshCache[detail];
        if (m == null) {
            m = MeshFactory.sphere(1f, detail, detail * 3 / 2);
            meshCache[detail] = m;
        }
        return m;
    }

    /** Projiziert einen Weltpunkt in Pufferpixel; {@code null} hinter der Kamera. */
    private float[] project(Mat4 view, Mat4 projection, float wx, float wy, float wz, int side) {
        Vec3 v = view.transform(new Vec3(wx, wy, wz), 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(v, 1f);
        if (clip.w <= 1e-5f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        return new float[] {
                (ndc.x * 0.5f + 0.5f) * side,
                (1f - (ndc.y * 0.5f + 0.5f)) * side
        };
    }

    /**
     * Baut aus der Vollbild-Projektion eine Projektion, die exakt den
     * Bildausschnitt {@code (x0, y0, tw, th)} auf eine {@code tw x th} grosse
     * Kachel abbildet.
     *
     * <p>Herleitung: der Rasterizer rechnet {@code sx = (ndc.x*0.5+0.5)*W}.
     * Damit derselbe Weltpunkt in der Kachel bei {@code sx - x0} landet, muss
     * {@code ndc' = ndc * (W/tw) + (W - 2*x0 - tw)/tw} gelten. Das ist eine
     * reine Skalierung plus eine Verschiebung in der w-Spalte &mdash; also
     * {@code T * S * P} und damit ein ganz normales Off-Axis-Frustum.</p>
     */
    private static Mat4 tileProjection(Mat4 projection, int fullW, int fullH,
                                       int x0, int y0, int tw, int th) {
        float sx = (float) fullW / tw;
        float sy = (float) fullH / th;
        float ox = (fullW - 2f * x0 - tw) / tw;
        float oy = (th - fullH + 2f * y0) / th;
        return Mat4.translation(ox, oy, 0f)
                .multiply(Mat4.scale(sx, sy, 1f))
                .multiply(projection);
    }

    /**
     * Regelt die Renderaufloesung nach der gemessenen Framedauer.
     *
     * <p>Bewusst traege beim Absenken (erst nach drei zu langsamen Frames in
     * Folge) und schnell beim Anheben: die ersten Durchlaeufe nach dem Start
     * sind allein durch die JIT-Aufwaermphase langsam, und eine einmal
     * abgesenkte Aufloesung wuerde sich sonst dauerhaft festbeissen.</p>
     */
    private void adjustAdaptiveScale(long millis) {
        if (millis > 45) {
            slowFrames++;
            if (slowFrames >= 3 && adaptiveScale > 0.45f) {
                adaptiveScale = Math.max(0.45f, adaptiveScale - 0.10f);
                slowFrames = 0;
            }
        } else {
            slowFrames = 0;
            if (millis < 22 && adaptiveScale < 1f) {
                adaptiveScale = Math.min(1f, adaptiveScale + 0.06f);
            }
        }
    }

    private Division divisionOf(FCell cell) {
        for (int i = 0; i < divisions.size(); i++) {
            if (divisions.get(i).cell == cell) {
                return divisions.get(i);
            }
        }
        return null;
    }

    private int indexOf(FCell cell) {
        for (int i = 0, n = model.getCellCount(); i < n; i++) {
            if (model.getCell(i) == cell) {
                return i;
            }
        }
        return -1;
    }

    private static float easeOutCubic(float t) {
        float u = 1f - clamp(t, 0f, 1f);
        return 1f - u * u * u;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ================================================================ Farben

    private Color effectiveDish() {
        if (dishColor != null) {
            return dishColor;
        }
        FTheme t = FTheme.getInstance();
        return FColors.blend(FColors.darken(t.getBackground(), 0.55f), t.getPrimary(), 0.16f);
    }

    private Color effectiveMedium() {
        if (mediumColor != null) {
            return mediumColor;
        }
        return FColors.blend(FTheme.getInstance().getPrimary(), Color.BLACK, 0.45f);
    }

    private Color effectiveRim() {
        return (rimColor != null) ? rimColor : FTheme.getInstance().getGlassRim();
    }

    private Color effectiveGrid() {
        return (gridColor != null) ? gridColor : FTheme.getInstance().getPrimary();
    }

    // ============================================================== Tooltips

    private void updateTooltipInstallation() {
        FTooltipManager mgr = FTooltipManager.getInstance();
        mgr.uninstall(this);
        if (!showTooltip) {
            return;
        }
        mgr.install(this, new FTooltipManager.ContentSupplier() {
            @Override
            public FTooltipContent getContent(MouseEvent e) {
                int idx = cellAt(e.getX(), e.getY());
                if (idx < 0) {
                    return null;
                }
                FCell c = model.getCell(idx);
                String unit = model.getValueUnit();
                FTooltipContent tc = new FTooltipContent()
                        .withHeader(c.displayName())
                        .withAccent(colorFor(c, idx))
                        .addLine("Wert: " + valueFormat.format(c.getValue()) + (unit != null ? " " + unit : ""))
                        .addLine("Status: " + c.getStatus().getDisplayName()
                                + (c.getStatus().isGlossy() ? " (glaenzend)" : " (matt)"));
                if (c.getCategory() != null) {
                    tc.addLine("Kategorie: " + c.getCategory());
                }
                tc.addLine("Fokusabstand: "
                        + new DecimalFormat("0.00").format(Math.abs(worldY(c) - focusWorldY()) / MEDIUM_DEPTH));
                return tc;
            }
        });
    }

    // ============================================================= Listener

    public void addFDataMicroscopeListener(FDataMicroscopeListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeFDataMicroscopeListener(FDataMicroscopeListener l) {
        listeners.remove(l);
    }

    private void fireDishRendered(int cells, long millis) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).dishRendered(cells, millis);
        }
    }

    private void fireCellSelected(int index, FCell cell) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).cellSelected(index, cell);
        }
    }

    private void fireCellHovered(int index, FCell cell) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).cellHovered(index, cell);
        }
    }

    private void fireFocusChanged() {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).focusChanged(focusPlane, magnification);
        }
    }

    private void fireCellDivided(int index, FCell cell) {
        for (int i = 0; i < listeners.size(); i++) {
            listeners.get(i).cellDivided(index, cell);
        }
    }

    // ========================================================= Getter/Setter

    /** Vergroesserung (0,5 .. 8). Steuert Kamerahoehe und Schaerfentiefe. */
    public float getMagnification() {
        return magnification;
    }

    public void setMagnification(float v) {
        float nv = clamp(v, 0.5f, 8f);
        if (nv == magnification) {
            return;
        }
        magnification = nv;
        dirty = true;
        fireFocusChanged();
        ensureRunning();
        repaint();
    }

    /** Fokusebene: -1 = Schalenboden, +1 = Medienoberflaeche. */
    public float getFocusPlane() {
        return focusPlane;
    }

    public void setFocusPlane(float v) {
        float nv = clamp(v, -1f, 1f);
        if (nv == focusPlane) {
            return;
        }
        focusPlane = nv;
        dirty = true;
        fireFocusChanged();
        ensureRunning();
        repaint();
    }

    /** Schaerfentiefe bei Vergroesserung 1 (0,05 .. 2). */
    public float getDepthOfField() {
        return depthOfField;
    }

    public void setDepthOfField(float v) {
        depthOfField = clamp(v, 0.05f, 2f);
        dirty = true;
        repaint();
    }

    /** Staerke der Tonnenverzerrung am Rand (0 = aus, 1 = maximal). */
    public float getLensDistortion() {
        return lensDistortion;
    }

    public void setLensDistortion(float v) {
        lensDistortion = clamp(v, 0f, 1f);
        dirty = true;
        repaint();
    }

    /** Chromatische Aberration am Rand (0 = aus, 1 = maximal). */
    public float getChromaticAberration() {
        return chromaticAberration;
    }

    public void setChromaticAberration(float v) {
        chromaticAberration = clamp(v, 0f, 1f);
        dirty = true;
        repaint();
    }

    /** Staerke der Randabdunklung (0 = aus, 1 = maximal). */
    public float getVignette() {
        return vignette;
    }

    public void setVignette(float v) {
        vignette = clamp(v, 0f, 1f);
        repaint();
    }

    /** Grundhelligkeit der unbeleuchteten Seite (0 .. 1). */
    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float v) {
        ambientIntensity = clamp(v, 0f, 1f);
        dirty = true;
        repaint();
    }

    /** Staerke des tuerkisen Hauptlichts (0 .. 4). */
    public float getKeyLightIntensity() {
        return keyLightIntensity;
    }

    public void setKeyLightIntensity(float v) {
        keyLightIntensity = clamp(v, 0f, 4f);
        dirty = true;
        repaint();
    }

    /** Staerke des weinroten Gegenlichts (0 .. 4). */
    public float getFillLightIntensity() {
        return fillLightIntensity;
    }

    public void setFillLightIntensity(float v) {
        fillLightIntensity = clamp(v, 0f, 4f);
        dirty = true;
        repaint();
    }

    /** Zellradius beim kleinsten Messwert, in Schalenradien. */
    public float getMinCellRadius() {
        return minCellRadius;
    }

    public void setMinCellRadius(float v) {
        minCellRadius = clamp(v, 0.004f, 0.4f);
        dirty = true;
        repaint();
    }

    /** Zellradius beim groessten Messwert, in Schalenradien. */
    public float getMaxCellRadius() {
        return maxCellRadius;
    }

    public void setMaxCellRadius(float v) {
        maxCellRadius = clamp(v, 0.006f, 0.6f);
        dirty = true;
        repaint();
    }

    /** Tessellierung der Zellkugeln (6 .. 48 Stacks). */
    public int getCellDetail() {
        return cellDetail;
    }

    public void setCellDetail(int v) {
        cellDetail = Math.max(6, Math.min(48, v));
        dirty = true;
        repaint();
    }

    /** Weiche Kontaktschatten der Zellen auf dem Schalenboden. */
    public boolean isShowShadows() {
        return showShadows;
    }

    public void setShowShadows(boolean b) {
        showShadows = b;
        dirty = true;
        repaint();
    }

    /** Dauer der Zellteilungs-Animation in Millisekunden (0 = aus). */
    public int getDivisionAnimationMs() {
        return divisionAnimationMs;
    }

    public void setDivisionAnimationMs(int v) {
        divisionAnimationMs = Math.max(0, v);
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void setShowGrid(boolean b) {
        showGrid = b;
        dirty = true;
        repaint();
    }

    /** Feine Kornstruktur des Naehrmediums. */
    public boolean isShowSpeckles() {
        return showSpeckles;
    }

    public void setShowSpeckles(boolean b) {
        showSpeckles = b;
        dirty = true;
        repaint();
    }

    /** Strichplatte in der Bildmitte. */
    public boolean isShowReticle() {
        return showReticle;
    }

    public void setShowReticle(boolean b) {
        showReticle = b;
        repaint();
    }

    public boolean isShowScaleBar() {
        return showScaleBar;
    }

    public void setShowScaleBar(boolean b) {
        showScaleBar = b;
        repaint();
    }

    /** Senkrechter Balken mit Fokusebene und Schaerfentiefe. */
    public boolean isShowFocusIndicator() {
        return showFocusIndicator;
    }

    public void setShowFocusIndicator(boolean b) {
        showFocusIndicator = b;
        repaint();
    }

    /** Zoomen, Verschieben und Zellauswahl per Maus. */
    public boolean isInteractive() {
        return interactive;
    }

    public void setInteractive(boolean b) {
        interactive = b;
        updateCursor();
    }

    /** Glas-Popup beim Ueberfahren einer Zelle. */
    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean b) {
        if (showTooltip == b) {
            return;
        }
        showTooltip = b;
        updateTooltipInstallation();
    }

    /** Animationen (Hover, Zellteilung). */
    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean b) {
        animated = b;
        if (!b) {
            divisions.clear();
            stopTimer();
        } else {
            ensureRunning();
        }
    }

    /** Renderaufloesung relativ zum Viewport (0,25 .. 1). */
    public float getRenderScale() {
        return renderScale;
    }

    public void setRenderScale(float v) {
        renderScale = clamp(v, 0.25f, 1f);
        dirty = true;
        repaint();
    }

    /** Verschiebung der Schale entlang X, in Welteinheiten. */
    public float getPanX() {
        return panX;
    }

    public void setPanX(float v) {
        setPan(v, panY);
    }

    /** Verschiebung der Schale entlang Y, in Welteinheiten. */
    public float getPanY() {
        return panY;
    }

    public void setPanY(float v) {
        setPan(panX, v);
    }

    /** Setzt beide Verschiebungsachsen und begrenzt sie auf die Schalenumgebung. */
    public void setPan(float x, float y) {
        float lim = DISH_RADIUS * 1.25f;
        float nx = clamp(x, -lim, lim);
        float ny = clamp(y, -lim, lim);
        if (nx == panX && ny == panY) {
            return;
        }
        panX = nx;
        panY = ny;
        dirty = true;
        ensureRunning();
        repaint();
    }

    /** Farbe des Schalenbodens; {@code null} = aus dem Theme ableiten. */
    public Color getDishColor() {
        return dishColor;
    }

    public void setDishColor(Color c) {
        dishColor = c;
        dirty = true;
        repaint();
    }

    /** Farbe der Medientruebung; {@code null} = aus dem Theme ableiten. */
    public Color getMediumColor() {
        return mediumColor;
    }

    public void setMediumColor(Color c) {
        mediumColor = c;
        dirty = true;
        repaint();
    }

    /** Farbe von Objektivfase und Schalenwand; {@code null} = aus dem Theme. */
    public Color getRimColor() {
        return rimColor;
    }

    public void setRimColor(Color c) {
        rimColor = c;
        dirty = true;
        repaint();
    }

    /** Farbe von Gitter und Korn; {@code null} = aus dem Theme. */
    public Color getGridColor() {
        return gridColor;
    }

    public void setGridColor(Color c) {
        gridColor = c;
        dirty = true;
        repaint();
    }

    /** Kategoriepalette. Kopie beim Setzen und Holen — kein geteiltes Array. */
    public Color[] getCategoryPalette() {
        return categoryPalette.clone();
    }

    public void setCategoryPalette(Color[] palette) {
        categoryPalette = (palette != null && palette.length > 0)
                ? palette.clone() : DEFAULT_PALETTE.clone();
        dirty = true;
        repaint();
    }

    /** Index der aktuell ausgewaehlten Zelle oder -1. */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        selectedIndex = (index >= 0 && index < model.getCellCount()) ? index : -1;
        repaint();
    }

    /** Index der Zelle unter dem Mauszeiger oder -1. */
    public int getHoveredIndex() {
        return hoverIndex;
    }

    /** Letztes gerendertes Bild (nach Linsenverzerrung) — nuetzlich fuer Export/Tests. */
    public BufferedImage getRenderedFrame() {
        if (frame == null) {
            renderNow();
        }
        return frame;
    }

    // =============================================================== Hilfstyp

    /** Laufende Zellteilungs-Animation einer neu eingetroffenen Zelle. */
    private static final class Division {

        final FCell cell;
        final long startNanos;
        /** Weltposition der vermuteten Mutterzelle — dort beginnt die Knospung. */
        final float originX;
        final float originZ;

        Division(FCell cell, long startNanos, float originX, float originZ) {
            this.cell = cell;
            this.startNanos = startNanos;
            this.originX = originX;
            this.originZ = originZ;
        }

        float progress(int durationMs) {
            if (durationMs <= 0) {
                return 1f;
            }
            float p = (float) ((System.nanoTime() - startNanos) / 1e6d / durationMs);
            return p < 0f ? 0f : (p > 1f ? 1f : p);
        }
    }
}
