package com.dan.fdatastream;

/**
 * Darstellungsart einer {@link FLane} innerhalb einer Kapsel.
 *
 * <p>Enum statt {@code int}-Konstanten, damit NetBeans im Property-Sheet
 * automatisch ein Dropdown anbietet.</p>
 *
 * @author com.dan
 */
public enum FLaneType {

    /** Reiner Text (Standard). Werte über {@code toString()}. */
    TEXT("Text"),

    /** Rechtsbündige Zahl, formatiert über {@link FLane#getNumberFormat()}. */
    NUMBER("Zahl"),

    /**
     * Flüssigkeits-Säule mit Wellenlinie: der Wert wird zwischen
     * {@link FLane#getMinValue()} und {@link FLane#getMaxValue()} normiert und
     * steigt bei Änderung animiert auf den neuen Stand.
     */
    LIQUID_BAR("Liquid-Säule"),

    /**
     * Miniatur-Verlaufskurve. Akzeptiert {@code double[]}, {@code float[]},
     * {@code int[]}, {@code List&lt;Number&gt;} oder einen String mit
     * kommaseparierten Zahlen.
     */
    SPARKLINE("Sparkline"),

    /**
     * Status-Pille. Akzeptiert {@link com.dan.fbadge.FBadgeStatus},
     * {@code Boolean}, {@code Enum} oder Text.
     */
    BADGE("Badge"),

    /** Gemaltes Glyph. Akzeptiert {@link com.dan.ficons.FIcon}. */
    ICON("Icon");

    private final String displayName;

    FLaneType(String displayName) { this.displayName = displayName; }

    public String getDisplayName() { return displayName; }

    @Override public String toString() { return displayName; }
}
