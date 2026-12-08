package com.dan.fnetworkflow;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Einfache In-Memory-Implementierung, fluent befüllbar. */
public class DefaultFNetworkFlowModel implements FNetworkFlowModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FRoadSegment> segments = new ArrayList<>();
    private final Map<Long, FRoadSegment> byId = new HashMap<>();

    public DefaultFNetworkFlowModel addSegment(FRoadSegment segment) {
        segments.add(segment);
        byId.put(segment.getId(), segment);
        return this;
    }

    public DefaultFNetworkFlowModel addSegments(List<FRoadSegment> list) {
        for (FRoadSegment s : list) {
            addSegment(s);
        }
        return this;
    }

    public void clear() {
        segments.clear();
        byId.clear();
        fireFlowChanged();
    }

    /** Setzt den Fluss eines Abschnitts und benachrichtigt gebundene Komponenten. */
    public void setFlow(long segmentId, double vehiclesPerHour) {
        FRoadSegment seg = byId.get(segmentId);
        if (seg == null) {
            return;
        }
        seg.setCurrentFlow(vehiclesPerHour);
        pcs.firePropertyChange("flow", null, seg);
    }

    /** Manuelles Neu-Zeichnen erzwingen, z. B. nach Batch-Änderungen an mehreren Segmenten. */
    public void fireFlowChanged() {
        pcs.firePropertyChange("segments", null, segments);
    }

    @Override
    public int getSegmentCount() {
        return segments.size();
    }

    @Override
    public FRoadSegment getSegment(int index) {
        return segments.get(index);
    }

    @Override
    public List<FRoadSegment> getSegments() {
        return Collections.unmodifiableList(segments);
    }

    @Override
    public FRoadSegment findSegment(long id) {
        return byId.get(id);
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
