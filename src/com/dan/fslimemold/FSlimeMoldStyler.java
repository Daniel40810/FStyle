package com.dan.fslimemold;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs- und Verhaltens-Preset für den
 * {@link FSlimeMold}.
 *
 * <p>Die Presets unterscheiden sich nicht nur in Farben, sondern im
 * Wachstumsverhalten: eine Petrischale wuchert weich und langlebig, ein
 * Schienennetz zieht sich hart auf wenige tragende Adern zusammen.</p>
 *
 * <pre>{@code
 * FSlimeMoldStyler.tokyoRail().apply(mold);
 * }</pre>
 *
 * @author com.dan
 */
public class FSlimeMoldStyler {

    // ---- Farben ------------------------------------------------------------

    public Color dishColor      = new Color(0x0B, 0x10, 0x18);
    public Color dishRimColor   = new Color(140, 200, 255, 150);
    public Color nodeRimColor   = new Color(0xEA, 0xFB, 0xFF);
    public Color agentColor     = new Color(0xEA, 0xFB, 0xFF);
    public Color labelColor     = new Color(0xC8, 0xD8, 0xE6);
    public Color selectionColor = new Color(0x00, 0xE0, 0xD4);
    public Color nodeColor      = null;    // null -> Leitfarbe der Palette
    public Color linkColor      = null;    // null -> Leitfarbe der Palette

    // ---- Aufbau ------------------------------------------------------------

    public FSlimePalette   palette   = FSlimePalette.F_STYLE;
    public FSlimeViewMode  viewMode  = FSlimeViewMode.COMBINED;
    public FSlimeDishShape dishShape = FSlimeDishShape.CIRCLE;

    public double nodeRadius = 9.0;
    public int    dishArc    = 18;

    // ---- Simulation --------------------------------------------------------

    public int    agentCount       = 3500;
    public int    gridScale        = 2;
    public double sensorAngle      = 0.42;
    public double sensorDistance   = 9.0;
    public double turnAngle        = 0.36;
    public double moveSpeed        = 1.0;
    public double depositAmount    = 0.85;
    public double decayRate        = 0.055;
    public double diffuseRate      = 0.55;
    public double wanderJitter     = 0.12;
    public double nodeAttraction   = 1.40;
    public double attractionRadius = 6.0;
    public double respawnRate      = 0.0015;
    public double trailScale       = 4.0;
    public double trailOpacity     = 1.0;
    public int    stepsPerFrame    = 1;
    public int    warmupSteps      = 40;
    public double linkThreshold    = 0.16;

    // ---- Ebenen ------------------------------------------------------------

    public boolean showTrail    = true;
    public boolean showAgents   = true;
    public boolean showLinks    = true;
    public boolean showNodes    = true;
    public boolean showLabels   = true;
    public boolean glassEffects = true;

    public FSlimeMoldStyler() { }

    /** Überträgt das Preset auf eine Instanz. */
    public void apply(FSlimeMold mold) {
        if (mold == null) return;

        mold.setDishColor(dishColor);
        mold.setDishRimColor(dishRimColor);
        mold.setNodeRimColor(nodeRimColor);
        mold.setAgentColor(agentColor);
        mold.setLabelColor(labelColor);
        mold.setSelectionColor(selectionColor);
        mold.setNodeColor(nodeColor);
        mold.setLinkColor(linkColor);

        mold.setPalette(palette);
        mold.setViewMode(viewMode);
        mold.setDishShape(dishShape);
        mold.setNodeRadius(nodeRadius);
        mold.setDishArc(dishArc);

        mold.setGridScale(gridScale);
        mold.setSensorAngle(sensorAngle);
        mold.setSensorDistance(sensorDistance);
        mold.setTurnAngle(turnAngle);
        mold.setMoveSpeed(moveSpeed);
        mold.setDepositAmount(depositAmount);
        mold.setDecayRate(decayRate);
        mold.setDiffuseRate(diffuseRate);
        mold.setWanderJitter(wanderJitter);
        mold.setNodeAttraction(nodeAttraction);
        mold.setAttractionRadius(attractionRadius);
        mold.setRespawnRate(respawnRate);
        mold.setTrailScale(trailScale);
        mold.setTrailOpacity(trailOpacity);
        mold.setStepsPerFrame(stepsPerFrame);
        mold.setWarmupSteps(warmupSteps);
        mold.setLinkThreshold(linkThreshold);
        mold.setAgentCount(agentCount);

        mold.setShowTrail(showTrail);
        mold.setShowAgents(showAgents);
        mold.setShowLinks(showLinks);
        mold.setShowNodes(showNodes);
        mold.setShowLabels(showLabels);
        mold.setGlassEffects(glassEffects);
    }

    // ---- Presets -----------------------------------------------------------

    /** Hausfarben, runde Schale, ausgewogenes Wachstum. */
    public static FSlimeMoldStyler fStyle() {
        return new FSlimeMoldStyler();
    }

    /** Petrischale &mdash; weiches, langlebiges Geflecht in Biolumineszenz. */
    public static FSlimeMoldStyler petriDish() {
        FSlimeMoldStyler s = new FSlimeMoldStyler();
        s.palette = FSlimePalette.BIOLUMINESCENCE;
        s.dishShape = FSlimeDishShape.CIRCLE;
        s.dishColor = new Color(0x05, 0x0C, 0x12);
        s.agentCount = 5000;
        s.decayRate = 0.038;         // langlebige Adern
        s.diffuseRate = 0.62;
        s.sensorDistance = 10.0;
        s.trailScale = 4.5;
        s.warmupSteps = 60;
        return s;
    }

    /**
     * Schienennetz &mdash; harte Auslese auf wenige tragende Verbindungen,
     * Agenten ausgeblendet, Kanten im Vordergrund.
     */
    public static FSlimeMoldStyler tokyoRail() {
        FSlimeMoldStyler s = new FSlimeMoldStyler();
        s.palette = FSlimePalette.AMBER_CULTURE;
        s.dishShape = FSlimeDishShape.RECTANGLE;
        s.dishColor = new Color(0x10, 0x0C, 0x08);
        s.viewMode = FSlimeViewMode.COMBINED;
        s.showAgents = false;
        s.agentCount = 4200;
        s.sensorDistance = 13.0;
        s.sensorAngle = 0.34;
        s.turnAngle = 0.30;
        s.decayRate = 0.075;         // scharfe Auslese
        s.diffuseRate = 0.42;
        s.nodeAttraction = 2.20;
        s.attractionRadius = 7.5;
        s.trailScale = 3.2;
        s.linkThreshold = 0.20;
        s.warmupSteps = 90;
        return s;
    }

    /** Nebel &mdash; weiche, breite Schleier, sehr träge Verdunstung. */
    public static FSlimeMoldStyler nebula() {
        FSlimeMoldStyler s = new FSlimeMoldStyler();
        s.palette = FSlimePalette.PLASMA;
        s.dishColor = new Color(0x08, 0x04, 0x0E);
        s.agentCount = 6000;
        s.decayRate = 0.026;
        s.diffuseRate = 0.85;
        s.wanderJitter = 0.22;
        s.sensorDistance = 7.0;
        s.trailScale = 6.0;
        s.stepsPerFrame = 2;
        s.warmupSteps = 70;
        return s;
    }

    /** Bauplan &mdash; nur der extrahierte Graph, kühl und sachlich. */
    public static FSlimeMoldStyler blueprint() {
        FSlimeMoldStyler s = new FSlimeMoldStyler();
        s.palette = FSlimePalette.ICE;
        s.viewMode = FSlimeViewMode.NETWORK;
        s.dishShape = FSlimeDishShape.RECTANGLE;
        s.dishColor = new Color(0x08, 0x0C, 0x14);
        s.agentCount = 3000;
        s.decayRate = 0.070;
        s.linkThreshold = 0.18;
        s.nodeRadius = 7.5;
        s.warmupSteps = 80;
        return s;
    }

    /** Schwarm &mdash; nur die Agenten, ohne Spur; roher Blick auf die Bewegung. */
    public static FSlimeMoldStyler swarm() {
        FSlimeMoldStyler s = new FSlimeMoldStyler();
        s.palette = FSlimePalette.F_STYLE;
        s.viewMode = FSlimeViewMode.AGENTS;
        s.agentCount = 9000;
        s.gridScale = 2;
        s.moveSpeed = 1.25;
        s.decayRate = 0.10;
        s.warmupSteps = 20;
        return s;
    }
}
