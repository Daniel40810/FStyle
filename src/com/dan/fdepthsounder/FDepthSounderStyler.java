package com.dan.fdepthsounder;

import java.awt.Color;

/**
 * <b>FDepthSounderStyler</b> &mdash; ein vollst&auml;ndiger Satz Aussehensparameter f&uuml;r
 * {@link FDepthSounder}, als schlichte &ouml;ffentliche Felder.
 *
 * @author com.dan
 */
public final class FDepthSounderStyler {

    // ---- Kamera
    public float yaw = 22f;
    public float pitch = 17f;
    public float distance = 19f;
    public boolean autoOrbit = false;
    public float autoOrbitSpeed = 3f;

    // ---- Profil
    public float profileLength = 16f;
    public float columnDepth = 6.5f;
    public float trackWidth = 1.5f;
    public float trackGap = 3.2f;
    public int subdiv = 6;
    public int zSteps = 2;
    public float floorRoughness = 0.06f;

    // ---- Schw&auml;rme
    public boolean showSwarms = true;
    public int swarmDetail = 3;
    public int swarmDensity = 4;
    public float swarmSize = 0.16f;
    public float swarmSpread = 0.55f;

    // ---- Wasser
    public float depthAbsorption = 0.12f;
    public float distanceAbsorption = 0.022f;
    public float causticStrength = 0.4f;
    public boolean showShafts = true;
    public float shaftIntensity = 0.26f;
    public int shaftCount = 7;

    // ---- Licht
    public float sunAzimuth = 200f;
    public float sunElevation = 52f;
    public float sunIntensity = 1.6f;
    public float fillIntensity = 0.5f;
    public float ambientIntensity = 0.3f;

    // ---- Lagen
    public boolean showWaterline = true;
    public boolean showScale = true;
    public boolean showLabels = true;
    public boolean showTooltip = true;
    public boolean showHud = true;

    // ---- Verhalten
    public boolean animated = true;
    public boolean interactive = true;
    public float renderScale = 0.85f;

    // ---- Farben (null = aus dem Theme ableiten)
    public Color floorColor;
    public Color swarmColor;
    public Color deepColor;
    public Color surfaceColor;

    public FDepthSounderStyler() { }

    /** &Uuml;bertr&auml;gt den gesamten Satz auf eine Komponente. */
    public void apply(FDepthSounder s) {
        if (s == null) {
            return;
        }
        s.setProfileLength(profileLength);
        s.setColumnDepth(columnDepth);
        s.setTrackWidth(trackWidth);
        s.setTrackGap(trackGap);
        s.setSubdiv(subdiv);
        s.setZSteps(zSteps);
        s.setFloorRoughness(floorRoughness);

        s.setYaw(yaw);
        s.setPitch(pitch);
        s.setDistance(distance);
        s.setAutoOrbit(autoOrbit);
        s.setAutoOrbitSpeed(autoOrbitSpeed);

        s.setShowSwarms(showSwarms);
        s.setSwarmDetail(swarmDetail);
        s.setSwarmDensity(swarmDensity);
        s.setSwarmSize(swarmSize);
        s.setSwarmSpread(swarmSpread);

        s.setDepthAbsorption(depthAbsorption);
        s.setDistanceAbsorption(distanceAbsorption);
        s.setCausticStrength(causticStrength);
        s.setShowShafts(showShafts);
        s.getLightShafts().setIntensity(shaftIntensity);
        s.getLightShafts().setCount(shaftCount);

        s.setSunAzimuth(sunAzimuth);
        s.setSunElevation(sunElevation);
        s.setSunIntensity(sunIntensity);
        s.setFillIntensity(fillIntensity);
        s.setAmbientIntensity(ambientIntensity);

        s.setShowWaterline(showWaterline);
        s.setShowScale(showScale);
        s.setShowLabels(showLabels);
        s.setShowTooltip(showTooltip);
        s.setShowHud(showHud);

        s.setAnimated(animated);
        s.setInteractive(interactive);
        s.setRenderScale(renderScale);

        s.setFloorColor(floorColor);
        s.setSwarmColor(swarmColor);
        s.setDeepColor(deepColor);
        s.setSurfaceColor(surfaceColor);

        s.markDirty();
    }

    // ------------------------------------------------------------ Voreinstellungen

    /** Arbeitsansicht: schr&auml;ger Blick auf die Staffelung, alles beschriftet. */
    public static FDepthSounderStyler survey() {
        return new FDepthSounderStyler();
    }

    /**
     * Streifen: fast frontaler Blick auf die vorderste Spur, wie ein
     * Echolot-Ausdruck. Die &auml;lteren Profile stehen dann exakt dahinter und
     * st&ouml;ren nicht &mdash; wer nur den aktuellen Verlauf lesen will, bekommt hier
     * die sch&auml;rfste Ablesung.
     */
    public static FDepthSounderStyler strip() {
        FDepthSounderStyler s = new FDepthSounderStyler();
        s.yaw = 3f;
        s.pitch = 8f;
        s.distance = 17f;
        s.trackGap = 1.2f;
        s.shaftIntensity = 0.18f;
        s.swarmSpread = 0.4f;
        return s;
    }

    /** Wallboard: langsamer Schwenk, kr&auml;ftigere Stimmung, gr&ouml;&szlig;erer Abstand. */
    public static FDepthSounderStyler wallboard() {
        FDepthSounderStyler s = new FDepthSounderStyler();
        s.autoOrbit = true;
        s.autoOrbitSpeed = 2f;
        s.yaw = 26f;
        s.distance = 21f;
        s.shaftIntensity = 0.34f;
        s.causticStrength = 0.55f;
        s.renderScale = 0.8f;
        return s;
    }

    /**
     * Tr&uuml;bes Wasser: starke Absorption, wenig Sicht in die Tiefe. F&uuml;r Bilder,
     * in denen nur die vorderste Spur z&auml;hlen soll &mdash; die &auml;lteren verschwinden
     * dann im Dunst, statt gel&ouml;scht zu werden.
     */
    public static FDepthSounderStyler murky() {
        FDepthSounderStyler s = new FDepthSounderStyler();
        s.depthAbsorption = 0.2f;
        s.distanceAbsorption = 0.075f;
        s.causticStrength = 0.2f;
        s.sunIntensity = 1.2f;
        s.ambientIntensity = 0.24f;
        s.shaftIntensity = 0.4f;
        return s;
    }

    /** Kachel: kleine Vorschau ohne Beschriftung und Interaktion. */
    public static FDepthSounderStyler thumbnail() {
        FDepthSounderStyler s = new FDepthSounderStyler();
        s.yaw = 18f;
        s.distance = 20f;
        s.subdiv = 3;
        s.zSteps = 1;
        s.swarmDetail = 2;
        s.swarmDensity = 2;
        s.shaftCount = 4;
        s.showScale = false;
        s.showLabels = false;
        s.showTooltip = false;
        s.showHud = false;
        s.interactive = false;
        s.renderScale = 0.6f;
        return s;
    }
}
