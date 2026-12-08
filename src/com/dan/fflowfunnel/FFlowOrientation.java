package com.dan.fflowfunnel;

/**
 * Fließrichtung des Trichters.
 */
public enum FFlowOrientation {
    /** Partikel fallen von oben nach unten (klassischer Funnel). */
    VERTICAL("Vertikal"),
    /** Partikel fließen von links nach rechts. */
    HORIZONTAL("Horizontal");

    private final String displayName;
    FFlowOrientation(String n) { this.displayName = n; }
    public String getDisplayName() { return displayName; }
    @Override public String toString() { return displayName; }
}
