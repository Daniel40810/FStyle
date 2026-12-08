package com.dan.fmaptiles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.HashSet;
import java.util.Set;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Interaktive Kachel-Übersicht im F-Style (ReagenzglasBar / Laboratory Dark)
 * für die Cache-Konfiguration von {@code FSpatialMap}: zeigt ein Slippy-Map-Kachelraster
 * bei einer Zoomstufe, markiert Cache-Zustand je Kachel (leer/gecacht/ausgewählt/lädt/Fehler)
 * und erlaubt Rechteck- oder Einzel-Auswahl per Maus. Aus der Auswahl lässt sich per
 * {@link #getCacheConfig(String)} direkt ein Prefetch-Auftrag ({@link FTileCacheConfig}) erzeugen.
 * <p>
 * Rendert ausschließlich aus dem gebundenen {@link FTileSelectorModel} — Model austauschbar,
 * Komponente bindet sich automatisch um.
 */
public class FMapTileSelector extends JComponent {

    private FTileSelectorModel model;
    private FTileSelectMode selectMode = FTileSelectMode.RECTANGLE;

    private int cellSize = 28;
    private int cellGap = 2;
    private static final int HEADER_HEIGHT = 20;

    private Color glowColor = new Color(0x00, 0xB5, 0xAD);
    private Color selectedTop = new Color(0x00, 0xB5, 0xAD);
    private Color selectedBottom = new Color(0x8B, 0x00, 0x24);
    private Color cachedColor = new Color(0x3A, 0x6B, 0x4A);
    private Color errorColor = new Color(0xB3, 0x1B, 0x2E);
    private Color queuedColor = new Color(0x8A, 0x8A, 0x2E);
    private Color glassRim = new Color(140, 200, 255, 150);
    private Color glassBody = new Color(180, 220, 255, 40);

    private boolean showCoordLabels = true;
    private boolean animated = true;

    private Timer timer;
    private float[] hoverProgress = new float[0];
    private int hoverIdx = -1;
    private double pulsePhase = 0.0;

    private boolean dragging = false;
    private boolean dragReplace = true;
    private int anchorCol, anchorRow, dragCol, dragRow;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if ("gridSize".equals(evt.getPropertyName())) {
                ensureHoverCapacity();
                revalidate();
            }
            if ("selection".equals(evt.getPropertyName())) {
                firePropertyChange("selection", null, model.getSelectedTiles());
            }
            repaint();
        }
    };

    public FMapTileSelector() {
        this(new DefaultFTileSelectorModel());
    }

    public FMapTileSelector(FTileSelectorModel model) {
        setOpaque(false);
        setModel(model);
        setPreferredSize(computePreferredSize());
        installMouseHandlers();
        installTimer();
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public FTileSelectorModel getModel() {
        return model;
    }

    public void setModel(FTileSelectorModel newModel) {
        if (newModel == null) throw new IllegalArgumentException("model darf nicht null sein");
        if (this.model == newModel) return;
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = newModel;
        this.model.addPropertyChangeListener(modelListener);
        ensureHoverCapacity();
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FTileSelectMode getSelectMode() { return selectMode; }
    public void setSelectMode(FTileSelectMode selectMode) {
        this.selectMode = selectMode != null ? selectMode : FTileSelectMode.RECTANGLE;
        dragging = false;
        repaint();
    }

    public int getCellSize() { return cellSize; }
    public void setCellSize(int cellSize) {
        this.cellSize = Math.max(8, cellSize);
        setPreferredSize(computePreferredSize());
        revalidate();
        repaint();
    }

    public int getCellGap() { return cellGap; }
    public void setCellGap(int cellGap) {
        this.cellGap = Math.max(0, cellGap);
        setPreferredSize(computePreferredSize());
        revalidate();
        repaint();
    }

    public Color getGlowColor() { return glowColor; }
    public void setGlowColor(Color c) { this.glowColor = c; repaint(); }

    public Color getSelectedTop() { return selectedTop; }
    public void setSelectedTop(Color c) { this.selectedTop = c; repaint(); }

    public Color getSelectedBottom() { return selectedBottom; }
    public void setSelectedBottom(Color c) { this.selectedBottom = c; repaint(); }

    public Color getCachedColor() { return cachedColor; }
    public void setCachedColor(Color c) { this.cachedColor = c; repaint(); }

    public Color getErrorColor() { return errorColor; }
    public void setErrorColor(Color c) { this.errorColor = c; repaint(); }

    public Color getQueuedColor() { return queuedColor; }
    public void setQueuedColor(Color c) { this.queuedColor = c; repaint(); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Color getGlassBody() { return glassBody; }
    public void setGlassBody(Color c) { this.glassBody = c; repaint(); }

    public boolean isShowCoordLabels() { return showCoordLabels; }
    public void setShowCoordLabels(boolean v) { this.showCoordLabels = v; repaint(); }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean v) {
        this.animated = v;
        if (!v && timer != null) timer.stop();
    }

    // ------------------------------------------------------------------
    // Komfort-API (delegiert an Model)
    // ------------------------------------------------------------------

    public int getZoom() { return model.getZoom(); }
    public void setZoom(int zoom) { model.setZoom(zoom); }

    public void setGridOrigin(int tileX, int tileY) { model.setOrigin(tileX, tileY); }
    public void setGridSize(int cols, int rows) {
        model.setGridSize(cols, rows);
        setPreferredSize(computePreferredSize());
        revalidate();
    }

    public Set<FTileCoord> getSelectedTiles() { return model.getSelectedTiles(); }
    public void clearSelection() { model.clearSelection(); }

    public void setTileState(FTileCoord coord, FTileState state) { model.setState(coord, state); }

    /** Baut aus der aktuellen Auswahl einen Prefetch-Auftrag (Standard: 18 KB/Kachel geschätzt). */
    public FTileCacheConfig getCacheConfig(String layerName) {
        return getCacheConfig(layerName, 18_000L);
    }

    public FTileCacheConfig getCacheConfig(String layerName, long avgTileBytes) {
        return FTileCacheConfig.fromSelection(layerName, model.getSelectedTiles(), avgTileBytes);
    }

    // ------------------------------------------------------------------
    // Geometrie-Helfer
    // ------------------------------------------------------------------

    private Dimension computePreferredSize() {
        int w = cellGap + model.getCols() * (cellSize + cellGap);
        int h = HEADER_HEIGHT + cellGap + model.getRows() * (cellSize + cellGap);
        return new Dimension(w, h);
    }

    private void ensureHoverCapacity() {
        int n = model.getCols() * model.getRows();
        if (hoverProgress.length != n) {
            hoverProgress = new float[n];
            hoverIdx = -1;
        }
    }

    private int[] pointToCell(int px, int py) {
        int col = (px - cellGap) / (cellSize + cellGap);
        int row = (py - HEADER_HEIGHT - cellGap) / (cellSize + cellGap);
        if (col < 0 || row < 0 || col >= model.getCols() || row >= model.getRows()) return null;
        return new int[] { col, row };
    }

    private java.awt.Rectangle cellRect(int col, int row) {
        int x = cellGap + col * (cellSize + cellGap);
        int y = HEADER_HEIGHT + cellGap + row * (cellSize + cellGap);
        return new java.awt.Rectangle(x, y, cellSize, cellSize);
    }

    private FTileCoord toAbsolute(int col, int row) {
        return new FTileCoord(model.getOriginX() + col, model.getOriginY() + row, model.getZoom());
    }

    // ------------------------------------------------------------------
    // Maus-Interaktion
    // ------------------------------------------------------------------

    private void installMouseHandlers() {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int[] cell = pointToCell(e.getX(), e.getY());
                if (cell == null) return;
                if (selectMode == FTileSelectMode.TOGGLE) {
                    FTileCoord coord = toAbsolute(cell[0], cell[1]);
                    model.setSelected(coord, !model.isSelected(coord));
                } else {
                    dragging = true;
                    dragReplace = !e.isShiftDown();
                    anchorCol = dragCol = cell[0];
                    anchorRow = dragRow = cell[1];
                    repaint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging) return;
                int col = clamp((e.getX() - cellGap) / (cellSize + cellGap), 0, model.getCols() - 1);
                int row = clamp((e.getY() - HEADER_HEIGHT - cellGap) / (cellSize + cellGap), 0, model.getRows() - 1);
                if (col != dragCol || row != dragRow) {
                    dragCol = col;
                    dragRow = row;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!dragging) return;
                dragging = false;
                Set<FTileCoord> rectTiles = collectPendingRect();
                if (dragReplace) {
                    model.setSelection(rectTiles);
                } else {
                    Set<FTileCoord> union = new HashSet<FTileCoord>(model.getSelectedTiles());
                    union.addAll(rectTiles);
                    model.setSelection(union);
                }
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverIdx = -1;
                ensureRunning();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int[] cell = pointToCell(e.getX(), e.getY());
                int newIdx = cell != null ? cell[1] * model.getCols() + cell[0] : -1;
                if (newIdx != hoverIdx) {
                    hoverIdx = newIdx;
                    ensureRunning();
                }
            }
        });
    }

    private Set<FTileCoord> collectPendingRect() {
        int minC = Math.min(anchorCol, dragCol), maxC = Math.max(anchorCol, dragCol);
        int minR = Math.min(anchorRow, dragRow), maxR = Math.max(anchorRow, dragRow);
        Set<FTileCoord> tiles = new HashSet<FTileCoord>();
        for (int r = minR; r <= maxR; r++) {
            for (int c = minC; c <= maxC; c++) {
                tiles.add(toAbsolute(c, r));
            }
        }
        return tiles;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ------------------------------------------------------------------
    // Animation (ein 16ms-Timer für Hover-Glow + Queued-Puls)
    // ------------------------------------------------------------------

    private void installTimer() {
        timer = new Timer(16, new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                boolean moving = false;
                for (int i = 0; i < hoverProgress.length; i++) {
                    float target = (i == hoverIdx) ? 1f : 0f;
                    float diff = target - hoverProgress[i];
                    if (Math.abs(diff) > 0.004f) {
                        hoverProgress[i] += diff * 0.22f;
                        moving = true;
                    } else if (hoverProgress[i] != target) {
                        hoverProgress[i] = target;
                    }
                }
                pulsePhase += 0.09;
                boolean hasQueued = animated && hasVisibleQueuedTile();
                repaint();
                if (!moving && !hasQueued && !dragging) {
                    timer.stop();
                }
            }
        });
    }

    private boolean hasVisibleQueuedTile() {
        for (int r = 0; r < model.getRows(); r++) {
            for (int c = 0; c < model.getCols(); c++) {
                if (model.getState(toAbsolute(c, r)) == FTileState.QUEUED) return true;
            }
        }
        return false;
    }

    private void ensureRunning() {
        if (animated && timer != null && !timer.isRunning()) {
            timer.start();
        }
        repaint();
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            paintHeader(g2);

            for (int r = 0; r < model.getRows(); r++) {
                for (int c = 0; c < model.getCols(); c++) {
                    paintCell(g2, c, r);
                }
            }

            if (dragging) {
                paintPendingRect(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintHeader(Graphics2D g2) {
        g2.setFont(getFont() != null ? getFont().deriveFont(Font.BOLD, 11f) : new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(new Color(220, 235, 240));
        String text = "Zoom " + model.getZoom() + "  ·  " + model.getSelectedTiles().size() + " Kachel(n) ausgewählt";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, cellGap, fm.getAscent());
    }

    private void paintCell(Graphics2D g2, int col, int row) {
        java.awt.Rectangle rect = cellRect(col, row);
        FTileCoord coord = toAbsolute(col, row);
        boolean selected = model.isSelected(coord);
        FTileState state = model.getState(coord);
        int idx = row * model.getCols() + col;
        float hover = idx >= 0 && idx < hoverProgress.length ? hoverProgress[idx] : 0f;

        RoundRectangle2D shape = new RoundRectangle2D.Float(rect.x, rect.y, rect.width, rect.height, 6, 6);

        // 1) Schatten
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fill(new RoundRectangle2D.Float(rect.x + 1, rect.y + 2, rect.width, rect.height, 6, 6));

        // 2) Füllung nach Zustand
        if (selected) {
            GradientPaint grad = new GradientPaint(
                    rect.x, rect.y + rect.height, selectedBottom,
                    rect.x, rect.y, selectedTop);
            g2.setPaint(grad);
            g2.fill(shape);
        } else if (state == FTileState.CACHED) {
            g2.setColor(withAlpha(cachedColor, 140));
            g2.fill(shape);
        } else if (state == FTileState.ERROR) {
            g2.setColor(withAlpha(errorColor, 160));
            g2.fill(shape);
        } else if (state == FTileState.QUEUED) {
            double pulse = 0.5 + 0.5 * Math.sin(pulsePhase + idx * 0.5);
            g2.setColor(withAlpha(queuedColor, (int) (90 + pulse * 90)));
            g2.fill(shape);
        } else {
            g2.setColor(glassBody);
            g2.fill(shape);
        }

        // 3) Glasrand
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(glassRim);
        g2.draw(shape);

        // 4) Glanzstreifen (oben links)
        Area shine = new Area(shape);
        Area clip = new Area(new java.awt.Rectangle(rect.x, rect.y, rect.width / 2, rect.height / 3));
        shine.intersect(clip);
        g2.setColor(new Color(255, 255, 255, 70));
        g2.fill(shine);

        // 5) Hover-Glow (Ring außerhalb der Zelle, per Area-Subtraktion)
        if (hover > 0.004f) {
            int pad = 4;
            Area glow = new Area(new RoundRectangle2D.Float(
                    rect.x - pad, rect.y - pad, rect.width + 2 * pad, rect.height + 2 * pad, 10, 10));
            glow.subtract(new Area(shape));
            g2.setColor(withAlpha(glowColor, (int) (140 * hover)));
            g2.fill(glow);
        }

        // 6) Fehler-Glyph
        if (state == FTileState.ERROR && !selected) {
            g2.setColor(new Color(255, 235, 235, 220));
            g2.setStroke(new BasicStroke(1.6f));
            int m = rect.width / 4;
            g2.drawLine(rect.x + m, rect.y + m, rect.x + rect.width - m, rect.y + rect.height - m);
            g2.drawLine(rect.x + rect.width - m, rect.y + m, rect.x + m, rect.y + rect.height - m);
        }

        // 7) Cache-Häkchen
        if (state == FTileState.CACHED && !selected) {
            g2.setColor(new Color(220, 255, 230, 230));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = rect.x + rect.width / 2, cy = rect.y + rect.height / 2;
            int s = rect.width / 5;
            g2.drawLine(cx - s, cy, cx - s / 3, cy + s);
            g2.drawLine(cx - s / 3, cy + s, cx + s, cy - s);
        }

        // 8) Koordinaten-Label
        if (showCoordLabels && rect.width >= 22) {
            g2.setFont(new Font("SansSerif", Font.PLAIN, 8));
            g2.setColor(new Color(255, 255, 255, selected ? 210 : 130));
            String label = coord.getX() + "," + coord.getY();
            g2.drawString(label, rect.x + 3, rect.y + rect.height - 3);
        }
    }

    private void paintPendingRect(Graphics2D g2) {
        int minC = Math.min(anchorCol, dragCol), maxC = Math.max(anchorCol, dragCol);
        int minR = Math.min(anchorRow, dragRow), maxR = Math.max(anchorRow, dragRow);
        java.awt.Rectangle a = cellRect(minC, minR);
        java.awt.Rectangle b = cellRect(maxC, maxR);
        java.awt.Rectangle union = a.union(b);

        g2.setColor(withAlpha(glowColor, 45));
        g2.fill(new RoundRectangle2D.Float(union.x, union.y, union.width, union.height, 8, 8));

        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[] { 5f, 4f }, 0f));
        g2.setColor(withAlpha(glowColor, 220));
        g2.draw(new RoundRectangle2D.Float(union.x, union.y, union.width, union.height, 8, 8));
    }

    private static Color withAlpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), clamp(a, 0, 255));
    }
}
