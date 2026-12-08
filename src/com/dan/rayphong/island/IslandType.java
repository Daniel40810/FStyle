package com.dan.rayphong.island;

import java.awt.Color;

/**
 * <b>IslandType</b> — Formationstyp-Enum f&uuml;r den prozeduralen
 * Generator schwebender Inseln.
 *
 * <p>Geometrisch verwandt mit {@link com.dan.rayphong.crystal.CrystalType}
 * (Rotationsk&ouml;rper &uuml;ber {@link com.dan.rayphong.TerrainFactory#lofted}),
 * aber auf den Kopf gestellt: eine schwebende Insel w&auml;chst nicht von einem
 * Sockel nach oben zu einer Spitze, sondern h&auml;ngt von einer <em>flachen,
 * begrasten Deckfl&auml;che</em> — dem eigentlichen Boden, auf dem man steht —
 * als grob-facettierter Felsklotz nach unten und l&auml;uft dort in Wurzeln
 * oder eine Spitze aus.</p>
 *
 * <p>Die Silhouette entsteht aus drei Gr&ouml;&szlig;en: {@link #topRadius}
 * (Rand der Grasdecke), {@link #bulgeFactor} (wie weit der Fels darunter
 * &uuml;ber diesen Rand hinaus ausbaucht — der charakteristische
 * &Uuml;berhang schwebender Inseln) und {@link #tipFraction} (wie stumpf
 * oder spitz die Insel unten ausl&auml;uft). {@link #lobeCount} steuert
 * zus&auml;tzlich, ob die Unterseite in mehrere wurzelartige Finger
 * aufgespalten wirkt (&uuml;ber die Verformung in {@link IslandMesh}, nicht
 * &uuml;ber getrennte Meshes).</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>ATOLL</b> — rundlicher Klotz mit vier herabh&auml;ngenden Wurzelfingern</li>
 *   <li><b>TABLE</b> — breites, flaches Plateau, kaum Fels darunter sichtbar</li>
 *   <li><b>SHARD</b> — schmale, weit herabh&auml;ngende Felsnadel</li>
 *   <li><b>OVERGROWN</b> — &uuml;ppig bewachsen, starker Moos-&Uuml;berhang</li>
 *   <li><b>ARCH</b> — zweigeteilte Wurzel, wirkt wie ein h&auml;ngender Torbogen</li>
 *   <li><b>BARREN</b> — kahler, scharfkantiger Stein, kaum Erdreich</li>
 * </ul>
 *
 * @author com.dan
 */
public enum IslandType {

    /**
     * Atoll — rundlicher Felsklotz, vier divergierende Wurzelfinger.
     */
    ATOLL(
            6.5f, 4.2f, 1.28f, 0.72f, 0.10f, 0.60f, 4,
            0.22f, 4, 5, 0.14f,
            new Color(0x3C, 0x8C, 0x3A),   // Gras
            new Color(0x6E, 0x4A, 0x2E),   // Erdreich
            new Color(0x5A, 0x52, 0x4C),   // Fels
            new Color(0x4E, 0x6A, 0x36),   // Moosakzent
            0.16f, 0.62f, 0.10f, 18f),

    /**
     * Tafelinsel — breites, flaches Plateau mit kurzem, stumpfem Felsfu&szlig;.
     */
    TABLE(
            4.0f, 6.0f, 1.05f, 0.55f, 0.42f, 0.90f, 0,
            0.14f, 3, 4, 0.16f,
            new Color(0x4C, 0x9A, 0x42),   // Gras
            new Color(0x7A, 0x54, 0x30),   // Erdreich
            new Color(0x6C, 0x64, 0x5A),   // Fels
            new Color(0x58, 0x76, 0x3C),   // Moosakzent
            0.17f, 0.64f, 0.08f, 14f),

    /**
     * Nadel — schmale Deckfl&auml;che, lang und spitz herabh&auml;ngender Fels.
     */
    SHARD(
            8.5f, 2.2f, 1.10f, 0.66f, 0.02f, 0.42f, 1,
            0.26f, 4, 6, 0.08f,
            new Color(0x3A, 0x80, 0x3E),   // Gras
            new Color(0x62, 0x44, 0x2A),   // Erdreich
            new Color(0x48, 0x44, 0x40),   // Fels
            new Color(0x46, 0x60, 0x34),   // Moosakzent
            0.14f, 0.58f, 0.14f, 26f),

    /**
     * &Uuml;berwuchert — starker &Uuml;berhang, dichtes Moos, drei Wurzelb&uuml;schel.
     */
    OVERGROWN(
            5.5f, 4.8f, 1.42f, 0.62f, 0.16f, 0.70f, 3,
            0.30f, 3, 3, 0.22f,
            new Color(0x2E, 0x7A, 0x2C),   // Gras
            new Color(0x5A, 0x3E, 0x24),   // Erdreich
            new Color(0x4A, 0x46, 0x38),   // Fels
            new Color(0x3E, 0x66, 0x2A),   // Moosakzent
            0.18f, 0.66f, 0.06f, 10f),

    /**
     * Torbogen — zweigeteilte Wurzel, wirkt wie ein h&auml;ngender Bogen.
     */
    ARCH(
            7.0f, 3.4f, 1.05f, 0.50f, 0.06f, 0.50f, 2,
            0.20f, 4, 5, 0.10f,
            new Color(0x40, 0x8C, 0x40),   // Gras
            new Color(0x68, 0x48, 0x2C),   // Erdreich
            new Color(0x56, 0x50, 0x4A),   // Fels
            new Color(0x4A, 0x64, 0x32),   // Moosakzent
            0.15f, 0.60f, 0.10f, 20f),

    /**
     * Kahler Stein — scharfe Facetten, kaum Erdreich, fast nackter Fels.
     */
    BARREN(
            6.0f, 3.0f, 1.15f, 0.68f, 0.08f, 0.50f, 0,
            0.24f, 2, 7, 0.03f,
            new Color(0x5A, 0x66, 0x3A),   // Gras (sp&auml;rlich)
            new Color(0x6A, 0x5C, 0x3E),   // Erdreich
            new Color(0x74, 0x6C, 0x60),   // Fels
            new Color(0x5E, 0x62, 0x44),   // Moosakzent
            0.20f, 0.58f, 0.16f, 22f);

    // ---------------------------------------------------------------- Felder

    /** Gesamte H&ouml;he des h&auml;ngenden Felsk&ouml;rpers (Plateau bis Wurzelspitze). */
    public final float height;

    /** Radius der begrasten Deckfl&auml;che. */
    public final float topRadius;

    /**
     * Ausbauchungsfaktor relativ zu {@link #topRadius}: wie weit der Fels
     * unter dem Plateaurand nach au&szlig;en h&auml;ngt (&gt; 1 = sichtbarer
     * &Uuml;berhang, der typische Look schwebender Inseln).
     */
    public final float bulgeFactor;

    /** H&ouml;henanteil (0 unten .. 1 oben), an dem die Ausbauchung am weitesten ist. */
    public final float bulgeHeightT;

    /** Radiusanteil an der Wurzelspitze relativ zu {@link #topRadius} (0 = spitz). */
    public final float tipFraction;

    /** Kr&uuml;mmungsexponent der Verj&uuml;ngung unterhalb der Ausbauchung. */
    public final float taperPower;

    /** Anzahl wurzelartiger Finger an der Unterseite (0 = glatter Einzelk&ouml;rper). */
    public final int lobeCount;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /**
     * Anteil der H&ouml;he (von der Deckfl&auml;che aus gemessen), der als
     * Erdreich/Gras statt nacktem Fels erscheinen kann.
     */
    public final float soilFraction;

    /** Grasfarbe der Deckfl&auml;che. */
    public final Color grassColor;

    /** &Uuml;bergangsfarbe zwischen Gras und Fels. */
    public final Color dirtColor;

    /** Felsfarbe des h&auml;ngenden K&ouml;rpers. */
    public final Color rockColor;

    /** Moosakzentfarbe an Rissen und der beschatteten Unterseite. */
    public final Color mossColor;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Konstruktor

    IslandType(float height, float topRadius, float bulgeFactor, float bulgeHeightT,
               float tipFraction, float taperPower, int lobeCount,
               float roughness, int octaves, int facetLevels, float soilFraction,
               Color grassColor, Color dirtColor, Color rockColor, Color mossColor,
               float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.topRadius     = topRadius;
        this.bulgeFactor   = bulgeFactor;
        this.bulgeHeightT  = bulgeHeightT;
        this.tipFraction   = tipFraction;
        this.taperPower    = taperPower;
        this.lobeCount     = lobeCount;
        this.roughness     = roughness;
        this.octaves       = octaves;
        this.facetLevels   = facetLevels;
        this.soilFraction  = soilFraction;
        this.grassColor    = grassColor;
        this.dirtColor     = dirtColor;
        this.rockColor     = rockColor;
        this.mossColor     = mossColor;
        this.ambientK      = ambientK;
        this.diffuseK      = diffuseK;
        this.specularK     = specularK;
        this.shininess     = shininess;
    }
}
