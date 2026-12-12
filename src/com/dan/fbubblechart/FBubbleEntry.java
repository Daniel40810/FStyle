package com.dan.fbubblechart;

import java.awt.Color;

/**
 * A single data point in a {@link FGravityBubbleChart}.
 * <p>
 * Immutable value object: label, numeric value (drives bubble size),
 * and either a {@link FBubbleCategory} (preferred) or explicit
 * top/bottom colors for a free gradient.
 * </p>
 */
public final class FBubbleEntry {

    private final String label;
    private final double value;
    private final FBubbleCategory category; // may be null if free colors used
    private final Color freeTop;            // may be null
    private final Color freeBottom;         // may be null
    private final String group;             // may be null: Name der Gruppe bei freien Farben

    /** Entry using a predefined category palette. */
    public FBubbleEntry(String label, double value, FBubbleCategory category) {
        this.label = label;
        this.value = value;
        this.category = category;
        this.freeTop = null;
        this.freeBottom = null;
        this.group = null;
    }

    /** Entry using an explicit free gradient. */
    public FBubbleEntry(String label, double value, Color top, Color bottom) {
        this.label = label;
        this.value = value;
        this.category = null;
        this.freeTop = top;
        this.freeBottom = bottom;
        this.group = null;
    }

    /**
     * Blase mit freien Farben, die einer benannten Gruppe angehört: Blasen
     * derselben Gruppe ziehen sich an, auch wenn ihre Farben sich unterscheiden.
     */
    public FBubbleEntry(String label, double value, Color top, Color bottom, String group) {
        this.label = label;
        this.value = value;
        this.category = null;
        this.freeTop = top;
        this.freeBottom = bottom;
        this.group = group;
    }

    /** Name der Gruppe oder {@code null}. */
    public String getGroup()             { return group; }

    public String getLabel()             { return label; }
    public double getValue()             { return value; }
    public FBubbleCategory getCategory() { return category; }

    /** Resolves the top gradient color (category or free). */
    public Color resolveTop() {
        if (category != null) return category.getTop();
        return freeTop != null ? freeTop : new Color(0x00, 0xB5, 0xAD);
    }

    /** Resolves the bottom gradient color (category or free). */
    public Color resolveBottom() {
        if (category != null) return category.getBottom();
        return freeBottom != null ? freeBottom : new Color(0x60, 0x00, 0x1A);
    }

    /**
     * Grouping key for clustering / attraction. Entries with the same key
     * attract each other. Category name if present, otherwise the top color.
     */
    public Object groupKey() {
        if (group != null) return group;
        return category != null ? (Object) category : (Object) resolveTop().getRGB();
    }

    @Override
    public String toString() {
        return label + " (" + value + ")";
    }
}
