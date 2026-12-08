package com.dan.rayphong.forest;

import java.awt.Color;

/**
 * Baumtyp-Enum für den prozeduralen Wald-Generator.
 *
 * <p>Jeder Typ trägt seine geometrischen Grundparameter (Stammhöhe, Radien) sowie
 * die Material-Farben für Krone und Rinde. {@link TreeMesh} liest diese Felder, um
 * geometriespezifische Mesh-Strukturen zu erzeugen — Nadelbaum-Kegeltiers vs.
 * Laubbaum-Kugelkrone.</p>
 *
 * @author com.dan
 */
public enum TreeType {

    /**
     * Fichte — schlanke Kegeltiers übereinander, dunkles Tannen-Grün.
     * Typisch für nördliche Mischwälder.
     */
    FIR(5.5f, 0.20f, 0.08f,
            CrownShape.CONES,
            new Color(0x14, 0x52, 0x18),   // dunkelgrün
            new Color(0x3A, 0x1E, 0x0A)),   // dunkle Rinde

    /**
     * Eiche — breite Kugelkrone, mittlere Höhe, kräftige Rinde.
     */
    OAK(4.5f, 0.28f, 0.16f,
            CrownShape.SPHERE,
            new Color(0x2D, 0x7A, 0x2A),   // sattgrün
            new Color(0x50, 0x2C, 0x12)),   // braune Rinde

    /**
     * Birke — hoher schlanker Stamm, lockere Kugelkrone, helle Rinde.
     */
    BIRCH(6.5f, 0.13f, 0.08f,
            CrownShape.SPHERE,
            new Color(0x40, 0x90, 0x38),   // hellgrün
            new Color(0xCC, 0xC8, 0xBC)),   // weiß-graue Birkenrinde

    /**
     * Kiefer — sehr hoher Stamm, schmale Schirmkrone oben, rötliche Rinde.
     */
    PINE(7.5f, 0.22f, 0.10f,
            CrownShape.CONES,
            new Color(0x24, 0x60, 0x22),   // blaugrün
            new Color(0x66, 0x32, 0x18)),   // rötlich-braune Kiefernrinde

    /**
     * Akazie — kurzer, d&uuml;nner Stamm, breite, staubig-gr&uuml;ne Kugelkrone.
     * Nutzt dieselbe {@code SPHERE}-Krone wie Eiche/Birke; die stilisiert
     * runde statt schirmf&ouml;rmig-flache Silhouette ist ein bewusster
     * Kompromiss, um {@link TreeMesh} nicht anfassen zu m&uuml;ssen — bei
     * sp&auml;rlicher Streuung &uuml;ber weite Savannenfl&auml;chen und der
     * staubig-gr&uuml;nen Farbe liest sie sich trotzdem eindeutig als
     * Savannenbaum, nicht als Wald-Laubbaum.
     */
    ACACIA(3.2f, 0.16f, 0.07f,
            CrownShape.SPHERE,
            new Color(0x6E, 0x7A, 0x3E),   // staubiges Salbeigr&uuml;n
            new Color(0x9C, 0x84, 0x5C));   // helle, sonnengebleichte Rinde

    // ---------------------------------------------------------------- Felder

    /** Stammhöhe in Welt-Einheiten. */
    public final float trunkHeight;

    /** Stammradius an der Basis (Boden). */
    public final float trunkRadiusBase;

    /** Stammradius an der Spitze (Übergang zur Krone). */
    public final float trunkRadiusTip;

    /** Form der Krone — bestimmt welche Geometrie {@link TreeMesh} erzeugt. */
    public final CrownShape crownShape;

    /** Diffuse Farbe der Krone (Blätter / Nadeln). */
    public final Color crownColor;

    /** Diffuse Farbe der Rinde. */
    public final Color barkColor;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Grobe Kronenform-Klassifikation, die {@link TreeMesh} als Dispatch-Schlüssel nutzt.
     * CONES = übereinander gestapelte Kegeltiers (Fichte, Kiefer),
     * SPHERE = abgeflachtes Kugelvolumen (Eiche, Birke).
     */
    public enum CrownShape { CONES, SPHERE }

    // ---------------------------------------------------------------- Konstruktor

    TreeType(float trunkHeight, float trunkRadiusBase, float trunkRadiusTip,
             CrownShape crownShape, Color crownColor, Color barkColor) {
        this.trunkHeight       = trunkHeight;
        this.trunkRadiusBase   = trunkRadiusBase;
        this.trunkRadiusTip    = trunkRadiusTip;
        this.crownShape        = crownShape;
        this.crownColor        = crownColor;
        this.barkColor         = barkColor;
    }
}
