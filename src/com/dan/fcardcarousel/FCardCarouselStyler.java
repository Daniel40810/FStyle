package com.dan.fcardcarousel;

import java.awt.Color;

/**
 * Preset-Styler für FCardCarousel.
 */
public final class FCardCarouselStyler {

    public Color primaryColor    = new Color(0x00, 0xB5, 0xAD);
    public Color accentColor     = new Color(0x8B, 0x00, 0x24);
    public Color completedColor  = new Color(0x00, 0xCC, 0x66);
    public int   cardWidth       = 320;
    public int   cardHeight      = 210;
    public int   cardArc         = 22;
    public double depthRadius    = 280;
    public double minScale       = 0.45;
    public double tiltFactor     = 0.35;

    public FCardCarouselStyler() { }

    public void apply(FCardCarousel carousel) {
        carousel.setPrimaryColor(primaryColor);
        carousel.setAccentColor(accentColor);
        carousel.setCompletedColor(completedColor);
        carousel.setCardWidth(cardWidth);
        carousel.setCardHeight(cardHeight);
        carousel.setCardArc(cardArc);
        carousel.setDepthRadius(depthRadius);
        carousel.setMinScale(minScale);
        carousel.setTiltFactor(tiltFactor);
    }

    // ---- Presets ----

    public static FCardCarouselStyler laboratory() {
        return new FCardCarouselStyler();
    }

    public static FCardCarouselStyler cyberpunk() {
        FCardCarouselStyler s = new FCardCarouselStyler();
        s.primaryColor   = new Color(0xFF, 0x2B, 0xD6);
        s.accentColor    = new Color(0x16, 0xF2, 0xE6);
        s.completedColor = new Color(0x16, 0xF2, 0xE6);
        s.cardArc = 8;
        s.depthRadius = 300;
        return s;
    }

    public static FCardCarouselStyler midnight() {
        FCardCarouselStyler s = new FCardCarouselStyler();
        s.primaryColor   = new Color(0x1E, 0x7A, 0xFF);
        s.accentColor    = new Color(0xFF, 0x6B, 0x00);
        s.completedColor = new Color(0x00, 0xDD, 0x77);
        s.cardArc = 16;
        return s;
    }

    public static FCardCarouselStyler wide() {
        FCardCarouselStyler s = new FCardCarouselStyler();
        s.cardWidth = 420;
        s.cardHeight = 240;
        s.depthRadius = 350;
        s.minScale = 0.35;
        return s;
    }

    public static FCardCarouselStyler compact() {
        FCardCarouselStyler s = new FCardCarouselStyler();
        s.cardWidth = 260;
        s.cardHeight = 170;
        s.depthRadius = 200;
        s.minScale = 0.5;
        s.tiltFactor = 0.25;
        return s;
    }
}
