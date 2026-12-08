package com.dan.fhelixinput;

import java.awt.Color;

/**
 * Preset-Styler für FHelixInput.
 */
public final class FHelixInputStyler {

    public Color strandA        = new Color(0x00, 0xB5, 0xAD);
    public Color strandB        = new Color(0x8B, 0x00, 0x24);
    public Color bondCompleted  = new Color(0x00, 0xCC, 0x66);
    public double helixRadius   = 180;
    public double verticalSpacing = 85;
    public double twistPerField = Math.PI * 0.38;
    public double autoRotate    = 0.003;

    public void apply(FHelixInput helix) {
        helix.setStrandColorA(strandA);
        helix.setStrandColorB(strandB);
        helix.setBondCompleted(bondCompleted);
        helix.setHelixRadius(helixRadius);
        helix.setVerticalSpacing(verticalSpacing);
        helix.setTwistPerField(twistPerField);
        helix.setAutoRotateSpeed(autoRotate);
    }

    public static FHelixInputStyler laboratory() {
        return new FHelixInputStyler();
    }

    public static FHelixInputStyler cyberpunk() {
        FHelixInputStyler s = new FHelixInputStyler();
        s.strandA       = new Color(0xFF, 0x2B, 0xD6);
        s.strandB       = new Color(0x16, 0xF2, 0xE6);
        s.bondCompleted = new Color(0x16, 0xF2, 0xE6);
        s.twistPerField = Math.PI * 0.45;
        s.autoRotate    = 0.005;
        return s;
    }

    public static FHelixInputStyler midnight() {
        FHelixInputStyler s = new FHelixInputStyler();
        s.strandA       = new Color(0x1E, 0x7A, 0xFF);
        s.strandB       = new Color(0xFF, 0x6B, 0x00);
        s.bondCompleted = new Color(0x00, 0xDD, 0x77);
        return s;
    }

    public static FHelixInputStyler tight() {
        FHelixInputStyler s = new FHelixInputStyler();
        s.helixRadius = 140;
        s.verticalSpacing = 70;
        s.twistPerField = Math.PI * 0.5;
        return s;
    }

    public static FHelixInputStyler wide() {
        FHelixInputStyler s = new FHelixInputStyler();
        s.helixRadius = 240;
        s.verticalSpacing = 100;
        s.twistPerField = Math.PI * 0.3;
        s.autoRotate = 0.002;
        return s;
    }
}
