package com.dan.fsealanemap;

import java.awt.Color;

/**
 * <b>FSeaLaneMapStyler</b> &mdash; ein vollst&auml;ndiger Satz Aussehensparameter f&uuml;r
 * {@link FSeaLaneMap}, als schlichte &ouml;ffentliche Felder.
 *
 * <p>Ein Styler ist eine Absicht, kein Stapel Einzelwerte: &bdquo;Leitstand&ldquo;,
 * &bdquo;Wandtafel&ldquo;, &bdquo;Kachel&ldquo;. Wer eine Voreinstellung nimmt und
 * zwei Felder &auml;ndert, hat immer noch ein stimmiges Bild &mdash; die Werte sind
 * aufeinander abgestimmt, nicht einzeln optimiert.</p>
 *
 * @author com.dan
 */
public final class FSeaLaneMapStyler {

    // ---- Kamera
    public float yaw = 24f;
    public float pitch = 32f;
    public float distance = 20f;
    public boolean autoOrbit = false;
    public float autoOrbitSpeed = 3f;

    // ---- Karte
    public float mapSize = 9f;
    public float waterExtent = 3.2f;
    public float horizonReach = 14f;
    public int waterResolution = 84;

    // ---- Schiffe
    public float vesselScale = 1f;
    public float vesselLength = 1.15f;
    public float vesselBeam = 0.44f;
    public int hullStations = 11;
    public float bobbing = 0.7f;

    /**
     * Wie schnell die gezeichnete Position auf den gemeldeten Stand
     * zur&uuml;ckgezogen wird. 1 = sofort (kein Eigenlauf sichtbar), klein =
     * weiche, aber l&auml;nger abweichende Fahrt.
     */
    public float correctionRate = 0.25f;

    // ---- Kielwasser
    public boolean showWakes = true;
    public int wakeCapacity = 48;
    public float wakeLifetime = 9f;
    public float wakeWidth = 0.32f;
    public float wakeIntensity = 0.85f;

    // ---- Routen und H&auml;fen
    public boolean showLanes = true;
    public float laneIntensity = 0.7f;
    public boolean showPorts = true;
    public float quayRadius = 0.62f;

    // ---- Licht
    public float sunAzimuth = 138f;
    public float sunElevation = 26f;
    public float sunIntensity = 1.5f;
    public float skyIntensity = 0.55f;
    public float rimIntensity = 0.4f;
    public float ambientIntensity = 0.3f;
    public float waterGloss = 1.1f;
    public float waterReflectivity = 0.62f;

    // ---- Lagen
    public boolean showGlitter = true;
    public boolean showHorizon = true;
    public boolean showLabels = true;
    public boolean showTooltip = true;
    public boolean showHud = true;

    // ---- Verhalten
    public boolean animated = true;
    public boolean interactive = true;
    public float renderScale = 0.85f;

    // ---- Farben (null = aus dem Theme ableiten)
    public Color hullColor;
    public Color quayColor;
    public Color waterColor;
    public Color horizonColor;
    public Color sunColor;

    public FSeaLaneMapStyler() { }

    /** &Uuml;bertr&auml;gt den gesamten Satz auf eine Komponente. */
    public void apply(FSeaLaneMap m) {
        if (m == null) {
            return;
        }
        m.setYaw(yaw);
        m.setPitch(pitch);
        m.setDistance(distance);
        m.setAutoOrbit(autoOrbit);
        m.setAutoOrbitSpeed(autoOrbitSpeed);

        m.setMapSize(mapSize);
        m.setWaterExtent(waterExtent);
        m.setHorizonReach(horizonReach);
        m.setWaterResolution(waterResolution);

        m.setVesselScale(vesselScale);
        m.setVesselLength(vesselLength);
        m.setVesselBeam(vesselBeam);
        m.setHullStations(hullStations);
        m.setBobbing(bobbing);
        m.setCorrectionRate(correctionRate);

        m.setShowWakes(showWakes);
        m.setWakeCapacity(wakeCapacity);
        m.setWakeLifetime(wakeLifetime);
        m.setWakeWidth(wakeWidth);
        m.setWakeIntensity(wakeIntensity);

        m.setShowLanes(showLanes);
        m.setLaneIntensity(laneIntensity);
        m.setShowPorts(showPorts);
        m.setQuayRadius(quayRadius);

        m.setSunAzimuth(sunAzimuth);
        m.setSunElevation(sunElevation);
        m.setSunIntensity(sunIntensity);
        m.setSkyIntensity(skyIntensity);
        m.setRimIntensity(rimIntensity);
        m.setAmbientIntensity(ambientIntensity);
        m.setWaterGloss(waterGloss);
        m.setWaterReflectivity(waterReflectivity);

        m.setShowGlitter(showGlitter);
        m.setShowHorizon(showHorizon);
        m.setShowLabels(showLabels);
        m.setShowTooltip(showTooltip);
        m.setShowHud(showHud);

        m.setAnimated(animated);
        m.setInteractive(interactive);
        m.setRenderScale(renderScale);

        m.setHullColor(hullColor);
        m.setQuayColor(quayColor);
        m.setWaterColor(waterColor);
        m.setHorizonColor(horizonColor);
        m.setSunColor(sunColor);

        m.markDirty();
    }

    // ------------------------------------------------------------ Voreinstellungen

    /** Leitstand: schr&auml;ger Blick von oben, alles beschriftet. Der Grundfall. */
    public static FSeaLaneMapStyler control() {
        return new FSeaLaneMapStyler();
    }

    /**
     * Kartenblick: fast senkrecht von oben. Die Routen werden zur Karte, die
     * Schiffe zu Marken darauf &mdash; wer <i>wo ist was</i> lesen will statt
     * <i>wie sieht es aus</i>, nimmt diesen.
     */
    public static FSeaLaneMapStyler chart() {
        FSeaLaneMapStyler s = new FSeaLaneMapStyler();
        s.pitch = 64f;
        s.distance = 17f;
        s.yaw = 0f;
        s.laneIntensity = 1f;
        s.wakeIntensity = 1.1f;
        s.bobbing = 0.35f;
        s.showGlitter = false;
        s.showHorizon = false;
        return s;
    }

    /**
     * Wandtafel: langsamer Schwenk, tiefe Sonne, kr&auml;ftiges Kielwasser. F&uuml;r
     * Bildschirme, an denen niemand sitzt, aber viele vorbeigehen.
     */
    public static FSeaLaneMapStyler wallboard() {
        FSeaLaneMapStyler s = new FSeaLaneMapStyler();
        s.autoOrbit = true;
        s.autoOrbitSpeed = 2.5f;
        s.pitch = 26f;
        s.distance = 20f;
        s.sunElevation = 13f;
        s.sunIntensity = 1.8f;
        s.wakeLifetime = 13f;
        s.wakeIntensity = 1f;
        s.showTooltip = false;
        s.renderScale = 0.8f;
        return s;
    }

    /**
     * Abendfahrt: flache, warme Sonne, glatte See. Das Kielwasser tr&auml;gt hier
     * die Aussage, weil das Wasser sonst ruhig ist.
     */
    public static FSeaLaneMapStyler dusk() {
        FSeaLaneMapStyler s = new FSeaLaneMapStyler();
        s.sunAzimuth = 108f;
        s.sunElevation = 6f;
        s.sunIntensity = 1.9f;
        s.skyIntensity = 0.38f;
        s.ambientIntensity = 0.22f;
        s.waterGloss = 1.5f;
        s.waterReflectivity = 0.78f;
        s.sunColor = new Color(0xFF, 0xB4, 0x62);
        s.horizonColor = new Color(0x3A, 0x22, 0x2E);
        s.wakeLifetime = 12f;
        return s;
    }

    /**
     * Livebetrieb: harte Kopplung an die Meldungen. Kein Eigenlauf zwischen
     * zwei Abfragen &mdash; wer nur zeigen darf, was gemessen wurde, nimmt diesen.
     */
    public static FSeaLaneMapStyler live() {
        FSeaLaneMapStyler s = new FSeaLaneMapStyler();
        s.correctionRate = 1f;
        s.wakeLifetime = 6f;
        return s;
    }

    /** Kachel: kleine Vorschau ohne Beschriftung und Interaktion. */
    public static FSeaLaneMapStyler thumbnail() {
        FSeaLaneMapStyler s = new FSeaLaneMapStyler();
        s.pitch = 42f;
        s.distance = 19f;
        s.waterResolution = 48;
        s.hullStations = 7;
        s.wakeCapacity = 20;
        s.showLabels = false;
        s.showTooltip = false;
        s.showHud = false;
        s.showGlitter = false;
        s.interactive = false;
        s.renderScale = 0.6f;
        return s;
    }
}
