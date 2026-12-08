package com.dan.fdatachessboard;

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
import com.dan.rayphong.ShadowSource;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.Vec4;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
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
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * <b>Schachbrett-Matrix.</b> Ein 3D-Schachbrett, das eine Matrix als Figurenfeld zeigt:
 * Zeilen sind die eine Dimension, Spalten die andere, die <b>Figurenhöhe</b> der Wert und das
 * <b>Material</b> (matt / glänzend / gläsern) eine dritte, kategoriale Dimension. Auf das Brett
 * geworfene Shadow Maps machen Höhenunterschiede sofort ablesbar, auch wenn die Kamera flach
 * steht — genau dort, wo eine klassische Heatmap nur noch Farbnuancen anbietet.
 *
 * <p>Gerendert wird mit dem Software-Rasterizer aus {@code com.dan.rayphong} (Phong-Beleuchtung,
 * PCF-gefilterte Shadow Map). Bedienung: Ziehen orbitiert die Kamera, das Mausrad zoomt, Hover
 * hebt eine Figur hervor und blendet ein Overlay-Popup ein, ein Klick selektiert sie.</p>
 *
 * <p>Ideal für Korrelations- und Konfusionsmatrizen, Kreuztabellen und jede andere
 * Zeile-mal-Spalte-Struktur mit einer zusätzlichen kategorialen Facette.</p>
 *
 * <h3>Kurzbeispiel</h3>
 * <pre>
 * DefaultFDataChessboardModel m = new DefaultFDataChessboardModel(6, 6);
 * m.setValue(0, 0, 0.92);
 * m.setMaterial(0, 0, FPieceMaterial.GLASS);
 *
 * FDataChessboard board = new FDataChessboard();
 * board.setModel(m);
 * FDataChessboardStyler.correlation().apply(board);
 * </pre>
 *
 * @author com.dan
 */
public class FDataChessboard extends JComponent {

    private static final long serialVersionUID = 1L;

    /** Kantenlänge eines Feldes in Weltkoordinaten — alles andere ist relativ dazu. */
    private static final float TILE = 1f;
    /** Überstand des Bretts über die äußersten Felder hinaus. */
    private static final float BOARD_MARGIN = 0.45f;
    /** Dicke der Brettplatte. */
    private static final float BOARD_THICKNESS = 0.22f;

    private static final float NEAR = 0.15f;
    private static final float FAR = 220f;
    private static final float FOV_Y_DEG = 42f;

    private static final float MIN_PITCH = 0.06f;
    private static final float MAX_PITCH = 1.50f;

    // ---------------------------------------------------------------- Daten

    private FDataChessboardModel model = new DefaultFDataChessboardModel();
    private FPieceShape defaultShape = FPieceShape.PAWN;
    private FBoardColorScale colorScale = FBoardColorScale.SEQUENTIAL;
    private FBoardHeightMode heightMode = FBoardHeightMode.VALUE;

    // ------------------------------------------------------------- Aussehen

    private Color colorLow;
    private Color colorMid;
    private Color colorHigh;
    private Color lightTileColor;
    private Color darkTileColor;
    /** Solange {@code true}, folgen alle nicht explizit gesetzten Farben dem {@link FTheme}. */
    private boolean followTheme = true;

    private float minPieceHeight = 0.22f;
    private float maxPieceHeight = 1.70f;
    private float pieceRadiusScale = 0.46f;
    private float ambientIntensity = 0.34f;

    private boolean showShadows = true;
    private int shadowMapSize = 768;
    private int pieceQuality = 20;
    private boolean showLabels = true;
    private boolean showLegend = true;
    private boolean showTooltip = true;
    private boolean hoverEnabled = true;

    // -------------------------------------------------------------- Kamera

    private float yaw = 0.72f;
    private float pitch = 0.62f;
    private float distance = 12f;
    private boolean autoRotate = false;
    private float autoRotateSpeed = 0.006f;

    // ------------------------------------------------------------ Animation

    private boolean animated = true;
    private float revealProgress = 1f;
    private float revealTarget = 1f;
    private float hoverAmount = 0f;
    private float hoverTarget = 0f;

    // ----------------------------------------------------------- Laufzeit

    private final List<Piece> pieces = new ArrayList<Piece>();
    private float[][] rowLabelAnchor;
    private float[][] colLabelAnchor;
    private BufferedImage frame;
    private ShadowMap shadowMap;
    private boolean shadowDirty = true;
    private boolean interacting = false;

    private int hoverRow = -1;
    private int hoverColumn = -1;
    private int selectedRow = -1;
    private int selectedColumn = -1;
    private int mouseX = -1;
    private int mouseY = -1;

    private int updateDepth;
    private boolean renderPending;
    private int lastMouseX;
    private int lastMouseY;
    private boolean dragging = false;
    private long lastTriangleCount;
    private long lastRenderMillis;

    private final Timer animationTimer;
    private final Timer settleTimer;
    private final EventListenerList listenerList = new EventListenerList();

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            hoverRow = -1;
            hoverColumn = -1;
            invalidateGeometry();
            restartReveal();
            renderNow();
        }
    };

    private final FTheme.ThemeListener themeListener = new FTheme.ThemeListener() {
        @Override
        public void themeChanged(FTheme theme) {
            if (followTheme) {
                applyThemeColors(theme);
            }
            renderNow();
        }
    };

    // ------------------------------------------------------------ Aufbau

    /** JavaBean-Konstruktor: leeres 8x8-Brett, Farben aus dem aktuellen {@link FTheme}. */
    public FDataChessboard() {
        setOpaque(true);
        setFocusable(true);
        applyThemeColors(FTheme.getInstance());
        model.addPropertyChangeListener(modelListener);

        animationTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tickAnimation();
            }
        });

        // Nach dem Loslassen bzw. nach dem Einschwingen einmal in voller Qualität nachrendern.
        settleTimer = new Timer(140, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                settleTimer.stop();
                interacting = false;
                renderNow();
            }
        });
        settleTimer.setRepeats(false);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                interacting = true;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                requestFocusInWindow();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                settleTimer.restart();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                Piece hit = pick(e.getX(), e.getY());
                if (hit == null) {
                    setSelectedCell(-1, -1);
                } else {
                    setSelectedCell(hit.row, hit.column);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastMouseX;
                int dy = e.getY() - lastMouseY;
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                yaw += dx * 0.009f;
                pitch = clamp(pitch - dy * 0.007f, MIN_PITCH, MAX_PITCH);
                renderNow();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouseX = -1;
                mouseY = -1;
                updateHover(-1, -1);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                distance = clamp(distance * (1f + e.getWheelRotation() * 0.09f), 3f, 60f);
                interacting = true;
                settleTimer.restart();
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
        restartReveal();
        renderNow();
        if (autoRotate || revealProgress < revealTarget) {
            animationTimer.start();
        }
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(themeListener);
        animationTimer.stop();
        settleTimer.stop();
        super.removeNotify();
    }

    // --------------------------------------------------------- Properties

    public FDataChessboardModel getModel() {
        return model;
    }

    /** Setzt die Datenquelle. Die Reveal-Animation läuft danach neu an. */
    public void setModel(FDataChessboardModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        hoverRow = -1;
        hoverColumn = -1;
        selectedRow = -1;
        selectedColumn = -1;
        invalidateGeometry();
        restartReveal();
        renderNow();
    }

    /** Form, die Felder ohne eigene {@link FChessboardCell#getShape()} verwenden. */
    public FPieceShape getDefaultShape() {
        return defaultShape;
    }

    public void setDefaultShape(FPieceShape defaultShape) {
        this.defaultShape = defaultShape == null ? FPieceShape.PAWN : defaultShape;
        invalidateGeometry();
        renderNow();
    }

    public FBoardColorScale getColorScale() {
        return colorScale;
    }

    public void setColorScale(FBoardColorScale colorScale) {
        this.colorScale = colorScale == null ? FBoardColorScale.SEQUENTIAL : colorScale;
        renderNow();
    }

    /**
     * Höhenabbildung. Für vorzeichenbehaftete Daten (Korrelationen, Abweichungen) gehört hier
     * {@link FBoardHeightMode#MAGNITUDE} hin — sonst erscheinen starke negative Werte als die
     * flachsten Figuren des Bretts.
     */
    public FBoardHeightMode getHeightMode() {
        return heightMode;
    }

    public void setHeightMode(FBoardHeightMode heightMode) {
        this.heightMode = heightMode == null ? FBoardHeightMode.VALUE : heightMode;
        invalidateGeometry();
        renderNow();
    }

    public Color getColorLow() {
        return colorLow;
    }

    public void setColorLow(Color colorLow) {
        this.colorLow = colorLow;
        this.followTheme = false;
        renderNow();
    }

    public Color getColorMid() {
        return colorMid;
    }

    public void setColorMid(Color colorMid) {
        this.colorMid = colorMid;
        this.followTheme = false;
        renderNow();
    }

    public Color getColorHigh() {
        return colorHigh;
    }

    public void setColorHigh(Color colorHigh) {
        this.colorHigh = colorHigh;
        this.followTheme = false;
        renderNow();
    }

    public Color getLightTileColor() {
        return lightTileColor;
    }

    public void setLightTileColor(Color lightTileColor) {
        this.lightTileColor = lightTileColor;
        this.followTheme = false;
        renderNow();
    }

    public Color getDarkTileColor() {
        return darkTileColor;
    }

    public void setDarkTileColor(Color darkTileColor) {
        this.darkTileColor = darkTileColor;
        this.followTheme = false;
        renderNow();
    }

    /**
     * {@code true} (Standard), solange die Farben dem {@link FTheme} folgen. Jeder explizite
     * Farb-Setter schaltet das ab; {@link #setFollowTheme(boolean) setFollowTheme(true)} holt
     * die Themefarben zurück.
     */
    public boolean isFollowTheme() {
        return followTheme;
    }

    public void setFollowTheme(boolean followTheme) {
        this.followTheme = followTheme;
        if (followTheme) {
            applyThemeColors(FTheme.getInstance());
        }
        renderNow();
    }

    /** Höhe einer Figur mit dem kleinsten Wert des Datensatzes (Weltkoordinaten). */
    public float getMinPieceHeight() {
        return minPieceHeight;
    }

    public void setMinPieceHeight(float minPieceHeight) {
        this.minPieceHeight = Math.max(0.02f, minPieceHeight);
        invalidateGeometry();
        renderNow();
    }

    /** Höhe einer Figur mit dem größten Wert des Datensatzes (Weltkoordinaten). */
    public float getMaxPieceHeight() {
        return maxPieceHeight;
    }

    public void setMaxPieceHeight(float maxPieceHeight) {
        this.maxPieceHeight = Math.max(0.05f, maxPieceHeight);
        invalidateGeometry();
        renderNow();
    }

    /** Weltradius, der dem Profilradius 1.0 entspricht — 0.5 füllt ein Feld vollständig aus. */
    public float getPieceRadiusScale() {
        return pieceRadiusScale;
    }

    public void setPieceRadiusScale(float pieceRadiusScale) {
        this.pieceRadiusScale = clamp(pieceRadiusScale, 0.1f, 0.5f);
        invalidateGeometry();
        renderNow();
    }

    public float getAmbientIntensity() {
        return ambientIntensity;
    }

    public void setAmbientIntensity(float ambientIntensity) {
        this.ambientIntensity = clamp(ambientIntensity, 0f, 1f);
        renderNow();
    }

    /** Schattenwurf der Figuren auf das Brett — der eigentliche Höhenverstärker. */
    public boolean isShowShadows() {
        return showShadows;
    }

    public void setShowShadows(boolean showShadows) {
        this.showShadows = showShadows;
        invalidateGeometry();
        renderNow();
    }

    /** Auflösung der Shadow Map je Kante (256..2048). Mehr = weichere, präzisere Ränder. */
    public int getShadowMapSize() {
        return shadowMapSize;
    }

    public void setShadowMapSize(int shadowMapSize) {
        this.shadowMapSize = Math.max(256, Math.min(2048, shadowMapSize));
        invalidateGeometry();
        renderNow();
    }

    /** Umfangssegmente je Figur (8..64). Während Interaktion wird automatisch reduziert. */
    public int getPieceQuality() {
        return pieceQuality;
    }

    public void setPieceQuality(int pieceQuality) {
        this.pieceQuality = Math.max(8, Math.min(64, pieceQuality));
        invalidateGeometry();
        renderNow();
    }

    public boolean isShowLabels() {
        return showLabels;
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        repaint();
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

    public boolean isHoverEnabled() {
        return hoverEnabled;
    }

    public void setHoverEnabled(boolean hoverEnabled) {
        this.hoverEnabled = hoverEnabled;
        if (!hoverEnabled) {
            updateHover(-1, -1);
        }
    }

    /** Kamera-Azimut in Radiant. */
    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
        renderNow();
    }

    /** Kamera-Elevation in Radiant (0.06 = flach über dem Brett, 1.5 = Vogelperspektive). */
    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = clamp(pitch, MIN_PITCH, MAX_PITCH);
        renderNow();
    }

    /** Kameraabstand zum Brettmittelpunkt. */
    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = clamp(distance, 3f, 60f);
        renderNow();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        ensureTimerState();
    }

    public float getAutoRotateSpeed() {
        return autoRotateSpeed;
    }

    public void setAutoRotateSpeed(float autoRotateSpeed) {
        this.autoRotateSpeed = autoRotateSpeed;
    }

    /** Reveal-Animation (Figuren wachsen aus dem Brett) und weiche Hover-Übergänge. */
    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            revealProgress = 1f;
            hoverAmount = hoverTarget;
            invalidateGeometry();
            renderNow();
        }
        ensureTimerState();
    }

    /** Zeile der zuletzt selektierten Figur, oder {@code -1}. */
    public int getSelectedRow() {
        return selectedRow;
    }

    /** Spalte der zuletzt selektierten Figur, oder {@code -1}. */
    public int getSelectedColumn() {
        return selectedColumn;
    }

    /** Setzt die Auswahl programmatisch; {@code -1/-1} hebt sie auf. */
    public void setSelectedCell(int row, int column) {
        if (selectedRow == row && selectedColumn == column) {
            return;
        }
        selectedRow = row;
        selectedColumn = column;
        FChessboardCell cell = cellAt(row, column);
        fireCellSelected(cell, row, column);
        renderNow();
    }

    /** Zeile der gehoverten Figur, oder {@code -1}. */
    public int getHoveredRow() {
        return hoverRow;
    }

    /** Spalte der gehoverten Figur, oder {@code -1}. */
    public int getHoveredColumn() {
        return hoverColumn;
    }

    /** Dreiecke des letzten Renderdurchlaufs (inklusive Brett). */
    public long getLastTriangleCount() {
        return lastTriangleCount;
    }

    /** Dauer des letzten Renderdurchlaufs in Millisekunden. */
    public long getLastRenderMillis() {
        return lastRenderMillis;
    }

    public void addFDataChessboardListener(FDataChessboardListener l) {
        listenerList.add(FDataChessboardListener.class, l);
    }

    public void removeFDataChessboardListener(FDataChessboardListener l) {
        listenerList.remove(FDataChessboardListener.class, l);
    }

    /**
     * Bündelt mehrere Property-Änderungen zu einem einzigen Renderdurchlauf. Ohne das würde
     * etwa {@link FDataChessboardStyler#apply(FDataChessboard)} das komplette Brett rund
     * zwanzigmal hintereinander rendern. Immer im Paar mit {@link #endUpdate()} verwenden,
     * am besten im {@code try/finally}.
     */
    public void beginUpdate() {
        updateDepth++;
    }

    /** Gegenstück zu {@link #beginUpdate()}; rendert einmal nach, falls zwischenzeitlich nötig. */
    public void endUpdate() {
        updateDepth--;
        if (updateDepth <= 0) {
            updateDepth = 0;
            if (renderPending) {
                renderPending = false;
                renderNow();
            }
        }
    }

    /** Startet die Reveal-Animation von vorn (Figuren wachsen erneut aus dem Brett). */
    public void replayReveal() {
        restartReveal();
        renderNow();
    }

    /** Setzt die Kamera auf die Ausgangsposition zurück. */
    public void resetCamera() {
        yaw = 0.72f;
        pitch = 0.62f;
        distance = defaultDistance();
        renderNow();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return new Dimension(640, 480);
    }

    // ----------------------------------------------------------- Rendering

    /**
     * Erzwingt einen sofortigen, synchronen Renderdurchlauf auf dem EDT. Auch ohne sichtbares
     * Fenster nutzbar — die Komponente rendert dann in ihre {@link #getPreferredSize()}.
     */
    public void renderNow() {
        if (updateDepth > 0) {
            renderPending = true;
            return;
        }
        int w = getWidth();
        int h = getHeight();
        if (w <= 1 || h <= 1) {
            Dimension d = getPreferredSize();
            w = d.width;
            h = d.height;
        }
        w = Math.max(1, w);
        h = Math.max(1, h);

        long t0 = System.currentTimeMillis();
        FTheme theme = FTheme.getInstance();

        rebuildPieces();

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        paintBackdrop(image, theme, w, h);

        float[] zBuffer = new float[w * h];
        Rasterizer.clearZBuffer(zBuffer);

        int rows = model.getRowCount();
        int cols = model.getColumnCount();
        float boardW = cols * TILE + 2f * BOARD_MARGIN;
        float boardD = rows * TILE + 2f * BOARD_MARGIN;

        Vec3 cameraPos = cameraPosition();
        Mat4 view = Mat4.lookAt(cameraPos, Vec3.ZERO, new Vec3(0, 1, 0));
        Mat4 projection = Mat4.perspective((float) Math.toRadians(FOV_Y_DEG), (float) w / h, NEAR, FAR);

        Vec3 keyLightPos = keyLightPosition(boardW, boardD);
        List<PointLight> lights = new ArrayList<PointLight>(2);
        lights.add(new PointLight(keyLightPos, warmLight(theme), 1.35f));
        lights.add(new PointLight(new Vec3(-boardW * 0.7f, boardD * 0.55f, -boardD * 0.6f),
                theme.getAccent(), 0.55f));

        List<ShadowSource> shadowSources = null;
        if (showShadows && !isRevealing()) {
            ensureShadowMap(keyLightPos, boardW, boardD);
            shadowSources = Arrays.<ShadowSource>asList(shadowMap, null);
        }

        int triangles = 0;
        triangles += renderBoard(image, zBuffer, view, projection, cameraPos, lights,
                shadowSources, theme, boardW, boardD, rows, cols);
        triangles += renderPieces(image, zBuffer, view, projection, cameraPos, lights, shadowSources);

        projectPieces(view, projection, cameraPos, w, h);

        this.frame = image;
        this.lastTriangleCount = triangles;
        this.lastRenderMillis = System.currentTimeMillis() - t0;
        fireBoardRendered(triangles, lastRenderMillis);
        repaint();
    }

    /** Weicher Vertikalverlauf als Hintergrund — der Rasterizer überschreibt ihn per Z-Buffer. */
    private void paintBackdrop(BufferedImage image, FTheme theme, int w, int h) {
        Graphics2D g = image.createGraphics();
        Color top = FColors.darken(theme.getBackground(), 0.18f);
        Color bottom = FColors.blend(theme.getBackground(), theme.getSurface(), 0.55f);
        g.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g.fillRect(0, 0, w, h);
        g.dispose();
    }

    private int renderBoard(BufferedImage image, float[] zBuffer, Mat4 view, Mat4 projection,
                            Vec3 cameraPos, List<PointLight> lights, List<ShadowSource> shadows,
                            FTheme theme, float boardW, float boardD, int rows, int cols) {
        int triangles = 0;

        // Platte: ungleichförmig skalierter Würfel. Seine Normalen sind achsparallel und
        // bleiben es auch unter einer Diagonalskalierung — hier ist die fehlende inverse
        // Transponierte im Rasterizer also unkritisch.
        Mesh slab = MeshFactory.cube(1f);
        Mat4 slabModel = Mat4.translation(0, -BOARD_THICKNESS / 2f, 0)
                .multiply(Mat4.scale(boardW, BOARD_THICKNESS, boardD));
        PhongMaterial slabMat = PhongMaterial.matte(FColors.darken(theme.getSurface(), 0.35f));
        Rasterizer.render(slab, slabModel, view, projection, image, zBuffer,
                new PhongShader(slabMat, cameraPos, lights, shadows, Color.WHITE, ambientIntensity));
        triangles += slab.triangleCount();

        // Felder: hauchdünn über der Platte, damit sie den Schatten annehmen ohne Z-Fighting.
        Mesh tile = MeshFactory.plane(TILE * 0.985f, TILE * 0.985f);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Color base = ((r + c) % 2 == 0) ? lightTileColor : darkTileColor;
                if (r == hoverRow || c == hoverColumn) {
                    base = FColors.blend(base, theme.getPrimary(), 0.22f * hoverAmount);
                }
                if (r == selectedRow && c == selectedColumn) {
                    base = FColors.blend(base, theme.getPrimary(), 0.45f);
                }
                PhongMaterial mat = new PhongMaterial(base, Color.WHITE, 0.22f, 0.80f, 0.10f, 12f);
                Mat4 m = Mat4.translation(worldX(c, cols), 0.012f, worldZ(r, rows));
                Rasterizer.render(tile, m, view, projection, image, zBuffer,
                        new PhongShader(mat, cameraPos, lights, shadows, Color.WHITE, ambientIntensity));
                triangles += tile.triangleCount();
            }
        }
        return triangles;
    }

    private int renderPieces(BufferedImage image, float[] zBuffer, Mat4 view, Mat4 projection,
                             Vec3 cameraPos, List<PointLight> lights, List<ShadowSource> shadows) {
        int triangles = 0;
        int quality = effectiveQuality();

        // Während der Reveal-Animation ändert sich jede Figurenhöhe pro Frame. Würden wir dabei
        // die Höhe weiter in die Geometrie backen, entstünden pro Bild bis zu 64 neue Meshes und
        // der Cache liefe permanent über. Für die Dauer der Animation wird deshalb ein Mesh in
        // Endhöhe vertikal skaliert — die Normalen kippen dadurch leicht, was an bewegten
        // Figuren nicht auffällt. Sobald die Animation steht, greift wieder die exakte,
        // eingebackene Geometrie.
        boolean scaleInstead = isRevealing();

        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            if (p.height <= 0.001f) {
                continue;
            }
            Mesh mesh;
            Mat4 modelMatrix;
            if (scaleInstead && p.fullHeight > 0.001f) {
                mesh = FPieceMeshFactory.forShape(p.shape, quality, pieceRadiusScale, p.fullHeight);
                modelMatrix = Mat4.translation(p.worldX, 0f, p.worldZ)
                        .multiply(Mat4.scale(1f, p.height / p.fullHeight, 1f));
            } else {
                mesh = FPieceMeshFactory.forShape(p.shape, quality, pieceRadiusScale, p.height);
                modelMatrix = Mat4.translation(p.worldX, 0f, p.worldZ);
            }

            boolean lifted = (p.row == hoverRow && p.column == hoverColumn)
                    || (p.row == selectedRow && p.column == selectedColumn);
            PhongMaterial mat = lifted
                    ? p.material.buildHighlighted(p.color, Math.max(hoverAmount, 0.6f))
                    : p.material.build(p.color);
            Rasterizer.render(mesh, modelMatrix, view, projection, image, zBuffer,
                    new PhongShader(mat, cameraPos, lights, shadows, Color.WHITE, ambientIntensity));
            triangles += mesh.triangleCount();
        }
        return triangles;
    }

    /**
     * Baut die Shadow Map neu, falls die Geometrie sich geändert hat. Die Karte hängt
     * <b>nur</b> von Licht und Geometrie ab, nicht von der Kamera — deshalb überlebt sie
     * Orbit und Zoom unverändert, und nur Daten- oder Höhenänderungen invalidieren sie.
     */
    private void ensureShadowMap(Vec3 lightPos, float boardW, float boardD) {
        if (!shadowDirty && shadowMap != null) {
            return;
        }
        List<SceneNode> casters = new ArrayList<SceneNode>(pieces.size() + 1);
        int quality = Math.max(10, effectiveQuality() / 2); // Tiefenpass braucht keine feine Silhouette
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            if (p.height <= 0.001f) {
                continue;
            }
            casters.add(new SceneNode(
                    FPieceMeshFactory.forShape(p.shape, quality, pieceRadiusScale, p.height),
                    Mat4.translation(p.worldX, 0f, p.worldZ)));
        }
        if (casters.isEmpty()) {
            shadowMap = null;
            shadowDirty = false;
            return;
        }

        Mat4 lightView = Mat4.lookAt(lightPos, Vec3.ZERO, new Vec3(0, 1, 0));
        float extent = 0.5f * (float) Math.sqrt(boardW * boardW + boardD * boardD) + maxPieceHeight;
        float depth = lightPos.length() + extent * 2f;
        Mat4 lightProjection = Mat4.orthographic(-extent, extent, -extent, extent, 0.1f, depth);

        shadowMap = ShadowMap.render(casters, lightView, lightProjection, shadowMapSize, shadowMapSize);
        shadowDirty = false;
    }

    /** Übersetzt das Model in die flache Renderliste — einmal pro Frame, nicht pro Zeichenschritt. */
    private void rebuildPieces() {
        pieces.clear();
        int rows = model.getRowCount();
        int cols = model.getColumnCount();
        if (rows == 0 || cols == 0) {
            return;
        }
        double min = model.getMinValue();
        double max = model.getMaxValue();
        int maxDiag = Math.max(1, rows + cols - 2);

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                FChessboardCell cell = model.getCell(r, c);
                if (cell == null) {
                    continue;
                }
                float t = clamp(heightMode.normalize(cell.getValue(), min, max), 0f, 1f);
                float full = minPieceHeight + t * (maxPieceHeight - minPieceHeight);

                // Diagonaler Versatz: die Figuren wachsen als Welle über das Brett statt alle zugleich.
                float delay = (float) (r + c) / maxDiag * 0.45f;
                float local = clamp((revealProgress - delay) / (1f - 0.45f), 0f, 1f);
                float grown = full * easeOutBack(local);

                Piece p = new Piece();
                p.row = r;
                p.column = c;
                p.cell = cell;
                p.shape = cell.getShape() != null ? cell.getShape() : defaultShape;
                p.material = cell.getMaterial();
                p.color = colorScale.colorFor(cell.getValue(), min, max, colorLow, colorMid, colorHigh);
                p.fullHeight = quantize(full);
                p.height = quantize(Math.max(0f, grown));
                p.worldX = worldX(c, cols);
                p.worldZ = worldZ(r, rows);
                pieces.add(p);
            }
        }
    }

    /**
     * Projiziert Figurenfuß, -spitze und -radius in den Bildschirmraum. Das dient dem Picking
     * (siehe {@link #pick(int, int)}) und der Platzierung der Achsenbeschriftung — beides
     * braucht damit keinen zweiten Renderdurchlauf.
     */
    private void projectPieces(Mat4 view, Mat4 projection, Vec3 cameraPos, int w, int h) {
        Mat4 viewProj = projection.multiply(view);
        Vec3 forward = Vec3.ZERO.sub(cameraPos).normalize();
        Vec3 right = forward.cross(new Vec3(0, 1, 0)).normalize();

        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            Vec3 base = new Vec3(p.worldX, 0f, p.worldZ);
            Vec3 top = new Vec3(p.worldX, p.height, p.worldZ);
            Vec3 side = base.add(right.scale(pieceRadiusScale * p.shape.getMaxRadius()));

            float[] sBase = toScreen(viewProj, base, w, h);
            float[] sTop = toScreen(viewProj, top, w, h);
            float[] sSide = toScreen(viewProj, side, w, h);

            p.visible = sBase != null && sTop != null;
            if (!p.visible) {
                continue;
            }
            p.baseX = sBase[0];
            p.baseY = sBase[1];
            p.topX = sTop[0];
            p.topY = sTop[1];
            p.screenRadius = sSide == null ? 6f
                    : Math.max(3f, (float) Math.hypot(sSide[0] - sBase[0], sSide[1] - sBase[1]));
            p.cameraDistance = base.sub(cameraPos).length();
        }

        projectLabelAnchors(viewProj, w, h);
    }

    /**
     * Projiziert die Ankerpunkte der Achsenbeschriftung: Zeilen an die linke (-X), Spalten an
     * die vordere (+Z) Brettkante, jeweils leicht außerhalb der Platte.
     */
    private void projectLabelAnchors(Mat4 viewProj, int w, int h) {
        int rows = model.getRowCount();
        int cols = model.getColumnCount();
        rowLabelAnchor = new float[rows][];
        colLabelAnchor = new float[cols][];

        float leftX = worldX(0, cols) - TILE / 2f - BOARD_MARGIN * 0.55f;
        float frontZ = worldZ(rows - 1, rows) + TILE / 2f + BOARD_MARGIN * 0.55f;

        for (int r = 0; r < rows; r++) {
            rowLabelAnchor[r] = toScreen(viewProj, new Vec3(leftX, 0.02f, worldZ(r, rows)), w, h);
        }
        for (int c = 0; c < cols; c++) {
            colLabelAnchor[c] = toScreen(viewProj, new Vec3(worldX(c, cols), 0.02f, frontZ), w, h);
        }
    }

    /** @return {@code {x, y}} in Pixeln, oder {@code null}, wenn der Punkt hinter der Kamera liegt */
    private float[] toScreen(Mat4 viewProj, Vec3 world, int w, int h) {
        Vec4 clip = viewProj.transform(world, 1f);
        if (clip.w <= 1e-5f) {
            return null;
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        return new float[]{(ndcX * 0.5f + 0.5f) * w, (1f - (ndcY * 0.5f + 0.5f)) * h};
    }

    // ------------------------------------------------------------- Picking

    /**
     * Findet die Figur unter einem Bildschirmpunkt. Statt eines zweiten Renderdurchlaufs mit
     * ID-Buffer wird die projizierte Silhouette als Strecke Fuß→Spitze mit projiziertem Radius
     * getestet; die kameranächste Treffer-Figur gewinnt. Für Figuren, die immer aufrecht auf
     * ihrem Feld stehen, ist diese Näherung praktisch deckungsgleich mit der echten Silhouette
     * — und um Größenordnungen billiger.
     *
     * @return getroffene Figur oder {@code null}
     */
    public Piece pick(int x, int y) {
        List<Piece> sorted = new ArrayList<Piece>(pieces);
        java.util.Collections.sort(sorted, new Comparator<Piece>() {
            @Override
            public int compare(Piece a, Piece b) {
                return Float.compare(a.cameraDistance, b.cameraDistance);
            }
        });
        for (int i = 0; i < sorted.size(); i++) {
            Piece p = sorted.get(i);
            if (!p.visible || p.height <= 0.001f) {
                continue;
            }
            float d = distanceToSegment(x, y, p.baseX, p.baseY, p.topX, p.topY);
            if (d <= p.screenRadius * 1.05f) {
                return p;
            }
        }
        return null;
    }

    private void updateHover(int x, int y) {
        if (!hoverEnabled) {
            return;
        }
        Piece hit = (x < 0 || y < 0) ? null : pick(x, y);
        int newRow = hit == null ? -1 : hit.row;
        int newCol = hit == null ? -1 : hit.column;
        setCursor(Cursor.getPredefinedCursor(hit == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));

        if (newRow == hoverRow && newCol == hoverColumn) {
            if (hit != null) {
                repaint(); // Tooltip folgt der Maus, auch wenn dieselbe Figur gehovert bleibt
            }
            return;
        }
        hoverRow = newRow;
        hoverColumn = newCol;
        hoverTarget = hit == null ? 0f : 1f;
        fireCellHovered(hit == null ? null : hit.cell, newRow, newCol);
        if (animated) {
            ensureTimerState();
        } else {
            hoverAmount = hoverTarget;
        }
        renderNow();
    }

    // ----------------------------------------------------------- Animation

    private void tickAnimation() {
        boolean busy = false;

        if (autoRotate && !dragging) {
            yaw += autoRotateSpeed;
            busy = true;
        }

        if (revealProgress < revealTarget) {
            revealProgress = Math.min(revealTarget, revealProgress + 0.022f);
            invalidateGeometry();
            busy = true;
            if (revealProgress >= revealTarget) {
                settleTimer.restart(); // einmal sauber mit Schatten nachrendern
            }
        }

        if (Math.abs(hoverTarget - hoverAmount) > 0.004f) {
            hoverAmount += (hoverTarget - hoverAmount) * 0.25f;
            busy = true;
        } else if (hoverAmount != hoverTarget) {
            hoverAmount = hoverTarget;
            busy = true;
        }

        if (busy) {
            renderNow();
        } else {
            animationTimer.stop();
        }
    }

    private void ensureTimerState() {
        boolean needed = autoRotate
                || (animated && (revealProgress < revealTarget || hoverAmount != hoverTarget));
        if (needed) {
            if (!animationTimer.isRunning()) {
                animationTimer.start();
            }
        } else if (animationTimer.isRunning()) {
            animationTimer.stop();
        }
    }

    private void restartReveal() {
        if (animated && isDisplayable()) {
            revealProgress = 0f;
            revealTarget = 1f;
            interacting = true;
            ensureTimerState();
        } else {
            revealProgress = 1f;
            revealTarget = 1f;
        }
        invalidateGeometry();
    }

    private boolean isRevealing() {
        return revealProgress < revealTarget;
    }

    /** Sanftes Einschwingen mit leichtem Überschwinger — die Figuren „setzen sich“ sichtbar. */
    private static float easeOutBack(float t) {
        if (t <= 0f) {
            return 0f;
        }
        if (t >= 1f) {
            return 1f;
        }
        float c1 = 1.20f;
        float c3 = c1 + 1f;
        float p = t - 1f;
        return 1f + c3 * p * p * p + c1 * p * p;
    }

    // ------------------------------------------------------------- Overlay

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (frame != null) {
            g2.drawImage(frame, 0, 0, getWidth(), getHeight(), null);
        } else if (isOpaque()) {
            g2.setColor(FTheme.getInstance().getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        FTheme theme = FTheme.getInstance();
        if (showLabels) {
            paintLabels(g2, theme);
        }
        if (showLegend) {
            paintLegend(g2, theme);
        }
        if (showTooltip && hoverRow >= 0 && hoverAmount > 0.05f) {
            paintTooltip(g2, theme);
        }
        g2.dispose();
    }

    /**
     * Achsenbeschriftung im Bildschirmraum an den projizierten Brettkanten. Die Ankerpunkte
     * stammen aus der Weltgeometrie, nicht aus den Figuren — sonst hätten Zeilen ohne belegtes
     * erstes Feld keine Beschriftung. Gezeichnet wird horizontal in Bildschirmkoordinaten,
     * damit die Labels lesbar bleiben, statt mit dem Brett wegzukippen.
     */
    private void paintLabels(Graphics2D g2, FTheme theme) {
        if (rowLabelAnchor == null || colLabelAnchor == null) {
            return;
        }
        g2.setFont(theme.getFont(FFontRole.CAPTION));
        FontMetrics fm = g2.getFontMetrics();

        for (int r = 0; r < rowLabelAnchor.length; r++) {
            float[] a = rowLabelAnchor[r];
            String label = model.getRowLabel(r);
            if (a == null || label == null) {
                continue;
            }
            drawShadowedString(g2, label,
                    a[0] - fm.stringWidth(label) - 6f, a[1] + fm.getAscent() * 0.36f, theme);
        }
        for (int c = 0; c < colLabelAnchor.length; c++) {
            float[] a = colLabelAnchor[c];
            String label = model.getColumnLabel(c);
            if (a == null || label == null) {
                continue;
            }
            drawShadowedString(g2, label,
                    a[0] - fm.stringWidth(label) / 2f, a[1] + fm.getAscent(), theme);
        }
    }

    private void drawShadowedString(Graphics2D g2, String text, float x, float y, FTheme theme) {
        g2.setColor(FColors.withAlpha(theme.getShadow(), 150));
        g2.drawString(text, x + 1f, y + 1f);
        g2.setColor(theme.getTextMuted());
        g2.drawString(text, x, y);
    }

    /** Farbrampe plus Materiallegende — die dritte Dimension braucht eine Lesehilfe. */
    private void paintLegend(Graphics2D g2, FTheme theme) {
        int pad = 14;
        int barW = 132;
        int barH = 10;
        int x = pad;
        int y = getHeight() - pad - 52;

        Font font = theme.getFont(FFontRole.CAPTION);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();

        double min = model.getMinValue();
        double max = model.getMaxValue();

        if (colorScale != FBoardColorScale.UNIFORM) {
            for (int i = 0; i < barW; i++) {
                float t = (float) i / (barW - 1);
                double v = min + t * (max - min);
                g2.setColor(colorScale.colorFor(v, min, max, colorLow, colorMid, colorHigh));
                g2.fillRect(x + i, y, 1, barH);
            }
            g2.setColor(FColors.withAlpha(theme.getGlassRim(), 170));
            g2.drawRect(x, y, barW - 1, barH);

            g2.setColor(theme.getTextMuted());
            g2.drawString(formatValue(min), x, y - 4);
            String maxLabel = formatValue(max);
            g2.drawString(maxLabel, x + barW - fm.stringWidth(maxLabel), y - 4);
        }

        int gy = y + barH + 16;
        FPieceMaterial[] materials = FPieceMaterial.values();
        int gx = x;
        for (int i = 0; i < materials.length; i++) {
            paintMaterialGlyph(g2, gx, gy - 8, materials[i], theme);
            g2.setColor(theme.getTextMuted());
            g2.drawString(materials[i].getDisplayName(), gx + 16, gy);
            gx += 16 + fm.stringWidth(materials[i].getDisplayName()) + 14;
        }
    }

    /** Kleines 11px-Symbol, das den Materialcharakter andeutet (matt / Glanzpunkt / Glaskante). */
    private void paintMaterialGlyph(Graphics2D g2, int x, int y, FPieceMaterial material, FTheme theme) {
        int d = 11;
        switch (material) {
            case GLOSSY:
                g2.setColor(theme.getPrimary());
                g2.fillOval(x, y, d, d);
                g2.setColor(FColors.withAlpha(Color.WHITE, 220));
                g2.fillOval(x + 3, y + 2, 3, 3);
                break;
            case GLASS:
                g2.setColor(FColors.withAlpha(theme.getPrimary(), 90));
                g2.fillOval(x, y, d, d);
                g2.setColor(FColors.withAlpha(Color.WHITE, 200));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawOval(x, y, d, d);
                break;
            case MATTE:
            default:
                g2.setColor(FColors.darken(theme.getPrimary(), 0.25f));
                g2.fillOval(x, y, d, d);
                break;
        }
    }

    /**
     * Detail-Popup direkt auf die Canvas gemalt (kein {@code JWindow}): kein Fokus- oder
     * Z-Order-Flackern, korrektes Clipping am Komponentenrand, und es folgt der Kamera ohne
     * eigenen Repaint-Pfad.
     */
    private void paintTooltip(Graphics2D g2, FTheme theme) {
        FChessboardCell cell = cellAt(hoverRow, hoverColumn);
        if (cell == null) {
            return;
        }

        String header = cell.getLabel() != null ? cell.getLabel() : describeCell(hoverRow, hoverColumn);
        String valueLine = formatValue(cell.getValue())
                + (model.getValueUnit() != null ? " " + model.getValueUnit() : "");
        String materialLine = cell.getMaterial().getDisplayName()
                + "  ·  " + (cell.getShape() != null ? cell.getShape() : defaultShape).getDisplayName();

        Font headerFont = theme.getFont(FFontRole.LABEL);
        Font bodyFont = theme.getFont(FFontRole.CAPTION);
        FontMetrics hfm = g2.getFontMetrics(headerFont);
        FontMetrics bfm = g2.getFontMetrics(bodyFont);

        int padX = 12;
        int padY = 10;
        int lineGap = 4;
        int textW = Math.max(hfm.stringWidth(header),
                Math.max(bfm.stringWidth(valueLine), bfm.stringWidth(materialLine)));
        int w = textW + padX * 2 + 6;
        int h = padY * 2 + hfm.getHeight() + bfm.getHeight() * 2 + lineGap * 2;

        Piece p = pieceAt(hoverRow, hoverColumn);
        float anchorX = p != null && p.visible ? p.topX : mouseX;
        float anchorY = p != null && p.visible ? p.topY : mouseY;
        int x = (int) (anchorX + 18);
        int y = (int) (anchorY - h - 12);
        x = Math.max(6, Math.min(getWidth() - w - 6, x));
        y = Math.max(6, Math.min(getHeight() - h - 6, y));

        float alpha = clamp(hoverAmount, 0f, 1f);
        java.awt.Composite oldComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        RoundRectangle2D.Float shadowShape = new RoundRectangle2D.Float(x + 2, y + 3, w, h, 14, 14);
        g2.setColor(FColors.withAlpha(theme.getShadow(), 110));
        g2.fill(shadowShape);

        RoundRectangle2D.Float body = new RoundRectangle2D.Float(x, y, w, h, 14, 14);
        g2.setPaint(new GradientPaint(x, y, FColors.withAlpha(theme.getGlassBody(), 245),
                x, y + h, FColors.withAlpha(FColors.darken(theme.getGlassBody(), 0.22f), 245)));
        g2.fill(body);
        g2.setColor(FColors.withAlpha(theme.getGlassRim(), 200));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(body);

        // Akzentkante links in der Wertfarbe der Figur — verbindet Popup und Figur optisch.
        Color accent = colorScale.colorFor(cell.getValue(), model.getMinValue(), model.getMaxValue(),
                colorLow, colorMid, colorHigh);
        g2.setColor(accent);
        g2.fillRoundRect(x + 4, y + 8, 3, h - 16, 3, 3);

        int ty = y + padY + hfm.getAscent();
        g2.setFont(headerFont);
        g2.setColor(theme.getText());
        g2.drawString(header, x + padX + 6, ty);

        ty += lineGap + bfm.getAscent() + 2;
        g2.setFont(bodyFont);
        g2.setColor(theme.getPrimary());
        g2.drawString(valueLine, x + padX + 6, ty);

        ty += lineGap + bfm.getHeight() - 2;
        g2.setColor(theme.getTextMuted());
        g2.drawString(materialLine, x + padX + 6, ty);

        g2.setComposite(oldComposite);
    }

    // -------------------------------------------------------------- Helfer

    private void applyThemeColors(FTheme theme) {
        colorLow = theme.getAccent();
        colorMid = FColors.blend(theme.getSurface(), theme.getTextMuted(), 0.35f);
        colorHigh = theme.getPrimary();
        lightTileColor = FColors.lighten(theme.getSurface(), 0.16f);
        darkTileColor = FColors.darken(theme.getSurface(), 0.22f);
    }

    private Vec3 cameraPosition() {
        float cy = (float) Math.cos(pitch);
        return new Vec3(
                cy * (float) Math.sin(yaw) * distance,
                (float) Math.sin(pitch) * distance,
                cy * (float) Math.cos(yaw) * distance);
    }

    private Vec3 keyLightPosition(float boardW, float boardD) {
        // Bewusst kamera-unabhängig: sonst müsste die Shadow Map bei jeder Orbit-Bewegung neu.
        return new Vec3(boardW * 0.75f, Math.max(6f, maxPieceHeight * 4.2f), boardD * 0.62f);
    }

    private Color warmLight(FTheme theme) {
        return FColors.blend(Color.WHITE, theme.getPrimary(), 0.18f);
    }

    private float defaultDistance() {
        int rows = Math.max(1, model.getRowCount());
        int cols = Math.max(1, model.getColumnCount());
        return Math.max(7f, 1.35f * (float) Math.sqrt(rows * rows + cols * cols));
    }

    private float worldX(int column, int columnCount) {
        return (column - (columnCount - 1) / 2f) * TILE;
    }

    private float worldZ(int row, int rowCount) {
        return (row - (rowCount - 1) / 2f) * TILE;
    }

    /** Quantisiert Höhen, damit die Reveal-Animation den Geometrie-Cache nicht sprengt. */
    private static float quantize(float height) {
        return Math.round(height * 120f) / 120f;
    }

    private int effectiveQuality() {
        return (interacting || dragging || isRevealing())
                ? Math.max(8, pieceQuality / 2)
                : pieceQuality;
    }

    private void invalidateGeometry() {
        shadowDirty = true;
    }

    private FChessboardCell cellAt(int row, int column) {
        if (row < 0 || column < 0 || row >= model.getRowCount() || column >= model.getColumnCount()) {
            return null;
        }
        return model.getCell(row, column);
    }

    private Piece pieceAt(int row, int column) {
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            if (p.row == row && p.column == column) {
                return p;
            }
        }
        return null;
    }

    private String describeCell(int row, int column) {
        String r = model.getRowLabel(row);
        String c = model.getColumnLabel(column);
        if (r == null) {
            r = "Zeile " + (row + 1);
        }
        if (c == null) {
            c = "Spalte " + (column + 1);
        }
        return r + " × " + c;
    }

    private static String formatValue(double v) {
        double a = Math.abs(v);
        if (a >= 1000d) {
            return String.format("%,.0f", v);
        }
        if (a >= 10d) {
            return String.format("%.1f", v);
        }
        return String.format("%.2f", v);
    }

    private static float distanceToSegment(float px, float py, float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float lenSq = dx * dx + dy * dy;
        if (lenSq < 1e-6f) {
            return (float) Math.hypot(px - x1, py - y1);
        }
        float t = ((px - x1) * dx + (py - y1) * dy) / lenSq;
        t = clamp(t, 0f, 1f);
        return (float) Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    // ------------------------------------------------------------- Events

    private void fireCellHovered(FChessboardCell cell, int row, int column) {
        Object[] l = listenerList.getListenerList();
        for (int i = l.length - 2; i >= 0; i -= 2) {
            if (l[i] == FDataChessboardListener.class) {
                ((FDataChessboardListener) l[i + 1]).cellHovered(cell, row, column);
            }
        }
    }

    private void fireCellSelected(FChessboardCell cell, int row, int column) {
        Object[] l = listenerList.getListenerList();
        for (int i = l.length - 2; i >= 0; i -= 2) {
            if (l[i] == FDataChessboardListener.class) {
                ((FDataChessboardListener) l[i + 1]).cellSelected(cell, row, column);
            }
        }
    }

    private void fireBoardRendered(int triangleCount, long millis) {
        Object[] l = listenerList.getListenerList();
        for (int i = l.length - 2; i >= 0; i -= 2) {
            if (l[i] == FDataChessboardListener.class) {
                ((FDataChessboardListener) l[i + 1]).boardRendered(triangleCount, millis);
            }
        }
    }

    // -------------------------------------------------------------- Piece

    /**
     * Eine gerenderte Figur samt ihrer Bildschirmprojektion. Wird pro Frame neu aufgebaut und
     * von {@link FDataChessboard#pick(int, int)} sowie der Beschriftung mitgenutzt.
     */
    public static final class Piece {

        private int row;
        private int column;
        private FChessboardCell cell;
        private FPieceShape shape;
        private FPieceMaterial material;
        private Color color;
        private float height;
        private float fullHeight;
        private float worldX;
        private float worldZ;

        private boolean visible;
        private float baseX;
        private float baseY;
        private float topX;
        private float topY;
        private float screenRadius;
        private float cameraDistance;

        public int getRow() {
            return row;
        }

        public int getColumn() {
            return column;
        }

        public FChessboardCell getCell() {
            return cell;
        }

        public FPieceShape getShape() {
            return shape;
        }

        public FPieceMaterial getMaterial() {
            return material;
        }

        /** Aktuelle Weltmaß-Höhe inklusive laufender Reveal-Animation. */
        public float getHeight() {
            return height;
        }

        /** Farbe aus der aktiven {@link FBoardColorScale}. */
        public Color getColor() {
            return color;
        }
    }
}
