package com.dan.rayphong.moor;

import java.awt.Color;

/**
 * <b>MoorType</b> — Moor-/Heideformationstyp-Enum f&uuml;r den prozeduralen
 * Torfmoor-Generator.
 *
 * <p>Bewusst so nah wie m&ouml;glich an {@link com.dan.rayphong.swamp.SwampType}
 * gehalten — gleiches Feld-Schema (H&ouml;he/Radien/Rauheit/Shape-Enum + zwei
 * Rausch-Oktaven-Stufen + drei Materialfarben + Bedeckungs-/Feuchte-Parameter),
 * da beide Biome organisches, "knorriges" Material &uuml;ber {@link
 * com.dan.rayphong.TerrainFactory#lofted} statt {@link
 * com.dan.rayphong.TerrainFactory#faceted} aufbauen (siehe {@link MoorMesh}).</p>
 *
 * <p>Der Unterschied liegt in der Stimmung, nicht in der Architektur: statt
 * &uuml;ppigem Dschungelgr&uuml;n und Mangroven-Stelzwurzeln herrschen hier
 * gebleichtes Moorholz, Heideb&uuml;sche und Wollgras &uuml;ber dunklem Torf — {@link
 * MoorShader} ersetzt Swamps Moos-Blobs durch klumpige Heideblu&uml;ten-Flecken
 * und Swamps Schlamm-Wasserlinie durch eine Torfriss-Textur (wie {@link
 * com.dan.rayphong.canyon.CanyonShader}, nur als Fu&szlig;zone statt als
 * Sedimentb&auml;nder), plus einen sanften Reif-/Taurand nahe der Spitze, den
 * Swamp nicht hat.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>PEAT_HUMMOCK</b> — niedriger, runder Torfh&uuml;gel, dicht bemoost</li>
 *   <li><b>BOG_STUMP</b> — gebleichter, im Torf konservierter Baumstumpf</li>
 *   <li><b>COTTONGRASS_TUSSOCK</b> — hoher Grasbulten mit wei&szlig;em Wollgras-Schopf</li>
 *   <li><b>HEATHER_MOUND</b> — dichter, runder Heidebusch</li>
 *   <li><b>PEAT_HAG</b> — erodierte, &uuml;berh&auml;ngende Torfs&auml;ule</li>
 *   <li><b>BOG_OAK_ROOT</b> — uraltes, schwarzes Mooreichen-Wurzelgeflecht</li>
 * </ul>
 *
 * @author com.dan
 */
public enum MoorType {

    /**
     * Torfh&uuml;gel — niedrig, rund, dicht mit Moos/Heide bewachsen.
     */
    PEAT_HUMMOCK(
            1.6f, 3.2f, 0.10f, 0.15f,
            MoorShape.HUMMOCK, 3, 3,
            new Color(0x3A, 0x30, 0x22),   // Torf: dunkles Schwarzbraun
            new Color(0x8C, 0x4C, 0x74),   // Heide: gedecktes Magenta-Violett
            new Color(0x14, 0x12, 0x0C),   // Moorwasser: fast schwarz
            0.65f, 0.30f, 0.14f,
            0.18f, 0.66f, 0.10f, 10f),

    /**
     * Moorleiche-Stumpf — gebleicht, splittrig, kaum Bewuchs.
     */
    BOG_STUMP(
            6.5f, 1.3f, 0.45f, 0.32f,
            MoorShape.STUMP, 5, 5,
            new Color(0x8C, 0x84, 0x74),   // "Rinde": gebleichtes Grau
            new Color(0x5C, 0x64, 0x48),   // Heide/Flechte: gedämpftes Graugr&uuml;n
            new Color(0x18, 0x16, 0x10),   // Moorwasser: schwarzbraun
            0.20f, 0.20f, 0.22f,
            0.20f, 0.62f, 0.16f, 18f),

    /**
     * Wollgras-Bulte — hoher, schlanker Grasstiel mit wei&szlig;em Wollgras-Schopf.
     */
    COTTONGRASS_TUSSOCK(
            2.6f, 0.55f, 0.85f, 0.18f,
            MoorShape.TUSSOCK, 3, 4,
            new Color(0x6A, 0x74, 0x3C),   // Gras: verblasstes Gelbgr&uuml;n
            new Color(0xE8, 0xE4, 0xD8),   // Wollgras-Schopf: cremewei&szlig;
            new Color(0x16, 0x14, 0x0E),   // Moorwasser: schwarz
            0.30f, 0.15f, 0.05f,
            0.22f, 0.68f, 0.08f, 8f),

    /**
     * Heidebusch — dicht, rund, kompakt.
     */
    HEATHER_MOUND(
            1.1f, 2.0f, 0.20f, 0.24f,
            MoorShape.MOUND, 4, 5,
            new Color(0x44, 0x38, 0x2A),   // Zweige: dunkles Braun (kaum sichtbar)
            new Color(0x9C, 0x54, 0x80),   // Heide: kr&auml;ftiges Magenta-Violett
            new Color(0x18, 0x16, 0x10),   // Moorwasser: schwarz
            0.90f, 0.15f, 0.08f,
            0.20f, 0.64f, 0.06f, 6f),

    /**
     * Torfhag (&laquo;peat hag&raquo;) — erodierte, &uuml;berh&auml;ngende S&auml;ule.
     */
    PEAT_HAG(
            5.0f, 1.4f, 0.55f, 0.40f,
            MoorShape.HAG, 5, 5,
            new Color(0x2E, 0x26, 0x1A),   // Torf: sehr dunkles Braun
            new Color(0x64, 0x50, 0x30),   // Erosionsschicht: helleres Braun
            new Color(0x10, 0x0E, 0x0A),   // Moorwasser: tiefschwarz
            0.35f, 0.40f, 0.30f,
            0.18f, 0.60f, 0.14f, 14f),

    /**
     * Mooreichen-Wurzel — uralt, schwarz, tief verflochten, niedrig liegend.
     */
    BOG_OAK_ROOT(
            3.2f, 1.6f, 0.60f, 0.28f,
            MoorShape.ROOT_TANGLE, 4, 5,
            new Color(0x1A, 0x15, 0x10),   // "Bog Oak": tiefes Schwarzbraun
            new Color(0x50, 0x58, 0x3C),   // Flechte: mattes Graugr&uuml;n
            new Color(0x12, 0x10, 0x0C),   // Moorwasser: schwarz
            0.25f, 0.45f, 0.18f,
            0.16f, 0.58f, 0.20f, 20f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion. */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final MoorShape moorShape;

    /** Grob-Rausch-Oktaven (H&ouml;ckerform). */
    public final int octaves;

    /** Fein-Rausch-Oktaven (knorrige Detailtextur, siehe {@link MoorMesh}). */
    public final int detailOctaves;

    /** Grundfarbe (Torf/Holz/Grasstiel). */
    public final Color peatColor;

    /** Heide-/Wollgras-/Flechtenfarbe (patchy &uuml;berlagert). */
    public final Color heatherColor;

    /** Moorwasserfarbe (dunkler Fu&szlig;bereich). */
    public final Color waterColor;

    /**
     * Heidebedeckung (0–1). Steuert Fl&auml;chenanteil und Deckkraft der
     * Heide-/Wollgras-Flecken im {@link MoorShader}.
     */
    public final float heatherCoverage;

    /**
     * N&auml;sse (0–1). Erh&ouml;ht Specular-Glanz nahe der Basis (moornasser
     * Torf/Holz).
     */
    public final float wetness;

    /** Anteil der H&ouml;he, der als Moorwasserfarbe erscheint (0–1, von unten). */
    public final float waterFraction;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Moorformation.
     * <ul>
     *   <li>{@code HUMMOCK} — niedriger, runder H&uuml;gel</li>
     *   <li>{@code STUMP} — hoch, splittrig, ohne echte Spitze</li>
     *   <li>{@code TUSSOCK} — schlank, mit bulb&ouml;sem Schopf nahe der Spitze</li>
     *   <li>{@code MOUND} — kompakt, dicht bulb&ouml;s</li>
     *   <li>{@code HAG} — schlank mit &uuml;berh&auml;ngender, erodierter Spitze</li>
     *   <li>{@code ROOT_TANGLE} — niedrig, mit kr&auml;ftigen L&auml;ngsrippen</li>
     * </ul>
     */
    public enum MoorShape { HUMMOCK, STUMP, TUSSOCK, MOUND, HAG, ROOT_TANGLE }

    // ---------------------------------------------------------------- Konstruktor

    MoorType(float height, float baseRadius, float tipFraction, float roughness,
             MoorShape moorShape, int octaves, int detailOctaves,
             Color peatColor, Color heatherColor, Color waterColor,
             float heatherCoverage, float wetness, float waterFraction,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.height          = height;
        this.baseRadius      = baseRadius;
        this.tipFraction     = tipFraction;
        this.roughness       = roughness;
        this.moorShape       = moorShape;
        this.octaves         = octaves;
        this.detailOctaves   = detailOctaves;
        this.peatColor       = peatColor;
        this.heatherColor    = heatherColor;
        this.waterColor      = waterColor;
        this.heatherCoverage = heatherCoverage;
        this.wetness         = wetness;
        this.waterFraction   = waterFraction;
        this.ambientK        = ambientK;
        this.diffuseK        = diffuseK;
        this.specularK       = specularK;
        this.shininess       = shininess;
    }
}
