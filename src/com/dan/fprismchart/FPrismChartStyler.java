package com.dan.fprismchart;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FPrismChart}.
 *
 * <p>Setzt ausschließlich Farb-, Geometrie- und Flag-Properties. Der Styler mutiert keine
 * Models und startet keine Timer; {@code repaint()} übernehmen die Setter der Komponente.</p>
 *
 * @author com.dan
 */
public final class FPrismChartStyler {

    public FSpectrumPreset spectrumPreset = FSpectrumPreset.VISIBLE;
    public FPrismShape prismShape = FPrismShape.TRIANGULAR;
    public FRayLabelMode rayLabelMode = FRayLabelMode.LABEL_PERCENT;

    public Color glassColor = new Color(0x9F, 0xD8, 0xE6);
    public float glassAlpha = 0.88f;
    public float rayAlpha = 0.92f;
    public float ambientIntensity = 0.24f;

    public float prismRadius = 1.15f;
    public float prismDepth = 1.60f;
    public float rayLength = 4.60f;
    public float beamLength = 4.20f;
    public float fanSpreadDeg = 56f;
    public float baseDeviationDeg = -14f;
    public float rayGapDeg = 1.4f;

    public float distance = 8.2f;
    public boolean autoRotate = false;
    public boolean showIncidentBeam = true;
    public boolean showInternalBeam = true;
    public boolean showPrismWireframe = true;
    public boolean showBackdrop = true;

    public FPrismChartStyler() {
    }

    public void apply(FPrismChart chart) {
        if (chart == null) {
            return;
        }
        chart.setSpectrumPreset(spectrumPreset);
        chart.setPrismShape(prismShape);
        chart.setRayLabelMode(rayLabelMode);
        chart.setGlassColor(glassColor);
        chart.setGlassAlpha(glassAlpha);
        chart.setRayAlpha(rayAlpha);
        chart.setAmbientIntensity(ambientIntensity);
        chart.setPrismRadius(prismRadius);
        chart.setPrismDepth(prismDepth);
        chart.setRayLength(rayLength);
        chart.setBeamLength(beamLength);
        chart.setFanSpreadDeg(fanSpreadDeg);
        chart.setBaseDeviationDeg(baseDeviationDeg);
        chart.setRayGapDeg(rayGapDeg);
        chart.setDistance(distance);
        chart.setAutoRotate(autoRotate);
        chart.setShowIncidentBeam(showIncidentBeam);
        chart.setShowInternalBeam(showInternalBeam);
        chart.setShowPrismWireframe(showPrismWireframe);
        chart.setShowBackdrop(showBackdrop);
    }

    // ------------------------------------------------------------- Presets

    /** Wissenschaftlich-elegant: volles Spektrum, dezenter Fächer, ruhige Kamera. */
    public static FPrismChartStyler laboratory() {
        return new FPrismChartStyler();
    }

    /** Dashboard-Variante: themegebundene Farben, kompakter Fächer, ohne Wireframe. */
    public static FPrismChartStyler dashboard() {
        FPrismChartStyler s = new FPrismChartStyler();
        s.spectrumPreset = FSpectrumPreset.THEME;
        s.rayLabelMode = FRayLabelMode.LABEL_VALUE;
        s.fanSpreadDeg = 44f;
        s.rayLength = 4.0f;
        s.showPrismWireframe = false;
        s.glassAlpha = 0.78f;
        return s;
    }

    /** Präsentationsmodus: langsam rotierend, weiter Fächer, kräftiges Glas. */
    public static FPrismChartStyler showcase() {
        FPrismChartStyler s = new FPrismChartStyler();
        s.prismShape = FPrismShape.TRIANGULAR;
        s.fanSpreadDeg = 68f;
        s.rayLength = 5.2f;
        s.distance = 9.0f;
        s.autoRotate = true;
        s.glassAlpha = 0.94f;
        s.rayLabelMode = FRayLabelMode.LABEL_PERCENT;
        return s;
    }

    /** Dezentes Monochrom-Preset für dichte Layouts. */
    public static FPrismChartStyler subtle() {
        FPrismChartStyler s = new FPrismChartStyler();
        s.spectrumPreset = FSpectrumPreset.MONO;
        s.rayAlpha = 0.72f;
        s.glassAlpha = 0.70f;
        s.rayLabelMode = FRayLabelMode.NONE;
        s.showInternalBeam = false;
        return s;
    }
}
