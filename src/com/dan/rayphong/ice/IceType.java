package com.dan.rayphong.ice;

import java.awt.Color;

/**
 * <b>IceType</b> — Gletscher-/Eisformationstyp-Enum f&uuml;r den prozeduralen Eis-Generator.
 *
 * <p>Im Gegensatz zu {@link com.dan.rayphong.snow.SnowType} (weiche, gepuderte
 * Schneekuppeln) geht es hier um <em>brechendes</em> Eis: Ser&aacute;cs, Eisberge,
 * Gletscherspalten-W&auml;nde, Eisschollen, Pe&ntilde;itentes und verwitterte
 * Eisbrocken mit leuchtend blauem Kern. Die Geometrie nutzt konsequent
 * {@link com.dan.rayphong.TerrainFactory#faceted} auf dem Rauschen — Kristall
 * bricht entlang ebener Fl&auml;chen, es verwittert nicht rund wie Fels oder Schnee.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>SERAC</b> — schroffer Eisfall-Turm, steil, stark facettiert</li>
 *   <li><b>ICEBERG</b> — tafelf&ouml;rmiger Eisberg mit unterspültem Sockel</li>
 *   <li><b>CREVASSE_WALL</b> — d&uuml;nne, hohe Gletscherspalten-Wand</li>
 *   <li><b>ICE_FLOE</b> — flache, zerbrochene Eisscholle</li>
 *   <li><b>PENITENTE</b> — schmale, hochalpine Eisnadel</li>
 *   <li><b>BLUE_GROTTO</b> — verwitterter Eisbrocken mit leuchtendem Kern</li>
 * </ul>
 *
 * @author com.dan
 */
public enum IceType {

    /**
     * Ser&aacute;c — schroffer, stark facettierter Eisfall-Turm.
     */
    SERAC(
            7.0f, 3.0f, 0.05f, 0.22f,
            IceShape.TOWER, 4, 5,
            new Color(0xE8, 0xF4, 0xFA),   // Oberfl&auml;che: eiswei&szlig;
            new Color(0x18, 0x50, 0x9C),   // Kern: satter Saphirblau
            new Color(0x0A, 0x1C, 0x2C),   // Risse: fast schwarz-blau
            0.55f, 0.55f, 0.60f,
            0.12f, 0.62f, 0.34f, 90f),

    /**
     * Eisberg — tafelf&ouml;rmig, unterspülter Sockel, breite flache Krone.
     */
    ICEBERG(
            5.5f, 9.0f, 0.85f, 0.14f,
            IceShape.TABULAR, 3, 4,
            new Color(0xDC, 0xEC, 0xF8),   // Oberfl&auml;che: blass-blau-wei&szlig;
            new Color(0x20, 0x70, 0xC0),   // Kern: leuchtendes Gletscherblau
            new Color(0x0C, 0x28, 0x38),   // Risse: dunkles Petrol
            0.70f, 0.70f, 0.35f,
            0.14f, 0.58f, 0.40f, 110f),

    /**
     * Gletscherspalten-Wand — d&uuml;nn, hoch, fast senkrecht.
     */
    CREVASSE_WALL(
            8.5f, 2.2f, 0.30f, 0.18f,
            IceShape.BLADE, 4, 6,
            new Color(0xEE, 0xF6, 0xFC),   // Oberfl&auml;che: reinwei&szlig;
            new Color(0x14, 0x30, 0x88),   // Kern: tiefes Indigoblau
            new Color(0x06, 0x0C, 0x18),   // Risse: schwarz
            0.80f, 0.80f, 0.45f,
            0.10f, 0.55f, 0.45f, 130f),

    /**
     * Eisscholle — flach, breit, zerbrochene R&auml;nder (Packeis).
     */
    ICE_FLOE(
            1.2f, 8.0f, 0.0f, 0.10f,
            IceShape.FLOE, 3, 4,
            new Color(0xF4, 0xFA, 0xFE),   // Oberfl&auml;che: helles Wei&szlig;
            new Color(0x58, 0x9C, 0xD8),   // Kern: blasses Zyan
            new Color(0x38, 0x50, 0x60),   // Risse: Grau-Blau
            0.30f, 0.30f, 0.55f,
            0.16f, 0.66f, 0.30f, 70f),

    /**
     * Pe&ntilde;itente — schmale, hochalpine Eisnadel, sehr spitz.
     */
    PENITENTE(
            4.0f, 1.4f, 0.02f, 0.28f,
            IceShape.SPIKE, 5, 7,
            new Color(0xF0, 0xF6, 0xFC),   // Oberfl&auml;che: Schneewei&szlig;
            new Color(0x60, 0x98, 0xD0),   // Kern: blasses Eisblau
            new Color(0x50, 0x58, 0x60),   // Risse: Grau
            0.20f, 0.40f, 0.75f,
            0.14f, 0.68f, 0.28f, 55f),

    /**
     * Blaue Grotte — verwitterter, rundlicher Eisbrocken mit gl&uuml;hendem Kern.
     */
    BLUE_GROTTO(
            3.5f, 4.5f, 0.55f, 0.20f,
            IceShape.BOULDER, 4, 3,
            new Color(0xC8, 0xD8, 0xE4),   // Oberfl&auml;che: verwittert grau-wei&szlig;
            new Color(0x10, 0x80, 0xE8),   // Kern: gl&uuml;hendes Elektroblau
            new Color(0x08, 0x14, 0x20),   // Risse: schwarz-blau
            0.85f, 0.90f, 0.30f,
            0.10f, 0.50f, 0.38f, 95f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion (0 = spitz, ~1 = flach). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final IceShape iceShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /** Oberfl&auml;chenfarbe (Eiswei&szlig;/Zyan). */
    public final Color surfaceColor;

    /** Kernfarbe — tritt in Rissen und in der Tiefe hervor. */
    public final Color coreColor;

    /** Rissfarbe (dunkle Fraktur-Linien). */
    public final Color crackColor;

    /**
     * Kern-Anteil (0–1). Steuert, wie viel der Fl&auml;che (von unten/innen her)
     * als Kernfarbe statt Oberfl&auml;chenfarbe erscheint — &auml;lteres,
     * verdichtetes Eis ist tiefblauer.
     */
    public final float coreFraction;

    /**
     * Randglanz-/Transluzenz-St&auml;rke (0–1). Simuliert Streulicht im Eis:
     * an flachen Blickwinkeln schimmert die Kernfarbe durch den Rand.
     */
    public final float rimGlow;

    /**
     * Glitzer-St&auml;rke (0–1) f&uuml;r scharfe Eiskristall-Glanzpunkte.
     */
    public final float glintStrength;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Eisformation.
     * <ul>
     *   <li>{@code TOWER} — schroffer Ser&aacute;c-Turm</li>
     *   <li>{@code TABULAR} — tafelf&ouml;rmiger Eisberg mit Unterspülung</li>
     *   <li>{@code BLADE} — d&uuml;nne, hohe Spaltenwand</li>
     *   <li>{@code FLOE} — flache, breite Scholle</li>
     *   <li>{@code SPIKE} — sehr schmale, spitze Nadel</li>
     *   <li>{@code BOULDER} — rundlicher, verwitterter Brocken</li>
     * </ul>
     */
    public enum IceShape { TOWER, TABULAR, BLADE, FLOE, SPIKE, BOULDER }

    // ---------------------------------------------------------------- Konstruktor

    IceType(float height, float baseRadius, float tipFraction, float roughness,
            IceShape iceShape, int octaves, int facetLevels,
            Color surfaceColor, Color coreColor, Color crackColor,
            float coreFraction, float rimGlow, float glintStrength,
            float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.baseRadius    = baseRadius;
        this.tipFraction   = tipFraction;
        this.roughness     = roughness;
        this.iceShape       = iceShape;
        this.octaves       = octaves;
        this.facetLevels   = facetLevels;
        this.surfaceColor  = surfaceColor;
        this.coreColor     = coreColor;
        this.crackColor    = crackColor;
        this.coreFraction  = coreFraction;
        this.rimGlow       = rimGlow;
        this.glintStrength = glintStrength;
        this.ambientK      = ambientK;
        this.diffuseK      = diffuseK;
        this.specularK     = specularK;
        this.shininess     = shininess;
    }
}
