package com.dan.faurora;

import java.awt.Color;

/**
 * Komplette Farbpaletten für {@link FAurora}.
 * <p>
 * Jedes Preset definiert die Farben der Lichtvorhänge sowie den
 * Himmels-Hintergrundverlauf (oben → unten) und die Sternfarbe.
 * Als Enum direkt NetBeans-Palette-tauglich (Dropdown im Property-Sheet).
 *
 * @author com.dan
 */
public enum FAuroraPreset {

    /** Standard: Türkis/Weinrot auf tiefem Labor-Dunkel (F-Style-Identität). */
    LABORATORY_DARK("Labor Dark",
            new Color(0x12, 0x14, 0x1E),          // sky top
            new Color(0x1A, 0x2A, 0x38),          // sky horizon
            new Color[]{
                new Color(0x00, 0xB5, 0xAD),      // Türkis
                new Color(0x00, 0xE5, 0xC0),      // Helltürkis
                new Color(0x8B, 0x00, 0x24),      // Weinrot
                new Color(0x4A, 0x90, 0xD9)       // Kühles Blau
            },
            new Color(0xEA, 0xFB, 0xFF)),

    /** Klassisches Polarlicht: Grün/Violett über Mitternachtsblau. */
    POLAR_NIGHT("Polarnacht",
            new Color(0x03, 0x08, 0x1A),
            new Color(0x0A, 0x18, 0x30),
            new Color[]{
                new Color(0x2B, 0xFF, 0x88),      // Aurora-Grün
                new Color(0x6E, 0xFF, 0xB0),      // Helles Grün
                new Color(0x9B, 0x5D, 0xE5),      // Violett
                new Color(0x38, 0xC0, 0xFF)       // Eisblau
            },
            new Color(0xFF, 0xFF, 0xFF)),

    /** Neon-Cyberpunk: Magenta/Cyan, grelle Vorhänge. */
    NEON_CYBERPUNK("Neon-Cyberpunk",
            new Color(0x0C, 0x02, 0x18),
            new Color(0x24, 0x06, 0x38),
            new Color[]{
                new Color(0xFF, 0x2B, 0xD6),      // Magenta
                new Color(0x16, 0xF2, 0xE6),      // Cyan
                new Color(0xB4, 0x00, 0xFF),      // Purpur
                new Color(0xFF, 0x6B, 0xE0)       // Rosa
            },
            new Color(0xFF, 0xE6, 0xFF)),

    /** Sonnenaufgang: warme Rot-/Orangetöne über dunkelblauem Rest der Nacht. */
    SOLAR_DAWN("Sonnenaufgang",
            new Color(0x1A, 0x0A, 0x1E),
            new Color(0x5A, 0x1E, 0x2A),
            new Color[]{
                new Color(0xFF, 0x8C, 0x00),      // Orange
                new Color(0xFF, 0xD1, 0x4A),      // Gold
                new Color(0xFF, 0x3B, 0x5C),      // Korallrot
                new Color(0xFF, 0xA6, 0x6B)       // Pfirsich
            },
            new Color(0xFF, 0xF3, 0xD6)),

    /** Geisterhaft: kühles Grün-Weiß, unheimlich fahl. */
    SPECTER("Geist",
            new Color(0x05, 0x0A, 0x08),
            new Color(0x0E, 0x1C, 0x16),
            new Color[]{
                new Color(0x39, 0xFF, 0x14),      // Giftgrün
                new Color(0xCC, 0xFF, 0xCC),      // Fahlweiß-Grün
                new Color(0x00, 0x88, 0x66),      // Tiefgrün
                new Color(0xA0, 0xFF, 0xD0)       // Mintschimmer
            },
            new Color(0xE0, 0xFF, 0xE8));

    private final String displayName;
    private final Color skyTop;
    private final Color skyHorizon;
    private final Color[] bandColors;
    private final Color starColor;

    FAuroraPreset(String displayName, Color skyTop, Color skyHorizon,
                  Color[] bandColors, Color starColor) {
        this.displayName = displayName;
        this.skyTop = skyTop;
        this.skyHorizon = skyHorizon;
        this.bandColors = bandColors;
        this.starColor = starColor;
    }

    public String getDisplayName()  { return displayName; }
    public Color   getSkyTop()      { return skyTop; }
    public Color   getSkyHorizon()  { return skyHorizon; }
    public Color[] getBandColors()  { return bandColors.clone(); }
    public Color   getStarColor()   { return starColor; }

    /** Farbe für Band-Index (zyklisch, falls mehr Bänder als Farben). */
    public Color getBandColor(int index) {
        return bandColors[index % bandColors.length];
    }

    @Override
    public String toString() { return displayName; }   // Combo-tauglich
}
