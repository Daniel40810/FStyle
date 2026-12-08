package com.dan.fbubbleform;

import java.awt.Color;

/**
 * Preset-Styler für FBubbleForm.
 */
public final class FBubbleFormStyler {

    public Color primaryColor    = new Color(0x00, 0xB5, 0xAD);
    public Color accentColor     = new Color(0x8B, 0x00, 0x24);
    public Color completedColor  = new Color(0x00, 0xCC, 0x66);
    public int   bubbleRadius    = 50;
    public double repulsion      = 800.0;
    public double mouseRepel     = 140.0;

    public FBubbleFormStyler() { }

    public void apply(FBubbleForm form) {
        form.setPrimaryColor(primaryColor);
        form.setAccentColor(accentColor);
        form.setCompletedColor(completedColor);
        form.setBubbleRadius(bubbleRadius);
        form.setRepulsionStrength(repulsion);
        form.setMouseRepelRadius(mouseRepel);
    }

    // ---- Presets ----

    public static FBubbleFormStyler laboratory() {
        return new FBubbleFormStyler();
    }

    public static FBubbleFormStyler cyberpunk() {
        FBubbleFormStyler s = new FBubbleFormStyler();
        s.primaryColor   = new Color(0xFF, 0x2B, 0xD6);
        s.accentColor    = new Color(0x16, 0xF2, 0xE6);
        s.completedColor = new Color(0x16, 0xF2, 0xE6);
        s.bubbleRadius   = 55;
        s.repulsion      = 1000.0;
        return s;
    }

    public static FBubbleFormStyler midnight() {
        FBubbleFormStyler s = new FBubbleFormStyler();
        s.primaryColor   = new Color(0x1E, 0x7A, 0xFF);
        s.accentColor    = new Color(0xFF, 0x6B, 0x00);
        s.completedColor = new Color(0x00, 0xDD, 0x77);
        s.bubbleRadius   = 48;
        return s;
    }

    public static FBubbleFormStyler compact() {
        FBubbleFormStyler s = new FBubbleFormStyler();
        s.bubbleRadius = 38;
        s.repulsion = 500.0;
        s.mouseRepel = 100.0;
        return s;
    }
}
