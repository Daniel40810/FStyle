package com.dan.fspectrometer;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für den {@link FSpectrometer}.
 *
 * <p>Die Presets bilden verschiedene Instrumente ab: ein Laborspektroskop mit
 * Prisma sieht anders aus als ein Sternspektrum oder ein nüchterner
 * Analysestreifen ohne Optik.</p>
 *
 * <pre>{@code
 * FSpectrometerStyler.starlight().apply(spectrometer);
 * }</pre>
 *
 * @author com.dan
 */
public class FSpectrometerStyler {

    // ---- Farben ------------------------------------------------------------

    public Color housingColor   = new Color(0x0B, 0x10, 0x18);
    public Color bandBackColor  = new Color(0x03, 0x05, 0x09);
    public Color bandRimColor   = new Color(140, 200, 255, 150);
    public Color lampColor      = new Color(0xEA, 0xFB, 0xFF);
    public Color beamColor      = new Color(0xEA, 0xFB, 0xFF);
    public Color prismColor     = new Color(180, 220, 255, 46);
    public Color prismRimColor  = new Color(140, 200, 255, 170);
    public Color curveLineColor = new Color(0xEA, 0xFB, 0xFF);
    public Color selectionColor = new Color(0x00, 0xE0, 0xD4);

    // ---- Aufbau ------------------------------------------------------------

    public FSpectrumMode  mode    = FSpectrumMode.EMISSION;
    public FSpectrumTint  tint    = FSpectrumTint.TRUE_COLOR;
    public FValueMapping  mapping = FValueMapping.NANOMETERS;

    public int headHeight  = 92;
    public int bandHeight  = 84;
    public int scaleHeight = 24;
    public int prismSize   = 62;

    // ---- Optik -------------------------------------------------------------

    public double minWavelength       = FWavelength.VISIBLE_MIN;
    public double maxWavelength       = FWavelength.VISIBLE_MAX;
    public double prismDispersion     = 0.55;
    public double lineSharpness       = 1.7;
    public double glowSpread          = 3.2;
    public double glowIntensity       = 0.55;
    public double continuumBrightness = 0.92;
    public double absorptionDepth     = 0.92;
    public double flickerAmount       = 0.10;
    public double scanSpeed           = 0.0090;
    public double flashAmount         = 0.90;

    // ---- Ebenen ------------------------------------------------------------

    public boolean prismVisible      = true;
    public boolean beamVisible       = true;
    public boolean dustVisible       = true;
    public boolean scaleVisible      = true;
    public boolean curveVisible      = true;
    public boolean curveFillVisible  = true;
    public boolean gridVisible       = true;
    public boolean glowEnabled       = true;
    public boolean glassEffects      = true;
    public boolean lineLabelsVisible = false;

    public FSpectrometerStyler() { }

    /** Überträgt das Preset auf eine Instanz. */
    public void apply(FSpectrometer s) {
        if (s == null) return;

        s.setHousingColor(housingColor);
        s.setBandBackColor(bandBackColor);
        s.setBandRimColor(bandRimColor);
        s.setLampColor(lampColor);
        s.setBeamColor(beamColor);
        s.setPrismColor(prismColor);
        s.setPrismRimColor(prismRimColor);
        s.setCurveLineColor(curveLineColor);
        s.setSelectionColor(selectionColor);

        s.setMode(mode);
        s.setTint(tint);
        s.setMapping(mapping);

        s.setHeadHeight(headHeight);
        s.setBandHeight(bandHeight);
        s.setScaleHeight(scaleHeight);
        s.setPrismSize(prismSize);

        s.setMinWavelength(minWavelength);
        s.setMaxWavelength(maxWavelength);
        s.setPrismDispersion(prismDispersion);
        s.setLineSharpness(lineSharpness);
        s.setGlowSpread(glowSpread);
        s.setGlowIntensity(glowIntensity);
        s.setContinuumBrightness(continuumBrightness);
        s.setAbsorptionDepth(absorptionDepth);
        s.setFlickerAmount(flickerAmount);
        s.setScanSpeed(scanSpeed);
        s.setFlashAmount(flashAmount);

        s.setPrismVisible(prismVisible);
        s.setBeamVisible(beamVisible);
        s.setDustVisible(dustVisible);
        s.setScaleVisible(scaleVisible);
        s.setCurveVisible(curveVisible);
        s.setCurveFillVisible(curveFillVisible);
        s.setGridVisible(gridVisible);
        s.setGlowEnabled(glowEnabled);
        s.setGlassEffects(glassEffects);
        s.setLineLabelsVisible(lineLabelsVisible);
    }

    // ---- Presets -----------------------------------------------------------

    /** Grundeinstellung: Prisma, Echtfarben, Emission. */
    public static FSpectrometerStyler fStyle() {
        return new FSpectrometerStyler();
    }

    /** Laborbank &mdash; kräftiges Prisma, sichtbarer Strahlengang, viel Staub. */
    public static FSpectrometerStyler labBench() {
        FSpectrometerStyler s = new FSpectrometerStyler();
        s.mode = FSpectrumMode.EMISSION;
        s.prismSize = 70;
        s.headHeight = 104;
        s.prismDispersion = 0.70;
        s.glowIntensity = 0.60;
        s.flickerAmount = 0.14;
        s.lineSharpness = 1.6;
        return s;
    }

    /**
     * Sternenlicht &mdash; volles Farbband mit dunklen Fraunhofer-Linien,
     * ohne Lampe und Prisma, dafür mit tiefen Absorptionen.
     */
    public static FSpectrometerStyler starlight() {
        FSpectrometerStyler s = new FSpectrometerStyler();
        s.mode = FSpectrumMode.ABSORPTION;
        s.prismVisible = false;
        s.beamVisible = false;
        s.dustVisible = false;
        s.bandHeight = 96;
        s.absorptionDepth = 0.95;
        s.continuumBrightness = 1.0;
        s.lineSharpness = 1.5;
        s.prismDispersion = 0.35;
        s.scanSpeed = 0.0065;
        s.housingColor = new Color(0x08, 0x0B, 0x14);
        return s;
    }

    /** Leuchtreklame &mdash; fettes Leuchten, starkes Flackern, breite Linien. */
    public static FSpectrometerStyler neonSign() {
        FSpectrometerStyler s = new FSpectrometerStyler();
        s.mode = FSpectrumMode.EMISSION;
        s.bandHeight = 110;
        s.lineSharpness = 2.4;
        s.glowSpread = 4.2;
        s.glowIntensity = 0.85;
        s.flickerAmount = 0.26;
        s.flashAmount = 1.4;
        s.scanSpeed = 0.0130;
        s.curveFillVisible = true;
        s.bandBackColor = new Color(0x02, 0x03, 0x06);
        return s;
    }

    /** Auswertung &mdash; ohne Optik, scharfe Linien, Kurve im Vordergrund. */
    public static FSpectrometerStyler analytical() {
        FSpectrometerStyler s = new FSpectrometerStyler();
        s.prismVisible = false;
        s.beamVisible = false;
        s.dustVisible = false;
        s.glassEffects = false;
        s.bandHeight = 42;
        s.lineSharpness = 1.0;
        s.glowIntensity = 0.25;
        s.glowSpread = 2.0;
        s.flickerAmount = 0.0;
        s.prismDispersion = 0.0;      // lineare Skala für sauberes Ablesen
        s.lineLabelsVisible = false;
        s.gridVisible = true;
        return s;
    }

    /** Glühfaden &mdash; reines Kontinuum ohne Linien, warmes Farbband. */
    public static FSpectrometerStyler incandescent() {
        FSpectrometerStyler s = new FSpectrometerStyler();
        s.mode = FSpectrumMode.CONTINUUM;
        s.tint = FSpectrumTint.TRUE_COLOR;
        s.bandHeight = 100;
        s.curveVisible = false;
        s.continuumBrightness = 1.0;
        s.scanSpeed = 0.0075;
        return s;
    }

    /** Hausfarben &mdash; Weinrot nach Türkis statt Echtfarbe, für Datenreihen. */
    public static FSpectrometerStyler fStyleTint() {
        FSpectrometerStyler s = new FSpectrometerStyler();
        s.tint = FSpectrumTint.F_STYLE;
        s.mapping = FValueMapping.LINEAR;
        s.prismDispersion = 0.0;
        s.glowIntensity = 0.5;
        s.lineSharpness = 2.0;
        return s;
    }
}
