package com.dan.rayphong.coral;

import java.awt.Color;

/**
 * <b>CoralType</b> — Korallenriff-Formationstyp-Enum f&uuml;r den prozeduralen
 * Unterwasser-Generator.
 *
 * <p>Von allen bisherigen Biomen ({@link com.dan.rayphong.ice.IceType} Kristall,
 * {@link com.dan.rayphong.canyon.CanyonType} Sedimentschichtung,
 * {@link com.dan.rayphong.swamp.SwampType} organisches Rankenwerk) unterscheidet
 * sich dieses am st&auml;rksten farblich: lebendes Gewebe statt Gestein/Holz,
 * mit leuchtenden Polypen-Spitzen und feiner Punkt-Textur (Polypen) statt
 * Flecken oder B&auml;ndern.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>STAGHORN</b> — verzweigte, geweihartige &Auml;ste</li>
 *   <li><b>BRAIN_CORAL</b> — runde Kuppel mit hirnartigen Furchen</li>
 *   <li><b>TABLE_CORAL</b> — schmaler Stiel, weite flache Tischplatte</li>
 *   <li><b>SEA_FAN</b> — d&uuml;nne, spitzenartige F&auml;cherwand (Gorgonie)</li>
 *   <li><b>TUBE_SPONGE</b> — hohes, r&ouml;hrenf&ouml;rmiges Schwamm-B&uuml;ndel</li>
 *   <li><b>ANEMONE_ROCK</b> — bewachsener Felsen, dicht mit Tentakel-Noppen</li>
 * </ul>
 *
 * @author com.dan
 */
public enum CoralType {

    /**
     * Geweihkoralle — verzweigt, spitz zulaufende &Auml;ste, kr&auml;ftiges Orange.
     */
    STAGHORN(
            5.5f, 2.0f, 0.06f, 0.42f,
            CoralShape.BRANCH, 5,
            new Color(0xE0, 0x74, 0x30),   // Prim&auml;r: kr&auml;ftiges Orange
            new Color(0xFC, 0xD8, 0x60),   // Spitzen: leuchtendes Gelb
            new Color(0xF0, 0xB0, 0x88),   // Polypen: blasses Lachs
            new Color(0x50, 0x48, 0x3C),   // Basis/Halt: Riffgestein-Grau
            0.30f, 0.55f, 0.50f,
            0.16f, 0.62f, 0.24f, 28f),

    /**
     * Hirnkoralle — massive Kuppel mit gewundenen Furchen.
     */
    BRAIN_CORAL(
            2.6f, 3.2f, 0.85f, 0.14f,
            CoralShape.BRAIN, 4,
            new Color(0x94, 0x5C, 0xB0),   // Prim&auml;r: Violett
            new Color(0xD4, 0xA8, 0xE8),   // Spitzen: helles Lavendel
            new Color(0xC0, 0x88, 0xD8),   // Polypen: Rosa-Lila
            new Color(0x48, 0x3C, 0x50),   // Basis: dunkles Riffgestein
            0.12f, 0.30f, 0.30f,
            0.18f, 0.68f, 0.14f, 16f),

    /**
     * Tischkoralle — schmaler Stiel, weit ausladende, flache Krone.
     */
    TABLE_CORAL(
            3.5f, 1.6f, 2.60f, 0.16f,
            CoralShape.TABLE, 4,
            new Color(0xD8, 0x94, 0x38),   // Prim&auml;r: Goldocker
            new Color(0xFC, 0xE8, 0x90),   // Spitzen: helles Gelb (Rand)
            new Color(0xE8, 0xC0, 0x70),   // Polypen: Sandgelb
            new Color(0x50, 0x48, 0x3C),   // Basis: Riffgestein
            0.18f, 0.45f, 0.35f,
            0.16f, 0.64f, 0.18f, 20f),

    /**
     * Seef&auml;cher — d&uuml;nne, spitzenartige Wand (Gorgonie), leicht transluzent.
     */
    SEA_FAN(
            5.0f, 2.4f, 0.20f, 0.30f,
            CoralShape.FAN, 5,
            new Color(0xC0, 0x40, 0x78),   // Prim&auml;r: kr&auml;ftiges Pink
            new Color(0xF8, 0xB0, 0xD0),   // Spitzen: helles Rosa
            new Color(0xE0, 0x88, 0xB4),   // Polypen: mittleres Rosa
            new Color(0x44, 0x3C, 0x44),   // Basis: Riffgestein
            0.35f, 0.70f, 0.40f,
            0.12f, 0.55f, 0.30f, 34f),

    /**
     * R&ouml;hrenschwamm — hohes B&uuml;ndel schlanker, hohler R&ouml;hren.
     */
    TUBE_SPONGE(
            6.5f, 1.3f, 0.90f, 0.22f,
            CoralShape.TUBE, 4,
            new Color(0x38, 0x84, 0xA8),   // Prim&auml;r: Petrolblau
            new Color(0x90, 0xE0, 0xD8),   // Spitzen: helles Zyan (M&uuml;ndung)
            new Color(0x60, 0xB0, 0xC0),   // Polypen: mittleres T&uuml;rkis
            new Color(0x3C, 0x40, 0x44),   // Basis: dunkles Riffgestein
            0.22f, 0.40f, 0.25f,
            0.14f, 0.58f, 0.22f, 24f),

    /**
     * Anemonenfelsen — bewachsener Fels, dicht mit weichen Tentakel-Noppen.
     */
    ANEMONE_ROCK(
            2.2f, 3.6f, 0.75f, 0.20f,
            CoralShape.ANEMONE, 5,
            new Color(0x48, 0xA0, 0x78),   // Prim&auml;r: Seegr&uuml;n
            new Color(0xB0, 0xF0, 0xC8),   // Spitzen: leuchtendes Mintgr&uuml;n
            new Color(0x80, 0xD0, 0xA0),   // Polypen: helles Gr&uuml;n
            new Color(0x40, 0x44, 0x3C),   // Basis: Riffgestein
            0.45f, 0.50f, 0.45f,
            0.18f, 0.66f, 0.16f, 14f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /**
     * Gipfelradius-Fraktion relativ zur Basis. &gt;1 = ausladend
     * (Tischkoralle), &lt;1 = spitz zulaufend (Geweihkoralle).
     */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final CoralShape coralShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Prim&auml;rfarbe des Korallengewebes. */
    public final Color primaryColor;

    /** Leuchtende Spitzenfarbe (Polypen-Enden, aktives Wachstum). */
    public final Color tipColor;

    /** Polypen-Punktfarbe (feine Stipple-Textur). */
    public final Color speckleColor;

    /** Basis-/Halt-Farbe (Riffgestein am Fu&szlig;, unbewachsen). */
    public final Color baseRockColor;

    /** Anteil der H&ouml;he, der als Riffgestein-Basis erscheint (0–1, von unten). */
    public final float baseRockFraction;

    /** Anteil der H&ouml;he, der zur leuchtenden Spitzenfarbe &uuml;berblendet (0–1, von oben). */
    public final float tipGlowFraction;

    /**
     * St&auml;rke des Randglanzes (Pseudo-Transluzenz d&uuml;nnen Korallengewebes),
     * analog zu {@link com.dan.rayphong.ice.IceType#rimGlow}.
     */
    public final float translucency;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Korallenformation.
     * <ul>
     *   <li>{@code BRANCH} — verzweigt, spitz zulaufend</li>
     *   <li>{@code BRAIN} — runde Kuppel</li>
     *   <li>{@code TABLE} — schmaler Stiel, weite flache Krone</li>
     *   <li>{@code FAN} — d&uuml;nne, hohe Wand</li>
     *   <li>{@code TUBE} — hohe, schlanke R&ouml;hre</li>
     *   <li>{@code ANEMONE} — rundlich, dicht genoppt</li>
     * </ul>
     */
    public enum CoralShape { BRANCH, BRAIN, TABLE, FAN, TUBE, ANEMONE }

    // ---------------------------------------------------------------- Konstruktor

    CoralType(float height, float baseRadius, float tipFraction, float roughness,
              CoralShape coralShape, int octaves,
              Color primaryColor, Color tipColor, Color speckleColor, Color baseRockColor,
              float baseRockFraction, float tipGlowFraction, float translucency,
              float ambientK, float diffuseK, float specularK, float shininess) {
        this.height           = height;
        this.baseRadius       = baseRadius;
        this.tipFraction      = tipFraction;
        this.roughness        = roughness;
        this.coralShape       = coralShape;
        this.octaves          = octaves;
        this.primaryColor     = primaryColor;
        this.tipColor         = tipColor;
        this.speckleColor     = speckleColor;
        this.baseRockColor    = baseRockColor;
        this.baseRockFraction = baseRockFraction;
        this.tipGlowFraction  = tipGlowFraction;
        this.translucency     = translucency;
        this.ambientK         = ambientK;
        this.diffuseK         = diffuseK;
        this.specularK        = specularK;
        this.shininess        = shininess;
    }
}
