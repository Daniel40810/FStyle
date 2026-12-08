package com.dan.fnetworkflow;

/** Ereignisse des {@link FNetworkFlowVisualizer}. */
public interface FNetworkFlowListener {

    default void segmentClicked(FRoadSegment segment) {
    }

    default void segmentHovered(FRoadSegment segment) {
    }
}
