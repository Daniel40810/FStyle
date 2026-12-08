package com.dan.flavalamp;

import java.awt.Color;

/**
 * Styler for {@link FLavaLamp} — applies preset color palettes and physics tuning.
 * <p>
 * Follows the Model/Enum/Styler pattern: the Styler only sets visual and physics
 * properties, never starts timers or mutates internal state beyond setters.
 * </p>
 */
public final class FLavaLampStyler {

    // ── Visual ───────────────────────────────────────────────────
    public Color liquidTop      = new Color(0x00, 0xB5, 0xAD, 220);
    public Color liquidBottom   = new Color(0x8B, 0x00, 0x24, 240);
    public Color liquidAmbient  = new Color(0x30, 0x10, 0x18, 100);
    public Color heatGlow       = new Color(0xFF, 0x66, 0x00, 80);
    public Color baseMetal      = new Color(0x28, 0x2A, 0x36);
    public Color capMetal       = new Color(0x22, 0x24, 0x30);

    // ── Physics ──────────────────────────────────────────────────
    public int   blobCount          = 7;
    public float gravity            = 0.008f;
    public float heatStrength       = 0.035f;
    public float viscosity          = 0.96f;
    public float jitter             = 0.15f;
    public float attractionStrength = 0.06f;
    public boolean heatGlowEnabled  = true;

    public FLavaLampStyler() { }

    /** Apply this preset to the given lamp. */
    public void apply(FLavaLamp lamp) {
        lamp.setLiquidColorTop(liquidTop);
        lamp.setLiquidColorBottom(liquidBottom);
        lamp.setLiquidAmbient(liquidAmbient);
        lamp.setHeatGlowColor(heatGlow);
        lamp.setBaseMetal(baseMetal);
        lamp.setCapMetal(capMetal);
        lamp.setBlobCount(blobCount);
        lamp.setGravity(gravity);
        lamp.setHeatStrength(heatStrength);
        lamp.setViscosity(viscosity);
        lamp.setJitter(jitter);
        lamp.setAttractionStrength(attractionStrength);
        lamp.setHeatGlowEnabled(heatGlowEnabled);
    }

    // ══════════════════════════════════════════════════════════════
    //  FACTORY PRESETS
    // ══════════════════════════════════════════════════════════════

    /** Laboratory Dark — Türkis / Weinrot (Standard). */
    public static FLavaLampStyler laboratory() {
        return new FLavaLampStyler(); // defaults are lab dark
    }

    /** Magma — deep orange / crimson with strong heat. */
    public static FLavaLampStyler magma() {
        FLavaLampStyler s = new FLavaLampStyler();
        s.liquidTop     = new Color(0xFF, 0x8C, 0x00, 230);
        s.liquidBottom  = new Color(0xB3, 0x00, 0x1B, 240);
        s.liquidAmbient = new Color(0x40, 0x10, 0x08, 110);
        s.heatGlow      = new Color(0xFF, 0x44, 0x00, 100);
        s.heatStrength  = 0.04f;
        s.jitter        = 0.18f;
        return s;
    }

    /** Toxic — acid green / dark violet, bio-hazard vibe. */
    public static FLavaLampStyler toxic() {
        FLavaLampStyler s = new FLavaLampStyler();
        s.liquidTop     = new Color(0x39, 0xFF, 0x14, 220);
        s.liquidBottom  = new Color(0x33, 0x00, 0x66, 235);
        s.liquidAmbient = new Color(0x0A, 0x20, 0x10, 100);
        s.heatGlow      = new Color(0x66, 0xFF, 0x33, 70);
        s.viscosity     = 0.955f;
        s.blobCount     = 8;
        return s;
    }

    /** Ocean — deep blue / cyan, calm and hypnotic. */
    public static FLavaLampStyler ocean() {
        FLavaLampStyler s = new FLavaLampStyler();
        s.liquidTop     = new Color(0x00, 0xDD, 0xFF, 210);
        s.liquidBottom  = new Color(0x00, 0x22, 0x88, 230);
        s.liquidAmbient = new Color(0x00, 0x10, 0x30, 100);
        s.heatGlow      = new Color(0x00, 0x88, 0xFF, 60);
        s.viscosity     = 0.97f;
        s.heatStrength  = 0.028f;
        s.jitter        = 0.10f;
        s.blobCount     = 6;
        return s;
    }

    /** Neon Cyberpunk — magenta / cyan, high energy. */
    public static FLavaLampStyler cyberpunk() {
        FLavaLampStyler s = new FLavaLampStyler();
        s.liquidTop     = new Color(0xFF, 0x2B, 0xD6, 225);
        s.liquidBottom  = new Color(0x16, 0xF2, 0xE6, 230);
        s.liquidAmbient = new Color(0x20, 0x08, 0x30, 110);
        s.heatGlow      = new Color(0xFF, 0x00, 0xFF, 80);
        s.viscosity     = 0.945f;
        s.heatStrength  = 0.042f;
        s.jitter        = 0.22f;
        s.blobCount     = 9;
        return s;
    }

    /** Sunset — warm pink / golden amber. */
    public static FLavaLampStyler sunset() {
        FLavaLampStyler s = new FLavaLampStyler();
        s.liquidTop     = new Color(0xFF, 0x6B, 0x9D, 220);
        s.liquidBottom  = new Color(0xFF, 0xAA, 0x33, 230);
        s.liquidAmbient = new Color(0x30, 0x15, 0x10, 100);
        s.heatGlow      = new Color(0xFF, 0x99, 0x44, 70);
        s.viscosity     = 0.965f;
        s.heatStrength  = 0.030f;
        s.blobCount     = 7;
        return s;
    }
}
