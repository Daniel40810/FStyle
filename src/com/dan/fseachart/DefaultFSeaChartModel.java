package com.dan.fseachart;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Veränderliche Standard-Implementierung von {@link FSeaChartModel}. Hält das Höhenraster
 * als flaches {@code float[]} ({@code row*cols + col}) und eine Marker-Liste. Jede Änderung
 * feuert ein {@code PropertyChangeEvent}, sodass {@link FSeaChart3D} neu rendert.
 *
 * @author com.dan
 */
public class DefaultFSeaChartModel implements FSeaChartModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private int cols;
    private int rows;
    private float[] elevation;
    private float worldWidth = 10f;
    private float worldDepth = 10f;
    private float minElevation;
    private float maxElevation;

    private final List<FSeaMarker> markers = new ArrayList<FSeaMarker>();

    /** Leeres 2×2-Flachraster auf Meereshöhe — gültiger, sofort renderbarer Default. */
    public DefaultFSeaChartModel() {
        this(2, 2);
    }

    public DefaultFSeaChartModel(int cols, int rows) {
        resize(cols, rows);
    }

    /** Setzt die Rastergröße neu; alle Höhen auf 0 (Meeresspiegel). */
    public final void resize(int cols, int rows) {
        if (cols < 2 || rows < 2) {
            throw new IllegalArgumentException("cols/rows müssen >= 2 sein");
        }
        this.cols = cols;
        this.rows = rows;
        this.elevation = new float[cols * rows];
        this.minElevation = 0f;
        this.maxElevation = 0f;
        pcs.firePropertyChange("grid", null, null);
    }

    /**
     * Setzt eine einzelne Rasterhöhe. Ruft NICHT nach jedem Wert ein Event —
     * für Massenbefüllung {@link #setElevationGrid(float[])} oder am Ende
     * {@link #fireDataChanged()} nutzen.
     */
    public void setElevation(int col, int row, float meters) {
        elevation[row * cols + col] = meters;
    }

    /**
     * Übernimmt ein komplettes Höhenfeld ({@code length == cols*rows}), aktualisiert
     * Min/Max und feuert ein Event.
     */
    public void setElevationGrid(float[] grid) {
        if (grid.length != cols * rows) {
            throw new IllegalArgumentException("grid.length != cols*rows");
        }
        System.arraycopy(grid, 0, elevation, 0, grid.length);
        recomputeExtent();
        pcs.firePropertyChange("grid", null, null);
    }

    /** Setzt die Weltausdehnung (X × Z) in Welteinheiten. */
    public void setWorldSize(float width, float depth) {
        this.worldWidth = Math.max(0.01f, width);
        this.worldDepth = Math.max(0.01f, depth);
        pcs.firePropertyChange("worldSize", null, null);
    }

    /** Rechnet Min/Max aus dem aktuellen Raster neu und feuert ein Datenänderungs-Event. */
    public void fireDataChanged() {
        recomputeExtent();
        pcs.firePropertyChange("grid", null, null);
    }

    private void recomputeExtent() {
        float mn = Float.POSITIVE_INFINITY;
        float mx = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < elevation.length; i++) {
            float e = elevation[i];
            if (e < mn) {
                mn = e;
            }
            if (e > mx) {
                mx = e;
            }
        }
        if (mn > mx) {
            mn = 0f;
            mx = 0f;
        }
        this.minElevation = mn;
        this.maxElevation = mx;
    }

    // ---- Marker ------------------------------------------------------

    public void addMarker(FSeaMarker marker) {
        markers.add(marker);
        pcs.firePropertyChange("markers", null, marker);
    }

    public void clearMarkers() {
        markers.clear();
        pcs.firePropertyChange("markers", null, null);
    }

    // ---- FSeaChartModel ----------------------------------------------

    @Override
    public int getCols() {
        return cols;
    }

    @Override
    public int getRows() {
        return rows;
    }

    @Override
    public float getElevation(int col, int row) {
        return elevation[row * cols + col];
    }

    @Override
    public float getWorldWidth() {
        return worldWidth;
    }

    @Override
    public float getWorldDepth() {
        return worldDepth;
    }

    @Override
    public float getMinElevation() {
        return minElevation;
    }

    @Override
    public float getMaxElevation() {
        return maxElevation;
    }

    @Override
    public List<FSeaMarker> getMarkers() {
        return Collections.unmodifiableList(markers);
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
