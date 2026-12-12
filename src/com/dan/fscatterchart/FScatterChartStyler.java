package com.dan.fscatterchart;

/**
 * Wiederverwendbare Erscheinungsbilder für {@link FScatterChart}. Ein Styler
 * setzt nur Darstellungs-Properties; Daten und Auswahl fasst er nicht an.
 *
 * @author com.dan
 */
public final class FScatterChartStyler {

    public float pointRadius = 5f;
    public FScatterMarker marker = FScatterMarker.DOT;
    public boolean showGrid = true;
    public boolean showLegend = true;
    public boolean showTrendLine;
    public boolean showTooltip = true;
    public boolean animated = true;
    public int arc = 22;

    public FScatterChartStyler() { }

    public void apply(FScatterChart chart) {
        chart.setPointRadius(pointRadius);
        chart.setMarker(marker);
        chart.setShowGrid(showGrid);
        chart.setShowLegend(showLegend);
        chart.setShowTrendLine(showTrendLine);
        chart.setShowTooltip(showTooltip);
        chart.setAnimated(animated);
        chart.setArc(arc);
    }

    /** Die Vorgabe: Glasperlen, Raster, Legende. */
    public static FScatterChartStyler laboratory() {
        return new FScatterChartStyler();
    }

    /** Für dichte Punktwolken: offene Ringe, kleiner, mit Ausgleichsgerade. */
    public static FScatterChartStyler cloud() {
        FScatterChartStyler s = new FScatterChartStyler();
        s.marker = FScatterMarker.RING;
        s.pointRadius = 3.5f;
        s.showTrendLine = true;
        return s;
    }

    /** Für kleine Flächen in einem Dashboard: ohne Raster und Legende, kantiger. */
    public static FScatterChartStyler compact() {
        FScatterChartStyler s = new FScatterChartStyler();
        s.pointRadius = 3.5f;
        s.showGrid = false;
        s.showLegend = false;
        s.arc = 12;
        return s;
    }
}
