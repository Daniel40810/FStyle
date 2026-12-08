package com.dan.fcollapsiblepanel;

import java.awt.Color;
import com.dan.fstyle.FTheme;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FCollapsiblePanel}.
 * Mutiert keine Models, startet keine Timer - setzt nur Farb-/Geometrie-
 * Properties in einem Aufruf (siehe f-style-swing Styler-Prinzip).
 */
public final class FCollapsiblePanelStyler {

    public Color headerBackground;
    public Color accentTop;
    public Color accentBottom;
    public int headerHeight = 40;
    public int borderRadius = 16;
    public double riseSpeed = 0.20;
    public double settleSpeed = 0.16;
    public double overshootFactor = 0.10;

    public FCollapsiblePanelStyler() {
    }

    public void apply(FCollapsiblePanel panel) {
        FTheme theme = FTheme.getInstance();
        panel.setHeaderBackground(headerBackground != null ? headerBackground : theme.getSurface());
        panel.setAccentColorTop(accentTop != null ? accentTop : theme.getPrimary());
        panel.setAccentColorBottom(accentBottom != null ? accentBottom : theme.getAccent());
        panel.setHeaderHeight(headerHeight);
        panel.setBorderRadius(borderRadius);
        panel.setRiseSpeed(riseSpeed);
        panel.setSettleSpeed(settleSpeed);
        panel.setOvershootFactor(overshootFactor);
    }

    /** Kompakt: 32px Header, kleiner Radius - fuer Toolbars/Sidebars. */
    public static FCollapsiblePanelStyler compact() {
        FCollapsiblePanelStyler s = new FCollapsiblePanelStyler();
        s.headerHeight = 32;
        s.borderRadius = 10;
        s.riseSpeed = 0.24;
        s.settleSpeed = 0.20;
        return s;
    }

    /** Grosszuegig: 48px Header - fuer Dialoge/Karten. */
    public static FCollapsiblePanelStyler spacious() {
        FCollapsiblePanelStyler s = new FCollapsiblePanelStyler();
        s.headerHeight = 48;
        s.borderRadius = 20;
        s.riseSpeed = 0.16;
        s.settleSpeed = 0.13;
        s.overshootFactor = 0.14;
        return s;
    }

    /** Weinrot-Akzent, groessere Icons - fuer Wizard-/Tour-Schritte. */
    public static FCollapsiblePanelStyler tour() {
        FCollapsiblePanelStyler s = new FCollapsiblePanelStyler();
        FTheme theme = FTheme.getInstance();
        s.headerHeight = 44;
        s.borderRadius = 18;
        s.accentTop = theme.getAccent();
        s.accentBottom = theme.getPrimary();
        s.overshootFactor = 0.16;
        return s;
    }
}
