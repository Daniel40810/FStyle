package com.dan.f3deditor;

/** Darstellungsmodus des {@link F3DEditor}-Canvas. */
public enum F3DRenderMode {
    /** Nur Punkte, kein Mesh (auch wenn eines vorhanden ist). */
    POINTS,
    /** Mesh als Kantenmodell (keine Fuellung). */
    WIREFRAME,
    /** Mesh flaechig gefuellt mit einfachem Flat-Shading. */
    SOLID
}
