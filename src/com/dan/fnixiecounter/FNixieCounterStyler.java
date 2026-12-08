package com.dan.fnixiecounter;

import java.awt.Color;

/**
 * Wiederverwendbare Aussehens-Presets für {@link FNixieCounter} (Glühfarbe,
 * Flicker-Charakter, Übergangsart) &mdash; ein Aufruf statt mehrerer Setter.
 *
 * <p>Mutiert kein Model, startet keine Timer; setzt ausschließlich Farb-/
 * Verhaltens-Properties auf der übergebenen Komponente.</p>
 *
 * @author com.dan
 */
public final class FNixieCounterStyler {

    public Color glowColor = new Color(0xFF, 0x8C, 0x1A);
    public float flickerIntensity = 0.5f;
    public boolean flickerEnabled = true;
    public FNixieTransitionMode transitionMode = FNixieTransitionMode.AUTO;

    public FNixieCounterStyler() {
    }

    public void apply(FNixieCounter c) {
        c.setGlowColor(glowColor);
        c.setFlickerIntensity(flickerIntensity);
        c.setFlickerEnabled(flickerEnabled);
        c.setTransitionMode(transitionMode);
        c.repaint();
    }

    /** Klassisches warmes Neon-Orange (Standard-Look echter Nixie-Röhren). */
    public static FNixieCounterStyler classic() {
        FNixieCounterStyler s = new FNixieCounterStyler();
        s.glowColor = new Color(0xFF, 0x8C, 0x1A);
        s.flickerIntensity = 0.5f;
        return s;
    }

    /** Kühles Cyan-Weiß, ruhiger Flicker &mdash; für nüchterne Dashboards. */
    public static FNixieCounterStyler cold() {
        FNixieCounterStyler s = new FNixieCounterStyler();
        s.glowColor = new Color(0x00, 0xD8, 0xE8);
        s.flickerIntensity = 0.2f;
        return s;
    }

    /** Signalrot mit unruhigem Flicker &mdash; für Warn-/Alarm-Zähler. */
    public static FNixieCounterStyler alert() {
        FNixieCounterStyler s = new FNixieCounterStyler();
        s.glowColor = new Color(0xFF, 0x33, 0x33);
        s.flickerIntensity = 0.85f;
        return s;
    }

    /** Terminal-Grün im Matrix-Stil. */
    public static FNixieCounterStyler matrix() {
        FNixieCounterStyler s = new FNixieCounterStyler();
        s.glowColor = new Color(0x33, 0xFF, 0x66);
        s.flickerIntensity = 0.35f;
        return s;
    }

    /** Ruhiger Zähler ohne Flicker, reines Crossfade &mdash; z.&nbsp;B. für Präsentationen. */
    public static FNixieCounterStyler calm() {
        FNixieCounterStyler s = new FNixieCounterStyler();
        s.glowColor = new Color(0xFF, 0x8C, 0x1A);
        s.flickerEnabled = false;
        s.transitionMode = FNixieTransitionMode.CROSSFADE;
        return s;
    }
}
