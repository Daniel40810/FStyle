package com.dan.fbubblechamber;

/**
 * Anordnungs-Modus für die Gravitationsattraktoren im {@link FBubbleChamber}.
 *
 * <ul>
 *   <li>{@code FREE}    – ein Attraktor in der Mitte, alle Blasen dort gesammelt</li>
 *   <li>{@code CLUSTER} – ein Attraktor pro Kategorie, kreisförmig verteilt</li>
 *   <li>{@code GRID}    – Attraktoren auf einem regulären Gitter</li>
 *   <li>{@code RING}    – Attraktoren auf einem Kreis (wie Planeten)</li>
 * </ul>
 */
public enum FBubbleLayout {

    /** Alle Blasen sammeln sich locker in der Mitte. */
    FREE("Frei"),

    /** Blasen gleicher Kategorie klumpen zusammen (Attraktor pro Kategorie). */
    CLUSTER("Cluster"),

    /** Attraktoren auf einem regulären Kreis-Ring. */
    RING("Ring"),

    /** Attraktoren auf einem Gitter. */
    GRID("Raster");

    private final String displayName;

    FBubbleLayout(String name) { this.displayName = name; }

    public String getDisplayName() { return displayName; }

    @Override public String toString() { return displayName; }
}
