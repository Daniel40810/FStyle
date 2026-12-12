package com.dan.fdataterrain;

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
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * <b>FDataTerrain</b> — Matrixdaten als Phong-beleuchtete 3D-Geländeoberfläche.
 *
 * <p>Jede Zelle des {@link FTerrainModel} wird zu einem Gitterpunkt einer geschlossenen,
 * glatt schattierten Höhenkarte: der normierte Wert bestimmt die Höhe, die Farbe kommt aus
 * einer {@link FTerrainColorRamp} (eingebaute {@link FTerrainPalette} oder ColorAdmin-Palette
 * via {@link FTerrainPaletteAdapter}). Ein Richtungs-Schlüssellicht wirft mit Shadow-Map
 * echte Schatten in die Täler — dadurch wird die Datenstruktur auch dort lesbar, wo eine
 * flache Heatmap nur Farbnuancen zeigt.</p>
 *
 * <p><b>Interaktion:</b> Ziehen orbitiert die Kamera, Mausrad zoomt, Doppelklick setzt die
 * Ansicht zurück. Beim Überfahren wird die getroffene Zelle per Ray-Marching gegen das
 * Höhenfeld bestimmt, hervorgehoben und in einem Glas-Overlay mit Zeilen-/Spaltenlabel und
 * Rohwert angezeigt.</p>
 *
 * <p><b>Rendering:</b> vollständig CPU-seitig über {@code com.dan.rayphong}, synchron auf dem
 * EDT. Mit {@link #setAdaptiveQuality(boolean)} (Standard {@code true}) schaltet die
 * Komponente während des Ziehens automatisch auf {@link FTerrainQuality#DRAFT} und rendert
 * erst beim Loslassen wieder in voller Qualität — das hält den Orbit auch bei großen Matrizen
 * flüssig.</p>
 *
 * <pre>
 * FDataTerrain terrain = new FDataTerrain();
 * terrain.setModel(new DefaultFTerrainModel(correlationMatrix));
 * terrain.setPalette(FTerrainPalette.DIVERGING);
 * terrain.setShowGrid(true);
 * </pre>
 */
public class FDataTerrain extends JComponent {

    // ---- Feste Szenen-Geometrie --------------------------------------

    /** Weltausdehnung der längeren Matrixachse. */
    private static final float EXTENT = 4.0f;
    private static final float BASE_DEPTH = 0.35f;
    private static final float NEAR = 0.1f;
    private static final float FAR = 120f;
    private static final float FOV_Y_DEG = 46f;
    private static final float MIN_PITCH = 0.06f;
    private static final float MAX_PITCH = 1.45f;
    private static final float MIN_DISTANCE = 2.4f;
    private static final float MAX_DISTANCE = 22f;

    private static final float DEFAULT_YAW = 0.72f;
    private static final float DEFAULT_PITCH = 0.62f;
    private static final float DEFAULT_DISTANCE = 6.9f;

    /** Animations-Phasen der Aufbau-Animation (Overshoot + Einschwingen). */
    private enum Phase { IDLE, RISE, SETTLE }

    // ---- Daten & Darstellung ------------------------------------------

    private FTerrainModel model;
    private FTerrainField field;

    private FTerrainPalette palette = FTerrainPalette.WINE_TEAL;
    private FTerrainColorRamp colorRamp = FTerrainColorRamp.of(FTerrainPalette.WINE_TEAL);
    private FTerrainColorMode colorMode = FTerrainColorMode.HEIGHT;
    private FTerrainQuality quality = FTerrainQuality.BALANCED;

    private float heightScale = 1.35f;
    private boolean showBase = true;
    private boolean showGround = false;
    private boolean showGrid = false;
    private boolean showLegend = true;
    private boolean showTooltip = true;
    private boolean adaptiveQuality = true;

    private float ambientIntensity = 0.34f;
    private float specularStrength = 0.35f;
    private float shininess = 42f;
    private float rimIntensity = 0.18f;
    private Color solidColor = new Color(0x6E, 0x8A, 0x93);
    private Color gridColor = new Color(0x0A, 0x0F, 0x14);
    private float gridWidth = 0.055f;

    private String valuePattern = "0.###";
    private DecimalFormat valueFormat = new DecimalFormat(valuePattern);

    // ---- Kamera --------------------------------------------------------

    private float yaw = DEFAULT_YAW;
    private float pitch = DEFAULT_PITCH;
    private float distance = DEFAULT_DISTANCE;

    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.006f;

    // ---- Animation ------------------------------------------------------

    private boolean animated = true;
    private float reveal = 0f;
    private float revealTarget = 1f;
    private Phase phase = Phase.IDLE;
    private float hoverGlow = 0f;
    private float hoverGlowTarget = 0f;
    private static final float EASE = 0.22f;
    private static final float SETTLE_EPS = 0.004f;
    private static final float OVERSHOOT = 1.07f;

    // ---- Laufzeitzustand ------------------------------------------------

    private BufferedImage frame;
    private Mesh cachedMesh;
    private float cachedMeshReveal = Float.NaN;
    private boolean cachedMeshBase;

    private int lastRenderTriangles;
    private long lastRenderMillis;

    private boolean dragging = false;
    private int lastMouseX;
    private int lastMouseY;

    private int hoverRow = -1;
    private int hoverCol = -1;
    private Point hoverPoint;

    // ---- Auswahl und Randbeschriftung -----------------------------------

    private int selectedRow = -1;
    private int selectedCol = -1;
    private boolean showEdgeLabels = false;

    private final Timer animator;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            rebuildField();
            restartRevealIfAnimated();
            renderNow();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            renderNow();
        }
    };

    // =====================================================================

    public FDataTerrain() {
        setOpaque(true);
        setFocusable(true);

        // Platzhalterdaten, damit die Komponente im GUI-Builder nicht leer bleibt. Bewusst
        // ohne renderNow(): der erste Renderdurchlauf passiert in addNotify(), sonst würde
        // schon das bloße Instanziieren im Palette-Preview einen vollen Frame kosten.
        this.model = DefaultFTerrainModel.sampleLandscape(34, 44, 20240607L);
        this.model.addPropertyChangeListener(modelListener);
        rebuildField();

        animator = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragging) {
                    dragging = false;
                    if (adaptiveQuality) {
                        renderNow(); // in voller Qualität nachziehen
                    }
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    resetView();
                    return;
                }
                handleClick(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                yaw += dx * 0.008f;
                pitch = clamp(pitch - dy * 0.006f, MIN_PITCH, MAX_PITCH);
                setHoverCell(-1, -1, null);
                renderNow();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (!dragging) {
                    updateHover(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setHoverCell(-1, -1, null);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.09f),
                        MIN_DISTANCE, MAX_DISTANCE);
                renderNow();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                renderNow();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(themeListener);
        restartRevealIfAnimated();
        renderNow();
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        animator.stop();
        super.removeNotify();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(460, 340);
    }

    // =====================================================================
    // Bean-Properties
    // =====================================================================

    public FTerrainModel getModel() {
        return model;
    }

    /** Setzt die Datenquelle. {@code null} leert die Anzeige. */
    public void setModel(FTerrainModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
        }
        setHoverCell(-1, -1, null);
        rebuildField();
        restartRevealIfAnimated();
        renderNow();
    }

    public FTerrainPalette getPalette() {
        return palette;
    }

    /** Wählt eine eingebaute Farbrampe und ersetzt eine ggf. gesetzte Custom-Rampe. */
    public void setPalette(FTerrainPalette palette) {
        this.palette = (palette == null) ? FTerrainPalette.WINE_TEAL : palette;
        this.colorRamp = FTerrainColorRamp.of(this.palette);
        renderNow();
    }

    public FTerrainColorRamp getColorRamp() {
        return colorRamp;
    }

    /**
     * Setzt eine beliebige Farbrampe — der Weg für ColorAdmin-Paletten:
     * {@code setColorRamp(FTerrainPaletteAdapter.rampOf(dao, "TERRAIN_DEEP"))}.
     */
    public void setColorRamp(FTerrainColorRamp ramp) {
        this.colorRamp = (ramp == null) ? FTerrainColorRamp.of(palette) : ramp;
        renderNow();
    }

    public FTerrainColorMode getColorMode() {
        return colorMode;
    }

    public void setColorMode(FTerrainColorMode colorMode) {
        this.colorMode = (colorMode == null) ? FTerrainColorMode.HEIGHT : colorMode;
        renderNow();
    }

    public FTerrainQuality getQuality() {
        return quality;
    }

    public void setQuality(FTerrainQuality quality) {
        this.quality = (quality == null) ? FTerrainQuality.BALANCED : quality;
        renderNow();
    }

    public float getHeightScale() {
        return heightScale;
    }

    /** Welthöhe bei normiertem Wert 1.0 — die "Überhöhung" der Landschaft. */
    public void setHeightScale(float heightScale) {
        this.heightScale = Math.max(0.05f, heightScale);
        rebuildField();
        renderNow();
    }

    public boolean isShowBase() {
        return showBase;
    }

    /** Sockelwände unter der Oberfläche — lässt das Gelände wie ein massiver Block wirken. */
    public void setShowBase(boolean showBase) {
        this.showBase = showBase;
        cachedMesh = null;
        renderNow();
    }

    public boolean isShowGround() {
        return showGround;
    }

    /** Schattenfangende Bodenebene unter dem Gelände. */
    public void setShowGround(boolean showGround) {
        this.showGround = showGround;
        renderNow();
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    /** Zeichnet die Zellgrenzen als dunkle Linien direkt auf die Oberfläche. */
    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        renderNow();
    }

    public boolean isShowLegend() {
        return showLegend;
    }

    public void setShowLegend(boolean showLegend) {
        this.showLegend = showLegend;
        repaint();
    }

    public boolean isShowTooltip() {
        return showTooltip;
    }

    public void setShowTooltip(boolean showTooltip) {
        this.showTooltip = showTooltip;
        repaint();
    }

    public boolean isAdaptiveQuality() {
        return adaptiveQuality;
    }

    /** Während des Ziehens auf {@link FTerrainQuality#DRAFT} herunterschalten. */
    public void setAdaptiveQuality(boolean adaptiveQuality) {
        this.adaptiveQuality = adaptiveQuality;
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = clamp(ambientIntensity, 0f, 2f);
        renderNow();
    }

    public float getSpecularStrength() {
        return specularStrength;
    }

    public void setSpecularStrength(float specularStrength) {
        this.specularStrength = clamp(specularStrength, 0f, 2f);
        renderNow();
    }

    public float getShininess() {
        return shininess;
    }

    public void setShininess(float shininess) {
        this.shininess = Math.max(1f, shininess);
        renderNow();
    }

    public float getRimIntensity() {
        return rimIntensity;
    }

    /** Stärke des streifenden Akzent-Glanzes an den Silhouetten (F-Glas-Look). */
    public void setRimIntensity(float rimIntensity) {
        this.rimIntensity = clamp(rimIntensity, 0f, 1f);
        renderNow();
    }

    public Color getSolidColor() {
        return solidColor;
    }

    /** Materialfarbe für {@link FTerrainColorMode#SOLID}. */
    public void setSolidColor(Color solidColor) {
        this.solidColor = (solidColor == null) ? new Color(0x6E, 0x8A, 0x93) : solidColor;
        renderNow();
    }

    public Color getGridColor() {
        return gridColor;
    }

    public void setGridColor(Color gridColor) {
        this.gridColor = (gridColor == null) ? new Color(0x0A, 0x0F, 0x14) : gridColor;
        renderNow();
    }

    public float getGridWidth() {
        return gridWidth;
    }

    /** Linienbreite des Zellgitters als Anteil einer Zelle (0.01 .. 0.4). */
    public void setGridWidth(float gridWidth) {
        this.gridWidth = clamp(gridWidth, 0.01f, 0.4f);
        renderNow();
    }

    public String getValuePattern() {
        return valuePattern;
    }

    /** {@link DecimalFormat}-Muster für die Wertanzeige im Tooltip und in der Legende. */
    public void setValuePattern(String valuePattern) {
        this.valuePattern = (valuePattern == null || valuePattern.length() == 0)
                ? "0.###" : valuePattern;
        this.valueFormat = new DecimalFormat(this.valuePattern);
        repaint();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        if (autoRotate) {
            ensureRunning();
        } else {
            stopIfIdle();
        }
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    public boolean isAnimated() {
        return animated;
    }

    /** Aufbau-Animation (Gelände wächst mit Overshoot aus der Ebene) an/aus. */
    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            reveal = 1f;
            revealTarget = 1f;
            phase = Phase.IDLE;
            cachedMesh = null;
            renderNow();
            stopIfIdle();
        }
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
        renderNow();
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = clamp(pitch, MIN_PITCH, MAX_PITCH);
        renderNow();
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, MIN_DISTANCE, MAX_DISTANCE);
        renderNow();
    }

    /** Zeilenindex der Zelle unter dem Mauszeiger, sonst {@code -1}. */
    public int getHoveredRow() {
        return hoverRow;
    }

    /** Spaltenindex der Zelle unter dem Mauszeiger, sonst {@code -1}. */
    public int getHoveredColumn() {
        return hoverCol;
    }

    /** Dreiecksanzahl des letzten Renderdurchlaufs. */
    public int getLastRenderTriangles() {
        return lastRenderTriangles;
    }

    /** Dauer des letzten Renderdurchlaufs in Millisekunden. */
    public long getLastRenderMillis() {
        return lastRenderMillis;
    }

    // =====================================================================
    // Aktionen
    // =====================================================================

    /** Setzt Blickwinkel und Zoom auf die Standardansicht zurück. */
    public void resetView() {
        yaw = DEFAULT_YAW;
        pitch = DEFAULT_PITCH;
        distance = DEFAULT_DISTANCE;
        renderNow();
    }

    /** Startet die Aufbau-Animation erneut (Gelände wächst wieder aus der Ebene). */
    public void replayReveal() {
        if (!animated) {
            return;
        }
        reveal = 0f;
        revealTarget = OVERSHOOT;
        phase = Phase.RISE;
        cachedMesh = null;
        ensureRunning();
    }

    // =====================================================================
    // Auswahl
    // =====================================================================

    private void handleClick(int px, int py) {
        updateHover(px, py);
        if (hoverRow >= 0 && hoverCol >= 0) {
            selectedRow = hoverRow;
            selectedCol = hoverCol;
            repaint();
            fireCellClicked(hoverRow, hoverCol, rawValueAt(hoverRow, hoverCol));
        } else {
            boolean had = selectedRow >= 0 || selectedCol >= 0;
            selectedRow = -1;
            selectedCol = -1;
            repaint();
            if (had) {
                FDataTerrainListener[] ls = listenerList.getListeners(FDataTerrainListener.class);
                for (int i = 0; i < ls.length; i++) {
                    ls[i].selectionCleared();
                }
            }
        }
    }

    /** Zeile der gewählten Zelle oder -1. */
    public int getSelectedRow() {
        return selectedRow;
    }

    /** Spalte der gewählten Zelle oder -1. */
    public int getSelectedColumn() {
        return selectedCol;
    }

    /**
     * Markiert eine Zelle, ohne die Zuhörer zu rufen. Mit {@code row == -1}
     * wird nur die Spalte als Linie über das Gelände gelegt, mit
     * {@code col == -1} nur die Zeile; beides -1 hebt die Markierung auf.
     */
    public void setSelectedCell(int row, int col) {
        int rows = model == null ? 0 : model.getRowCount();
        int cols = model == null ? 0 : model.getColumnCount();
        selectedRow = row >= 0 && row < rows ? row : -1;
        selectedCol = col >= 0 && col < cols ? col : -1;
        repaint();
    }

    /** {@code true}: Am vorderen Rand des Geländes stehen die Namen der Spalten, an der Seite die der Zeilen. */
    public boolean isShowEdgeLabels() {
        return showEdgeLabels;
    }

    public void setShowEdgeLabels(boolean showEdgeLabels) {
        this.showEdgeLabels = showEdgeLabels;
        repaint();
    }

    /** Test-Hook: derselbe Weg wie ein einfacher Mausklick. */
    public void simulateClickForTest(int px, int py) {
        handleClick(px, py);
    }

    /**
     * Beendet die Aufbau-Animation sofort: Das Gelände steht in voller Höhe.
     * Gedacht für den Augenblick, in dem die Komponente als Bild gemalt wird.
     */
    public void finishAnimation() {
        if (phase != Phase.IDLE || reveal != 1f) {
            reveal = 1f;
            revealTarget = 1f;
            phase = Phase.IDLE;
            cachedMesh = null;
            renderNow();
        }
    }

    public void addFDataTerrainListener(FDataTerrainListener l) {
        listenerList.add(FDataTerrainListener.class, l);
    }

    public void removeFDataTerrainListener(FDataTerrainListener l) {
        listenerList.remove(FDataTerrainListener.class, l);
    }

    private void fireCellHovered(int row, int col, double value) {
        FDataTerrainListener[] ls = listenerList.getListeners(FDataTerrainListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].cellHovered(row, col, value);
        }
    }

    private void fireCellClicked(int row, int col, double value) {
        FDataTerrainListener[] ls = listenerList.getListeners(FDataTerrainListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].cellClicked(row, col, value);
        }
    }

    private void fireTerrainRendered(int triangles, long millis) {
        FDataTerrainListener[] ls = listenerList.getListeners(FDataTerrainListener.class);
        for (int i = 0; i < ls.length; i++) {
            ls[i].terrainRendered(triangles, millis);
        }
    }

    // =====================================================================
    // Animation
    // =====================================================================

    private void ensureRunning() {
        if (animator != null && !animator.isRunning()) {
            animator.start();
        }
    }

    private void stopIfIdle() {
        boolean busy = autoRotate
                || phase != Phase.IDLE
                || Math.abs(hoverGlowTarget - hoverGlow) > SETTLE_EPS;
        if (!busy && animator != null && animator.isRunning()) {
            animator.stop();
        }
    }

    private void restartRevealIfAnimated() {
        if (animated) {
            reveal = 0f;
            revealTarget = OVERSHOOT;
            phase = Phase.RISE;
            cachedMesh = null;
            ensureRunning();
        } else {
            reveal = 1f;
            revealTarget = 1f;
            phase = Phase.IDLE;
        }
    }

    private void tick() {
        boolean needsRender = false;

        if (phase != Phase.IDLE) {
            reveal += (revealTarget - reveal) * EASE;
            if (Math.abs(revealTarget - reveal) < SETTLE_EPS) {
                reveal = revealTarget;
                if (phase == Phase.RISE) {
                    revealTarget = 1f;      // Overshoot erreicht -> zurück einschwingen
                    phase = Phase.SETTLE;
                } else {
                    phase = Phase.IDLE;
                }
            }
            cachedMesh = null;
            needsRender = true;
        }

        if (Math.abs(hoverGlowTarget - hoverGlow) > SETTLE_EPS) {
            hoverGlow += (hoverGlowTarget - hoverGlow) * EASE;
            needsRender = true;
        } else if (hoverGlow != hoverGlowTarget) {
            hoverGlow = hoverGlowTarget;
            needsRender = true;
        }

        if (autoRotate && !dragging) {
            yaw += autoRotateSpeed;
            needsRender = true;
        }

        if (needsRender) {
            renderNow();
        }
        stopIfIdle();
    }

    // =====================================================================
    // Hover / Picking
    // =====================================================================

    private void setHoverCell(int row, int col, Point p) {
        boolean changed = (row != hoverRow || col != hoverCol);
        hoverRow = row;
        hoverCol = col;
        hoverPoint = p;
        hoverGlowTarget = (row >= 0 && col >= 0) ? 0.55f : 0f;
        if (changed) {
            fireCellHovered(row, col, rawValueAt(row, col));
            ensureRunning();
            renderNow();
        } else {
            repaint();
        }
    }

    private double rawValueAt(int row, int col) {
        if (model == null || row < 0 || col < 0) {
            return Double.NaN;
        }
        return model.getValueAt(row, col);
    }

    private void updateHover(int px, int py) {
        int[] cell = pickCell(px, py);
        if (cell == null) {
            if (hoverRow >= 0 || hoverCol >= 0) {
                setHoverCell(-1, -1, null);
            }
        } else {
            setHoverCell(cell[0], cell[1], new Point(px, py));
        }
    }

    /**
     * Bestimmt die Geländezelle unter einem Bildschirmpunkt durch Ray-Marching gegen das
     * Höhenfeld.
     *
     * <p>Bewusst kein ID-Buffer: der Rasterizer schreibt nur Farbe und Tiefe, und ein
     * zusätzlicher Pick-Pass würde jeden Frame verdoppeln. Das Höhenfeld ist eine
     * Funktion {@code y = h(x, z)} — dagegen zu marschieren ist ein paar Dutzend
     * Rechenschritte und passiert nur bei Mausbewegung.</p>
     *
     * @return {@code {row, col}} oder {@code null}, wenn der Strahl das Gelände verfehlt
     */
    public int[] pickCell(int px, int py) {
        if (field == null) {
            return null;
        }
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());

        Vec3 eye = cameraPosition();
        Vec3 target = cameraTarget();
        Vec3 forward = target.sub(eye).normalize();
        Vec3 worldUp = new Vec3(0, 1, 0);
        Vec3 right = forward.cross(worldUp).normalize();
        Vec3 up = right.cross(forward).normalize();

        float tanHalf = (float) Math.tan(Math.toRadians(FOV_Y_DEG) * 0.5);
        float aspect = (float) w / h;
        float ndcX = (2f * (px + 0.5f) / w - 1f) * tanHalf * aspect;
        float ndcY = (1f - 2f * (py + 0.5f) / h) * tanHalf;
        Vec3 dir = forward.add(right.scale(ndcX)).add(up.scale(ndcY)).normalize();

        // Suchintervall auf die Bounding-Box des Geländes eingrenzen
        float yTop = field.getHeightScale() * Math.max(reveal, 0.001f);
        float yBottom = showBase ? -BASE_DEPTH : 0f;
        float tEnter = 0f;
        float tExit = distance + EXTENT * 2f;
        float[] slabX = slab(eye.x, dir.x, -field.getSizeX() * 0.5f, field.getSizeX() * 0.5f);
        float[] slabY = slab(eye.y, dir.y, yBottom, yTop);
        float[] slabZ = slab(eye.z, dir.z, -field.getSizeZ() * 0.5f, field.getSizeZ() * 0.5f);
        if (slabX == null || slabY == null || slabZ == null) {
            return null;
        }
        tEnter = Math.max(tEnter, Math.max(slabX[0], Math.max(slabY[0], slabZ[0])));
        tExit = Math.min(tExit, Math.min(slabX[1], Math.min(slabY[1], slabZ[1])));
        if (tEnter > tExit) {
            return null;
        }

        // DDA über die Gitterzellen statt Marschieren mit fester Schrittweite: Ein fester
        // Schritt springt bei streifendem Blickwinkel über schmale Kämme hinweg und meldet
        // dann eine viel zu weit hinten liegende Zelle. Die DDA besucht jede vom Strahl
        // berührte Zelle genau einmal — kein Kamm kann übersprungen werden, und der Aufwand
        // hängt an der Zellzahl statt an der Strahllänge.
        int cols = field.getColumnCount();
        int rows = field.getRowCount();
        float dcdt = dir.x / field.getSizeX() * (cols - 1);
        float drdt = dir.z / field.getSizeZ() * (rows - 1);

        float t = tEnter;

        // Betritt der Strahl die Bounding-Box bereits UNTERHALB der Oberfläche, dann schaut
        // man an dieser Stelle auf eine Sockelwand, nicht auf das Gelände. Sockelflächen
        // tragen keine Daten — hier gibt es bewusst keinen Treffer, sonst würde der Tooltip
        // an der Vorderkante eine willkürliche Randzelle anzeigen.
        if (deltaAt(eye, dir, tEnter) <= 0f) {
            return null;
        }

        float c = field.colAtWorldX(eye.x + dir.x * t);
        float r = field.rowAtWorldZ(eye.z + dir.z * t);
        int ci = clampIndex((int) Math.floor(c), cols - 1);
        int ri = clampIndex((int) Math.floor(r), rows - 1);

        int stepC = (dcdt > 0) ? 1 : ((dcdt < 0) ? -1 : 0);
        int stepR = (drdt > 0) ? 1 : ((drdt < 0) ? -1 : 0);
        float tMaxC = nextBoundary(c, dcdt, t);
        float tMaxR = nextBoundary(r, drdt, t);
        float tDeltaC = (dcdt == 0f) ? Float.POSITIVE_INFINITY : Math.abs(1f / dcdt);
        float tDeltaR = (drdt == 0f) ? Float.POSITIVE_INFINITY : Math.abs(1f / drdt);

        int guard = 4 * (rows + cols) + 8; // gegen Endlosschleifen bei entarteten Strahlen
        while (t <= tExit && guard-- > 0) {
            float tNext = Math.min(tExit, Math.min(tMaxC, tMaxR));

            // Innerhalb einer Zelle ist die Differenz "Strahlhöhe minus Fläche" quadratisch
            // (bilinearer Patch × lineare Strahlparametrisierung) — drei Stützstellen
            // erkennen daher auch ein Eintauchen, das an beiden Enden wieder auftaucht.
            float lo = t;
            float dLo = deltaAt(eye, dir, lo);
            float mid = (t + tNext) * 0.5f;
            float dMid = deltaAt(eye, dir, mid);
            float dHi = deltaAt(eye, dir, tNext);

            float hitLo = Float.NaN;
            float hitHi = Float.NaN;
            if (dLo <= 0f) {
                hitLo = lo;
                hitHi = lo;
            } else if (dMid <= 0f) {
                hitLo = lo;
                hitHi = mid;
            } else if (dHi <= 0f) {
                hitLo = mid;
                hitHi = tNext;
            }

            if (!Float.isNaN(hitLo)) {
                float hitT = (hitLo == hitHi) ? hitLo : refine(eye, dir, hitLo, hitHi);
                Vec3 hit = eye.add(dir.scale(hitT));
                int col = Math.round(field.colAtWorldX(hit.x));
                int row = Math.round(field.rowAtWorldZ(hit.z));
                if (col < 0 || col > cols - 1 || row < 0 || row > rows - 1) {
                    return null;
                }
                return new int[]{row, col};
            }

            if (tMaxC < tMaxR) {
                ci += stepC;
                t = tMaxC;
                tMaxC += tDeltaC;
            } else {
                ri += stepR;
                t = tMaxR;
                tMaxR += tDeltaR;
            }
            if (ci < 0 || ci > cols - 2 || ri < 0 || ri > rows - 2) {
                break;
            }
        }
        return null;
    }

    /** Strahlhöhe minus Geländehöhe; positiv = über der Oberfläche, NaN = außerhalb. */
    private float deltaAt(Vec3 eye, Vec3 dir, float t) {
        Vec3 p = eye.add(dir.scale(t));
        float surface = field.heightAtWorld(p.x, p.z, reveal);
        if (Float.isNaN(surface)) {
            return Float.POSITIVE_INFINITY; // außerhalb zählt als "über der Fläche"
        }
        return p.y - surface;
    }

    /** Parameter {@code t}, an dem der Strahl die nächste Zellgrenze erreicht. */
    private static float nextBoundary(float coord, float d, float t) {
        if (d == 0f) {
            return Float.POSITIVE_INFINITY;
        }
        float next = (d > 0) ? (float) Math.floor(coord) + 1f : (float) Math.ceil(coord) - 1f;
        return t + (next - coord) / d;
    }

    private static int clampIndex(int v, int maxExclusiveBoundary) {
        if (v < 0) {
            return 0;
        }
        if (v > maxExclusiveBoundary - 1) {
            return Math.max(0, maxExclusiveBoundary - 1);
        }
        return v;
    }

    /**
     * Projiziert den Gitterpunkt einer Zelle auf einen Bildschirmpunkt der Komponente —
     * die Umkehrung von {@link #pickCell(int, int)}. Nützlich, um eigene Annotationen,
     * Fadenkreuze oder Beschriftungen über der Landschaft zu platzieren.
     *
     * @return Punkt in Komponentenkoordinaten oder {@code null}, wenn die Zelle nicht
     *         existiert oder hinter der Kamera liegt
     */
    public Point2D.Float screenPointOf(int row, int col) {
        if (field == null || row < 0 || col < 0
                || row > field.getRowCount() - 1 || col > field.getColumnCount() - 1) {
            return null;
        }
        int w = Math.max(1, getWidth());
        int h = Math.max(1, getHeight());
        if (getWidth() <= 1 || getHeight() <= 1) {
            Dimension d = getPreferredSize();
            w = d.width;
            h = d.height;
        }

        Vec3 eye = cameraPosition();
        Mat4 view = Mat4.lookAt(eye, cameraTarget(), new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG),
                (float) w / h, NEAR, FAR);

        Vec3 world = new Vec3(field.worldX(col),
                field.normalizedAt(row, col) * field.getHeightScale() * reveal,
                field.worldZ(row));
        com.dan.rayphong.Vec4 clip = projection.multiply(view).transform(world, 1f);
        if (clip.w <= 1e-6f) {
            return null; // hinter der Kamera
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        return new Point2D.Float((ndcX * 0.5f + 0.5f) * w, (0.5f - ndcY * 0.5f) * h);
    }

    /**
     * Bisektion des Durchstoßpunkts im bereits eingeklammerten Intervall
     * ({@code lo} über, {@code hi} unter der Oberfläche). Acht Schritte teilen eine
     * halbe Zelle auf unter 1/250 Zellbreite — deutlich feiner als ein Bildschirmpixel.
     */
    private float refine(Vec3 eye, Vec3 dir, float lo, float hi) {
        float a = lo;
        float b = hi;
        for (int i = 0; i < 8; i++) {
            float mid = (a + b) * 0.5f;
            if (deltaAt(eye, dir, mid) > 0f) {
                a = mid;
            } else {
                b = mid;
            }
        }
        return (a + b) * 0.5f;
    }

    /** Eintritts-/Austrittsparameter eines Strahls für eine Achsen-Slab; {@code null} = verfehlt. */
    private static float[] slab(float origin, float dir, float min, float max) {
        if (Math.abs(dir) < 1e-7f) {
            return (origin < min || origin > max) ? null : new float[]{-1e9f, 1e9f};
        }
        float t0 = (min - origin) / dir;
        float t1 = (max - origin) / dir;
        if (t0 > t1) {
            float tmp = t0;
            t0 = t1;
            t1 = tmp;
        }
        return new float[]{t0, t1};
    }

    // =====================================================================
    // Rendering
    // =====================================================================

    private void rebuildField() {
        field = FTerrainField.from(model, EXTENT, heightScale);
        cachedMesh = null;
    }

    private Vec3 cameraTarget() {
        float y = (field == null) ? 0f : field.getHeightScale() * 0.34f * Math.max(reveal, 0.15f);
        return new Vec3(0, y, 0);
    }

    private Vec3 cameraPosition() {
        Vec3 target = cameraTarget();
        float cp = (float) Math.cos(pitch);
        return new Vec3(
                target.x + cp * (float) Math.sin(yaw) * distance,
                target.y + (float) Math.sin(pitch) * distance,
                target.z + cp * (float) Math.cos(yaw) * distance);
    }

    private Mesh terrainMesh() {
        if (field == null) {
            return null;
        }
        if (cachedMesh != null && cachedMeshBase == showBase && cachedMeshReveal == reveal) {
            return cachedMesh;
        }
        cachedMesh = field.buildMesh(reveal, showBase, BASE_DEPTH);
        cachedMeshReveal = reveal;
        cachedMeshBase = showBase;
        return cachedMesh;
    }

    /**
     * Erzwingt einen sofortigen, synchronen Renderdurchlauf. Auch ohne sichtbares Fenster
     * nutzbar (Tests, Offscreen-Export).
     */
    public void renderNow() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 1 || h <= 1) {
            Dimension d = getPreferredSize();
            w = d.width;
            h = d.height;
        }

        long t0 = System.currentTimeMillis();
        FTheme theme = FTheme.getInstance();

        FTerrainQuality q = (adaptiveQuality && dragging) ? FTerrainQuality.DRAFT : quality;
        int ss = Math.max(1, q.supersample);
        int rw = w * ss;
        int rh = h * ss;

        BufferedImage image = new BufferedImage(rw, rh, BufferedImage.TYPE_INT_ARGB);
        paintBackdrop(image, theme);

        Mesh mesh = terrainMesh();
        if (mesh == null) {
            this.frame = image;
            repaint();
            return;
        }

        float[] zBuffer = new float[rw * rh];
        Rasterizer.clearZBuffer(zBuffer);

        Vec3 eye = cameraPosition();
        Mat4 view = Mat4.lookAt(eye, cameraTarget(), new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG),
                (float) rw / rh, NEAR, FAR);

        Vec3 keyPos = new Vec3(EXTENT * 0.80f, EXTENT * 1.05f + heightScale, EXTENT * 0.62f);
        Vec3 fillPos = new Vec3(-EXTENT * 0.85f, EXTENT * 0.42f, -EXTENT * 0.72f);
        List<PointLight> lights = new ArrayList<PointLight>(2);
        // Das Schlüssellicht ist bewusst nur leicht in Richtung Theme-Primärfarbe getönt:
        // ein voll eingefärbtes Licht würde die Palette überlagern und damit genau die
        // Information verfälschen, die die Farbe transportieren soll. Der F-Charakter kommt
        // stattdessen aus dem stärker getönten Fülllicht und dem Randglanz.
        lights.add(new PointLight(keyPos, blend(Color.WHITE, theme.getPrimary(), 0.28f), 1.5f));
        lights.add(new PointLight(fillPos, blend(Color.WHITE, theme.getAccent(), 0.62f), 0.8f));

        List<ShadowSource> shadows = new ArrayList<ShadowSource>(2);
        if (q.hasShadows()) {
            shadows.add(buildShadowMap(mesh, keyPos, q.shadowMapSize));
        } else {
            shadows.add(null);
        }
        shadows.add(null);

        Mat4 modelMatrix = Mat4.identity();

        if (showGround) {
            float groundY = (showBase ? -BASE_DEPTH : 0f) - 0.02f;
            Mesh ground = MeshFactory.plane(EXTENT * 2.4f, EXTENT * 2.4f);
            PhongMaterial groundMat = PhongMaterial.matte(theme.getSurface());
            PhongShader groundShader = new PhongShader(groundMat, eye, lights, shadows,
                    Color.WHITE, ambientIntensity);
            Rasterizer.render(ground, Mat4.translation(0, groundY, 0), view, projection,
                    image, zBuffer, groundShader);
        }

        FTerrainShader shader = new FTerrainShader.Builder()
                .field(field)
                .ramp(colorRamp)
                .colorMode(colorMode)
                .solidColor(solidColor)
                .skirt(darken(theme.getSurface(), 0.32f), 0f, -BASE_DEPTH)
                .camera(eye)
                .lights(lights)
                .shadowMaps(shadows)
                .ambient(Color.WHITE, ambientIntensity)
                .material(0.92f, specularStrength, shininess, Color.WHITE)
                .grid(showGrid, gridColor, gridWidth)
                .hover(hoverRow, hoverCol, hoverGlow, theme.getGlassHighlight())
                .rim(rimIntensity, theme.getAccent())
                .build();

        Rasterizer.render(mesh, modelMatrix, view, projection, image, zBuffer, shader);

        if (ss > 1) {
            image = downsample(image, w, h, ss);
        }

        this.frame = image;
        this.lastRenderTriangles = mesh.triangleCount();
        this.lastRenderMillis = System.currentTimeMillis() - t0;
        fireTerrainRendered(lastRenderTriangles, lastRenderMillis);
        repaint();
    }

    /**
     * Shadow-Map des Schlüssellichts. Die orthographische Lichtprojektion umschließt die
     * Bounding-Sphere des Geländes — dadurch wird die Texelauflösung unabhängig von der
     * Kameraposition und die Schatten flimmern beim Orbitieren nicht.
     */
    private ShadowMap buildShadowMap(Mesh mesh, Vec3 lightPos, int size) {
        Vec3 center = new Vec3(0, field.getHeightScale() * 0.5f * reveal, 0);
        Mat4 lightView = Mat4.lookAt(lightPos, center, new Vec3(0, 1, 0));
        float radius = 0.5f * (float) Math.sqrt(
                field.getSizeX() * field.getSizeX()
                        + field.getSizeZ() * field.getSizeZ()) + heightScale;
        float lightDist = lightPos.sub(center).length();
        Mat4 lightProj = Mat4.orthographic(-radius, radius, -radius, radius,
                Math.max(0.05f, lightDist - radius * 2f), lightDist + radius * 2f);
        List<SceneNode> casters = Collections.singletonList(new SceneNode(mesh, Mat4.identity()));
        return ShadowMap.render(casters, lightView, lightProj, size, size);
    }

    /** Vertikaler Verlauf aus Theme-Hintergrund und -Oberfläche als Bühnenhintergrund. */
    private void paintBackdrop(BufferedImage image, FTheme theme) {
        Graphics2D g = image.createGraphics();
        try {
            Color top = blend(theme.getBackground(), theme.getSurface(), 0.55f);
            Color bottom = darken(theme.getBackground(), 0.25f);
            g.setPaint(new GradientPaint(0, 0, top, 0, image.getHeight(), bottom));
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
        } finally {
            g.dispose();
        }
    }

    /** Box-Filter-Downsampling für {@link FTerrainQuality#HIGH}. */
    private static BufferedImage downsample(BufferedImage src, int w, int h, int ss) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int n = ss * ss;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = 0;
                int g = 0;
                int b = 0;
                for (int dy = 0; dy < ss; dy++) {
                    for (int dx = 0; dx < ss; dx++) {
                        int p = src.getRGB(x * ss + dx, y * ss + dy);
                        r += (p >> 16) & 0xFF;
                        g += (p >> 8) & 0xFF;
                        b += p & 0xFF;
                    }
                }
                out.setRGB(x, y, 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (b / n));
            }
        }
        return out;
    }

    // =====================================================================
    // Overlays (auf die Canvas gemalt, kein JWindow)
    // =====================================================================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (frame != null) {
                g2.drawImage(frame, 0, 0, getWidth(), getHeight(), null);
            } else if (isOpaque()) {
                g2.setColor(FTheme.getInstance().getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            if (field != null && model != null) {
                if (showEdgeLabels) {
                    paintEdgeLabels(g2);
                }
                paintSelection(g2);
            }
            if (showLegend && field != null && colorMode != FTerrainColorMode.SOLID) {
                paintLegend(g2);
            }
            if (showTooltip && hoverPoint != null && hoverRow >= 0 && hoverCol >= 0) {
                paintTooltip(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    /** Bildpunkt einer Zelle im Maßstab der Komponente (die Projektion rechnet in ihrer Größe). */
    private Point2D.Float at(int row, int col) {
        return screenPointOf(row, col);
    }

    private static void shadowText(Graphics2D g2, String text, float x, float y, Color color) {
        g2.setColor(new Color(0, 0, 0, 170));
        g2.drawString(text, x + 1f, y + 1f);
        g2.setColor(color);
        g2.drawString(text, x, y);
    }

    /**
     * Namen am Rand: die Spalten an der Kante, die dem Betrachter näher liegt,
     * die Zeilen an der näheren Seite. Wo der Platz nicht reicht, wird ausgedünnt.
     */
    private void paintEdgeLabels(Graphics2D g2) {
        int rows = Math.min(model.getRowCount(), field.getRowCount());
        int cols = Math.min(model.getColumnCount(), field.getColumnCount());
        if (rows < 1 || cols < 1) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        g2.setFont(theme.getFont(FFontRole.CAPTION).deriveFont(10.5f));
        FontMetrics fm = g2.getFontMetrics();
        Color ink = withAlpha(theme.getText(), 215);

        // die nähere Kante steht im Bild weiter unten
        Point2D.Float a = at(0, cols / 2);
        Point2D.Float b = at(rows - 1, cols / 2);
        int edgeRow = a == null || (b != null && b.y >= a.y) ? rows - 1 : 0;
        Point2D.Float c0 = at(rows / 2, 0);
        Point2D.Float c1 = at(rows / 2, cols - 1);
        int edgeCol = c0 == null || (c1 != null && c1.y >= c0.y) ? cols - 1 : 0;

        // was schon steht: Kein Name darf einen anderen überschreiben
        java.util.List<java.awt.geom.Rectangle2D.Float> drawn = new java.util.ArrayList<java.awt.geom.Rectangle2D.Float>();
        // die gewählte Spalte bekommt ihren Namen in jedem Fall; die anderen weichen ihr aus
        float keepFrom = Float.NaN;
        float keepTo = Float.NaN;
        if (selectedCol >= 0 && selectedCol < cols) {
            Point2D.Float p = at(edgeRow, selectedCol);
            String label = model.getColumnLabel(selectedCol);
            if (p != null && label != null) {
                if (label.length() > 14) {
                    label = label.substring(0, 13) + "\u2026";
                }
                java.awt.Font before = g2.getFont();
                g2.setFont(before.deriveFont(Font.BOLD));
                int w = g2.getFontMetrics().stringWidth(label);
                float x = Math.max(2f, Math.min(getWidth() - w - 2f, p.x - w / 2f));
                float y = Math.min(getHeight() - 4f, p.y + fm.getAscent() + 9f);
                shadowText(g2, label, x, y, theme.getText());
                drawn.add(new java.awt.geom.Rectangle2D.Float(x - 3f, y - fm.getAscent(), w + 6f, fm.getHeight()));
                g2.setFont(before);
                keepFrom = x - 8f;
                keepTo = x + w + 8f;
            }
        }
        float lastX = Float.NaN;
        boolean leftToRight = true;
        Point2D.Float first = at(edgeRow, 0);
        Point2D.Float last = at(edgeRow, cols - 1);
        if (first != null && last != null && last.x < first.x) {
            leftToRight = false;
        }
        for (int i = 0; i < cols; i++) {
            int c = leftToRight ? i : cols - 1 - i;
            Point2D.Float p = at(edgeRow, c);
            String label = model.getColumnLabel(c);
            if (p == null || label == null || c == selectedCol) {
                continue;
            }
            if (label.length() > 14) {
                label = label.substring(0, 13) + "\u2026";
            }
            int w = fm.stringWidth(label);
            float x = p.x - w / 2f;
            if (!Float.isNaN(lastX) && x < lastX + 8f) {
                continue;
            }
            if (x < 2f || x + w > getWidth() - 2f) {
                continue;
            }
            if (!Float.isNaN(keepFrom) && x < keepTo && x + w > keepFrom) {
                continue;
            }
            float y = Math.min(getHeight() - 4f, p.y + fm.getAscent() + 9f);
            shadowText(g2, label, x, y, ink);
            drawn.add(new java.awt.geom.Rectangle2D.Float(x - 3f, y - fm.getAscent(), w + 6f, fm.getHeight()));
            lastX = x + w;
        }

        float lastY = Float.NaN;
        boolean down = true;
        Point2D.Float r0 = at(0, edgeCol);
        Point2D.Float r1 = at(rows - 1, edgeCol);
        if (r0 != null && r1 != null && r1.y < r0.y) {
            down = false;
        }
        for (int i = 0; i < rows; i++) {
            int r = down ? i : rows - 1 - i;
            if (r == edgeRow) {
                continue;   // die Ecke gehört den Spalten
            }
            Point2D.Float p = at(r, edgeCol);
            String label = model.getRowLabel(r);
            if (p == null || label == null) {
                continue;
            }
            if (label.length() > 14) {
                label = label.substring(0, 13) + "\u2026";
            }
            int w = fm.stringWidth(label);
            Point2D.Float inner = at(r, edgeCol == 0 ? Math.min(1, cols - 1) : Math.max(0, cols - 2));
            boolean rightSide = inner == null || p.x >= inner.x;
            float x = rightSide ? p.x + 9f : p.x - w - 9f;
            float y = p.y + fm.getAscent() * 0.4f;
            if (!Float.isNaN(lastY) && Math.abs(y - lastY) < fm.getHeight()) {
                continue;
            }
            if (x < 2f || x + w > getWidth() - 2f) {
                continue;
            }
            java.awt.geom.Rectangle2D.Float box = new java.awt.geom.Rectangle2D.Float(x - 3f, y - fm.getAscent(), w + 6f, fm.getHeight());
            boolean free = true;
            for (java.awt.geom.Rectangle2D.Float other : drawn) {
                free &= !other.intersects(box);
            }
            if (!free) {
                continue;
            }
            shadowText(g2, label, x, y, r == selectedRow ? theme.getText() : ink);
            drawn.add(box);
            lastY = y;
        }
    }

    /** Die Auswahl: eine helle Linie längs der Spalte und der Zeile, an ihrem Kreuzungspunkt eine Marke mit dem Wert. */
    private void paintSelection(Graphics2D g2) {
        int rows = Math.min(model.getRowCount(), field.getRowCount());
        int cols = Math.min(model.getColumnCount(), field.getColumnCount());
        int sr = selectedRow < rows ? selectedRow : -1;
        int sc = selectedCol < cols ? selectedCol : -1;
        if (sr < 0 && sc < 0) {
            return;
        }
        FTheme theme = FTheme.getInstance();
        Color ink = theme.getText();
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (sc >= 0) {
            java.awt.geom.Path2D.Float line = new java.awt.geom.Path2D.Float();
            boolean open = false;
            for (int r = 0; r < rows; r++) {
                Point2D.Float p = at(r, sc);
                if (p == null) {
                    open = false;
                    continue;
                }
                if (open) {
                    line.lineTo(p.x, p.y);
                } else {
                    line.moveTo(p.x, p.y);
                    open = true;
                }
            }
            g2.setColor(new Color(0, 0, 0, 110));
            g2.translate(0, 1.5);
            g2.draw(line);
            g2.translate(0, -1.5);
            g2.setColor(withAlpha(ink, 225));
            g2.draw(line);
        }
        if (sr >= 0) {
            java.awt.geom.Path2D.Float line = new java.awt.geom.Path2D.Float();
            boolean open = false;
            for (int c = 0; c < cols; c++) {
                Point2D.Float p = at(sr, c);
                if (p == null) {
                    open = false;
                    continue;
                }
                if (open) {
                    line.lineTo(p.x, p.y);
                } else {
                    line.moveTo(p.x, p.y);
                    open = true;
                }
            }
            g2.setColor(withAlpha(ink, sc >= 0 ? 120 : 225));
            g2.draw(line);
        }
        if (sr >= 0 && sc >= 0) {
            Point2D.Float p = at(sr, sc);
            if (p == null) {
                return;
            }
            double v = rawValueAt(sr, sc);
            g2.setColor(new Color(0, 0, 0, 150));
            g2.fill(new java.awt.geom.Ellipse2D.Float(p.x - 7f, p.y - 7f, 14f, 14f));
            g2.setColor(colorRamp.colorAt(normalizedOf(v)));
            g2.fill(new java.awt.geom.Ellipse2D.Float(p.x - 5f, p.y - 5f, 10f, 10f));
            g2.setColor(ink);
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new java.awt.geom.Ellipse2D.Float(p.x - 5f, p.y - 5f, 10f, 10f));

            String rowLabel = model.getRowLabel(sr);
            String colLabel = model.getColumnLabel(sc);
            String text = (colLabel == null ? "Spalte " + (sc + 1) : colLabel) + "  \u00d7  "
                    + (rowLabel == null ? "Zeile " + (sr + 1) : rowLabel) + "  " + (Double.isNaN(v) ? "kein Wert" : valueFormat.format(v));
            g2.setFont(theme.getFont(FFontRole.CAPTION).deriveFont(Font.BOLD));
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(text) + 16;
            int h = fm.getHeight() + 6;
            float x = Math.max(4f, Math.min(getWidth() - w - 4f, p.x - w / 2f));
            float y = p.y - h - 12f;
            if (y < 4f) {
                y = p.y + 14f;
            }
            RoundRectangle2D chip = new RoundRectangle2D.Float(x, y, w, h, h, h);
            g2.setColor(withAlpha(darken(theme.getGlassBody(), 0.2f), 235));
            g2.fill(chip);
            g2.setColor(withAlpha(theme.getGlassRim(), 200));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(chip);
            g2.setColor(ink);
            g2.drawString(text, x + 8f, y + 3f + fm.getAscent());
        }
    }

    private void paintLegend(Graphics2D g2) {
        FTheme theme = FTheme.getInstance();
        int barW = 14;
        int barH = Math.min(150, Math.max(70, getHeight() / 3));
        int x = 16;
        int y = getHeight() - barH - 26;
        if (y < 12) {
            y = 12;
        }

        // Verlaufsbalken aus der aktiven Rampe (oben = Maximum)
        float[] fractions = new float[FTerrainColorRamp.LUT_SIZE / 16];
        Color[] colors = new Color[fractions.length];
        for (int i = 0; i < fractions.length; i++) {
            float f = i / (float) (fractions.length - 1);
            fractions[i] = (f == 0f && i > 0) ? 1e-5f : f;
            colors[i] = colorRamp.colorAt(1f - f);
        }
        RoundRectangle2D bar = new RoundRectangle2D.Float(x, y, barW, barH, 7, 7);
        g2.setPaint(new LinearGradientPaint(new Point2D.Float(x, y),
                new Point2D.Float(x, y + barH), fractions, colors));
        g2.fill(bar);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(withAlpha(theme.getGlassRim(), 150));
        g2.draw(bar);

        Font font = theme.getFont(FFontRole.CAPTION);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(theme.getTextMuted());
        String top;
        String bottom;
        if (colorMode == FTerrainColorMode.SLOPE) {
            top = "steil";
            bottom = "flach";
        } else {
            top = valueFormat.format(model.getValueMax());
            bottom = valueFormat.format(model.getValueMin());
        }
        g2.drawString(top, x + barW + 6, y + fm.getAscent());
        g2.drawString(bottom, x + barW + 6, y + barH);
    }

    private void paintTooltip(Graphics2D g2) {
        FTheme theme = FTheme.getInstance();
        String rowLabel = model.getRowLabel(hoverRow);
        String colLabel = model.getColumnLabel(hoverCol);
        if (rowLabel == null) {
            rowLabel = "Zeile " + (hoverRow + 1);
        }
        if (colLabel == null) {
            colLabel = "Spalte " + (hoverCol + 1);
        }
        double v = rawValueAt(hoverRow, hoverCol);
        String head = rowLabel + "  ×  " + colLabel;
        String value = Double.isNaN(v) ? "kein Wert" : valueFormat.format(v);

        Font headFont = theme.getFont(FFontRole.CAPTION);
        Font valueFont = theme.getFont(FFontRole.LABEL).deriveFont(Font.BOLD);
        FontMetrics hfm = g2.getFontMetrics(headFont);
        FontMetrics vfm = g2.getFontMetrics(valueFont);

        int padX = 12;
        int padY = 9;
        int gap = 3;
        int textW = Math.max(hfm.stringWidth(head), vfm.stringWidth(value));
        int w = textW + padX * 2;
        int h = hfm.getHeight() + gap + vfm.getHeight() + padY * 2;

        int x = hoverPoint.x + 16;
        int y = hoverPoint.y - h - 12;
        if (x + w > getWidth() - 6) {
            x = hoverPoint.x - w - 16;
        }
        if (x < 6) {
            x = 6;
        }
        if (y < 6) {
            y = hoverPoint.y + 18;
        }
        if (y + h > getHeight() - 6) {
            y = getHeight() - h - 6;
        }

        // Schatten
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        g2.setColor(theme.getShadow());
        g2.fill(new RoundRectangle2D.Float(x + 2, y + 3, w, h, 14, 14));
        g2.setComposite(AlphaComposite.SrcOver);

        // Glaskörper
        RoundRectangle2D body = new RoundRectangle2D.Float(x, y, w, h, 14, 14);
        g2.setPaint(new GradientPaint(x, y, withAlpha(theme.getGlassBody(), 238),
                x, y + h, withAlpha(darken(theme.getGlassBody(), 0.25f), 238)));
        g2.fill(body);

        // Rim + Shine
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(withAlpha(theme.getGlassRim(), 190));
        g2.draw(body);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
        g2.setColor(theme.getGlassHighlight());
        g2.fill(new RoundRectangle2D.Float(x + 2, y + 2, w - 4, h * 0.42f, 12, 12));
        g2.setComposite(AlphaComposite.SrcOver);

        // Akzentstreifen links in Zellfarbe
        float t = normalizedOf(v);
        g2.setColor(colorRamp.colorAt(t));
        g2.fill(new RoundRectangle2D.Float(x + 4, y + 7, 3.5f, h - 14, 3, 3));

        g2.setFont(headFont);
        g2.setColor(theme.getTextMuted());
        g2.drawString(head, x + padX, y + padY + hfm.getAscent());
        g2.setFont(valueFont);
        g2.setColor(theme.getText());
        g2.drawString(value, x + padX, y + padY + hfm.getHeight() + gap + vfm.getAscent());
    }

    private float normalizedOf(double v) {
        if (model == null || Double.isNaN(v)) {
            return 0f;
        }
        double span = model.getValueMax() - model.getValueMin();
        if (!(span > 0)) {
            return 0f;
        }
        return clamp((float) ((v - model.getValueMin()) / span), 0f, 1f);
    }

    // =====================================================================
    // Kleinkram
    // =====================================================================

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Color withAlpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    private static Color darken(Color c, float amount) {
        float k = 1f - clamp(amount, 0f, 1f);
        return new Color(Math.round(c.getRed() * k), Math.round(c.getGreen() * k),
                Math.round(c.getBlue() * k), c.getAlpha());
    }

    private static Color blend(Color a, Color b, float t) {
        float k = clamp(t, 0f, 1f);
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * k),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }
}
