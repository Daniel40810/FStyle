package com.dan.faquarium;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset fuer {@link FDataAquarium}.
 *
 * <p>Setzt ausschliesslich Farb-, Geometrie- und Flag-Properties. Der Styler mutiert kein
 * Model, startet keine Timer und ruft kein {@code repaint()} — das erledigen die Setter
 * der Komponente selbst.</p>
 */
public final class FDataAquariumStyler {

    public Color waterTopColor = new Color(0x0E2A33);
    public Color waterBottomColor = new Color(0x061218);
    public Color sandColor = new Color(0x9A8B6B);
    public Color glassTint = new Color(0x7FD9D4);

    public float glassOpacity = 0.62f;
    public float glassFresnelPower = 2.6f;
    public float ambientIntensity = 0.32f;

    public boolean showGlass = true;
    public boolean showSand = true;
    public boolean showShadows = true;
    public boolean showCaustics = true;
    public boolean showBubbles = true;
    public boolean showVignette = true;

    public int bubbleCount = 46;
    public float currentStrength = 0.55f;

    public FDataAquariumStyler() {
    }

    public void apply(FDataAquarium aquarium) {
        aquarium.setWaterTopColor(waterTopColor);
        aquarium.setWaterBottomColor(waterBottomColor);
        aquarium.setSandColor(sandColor);
        aquarium.setGlassTint(glassTint);
        aquarium.setGlassOpacity(glassOpacity);
        aquarium.setGlassFresnelPower(glassFresnelPower);
        aquarium.setAmbientIntensity(ambientIntensity);
        aquarium.setShowGlass(showGlass);
        aquarium.setShowSand(showSand);
        aquarium.setShowShadows(showShadows);
        aquarium.setShowCaustics(showCaustics);
        aquarium.setShowBubbles(showBubbles);
        aquarium.setShowVignette(showVignette);
        aquarium.getBubbleSystem().setCount(bubbleCount);
        aquarium.getCurrent().setStrength(currentStrength);
    }

    /** Standard: tiefes, ruhiges Laborbecken mit vollem Effektumfang. */
    public static FDataAquariumStyler laboratory() {
        return new FDataAquariumStyler();
    }

    /** Warmes Riff: helleres Wasser, hellerer Sand, lebhaftere Stroemung. */
    public static FDataAquariumStyler reef() {
        FDataAquariumStyler s = new FDataAquariumStyler();
        s.waterTopColor = new Color(0x14414A);
        s.waterBottomColor = new Color(0x0A2028);
        s.sandColor = new Color(0xC8B48A);
        s.glassTint = new Color(0x9FE8E2);
        s.currentStrength = 0.85f;
        s.bubbleCount = 70;
        return s;
    }

    /**
     * Tiefsee: fast schwarzes Wasser, kaltes Glas, wenige Blasen. Kaustik ist bewusst aus —
     * in der Tiefe erreicht kein Oberflaechenlicht mehr den Grund.
     */
    public static FDataAquariumStyler deepSea() {
        FDataAquariumStyler s = new FDataAquariumStyler();
        s.waterTopColor = new Color(0x081820);
        s.waterBottomColor = new Color(0x02080C);
        s.sandColor = new Color(0x54565C);
        s.glassTint = new Color(0x5FA8C8);
        s.ambientIntensity = 0.18f;
        s.showCaustics = false;
        s.bubbleCount = 22;
        s.currentStrength = 0.3f;
        return s;
    }

    /**
     * Performance-Preset fuer schwache Rechner oder viele gleichzeitige Instanzen:
     * kein Schattenpass, keine Kaustik, keine Blasen, halbtransparentes Glas.
     */
    public static FDataAquariumStyler performance() {
        FDataAquariumStyler s = new FDataAquariumStyler();
        s.showShadows = false;
        s.showCaustics = false;
        s.showBubbles = false;
        s.glassOpacity = 0.35f;
        return s;
    }
}
