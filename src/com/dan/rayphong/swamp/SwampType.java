package com.dan.rayphong.swamp;

import java.awt.Color;

/**
 * <b>SwampType</b> — Sumpf-/Dschungelformationstyp-Enum f&uuml;r den prozeduralen
 * Feuchtgebiets-Generator.
 *
 * <p>Anders als {@link com.dan.rayphong.ice.IceType} (kristalliner Facettenbruch)
 * oder {@link com.dan.rayphong.canyon.CanyonType} (horizontale Sedimentschichtung)
 * geht es hier um <em>organisches</em> Material: Rinde, Wurzelholz, Moos, nasser
 * Schlamm. Die Geometrie nutzt daher bewusst <b>kein</b> {@link
 * com.dan.rayphong.TerrainFactory#faceted} — Holz und Moos brechen nicht entlang
 * ebener Fl&auml;chen, sondern wachsen knorrig und rund. Statt Facettierung
 * &uuml;berlagert {@link SwampMesh} zwei Rauschfrequenzen (grob + fein) f&uuml;r eine
 * h&ouml;ckrige, "knorrige" Oberfl&auml;che.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>MANGROVE</b> — Stelzwurzel-Stamm, weit ausladender Wurzelfu&szlig;</li>
 *   <li><b>CYPRESS_KNEE</b> — kurzer, bulliger Zypressenknie-Auswuchs</li>
 *   <li><b>MOSS_HUMMOCK</b> — niedriger, runder Moos&uuml;bel</li>
 *   <li><b>DEADWOOD_SNAG</b> — toter, abgebrochener Baumstumpf</li>
 *   <li><b>TERMITE_MOUND</b> — hoher, kegelf&ouml;rmiger Termitenh&uuml;gel</li>
 *   <li><b>BANYAN_ROOT</b> — verflochtener Luftwurzel-Pfeiler mit L&auml;ngsrippen</li>
 * </ul>
 *
 * @author com.dan
 */
public enum SwampType {

    /**
     * Mangrove — weit ausladender Stelzwurzel-Fu&szlig;, schlanker Stamm dar&uuml;ber.
     */
    MANGROVE(
            7.5f, 3.2f, 0.30f, 0.22f,
            SwampShape.BUTTRESS, 4, 3,
            new Color(0x4A, 0x38, 0x24),   // Rinde: nasses Dunkelbraun
            new Color(0x4C, 0x68, 0x30),   // Moos: gr&uuml;n-oliv
            new Color(0x1C, 0x18, 0x10),   // Schlamm/Wasserlinie: fast schwarz
            0.45f, 0.60f, 0.35f,
            0.14f, 0.62f, 0.22f, 24f),

    /**
     * Zypressenknie — kurz, bullig, knorrig, aus dem Wasser ragend.
     */
    CYPRESS_KNEE(
            2.8f, 1.6f, 0.55f, 0.34f,
            SwampShape.KNEE, 4, 4,
            new Color(0x54, 0x40, 0x28),   // Rinde: rotbraun
            new Color(0x58, 0x74, 0x38),   // Moos: helles Gr&uuml;n
            new Color(0x20, 0x1A, 0x10),   // Schlamm: schwarzbraun
            0.55f, 0.70f, 0.30f,
            0.16f, 0.64f, 0.18f, 16f),

    /**
     * Moos&uuml;bel — niedriger, runder H&uuml;gel, fast vollst&auml;ndig bemoost.
     */
    MOSS_HUMMOCK(
            1.8f, 3.5f, 0.10f, 0.16f,
            SwampShape.HUMMOCK, 3, 3,
            new Color(0x3C, 0x34, 0x20),   // Erde: dunkles Braun (kaum sichtbar)
            new Color(0x5C, 0x80, 0x38),   // Moos: sattes Gr&uuml;n
            new Color(0x18, 0x16, 0x0C),   // Schlamm: schwarz
            0.85f, 0.35f, 0.20f,
            0.18f, 0.68f, 0.10f, 10f),

    /**
     * Toter Baumstumpf — abgebrochen, splittrig, kaum Moos.
     */
    DEADWOOD_SNAG(
            9.0f, 1.5f, 0.55f, 0.30f,
            SwampShape.SNAG, 5, 5,
            new Color(0x5C, 0x4C, 0x36),   // Rinde: verwittertes Grau-Braun
            new Color(0x50, 0x60, 0x38),   // Moos: gedämpftes Gr&uuml;n
            new Color(0x1E, 0x18, 0x10),   // Schlamm: schwarzbraun
            0.20f, 0.30f, 0.15f,
            0.16f, 0.60f, 0.14f, 20f),

    /**
     * Termitenh&uuml;gel — hoher, erdiger Kegel mit feiner, wulstiger Textur.
     */
    TERMITE_MOUND(
            5.5f, 2.4f, 0.06f, 0.28f,
            SwampShape.MOUND, 5, 6,
            new Color(0x86, 0x5C, 0x34),   // Erde: rotbraune Lehmerde
            new Color(0x4A, 0x60, 0x2C),   // Moos: sp&auml;rliches Gr&uuml;n
            new Color(0x2C, 0x1E, 0x10),   // Schlamm: dunkelbraun
            0.15f, 0.20f, 0.10f,
            0.18f, 0.70f, 0.08f, 8f),

    /**
     * Banyan-Wurzelpfeiler — verflochten, mit kr&auml;ftigen L&auml;ngsrippen.
     */
    BANYAN_ROOT(
            8.5f, 2.6f, 0.65f, 0.24f,
            SwampShape.ROOT_TANGLE, 4, 5,
            new Color(0x46, 0x38, 0x22),   // Rinde: graubraun
            new Color(0x56, 0x70, 0x34),   // Moos: mittelgr&uuml;n
            new Color(0x1A, 0x16, 0x0E),   // Schlamm: schwarz
            0.50f, 0.55f, 0.28f,
            0.14f, 0.60f, 0.20f, 22f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion. */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final SwampShape swampShape;

    /** Grob-Rausch-Oktaven (H&ouml;ckerform). */
    public final int octaves;

    /** Fein-Rausch-Oktaven (knorrige Detailtextur, siehe {@link SwampMesh}). */
    public final int detailOctaves;

    /** Rindenfarbe (nasses Holz). */
    public final Color barkColor;

    /** Moosfarbe (patchy &uuml;berlagert). */
    public final Color mossColor;

    /** Schlamm-/Wasserlinienfarbe (dunkler Fu&szlig;bereich). */
    public final Color mudColor;

    /**
     * Moosbedeckung (0–1). Steuert Fl&auml;chenanteil und Deckkraft der
     * Moos-Flecken im {@link SwampShader}.
     */
    public final float mossCoverage;

    /**
     * N&auml;sse (0–1). Erh&ouml;ht Specular-Glanz nahe der Basis
     * (nasse, wasserbespritzte Rinde).
     */
    public final float wetness;

    /** Anteil der H&ouml;he, der als Schlamm-/Wasserlinienfarbe erscheint (0–1, von unten). */
    public final float mudFraction;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Sumpf-/Dschungelformation.
     * <ul>
     *   <li>{@code BUTTRESS} — ausladender Stelzwurzel-Fu&szlig;, schlanker Stamm</li>
     *   <li>{@code KNEE} — kurz, bullig, bulbös</li>
     *   <li>{@code HUMMOCK} — niedriger, runder H&uuml;gel</li>
     *   <li>{@code SNAG} — hoher, splittriger Stumpf ohne echte Spitze</li>
     *   <li>{@code MOUND} — hoher Kegel</li>
     *   <li>{@code ROOT_TANGLE} — zylindrisch mit kr&auml;ftigen L&auml;ngsrippen</li>
     * </ul>
     */
    public enum SwampShape { BUTTRESS, KNEE, HUMMOCK, SNAG, MOUND, ROOT_TANGLE }

    // ---------------------------------------------------------------- Konstruktor

    SwampType(float height, float baseRadius, float tipFraction, float roughness,
              SwampShape swampShape, int octaves, int detailOctaves,
              Color barkColor, Color mossColor, Color mudColor,
              float mossCoverage, float wetness, float mudFraction,
              float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.baseRadius    = baseRadius;
        this.tipFraction   = tipFraction;
        this.roughness     = roughness;
        this.swampShape    = swampShape;
        this.octaves       = octaves;
        this.detailOctaves = detailOctaves;
        this.barkColor     = barkColor;
        this.mossColor     = mossColor;
        this.mudColor      = mudColor;
        this.mossCoverage  = mossCoverage;
        this.wetness       = wetness;
        this.mudFraction   = mudFraction;
        this.ambientK      = ambientK;
        this.diffuseK      = diffuseK;
        this.specularK     = specularK;
        this.shininess     = shininess;
    }
}
