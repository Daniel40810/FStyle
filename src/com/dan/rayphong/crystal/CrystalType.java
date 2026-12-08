package com.dan.rayphong.crystal;

import java.awt.Color;

/**
 * <b>CrystalType</b> — H&ouml;hlenkristall-Formationstyp-Enum f&uuml;r den prozeduralen
 * Kristallh&ouml;hlen-Generator.
 *
 * <p>Geometrisch nah an {@link com.dan.rayphong.ice.IceType} (facettierter
 * Bruch statt runder Verwitterung), aber mit einem entscheidenden
 * Unterschied: eine H&ouml;hle ist dunkel. Die Kristalle m&uuml;ssen sich also
 * <em>selbst</em> beleuchten k&ouml;nnen. {@link CrystalShader} traegt daher einen
 * rein additiven Gl&uuml;h-Term auf, der unabh&auml;ngig von Lichtern und Normalen
 * wirkt — analog zu {@link com.dan.rayphong.PhongMaterial#emissionColor}, nur
 * direkt im Shader statt &uuml;ber das Material-System, weil die Gl&uuml;hst&auml;rke
 * hier von der H&ouml;he abh&auml;ngt (Kristallspitzen leuchten st&auml;rker als der
 * Gesteinsfu&szlig;).</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>CLUSTER</b> — B&uuml;schel mehrerer divergierender Kristallspitzen</li>
 *   <li><b>SPIRE</b> — hohe, elegante Einzelspitze</li>
 *   <li><b>GEODE_HALF</b> — aufgebrochene Geode, innen dicht besetzt</li>
 *   <li><b>SLAB</b> — flache Quarzplatte</li>
 *   <li><b>STALAGMITE</b> — geschichteter H&ouml;hlenboden-Aufbau, geriffelt</li>
 *   <li><b>PRISM_PILLAR</b> — s&auml;ulenartig, wenige gro&szlig;e, geometrische Facetten</li>
 * </ul>
 *
 * @author com.dan
 */
public enum CrystalType {

    /**
     * B&uuml;schel — mehrere divergierende Spitzen, wie aus einem Punkt geboren.
     */
    CLUSTER(
            5.0f, 2.2f, 0.05f, 0.34f,
            CrystalShape.CLUSTER_SHAPE, 4, 6,
            new Color(0x50, 0x28, 0x78),   // Prim&auml;r: tiefes Amethystviolett
            new Color(0xB8, 0x80, 0xF0),   // Glanz/Facette: helles Lavendel
            new Color(0xE0, 0xC0, 0xFC),   // Gl&uuml;hen: fast wei&szlig;es Violett
            new Color(0x28, 0x20, 0x30),   // Gesteinsfu&szlig;: dunkles Höhlengrau
            0.55f, 0.85f,
            0.06f, 0.42f, 0.42f, 70f),

    /**
     * Einzelspitze — hoch, elegant, klar facettiert.
     */
    SPIRE(
            7.5f, 1.8f, 0.03f, 0.24f,
            CrystalShape.SPIRE_SHAPE, 4, 5,
            new Color(0x18, 0x60, 0x88),   // Prim&auml;r: tiefes Aquamarin
            new Color(0x70, 0xE0, 0xE8),   // Glanz: helles Zyan
            new Color(0xC8, 0xF8, 0xF8),   // Gl&uuml;hen: fast wei&szlig;es Zyan
            new Color(0x20, 0x26, 0x2C),   // Gesteinsfu&szlig;: dunkles Blaugrau
            0.40f, 0.75f,
            0.06f, 0.44f, 0.46f, 90f),

    /**
     * Geode — aufgebrochene Hohlkugel, innen dicht mit Kristallspitzen besetzt.
     */
    GEODE_HALF(
            3.2f, 3.6f, 0.75f, 0.30f,
            CrystalShape.GEODE_SHAPE, 5, 5,
            new Color(0x18, 0x40, 0x30),   // Prim&auml;r: tiefes Smaragdgr&uuml;n
            new Color(0x60, 0xE0, 0xA0),   // Glanz: helles Mintgr&uuml;n
            new Color(0xB8, 0xF8, 0xD8),   // Gl&uuml;hen: fast wei&szlig;es Gr&uuml;n
            new Color(0x22, 0x28, 0x24),   // Gesteinsfu&szlig;: dunkles Gr&uuml;ngrau
            0.35f, 0.65f,
            0.07f, 0.46f, 0.36f, 55f),

    /**
     * Quarzplatte — flach, breit, mit facettiertem Rand.
     */
    SLAB(
            2.0f, 4.0f, 1.35f, 0.16f,
            CrystalShape.SLAB_SHAPE, 3, 4,
            new Color(0x70, 0x54, 0x20),   // Prim&auml;r: warmer Bernstein
            new Color(0xF0, 0xC8, 0x70),   // Glanz: helles Gold
            new Color(0xFC, 0xEC, 0xC0),   // Gl&uuml;hen: cremig-wei&szlig;
            new Color(0x2C, 0x26, 0x1C),   // Gesteinsfu&szlig;: warmes Dunkelbraun
            0.30f, 0.55f,
            0.08f, 0.48f, 0.30f, 40f),

    /**
     * Stalagmit — geschichteter, gerippter H&ouml;hlenboden-Aufbau.
     */
    STALAGMITE(
            6.0f, 2.4f, 0.20f, 0.20f,
            CrystalShape.STALAGMITE_SHAPE, 4, 5,
            new Color(0x88, 0x30, 0x40),   // Prim&auml;r: tiefes Rubinrot
            new Color(0xF0, 0x88, 0x98),   // Glanz: helles Rosarot
            new Color(0xFC, 0xD0, 0xD8),   // Gl&uuml;hen: blasses Rosa
            new Color(0x2C, 0x1E, 0x20),   // Gesteinsfu&szlig;: dunkles Rotbraun
            0.30f, 0.60f,
            0.07f, 0.46f, 0.32f, 48f),

    /**
     * Prismens&auml;ule — wenige, gro&szlig;e Facetten wie ein Basaltprisma.
     */
    PRISM_PILLAR(
            8.0f, 1.6f, 0.90f, 0.12f,
            CrystalShape.PRISM_SHAPE, 2, 3,
            new Color(0x30, 0x38, 0x84),   // Prim&auml;r: tiefes Indigo
            new Color(0x90, 0x98, 0xF0),   // Glanz: helles Periwinkle
            new Color(0xD0, 0xD4, 0xFC),   // Gl&uuml;hen: fast wei&szlig;es Indigo
            new Color(0x22, 0x22, 0x2C),   // Gesteinsfu&szlig;: dunkles Blauschwarz
            0.20f, 0.50f,
            0.06f, 0.44f, 0.40f, 60f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion (0 = spitz, &gt;1 = ausladend). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final CrystalShape crystalShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /** Kristall-Grundfarbe (tiefe, ges&auml;ttigte Edelsteinfarbe). */
    public final Color primaryColor;

    /** Facetten-Glanzfarbe (helle, klare Reflexion). */
    public final Color facetColor;

    /** Gl&uuml;hfarbe (Eigenleuchten der Spitzen). */
    public final Color glowColor;

    /** Gesteinsfu&szlig;farbe (unbewachsener H&ouml;hlenfels). */
    public final Color rockColor;

    /** Anteil der H&ouml;he, der als Gesteinsfu&szlig; erscheint (0–1, von unten). */
    public final float rockFraction;

    /**
     * Eigenleuchten-St&auml;rke (0–1). Additiv, unabh&auml;ngig von Lichtquellen —
     * damit sind Kristalle auch in der dunklen H&ouml;hle sichtbar.
     */
    public final float glowStrength;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Kristallformation.
     * <ul>
     *   <li>{@code CLUSTER_SHAPE} — mehrere divergierende Spitzen</li>
     *   <li>{@code SPIRE_SHAPE} — hohe Einzelspitze</li>
     *   <li>{@code GEODE_SHAPE} — aufgebrochene Hohlkugel</li>
     *   <li>{@code SLAB_SHAPE} — flache Platte</li>
     *   <li>{@code STALAGMITE_SHAPE} — geschichteter Boden-Aufbau</li>
     *   <li>{@code PRISM_SHAPE} — s&auml;ulenartig, gro&szlig;e Facetten</li>
     * </ul>
     */
    public enum CrystalShape { CLUSTER_SHAPE, SPIRE_SHAPE, GEODE_SHAPE, SLAB_SHAPE, STALAGMITE_SHAPE, PRISM_SHAPE }

    // ---------------------------------------------------------------- Konstruktor

    CrystalType(float height, float baseRadius, float tipFraction, float roughness,
                CrystalShape crystalShape, int octaves, int facetLevels,
                Color primaryColor, Color facetColor, Color glowColor, Color rockColor,
                float rockFraction, float glowStrength,
                float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.baseRadius    = baseRadius;
        this.tipFraction   = tipFraction;
        this.roughness     = roughness;
        this.crystalShape  = crystalShape;
        this.octaves       = octaves;
        this.facetLevels   = facetLevels;
        this.primaryColor  = primaryColor;
        this.facetColor    = facetColor;
        this.glowColor     = glowColor;
        this.rockColor     = rockColor;
        this.rockFraction  = rockFraction;
        this.glowStrength  = glowStrength;
        this.ambientK      = ambientK;
        this.diffuseK      = diffuseK;
        this.specularK     = specularK;
        this.shininess     = shininess;
    }
}
