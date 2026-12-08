package com.dan.flighthousemonitor;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FLighthouseMonitor}.
 *
 * <p>Setzt ausschließlich Farb-, Geometrie- und Flag-Properties — mutiert keine
 * Models und startet keine Timer. {@code repaint()} erledigen die Setter der
 * Komponente selbst.</p>
 *
 * @author com.dan
 */
public final class FLighthouseMonitorStyler {

    public float cameraYaw = 0.62f;
    public float cameraPitch = 0.34f;
    public float cameraDistance = 13.0f;

    public float beamHalfAngleDeg = 7.5f;
    public float beamLength = 8.5f;
    public float beamIntensity = 1.0f;
    public float beamTiltDeg = 6.0f;
    public boolean twinBeam = true;

    public boolean fogEnabled = true;
    public int fogLayers = 6;
    public float fogDensityOverride = -1f;

    public boolean showDataPoints = true;
    public boolean showLabels = true;
    public boolean showHud = true;
    public boolean showStars = true;

    public float renderQuality = 0.62f;
    public float ambientIntensity = 0.20f;

    public Color skyTopColor = new Color(0x05, 0x0A, 0x14);
    public Color skyHorizonColor = new Color(0x0E, 0x1E, 0x2C);
    public Color seaColor = new Color(0x07, 0x12, 0x1B);
    public Color rockColor = new Color(0x2A, 0x2F, 0x36);
    public Color towerColor = new Color(0xD6, 0xDC, 0xE2);
    public Color towerBandColor = new Color(0x8B, 0x00, 0x24);

    public FLighthouseMonitorStyler() {
    }

    public void apply(FLighthouseMonitor m) {
        m.setCameraYaw(cameraYaw);
        m.setCameraPitch(cameraPitch);
        m.setCameraDistance(cameraDistance);

        m.setBeamHalfAngleDeg(beamHalfAngleDeg);
        m.setBeamLength(beamLength);
        m.setBeamIntensity(beamIntensity);
        m.setBeamTiltDeg(beamTiltDeg);
        m.setTwinBeam(twinBeam);

        m.setFogEnabled(fogEnabled);
        m.setFogLayers(fogLayers);
        m.setFogDensityOverride(fogDensityOverride);

        m.setShowDataPoints(showDataPoints);
        m.setShowLabels(showLabels);
        m.setShowHud(showHud);
        m.setShowStars(showStars);

        m.setRenderQuality(renderQuality);
        m.setAmbientIntensity(ambientIntensity);

        m.setSkyTopColor(skyTopColor);
        m.setSkyHorizonColor(skyHorizonColor);
        m.setSeaColor(seaColor);
        m.setRockColor(rockColor);
        m.setTowerColor(towerColor);
        m.setTowerBandColor(towerBandColor);
    }

    // ----------------------------------------------------------- Presets

    /**
     * Wandtafel / NOC-Screen: alles größer, weiter weg, Strahl kräftig,
     * Beschriftungen an — lesbar aus zehn Metern.
     */
    public static FLighthouseMonitorStyler wallboard() {
        FLighthouseMonitorStyler s = new FLighthouseMonitorStyler();
        s.cameraDistance = 15.0f;
        s.cameraPitch = 0.30f;
        s.beamIntensity = 1.35f;
        s.beamHalfAngleDeg = 9f;
        s.beamLength = 10f;
        s.renderQuality = 0.75f;
        s.showHud = true;
        s.showLabels = true;
        return s;
    }

    /**
     * Kompakte Kachel im Dashboard-Raster: kein HUD, keine Beschriftungen,
     * niedrige Render-Auflösung — nur Blinkfrequenz und Farbe zählen.
     */
    public static FLighthouseMonitorStyler tile() {
        FLighthouseMonitorStyler s = new FLighthouseMonitorStyler();
        s.cameraDistance = 11.5f;
        s.cameraPitch = 0.38f;
        s.showHud = false;
        s.showLabels = false;
        s.fogLayers = 3;
        s.renderQuality = 0.45f;
        s.beamLength = 6.5f;
        return s;
    }

    /**
     * Untersuchungs-Ansicht: kein Nebel, ruhige Kamera, alle Beschriftungen —
     * zum Nachsehen, welcher Datenpunkt eigentlich klemmt.
     */
    public static FLighthouseMonitorStyler inspector() {
        FLighthouseMonitorStyler s = new FLighthouseMonitorStyler();
        s.fogDensityOverride = 0.05f;
        s.cameraDistance = 13.5f;
        s.cameraPitch = 0.42f;
        s.renderQuality = 0.85f;
        s.beamIntensity = 0.85f;
        return s;
    }

    /** Sturmnacht: dichter Nebel, kalter Himmel, langer Strahl. */
    public static FLighthouseMonitorStyler storm() {
        FLighthouseMonitorStyler s = new FLighthouseMonitorStyler();
        s.fogDensityOverride = 0.85f;
        s.fogLayers = 9;
        s.skyTopColor = new Color(0x03, 0x06, 0x0C);
        s.skyHorizonColor = new Color(0x14, 0x1E, 0x28);
        s.beamLength = 11f;
        s.beamIntensity = 1.5f;
        s.showStars = false;
        return s;
    }
}
