package com.dan.fgravityform;

import java.awt.Color;

/**
 * Preset-Styler für FGravityForm.
 */
public final class FGravityFormStyler {

    public Color primaryColor    = new Color(0x00, 0xB5, 0xAD);
    public Color accentColor     = new Color(0x8B, 0x00, 0x24);
    public Color completedColor  = new Color(0x00, 0xCC, 0x66);
    public int   tileWidth       = 155;
    public int   tileHeight      = 88;
    public int   tileArc         = 16;
    public double gravity        = 0.45;
    public double bounceFactor   = 0.45;

    public FGravityFormStyler() { }

    public void apply(FGravityForm form) {
        form.setPrimaryColor(primaryColor);
        form.setAccentColor(accentColor);
        form.setCompletedColor(completedColor);
        form.setTileWidth(tileWidth);
        form.setTileHeight(tileHeight);
        form.setTileArc(tileArc);
        form.setGravity(gravity);
        form.setBounceFactor(bounceFactor);
    }

    public static FGravityFormStyler laboratory() {
        return new FGravityFormStyler();
    }

    public static FGravityFormStyler cyberpunk() {
        FGravityFormStyler s = new FGravityFormStyler();
        s.primaryColor   = new Color(0xFF, 0x2B, 0xD6);
        s.accentColor    = new Color(0x16, 0xF2, 0xE6);
        s.completedColor = new Color(0x16, 0xF2, 0xE6);
        s.tileArc = 6;
        return s;
    }

    public static FGravityFormStyler midnight() {
        FGravityFormStyler s = new FGravityFormStyler();
        s.primaryColor   = new Color(0x1E, 0x7A, 0xFF);
        s.accentColor    = new Color(0xFF, 0x6B, 0x00);
        s.completedColor = new Color(0x00, 0xDD, 0x77);
        return s;
    }

    public static FGravityFormStyler bouncy() {
        FGravityFormStyler s = new FGravityFormStyler();
        s.gravity = 0.35;
        s.bounceFactor = 0.7;
        return s;
    }

    public static FGravityFormStyler heavy() {
        FGravityFormStyler s = new FGravityFormStyler();
        s.gravity = 0.8;
        s.bounceFactor = 0.2;
        return s;
    }
}
