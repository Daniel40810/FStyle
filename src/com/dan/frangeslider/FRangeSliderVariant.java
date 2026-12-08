package com.dan.frangeslider;

/**
 * Erscheinungsvarianten der FRangeSlider — analog zu FSliderVariant.
 */
public enum FRangeSliderVariant {

    STANDARD(10, true, false),
    MINIMAL(6, false, false),
    TICKS(10, true, true);

    public final int trackThickness;
    public final boolean showBubbles;
    public final boolean showTicks;

    FRangeSliderVariant(int trackThickness, boolean showBubbles, boolean showTicks) {
        this.trackThickness = trackThickness;
        this.showBubbles = showBubbles;
        this.showTicks = showTicks;
    }
}
