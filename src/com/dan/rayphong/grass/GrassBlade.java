package com.dan.rayphong.grass;

/**
 * <b>GrassBlade</b> — unveränderliche Datenhaltung für einen einzelnen Grashalm.
 *
 * <p>Enthält die Weltposition der Basis, die Ausrichtung, einen individuellen
 * Wind-Phasenversatz und einen Skalierungsfaktor für Höhe und Breite.
 * Der {@link GrassFactory} erzeugt Blades; der {@link GrassAnimator} liest sie.</p>
 *
 * @author com.dan
 */
public final class GrassBlade {

    /** Weltkoordinaten der Halmbasis (Y = Terrain-Höhe). */
    public final float x, y, z;

    /** Rotationswinkel um die Y-Achse (Radiant). */
    public final float angle;

    /** Individueller Wind-Phasenversatz (Radiant) für räumliche Windvariation. */
    public final float phaseOffset;

    /**
     * Höhen- und Breitenskalierung (typisch 0.72 – 1.28).
     * Sorgt für organisch wirkende Größenunterschiede im Bestand.
     */
    public final float heightScale;

    /** Grastyp dieses Halms. */
    public final GrassType type;

    // ---------------------------------------------------------------- Konstruktor

    public GrassBlade(float x, float y, float z,
                      float angle, float phaseOffset, float heightScale,
                      GrassType type) {
        this.x           = x;
        this.y           = y;
        this.z           = z;
        this.angle       = angle;
        this.phaseOffset = phaseOffset;
        this.heightScale = heightScale;
        this.type        = type;
    }
}
