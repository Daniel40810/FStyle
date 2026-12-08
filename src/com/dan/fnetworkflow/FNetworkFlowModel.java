package com.dan.fnetworkflow;

import java.beans.PropertyChangeListener;
import java.util.List;

/** Datenmodell-Vertrag für {@link FNetworkFlowVisualizer}. */
public interface FNetworkFlowModel {

    int getSegmentCount();

    FRoadSegment getSegment(int index);

    List<FRoadSegment> getSegments();

    FRoadSegment findSegment(long id);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
