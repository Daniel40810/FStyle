package com.dan.fmaptiles;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FTileSelectorModel}.
 * Zustand/Auswahl werden in Maps über absolute {@link FTileCoord}s gehalten,
 * damit Schwenken (origin ändern) nichts verwirft.
 */
public class DefaultFTileSelectorModel implements FTileSelectorModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private int zoom = 10;
    private int originX = 0;
    private int originY = 0;
    private int cols = 8;
    private int rows = 6;

    private final Map<FTileCoord, FTileState> states = new HashMap<FTileCoord, FTileState>();
    private final Set<FTileCoord> selected = new LinkedHashSet<FTileCoord>();

    @Override
    public int getZoom() {
        return zoom;
    }

    @Override
    public void setZoom(int zoom) {
        if (this.zoom == zoom) return;
        int old = this.zoom;
        this.zoom = zoom;
        pcs.firePropertyChange("zoom", old, zoom);
    }

    @Override
    public int getOriginX() {
        return originX;
    }

    @Override
    public int getOriginY() {
        return originY;
    }

    @Override
    public void setOrigin(int originX, int originY) {
        if (this.originX == originX && this.originY == originY) return;
        this.originX = originX;
        this.originY = originY;
        pcs.firePropertyChange("origin", null, new int[] { originX, originY });
    }

    @Override
    public int getCols() {
        return cols;
    }

    @Override
    public int getRows() {
        return rows;
    }

    @Override
    public void setGridSize(int cols, int rows) {
        if (this.cols == cols && this.rows == rows) return;
        this.cols = Math.max(1, cols);
        this.rows = Math.max(1, rows);
        pcs.firePropertyChange("gridSize", null, new int[] { this.cols, this.rows });
    }

    @Override
    public FTileState getState(FTileCoord coord) {
        FTileState s = states.get(coord);
        return s != null ? s : FTileState.NONE;
    }

    @Override
    public void setState(FTileCoord coord, FTileState state) {
        FTileState old = getState(coord);
        if (state == null || state == FTileState.NONE) {
            states.remove(coord);
        } else {
            states.put(coord, state);
        }
        if (old != state) {
            pcs.firePropertyChange("tileState", old, state);
        }
    }

    @Override
    public boolean isSelected(FTileCoord coord) {
        return selected.contains(coord);
    }

    @Override
    public void setSelected(FTileCoord coord, boolean sel) {
        boolean changed = sel ? selected.add(coord) : selected.remove(coord);
        if (changed) {
            pcs.firePropertyChange("selection", null, getSelectedTiles());
        }
    }

    @Override
    public void setSelection(Set<FTileCoord> coords) {
        selected.clear();
        if (coords != null) selected.addAll(coords);
        pcs.firePropertyChange("selection", null, getSelectedTiles());
    }

    @Override
    public void clearSelection() {
        if (selected.isEmpty()) return;
        selected.clear();
        pcs.firePropertyChange("selection", null, getSelectedTiles());
    }

    @Override
    public Set<FTileCoord> getSelectedTiles() {
        return Collections.unmodifiableSet(new LinkedHashSet<FTileCoord>(selected));
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
