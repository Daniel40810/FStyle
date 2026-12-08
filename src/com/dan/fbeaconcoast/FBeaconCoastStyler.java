package com.dan.fbeaconcoast;

import java.awt.Color;

/**
 * <b>FBeaconCoastStyler</b> &mdash; ein vollst&auml;ndiger Satz Aussehensparameter f&uuml;r
 * {@link FBeaconCoast}, als schlichte &ouml;ffentliche Felder.
 *
 * <p>Wie bei den Schwesterkomponenten bewusst Felder statt Getter: Ein Styler
 * ist ein Parameterblock ohne Verhalten, und {@link #apply} klemmt ohnehin
 * alles, was zu klemmen ist.</p>
 *
 * @author com.dan
 */
public final class FBeaconCoastStyler {

    // ---- Kamera
    public float yaw = 0f;
    public float pitch = 13f;
    public float distance = 20f;
    public boolean autoOrbit = false;
    public float autoOrbitSpeed = 3f;

    // ---- Bucht
    public float bayRadius = 9.5f;
    public float arcDegrees = 150f;
    public float shoreWidth = 9f;
    public float crestHeight = 3.2f;
    public float shoreRoughness = 0.45f;
    public int shoreRings = 7;
    public int shoreSlices = 64;

    public float waterExtent = 9f;
    public float horizonReach = 14f;
    public int waterResolution = 52;

    // ---- Seegang
    public float waveAmplitude = 0.10f;
    public float waveLength = 6.4f;
    public float choppiness = 0.5f;
    public float waveSpeed = 0.85f;
    public float windDirection = 32f;

    // ---- T&uuml;rme
    public float towerScale = 1f;
    public int towerSlices = 18;
    public float headlandRadius = 0.85f;
    public boolean showHeadlands = true;

    // ---- Feuer
    public float slowPeriodSeconds = 12f;
    public float fastPeriodSeconds = 2.2f;
    public float beamLength = 9f;
    public float beamHalfAngleDeg = 7f;
    public float beamIntensity = 1f;
    public float beamTiltDeg = 3.5f;
    public boolean twinBeam = true;
    public int beamLayers = 4;
    public boolean showBeams = true;
    public float lampGlow = 1f;

    // ---- Licht
    public float moonAzimuth = 214f;
    public float moonElevation = 24f;
    public float moonIntensity = 1.5f;
    public float skyIntensity = 0.35f;
    public float rimIntensity = 0.5f;
    public float ambientIntensity = 0.22f;
    public float fogStrength = 0.75f;

    // ---- Lagen
    public boolean showStars = true;
    public int starCount = 200;
    public boolean showHorizon = true;
    public boolean showLabels = true;
    public boolean showTooltip = true;
    public boolean showHud = true;

    // ---- Verhalten
    public boolean animated = true;
    public boolean interactive = true;
    public float renderScale = 0.85f;

    // ---- Farben (null = aus dem Theme ableiten)
    public Color towerColor;
    public Color bandColor;
    public Color rockColor;
    public Color waterColor;
    public Color horizonColor;
    public Color deepColor;
    public Color moonColor;

    public FBeaconCoastStyler() { }

    /** &Uuml;bertr&auml;gt den gesamten Satz auf eine Komponente. */
    public void apply(FBeaconCoast coast) {
        if (coast == null) {
            return;
        }
        coast.setBayRadius(bayRadius);
        coast.setArcDegrees(arcDegrees);
        coast.setShoreWidth(shoreWidth);
        coast.setCrestHeight(crestHeight);
        coast.setShoreRoughness(shoreRoughness);
        coast.setShoreRings(shoreRings);
        coast.setShoreSlices(shoreSlices);

        coast.setYaw(yaw);
        coast.setPitch(pitch);
        coast.setDistance(distance);
        coast.setAutoOrbit(autoOrbit);
        coast.setAutoOrbitSpeed(autoOrbitSpeed);

        coast.setWaterExtent(waterExtent);
        coast.setHorizonReach(horizonReach);
        coast.setWaterResolution(waterResolution);

        coast.getWaterSurface().setAmplitude(waveAmplitude);
        coast.getWaterSurface().setWavelength(waveLength);
        coast.getWaterSurface().setChoppiness(choppiness);
        coast.getWaterSurface().setSpeed(waveSpeed);
        coast.getWaterSurface().setWindDirection(windDirection);

        coast.setTowerScale(towerScale);
        coast.setTowerSlices(towerSlices);
        coast.setHeadlandRadius(headlandRadius);
        coast.setShowHeadlands(showHeadlands);

        coast.setSlowPeriodSeconds(slowPeriodSeconds);
        coast.setFastPeriodSeconds(fastPeriodSeconds);
        coast.setBeamLength(beamLength);
        coast.setBeamHalfAngleDeg(beamHalfAngleDeg);
        coast.setBeamIntensity(beamIntensity);
        coast.setBeamTiltDeg(beamTiltDeg);
        coast.setTwinBeam(twinBeam);
        coast.setBeamLayers(beamLayers);
        coast.setShowBeams(showBeams);
        coast.setLampGlow(lampGlow);

        coast.setMoonAzimuth(moonAzimuth);
        coast.setMoonElevation(moonElevation);
        coast.setMoonIntensity(moonIntensity);
        coast.setSkyIntensity(skyIntensity);
        coast.setRimIntensity(rimIntensity);
        coast.setAmbientIntensity(ambientIntensity);
        coast.getAtmosphere().setFogStrength(fogStrength);

        coast.setShowStars(showStars);
        coast.getStarField().setCount(starCount);
        coast.setShowHorizon(showHorizon);
        coast.setShowLabels(showLabels);
        coast.setShowTooltip(showTooltip);
        coast.setShowHud(showHud);

        coast.setAnimated(animated);
        coast.setInteractive(interactive);
        coast.setRenderScale(renderScale);

        coast.setTowerColor(towerColor);
        coast.setBandColor(bandColor);
        coast.setRockColor(rockColor);
        coast.setWaterColor(waterColor);
        coast.setHorizonColor(horizonColor);
        coast.setDeepColor(deepColor);
        coast.setMoonColor(moonColor);

        coast.markDirty();
    }

    // ------------------------------------------------------------ Voreinstellungen

    /**
     * Wache: ruhige See, klarer Mond, alle Beschriftungen an. Der Standardfall
     * am Schreibtisch.
     */
    public static FBeaconCoastStyler watch() {
        return new FBeaconCoastStyler();
    }

    /**
     * Wallboard: langsam kreisende Kamera, kr&auml;ftigere Strahlen, gr&ouml;&szlig;erer
     * Abstand. F&uuml;r Bildschirme, an denen niemand sitzt &mdash; dort z&auml;hlt nur, ob
     * ein Feuer aus ist und wie schnell sich die anderen drehen.
     */
    public static FBeaconCoastStyler wallboard() {
        FBeaconCoastStyler s = new FBeaconCoastStyler();
        s.autoOrbit = true;
        s.autoOrbitSpeed = 2.5f;
        s.pitch = 15f;
        s.distance = 23f;
        s.beamIntensity = 1.35f;
        s.beamLayers = 5;
        s.lampGlow = 1.3f;
        s.moonElevation = 30f;
        s.renderScale = 0.8f;
        return s;
    }

    /**
     * Sturm: hoher Seegang, dichter Dunst, tiefer Mond. Die Strahlen werden
     * dabei <i>sichtbarer</i>, nicht schw&auml;cher &mdash; genau das tut Streulicht in
     * feuchter Luft.
     */
    public static FBeaconCoastStyler storm() {
        FBeaconCoastStyler s = new FBeaconCoastStyler();
        s.waveAmplitude = 0.26f;
        s.choppiness = 0.85f;
        s.waveSpeed = 1.5f;
        s.moonElevation = 9f;
        s.moonIntensity = 0.9f;
        s.ambientIntensity = 0.16f;
        s.fogStrength = 1f;
        s.beamIntensity = 1.5f;
        s.beamLayers = 6;
        s.beamHalfAngleDeg = 9f;
        s.starCount = 60;
        s.shoreRoughness = 0.6f;
        return s;
    }

    /**
     * Enge Bucht: kleinerer Bogen, n&auml;here Kamera, h&ouml;here T&uuml;rme. F&uuml;r wenige
     * Systeme, die daf&uuml;r gro&szlig; dastehen sollen.
     */
    public static FBeaconCoastStyler narrowBay() {
        FBeaconCoastStyler s = new FBeaconCoastStyler();
        s.arcDegrees = 96f;
        s.bayRadius = 7.5f;
        s.distance = 15f;
        s.pitch = 10f;
        s.towerScale = 1.25f;
        s.crestHeight = 4f;
        s.beamLength = 8f;
        return s;
    }

    /**
     * Kachel: kleine Vorschau ohne Beschriftung und Interaktion, mit reduziertem
     * Rechenaufwand. Die Strahlen bleiben an &mdash; sie sind das Einzige, was auf
     * Briefmarkengr&ouml;&szlig;e noch etwas erz&auml;hlt.
     */
    public static FBeaconCoastStyler thumbnail() {
        FBeaconCoastStyler s = new FBeaconCoastStyler();
        s.pitch = 16f;
        s.distance = 22f;
        s.waterResolution = 28;
        s.shoreRings = 5;
        s.shoreSlices = 34;
        s.towerSlices = 12;
        s.starCount = 70;
        s.beamLayers = 3;
        s.showLabels = false;
        s.showTooltip = false;
        s.showHud = false;
        s.interactive = false;
        s.renderScale = 0.6f;
        return s;
    }
}
