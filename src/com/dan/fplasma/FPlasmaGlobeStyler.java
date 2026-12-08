package com.dan.fplasma;

import java.awt.Color;

/**
 * Styler für {@link FPlasmaGlobe} — kapselt wiederverwendbare Aussehens-Presets.
 * <p>
 * Jedes Preset setzt Farben, Blitz-Parameter und Animations-Verhalten.
 * Die Komponente selbst bleibt schlank; das Aussehen wird extern definiert.
 *
 * @author com.dan
 */
public final class FPlasmaGlobeStyler {

    // ── Konfigurierbare Felder (public, JavaBean-tauglich) ──────────
    public Color boltColorPrimary   = new Color(0x00, 0xB5, 0xAD);
    public Color boltColorSecondary = new Color(0x8B, 0x00, 0x24);
    public Color coreColor          = new Color(0xCC, 0xEE, 0xFF);
    public int   boltCount          = 6;
    public int   branchDepth        = 3;
    public float boltWidth          = 2.2f;
    public float coreRadius         = 0.08f;
    public float glowIntensity      = 1.0f;
    public float attractStrength    = 0.55f;

    public FPlasmaGlobeStyler() { }

    /** Wendet alle Preset-Werte auf die Komponente an. */
    public void apply(FPlasmaGlobe globe) {
        globe.setBoltColorPrimary(boltColorPrimary);
        globe.setBoltColorSecondary(boltColorSecondary);
        globe.setCoreColor(coreColor);
        globe.setBoltCount(boltCount);
        globe.setBranchDepth(branchDepth);
        globe.setBoltWidth(boltWidth);
        globe.setCoreRadius(coreRadius);
        globe.setGlowIntensity(glowIntensity);
        globe.setAttractStrength(attractStrength);
    }

    /** Erzeugt eine gestylte FPlasmaGlobe in einem Schritt. */
    public FPlasmaGlobe build() {
        FPlasmaGlobe g = new FPlasmaGlobe();
        apply(g);
        return g;
    }

    // ── Factory-Presets ─────────────────────────────────────────────

    /** Standard: Türkis/Weinrot, ruhiges Plasma. */
    public static FPlasmaGlobeStyler laboratory() {
        return new FPlasmaGlobeStyler();
    }

    /** Neon-Cyberpunk: Magenta/Cyan, intensiver Glow, mehr Blitze. */
    public static FPlasmaGlobeStyler cyberpunk() {
        FPlasmaGlobeStyler s = new FPlasmaGlobeStyler();
        s.boltColorPrimary   = new Color(0xFF, 0x2B, 0xD6);
        s.boltColorSecondary = new Color(0x16, 0xF2, 0xE6);
        s.coreColor          = new Color(0xFF, 0xDD, 0xFF);
        s.boltCount          = 9;
        s.branchDepth        = 4;
        s.boltWidth          = 2.6f;
        s.glowIntensity      = 1.5f;
        s.attractStrength    = 0.7f;
        return s;
    }

    /** Inferno: Orange/Rot, feuriges Plasma. */
    public static FPlasmaGlobeStyler inferno() {
        FPlasmaGlobeStyler s = new FPlasmaGlobeStyler();
        s.boltColorPrimary   = new Color(0xFF, 0x8C, 0x00);
        s.boltColorSecondary = new Color(0xFF, 0x20, 0x00);
        s.coreColor          = new Color(0xFF, 0xFF, 0xCC);
        s.boltCount          = 7;
        s.branchDepth        = 3;
        s.boltWidth          = 2.8f;
        s.coreRadius         = 0.10f;
        s.glowIntensity      = 1.3f;
        return s;
    }

    /** Geist: Grün/Dunkelgrün, gedämpft, unheimlich. */
    public static FPlasmaGlobeStyler specter() {
        FPlasmaGlobeStyler s = new FPlasmaGlobeStyler();
        s.boltColorPrimary   = new Color(0x39, 0xFF, 0x14);
        s.boltColorSecondary = new Color(0x00, 0x44, 0x00);
        s.coreColor          = new Color(0xCC, 0xFF, 0xCC);
        s.boltCount          = 4;
        s.branchDepth        = 2;
        s.boltWidth          = 1.8f;
        s.coreRadius         = 0.06f;
        s.glowIntensity      = 0.8f;
        s.attractStrength    = 0.4f;
        return s;
    }

    /** Minimal: Wenige dünne Blitze, dezent. Gut als Hintergrund-Deko. */
    public static FPlasmaGlobeStyler minimal() {
        FPlasmaGlobeStyler s = new FPlasmaGlobeStyler();
        s.boltCount     = 3;
        s.branchDepth   = 1;
        s.boltWidth     = 1.4f;
        s.glowIntensity = 0.5f;
        s.coreRadius    = 0.05f;
        return s;
    }
}
