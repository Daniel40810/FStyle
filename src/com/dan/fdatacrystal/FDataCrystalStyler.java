package com.dan.fdatacrystal;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FDataCrystal}. Setzt Palette, Boden, Ambient,
 * Glanz-Bandbreite und Hover-Verstärkung in einem Aufruf ({@link #apply(FDataCrystal)}) und hält
 * die Komponente selbst schlank.
 *
 * <p>JavaBean-tauglich (no-arg Konstruktor + Properties). Statische Presets für gängige Looks.
 * Der Styler mutiert keine Models und startet keine Timer — er setzt nur Properties (deren Setter
 * das nötige Repaint auslösen).</p>
 */
public final class FDataCrystalStyler {

    private FCrystalPalette palette = FCrystalPalette.LABORATORY;
    private Color groundColor = new Color(0x141B24);
    private float ambientIntensity = 0.55f;
    private float minShininess = 12f;     // Glanz bei gloss=0
    private float maxShininess = 160f;    // Glanz bei gloss=1
    private float hoverSpecularBoost = 1.8f; // Faktor auf specularK bei voll gehovertem Kristall
    private int gemSides = 8;
    private boolean showGround = true;

    public FDataCrystalStyler() {
    }

    /** Überträgt alle Preset-Werte auf eine Komponenten-Instanz. */
    public void apply(FDataCrystal c) {
        c.setPalette(palette);
        c.setGroundColor(groundColor);
        c.setAmbientIntensity(ambientIntensity);
        c.setMinShininess(minShininess);
        c.setMaxShininess(maxShininess);
        c.setHoverSpecularBoost(hoverSpecularBoost);
        c.setGemSides(gemSides);
        c.setShowGround(showGround);
    }

    // ---- statische Presets -------------------------------------------

    /** Signatur-Look: Türkis→Wein-Palette, dunkler Laborboden, kräftiger Hover-Glanz. */
    public static FDataCrystalStyler laboratory() {
        return new FDataCrystalStyler();
    }

    /** Kühle Edelsteine auf mitternachtsblauem Boden. */
    public static FDataCrystalStyler cool() {
        FDataCrystalStyler s = new FDataCrystalStyler();
        s.palette = FCrystalPalette.COOL;
        s.groundColor = new Color(0x0E1730);
        return s;
    }

    /** Warme Edelsteine auf tiefbraunem Boden, sehr hoher Glanz. */
    public static FDataCrystalStyler warm() {
        FDataCrystalStyler s = new FDataCrystalStyler();
        s.palette = FCrystalPalette.WARM;
        s.groundColor = new Color(0x1E1410);
        s.maxShininess = 200f;
        return s;
    }

    // ---- Bean-Properties ---------------------------------------------

    public FCrystalPalette getPalette() { return palette; }
    public void setPalette(FCrystalPalette palette) { this.palette = palette; }

    public Color getGroundColor() { return groundColor; }
    public void setGroundColor(Color groundColor) { this.groundColor = groundColor; }

    public float getAmbientIntensity() { return ambientIntensity; }
    public void setAmbientIntensity(float ambientIntensity) { this.ambientIntensity = ambientIntensity; }

    public float getMinShininess() { return minShininess; }
    public void setMinShininess(float minShininess) { this.minShininess = minShininess; }

    public float getMaxShininess() { return maxShininess; }
    public void setMaxShininess(float maxShininess) { this.maxShininess = maxShininess; }

    public float getHoverSpecularBoost() { return hoverSpecularBoost; }
    public void setHoverSpecularBoost(float hoverSpecularBoost) { this.hoverSpecularBoost = hoverSpecularBoost; }

    public int getGemSides() { return gemSides; }
    public void setGemSides(int gemSides) { this.gemSides = gemSides; }

    public boolean isShowGround() { return showGround; }
    public void setShowGround(boolean showGround) { this.showGround = showGround; }
}
