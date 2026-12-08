package com.dan.rayphong.canyon;

import java.awt.Color;

/**
 * <b>CanyonType</b> — Sedimentgesteins-Formationstyp-Enum f&uuml;r den prozeduralen
 * Canyon-/Mesa-Generator.
 *
 * <p>Anders als {@link com.dan.rayphong.rock.RockType} (einzelner verwitterter
 * Findling) oder {@link com.dan.rayphong.ice.IceType} (Kristallbruch) geht es
 * hier um <em>geschichtetes</em> Gestein: horizontale Sediment-B&auml;nder,
 * die beim Erodieren freigelegt werden. Der {@link CanyonShader} legt diese
 * B&auml;nder als scharfe, welt-Y-gebundene Streifen &uuml;ber die Fl&auml;che —
 * unabh&auml;ngig von der Rotation der Formation, genau wie echte Schichtung.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>MESA</b> — breites, hochebenenartiges Plateau mit senkrechten W&auml;nden</li>
 *   <li><b>BUTTE</b> — schmalerer, turmartiger Tafelberg</li>
 *   <li><b>HOODOO</b> — d&uuml;nne S&auml;ule mit ausladender Deckplatte (Caprock)</li>
 *   <li><b>FIN</b> — d&uuml;nne, hohe Gesteinsflosse (Canyon-Wand-Fragment)</li>
 *   <li><b>CHIMNEY</b> — sehr schmale, fast gerade erodierte S&auml;ule</li>
 *   <li><b>TERRACE</b> — breiter, gestufter Hang mit sichtbaren Schicht-Absätzen</li>
 * </ul>
 *
 * @author com.dan
 */
public enum CanyonType {

    /**
     * Mesa — riesiges, flaches Plateau, fast senkrechte Klippen.
     */
    MESA(
            9.0f, 10.0f, 0.92f, 0.16f,
            CanyonShape.MESA_SHAPE, 3, 4,
            new Color(0xB4, 0x5A, 0x2E),   // Sandstein prim&auml;r: Ziegelrot-Orange
            new Color(0xD8, 0x9A, 0x54),   // Sandstein sekund&auml;r: Ocker
            new Color(0xE8, 0xDC, 0xB8),   // Caprock: helles Beige
            new Color(0x38, 0x1C, 0x10),   // Risse/Varnish: Dunkelbraun
            8, 0.35f, 0.45f,
            0.16f, 0.66f, 0.12f, 18f),

    /**
     * Butte — schmalerer, turmartiger Tafelberg.
     */
    BUTTE(
            11.0f, 5.5f, 0.85f, 0.20f,
            CanyonShape.MESA_SHAPE, 4, 5,
            new Color(0xA8, 0x4E, 0x28),   // Prim&auml;r: dunkleres Ziegelrot
            new Color(0xC8, 0x88, 0x48),   // Sekund&auml;r: warmes Ocker
            new Color(0xE0, 0xD0, 0xA8),   // Caprock: Sandbeige
            new Color(0x30, 0x16, 0x0C),   // Risse: Dunkelbraun
            9, 0.40f, 0.50f,
            0.14f, 0.64f, 0.14f, 22f),

    /**
     * Hoodoo — d&uuml;nne S&auml;ule mit ausladender, balancierter Deckplatte.
     */
    HOODOO(
            8.0f, 2.2f, 1.15f, 0.22f,
            CanyonShape.HOODOO_SHAPE, 4, 5,
            new Color(0xBC, 0x66, 0x38),   // Prim&auml;r: helles Terrakotta
            new Color(0xE0, 0xA8, 0x68),   // Sekund&auml;r: Sandgelb
            new Color(0xEE, 0xE2, 0xC4),   // Caprock: fast wei&szlig;es Beige
            new Color(0x40, 0x22, 0x14),   // Risse: Braun
            10, 0.30f, 0.55f,
            0.16f, 0.68f, 0.16f, 26f),

    /**
     * Fin — d&uuml;nne, hohe Gesteinsflosse, wie ein Fragment einer Canyon-Wand.
     */
    FIN(
            10.0f, 1.6f, 0.35f, 0.18f,
            CanyonShape.FIN_SHAPE, 4, 6,
            new Color(0x9C, 0x46, 0x24),   // Prim&auml;r: dunkles Rostrot
            new Color(0xC0, 0x80, 0x44),   // Sekund&auml;r: Ocker
            new Color(0xD8, 0xC8, 0xA0),   // Caprock: Beige
            new Color(0x28, 0x12, 0x0A),   // Risse: sehr dunkel
            11, 0.25f, 0.40f,
            0.12f, 0.62f, 0.10f, 16f),

    /**
     * Chimney — sehr schmale, fast gerade erodierte S&auml;ule.
     */
    CHIMNEY(
            9.5f, 1.2f, 0.75f, 0.24f,
            CanyonShape.CHIMNEY_SHAPE, 4, 4,
            new Color(0xA8, 0x50, 0x2A),   // Prim&auml;r: Terrakotta
            new Color(0xD0, 0x94, 0x54),   // Sekund&auml;r: Sandton
            new Color(0xE4, 0xD6, 0xB0),   // Caprock: helles Beige
            new Color(0x34, 0x1A, 0x0E),   // Risse: Braun
            9, 0.28f, 0.42f,
            0.14f, 0.66f, 0.12f, 20f),

    /**
     * Terrace — breiter Hang mit deutlich sichtbaren Schicht-Absätzen.
     */
    TERRACE(
            6.0f, 9.0f, 0.40f, 0.12f,
            CanyonShape.TERRACE_SHAPE, 3, 5,
            new Color(0xB0, 0x5C, 0x30),   // Prim&auml;r: Ziegelrot
            new Color(0xDC, 0xA4, 0x60),   // Sekund&auml;r: Sandocker
            new Color(0xEC, 0xE0, 0xBC),   // Caprock: Beige
            new Color(0x3C, 0x20, 0x12),   // Risse: Braun
            7, 0.32f, 0.30f,
            0.18f, 0.68f, 0.10f, 14f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion relativ zur Basis (&gt;1 = ausladend, Caprock). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final CanyonShape canyonShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Facetten-Stufen (siehe {@link com.dan.rayphong.TerrainFactory#faceted}). */
    public final int facetLevels;

    /** Sediment-Prim&auml;rfarbe (dominantes Band). */
    public final Color primaryColor;

    /** Sediment-Sekund&auml;rfarbe (alternierendes Band). */
    public final Color secondaryColor;

    /** Caprock-/Deckschicht-Farbe (oberste, widerstandsf&auml;higere Schicht). */
    public final Color caprockColor;

    /** Farbe der Risse und der Desert-Varnish-Schlieren. */
    public final Color crackColor;

    /**
     * Anzahl horizontaler Sediment-B&auml;nder &uuml;ber die volle H&ouml;he.
     * Mehr B&auml;nder = feinere Schichtung.
     */
    public final int bandCount;

    /** Anteil der H&ouml;he, der als Caprock-Farbe erscheint (0–1, von oben). */
    public final float caprockFraction;

    /**
     * St&auml;rke der Desert-Varnish-Schlieren (0–1) — dunkle, vertikale
     * Erosionsstreifen auf steilen Fl&auml;chen.
     */
    public final float varnishStrength;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Canyon-/Mesa-Formation.
     * <ul>
     *   <li>{@code MESA_SHAPE} — breites/schmales Plateau, senkrechte W&auml;nde</li>
     *   <li>{@code HOODOO_SHAPE} — schmale S&auml;ule mit ausladender Deckplatte</li>
     *   <li>{@code FIN_SHAPE} — d&uuml;nne, hohe Flosse</li>
     *   <li>{@code CHIMNEY_SHAPE} — sehr schmale, gerade S&auml;ule</li>
     *   <li>{@code TERRACE_SHAPE} — gestufter Hang</li>
     * </ul>
     */
    public enum CanyonShape { MESA_SHAPE, HOODOO_SHAPE, FIN_SHAPE, CHIMNEY_SHAPE, TERRACE_SHAPE }

    // ---------------------------------------------------------------- Konstruktor

    CanyonType(float height, float baseRadius, float tipFraction, float roughness,
               CanyonShape canyonShape, int octaves, int facetLevels,
               Color primaryColor, Color secondaryColor, Color caprockColor, Color crackColor,
               int bandCount, float caprockFraction, float varnishStrength,
               float ambientK, float diffuseK, float specularK, float shininess) {
        this.height          = height;
        this.baseRadius      = baseRadius;
        this.tipFraction     = tipFraction;
        this.roughness       = roughness;
        this.canyonShape     = canyonShape;
        this.octaves         = octaves;
        this.facetLevels     = facetLevels;
        this.primaryColor    = primaryColor;
        this.secondaryColor  = secondaryColor;
        this.caprockColor    = caprockColor;
        this.crackColor      = crackColor;
        this.bandCount       = bandCount;
        this.caprockFraction = caprockFraction;
        this.varnishStrength = varnishStrength;
        this.ambientK        = ambientK;
        this.diffuseK        = diffuseK;
        this.specularK       = specularK;
        this.shininess       = shininess;
    }
}
