package com.dan.ffrostpanel;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs- und Verhaltens-Preset für das
 * {@link FFrostPanel}.
 *
 * <p>Die Presets unterscheiden sich nicht nur in der Farbe, sondern im
 * Wuchsverhalten: eine Fensterscheibe blüht in feinen Farnen vom Rahmen her
 * zu, eine Tiefkühlfläche wächst dicht und schnell zu, eine Sperrfläche friert
 * dezent und schnell ein, damit die Sperre sofort lesbar ist.</p>
 *
 * <pre>{@code
 * FFrostPanelStyler.lockOverlay().apply(panel);
 * }</pre>
 *
 * @author com.dan
 */
public class FFrostPanelStyler {

    // ---- Farben ------------------------------------------------------------

    public FFrostPalette palette = FFrostPalette.GLACIER;
    public Color rimColor       = new Color(140, 200, 255, 150);
    public Color textColor      = new Color(0xEA, 0xFB, 0xFF);
    public Color subTextColor   = new Color(0xC8, 0xD8, 0xE6);
    public Color glassHighlight = new Color(255, 255, 255, 110);

    // ---- Wuchs -------------------------------------------------------------

    public FFrostPattern pattern = FFrostPattern.DENDRITE;
    public FFrostSeed    seed    = FFrostSeed.EDGES;

    public int    gridScale       = 3;
    public double crystalWidth    = 1.7;
    public double glowWidth       = 4.4;
    public int    walkersPerFrame = 90;
    public int    maxSteps        = 46;
    public double spawnRingMin    = 3;
    public double spawnRingMax    = 12;
    public double targetCoverage  = 0.34;
    public int    randomSeeds     = 7;

    // ---- Auftauen ----------------------------------------------------------

    public double thawSpeed     = 9.0;
    public double warmRadius    = 46;
    public double refreezeDelay = 40;
    public double dripRate      = 0.20;

    // ---- Optik -------------------------------------------------------------

    public int     cornerArc        = 0;
    public int     rimThickness     = 10;
    public double  veilOpacity      = 0.30;
    public double  frostOpacity     = 0.92;
    public int     sparkleCount     = 26;
    public boolean sparkleEnabled   = true;
    public boolean veilEnabled      = true;
    public boolean rimVisible       = true;
    public boolean glassEffects     = true;
    public boolean dripEnabled      = true;
    public boolean textVisible      = true;
    public boolean snowflakeVisible = true;
    public boolean meltOnHover      = false;

    public FFrostPanelStyler() { }

    /** Überträgt das Preset auf eine Instanz. */
    public void apply(FFrostPanel p) {
        if (p == null) return;

        p.setPalette(palette);
        p.setRimColor(rimColor);
        p.setTextColor(textColor);
        p.setSubTextColor(subTextColor);
        p.setGlassHighlight(glassHighlight);

        p.setPattern(pattern);
        p.setSeed(seed);
        p.setGridScale(gridScale);
        p.setCrystalWidth(crystalWidth);
        p.setGlowWidth(glowWidth);
        p.setWalkersPerFrame(walkersPerFrame);
        p.setMaxSteps(maxSteps);
        p.setSpawnRingMin(spawnRingMin);
        p.setSpawnRingMax(spawnRingMax);
        p.setTargetCoverage(targetCoverage);
        p.setRandomSeeds(randomSeeds);

        p.setThawSpeed(thawSpeed);
        p.setWarmRadius(warmRadius);
        p.setRefreezeDelay(refreezeDelay);
        p.setDripRate(dripRate);

        p.setCornerArc(cornerArc);
        p.setRimThickness(rimThickness);
        p.setVeilOpacity(veilOpacity);
        p.setFrostOpacity(frostOpacity);
        p.setSparkleCount(sparkleCount);
        p.setSparkleEnabled(sparkleEnabled);
        p.setVeilEnabled(veilEnabled);
        p.setRimVisible(rimVisible);
        p.setGlassEffects(glassEffects);
        p.setDripEnabled(dripEnabled);
        p.setTextVisible(textVisible);
        p.setSnowflakeVisible(snowflakeVisible);
        p.setMeltOnHover(meltOnHover);
    }

    // ---- Presets -----------------------------------------------------------

    /** Grundeinstellung: Gletscherweiß, Dendriten vom Rand. */
    public static FFrostPanelStyler fStyle() {
        FFrostPanelStyler s = new FFrostPanelStyler();
        s.palette = FFrostPalette.F_STYLE;
        return s;
    }

    /** Fensterscheibe &mdash; feine Farne, die vom kalten Rahmen einwachsen. */
    public static FFrostPanelStyler windowPane() {
        FFrostPanelStyler s = new FFrostPanelStyler();
        s.palette = FFrostPalette.GLACIER;
        s.pattern = FFrostPattern.FERN;
        s.seed = FFrostSeed.EDGES;
        s.gridScale = 2;
        s.crystalWidth = 1.3;
        s.glowWidth = 3.6;
        s.walkersPerFrame = 130;
        s.targetCoverage = 0.30;
        s.veilOpacity = 0.24;
        s.meltOnHover = true;
        return s;
    }

    /** Tiefkühlung &mdash; dichtes, schnelles Zuwachsen mit kräftigem Beschlag. */
    public static FFrostPanelStyler deepFreeze() {
        FFrostPanelStyler s = new FFrostPanelStyler();
        s.palette = FFrostPalette.MOONLIGHT;
        s.pattern = FFrostPattern.RIME;
        s.seed = FFrostSeed.EDGES;
        s.gridScale = 3;
        s.walkersPerFrame = 220;
        s.targetCoverage = 0.52;
        s.veilOpacity = 0.46;
        s.frostOpacity = 1.0;
        s.rimThickness = 16;
        s.thawSpeed = 6.0;
        return s;
    }

    /**
     * Sperrfläche &mdash; friert zügig und ruhig zu, Text und Schneeflocke im
     * Vordergrund. Für gesperrte Formulare und Karten.
     */
    public static FFrostPanelStyler lockOverlay() {
        FFrostPanelStyler s = new FFrostPanelStyler();
        s.palette = FFrostPalette.F_STYLE;
        s.pattern = FFrostPattern.DENDRITE;
        s.seed = FFrostSeed.EDGES;
        s.gridScale = 4;
        s.walkersPerFrame = 260;
        s.targetCoverage = 0.26;
        s.veilOpacity = 0.38;
        s.sparkleCount = 16;
        s.cornerArc = 14;
        s.thawSpeed = 14.0;
        s.dripRate = 0.30;
        return s;
    }

    /** Eisblume &mdash; eine einzelne Rosette, die aus der Mitte aufblüht. */
    public static FFrostPanelStyler iceBloom() {
        FFrostPanelStyler s = new FFrostPanelStyler();
        s.palette = FFrostPalette.MOONLIGHT;
        s.pattern = FFrostPattern.BLOOM;
        s.seed = FFrostSeed.CENTER;
        s.gridScale = 2;
        s.crystalWidth = 1.5;
        s.walkersPerFrame = 140;
        s.spawnRingMax = 9;
        s.targetCoverage = 0.30;
        s.veilOpacity = 0.20;
        s.rimThickness = 0;
        return s;
    }

    /** Nadelfrost &mdash; lange Spieße aus verstreuten Keimen. */
    public static FFrostPanelStyler needleFrost() {
        FFrostPanelStyler s = new FFrostPanelStyler();
        s.palette = FFrostPalette.MONO;
        s.pattern = FFrostPattern.NEEDLE;
        s.seed = FFrostSeed.RANDOM;
        s.randomSeeds = 14;
        s.gridScale = 2;
        s.crystalWidth = 1.2;
        s.walkersPerFrame = 150;
        s.spawnRingMin = 5;
        s.spawnRingMax = 18;
        s.targetCoverage = 0.24;
        s.veilOpacity = 0.18;
        s.sparkleCount = 40;
        return s;
    }
}
