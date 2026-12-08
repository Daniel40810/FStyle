package com.dan.rayphong.fjord;

import java.awt.Color;

/**
 * <b>FjordType</b> — Kliffgesteinstyp-Enum f&uuml;r den prozeduralen
 * Fjord-/Klippenk&uuml;sten-Generator.
 *
 * <p>Geometrisch verwandt mit {@link com.dan.rayphong.canyon.CanyonType}
 * (geschichtetes Gestein &uuml;ber {@link com.dan.rayphong.TerrainFactory#lofted},
 * horizontale Sedimentb&auml;nder im Shader), aber mit anderem Klima-Charakter:
 * kein trocken-rostrotes W&uuml;stengestein, sondern nasses, k&uuml;hles Grau-Blau-
 * Gestein, das aus dem Wasser aufragt. Statt Caprock und Desert Varnish
 * gibt es hier eine {@link #crownColor} (Gras, Moos oder Schnee je nach
 * H&ouml;henlage) und Streifen, die je nach Typ trockene Verwitterungs-
 * schlieren <em>oder</em> einen wei&szlig;en Wasserfall andeuten k&ouml;nnen
 * ({@link #streakColor}).</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>HEADLAND</b> — breite, gerundete Steilk&uuml;ste mit Graskrone</li>
 *   <li><b>SHEER_WALL</b> — hohe, fast senkrechte nackte Felswand</li>
 *   <li><b>SKERRY</b> — niedrige, aus dem Wasser ragende Schäreninsel</li>
 *   <li><b>GRASS_LEDGE</b> — terrassierter Hang mit breiten Grass&auml;tzen</li>
 *   <li><b>WATERFALL_BLUFF</b> — Steilwand mit wei&szlig;em Wasserfall-Streifen</li>
 *   <li><b>SNOW_CAPPED</b> — hoher alpiner Fjordfels mit Schneekrone</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FjordType {

    /**
     * Landzunge — breite, gerundete Steilk&uuml;ste, oben von Gras bewachsen.
     */
    HEADLAND(
            9.0f, 8.5f, 0.75f, 0.16f,
            FjordShape.HEADLAND_SHAPE, 3, 4,
            new Color(0x3C, 0x40, 0x46),   // Fels prim&auml;r: dunkles Blaugrau
            new Color(0x52, 0x58, 0x60),   // Fels sekund&auml;r: helleres Grau
            new Color(0x4C, 0x74, 0x3E),   // Krone: Gras
            new Color(0x18, 0x1A, 0x1E),   // Risse: fast schwarz
            new Color(0x24, 0x28, 0x2C),   // Schlieren: nasser Dunkelton
            6, 0.22f, 0.35f, 0.20f,
            0.20f, 0.68f, 0.10f, 16f),

    /**
     * Steilwand — hohe, fast senkrechte, nackte Felswand.
     */
    SHEER_WALL(
            13.0f, 4.0f, 0.90f, 0.14f,
            FjordShape.WALL_SHAPE, 4, 5,
            new Color(0x34, 0x38, 0x3E),   // Fels prim&auml;r: sehr dunkles Blaugrau
            new Color(0x48, 0x4E, 0x56),   // Fels sekund&auml;r: mittleres Grau
            new Color(0x46, 0x6A, 0x38),   // Krone: schmaler Grasstreifen
            new Color(0x14, 0x16, 0x1A),   // Risse: fast schwarz
            new Color(0x20, 0x24, 0x28),   // Schlieren: nasser Dunkelton
            8, 0.08f, 0.30f, 0.30f,
            0.18f, 0.66f, 0.12f, 20f),

    /**
     * Sch&auml;re — niedrige, aus dem Wasser ragende Felsinsel, wellenpoliert.
     */
    SKERRY(
            2.5f, 6.0f, 0.35f, 0.10f,
            FjordShape.SKERRY_SHAPE, 2, 3,
            new Color(0x46, 0x48, 0x46),   // Fels prim&auml;r: Grau
            new Color(0x5A, 0x5C, 0x58),   // Fels sekund&auml;r: helleres Grau
            new Color(0x5E, 0x62, 0x4A),   // Krone: sp&auml;rliches Moos
            new Color(0x20, 0x20, 0x1E),   // Risse: dunkel
            new Color(0x2C, 0x2E, 0x2C),   // Schlieren: nasser Ton
            3, 0.10f, 0.15f, 0.55f,
            0.22f, 0.70f, 0.14f, 18f),

    /**
     * Grashang — terrassierter Hang mit breiten, begehbaren Grass&auml;tzen.
     */
    GRASS_LEDGE(
            7.0f, 7.5f, 0.55f, 0.12f,
            FjordShape.LEDGE_SHAPE, 3, 4,
            new Color(0x40, 0x44, 0x48),   // Fels prim&auml;r: Blaugrau
            new Color(0x56, 0x5A, 0x5C),   // Fels sekund&auml;r: Grau
            new Color(0x54, 0x84, 0x40),   // Krone: sattes Gras
            new Color(0x1A, 0x1C, 0x1E),   // Risse: dunkel
            new Color(0x26, 0x2A, 0x2C),   // Schlieren: nasser Ton
            5, 0.45f, 0.20f, 0.18f,
            0.20f, 0.70f, 0.08f, 12f),

    /**
     * Wasserfallwand — Steilwand mit auffälligem wei&szlig;em Wasserfall-Streifen.
     */
    WATERFALL_BLUFF(
            11.0f, 4.5f, 0.85f, 0.14f,
            FjordShape.WALL_SHAPE, 3, 4,
            new Color(0x38, 0x3C, 0x42),   // Fels prim&auml;r: dunkles Blaugrau
            new Color(0x4C, 0x52, 0x58),   // Fels sekund&auml;r: Grau
            new Color(0x48, 0x6E, 0x3A),   // Krone: schmaler Grasstreifen
            new Color(0x16, 0x18, 0x1C),   // Risse: fast schwarz
            new Color(0xE8, 0xF2, 0xF6),   // Schlieren: wei&szlig;er Wasserfall-Schaum
            6, 0.10f, 0.60f, 0.40f,
            0.19f, 0.66f, 0.16f, 26f),

    /**
     * Schneegipfel — hoher, alpiner Fjordfels mit Schneekrone.
     */
    SNOW_CAPPED(
            15.0f, 6.0f, 0.30f, 0.16f,
            FjordShape.PEAK_SHAPE, 4, 5,
            new Color(0x3A, 0x3E, 0x44),   // Fels prim&auml;r: dunkles Blaugrau
            new Color(0x50, 0x56, 0x5C),   // Fels sekund&auml;r: Grau
            new Color(0xF2, 0xF6, 0xFA),   // Krone: Schnee
            new Color(0x16, 0x18, 0x1C),   // Risse: fast schwarz
            new Color(0x22, 0x26, 0x2A),   // Schlieren: nasser Ton
            7, 0.30f, 0.25f, 0.15f,
            0.20f, 0.68f, 0.14f, 22f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten (von der Wasserlinie aus). */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion relativ zur Basis. */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final FjordShape fjordShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /** Gestein-Prim&auml;rfarbe (dominantes Band). */
    public final Color rockPrimaryColor;

    /** Gestein-Sekund&auml;rfarbe (alternierendes Band). */
    public final Color rockSecondaryColor;

    /** Kronenfarbe — Gras, Moos oder Schnee, je nach Typ. */
    public final Color crownColor;

    /** Farbe der Frakturlinien. */
    public final Color crackColor;

    /** Farbe der vertikalen Schlieren (nasser Fels oder Wasserfall-Schaum). */
    public final Color streakColor;

    /** Anzahl horizontaler Gesteinsb&auml;nder &uuml;ber die volle H&ouml;he. */
    public final int bandCount;

    /** Anteil der H&ouml;he, der als Kronenfarbe erscheint (0–1, von oben). */
    public final float crownFraction;

    /** St&auml;rke der vertikalen Schlieren (0–1). */
    public final float streakStrength;

    /**
     * St&auml;rke des n&auml;ssebedingten Glanzschimmers nahe der Wasserlinie (0–1) —
     * die untersten Meter einer Fjordwand sind fast immer nass.
     */
    public final float wetSheen;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Kliffformation.
     * <ul>
     *   <li>{@code HEADLAND_SHAPE} — breit, oben gerundet</li>
     *   <li>{@code WALL_SHAPE} — fast senkrecht, kaum Verj&uuml;ngung</li>
     *   <li>{@code SKERRY_SHAPE} — niedrig, breit gerundet</li>
     *   <li>{@code LEDGE_SHAPE} — terrassiert, breite Ges&auml;tze</li>
     *   <li>{@code PEAK_SHAPE} — schlank zulaufend, alpiner Gipfel</li>
     * </ul>
     */
    public enum FjordShape { HEADLAND_SHAPE, WALL_SHAPE, SKERRY_SHAPE, LEDGE_SHAPE, PEAK_SHAPE }

    // ---------------------------------------------------------------- Konstruktor

    FjordType(float height, float baseRadius, float tipFraction, float roughness,
              FjordShape fjordShape, int octaves, int facetLevels,
              Color rockPrimaryColor, Color rockSecondaryColor, Color crownColor,
              Color crackColor, Color streakColor,
              int bandCount, float crownFraction, float streakStrength, float wetSheen,
              float ambientK, float diffuseK, float specularK, float shininess) {
        this.height             = height;
        this.baseRadius         = baseRadius;
        this.tipFraction        = tipFraction;
        this.roughness          = roughness;
        this.fjordShape         = fjordShape;
        this.octaves            = octaves;
        this.facetLevels        = facetLevels;
        this.rockPrimaryColor   = rockPrimaryColor;
        this.rockSecondaryColor = rockSecondaryColor;
        this.crownColor         = crownColor;
        this.crackColor         = crackColor;
        this.streakColor        = streakColor;
        this.bandCount          = bandCount;
        this.crownFraction      = crownFraction;
        this.streakStrength     = streakStrength;
        this.wetSheen           = wetSheen;
        this.ambientK           = ambientK;
        this.diffuseK           = diffuseK;
        this.specularK          = specularK;
        this.shininess          = shininess;
    }
}
