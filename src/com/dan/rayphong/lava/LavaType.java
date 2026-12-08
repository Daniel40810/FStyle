package com.dan.rayphong.lava;

import java.awt.Color;

/**
 * <b>LavaType</b> — sechs Lava-/Vulkan-Formationstypen f&uuml;r den RayPhong-Renderer.
 *
 * <p>Jeder Typ beschreibt Geometrie (H&ouml;he, Radius, Profil, Rauheit),
 * Oberfl&auml;che (Krusten-, Glut-, Felsfarbe) und thermische Eigenschaften
 * (Hitzeintensit&auml;t, Rissdichte).</p>
 *
 * <ul>
 *   <li><b>PAHOEHOE</b> — glatte, seilartige Stricklava</li>
 *   <li><b>AA_FLOW</b> — raue, schroff-zerklüftete Aa-Lava</li>
 *   <li><b>PILLOW_LAVA</b> — kissenf&ouml;rmige Lavaw&uuml;lste</li>
 *   <li><b>LAVA_DOME</b> — z&auml;hfl&uuml;ssige Vulkankuppe</li>
 *   <li><b>OBSIDIAN_FLOW</b> — glatter, glasiger Obsidianstrom</li>
 *   <li><b>BASALT_COLUMN</b> — s&auml;ulenf&ouml;rmiger Basalt</li>
 * </ul>
 *
 * @author com.dan
 */
public enum LavaType {

    // --------------------------------------------------------------------- Typen

    /** Glatte Stricklava mit weichem Profil und leuchtenden Rissen. */
    PAHOEHOE(
            /* height */ 2.0f, /* baseRadius */ 5.0f, /* tipFraction */ 0.30f,
            /* roughness */ 0.10f, LavaShape.ROPY, /* octaves */ 3,
            new Color(0x1A, 0x14, 0x10),   // crustColor — dunkle Kruste
            new Color(0xFF, 0x60, 0x10),   // glowColor — orange Glut
            new Color(0x30, 0x28, 0x22),   // rockColor — dunkler Fels
            /* heatIntensity */ 0.70f, /* crackDensity */ 0.60f,
            0.22f, 0.72f, 0.08f, 12f),

    /** Raue, zerklüftete Aa-Lava mit starker Glutanzeige. */
    AA_FLOW(
            3.0f, 4.5f, 0.20f,
            0.50f, LavaShape.JAGGED, 5,
            new Color(0x22, 0x18, 0x12),
            new Color(0xFF, 0x44, 0x00),
            new Color(0x38, 0x2C, 0x24),
            0.85f, 0.80f,
            0.20f, 0.74f, 0.06f, 8f),

    /** Kissenlava — runde, bauchige Formen mit mildem Leuchten. */
    PILLOW_LAVA(
            2.5f, 4.0f, 0.40f,
            0.18f, LavaShape.BULBOUS, 3,
            new Color(0x20, 0x1A, 0x16),
            new Color(0xE0, 0x50, 0x08),
            new Color(0x34, 0x2A, 0x22),
            0.50f, 0.45f,
            0.24f, 0.70f, 0.10f, 16f),

    /** Vulkankuppe — massiver Dom mit breiter Basis und tiefen Rissen. */
    LAVA_DOME(
            4.5f, 6.0f, 0.25f,
            0.30f, LavaShape.DOME, 4,
            new Color(0x28, 0x20, 0x18),
            new Color(0xFF, 0x30, 0x00),
            new Color(0x3C, 0x30, 0x26),
            0.60f, 0.55f,
            0.20f, 0.72f, 0.08f, 10f),

    /** Obsidianstrom — glatt, glasig, starker Specular. */
    OBSIDIAN_FLOW(
            1.8f, 5.5f, 0.35f,
            0.08f, LavaShape.GLASSY, 2,
            new Color(0x10, 0x0E, 0x10),
            new Color(0xC0, 0x40, 0x10),
            new Color(0x18, 0x14, 0x18),
            0.30f, 0.35f,
            0.18f, 0.58f, 0.30f, 60f),

    /** Basalts&auml;ulen — kantig, stufig, minimale Glut. */
    BASALT_COLUMN(
            3.5f, 3.5f, 0.15f,
            0.22f, LavaShape.COLUMNAR, 4,
            new Color(0x2A, 0x26, 0x24),
            new Color(0xA0, 0x30, 0x08),
            new Color(0x3A, 0x34, 0x30),
            0.25f, 0.30f,
            0.22f, 0.74f, 0.06f, 14f);

    // --------------------------------------------------------------------- Formtypen

    /** Profilform f&uuml;r den Mesh-Generator. */
    public enum LavaShape {
        /** Glatte Seile (Pahoehoe). */
        ROPY,
        /** Zerklüftete Scherben (Aa). */
        JAGGED,
        /** Bauchige Kissen (Pillow). */
        BULBOUS,
        /** Massiver Kuppel-Dom. */
        DOME,
        /** Glatter Glasstrom (Obsidian). */
        GLASSY,
        /** Stufige S&auml;ulen (Basalt). */
        COLUMNAR
    }

    // --------------------------------------------------------------------- Felder

    /** Typische H&ouml;he der Formation (Welt-Einheiten). */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Spitzenfraktion (0 = flach, 1 = spitz). */
    public final float tipFraction;

    /** Rauheit f&uuml;r Displacement (0 = glatt, 1 = extrem). */
    public final float roughness;

    /** Profilform. */
    public final LavaShape lavaShape;

    /** Noise-Oktaven. */
    public final int octaves;

    /** Krustfarbe (erstarrte Oberfl&auml;che). */
    public final Color crustColor;

    /** Glutfarbe (hei&szlig;e Risse/Adern). */
    public final Color glowColor;

    /** Felsfarbe (steile Stellen). */
    public final Color rockColor;

    /** Hitzeintensit&auml;t: wie stark die Glut durchscheint (0–1). */
    public final float heatIntensity;

    /** Rissdichte: wie viele Glutrisse (0–1). */
    public final float crackDensity;

    // Phong
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // --------------------------------------------------------------------- Konstruktor

    LavaType(float height, float baseRadius, float tipFraction,
             float roughness, LavaShape lavaShape, int octaves,
             Color crustColor, Color glowColor, Color rockColor,
             float heatIntensity, float crackDensity,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.baseRadius    = baseRadius;
        this.tipFraction   = tipFraction;
        this.roughness     = roughness;
        this.lavaShape     = lavaShape;
        this.octaves       = octaves;
        this.crustColor    = crustColor;
        this.glowColor     = glowColor;
        this.rockColor     = rockColor;
        this.heatIntensity = heatIntensity;
        this.crackDensity  = crackDensity;
        this.ambientK      = ambientK;
        this.diffuseK      = diffuseK;
        this.specularK     = specularK;
        this.shininess     = shininess;
    }
}
