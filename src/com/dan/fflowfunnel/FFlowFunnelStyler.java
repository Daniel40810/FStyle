package com.dan.fflowfunnel;

import java.awt.Color;

public class FFlowFunnelStyler {

    // ---- Felder ------------------------------------------------------------

    public Color  backgroundColor   = new Color(0x12141E);
    public Color  chamberWallColor  = new Color(0x1E2B3C);
    public Color  chamberRimColor   = new Color(0x00B5AD);
    public Color  dropColor         = new Color(0x8B0024);  // Abbruch-Tropfen
    public Color  neckColor         = new Color(0x334455);  // Verengung
    public int    chamberWidth      = 220;  // Gesamtbreite bei maxTotal
    public int    chamberHeight     = 80;   // Höhe pro Kammer
    public int    neckHeight        = 22;   // Höhe der Verengung
    public int    neckMinWidth      = 28;   // schmalste Verengung
    public int    particleRadius    = 3;    // Partikelgröße (px)
    public int    maxParticles      = 220;  // Partikel gesamt im System
    public double particleSpeed     = 1.4;  // Fallgeschwindigkeit px/frame
    public double particleSpawnRate = 0.55; // Spawn-Chance pro Frame je Kammer
    public double dropSpawnRate     = 0.35; // Spawn-Chance Abbruch-Tropfen
    public int    glowLayers        = 4;
    public float  wallThickness     = 2.2f;
    public boolean showLabels       = true;
    public boolean showValues       = true;
    public boolean showConversion   = true;
    public boolean showDrops        = true;  // seitliche Abbruch-Tropfen
    public FFlowOrientation orientation = FFlowOrientation.VERTICAL;

    public FFlowFunnelStyler() {}

    public void apply(FFlowFunnel f) {
        f.setBackgroundColor(backgroundColor);
        f.setChamberWallColor(chamberWallColor);
        f.setChamberRimColor(chamberRimColor);
        f.setDropColor(dropColor);
        f.setNeckColor(neckColor);
        f.setChamberWidth(chamberWidth);
        f.setChamberHeight(chamberHeight);
        f.setNeckHeight(neckHeight);
        f.setNeckMinWidth(neckMinWidth);
        f.setParticleRadius(particleRadius);
        f.setMaxParticles(maxParticles);
        f.setParticleSpeed(particleSpeed);
        f.setParticleSpawnRate(particleSpawnRate);
        f.setDropSpawnRate(dropSpawnRate);
        f.setGlowLayers(glowLayers);
        f.setWallThickness(wallThickness);
        f.setShowLabels(showLabels);
        f.setShowValues(showValues);
        f.setShowConversion(showConversion);
        f.setShowDrops(showDrops);
        f.setFunnelOrientation(orientation);
    }

    // ---- Statische Presets -------------------------------------------------

    /** Standard Laboratory-Dark. */
    public static FFlowFunnelStyler laboratoryDark() { return new FFlowFunnelStyler(); }

    /** Showcase — groß, viele Partikel, lange Kammern. */
    public static FFlowFunnelStyler showcase() {
        FFlowFunnelStyler s = new FFlowFunnelStyler();
        s.chamberHeight     = 100;
        s.chamberWidth      = 260;
        s.particleRadius    = 4;
        s.maxParticles      = 300;
        s.particleSpeed     = 1.6;
        s.glowLayers        = 6;
        s.wallThickness     = 2.6f;
        return s;
    }

    /** Kompakt — schmal, wenig Partikel. */
    public static FFlowFunnelStyler compact() {
        FFlowFunnelStyler s = new FFlowFunnelStyler();
        s.chamberHeight     = 60;
        s.chamberWidth      = 160;
        s.particleRadius    = 2;
        s.maxParticles      = 130;
        s.particleSpeed     = 1.2;
        s.glowLayers        = 3;
        s.wallThickness     = 1.6f;
        return s;
    }

    /** Horizontal — Partikel fließen von links nach rechts. */
    public static FFlowFunnelStyler horizontal() {
        FFlowFunnelStyler s = new FFlowFunnelStyler();
        s.orientation       = FFlowOrientation.HORIZONTAL;
        s.chamberHeight     = 220;
        s.chamberWidth      = 80;
        s.neckHeight        = 22;
        return s;
    }

    /** Schnell — hohe Partikelrate, sichtbarer Durchsatz. */
    public static FFlowFunnelStyler fast() {
        FFlowFunnelStyler s = new FFlowFunnelStyler();
        s.particleSpeed     = 2.5;
        s.particleSpawnRate = 0.80;
        s.dropSpawnRate     = 0.55;
        s.maxParticles      = 350;
        return s;
    }
}
