package com.dan.fheatmapscale;

/**
 * Aussehens-Preset fuer FAnimatedHeatmapScale.
 * Setzt nur Properties; mutiert keine Models, startet keine Timer.
 */
public final class FHeatmapScaleStyler {

    public FScaleOrientation orientation = FScaleOrientation.VERTICAL;
    public int barThickness = 26;
    public int tickCount = 5;
    public boolean showLabels = true;
    public boolean showValuePill = true;
    public FScaleLabelFormatter formatter = FScaleLabelFormatter.DEFAULT;

    public FHeatmapScaleStyler() {
    }

    public void apply(FAnimatedHeatmapScale scale) {
        scale.setOrientation(orientation);
        scale.setBarThickness(barThickness);
        scale.setTickCount(tickCount);
        scale.setShowLabels(showLabels);
        scale.setShowValuePill(showValuePill);
        scale.setLabelFormatter(formatter);
    }

    /** Erzeugen + stylen in einem Zug. */
    public FAnimatedHeatmapScale build() {
        FAnimatedHeatmapScale scale = new FAnimatedHeatmapScale();
        apply(scale);
        return scale;
    }

    // ------------------------------------------------------------------
    // Presets
    // ------------------------------------------------------------------

    /** Standard-Kartenlegende: vertikal, 5 Ticks, Werte-Pill. */
    public static FHeatmapScaleStyler mapLegend() {
        return new FHeatmapScaleStyler();
    }

    /** Kompakte Toolbar-Variante: horizontal, duenn, ohne Labels. */
    public static FHeatmapScaleStyler compact() {
        FHeatmapScaleStyler s = new FHeatmapScaleStyler();
        s.orientation = FScaleOrientation.HORIZONTAL;
        s.barThickness = 14;
        s.showLabels = false;
        s.showValuePill = true;
        return s;
    }

    /** Hoehenstufen: vertikal, ganzzahlige Meter-Labels, 7 Ticks. */
    public static FHeatmapScaleStyler elevation() {
        FHeatmapScaleStyler s = new FHeatmapScaleStyler();
        s.tickCount = 7;
        s.barThickness = 30;
        s.formatter = FScaleLabelFormatter.INTEGER;
        return s;
    }

    /** Normierte 0..1-Anzeige als Prozent. */
    public static FHeatmapScaleStyler percent() {
        FHeatmapScaleStyler s = new FHeatmapScaleStyler();
        s.formatter = FScaleLabelFormatter.PERCENT;
        return s;
    }
}
