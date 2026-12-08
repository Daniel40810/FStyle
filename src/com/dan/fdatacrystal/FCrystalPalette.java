package com.dan.fdatacrystal;

import java.awt.Color;

/**
 * Feste Farbpaletten für die Kategorie-Färbung der Kristalle. Jede Palette liefert über
 * {@link #colorFor(int)} eine Edelstein-Farbe pro Kategorie-Index (mit Modulo-Umlauf, damit
 * beliebig viele Kategorien immer eine Farbe bekommen).
 *
 * <p>Als Enum JavaBean-/NetBeans-Palette-freundlich (Dropdown im Property-Sheet).</p>
 */
public enum FCrystalPalette {

    /** Laboratory-Dark-Signatur: Türkis → Weinrot, plus kühle/warme Edelsteintöne. */
    LABORATORY(new Color[]{
            new Color(0x00B5AD), // Türkis
            new Color(0x8B0024), // Weinrot
            new Color(0x1E7AFF), // Saphirblau
            new Color(0xF2C14E), // Bernstein
            new Color(0x8E5CD9), // Amethyst
            new Color(0x2ECC71)  // Smaragd
    }),

    /** Kühle Edelsteine: Saphir, Aquamarin, Amethyst, Türkis. */
    COOL(new Color[]{
            new Color(0x1E7AFF),
            new Color(0x00C2C7),
            new Color(0x8E5CD9),
            new Color(0x00B5AD),
            new Color(0x3D5AFE)
    }),

    /** Warme Edelsteine: Rubin, Bernstein, Citrin, Granat. */
    WARM(new Color[]{
            new Color(0xE63946),
            new Color(0xF2C14E),
            new Color(0xFF8C42),
            new Color(0x8B0024),
            new Color(0xD81159)
    }),

    /** Kräftige, gut unterscheidbare Kategoriefarben für viele Reihen. */
    VIVID(new Color[]{
            new Color(0x00B5AD),
            new Color(0xE63946),
            new Color(0x1E7AFF),
            new Color(0xF2C14E),
            new Color(0x8E5CD9),
            new Color(0x2ECC71),
            new Color(0xFF8C42),
            new Color(0xD81159)
    });

    private final Color[] colors;

    FCrystalPalette(Color[] colors) {
        this.colors = colors;
    }

    /** Farbe für einen Kategorie-Index (0-basiert, läuft per Modulo um). */
    public Color colorFor(int category) {
        int n = colors.length;
        int idx = ((category % n) + n) % n;
        return colors[idx];
    }

    /** Anzahl unterscheidbarer Farben in dieser Palette. */
    public int size() {
        return colors.length;
    }
}
