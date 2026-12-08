package com.dan.rayphong.salt;

import java.awt.Color;

/**
 * <b>SaltType</b> — Formationstyp-Enum f&uuml;r den prozeduralen Salzwüsten-Generator.
 *
 * <p>Geometrisch dasselbe Baukastenprinzip wie {@link
 * com.dan.rayphong.desert.DesertType} (Rotationsk&ouml;rper &uuml;ber
 * {@link com.dan.rayphong.TerrainFactory#lofted}), aber in kleinerem
 * Ma&szlig;stab und mit anderem Charakter: keine windgeformten Sandberge,
 * sondern die kleinen Verwerfungen einer eingetrockneten Salzkruste —
 * Drucksch&ouml;llen (&laquo;Tepees&raquo;), aufgew&ouml;lbte Kristallr&auml;nder,
 * glatte Gipsdome, wassergef&uuml;llte Krustenblasen und lose
 * Salzsteinh&auml;ufchen. Der eigentliche Signatur-Look — die riesige,
 * spiegelglatte, hexagonal aufgerissene Salzfl&auml;che — steckt nicht in
 * diesen Formationen, sondern im Boden selbst (siehe {@link
 * SaltGroundShader}); die Formationen setzen nur Akzente darauf.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>TEPEE</b> — spitzer Drucksch&ouml;llen, wo die Kruste sich aufgefaltet hat</li>
 *   <li><b>POLYGON_RIM</b> — niedriger, breiter Wulst am Rand eines Krustenpolygons</li>
 *   <li><b>GYPSUM_DOME</b> — glatte, gerundete Gipskuppe</li>
 *   <li><b>CRUST_BLISTER</b> — flache, wassergef&uuml;llte Krustenblase, glänzend</li>
 *   <li><b>SALT_CAIRN</b> — loser, kantiger Haufen aus Salzsteinbrocken</li>
 *   <li><b>GHOST_MOUND</b> — kaum wahrnehmbare, sehr flache Erhebung d&uuml;nner Kruste</li>
 * </ul>
 *
 * @author com.dan
 */
public enum SaltType {

    /**
     * Drucksch&ouml;llen — spitze Falte, wo benachbarte Krustenplatten aufeinandertreffen.
     */
    TEPEE(
            1.8f, 1.6f, 0.05f, 0.12f,
            SaltShape.TEPEE_SHAPE, 2, 6,
            new Color(0xF4, 0xF2, 0xEC),   // Kruste: reines Wei&szlig;
            new Color(0xB8, 0xC0, 0xC8),   // Schatten: k&uuml;hles Blaugrau
            new Color(0x8C, 0x84, 0x74),   // Mineral: staubiges Braungrau
            0.55f, 0.85f, 0.10f,
            0.22f, 0.72f, 0.10f, 24f),

    /**
     * Polygonwulst — niedriger, breiter Rand entlang einer Krustenplattengrenze.
     */
    POLYGON_RIM(
            0.6f, 2.6f, 0.55f, 0.10f,
            SaltShape.RIDGE_SHAPE, 2, 6,
            new Color(0xF8, 0xF6, 0xF0),   // Kruste: helles Wei&szlig;
            new Color(0xC4, 0xCC, 0xD2),   // Schatten: helles Blaugrau
            new Color(0x94, 0x8C, 0x7C),   // Mineral: warmes Grau
            0.85f, 0.92f, 0.22f,
            0.24f, 0.70f, 0.14f, 30f),

    /**
     * Gipskuppe — glatte, gerundete Kuppe ohne sichtbare Bruchkanten.
     */
    GYPSUM_DOME(
            1.3f, 1.4f, 0.18f, 0.06f,
            SaltShape.DOME_SHAPE, 2, 2,
            new Color(0xFC, 0xFA, 0xF6),   // Kruste: cremig-wei&szlig;
            new Color(0xCC, 0xD2, 0xD8),   // Schatten: sanftes Grau
            new Color(0xA0, 0x98, 0x88),   // Mineral: beigegrau
            0.30f, 0.95f, 0.08f,
            0.25f, 0.75f, 0.08f, 16f),

    /**
     * Krustenblase — flache, wassergef&uuml;llte Aufw&ouml;lbung, stark spiegelnd.
     */
    CRUST_BLISTER(
            0.45f, 1.8f, 0.30f, 0.05f,
            SaltShape.BLISTER_SHAPE, 1, 2,
            new Color(0xE8, 0xF0, 0xF2),   // Kruste: bl&auml;ulich-wei&szlig;
            new Color(0xA8, 0xC0, 0xC8),   // Schatten: k&uuml;hles Blau
            new Color(0x78, 0x84, 0x84),   // Mineral: gr&uuml;nlichgrau
            0.20f, 0.70f, 0.55f,
            0.22f, 0.62f, 0.35f, 90f),

    /**
     * Salzhaufen — loser, kantiger Stapel aus Salzsteinbrocken.
     */
    SALT_CAIRN(
            2.4f, 1.1f, 0.10f, 0.24f,
            SaltShape.CAIRN_SHAPE, 4, 5,
            new Color(0xEE, 0xE8, 0xDC),   // Kruste: elfenbein
            new Color(0xA8, 0x9C, 0x88),   // Schatten: warmes Grau
            new Color(0x6C, 0x60, 0x50),   // Mineral: dunkles Braungrau
            0.40f, 0.60f, 0.06f,
            0.20f, 0.74f, 0.10f, 20f),

    /**
     * Geisterh&uuml;gel — kaum wahrnehmbare, sehr flache Erhebung d&uuml;nner Kruste.
     */
    GHOST_MOUND(
            0.25f, 3.2f, 0.60f, 0.05f,
            SaltShape.FLAT_SHAPE, 1, 1,
            new Color(0xF0, 0xEE, 0xE6),   // Kruste: gebrochenes Wei&szlig;
            new Color(0xC0, 0xC4, 0xC4),   // Schatten: neutrales Grau
            new Color(0x98, 0x90, 0x80),   // Mineral: staubbraun
            0.65f, 0.80f, 0.15f,
            0.24f, 0.72f, 0.10f, 22f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten (deutlich kleiner als D&uuml;nen). */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion (0 = spitz, hoch = stumpf/flach). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final SaltShape saltShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /** Kristallkrusten-Farbe (Sonnenseite, sauberes Salz). */
    public final Color primaryColor;

    /** Schattenfarbe (Leeseite, k&uuml;hlerer Ton). */
    public final Color shadowColor;

    /** Mineralfarbe (freiliegender Schlamm/Sedimentgrund an steilen Stellen). */
    public final Color mineralColor;

    /**
     * St&auml;rke des hexagonalen Krustenriss-Musters (0–1). Siehe
     * {@link SaltShader} bzw. {@link SaltGroundShader}.
     */
    public final float crackStrength;

    /**
     * Kristallkrusten-Bedeckungsgrad (0–1). Bestimmt, wie viel der Fl&auml;che
     * sauberes Salz vs. freiliegender Mineralgrund ist. 1 = reine Kruste.
     */
    public final float crustCoverage;

    /**
     * St&auml;rke des n&auml;ssebedingten Glanzschimmers (0–1). Simuliert einen
     * hauchd&uuml;nnen Wasserfilm, der die Kruste spiegelglatt wirken l&auml;sst.
     */
    public final float wetSheen;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Salzformation.
     * <ul>
     *   <li>{@code TEPEE_SHAPE} — spitzer Drucksch&ouml;llen</li>
     *   <li>{@code RIDGE_SHAPE} — breiter, niedriger Wulst</li>
     *   <li>{@code DOME_SHAPE} — glatte, gerundete Kuppe</li>
     *   <li>{@code BLISTER_SHAPE} — flache, gl&auml;nzende Blase</li>
     *   <li>{@code CAIRN_SHAPE} — kantiger, mehrgipfliger Haufen</li>
     *   <li>{@code FLAT_SHAPE} — kaum wahrnehmbare Erhebung</li>
     * </ul>
     */
    public enum SaltShape { TEPEE_SHAPE, RIDGE_SHAPE, DOME_SHAPE, BLISTER_SHAPE, CAIRN_SHAPE, FLAT_SHAPE }

    // ---------------------------------------------------------------- Konstruktor

    SaltType(float height, float baseRadius, float tipFraction, float roughness,
             SaltShape saltShape, int octaves, int facetLevels,
             Color primaryColor, Color shadowColor, Color mineralColor,
             float crackStrength, float crustCoverage, float wetSheen,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.baseRadius    = baseRadius;
        this.tipFraction   = tipFraction;
        this.roughness     = roughness;
        this.saltShape     = saltShape;
        this.octaves       = octaves;
        this.facetLevels   = facetLevels;
        this.primaryColor  = primaryColor;
        this.shadowColor   = shadowColor;
        this.mineralColor  = mineralColor;
        this.crackStrength = crackStrength;
        this.crustCoverage = crustCoverage;
        this.wetSheen      = wetSheen;
        this.ambientK      = ambientK;
        this.diffuseK      = diffuseK;
        this.specularK     = specularK;
        this.shininess     = shininess;
    }
}
