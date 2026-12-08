package com.dan.fnetworkflow;

/**
 * Straßenklassen wie sie in offenen Geodaten-Plattformen (OGP) für das
 * Straßennetz unterschieden werden. Steuert Standardbreite und
 * Referenz-Geschwindigkeit (Freifluss, ohne Stau) beim Rendering.
 */
public enum FRoadClass {

    AUTOBAHN("Autobahn", 6.0f, 130),
    BUNDESSTRASSE("Bundesstraße", 4.5f, 100),
    LANDSTRASSE("Landstraße", 3.5f, 80),
    KREISSTRASSE("Kreisstraße", 2.5f, 60),
    ORTSSTRASSE("Ortsstraße", 2.0f, 50);

    private final String label;
    private final float baseWidth;
    private final int freeFlowSpeedKmh;

    FRoadClass(String label, float baseWidth, int freeFlowSpeedKmh) {
        this.label = label;
        this.baseWidth = baseWidth;
        this.freeFlowSpeedKmh = freeFlowSpeedKmh;
    }

    public String getLabel() {
        return label;
    }

    public float getBaseWidth() {
        return baseWidth;
    }

    public int getFreeFlowSpeedKmh() {
        return freeFlowSpeedKmh;
    }

    /** Case-insensitive Suche per name(); null wenn unbekannt. */
    public static FRoadClass find(String name) {
        if (name == null) {
            return null;
        }
        for (FRoadClass c : values()) {
            if (c.name().equalsIgnoreCase(name)) {
                return c;
            }
        }
        return null;
    }
}
