package com.dan.rayphong.jungle;

import java.awt.Color;

/**
 * <b>JungleTreeType</b> — Vegetationstyp-Enum f&uuml;r den Nebeldschungel.
 *
 * <p>Bewusst so nah wie m&ouml;glich an {@link com.dan.rayphong.forest.TreeType}
 * gehalten: dieselbe Idee (Stammh&ouml;he/-radien + Kronenform-Enum + zwei
 * Materialfarben), nur mit tropischen Kronenformen statt Nadelbaum/Laubbaum.
 * {@link JungleTreeMesh} leitet — genau wie {@link
 * com.dan.rayphong.forest.TreeMesh} — alle weiteren Proportionen &uuml;ber feste
 * Multiplikatoren aus {@link #trunkHeight} ab, statt zus&auml;tzliche Felder pro
 * Form einzuf&uuml;hren.</p>
 *
 * <p>Das eigentliche Signature-Merkmal sitzt nicht in der Baumgeometrie
 * selbst (die bleibt Forest-nah), sondern in der Kombination mit dem
 * Wetter-System: {@link JungleViewport} nutzt {@link
 * com.dan.rayphong.weather.FogParams}/{@link com.dan.rayphong.weather.FogRenderer}
 * f&uuml;r dichten, bodennahen Nebel und einen neuen {@link MistWispEmitter}
 * (Partikel, wie {@link com.dan.rayphong.weather.CloudEmitter}) f&uuml;r
 * zwischen den St&auml;mmen treibende Nebelschwaden.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>CANOPY_GIANT</b> — riesiger Regenwaldbaum, breite flache Krone</li>
 *   <li><b>GIANT_FERN</b> — Baumfarn, radial abstehende Wedel</li>
 *   <li><b>BANANA_PALM</b> — Bananenstaude, hoher schlanker Stamm mit Wedelb&uuml;schel</li>
 *   <li><b>LIANA_DRAPED_TREE</b> — Baum mit herabh&auml;ngenden Lianen</li>
 *   <li><b>STRANGLER_FIG</b> — Wurgefeige mit ausladendem Strebwurzel-Fu&szlig;</li>
 *   <li><b>UNDERSTORY_SHRUB</b> — niedriges Unterholzgeb&uuml;sch (Waldboden-F&uuml;llung)</li>
 * </ul>
 *
 * @author com.dan
 */
public enum JungleTreeType {

    /**
     * Riesiger Regenwaldbaum — hoch, breite, flache Schirmkrone.
     */
    CANOPY_GIANT(
            9.0f, 0.32f, 0.20f,
            JungleCrownShape.BROAD_CANOPY,
            new Color(0x1C, 0x6B, 0x2E),   // Krone: tiefes Dschungelgr&uuml;n
            new Color(0x4A, 0x38, 0x22),   // Rinde: graubraun
            new Color(0x14, 0x4E, 0x22)),  // Akzent: Schattenlaub

    /**
     * Baumfarn — kurzer Stamm, radial abstehende, leicht h&auml;ngende Wedel.
     */
    GIANT_FERN(
            2.2f, 0.14f, 0.09f,
            JungleCrownShape.FROND_CLUSTER,
            new Color(0x3E, 0x8F, 0x3A),   // Krone: helles Farngr&uuml;n
            new Color(0x3A, 0x2C, 0x18),   // Rinde: dunkles Faserbraun
            new Color(0x5C, 0xB0, 0x50)),  // Akzent: Wedel-Unterseite hell

    /**
     * Bananenstaude — hoher, d&uuml;nner Stamm, gro&szlig;e Wedel oben geb&uuml;ndelt.
     */
    BANANA_PALM(
            4.5f, 0.16f, 0.11f,
            JungleCrownShape.PALM_FROND,
            new Color(0x4C, 0xA2, 0x3E),   // Krone: sattes Blattgr&uuml;n
            new Color(0x6C, 0x7C, 0x50),   // Rinde: glatter grau-gr&uuml;ner Stamm
            new Color(0x8C, 0xC8, 0x60)),  // Akzent: junge Blattmitte

    /**
     * Lianenbaum — normale Krone, mehrere herabh&auml;ngende Lianen bis nahe an den Boden.
     */
    LIANA_DRAPED_TREE(
            7.5f, 0.26f, 0.17f,
            JungleCrownShape.DRAPED_CANOPY,
            new Color(0x2E, 0x7A, 0x34),   // Krone: mittleres Kronengr&uuml;n
            new Color(0x3E, 0x2E, 0x1A),   // Rinde: dunkles Braun
            new Color(0x5C, 0x6E, 0x2C)),  // Akzent: Lianenfarbe

    /**
     * W&uuml;rgefeige — dicker, ausladender Strebwurzel-Fu&szlig;, kleinere dichte Krone.
     */
    STRANGLER_FIG(
            6.0f, 0.42f, 0.16f,
            JungleCrownShape.ROOT_TANGLE_CANOPY,
            new Color(0x25, 0x6B, 0x2A),   // Krone: dichtes Dunkelgr&uuml;n
            new Color(0x8C, 0x8C, 0x78),   // Rinde: helle, glatte W&uuml;rgefeigen-Rinde
            new Color(0x5C, 0x4A, 0x2E)),  // Akzent: Wurzel-Schattierung

    /**
     * Unterholzgeb&uuml;sch — kaum Stamm, mehrere &uuml;berlappende Blattklumpen.
     */
    UNDERSTORY_SHRUB(
            1.0f, 0.10f, 0.08f,
            JungleCrownShape.SHRUB_CLUSTER,
            new Color(0x1E, 0x50, 0x24),   // Krone: dunkles Schattengr&uuml;n
            new Color(0x30, 0x24, 0x0E),   // Rinde: kurzer brauner Stiel
            new Color(0x4C, 0x8C, 0x3E));  // Akzent: hellere Blatth&ouml;hen

    // ---------------------------------------------------------------- Felder

    /** Stammh&ouml;he in Welt-Einheiten (Basis f&uuml;r alle abgeleiteten Ma&szlig;e). */
    public final float trunkHeight;

    /** Stammradius an der Basis. */
    public final float trunkRadiusBase;

    /** Stammradius an der Spitze. */
    public final float trunkRadiusTip;

    /** Kronenform — bestimmt welche Geometrie {@link JungleTreeMesh} erzeugt. */
    public final JungleCrownShape crownShape;

    /** Diffuse Farbe der Krone/Bl&auml;tter. */
    public final Color crownColor;

    /** Diffuse Farbe der Rinde. */
    public final Color barkColor;

    /**
     * Zweitfarbe — je nach Form Lianenfarbe (DRAPED_CANOPY), Wurzelschatten
     * (ROOT_TANGLE_CANOPY), Wedel-Unterseite (FROND_CLUSTER/PALM_FROND) oder
     * Blatth&ouml;he (SHRUB_CLUSTER/BROAD_CANOPY).
     */
    public final Color accentColor;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Kronenform-Klassifikation, die {@link JungleTreeMesh} als Dispatch-Schl&uuml;ssel nutzt.
     */
    public enum JungleCrownShape {
        BROAD_CANOPY, FROND_CLUSTER, PALM_FROND, DRAPED_CANOPY, ROOT_TANGLE_CANOPY, SHRUB_CLUSTER
    }

    // ---------------------------------------------------------------- Konstruktor

    JungleTreeType(float trunkHeight, float trunkRadiusBase, float trunkRadiusTip,
                   JungleCrownShape crownShape, Color crownColor, Color barkColor,
                   Color accentColor) {
        this.trunkHeight     = trunkHeight;
        this.trunkRadiusBase = trunkRadiusBase;
        this.trunkRadiusTip  = trunkRadiusTip;
        this.crownShape      = crownShape;
        this.crownColor      = crownColor;
        this.barkColor       = barkColor;
        this.accentColor     = accentColor;
    }
}
