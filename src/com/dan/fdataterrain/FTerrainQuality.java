package com.dan.fdataterrain;

/**
 * Rendering-Aufwand von {@link FDataTerrain}. Der Software-Rasterizer arbeitet auf der CPU
 * und synchron auf dem EDT — die Stufe steuert daher direkt die Interaktions-Flüssigkeit.
 *
 * <p>Faustregel: {@link #DRAFT} für große Matrizen oder Live-Drag, {@link #BALANCED} als
 * Standard, {@link #HIGH} für Screenshots und Präsentationen.</p>
 */
public enum FTerrainQuality {

    /** Ohne Schattenwurf, ohne Kantenglättung — schnellste Frames. */
    DRAFT(0, 1),

    /** 512er Shadow-Map, kein Supersampling. Standard. */
    BALANCED(512, 1),

    /** 1024er Shadow-Map und 2×2-Supersampling (rendert vierfache Pixelzahl). */
    HIGH(1024, 2);

    /** Kantenlänge der Shadow-Map in Texeln; {@code 0} bedeutet "keine Schatten". */
    public final int shadowMapSize;

    /** Supersampling-Faktor pro Achse ({@code 1} = aus). */
    public final int supersample;

    FTerrainQuality(int shadowMapSize, int supersample) {
        this.shadowMapSize = shadowMapSize;
        this.supersample = supersample;
    }

    /** {@code true}, wenn diese Stufe eine Shadow-Map rendert. */
    public boolean hasShadows() {
        return shadowMapSize > 0;
    }
}
