package com.dan.fbubblechart;

import java.awt.Color;

/**
 * Predefined categories for {@link FGravityBubbleChart} entries.
 * Each category carries a top/bottom liquid gradient pair in the
 * F-Style (ReagenzglasBar / Laboratory Dark) palette.
 * <p>
 * Entries may also use free colors instead of a category — see
 * {@link FBubbleEntry}.
 * </p>
 */
public enum FBubbleCategory {

    TURQUOISE ("Türkis",  new Color(0x00, 0xB5, 0xAD), new Color(0x00, 0x5A, 0x66)),
    WINE      ("Weinrot", new Color(0xC4, 0x1E, 0x4A), new Color(0x60, 0x00, 0x1A)),
    AMBER     ("Amber",   new Color(0xFF, 0xB0, 0x30), new Color(0x8B, 0x50, 0x00)),
    VIOLET    ("Violett", new Color(0x9B, 0x59, 0xF6), new Color(0x3A, 0x10, 0x66)),
    OCEAN     ("Ozean",   new Color(0x2E, 0x9B, 0xFF), new Color(0x00, 0x2A, 0x77)),
    LIME      ("Limette", new Color(0x8B, 0xE8, 0x3E), new Color(0x2A, 0x5A, 0x00)),
    CORAL     ("Koralle", new Color(0xFF, 0x6B, 0x6B), new Color(0x8B, 0x1A, 0x2A)),
    SLATE     ("Schiefer",new Color(0x8A, 0x9B, 0xB0), new Color(0x2A, 0x33, 0x44));

    private final String label;
    private final Color top;
    private final Color bottom;

    FBubbleCategory(String label, Color top, Color bottom) {
        this.label = label;
        this.top = top;
        this.bottom = bottom;
    }

    public String getLabel()  { return label; }
    public Color  getTop()    { return top; }
    public Color  getBottom() { return bottom; }

    @Override
    public String toString() { return label; }

    /** Cycles through the palette by index (for auto-coloring). */
    public static FBubbleCategory byIndex(int i) {
        FBubbleCategory[] v = values();
        return v[((i % v.length) + v.length) % v.length];
    }
}
