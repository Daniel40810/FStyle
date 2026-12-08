package com.dan.fphongscatter3d;

/**
 * Render-Qualitätsstufen des {@link FPhongScatter3D}. Steuert die Kugel-Tessellierung und die
 * Auflösung der Shadow Map — die beiden Stellschrauben, die über Optik <i>und</i> Frame-Zeit
 * entscheiden.
 *
 * <p>Faustwerte (Dreiecke pro Kugel): DRAFT ~112, LOW ~192, MEDIUM ~520, HIGH ~1300. Bei 500
 * Punkten sind das 56k / 96k / 260k / 650k Dreiecke <i>pro Frame</i> — plus Shadow-Pass. DRAFT und
 * LOW sind für interaktives Orbiten gedacht, HIGH für Standbilder und Export.</p>
 *
 * @author com.dan
 */
public enum FScatterQuality {

    /** Sehr schnell, sichtbar facettiert. Automatischer Fallback beim Ziehen. */
    DRAFT(6, 10, 384),

    /** Guter Kompromiss für interaktive Nutzung. */
    LOW(8, 12, 512),

    /** Standard: glatte Kugeln, weiche Schattenkanten. */
    MEDIUM(14, 20, 1024),

    /** Für Standbilder und Screenshots. */
    HIGH(22, 32, 2048);

    private final int stacks;
    private final int slices;
    private final int shadowMapSize;

    FScatterQuality(int stacks, int slices, int shadowMapSize) {
        this.stacks = stacks;
        this.slices = slices;
        this.shadowMapSize = shadowMapSize;
    }

    /** Breitenkreise der Kugel-Tessellierung. */
    public int getStacks() {
        return stacks;
    }

    /** Längenkreise der Kugel-Tessellierung. */
    public int getSlices() {
        return slices;
    }

    /** Kantenlänge der quadratischen Shadow Map in Texeln. */
    public int getShadowMapSize() {
        return shadowMapSize;
    }

    /** Nächstniedrigere Stufe — für den automatischen Fallback während Maus-Orbit. */
    public FScatterQuality lower() {
        switch (this) {
            case HIGH:
                return LOW;
            case MEDIUM:
                return DRAFT;
            case LOW:
                return DRAFT;
            case DRAFT:
            default:
                return DRAFT;
        }
    }
}
