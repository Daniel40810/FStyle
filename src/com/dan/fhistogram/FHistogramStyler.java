package com.dan.fhistogram;

/**
 * Wiederverwendbare Erscheinungsbilder für {@link FHistogram}. Ein Styler
 * setzt nur Darstellungs-Properties; Daten und Auswahl fasst er nicht an.
 *
 * @author com.dan
 */
public final class FHistogramStyler {

    public FHistogramScale scale = FHistogramScale.COUNT;
    public boolean showGrid = true;
    public boolean showValues = true;
    public boolean showMarkers = true;
    public boolean showCumulative;
    public boolean showTooltip = true;
    public boolean animated = true;
    public int arc = 22;

    public FHistogramStyler() { }

    public void apply(FHistogram h) {
        h.setScale(scale);
        h.setShowGrid(showGrid);
        h.setShowValues(showValues);
        h.setShowMarkers(showMarkers);
        h.setShowCumulative(showCumulative);
        h.setShowTooltip(showTooltip);
        h.setAnimated(animated);
        h.setArc(arc);
    }

    /** Die Vorgabe: Anzahl je Klasse, Raster, Zahlen über den Säulen, Marken. */
    public static FHistogramStyler laboratory() {
        return new FHistogramStyler();
    }

    /** Für die Auswertung: Anteile in Prozent, dazu die Summenkurve. */
    public static FHistogramStyler analysis() {
        FHistogramStyler s = new FHistogramStyler();
        s.scale = FHistogramScale.SHARE;
        s.showCumulative = true;
        return s;
    }

    /** Für kleine Flächen in einem Dashboard: nur die Säulen, kantiger. */
    public static FHistogramStyler compact() {
        FHistogramStyler s = new FHistogramStyler();
        s.showGrid = false;
        s.showValues = false;
        s.showMarkers = false;
        s.arc = 12;
        return s;
    }
}
