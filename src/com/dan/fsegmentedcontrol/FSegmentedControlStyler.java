package com.dan.fsegmentedcontrol;

import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FSegmentedControl}. Setzt
 * in einem Aufruf alle relevanten F-Properties; mutiert kein Model, startet
 * keine Timer und ruft selbst kein {@code repaint()} (das erledigen die
 * Setter der Komponente).
 */
public final class FSegmentedControlStyler {

    public Color selectedColor = new Color(0x00, 0xB5, 0xAD);   // Türkis
    public Color unselectedColor = new Color(0x90, 0x90, 0x90); // Grau
    public Color glowColor = FTheme.getInstance().getPrimary();
    public int borderRadius = 12;
    public int segmentHeight = 32;
    public boolean animated = true;

    public FSegmentedControlStyler() {
    }

    /** Wendet dieses Preset auf {@code control} an. */
    public void apply(FSegmentedControl control) {
        control.setSelectedColor(selectedColor);
        control.setUnselectedColor(unselectedColor);
        control.setGlowColor(glowColor);
        control.setBorderRadius(borderRadius);
        control.setSegmentHeight(segmentHeight);
        control.setAnimated(animated);
    }

    /** Standard-Erscheinungsbild (Laboratory-Dark-Palette aus {@link FTheme}). */
    public static FSegmentedControlStyler laboratory() {
        return new FSegmentedControlStyler();
    }

    /** Engere Bauform fuer Toolbars. */
    public static FSegmentedControlStyler compact() {
        FSegmentedControlStyler s = new FSegmentedControlStyler();
        s.borderRadius = 8;
        s.segmentHeight = 24;
        return s;
    }

    /** Grosszuegigere Bauform fuer Dialoge/Touch-Oberflaechen. */
    public static FSegmentedControlStyler spacious() {
        FSegmentedControlStyler s = new FSegmentedControlStyler();
        s.borderRadius = 16;
        s.segmentHeight = 40;
        return s;
    }
}
