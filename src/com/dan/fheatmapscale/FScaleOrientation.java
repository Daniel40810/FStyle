package com.dan.fheatmapscale;

/**
 * Ausrichtung der FAnimatedHeatmapScale.
 * VERTICAL: Minimum unten, Maximum oben (Kartographie-Standard).
 * HORIZONTAL: Minimum links, Maximum rechts.
 */
public enum FScaleOrientation {

    VERTICAL("Vertikal"),
    HORIZONTAL("Horizontal");

    private final String displayName;

    FScaleOrientation(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
