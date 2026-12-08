package com.dan.ftogglebutton;

import com.dan.fstyle.FTheme;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-/Groessen-Preset fuer {@link FToggleButton}.
 * Setzt in einem Aufruf alle relevanten F-Properties; mutiert kein Model,
 * startet keine Timer und ruft selbst kein {@code repaint()} (das erledigen
 * die Setter der Komponente).
 */
public final class FToggleButtonStyler {

    public Color onColor = new Color(0x00, 0xB5, 0xAD);   // Türkis
    public Color offColor = new Color(0x8B, 0x00, 0x24);  // Weinrot
    public Color glowColor = FTheme.getInstance().getPrimary();
    public int width = 60;
    public int height = 30;
    public boolean animated = true;

    public FToggleButtonStyler() {
    }

    /** Wendet dieses Preset auf {@code toggle} an. */
    public void apply(FToggleButton toggle) {
        toggle.setOnColor(onColor);
        toggle.setOffColor(offColor);
        toggle.setGlowColor(glowColor);
        toggle.setSwitchWidth(width);
        toggle.setSwitchHeight(height);
        toggle.setAnimated(animated);
    }

    /** Standard-Groesse (Laboratory-Dark-Palette aus {@link FTheme}). */
    public static FToggleButtonStyler laboratory() {
        return new FToggleButtonStyler();
    }

    /** Kleinerer Schalter fuer Toolbars/dichte Formulare. */
    public static FToggleButtonStyler compact() {
        FToggleButtonStyler s = new FToggleButtonStyler();
        s.width = 50;
        s.height = 28;
        return s;
    }

    /** Groesserer Schalter fuer Dialoge/Touch-Oberflaechen. */
    public static FToggleButtonStyler spacious() {
        FToggleButtonStyler s = new FToggleButtonStyler();
        s.width = 70;
        s.height = 36;
        return s;
    }
}
