package com.dan.rayphong.mountain;

import java.awt.Color;

/**
 * <b>MountainType</b> — Bergtyp-Enum f&uuml;r den prozeduralen Berg-Generator.
 *
 * <p>Jeder Typ definiert sein geometrisches Profil (H&ouml;he, Basisradius,
 * Gipfelsch&auml;rfe), die Oberfl&auml;chen-Verformung und drei H&ouml;henzonen mit
 * eigenen Farben:</p>
 * <ol>
 *   <li><b>Vegetation</b> — gr&uuml;ne Zone am Fu&szlig; (bis {@link #treeLine})</li>
 *   <li><b>Fels</b> — graue/braune Felszone (bis {@link #snowLine})</li>
 *   <li><b>Schnee</b> — wei&szlig;e Gipfelkappe (ab snowLine)</li>
 * </ol>
 *
 * <p>Zus&auml;tzlich steuert {@link #slopeThreshold} ab welcher Steilheit die
 * Schneedecke d&uuml;nner wird — steile W&auml;nde bleiben auch &uuml;ber der Schneegrenze felsig.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>ALPINE</b> — klassischer Alpengipfel, symmetrisch, m&auml;&szlig;ig steil</li>
 *   <li><b>VOLCANIC_CONE</b> — steiler Vulkankegel mit abgeflachtem Krater</li>
 *   <li><b>MESA</b> — Tafelberg, breites Plateau, steile Flanken</li>
 *   <li><b>RIDGE</b> — l&auml;ngliche Gratkette, schmaler Gipfelgrat</li>
 *   <li><b>MATTERHORN</b> — ikonische Pyramide, extrem steil, schmal</li>
 *   <li><b>FOOTHILL</b> — sanfter H&uuml;gel, niedrig, breit, kaum Schnee</li>
 * </ul>
 *
 * @author com.dan
 */
public enum MountainType {

    /**
     * Klassischer Alpengipfel — symmetrisch, m&auml;&szlig;ig steil, breite Schneekrone.
     */
    ALPINE(
            12f, 8f, 0.12f, 0.22f, 3,
            ProfileShape.PEAK,
            new Color(0x3A, 0x5C, 0x28),   // Vegetation: dunkelgr&uuml;n
            new Color(0x6A, 0x64, 0x5A),   // Fels: warm-grau
            new Color(0xE8, 0xE8, 0xF0),   // Schnee: fast wei&szlig;
            0.40f, 0.72f, 0.55f),

    /**
     * Steiler Vulkankegel — abgeflachter Krater, dunkle Flanken, wenig Schnee.
     */
    VOLCANIC_CONE(
            14f, 6f, 0.08f, 0.15f, 2,
            ProfileShape.CONE,
            new Color(0x2E, 0x3A, 0x20),   // Vegetation: dunkles Moos
            new Color(0x44, 0x3E, 0x38),   // Fels: dunkles Basaltgrau
            new Color(0xD0, 0xD0, 0xD8),   // Schnee: leicht grau
            0.35f, 0.80f, 0.50f),

    /**
     * Tafelberg (Mesa) — breites Plateau, steile Flanken, geringe H&ouml;he.
     */
    MESA(
            6f, 10f, 0.10f, 0.18f, 3,
            ProfileShape.PLATEAU,
            new Color(0x5A, 0x6E, 0x3C),   // Vegetation: oliv-gr&uuml;n
            new Color(0xA0, 0x82, 0x60),   // Fels: sandstein
            new Color(0xDC, 0xD8, 0xCC),   // Schnee: sandwei&szlig;
            0.55f, 0.90f, 0.70f),

    /**
     * L&auml;nglicher Grat — schmaler Kamm, scharfer Gipfel, asymmetrisch.
     */
    RIDGE(
            10f, 5f, 0.16f, 0.28f, 4,
            ProfileShape.RIDGE,
            new Color(0x34, 0x50, 0x2A),   // Vegetation: kr&auml;ftig gr&uuml;n
            new Color(0x5E, 0x58, 0x50),   // Fels: mittelgrau
            new Color(0xF0, 0xF0, 0xF8),   // Schnee: reinwei&szlig;
            0.38f, 0.68f, 0.48f),

    /**
     * Ikonische Pyramide — extrem steil, schmal, markante Silhouette.
     */
    MATTERHORN(
            16f, 4f, 0.06f, 0.20f, 3,
            ProfileShape.PYRAMID,
            new Color(0x30, 0x42, 0x24),   // Vegetation: tief gr&uuml;n
            new Color(0x58, 0x52, 0x4C),   // Fels: schiefergrau
            new Color(0xF4, 0xF4, 0xFC),   // Schnee: brillantwei&szlig;
            0.30f, 0.60f, 0.40f),

    /**
     * Sanfter H&uuml;gel — niedrig, breit, fast nur Vegetation, kaum Schnee.
     */
    FOOTHILL(
            4f, 12f, 0.14f, 0.12f, 2,
            ProfileShape.DOME,
            new Color(0x48, 0x72, 0x34),   // Vegetation: saftig gr&uuml;n
            new Color(0x78, 0x70, 0x64),   // Fels: hellgrau
            new Color(0xDA, 0xDA, 0xE0),   // Schnee: gedämpft
            0.70f, 0.95f, 0.80f);

    // ---------------------------------------------------------------- Felder

    /** Normierte H&ouml;he des Berges (Welt-Einheiten bei Skalierung 1). */
    public final float height;

    /** Basisradius am Fu&szlig;. */
    public final float baseRadius;

    /** Gipfelradius (0 = spitzer Gipfel, gr&ouml;&szlig;er = Plateau). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Profilform — bestimmt die Silhouette. */
    public final ProfileShape profileShape;

    /** Farbe der Vegetationszone (Fu&szlig;). */
    public final Color vegetationColor;

    /** Farbe der Felszone (Mitte). */
    public final Color rockColor;

    /** Farbe der Schneezone (Gipfel). */
    public final Color snowColor;

    /**
     * Normierte H&ouml;he (0–1), ab der Vegetation in Fels &uuml;bergeht.
     * <p>0.40 = 40 % der Bergh&ouml;he ist bewachsen.</p>
     */
    public final float treeLine;

    /**
     * Normierte H&ouml;he (0–1), ab der Schnee einsetzt.
     * <p>0.72 = ab 72 % der Bergh&ouml;he Schneebeginn.</p>
     */
    public final float snowLine;

    /**
     * Steilheit (0–1), ab der die Schneedecke ausbleibt.
     * <p>Steile Flanken halten keinen Schnee — je h&ouml;her der Wert,
     * desto toleranter der Schnee gegen&uuml;ber Steilheit.</p>
     */
    public final float slopeThreshold;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Grobe Profilform-Klassifikation f&uuml;r {@link MountainMesh}.
     */
    public enum ProfileShape {
        /** Klassischer Gipfel, sinusoid verjüngt. */
        PEAK,
        /** Steiler Kegel mit abgeflachtem Krater. */
        CONE,
        /** Flaches Plateau mit steilen Flanken. */
        PLATEAU,
        /** Schmaler Kamm, asymmetrisch geformt. */
        RIDGE,
        /** Pyramidale Spitze, extrem steil. */
        PYRAMID,
        /** Sanfte Kuppel, breit und niedrig. */
        DOME
    }

    // ---------------------------------------------------------------- Konstruktor

    MountainType(float height, float baseRadius, float tipFraction,
                 float roughness, int octaves, ProfileShape profileShape,
                 Color vegetationColor, Color rockColor, Color snowColor,
                 float treeLine, float snowLine, float slopeThreshold) {
        this.height          = height;
        this.baseRadius      = baseRadius;
        this.tipFraction     = tipFraction;
        this.roughness       = roughness;
        this.octaves         = octaves;
        this.profileShape    = profileShape;
        this.vegetationColor = vegetationColor;
        this.rockColor       = rockColor;
        this.snowColor       = snowColor;
        this.treeLine        = treeLine;
        this.snowLine        = snowLine;
        this.slopeThreshold  = slopeThreshold;
    }
}
