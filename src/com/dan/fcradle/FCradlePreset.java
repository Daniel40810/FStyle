package com.dan.fcradle;

import java.awt.Color;

/**
 * Komplette Farbpaletten für {@link FNewtonCradle}.
 * <p>
 * Jedes Preset liefert die Kugelfarben (zyklisch über die Kugeln verteilt),
 * die Faden- und Gestellfarben sowie die Farbe des Aufprall-Blitzes.
 * Als Enum direkt NetBeans-Palette-tauglich (Dropdown im Property-Sheet).
 *
 * @author com.dan
 */
public enum FCradlePreset {

    /** Standard: Türkis/Weinrot-Glaskugeln im Laboratory-Dark-Look. */
    LABORATORY_DARK("Labor Dark",
            new Color[]{
                new Color(0x00, 0xB5, 0xAD),
                new Color(0x2A, 0x9D, 0xB8),
                new Color(0x8B, 0x00, 0x24),
                new Color(0x2A, 0x9D, 0xB8),
                new Color(0x00, 0xB5, 0xAD)
            },
            new Color(160, 210, 245, 180),      // Faden
            new Color(0x24, 0x2E, 0x3C),        // Gestell hell
            new Color(0x11, 0x16, 0x1E),        // Gestell dunkel
            new Color(0x9F, 0xF6, 0xFF)),       // Aufprall-Blitz

    /** Klassisches Schreibtisch-Spielzeug: polierte Stahlkugeln. */
    CHROME("Chrom",
            new Color[]{
                new Color(0xC8, 0xD2, 0xDC),
                new Color(0xB4, 0xC0, 0xCC),
                new Color(0xD4, 0xDE, 0xE8),
                new Color(0xB4, 0xC0, 0xCC),
                new Color(0xC8, 0xD2, 0xDC)
            },
            new Color(190, 200, 215, 190),
            new Color(0x3A, 0x42, 0x4E),
            new Color(0x1C, 0x21, 0x29),
            new Color(0xFF, 0xFF, 0xFF)),

    /** Neon-Cyberpunk: Magenta/Cyan mit grellem Aufprall. */
    NEON_CYBERPUNK("Neon-Cyberpunk",
            new Color[]{
                new Color(0xFF, 0x2B, 0xD6),
                new Color(0x16, 0xF2, 0xE6),
                new Color(0xB4, 0x00, 0xFF),
                new Color(0x16, 0xF2, 0xE6),
                new Color(0xFF, 0x2B, 0xD6)
            },
            new Color(255, 140, 240, 170),
            new Color(0x2E, 0x10, 0x40),
            new Color(0x14, 0x04, 0x1E),
            new Color(0xFF, 0xE0, 0xFF)),

    /** Warmes Gold/Bernstein — schwere, edle Kugeln. */
    SOLAR_BRASS("Messing",
            new Color[]{
                new Color(0xE8, 0xA8, 0x3C),
                new Color(0xD4, 0x8A, 0x24),
                new Color(0xFF, 0xC8, 0x5A),
                new Color(0xD4, 0x8A, 0x24),
                new Color(0xE8, 0xA8, 0x3C)
            },
            new Color(225, 190, 130, 180),
            new Color(0x3A, 0x2A, 0x18),
            new Color(0x1A, 0x12, 0x0A),
            new Color(0xFF, 0xF0, 0xC0)),

    /** Tiefsee: kühle Blau-/Türkistöne, ruhige Anmutung. */
    DEEP_OCEAN("Tiefsee",
            new Color[]{
                new Color(0x1E, 0x88, 0xD9),
                new Color(0x0E, 0x5C, 0xA0),
                new Color(0x3F, 0xC1, 0xD9),
                new Color(0x0E, 0x5C, 0xA0),
                new Color(0x1E, 0x88, 0xD9)
            },
            new Color(150, 200, 230, 175),
            new Color(0x14, 0x28, 0x38),
            new Color(0x08, 0x12, 0x1C),
            new Color(0xD8, 0xF6, 0xFF));

    private final String  displayName;
    private final Color[] ballColors;
    private final Color   stringColor;
    private final Color   rigColorTop;
    private final Color   rigColorBottom;
    private final Color   impactColor;

    FCradlePreset(String displayName, Color[] ballColors, Color stringColor,
                  Color rigColorTop, Color rigColorBottom, Color impactColor) {
        this.displayName    = displayName;
        this.ballColors     = ballColors;
        this.stringColor    = stringColor;
        this.rigColorTop    = rigColorTop;
        this.rigColorBottom = rigColorBottom;
        this.impactColor    = impactColor;
    }

    public String  getDisplayName()    { return displayName; }
    public Color[] getBallColors()     { return ballColors.clone(); }
    public Color   getStringColor()    { return stringColor; }
    public Color   getRigColorTop()    { return rigColorTop; }
    public Color   getRigColorBottom() { return rigColorBottom; }
    public Color   getImpactColor()    { return impactColor; }

    /**
     * Kugelfarbe für einen Index. Bei mehr Kugeln als Palettenfarben wird
     * gespiegelt-zyklisch fortgesetzt, damit die Reihe symmetrisch bleibt.
     */
    public Color getBallColor(int index, int total) {
        if (ballColors.length == 0) return Color.GRAY;
        if (total <= ballColors.length) {
            // Palette symmetrisch auf die vorhandenen Kugeln abbilden
            int mid = ballColors.length / 2;
            int off = (ballColors.length - total) / 2;
            int i = Math.max(0, Math.min(ballColors.length - 1, index + off));
            if (total == 1) i = mid;
            return ballColors[i];
        }
        return ballColors[index % ballColors.length];
    }

    @Override
    public String toString() { return displayName; }   // Combo-tauglich
}
