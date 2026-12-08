package com.dan.fforgechart;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FForgeChart}.
 *
 * <p>Setzt ausschließlich Properties — kein Model wird verändert, kein Timer gestartet.
 * Die statischen Fabrikmethoden liefern die drei abgestimmten Grundstimmungen.</p>
 *
 * @author com.dan
 */
public final class FForgeChartStyler {

    public FForgeBarShape barShape = FForgeBarShape.INGOT;
    public FForgeHeatRamp heatRamp = FForgeHeatRamp.FORGE;

    public float barWidth = 0.62f;
    public float barDepth = 0.62f;
    public float barGap = 0.34f;
    public float maxBarHeight = 2.4f;
    public int rodSegments = 20;

    public boolean showGround = true;
    public float groundPadding = 1.8f;
    public int groundTextureSize = 512;
    public int groundGridCells = 8;
    public float groundRustiness = 0.35f;

    public boolean showShadows = true;
    public int shadowMapSize = 640;
    public float ambientIntensity = 0.30f;
    public float keyLightIntensity = 1.15f;
    public float fillLightIntensity = 0.55f;

    public float glowIntensity = 1f;
    public float hoverBoost = 0.85f;
    public boolean sparksEnabled = true;
    public int sparkBurstCount = 26;
    public int sparkLifeMs = 900;

    public float yawDegrees = 35f;
    public float pitchDegrees = 22f;
    public boolean autoFrame = true;
    public boolean autoRotate = false;
    public float autoRotateSpeed = 8f;

    public boolean interactive = true;
    public boolean showLabels = true;
    public boolean showValues = true;
    public boolean showTooltip = true;
    public boolean animated = true;
    public float animationSpeed = 0.20f;
    public float overshoot = 0.16f;
    public float renderScale = 0.75f;
    public int minRenderIntervalMs = 33;

    /** {@code null} = Metallton vollständig aus der Heat-Ramp. */
    public Color baseMetalColor;

    public FForgeChartStyler() {
    }

    public void apply(FForgeChart chart) {
        chart.setBarShape(barShape);
        chart.setHeatRamp(heatRamp);

        chart.setBarWidth(barWidth);
        chart.setBarDepth(barDepth);
        chart.setBarGap(barGap);
        chart.setMaxBarHeight(maxBarHeight);
        chart.setRodSegments(rodSegments);

        chart.setShowGround(showGround);
        chart.setGroundPadding(groundPadding);
        chart.setGroundTextureSize(groundTextureSize);
        chart.setGroundGridCells(groundGridCells);
        chart.setGroundRustiness(groundRustiness);

        chart.setShowShadows(showShadows);
        chart.setShadowMapSize(shadowMapSize);
        chart.setAmbientIntensity(ambientIntensity);
        chart.setKeyLightIntensity(keyLightIntensity);
        chart.setFillLightIntensity(fillLightIntensity);

        chart.setGlowIntensity(glowIntensity);
        chart.setHoverBoost(hoverBoost);
        chart.setSparksEnabled(sparksEnabled);
        chart.setSparkBurstCount(sparkBurstCount);
        chart.setSparkLifeMs(sparkLifeMs);

        chart.setYaw(yawDegrees);
        chart.setPitch(pitchDegrees);
        chart.setAutoRotate(autoRotate);
        chart.setAutoRotateSpeed(autoRotateSpeed);
        chart.setAutoFrame(autoFrame); // nach setYaw/setPitch, damit die Rahmung greift

        chart.setInteractive(interactive);
        chart.setShowLabels(showLabels);
        chart.setShowValues(showValues);
        chart.setShowTooltip(showTooltip);
        chart.setAnimated(animated);
        chart.setAnimationSpeed(animationSpeed);
        chart.setOvershoot(overshoot);
        chart.setRenderScale(renderScale);
        chart.setMinRenderIntervalMs(minRenderIntervalMs);
        chart.setBaseMetalColor(baseMetalColor);
    }

    // ---- Presets -------------------------------------------------------

    /** Werkstatt: warme Schmiedehitze, kräftige Schatten, Gussbarren. */
    public static FForgeChartStyler forge() {
        return new FForgeChartStyler();
    }

    /** Restglut: gedämpft, mattere Bodenplatte, ruhigere Funken. */
    public static FForgeChartStyler ember() {
        FForgeChartStyler s = new FForgeChartStyler();
        s.heatRamp = FForgeHeatRamp.EMBER;
        s.barShape = FForgeBarShape.BILLET;
        s.glowIntensity = 0.8f;
        s.ambientIntensity = 0.22f;
        s.keyLightIntensity = 0.9f;
        s.groundRustiness = 0.55f;
        s.sparkBurstCount = 16;
        return s;
    }

    /** Laboratory Dark: türkis-weinrote Rampe, Rundstahl, kühler Boden. */
    public static FForgeChartStyler laboratory() {
        FForgeChartStyler s = new FForgeChartStyler();
        s.heatRamp = FForgeHeatRamp.PLASMA;
        s.barShape = FForgeBarShape.ROD;
        s.groundRustiness = 0.10f;
        s.groundGridCells = 12;
        s.ambientIntensity = 0.34f;
        s.fillLightIntensity = 0.8f;
        s.glowIntensity = 1.15f;
        return s;
    }
}
