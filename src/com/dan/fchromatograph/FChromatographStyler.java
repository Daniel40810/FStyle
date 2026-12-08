package com.dan.fchromatograph;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für den {@link FChromatograph}.
 *
 * <p>Bündelt Färbung, Trennprinzip, Laufparameter und Farben zu einem
 * benannten Aufbau &mdash; ein SDS-PAGE sieht anders aus als ein Agarosegel
 * unter UV. Der Styler mutiert kein Model und startet keine Timer.</p>
 *
 * <pre>{@code
 * FChromatographStyler.agarose().apply(gel);
 * }</pre>
 *
 * @author com.dan
 */
public class FChromatographStyler {

    // ---- Farben ------------------------------------------------------------

    public Color gelColor       = new Color(0x0E, 0x16, 0x1F);
    public Color gelRimColor    = new Color(140, 200, 255, 150);
    public Color laneColor      = new Color(0x06, 0x0C, 0x13, 150);
    public Color laneRimColor   = new Color(140, 200, 255, 45);
    public Color frontColor     = new Color(0x4C, 0x6B, 0xFF);
    public Color cathodeColor   = new Color(0x6E, 0xC8, 0xFF);
    public Color anodeColor     = new Color(0xFF, 0x6E, 0x8E);
    public Color selectionColor = new Color(0x00, 0xE0, 0xD4);

    // ---- Aufbau ------------------------------------------------------------

    public FGelStain      stain         = FGelStain.F_STYLE;
    public FMigrationMode migrationMode = FMigrationMode.LOGARITHMIC;

    public double bandThickness = 9.0;
    public int    laneGap       = 8;
    public int    wellHeight    = 11;
    public int    ladderWidth   = 56;

    // ---- Lauf --------------------------------------------------------------

    public int     voltage       = 120;
    public double  runSpeed      = 0.0062;
    public double  diffusion     = 0.85;
    public double  smile         = 0.055;
    public double  glowIntensity = 0.42;
    public double  glowSpread    = 2.6;
    public boolean uvLight       = false;
    public boolean glowEnabled   = true;
    public boolean frontVisible  = true;
    public boolean bubblesVisible = true;
    public boolean shimmerVisible = true;
    public boolean ladderVisible  = true;

    public FChromatographStyler() { }

    /** Überträgt das Preset auf eine Instanz. */
    public void apply(FChromatograph gel) {
        if (gel == null) return;

        gel.setGelColor(gelColor);
        gel.setGelRimColor(gelRimColor);
        gel.setLaneColor(laneColor);
        gel.setLaneRimColor(laneRimColor);
        gel.setFrontColor(frontColor);
        gel.setCathodeColor(cathodeColor);
        gel.setAnodeColor(anodeColor);
        gel.setSelectionColor(selectionColor);

        gel.setStain(stain);
        gel.setMigrationMode(migrationMode);

        gel.setBandThickness(bandThickness);
        gel.setLaneGap(laneGap);
        gel.setWellHeight(wellHeight);
        gel.setLadderWidth(ladderWidth);

        gel.setVoltage(voltage);
        gel.setRunSpeed(runSpeed);
        gel.setDiffusion(diffusion);
        gel.setSmile(smile);
        gel.setGlowIntensity(glowIntensity);
        gel.setGlowSpread(glowSpread);
        gel.setUvLight(uvLight);
        gel.setGlowEnabled(glowEnabled);
        gel.setFrontVisible(frontVisible);
        gel.setBubblesVisible(bubblesVisible);
        gel.setShimmerVisible(shimmerVisible);
        gel.setLadderVisible(ladderVisible);
    }

    // ---- Presets -----------------------------------------------------------

    /** Hausfarben der Bibliothek: Türkis&rarr;Weinrot, ruhiger Lauf. */
    public static FChromatographStyler fStyle() {
        return new FChromatographStyler();
    }

    /** Agarosegel mit Ethidiumbromid unter UV &mdash; DNA-Auftrennung in bp. */
    public static FChromatographStyler agarose() {
        FChromatographStyler s = new FChromatographStyler();
        s.stain = FGelStain.ETHIDIUM;
        s.migrationMode = FMigrationMode.LOGARITHMIC;
        s.uvLight = true;
        s.gelColor = new Color(0x11, 0x0C, 0x16);
        s.frontColor = new Color(0x5A, 0x7A, 0xFF);
        s.bandThickness = 10.0;
        s.diffusion = 1.15;         // Agarose läuft weicher, Banden verschmieren
        s.smile = 0.075;
        s.voltage = 90;
        s.runSpeed = 0.0052;
        s.glowIntensity = 0.55;
        s.glowSpread = 3.0;
        return s;
    }

    /** SDS-PAGE mit Coomassie &mdash; scharfe Proteinbanden, kein Leuchten. */
    public static FChromatographStyler sdsPage() {
        FChromatographStyler s = new FChromatographStyler();
        s.stain = FGelStain.COOMASSIE;
        s.migrationMode = FMigrationMode.LOGARITHMIC;
        s.gelColor = new Color(0x0C, 0x11, 0x1C);
        s.bandThickness = 7.5;
        s.diffusion = 0.55;
        s.smile = 0.040;
        s.voltage = 180;
        s.runSpeed = 0.0072;
        s.glowIntensity = 0.16;
        s.glowSpread = 1.8;
        s.bubblesVisible = true;
        return s;
    }

    /** Silbergefärbtes natives Gel &mdash; metallisch, sehr kontrastreich. */
    public static FChromatographStyler nativeGel() {
        FChromatographStyler s = new FChromatographStyler();
        s.stain = FGelStain.SILVER;
        s.migrationMode = FMigrationMode.INVERSE_LINEAR;
        s.gelColor = new Color(0x10, 0x13, 0x1A);
        s.laneRimColor = new Color(200, 220, 240, 55);
        s.bandThickness = 6.5;
        s.diffusion = 0.40;
        s.smile = 0.030;
        s.voltage = 140;
        s.glowIntensity = 0.10;
        s.glowSpread = 1.5;
        s.shimmerVisible = false;
        return s;
    }

    /** UV-Leuchttisch mit SYBR Green &mdash; maximale Show. */
    public static FChromatographStyler uvBox() {
        FChromatographStyler s = new FChromatographStyler();
        s.stain = FGelStain.SYBR_GREEN;
        s.uvLight = true;
        s.gelColor = new Color(0x07, 0x12, 0x0E);
        s.frontColor = new Color(0x2A, 0xE0, 0xFF);
        s.selectionColor = new Color(0x9C, 0xFF, 0xD0);
        s.bandThickness = 11.0;
        s.diffusion = 1.05;
        s.smile = 0.085;
        s.voltage = 220;
        s.runSpeed = 0.0080;
        s.glowIntensity = 0.72;
        s.glowSpread = 3.6;
        return s;
    }

    /** Rangliste statt Trennung: große Werte laufen weit, lineare Skala. */
    public static FChromatographStyler ranking() {
        FChromatographStyler s = new FChromatographStyler();
        s.migrationMode = FMigrationMode.LINEAR;
        s.diffusion = 0.25;
        s.smile = 0.0;
        s.bandThickness = 8.0;
        s.frontVisible = false;
        s.bubblesVisible = false;
        return s;
    }
}
