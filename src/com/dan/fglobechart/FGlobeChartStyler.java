package com.dan.fglobechart;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FGlobeChart}.
 *
 * <p>Setzt nur Properties — keine Model-Mutation, keine Timer.</p>
 *
 * @author com.dan
 */
public final class FGlobeChartStyler {

    public boolean autoRotate = true;
    public float autoRotateSpeed = 9f;
    public float distance = 3.2f;
    public boolean showGraticule = true;
    public int graticuleStep = 15;
    public boolean showAtmosphere = true;
    public float ambientIntensity = 0.30f;
    public float keyLightIntensity = 1.7f;
    public float fillLightIntensity = 1.1f;
    public float glowIntensity = 1f;
    public FGlobeMarkerShape markerShape = FGlobeMarkerShape.PIN;
    public float pinHeight = 0.22f;
    public float pinBaseSize = 5.2f;
    public int textureWidth = 1024;
    public int sphereStacks = 36;
    public int sphereSlices = 54;
    public boolean interactive = true;
    public boolean showTooltip = true;

    /** Farben; {@code null} bedeutet "aus dem Theme ableiten". */
    public Color oceanColor;
    public Color landColor;
    public Color coastColor;
    public Color graticuleColor;
    public Color lowColor;
    public Color highColor;

    public FGlobeChartStyler() { }

    public void apply(FGlobeChart globe) {
        globe.setAutoRotate(autoRotate);
        globe.setAutoRotateSpeed(autoRotateSpeed);
        globe.setDistance(distance);
        globe.setShowGraticule(showGraticule);
        globe.setGraticuleStep(graticuleStep);
        globe.setShowAtmosphere(showAtmosphere);
        globe.setAmbientIntensity(ambientIntensity);
        globe.setKeyLightIntensity(keyLightIntensity);
        globe.setFillLightIntensity(fillLightIntensity);
        globe.setGlowIntensity(glowIntensity);
        globe.setMarkerShape(markerShape);
        globe.setPinHeight(pinHeight);
        globe.setPinBaseSize(pinBaseSize);
        globe.setTextureWidth(textureWidth);
        globe.setSphereStacks(sphereStacks);
        globe.setSphereSlices(sphereSlices);
        globe.setInteractive(interactive);
        globe.setShowTooltip(showTooltip);
        globe.setOceanColor(oceanColor);
        globe.setLandColor(landColor);
        globe.setCoastColor(coastColor);
        globe.setGraticuleColor(graticuleColor);
        globe.setLowColor(lowColor);
        globe.setHighColor(highColor);
    }

    // ------------------------------------------------------------ Presets

    /** Analyse-Ansicht: ruhig, hochaufgelöst, Gitternetz an, keine Auto-Rotation. */
    public static FGlobeChartStyler analyst() {
        FGlobeChartStyler s = new FGlobeChartStyler();
        s.autoRotate = false;
        s.distance = 2.9f;
        s.textureWidth = 2048;
        s.sphereStacks = 48;
        s.sphereSlices = 72;
        s.glowIntensity = 0.85f;
        return s;
    }

    /** Dashboard-Kachel: dreht langsam, kräftiges Leuchten, sparsames Gitter. */
    public static FGlobeChartStyler dashboard() {
        FGlobeChartStyler s = new FGlobeChartStyler();
        s.autoRotate = true;
        s.autoRotateSpeed = 6f;
        s.distance = 3.4f;
        s.graticuleStep = 30;
        s.glowIntensity = 1.35f;
        s.markerShape = FGlobeMarkerShape.BEACON;
        return s;
    }

    /** Kompaktes Thumbnail: kein Gitter, günstige Kugel, nicht interaktiv. */
    public static FGlobeChartStyler thumbnail() {
        FGlobeChartStyler s = new FGlobeChartStyler();
        s.autoRotate = true;
        s.autoRotateSpeed = 14f;
        s.distance = 3f;
        s.showGraticule = false;
        s.textureWidth = 512;
        s.sphereStacks = 22;
        s.sphereSlices = 34;
        s.markerShape = FGlobeMarkerShape.DOT;
        s.pinBaseSize = 2.6f;
        s.interactive = false;
        s.showTooltip = false;
        return s;
    }

    /** Alarm-Ansicht: pulsierende Ringe, warme Rampe, dunkler Hintergrund. */
    public static FGlobeChartStyler alert() {
        FGlobeChartStyler s = new FGlobeChartStyler();
        s.markerShape = FGlobeMarkerShape.RING;
        s.autoRotate = false;
        s.glowIntensity = 1.5f;
        s.lowColor = new Color(0xF2, 0xA6, 0x23);
        s.highColor = new Color(0xB3, 0x00, 0x1B);
        return s;
    }
}
