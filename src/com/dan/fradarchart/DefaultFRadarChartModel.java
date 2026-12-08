package com.dan.fradarchart;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FRadarChartModel}.
 * Haelt Dimensionen + Serien und feuert "data"-PropertyChanges.
 *
 * F-Style / com.dan — Java 8.
 */
public class DefaultFRadarChartModel implements FRadarChartModel, Serializable {

    private static final long serialVersionUID = 1L;

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FRadarDimension> dimensions = new ArrayList<FRadarDimension>();
    private final List<FRadarSeries> series = new ArrayList<FRadarSeries>();

    /** No-arg Konstruktor (JavaBean / NetBeans). */
    public DefaultFRadarChartModel() {
    }

    public DefaultFRadarChartModel(FRadarDimension... dims) {
        if (dims != null) {
            dimensions.addAll(Arrays.asList(dims));
        }
    }

    public DefaultFRadarChartModel(List<FRadarDimension> dims) {
        if (dims != null) {
            dimensions.addAll(dims);
        }
    }

    // ------------------------------------------------------------------
    // Dimensionen
    // ------------------------------------------------------------------

    @Override
    public List<FRadarDimension> getDimensions() {
        return Collections.unmodifiableList(dimensions);
    }

    public void addDimension(FRadarDimension dim) {
        if (dim != null) {
            dimensions.add(dim);
            fireDataChanged();
        }
    }

    public void setDimensions(List<FRadarDimension> dims) {
        dimensions.clear();
        if (dims != null) {
            dimensions.addAll(dims);
        }
        fireDataChanged();
    }

    @Override
    public int getDimensionCount() {
        return dimensions.size();
    }

    // ------------------------------------------------------------------
    // Serien
    // ------------------------------------------------------------------

    @Override
    public List<FRadarSeries> getSeries() {
        return Collections.unmodifiableList(series);
    }

    @Override
    public int getSeriesCount() {
        return series.size();
    }

    @Override
    public void addSeries(FRadarSeries s) {
        if (s != null) {
            series.add(s);
            fireDataChanged();
        }
    }

    @Override
    public void removeSeries(String name) {
        if (name == null) {
            return;
        }
        for (int i = 0; i < series.size(); i++) {
            if (name.equalsIgnoreCase(series.get(i).getName())) {
                series.remove(i);
                fireDataChanged();
                return;
            }
        }
    }

    @Override
    public void setSeries(List<FRadarSeries> list) {
        series.clear();
        if (list != null) {
            series.addAll(list);
        }
        fireDataChanged();
    }

    /** Erste Serie mit diesem Namen oder null. */
    public FRadarSeries findSeries(String name) {
        if (name == null) {
            return null;
        }
        for (FRadarSeries s : series) {
            if (name.equalsIgnoreCase(s.getName())) {
                return s;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Notify
    // ------------------------------------------------------------------

    @Override
    public void fireDataChanged() {
        pcs.firePropertyChange("data", null, series.size());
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
