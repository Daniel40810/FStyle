package com.dan.fbuoyfield;

import com.dan.rayphong.water.WaterSurface;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FBuoyField}.
 *
 * <p>Setzt nur Properties &mdash; keine Model-Mutation, keine Timer. Neben den
 * Feld-Properties konfiguriert der Styler auch den Seegang, weil Wetter und
 * Bildstimmung praktisch immer zusammen eingestellt werden: eine ruhige
 * Analyse-Ansicht will glattes Wasser, eine Alarmansicht schwere See.</p>
 *
 * @author com.dan
 */
public final class FBuoyFieldStyler {

    // ---- Kamera
    public float yaw = 24f;
    public float pitch = 14f;
    public float distance = 17f;
    public boolean autoOrbit = false;
    public float autoOrbitSpeed = 4f;

    // ---- Feld
    public float fieldSize = 13f;
    public float waterExtent = 4.5f;
    public float horizonReach = 12f;
    public int waterResolution = 60;

    // ---- Seegang
    public float waveAmplitude = 0.16f;
    public float waveLength = 6.5f;
    public float choppiness = 0.62f;
    public float waveSpeed = 1.15f;
    public float windDirection = 32f;
    public int waveCount = 5;

    // ---- Licht
    public float sunAzimuth = 204f;
    public float sunElevation = 3.5f;
    public float sunIntensity = 2.1f;
    public float skyIntensity = 0.45f;
    public float rimIntensity = 0.85f;
    public float ambientIntensity = 0.28f;

    // ---- Wasser
    public float waterGloss = 0.9f;
    public float waterReflectivity = 0.42f;
    public boolean showGlitter = true;
    public float glitterIntensity = 1f;
    public int glitterDensity = 64;
    public boolean showHorizon = true;
    public float fogStrength = 0.9f;

    // ---- Bojen
    public float buoyScale = 0.42f;
    public float draftDepth = 0.85f;
    public float maxTilt = 34f;
    public boolean showLights = true;
    public float lightGlow = 1f;

    // ---- Verhalten
    public boolean animated = true;
    public boolean interactive = true;
    public boolean showTooltip = true;
    public float renderScale = 0.85f;

    /** Farben; {@code null} bedeutet "aus dem Theme ableiten". */
    public Color waterColor;
    public Color horizonColor;
    public Color sunColor;
    public Color lowColor;
    public Color midColor;
    public Color highColor;

    public FBuoyFieldStyler() { }

    public void apply(FBuoyField field) {
        field.setYaw(yaw);
        field.setPitch(pitch);
        field.setDistance(distance);
        field.setAutoOrbit(autoOrbit);
        field.setAutoOrbitSpeed(autoOrbitSpeed);

        field.setFieldSize(fieldSize);
        field.setWaterExtent(waterExtent);
        field.setHorizonReach(horizonReach);
        field.setWaterResolution(waterResolution);

        WaterSurface w = field.getWaterSurface();
        w.setAmplitude(waveAmplitude);
        w.setWavelength(waveLength);
        w.setChoppiness(choppiness);
        w.setSpeed(waveSpeed);
        w.setWindDirection(windDirection);
        w.setWaveCount(waveCount);

        field.setSunAzimuth(sunAzimuth);
        field.setSunElevation(sunElevation);
        field.setSunIntensity(sunIntensity);
        field.setSkyIntensity(skyIntensity);
        field.setRimIntensity(rimIntensity);
        field.setAmbientIntensity(ambientIntensity);

        field.setWaterGloss(waterGloss);
        field.setWaterReflectivity(waterReflectivity);
        field.setShowGlitter(showGlitter);
        field.setGlitterIntensity(glitterIntensity);
        field.setGlitterDensity(glitterDensity);
        field.setShowHorizon(showHorizon);
        field.setFogStrength(fogStrength);

        field.setBuoyScale(buoyScale);
        field.setDraftDepth(draftDepth);
        field.setMaxTilt(maxTilt);
        field.setShowLights(showLights);
        field.setLightGlow(lightGlow);

        field.setAnimated(animated);
        field.setInteractive(interactive);
        field.setShowTooltip(showTooltip);
        field.setRenderScale(renderScale);

        field.setWaterColor(waterColor);
        field.setHorizonColor(horizonColor);
        field.setSunColor(sunColor);
        field.setLowColor(lowColor);
        field.setMidColor(midColor);
        field.setHighColor(highColor);

        field.markDirty();
    }

    // ------------------------------------------------------------ Presets

    /** Ruhige Analyse-Ansicht: glatte See, hohe Auflösung, wenig Effekt. */
    public static FBuoyFieldStyler analyst() {
        FBuoyFieldStyler s = new FBuoyFieldStyler();
        s.pitch = 26f;
        s.distance = 15f;
        s.waveAmplitude = 0.07f;
        s.waveLength = 8f;
        s.choppiness = 0.3f;
        s.waveSpeed = 0.7f;
        s.waterResolution = 76;
        s.glitterIntensity = 0.55f;
        s.sunElevation = 12f;
        s.lightGlow = 0.7f;
        s.renderScale = 1f;
        return s;
    }

    /** Dashboard-Kachel: kreisende Kamera, kräftiges Leuchten, mittlere See. */
    public static FBuoyFieldStyler dashboard() {
        FBuoyFieldStyler s = new FBuoyFieldStyler();
        s.autoOrbit = true;
        s.autoOrbitSpeed = 3.5f;
        s.pitch = 16f;
        s.glitterIntensity = 1.25f;
        s.lightGlow = 1.35f;
        return s;
    }

    /** Schwere See bei tief stehender Sonne — Sturmwarnung. */
    public static FBuoyFieldStyler storm() {
        FBuoyFieldStyler s = new FBuoyFieldStyler();
        s.waveAmplitude = 0.27f;
        s.waveLength = 4.6f;
        s.choppiness = 0.95f;
        s.waveSpeed = 1.6f;
        s.waveCount = 7;
        s.sunElevation = 2f;
        s.sunIntensity = 1.5f;
        s.rimIntensity = 1.5f;
        s.ambientIntensity = 0.2f;
        s.fogStrength = 1f;
        s.glitterIntensity = 1.4f;
        s.pitch = 10f;
        s.draftDepth = 1.05f;
        s.maxTilt = 26f;          // schwere See, aber die Bojen richten sich auf
        s.waterResolution = 76;   // sonst brechen die hohen Kämme in Facetten
        return s;
    }

    /** Kompaktes Thumbnail: günstig gerechnet, nicht interaktiv. */
    public static FBuoyFieldStyler thumbnail() {
        FBuoyFieldStyler s = new FBuoyFieldStyler();
        s.waterResolution = 34;
        s.glitterDensity = 30;
        s.renderScale = 0.6f;
        s.showTooltip = false;
        s.interactive = false;
        s.distance = 14f;
        s.pitch = 18f;
        return s;
    }
}
