package com.dan.rayphong.volcano;

import java.awt.Color;

/**
 * <b>VolcanoType</b> — Vulkan-Terrain-Formationstyp-Enum f&uuml;r den prozeduralen
 * Vulkankrater-Generator.
 *
 * <p>Nutzt dasselbe {@link com.dan.rayphong.TerrainFactory#lofted}-Prinzip wie
 * alle anderen Biome, aber mit einem Kniff, der bisher unbenutzt blieb: das
 * H&ouml;henprofil ({@code ys[]}) muss nicht monoton steigen. Bei {@link
 * VolcanoShape#CONE_CRATER} steigt das Profil bis zum Kraterrand, f&auml;llt
 * dann aber wieder ab, um den Kraterboden zu bilden — {@link
 * com.dan.rayphong.TerrainFactory#lofted} verbindet die Ringe einfach in der
 * angegebenen Reihenfolge, ein "R&uuml;ckw&auml;rtsgang" in Y ist also ein
 * vollkommen normaler Rotationsk&ouml;rper mit einer Mulde obenauf.</p>
 *
 * <p>Der Kraterboden und die glimmenden Rissadern nutzen dasselbe additive
 * Eigenleuchten-Prinzip wie {@link com.dan.rayphong.crystal.CrystalType},
 * nur gesteuert &uuml;ber Normalenrichtung (fast senkrecht nach oben = Kraterboden)
 * statt reiner H&ouml;he.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>SHIELD_CONE</b> — breiter, flach geneigter Schildvulkan, weiter Krater</li>
 *   <li><b>STRATO_CONE</b> — steiler, klassischer Schichtvulkan-Kegel</li>
 *   <li><b>CINDER_CONE</b> — kleiner, sehr steiler Aschekegel</li>
 *   <li><b>LAVA_DOME</b> — bauchige Dom-Extrusion, kein Krater, viele Rissadern</li>
 *   <li><b>CALDERA_WALL</b> — hohe, zerkl&uuml;ftete Kraterrand-Wand</li>
 *   <li><b>FUMAROLE_VENT</b> — kleiner Dampfschlot mit winzigem Krater</li>
 * </ul>
 *
 * @author com.dan
 */
public enum VolcanoType {

    /**
     * Schildvulkan — breit, flach geneigt, weiter Krater.
     */
    SHIELD_CONE(
            7.0f, 11.0f, 0.55f, 0.30f, 0.10f, 0.18f,
            VolcanoShape.CONE_CRATER, 3, 4,
            new Color(0x38, 0x30, 0x2C),   // Basaltgestein: dunkles Grau-Braun
            new Color(0x54, 0x4C, 0x44),   // Asche: helleres Grau-Braun
            new Color(0xF0, 0x58, 0x18),   // Lava: gl&uuml;hendes Orange
            0.75f, 0.35f,
            0.10f, 0.60f, 0.10f, 12f),

    /**
     * Schichtvulkan — steil, symmetrisch, schmaler, scharfer Krater.
     */
    STRATO_CONE(
            12.0f, 6.5f, 0.30f, 0.16f, 0.16f, 0.24f,
            VolcanoShape.CONE_CRATER, 4, 5,
            new Color(0x2C, 0x28, 0x28),   // Gestein: fast schwarzes Grau
            new Color(0x50, 0x48, 0x44),   // Asche: mittleres Grau
            new Color(0xFC, 0x70, 0x20),   // Lava: helles Orange
            0.85f, 0.50f,
            0.08f, 0.58f, 0.14f, 18f),

    /**
     * Aschekegel — klein, sehr steil, lockeres Gestein.
     */
    CINDER_CONE(
            5.0f, 3.2f, 0.35f, 0.18f, 0.14f, 0.34f,
            VolcanoShape.CONE_CRATER, 4, 5,
            new Color(0x40, 0x2C, 0x24),   // Gestein: rotbraune Schlacke
            new Color(0x60, 0x48, 0x38),   // Asche: helles Rotbraun
            new Color(0xF8, 0x84, 0x30),   // Lava: warmes Orange
            0.70f, 0.55f,
            0.10f, 0.60f, 0.10f, 10f),

    /**
     * Lavadom — bauchige Extrusion, kein Krater, dicht von Rissadern durchzogen.
     */
    LAVA_DOME(
            5.5f, 4.5f, 0.0f, 0.0f, 0.0f, 0.22f,
            VolcanoShape.DOME, 4, 4,
            new Color(0x30, 0x28, 0x24),   // Gestein: dunkles Basaltbraun
            new Color(0x48, 0x3C, 0x34),   // Asche: mittleres Braun
            new Color(0xFC, 0x60, 0x18),   // Lava: kr&auml;ftiges Orange
            0.30f, 0.80f,
            0.10f, 0.56f, 0.16f, 20f),

    /**
     * Kraterrand-Wand — hoch, zerkl&uuml;ftet, kein Krater (Fragment eines Randes).
     */
    CALDERA_WALL(
            10.0f, 2.6f, 0.0f, 0.0f, 0.0f, 0.28f,
            VolcanoShape.WALL, 5, 6,
            new Color(0x26, 0x22, 0x20),   // Gestein: sehr dunkles Grau-Braun
            new Color(0x46, 0x40, 0x3A),   // Asche: helleres Grau
            new Color(0xF0, 0x60, 0x20),   // Lava: gl&uuml;hendes Orange (Adern)
            0.15f, 0.65f,
            0.08f, 0.54f, 0.12f, 16f),

    /**
     * Dampfschlot — klein, mit winzigem, hei&szlig;em Krater.
     */
    FUMAROLE_VENT(
            2.2f, 1.8f, 0.45f, 0.22f, 0.20f, 0.24f,
            VolcanoShape.CONE_CRATER, 4, 5,
            new Color(0x44, 0x3A, 0x30),   // Gestein: warmes Grau-Braun
            new Color(0x64, 0x54, 0x44),   // Asche: helles Braun
            new Color(0xFC, 0x94, 0x38),   // Lava: helles Orange-Gelb
            0.90f, 0.60f,
            0.12f, 0.58f, 0.12f, 14f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten (bis zum Kraterrand). */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Kraterrand-Radius relativ zur Basis (0 = kein Krater). */
    public final float rimFraction;

    /** Kraterboden-Radius relativ zur Basis (kleiner als {@link #rimFraction}). */
    public final float craterFloorFraction;

    /** Kratertiefe relativ zur Gesamth&ouml;he — wie weit der Boden unter den Rand sinkt. */
    public final float craterDepthFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final VolcanoShape volcanoShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /** Gesteinsfarbe (Basalt/Lavagestein). */
    public final Color rockColor;

    /** Aschefarbe (helleres Sekund&auml;rband, Fallout-Ascheschicht). */
    public final Color ashColor;

    /** Lavafarbe (Kraterboden und Rissadern, gl&uuml;hend). */
    public final Color lavaColor;

    /**
     * Gl&uuml;hst&auml;rke des Kraterbodens (0–1). Additiv, unabh&auml;ngig von
     * Lichtquellen — geschmolzenes Gestein leuchtet aus sich selbst.
     */
    public final float craterGlowStrength;

    /**
     * Gl&uuml;hst&auml;rke der Rissadern auf der Flanke (0–1). Feine, verzweigte
     * Sprenkel aus gl&uuml;hendem Gestein zwischen den Facetten.
     */
    public final float fissureGlowStrength;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Vulkanformation.
     * <ul>
     *   <li>{@code CONE_CRATER} — Kegel mit eingesenktem, gl&uuml;hendem Krater</li>
     *   <li>{@code DOME} — bauchige Extrusion ohne Krater</li>
     *   <li>{@code WALL} — hohe, zerkl&uuml;ftete Wand ohne Krater</li>
     * </ul>
     */
    public enum VolcanoShape { CONE_CRATER, DOME, WALL }

    // ---------------------------------------------------------------- Konstruktor

    VolcanoType(float height, float baseRadius, float rimFraction,
                float craterFloorFraction, float craterDepthFraction, float roughness,
                VolcanoShape volcanoShape, int octaves, int facetLevels,
                Color rockColor, Color ashColor, Color lavaColor,
                float craterGlowStrength, float fissureGlowStrength,
                float ambientK, float diffuseK, float specularK, float shininess) {
        this.height               = height;
        this.baseRadius           = baseRadius;
        this.rimFraction          = rimFraction;
        this.craterFloorFraction  = craterFloorFraction;
        this.craterDepthFraction  = craterDepthFraction;
        this.roughness            = roughness;
        this.volcanoShape         = volcanoShape;
        this.octaves              = octaves;
        this.facetLevels          = facetLevels;
        this.rockColor            = rockColor;
        this.ashColor             = ashColor;
        this.lavaColor            = lavaColor;
        this.craterGlowStrength   = craterGlowStrength;
        this.fissureGlowStrength  = fissureGlowStrength;
        this.ambientK             = ambientK;
        this.diffuseK             = diffuseK;
        this.specularK            = specularK;
        this.shininess            = shininess;
    }
}
