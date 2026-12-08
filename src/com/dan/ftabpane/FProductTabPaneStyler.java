package com.dan.ftabpane;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FTabPane}. Setzt Farb-,
 * Geometrie- und Stil-Properties in einem Aufruf; mutiert keine Models und
 * startet keine Timer (Repaint erledigen die Setter der Komponente).
 *
 * @author com.dan
 */
public final class FProductTabPaneStyler {

    public Color accentTop    = new Color(0x00, 0xB5, 0xAD);
    public Color accentBottom = new Color(0x8B, 0x00, 0x24);
    public int   arc          = 14;
    public int   tabHeight    = 38;
    public FTabStyle style     = FTabStyle.FILL;

    public FProductTabPaneStyler() {
    }

    public void apply(FTabPane t) {
        t.setLiquidColorTop(accentTop);
        t.setLiquidColorBottom(accentBottom);
        t.setArc(arc);
        t.setTabHeightF(tabHeight);
        t.setTabStyle(style);
    }

    // ---- benannte Presets ----

    /** Labor-Dark Standard: Türkis→Weinrot, gefüllte Tabs. */
    public static FProductTabPaneStyler laboratoryDark() {
        return new FProductTabPaneStyler();
    }

    /** Mitternachtsblau, nur Outline-Tabs. */
    public static FProductTabPaneStyler midnightBlue() {
        FProductTabPaneStyler s = new FProductTabPaneStyler();
        s.accentTop = new Color(0x2E, 0x7D, 0xFF);
        s.accentBottom = new Color(0x10, 0x1B, 0x3A);
        s.style = FTabStyle.OUTLINE;
        return s;
    }

    /** Neon-Cyberpunk, Glow-Tabs. */
    public static FProductTabPaneStyler neonCyberpunk() {
        FProductTabPaneStyler s = new FProductTabPaneStyler();
        s.accentTop = new Color(0x00, 0xFF, 0xD5);
        s.accentBottom = new Color(0xFF, 0x00, 0x88);
        s.style = FTabStyle.GLOW;
        s.arc = 10;
        return s;
    }
}
