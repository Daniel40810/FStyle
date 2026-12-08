package com.dan.fradarchart;

/**
 * Styler-Preset fuer {@link FRadarChart} (Model/Enum/Styler-Trennung).
 * Setzt nur Properties — mutiert keine Models, startet keine Timer.
 *
 * F-Style / com.dan — Java 8.
 */
public final class FRadarChartStyler {

    public boolean showGrid = true;
    public int gridRingCount = 5;
    public boolean showAxisLabels = true;
    public boolean legendVisible = true;
    public boolean glowEnabled = true;
    public int fillAlpha = 70;
    public float seriesStrokeWidth = 2.0f;
    public float gridStrokeWidth = 0.8f;
    public float axisLabelDistance = 1.14f;
    public float wobbleAmplitude = 0.030f;
    public int introDurationMs = 600;
    public int introStaggerMs = 90;

    /** No-arg Konstruktor (JavaBean). */
    public FRadarChartStyler() {
    }

    /** Preset auf eine Chart-Instanz anwenden. */
    public void apply(FRadarChart chart) {
        chart.setShowGrid(showGrid);
        chart.setGridRingCount(gridRingCount);
        chart.setShowAxisLabels(showAxisLabels);
        chart.setLegendVisible(legendVisible);
        chart.setGlowEnabled(glowEnabled);
        chart.setFillAlpha(fillAlpha);
        chart.setSeriesStrokeWidth(seriesStrokeWidth);
        chart.setGridStrokeWidth(gridStrokeWidth);
        chart.setAxisLabelDistance(axisLabelDistance);
        chart.setWobbleAmplitude(wobbleAmplitude);
        chart.setIntroDurationMs(introDurationMs);
        chart.setIntroStaggerMs(introStaggerMs);
    }

    /** Standard: Laboratory Dark, 600 ms Intro. */
    public static FRadarChartStyler lab() {
        return new FRadarChartStyler();
    }

    /** Kompakt: fuer Dashboards/kleine Kacheln — weniger Ringe, kein Wobble. */
    public static FRadarChartStyler compact() {
        FRadarChartStyler s = new FRadarChartStyler();
        s.gridRingCount = 4;
        s.seriesStrokeWidth = 1.6f;
        s.axisLabelDistance = 1.10f;
        s.wobbleAmplitude = 0.015f;
        s.introDurationMs = 450;
        s.introStaggerMs = 60;
        return s;
    }

    /** Grosszuegig: fuer Praesentationen — dickere Linien, laengere Animation. */
    public static FRadarChartStyler spacious() {
        FRadarChartStyler s = new FRadarChartStyler();
        s.gridRingCount = 6;
        s.seriesStrokeWidth = 2.6f;
        s.fillAlpha = 85;
        s.axisLabelDistance = 1.18f;
        s.introDurationMs = 800;
        s.introStaggerMs = 130;
        return s;
    }
}
