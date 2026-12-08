package com.dan.fflowfunnel;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FFlowFunnelModel}.
 */
public class DefaultFFlowFunnelModel implements FFlowFunnelModel {

    private final PropertyChangeSupport pcs    = new PropertyChangeSupport(this);
    private final List<FFunnelStage>    stages = new ArrayList<>();
    private String title = "";

    public DefaultFFlowFunnelModel() {}
    public DefaultFFlowFunnelModel(String title) { this.title = title != null ? title : ""; }

    public void addStage(FFunnelStage stage) {
        if (stage == null) throw new IllegalArgumentException("stage must not be null");
        stages.add(stage);
        pcs.firePropertyChange("stages", null, snapshot());
    }

    public void removeStage(int index) {
        stages.remove(index);
        pcs.firePropertyChange("stages", null, snapshot());
    }

    public void setStages(List<FFunnelStage> newStages) {
        stages.clear();
        if (newStages != null) stages.addAll(newStages);
        pcs.firePropertyChange("stages", null, snapshot());
    }

    public void updateStage(int index, double newTotal, double newThroughput) {
        if (index < 0 || index >= stages.size()) return;
        stages.get(index).setTotal(newTotal);
        stages.get(index).setThroughput(newThroughput);
        pcs.firePropertyChange("value", null, stages.get(index));
    }

    public void setTitle(String t) { this.title = t != null ? t : ""; }

    @Override public String getTitle()       { return title; }
    @Override public int    getStageCount()  { return stages.size(); }
    @Override public FFunnelStage getStage(int i) { return stages.get(i); }
    @Override public List<FFunnelStage> getStages() { return snapshot(); }

    @Override public double getMaxTotal() {
        double max = 1.0;
        for (FFunnelStage s : stages) max = Math.max(max, s.getTotal());
        return max;
    }

    private List<FFunnelStage> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(stages));
    }

    @Override public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }
    @Override public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
