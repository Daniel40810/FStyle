package com.dan.ficebergchart;

import java.awt.Color;

/**
 * <b>FIcebergChartStyler</b> &mdash; ein vollst&auml;ndiger Satz Aussehensparameter f&uuml;r
 * {@link FIcebergChart}, als schlichte &ouml;ffentliche Felder.
 *
 * <p>Die Komponente hat &uuml;ber f&uuml;nfzig Einstellm&ouml;glichkeiten. Wer sie einzeln
 * setzt, schreibt zwanzig Zeilen Vorbereitung, bevor die erste Zahl im Bild
 * ist. Der Styler b&uuml;ndelt sie und bringt fertige Voreinstellungen f&uuml;r die
 * F&auml;lle mit, die tats&auml;chlich vorkommen: eine Analyse-Ansicht, ein Wallboard,
 * ein Tauchgang unter die Wasserlinie und eine winzige Kachel.</p>
 *
 * <p>Absichtlich &ouml;ffentliche Felder statt Gettern: Ein Styler ist ein
 * Parameterblock, kein Objekt mit Verhalten. {@code s.turbidity = 0.3f} liest
 * sich besser als eine Setterkette, und es gibt nichts zu kapseln &mdash;
 * {@link #apply} klemmt ohnehin alles, was die Komponente klemmen muss.</p>
 *
 * @author com.dan
 */
public final class FIcebergChartStyler {

    // ---- Kamera
    public float yaw = 28f;
    public float pitch = 12f;
    public float distance = 18f;
    public boolean autoOrbit = false;
    public float autoOrbitSpeed = 5f;

    // ---- Szene
    public float fieldSize = 13f;
    public float waterExtent = 4.5f;
    public float horizonReach = 12f;
    public int waterResolution = 56;

    // ---- Seegang
    public float waveAmplitude = 0.13f;
    public float waveLength = 5.8f;
    public float choppiness = 0.55f;
    public float waveSpeed = 1.0f;
    public float windDirection = 32f;
    public int waveCount = 5;

    // ---- Eiskoerper
    public float bergRadius = 1.35f;
    public int bergRings = 7;
    public int bergSlices = 20;
    public float roughness = 0.26f;
    public float bobbing = 0.55f;

    // ---- Licht
    public float sunAzimuth = 212f;
    public float sunElevation = 6.5f;
    public float sunIntensity = 1.9f;
    public float skyIntensity = 0.5f;
    public float rimIntensity = 0.7f;
    public float ambientIntensity = 0.3f;

    // ---- Wasser
    public float waterGloss = 0.9f;
    public float waterReflectivity = 0.4f;
    public float waterClarity = 0.72f;
    public float turbidity = 0.12f;
    public float depthAbsorption = 0.17f;
    public float distanceAbsorption = 0.03f;
    public float causticStrength = 0.34f;
    public float fogStrength = 0.9f;

    // ---- Lagen
    public boolean showGlitter = true;
    public int glitterDensity = 64;
    public float glitterIntensity = 1f;
    public boolean showLightShafts = true;
    public float shaftIntensity = 0.55f;
    public int shaftCount = 9;
    public boolean showStars = true;
    public int starCount = 140;
    public boolean showHorizon = true;
    public boolean showWaterline = true;
    public boolean showLabels = true;
    public boolean showTooltip = true;

    // ---- Verhalten
    public boolean animated = true;
    public boolean interactive = true;
    public float renderScale = 0.85f;

    // ---- Farben (null = aus dem Theme ableiten)
    public Color iceColor;
    public Color deepIceColor;
    public Color waterColor;
    public Color horizonColor;
    public Color deepColor;
    public Color sunColor;

    public FIcebergChartStyler() { }

    /** &Uuml;bertr&auml;gt den gesamten Satz auf eine Komponente. */
    public void apply(FIcebergChart chart) {
        if (chart == null) {
            return;
        }
        chart.setYaw(yaw);
        chart.setPitch(pitch);
        chart.setDistance(distance);
        chart.setAutoOrbit(autoOrbit);
        chart.setAutoOrbitSpeed(autoOrbitSpeed);

        chart.setFieldSize(fieldSize);
        chart.setWaterExtent(waterExtent);
        chart.setHorizonReach(horizonReach);
        chart.setWaterResolution(waterResolution);

        chart.getWaterSurface().setAmplitude(waveAmplitude);
        chart.getWaterSurface().setWavelength(waveLength);
        chart.getWaterSurface().setChoppiness(choppiness);
        chart.getWaterSurface().setSpeed(waveSpeed);
        chart.getWaterSurface().setWindDirection(windDirection);
        chart.getWaterSurface().setWaveCount(waveCount);

        chart.setBergRadius(bergRadius);
        chart.setBergRings(bergRings);
        chart.setBergSlices(bergSlices);
        chart.setRoughness(roughness);
        chart.setBobbing(bobbing);

        chart.setSunAzimuth(sunAzimuth);
        chart.setSunElevation(sunElevation);
        chart.setSunIntensity(sunIntensity);
        chart.setSkyIntensity(skyIntensity);
        chart.setRimIntensity(rimIntensity);
        chart.setAmbientIntensity(ambientIntensity);

        chart.setWaterGloss(waterGloss);
        chart.setWaterReflectivity(waterReflectivity);
        chart.setWaterClarity(waterClarity);
        chart.setTurbidity(turbidity);
        chart.setDepthAbsorption(depthAbsorption);
        chart.setDistanceAbsorption(distanceAbsorption);
        chart.setCausticStrength(causticStrength);
        chart.getAtmosphere().setFogStrength(fogStrength);

        chart.setShowGlitter(showGlitter);
        chart.getSeaGlitter().setDensity(glitterDensity);
        chart.getSeaGlitter().setIntensity(glitterIntensity);
        chart.setShowLightShafts(showLightShafts);
        chart.getLightShafts().setIntensity(shaftIntensity);
        chart.getLightShafts().setCount(shaftCount);
        chart.setShowStars(showStars);
        chart.getStarField().setCount(starCount);
        chart.setShowHorizon(showHorizon);
        chart.setShowWaterline(showWaterline);
        chart.setShowLabels(showLabels);
        chart.setShowTooltip(showTooltip);

        chart.setAnimated(animated);
        chart.setInteractive(interactive);
        chart.setRenderScale(renderScale);

        chart.setIceColor(iceColor);
        chart.setDeepIceColor(deepIceColor);
        chart.setWaterColor(waterColor);
        chart.setHorizonColor(horizonColor);
        chart.setDeepColor(deepColor);
        chart.setSunColor(sunColor);

        chart.markDirty();
    }

    // ------------------------------------------------------------ Voreinstellungen

    /**
     * Arbeitsansicht: klares Wasser, flacher Blickwinkel knapp &uuml;ber der
     * Wasserlinie, alle Beschriftungen an. Der Standardfall am Schreibtisch.
     */
    public static FIcebergChartStyler analyst() {
        FIcebergChartStyler s = new FIcebergChartStyler();
        s.pitch = 9f;
        s.distance = 18f;
        s.waterClarity = 0.82f;
        s.turbidity = 0.08f;
        s.depthAbsorption = 0.12f;
        s.sunElevation = 9f;
        s.showLabels = true;
        s.renderScale = 0.9f;
        return s;
    }

    /**
     * Wallboard: langsam drehende Kamera, kr&auml;ftigere Stimmung, gr&ouml;&szlig;ere
     * Beschriftungsabst&auml;nde durch weiteren Abstand. F&uuml;r Bildschirme, an denen
     * niemand sitzt.
     */
    public static FIcebergChartStyler wallboard() {
        FIcebergChartStyler s = new FIcebergChartStyler();
        s.autoOrbit = true;
        s.autoOrbitSpeed = 4.5f;
        s.pitch = 14f;
        s.distance = 21f;
        s.sunElevation = 4f;
        s.sunIntensity = 2.1f;
        s.glitterIntensity = 1.15f;
        s.waterClarity = 0.68f;
        s.renderScale = 0.8f;
        return s;
    }

    /**
     * Tauchgang: Kamera unter der Wasserlinie, kr&auml;ftige Lichtsch&auml;chte, starke
     * Kaustiken. Die Ansicht, in der die verborgene Masse die Aussage ist.
     */
    public static FIcebergChartStyler dive() {
        FIcebergChartStyler s = new FIcebergChartStyler();
        s.pitch = -26f;
        s.distance = 15f;
        s.waterClarity = 0.9f;
        s.turbidity = 0.22f;
        s.depthAbsorption = 0.13f;
        s.distanceAbsorption = 0.04f;
        s.causticStrength = 0.55f;
        s.shaftIntensity = 0.8f;
        s.shaftCount = 12;
        s.sunElevation = 22f;
        s.showGlitter = false;
        s.roughness = 0.3f;
        return s;
    }

    /**
     * Nachtwache: tief stehende Sonne, Sterne, ruhige See. F&uuml;r Ansichten, in
     * denen der Status wichtiger ist als die Zahl.
     */
    public static FIcebergChartStyler nightWatch() {
        FIcebergChartStyler s = new FIcebergChartStyler();
        s.sunElevation = -3f;
        s.sunIntensity = 0.9f;
        s.skyIntensity = 0.35f;
        s.rimIntensity = 1.1f;
        s.ambientIntensity = 0.22f;
        s.starCount = 220;
        s.waveAmplitude = 0.08f;
        s.choppiness = 0.4f;
        s.showGlitter = false;
        s.turbidity = 0.2f;
        return s;
    }

    /**
     * Kachel: kleine Vorschau ohne Beschriftung, ohne Interaktion, mit
     * reduziertem Rechenaufwand. F&uuml;r Karten&uuml;bersichten und Listen.
     */
    public static FIcebergChartStyler thumbnail() {
        FIcebergChartStyler s = new FIcebergChartStyler();
        s.pitch = 16f;
        s.distance = 20f;
        s.waterResolution = 30;
        s.bergRings = 5;
        s.bergSlices = 14;
        s.glitterDensity = 28;
        s.starCount = 60;
        s.shaftCount = 5;
        s.showLabels = false;
        s.showTooltip = false;
        s.interactive = false;
        s.renderScale = 0.62f;
        return s;
    }
}
