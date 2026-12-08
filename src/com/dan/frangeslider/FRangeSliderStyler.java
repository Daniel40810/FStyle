package com.dan.frangeslider;

/**
 * Aussehens-Preset fuer FRangeSlider. Setzt nur Properties.
 */
public final class FRangeSliderStyler {

    public FRangeSliderVariant variant = FRangeSliderVariant.STANDARD;
    public int thumbSize = 20;
    public int tickCount = 6;
    public boolean showValueBubble = true;
    public boolean glowEnabled = true;
    public boolean idleWaveEnabled = true;
    public double overshoot = 0.10;
    public FRangeSliderLabelFormatter formatter = FRangeSliderLabelFormatter.DEFAULT;

    public FRangeSliderStyler() {
    }

    public void apply(FRangeSlider s) {
        s.setVariant(variant);
        s.setThumbSize(thumbSize);
        s.setTickCount(tickCount);
        s.setShowValueBubble(showValueBubble);
        s.setGlowEnabled(glowEnabled);
        s.setIdleWaveEnabled(idleWaveEnabled);
        s.setOvershoot(overshoot);
        s.setLabelFormatter(formatter);
    }

    public FRangeSlider build() {
        FRangeSlider s = new FRangeSlider();
        apply(s);
        return s;
    }

    /** Zeitbereich: Ticks sichtbar, ruhige Welle, Suffix "h" moeglich. */
    public static FRangeSliderStyler timeRange() {
        FRangeSliderStyler s = new FRangeSliderStyler();
        s.variant = FRangeSliderVariant.TICKS;
        s.tickCount = 7;
        s.idleWaveEnabled = false;
        return s;
    }

    /** Zoom-Grenzen in Karten: kompakt, minimal, kein Idle-Wave. */
    public static FRangeSliderStyler zoomBounds() {
        FRangeSliderStyler s = new FRangeSliderStyler();
        s.variant = FRangeSliderVariant.MINIMAL;
        s.thumbSize = 16;
        s.showValueBubble = true;
        s.idleWaveEnabled = false;
        return s;
    }

    /** Verspielt: kraeftiger Overshoot, Blasen, Idle-Wave. */
    public static FRangeSliderStyler lively() {
        FRangeSliderStyler s = new FRangeSliderStyler();
        s.variant = FRangeSliderVariant.STANDARD;
        s.overshoot = 0.22;
        s.idleWaveEnabled = true;
        return s;
    }

    /** Prozent-Bereich 0..100 %. */
    public static FRangeSliderStyler percent() {
        FRangeSliderStyler s = new FRangeSliderStyler();
        s.formatter = FRangeSliderLabelFormatter.percent();
        return s;
    }
}
