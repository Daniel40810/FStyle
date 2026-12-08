package com.dan.fdatahelix;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FDataHelix}.
 *
 * <p>Setzt nur Properties &mdash; keine Model-Mutation, keine Timer. Die
 * statischen Fabrikmethoden decken die vier typischen Einsatzarten ab:
 * Analyse, Dashboard, Thumbnail und Präsentation.</p>
 *
 * @author com.dan
 */
public final class FHelixStyler {

    // ---- Geometrie
    public float helixRadius = 1f;
    public float riseStep = 0.42f;
    public float twistStep = 34f;
    public float markerMinRadius = 0.085f;
    public float markerMaxRadius = 0.20f;
    public float rungRadius = 0.032f;
    public FHelixMarkerShape markerShape = FHelixMarkerShape.SPHERE;
    public FHelixValueEncoding valueEncoding = FHelixValueEncoding.SIZE_AND_COLOR;

    // ---- Kamera / Bewegung
    public boolean autoRotate = true;
    public float autoRotateSpeed = 14f;
    public float pitch = 8f;
    public float distance = 7f;
    public boolean autoFit = true;
    public boolean smoothScroll = true;

    // ---- Licht / Wand
    public boolean showBackWall = true;
    public boolean showShadow = true;
    public float wallDistance = 2.1f;
    public int shadowMapSize = 640;
    public float ambientIntensity = 0.26f;
    public float keyLightIntensity = 1.7f;
    public float fillLightIntensity = 1f;
    public float glowIntensity = 0.8f;

    // ---- Overlay
    public boolean showLabels;
    public boolean showTooltip = true;
    public boolean showAxis = true;
    public boolean interactive = true;

    // ---- Auflösung
    public int markerStacks = 14;
    public int markerSlices = 20;
    public int rungSegments = 12;
    public float renderScale = 1f;

    /** Farben; {@code null} bedeutet "aus dem Theme ableiten". */
    public Color strandColorA;
    public Color strandColorB;
    public Color highValueColor;
    public Color rungColor;
    public Color backWallColor;

    public FHelixStyler() { }

    public void apply(FDataHelix helix) {
        helix.setHelixRadius(helixRadius);
        helix.setRiseStep(riseStep);
        helix.setTwistStep(twistStep);
        helix.setMarkerMinRadius(markerMinRadius);
        helix.setMarkerMaxRadius(markerMaxRadius);
        helix.setRungRadius(rungRadius);
        helix.setMarkerShape(markerShape);
        helix.setValueEncoding(valueEncoding);

        helix.setAutoRotate(autoRotate);
        helix.setAutoRotateSpeed(autoRotateSpeed);
        helix.setPitch(pitch);
        helix.setDistance(distance);
        helix.setAutoFit(autoFit);
        helix.setSmoothScroll(smoothScroll);

        helix.setShowBackWall(showBackWall);
        helix.setShowShadow(showShadow);
        helix.setWallDistance(wallDistance);
        helix.setShadowMapSize(shadowMapSize);
        helix.setAmbientIntensity(ambientIntensity);
        helix.setKeyLightIntensity(keyLightIntensity);
        helix.setFillLightIntensity(fillLightIntensity);
        helix.setGlowIntensity(glowIntensity);

        helix.setShowLabels(showLabels);
        helix.setShowTooltip(showTooltip);
        helix.setShowAxis(showAxis);
        helix.setInteractive(interactive);

        helix.setMarkerStacks(markerStacks);
        helix.setMarkerSlices(markerSlices);
        helix.setRungSegments(rungSegments);
        helix.setRenderScale(renderScale);

        helix.setStrandColorA(strandColorA);
        helix.setStrandColorB(strandColorB);
        helix.setHighValueColor(highValueColor);
        helix.setRungColor(rungColor);
        helix.setBackWallColor(backWallColor);
    }

    // ------------------------------------------------------------ Presets

    /** Analyse: steht still, hohe Auflösung, Labels an, ruhiges Leuchten. */
    public static FHelixStyler analyst() {
        FHelixStyler s = new FHelixStyler();
        s.autoRotate = false;
        s.markerStacks = 20;
        s.markerSlices = 28;
        s.rungSegments = 16;
        s.shadowMapSize = 1024;
        s.glowIntensity = 0.55f;
        s.showLabels = true;
        return s;
    }

    /** Dashboard-Kachel: dreht langsam, kräftiges Leuchten, keine Labels. */
    public static FHelixStyler dashboard() {
        FHelixStyler s = new FHelixStyler();
        s.autoRotate = true;
        s.autoRotateSpeed = 10f;
        s.distance = 7.6f;
        s.glowIntensity = 1.0f;
        s.showLabels = false;
        return s;
    }

    /** Kompaktes Thumbnail: günstige Meshes, kein Schatten, nicht interaktiv. */
    public static FHelixStyler thumbnail() {
        FHelixStyler s = new FHelixStyler();
        s.autoRotate = true;
        s.autoRotateSpeed = 22f;
        s.distance = 6.4f;
        s.markerStacks = 8;
        s.markerSlices = 12;
        s.rungSegments = 7;
        s.showShadow = false;
        s.showBackWall = false;
        s.showAxis = false;
        s.showTooltip = false;
        s.interactive = false;
        s.renderScale = 0.7f;
        return s;
    }

    /** Präsentation: dicht gewickelt, große Marker, weit aufgedrehtes Licht. */
    public static FHelixStyler presentation() {
        FHelixStyler s = new FHelixStyler();
        s.twistStep = 26f;
        s.riseStep = 0.34f;
        s.distance = 7.8f;
        s.markerMinRadius = 0.10f;
        s.markerMaxRadius = 0.26f;
        s.rungRadius = 0.042f;
        s.keyLightIntensity = 2.0f;
        s.fillLightIntensity = 1.2f;
        s.glowIntensity = 1.05f;
        s.shadowMapSize = 1024;
        s.markerStacks = 18;
        s.markerSlices = 26;
        return s;
    }

    /** Soll/Ist-Abweichung: Farbe kodiert den Wert, gedämpfte Rotation. */
    public static FHelixStyler deviation() {
        FHelixStyler s = new FHelixStyler();
        s.valueEncoding = FHelixValueEncoding.SIZE_AND_COLOR;
        s.autoRotateSpeed = 7f;
        s.strandColorA = new Color(0x00, 0xB5, 0xAD);
        s.strandColorB = new Color(0xB3, 0x00, 0x1B);
        s.highValueColor = new Color(0xF2, 0xA6, 0x23);
        s.showLabels = true;
        return s;
    }
}
