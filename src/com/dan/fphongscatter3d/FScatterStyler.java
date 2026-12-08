package com.dan.fphongscatter3d;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FPhongScatter3D}. Der Styler setzt in einem
 * Aufruf alle relevanten Aussehens-Properties und hält die Komponente selbst schlank.
 *
 * <p>Er mutiert keine Models und startet keine Timer — er setzt ausschließlich Farb-,
 * Geometrie- und Flag-Properties.</p>
 *
 * <pre>
 * FScatterStyler.presentation().apply(chart);
 * </pre>
 *
 * @author com.dan
 */
public final class FScatterStyler {

    public FColorScale colorScale = FColorScale.WINE_TEAL;
    public FScatterQuality quality = FScatterQuality.MEDIUM;
    public float minPointRadius = 0.055f;
    public float maxPointRadius = 0.185f;
    public float pointShininess = 96f;
    public float pointSpecular = 0.75f;
    public float ambientIntensity = 0.34f;
    public boolean showGround = true;
    public boolean showShadows = true;
    public boolean showGrid = true;
    public boolean showAxes = true;
    public boolean showTickLabels = true;
    public boolean showDropLines = false;
    public boolean showLegend = true;
    public boolean showTooltip = true;
    public int gridDivisions = 4;
    public Color backgroundColor = null;
    public Color gridColor = null;
    public Color textColor = null;

    /** JavaBean-Konstruktor. */
    public FScatterStyler() {
    }

    /** Überträgt alle Werte des Presets auf das Diagramm. */
    public void apply(FPhongScatter3D chart) {
        if (chart == null) {
            return;
        }
        chart.setColorScale(colorScale);
        chart.setQuality(quality);
        chart.setMinPointRadius(minPointRadius);
        chart.setMaxPointRadius(maxPointRadius);
        chart.setPointShininess(pointShininess);
        chart.setPointSpecular(pointSpecular);
        chart.setAmbientIntensity(ambientIntensity);
        chart.setShowGround(showGround);
        chart.setShowShadows(showShadows);
        chart.setShowGrid(showGrid);
        chart.setShowAxes(showAxes);
        chart.setShowTickLabels(showTickLabels);
        chart.setShowDropLines(showDropLines);
        chart.setShowLegend(showLegend);
        chart.setShowTooltip(showTooltip);
        chart.setGridDivisions(gridDivisions);
        chart.setBackgroundColor(backgroundColor);
        chart.setGridColor(gridColor);
        chart.setTextColor(textColor);
    }

    // ============================================================== Presets

    /** Standard: Hausfarben, mittlere Qualität, Boden + Gitter + Schatten. */
    public static FScatterStyler standard() {
        return new FScatterStyler();
    }

    /** Große, stark glänzende Kugeln in hoher Qualität — für Screenshots und Präsentationen. */
    public static FScatterStyler presentation() {
        FScatterStyler s = new FScatterStyler();
        s.quality = FScatterQuality.HIGH;
        s.colorScale = FColorScale.TURBO;
        s.minPointRadius = 0.075f;
        s.maxPointRadius = 0.23f;
        s.pointShininess = 140f;
        s.pointSpecular = 0.95f;
        s.ambientIntensity = 0.28f;
        s.gridDivisions = 6;
        return s;
    }

    /** Wissenschaftlich-nüchtern: Viridis, matte Kugeln, feines Gitter, Fallstriche an. */
    public static FScatterStyler scientific() {
        FScatterStyler s = new FScatterStyler();
        s.colorScale = FColorScale.VIRIDIS;
        s.pointShininess = 28f;
        s.pointSpecular = 0.28f;
        s.ambientIntensity = 0.42f;
        s.gridDivisions = 8;
        s.showDropLines = true;
        return s;
    }

    /** Maximale Framerate: kleine Kugeln, keine Schatten, kein Boden — für sehr viele Punkte. */
    public static FScatterStyler performance() {
        FScatterStyler s = new FScatterStyler();
        s.quality = FScatterQuality.DRAFT;
        s.colorScale = FColorScale.ICE;
        s.minPointRadius = 0.035f;
        s.maxPointRadius = 0.11f;
        s.showShadows = false;
        s.showGround = false;
        s.showDropLines = false;
        s.ambientIntensity = 0.5f;
        return s;
    }

    /** Reduziert und farbneutral — wenn die Farbe nicht vom Inhalt ablenken soll. */
    public static FScatterStyler minimal() {
        FScatterStyler s = new FScatterStyler();
        s.colorScale = FColorScale.MONO;
        s.showLegend = false;
        s.showGrid = false;
        s.pointShininess = 60f;
        return s;
    }
}
