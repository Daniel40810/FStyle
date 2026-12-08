package com.dan.rayphong.grass;

import java.awt.Color;

/**
 * <b>GrassType</b> — definiert die visuellen und physikalischen Eigenschaften
 * eines Grashalm-Typs.
 *
 * <ul>
 *   <li>{@link #MEADOW}  — Wiesengas:  kurz, weich, sattgrün</li>
 *   <li>{@link #WHEAT}   — Weizengras: mittelgroß, steif, gold-gelb</li>
 *   <li>{@link #REED}    — Schilf:     hoch, halbsteif, olivgrün</li>
 *   <li>{@link #JUNGLE}  — Dschungel:  hoch, sehr flexibel, dunkelgrün</li>
 *   <li>{@link #SAVANNA} — Savannengras: hoch, ziemlich steif, sonnenverbranntes Gold</li>
 * </ul>
 *
 * @author com.dan
 */
public enum GrassType {

    // ---------- Typ (Höhe, Basisbreite, Steifheit, Wurzelfarbe, Spitzefarbe) ---

    MEADOW (0.65f, 0.055f, 0.50f,
            new Color(0x22, 0x62, 0x14), new Color(0x56, 0x9A, 0x22)),

    WHEAT  (1.10f, 0.038f, 0.74f,
            new Color(0x80, 0x68, 0x18), new Color(0xCC, 0xA8, 0x28)),

    REED   (1.90f, 0.046f, 0.68f,
            new Color(0x30, 0x52, 0x22), new Color(0x78, 0x94, 0x3A)),

    JUNGLE (1.35f, 0.085f, 0.28f,
            new Color(0x10, 0x48, 0x10), new Color(0x22, 0x88, 0x22)),

    /**
     * Savannengras — hoch, von der Sonne ausgeblichen. Etwas steifer als
     * Wiesengras (trockene Halme biegen sich weniger weich), aber flexibler
     * als Weizen, da es dünner und höher w&auml;chst. Wurzel bleibt gr&uuml;nlich-
     * braun (Bodenn&auml;he speichert noch etwas Feuchte), die Spitze verblasst
     * zu blassem Stroh.
     */
    SAVANNA(1.25f, 0.042f, 0.62f,
            new Color(0x74, 0x5C, 0x1C), new Color(0xE0, 0xC8, 0x70));

    // ---- Felder ----------------------------------------------------------------

    /** Halm-Höhe in Welteinheiten. */
    public final float height;

    /** Halbe Basisbreite in Welteinheiten (wird mit {@code heightScale} skaliert). */
    public final float baseWidth;

    /**
     * Steifheit (0 = sehr flexibel, 1 = starr).
     * Flexibility = 1 − stiffness.
     */
    public final float stiffness;

    /** Farbe an der Halmbasis (Wurzel). */
    public final Color colorBase;

    /** Farbe an der Halmspitze. */
    public final Color colorTip;

    // ---- Konstruktor -----------------------------------------------------------

    GrassType(float height, float baseWidth, float stiffness,
              Color colorBase, Color colorTip) {
        this.height    = height;
        this.baseWidth = baseWidth;
        this.stiffness = stiffness;
        this.colorBase = colorBase;
        this.colorTip  = colorTip;
    }
}
