package com.dan.fharborbasin;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FHarborBasin}. Setzt Kamera, Rendering-Budget
 * und Farbwelt in einem Aufruf und hält die Komponente selbst schlank.
 *
 * <p>Als JavaBean nutzbar: no-arg Konstruktor, öffentliche Felder, {@link #apply(FHarborBasin)}.</p>
 */
public final class FHarborBasinStyler {

    // ---- Kamera
    public float orbitYaw = 0.40f;
    public float orbitPitch = 0.60f;
    public float distance = 96f;
    public float fovDegrees = 42f;
    public boolean orbitEnabled = true;

    // ---- Rendering-Budget
    public float renderScale = 0.60f;
    public int maxRenderWidth = 720;
    public int frameIntervalMs = 50;
    public boolean shadowsEnabled = true;
    public int shadowMapSize = 512;
    public int waterCols = 32;
    public int waterRows = 42;

    // ---- Overlay
    public boolean legendVisible = true;
    public boolean labelsVisible = true;
    public boolean tooltipEnabled = true;
    public boolean wakeEnabled = true;

    // ---- Farben
    public Color skyTopColor = new Color(0x0A, 0x0E, 0x14);
    public Color skyBottomColor = new Color(0x18, 0x25, 0x2F);
    public Color waterColor = new Color(0x12, 0x39, 0x4C);
    public Color quayColor = new Color(0x4C, 0x56, 0x60);
    public Color quayEdgeColor = new Color(0x00, 0xB5, 0xAD);
    public Color craneAccentColor = new Color(0x00, 0xB5, 0xAD);
    public Color accentColor = new Color(0x00, 0xB5, 0xAD);
    public Color ambientColor = new Color(0x2C, 0x39, 0x48);
    public float ambientIntensity = 0.62f;

    public FHarborBasinStyler() {
    }

    public void apply(FHarborBasin basin) {
        if (basin == null) {
            return;
        }
        basin.setOrbitYaw(orbitYaw);
        basin.setOrbitPitch(orbitPitch);
        basin.setDistance(distance);
        basin.setFovDegrees(fovDegrees);
        basin.setOrbitEnabled(orbitEnabled);

        basin.setRenderScale(renderScale);
        basin.setMaxRenderWidth(maxRenderWidth);
        basin.setFrameIntervalMs(frameIntervalMs);
        basin.setShadowsEnabled(shadowsEnabled);
        basin.setShadowMapSize(shadowMapSize);
        basin.setWaterCols(waterCols);
        basin.setWaterRows(waterRows);

        basin.setLegendVisible(legendVisible);
        basin.setLabelsVisible(labelsVisible);
        basin.setTooltipEnabled(tooltipEnabled);
        basin.setWakeEnabled(wakeEnabled);

        basin.setSkyTopColor(skyTopColor);
        basin.setSkyBottomColor(skyBottomColor);
        basin.setWaterColor(waterColor);
        basin.setQuayColor(quayColor);
        basin.setQuayEdgeColor(quayEdgeColor);
        basin.setCraneAccentColor(craneAccentColor);
        basin.setAccentColor(accentColor);
        basin.setAmbientColor(ambientColor);
        basin.setAmbientIntensity(ambientIntensity);
    }

    /** Ausgewogener Dashboard-Look: Schatten, Beschriftungen, moderate Auflösung. */
    public static FHarborBasinStyler dashboard() {
        return new FHarborBasinStyler();
    }

    /** Maximale Bildqualität für Screenshots und Workstations — deutlich mehr CPU-Last. */
    public static FHarborBasinStyler highQuality() {
        FHarborBasinStyler s = new FHarborBasinStyler();
        s.renderScale = 1.0f;
        s.maxRenderWidth = 1280;
        s.frameIntervalMs = 33;
        s.shadowMapSize = 1024;
        s.waterCols = 56;
        s.waterRows = 72;
        return s;
    }

    /** Sparsam: kleiner Puffer, keine Schatten, grobes Wasser — für schwache Rechner und Kacheln. */
    public static FHarborBasinStyler lightweight() {
        FHarborBasinStyler s = new FHarborBasinStyler();
        s.renderScale = 0.55f;
        s.maxRenderWidth = 640;
        s.frameIntervalMs = 50;
        s.shadowsEnabled = false;
        s.waterCols = 26;
        s.waterRows = 34;
        s.wakeEnabled = false;
        s.labelsVisible = false;
        s.legendVisible = false;
        return s;
    }

    /** Steile Draufsicht ohne Overlay — als Vorschaukachel oder Hintergrundvisualisierung. */
    public static FHarborBasinStyler topDown() {
        FHarborBasinStyler s = new FHarborBasinStyler();
        s.orbitPitch = 1.15f;
        s.distance = 96f;
        s.legendVisible = false;
        s.labelsVisible = false;
        s.tooltipEnabled = false;
        s.orbitEnabled = false;
        return s;
    }

    /** Wärmerer "Abendhafen": weinrote Ambientfarbe, tieferer Sonnenstand-Eindruck. */
    public static FHarborBasinStyler duskHarbor() {
        FHarborBasinStyler s = new FHarborBasinStyler();
        s.skyTopColor = new Color(0x0D, 0x08, 0x10);
        s.skyBottomColor = new Color(0x38, 0x14, 0x22);
        s.waterColor = new Color(0x16, 0x1A, 0x2E);
        s.ambientColor = new Color(0x3A, 0x1C, 0x28);
        s.ambientIntensity = 0.5f;
        s.quayEdgeColor = new Color(0xE0, 0x9B, 0x2E);
        s.craneAccentColor = new Color(0xE0, 0x9B, 0x2E);
        return s;
    }
}
