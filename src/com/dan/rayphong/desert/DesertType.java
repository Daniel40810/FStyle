package com.dan.rayphong.desert;

import java.awt.Color;

/**
 * <b>DesertType</b> — D&uuml;nentyp-Enum f&uuml;r den prozeduralen W&uuml;sten-Generator.
 *
 * <p>Jeder Typ definiert die D&uuml;nengeometrie (H&ouml;he, Basisradius, Profilform),
 * die Oberfl&auml;chen-Rauheit und drei Farben (Sand, Schattenseite, Fels).
 * Zus&auml;tzlich steuern {@link #windRippleStrength} und {@link #sandCoverage}
 * den {@link DesertShader}: Windrippel und Sand/Fels-Verteilung.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>BARCHAN</b> — Sicheld&uuml;ne, halbmondf&ouml;rmig, klassisch</li>
 *   <li><b>STAR_DUNE</b> — Sternd&uuml;ne, hoch, mehrere Grate</li>
 *   <li><b>SEIF</b> — Längsd&uuml;ne, schmal und lang</li>
 *   <li><b>TRANSVERSE</b> — Querd&uuml;ne, breite Wellenk&auml;mme</li>
 *   <li><b>SAND_SEA</b> — Erg, weite flache Sandwellen</li>
 *   <li><b>ROCKY_DESERT</b> — Felswüste (Hamada), wenig Sand, viel Gestein</li>
 * </ul>
 *
 * @author com.dan
 */
public enum DesertType {

    /**
     * Sicheld&uuml;ne — halbmondf&ouml;rmig, steile Leeseite, glatter Luv.
     */
    BARCHAN(
            5.0f, 6.0f, 0.08f, 0.14f,
            DuneShape.CRESCENT, 3,
            new Color(0xD4, 0xB8, 0x82),   // Sand: warmes Gold
            new Color(0x8A, 0x72, 0x52),   // Schatten: dunkles Braun
            new Color(0x7A, 0x6E, 0x5E),   // Fels: grau-braun
            0.65f, 0.92f,
            0.16f, 0.76f, 0.06f, 10f),

    /**
     * Sternd&uuml;ne — hoch, sternf&ouml;rmige Grate, rau.
     */
    STAR_DUNE(
            8.0f, 7.0f, 0.10f, 0.22f,
            DuneShape.STAR, 4,
            new Color(0xC8, 0xA8, 0x70),   // Sand: tiefgold
            new Color(0x7E, 0x64, 0x44),   // Schatten: rotbraun
            new Color(0x6A, 0x5E, 0x4E),   // Fels: dunkelbraun
            0.70f, 0.85f,
            0.14f, 0.72f, 0.08f, 14f),

    /**
     * L&auml;ngsd&uuml;ne (Seif) — schmal, lang, vom Wind geformt.
     */
    SEIF(
            4.5f, 4.0f, 0.06f, 0.16f,
            DuneShape.LINEAR, 3,
            new Color(0xDC, 0xC0, 0x88),   // Sand: helles Gold
            new Color(0x96, 0x7C, 0x58),   // Schatten: mittelbraun
            new Color(0x82, 0x76, 0x64),   // Fels: warm-grau
            0.60f, 0.90f,
            0.18f, 0.74f, 0.05f, 8f),

    /**
     * Querd&uuml;ne — breite, parallele Wellenkämme.
     */
    TRANSVERSE(
            3.5f, 8.0f, 0.12f, 0.12f,
            DuneShape.WAVE, 2,
            new Color(0xE0, 0xC4, 0x90),   // Sand: sanftes Beige
            new Color(0x90, 0x78, 0x56),   // Schatten: warmes Braun
            new Color(0x78, 0x6C, 0x5A),   // Fels: sandstein
            0.55f, 0.95f,
            0.16f, 0.78f, 0.04f, 6f),

    /**
     * Erg (Sandmeer) — weite, flache, sanft rollende D&uuml;nen.
     */
    SAND_SEA(
            2.5f, 10.0f, 0.14f, 0.08f,
            DuneShape.ROLLING, 2,
            new Color(0xE8, 0xD0, 0x9C),   // Sand: hell-beige
            new Color(0xA0, 0x88, 0x64),   // Schatten: blass-braun
            new Color(0x88, 0x7C, 0x6A),   // Fels: hell-grau
            0.45f, 0.98f,
            0.18f, 0.80f, 0.03f, 4f),

    /**
     * Felsw&uuml;ste (Hamada) — flach, rau, viel Gestein, wenig Sand.
     */
    ROCKY_DESERT(
            2.0f, 5.0f, 0.10f, 0.28f,
            DuneShape.FLAT, 4,
            new Color(0xB8, 0x9E, 0x74),   // Sand: staubig
            new Color(0x6E, 0x5A, 0x40),   // Schatten: dunkel
            new Color(0x5C, 0x52, 0x44),   // Fels: dunkles Gestein
            0.80f, 0.40f,
            0.20f, 0.70f, 0.06f, 12f);

    // ---------------------------------------------------------------- Felder

    /** D&uuml;nenh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion (0 = spitz, 0.14 = gerundet). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung (0 = glatt, 0.3 = stark). */
    public final float roughness;

    /** Profilform. */
    public final DuneShape duneShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Sand-Farbe (Sonnenseite). */
    public final Color sandColor;

    /** Schattenfarbe (Leeseite, dunklerer Ton). */
    public final Color shadowColor;

    /** Felsfarbe (steile Stellen, freiliegendes Gestein). */
    public final Color rockColor;

    /**
     * Wind-Rippel-St&auml;rke (0–1). Steuert die Sichtbarkeit
     * feiner Sine-Wellen auf der Sandoberfl&auml;che.
     */
    public final float windRippleStrength;

    /**
     * Sand-Bedeckungsgrad (0–1). Bestimmt, wie viel der Fl&auml;che
     * Sand vs. freiliegendes Gestein ist. 1 = reiner Sand.
     */
    public final float sandCoverage;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der D&uuml;ne.
     * <ul>
     *   <li>{@code CRESCENT} — Sichel (Barchan)</li>
     *   <li>{@code STAR} — sternf&ouml;rmig mit Graten</li>
     *   <li>{@code LINEAR} — langgestreckter Kamm (Seif)</li>
     *   <li>{@code WAVE} — breite Wellenform (Querd&uuml;ne)</li>
     *   <li>{@code ROLLING} — sanft rollend (Erg)</li>
     *   <li>{@code FLAT} — flach, rau (Felsw&uuml;ste)</li>
     * </ul>
     */
    public enum DuneShape { CRESCENT, STAR, LINEAR, WAVE, ROLLING, FLAT }

    // ---------------------------------------------------------------- Konstruktor

    DesertType(float height, float baseRadius, float tipFraction,
              float roughness, DuneShape duneShape, int octaves,
              Color sandColor, Color shadowColor, Color rockColor,
              float windRippleStrength, float sandCoverage,
              float ambientK, float diffuseK, float specularK, float shininess) {
        this.height             = height;
        this.baseRadius         = baseRadius;
        this.tipFraction        = tipFraction;
        this.roughness          = roughness;
        this.duneShape          = duneShape;
        this.octaves            = octaves;
        this.sandColor          = sandColor;
        this.shadowColor        = shadowColor;
        this.rockColor          = rockColor;
        this.windRippleStrength = windRippleStrength;
        this.sandCoverage       = sandCoverage;
        this.ambientK           = ambientK;
        this.diffuseK           = diffuseK;
        this.specularK          = specularK;
        this.shininess          = shininess;
    }
}
