package com.dan.ftimeline;

import java.awt.Color;

/** Feste Kategorien für Timeline-Ereignisse — je mit türkis/weinrot-verwandtem Verlaufspaar. */
public enum FEventCategory {
    MILESTONE("Meilenstein", new Color(0xFF, 0xC1, 0x07), new Color(0xB8, 0x86, 0x0B)),
    RELEASE("Release", new Color(0x00, 0xD1, 0xC8), new Color(0x00, 0x84, 0x7D)),
    CHANGE("Änderung", new Color(0x5A, 0xA9, 0xFF), new Color(0x1B, 0x5F, 0xA8)),
    ISSUE("Vorfall", new Color(0xE0, 0x4F, 0x6B), new Color(0x8B, 0x00, 0x24)),
    INFO("Info", new Color(0x9F, 0xB2, 0xC7), new Color(0x4B, 0x5C, 0x6E));

    private final String label;
    private final Color top;
    private final Color bottom;

    FEventCategory(String label, Color top, Color bottom) {
        this.label = label;
        this.top = top;
        this.bottom = bottom;
    }

    public String getLabel() { return label; }
    public Color getTop() { return top; }
    public Color getBottom() { return bottom; }
}
