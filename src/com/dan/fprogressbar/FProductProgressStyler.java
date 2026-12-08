package com.dan.fprogressbar;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FProgressBar}. Setzt in einem
 * Aufruf Liquid-Farben, Eckenradius, Overshoot und Glow. Mutiert kein Model und
 * startet keine Timer &mdash; ruft nur die F-Property-Setter der Komponente.
 */
public final class FProductProgressStyler {

    public Color accentTop      = new Color(0x00, 0xB5, 0xAD);
    public Color accentBottom   = new Color(0x8B, 0x00, 0x24);
    public int   arc            = -1;     // -1 = volle Kapsel
    public double overshoot     = 0.10;
    public boolean glow         = true;
    public boolean showLabel    = true;

    public FProductProgressStyler() {
    }

    public void apply(FProgressBar bar) {
        bar.setLiquidColorTop(accentTop);
        bar.setLiquidColorBottom(accentBottom);
        bar.setArc(arc);
        bar.setOvershootFactor(overshoot);
        bar.setGlow(glow);
        bar.setShowLabel(showLabel);
    }

    public static FProductProgressStyler primary() {
        return new FProductProgressStyler();
    }

    public static FProductProgressStyler success() {
        FProductProgressStyler s = new FProductProgressStyler();
        s.accentTop = FProgressVariant.SUCCESS.getTop();
        s.accentBottom = FProgressVariant.SUCCESS.getBottom();
        return s;
    }

    public static FProductProgressStyler danger() {
        FProductProgressStyler s = new FProductProgressStyler();
        s.accentTop = FProgressVariant.DANGER.getTop();
        s.accentBottom = FProgressVariant.DANGER.getBottom();
        return s;
    }
}
