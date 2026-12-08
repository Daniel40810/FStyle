package com.dan.rayphong.rock;

import java.awt.Color;

/**
 * <b>RockType</b> — Felstyp-Enum f&uuml;r den prozeduralen Fels-Generator.
 *
 * <p>Jeder Typ tr&auml;gt sein geometrisches Profil (H&ouml;he, Radien, Rauheit),
 * die Art der Oberfl&auml;chen-Verformung ({@link NoiseStyle}) und zwei
 * Material-Farben (Basis + Akzent). {@link RockMesh} liest diese Felder,
 * um &uuml;ber {@link com.dan.rayphong.TerrainFactory#lofted lofted()} den
 * passenden Rotationsk&ouml;rper zu bauen.</p>
 *
 * <h3>&Uuml;bersicht</h3>
 * <ul>
 *   <li><b>BOULDER</b> — runder Findling, glatt verwittert</li>
 *   <li><b>GRANITE_SHARD</b> — kantiger Granitbrocken mit Bruchfl&auml;chen</li>
 *   <li><b>SANDSTONE</b> — geschichteter Sedimentfels, breiter als hoch</li>
 *   <li><b>BASALT_COLUMN</b> — hoher, s&auml;ulenartiger Basaltpfeiler</li>
 *   <li><b>ERRATIC</b> — eiszeitlicher Findling, unregelm&auml;&szlig;ig geformt</li>
 *   <li><b>LIMESTONE</b> — porig-verwitterter Kalkstein, weiche Konturen</li>
 * </ul>
 *
 * @author com.dan
 */
public enum RockType {

    /**
     * Runder Findling — glatt verwitterte Oberfl&auml;che, m&auml;&szlig;ige Rauheit.
     * Profil: bauchig, oben leicht abgeflacht.
     */
    BOULDER(
            1.8f, 1.2f, 0.20f,
            NoiseStyle.SMOOTH, 3,
            new Color(0x6E, 0x6A, 0x62),   // warm-grau
            new Color(0x88, 0x84, 0x78),   // heller Akzent
            0.18f, 0.70f, 0.08f, 12f),

    /**
     * Kantiger Granitbrocken — facettierte Bruchfl&auml;chen, hohe Rauheit.
     */
    GRANITE_SHARD(
            2.2f, 0.9f, 0.35f,
            NoiseStyle.FACETED, 4,
            new Color(0x78, 0x72, 0x6C),   // k&uuml;hles Grau
            new Color(0x58, 0x52, 0x4E),   // dunkler Akzent
            0.14f, 0.68f, 0.15f, 24f),

    /**
     * Geschichteter Sedimentfels — breiter als hoch, horizontale Schichtlinien.
     */
    SANDSTONE(
            1.0f, 1.6f, 0.15f,
            NoiseStyle.LAYERED, 3,
            new Color(0xB0, 0x8C, 0x64),   // sandfarben
            new Color(0xC8, 0xA4, 0x78),   // heller Sand
            0.20f, 0.78f, 0.04f, 6f),

    /**
     * Hoher Basaltpfeiler — s&auml;ulenartig, schmaler Radius, kantig.
     */
    BASALT_COLUMN(
            3.5f, 0.6f, 0.25f,
            NoiseStyle.FACETED, 5,
            new Color(0x38, 0x36, 0x34),   // fast schwarz
            new Color(0x4A, 0x48, 0x44),   // dunkelgrau
            0.12f, 0.62f, 0.20f, 40f),

    /**
     * Eiszeitlicher Findling — unregelm&auml;&szlig;ig, stark verbeult, mittelgro&szlig;.
     */
    ERRATIC(
            1.5f, 1.4f, 0.30f,
            NoiseStyle.SMOOTH, 4,
            new Color(0x5C, 0x60, 0x58),   // gr&uuml;nlich-grau
            new Color(0x7A, 0x7E, 0x72),   // moosig
            0.16f, 0.72f, 0.06f, 10f),

    /**
     * Porig-verwitterter Kalkstein — weiche Konturen, helle Farbe.
     */
    LIMESTONE(
            1.4f, 1.1f, 0.18f,
            NoiseStyle.SMOOTH, 2,
            new Color(0xC4, 0xBC, 0xAC),   // cremig-wei&szlig;
            new Color(0xD8, 0xD0, 0xC0),   // noch heller
            0.22f, 0.80f, 0.03f, 5f);

    // ---------------------------------------------------------------- Felder

    /** Normierte H&ouml;he des Felsens (Welt-Einheiten bei Skalierung 1). */
    public final float height;

    /** Maximaler Radius in der breitesten Stelle. */
    public final float radius;

    /** St&auml;rke der Oberfl&auml;chen-Verformung (0 = glatt, 0.4 = stark zerklüftet). */
    public final float roughness;

    /** Art der Verformung — bestimmt, ob {@link RockMesh} glattes oder facettiertes Rauschen nutzt. */
    public final NoiseStyle noiseStyle;

    /** Anzahl Rausch-Oktaven f&uuml;r {@link com.dan.rayphong.TerrainFactory#fractalNoise}. */
    public final int octaves;

    /** Basis-Farbe des Gesteins. */
    public final Color baseColor;

    /** Akzent-Farbe (H&ouml;hen-Variation, Adern, Verwitterung). */
    public final Color accentColor;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Verformungsstil:
     * <ul>
     *   <li>{@code SMOOTH} — weiches Fraktalrauschen (Findlinge, Kalkstein)</li>
     *   <li>{@code FACETED} — quantisiertes Rauschen mit Bruchfl&auml;chen (Granit, Basalt)</li>
     *   <li>{@code LAYERED} — horizontal gestreifte Verformung (Sedimentgestein)</li>
     * </ul>
     */
    public enum NoiseStyle { SMOOTH, FACETED, LAYERED }

    // ---------------------------------------------------------------- Konstruktor

    RockType(float height, float radius, float roughness,
             NoiseStyle noiseStyle, int octaves,
             Color baseColor, Color accentColor,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.height      = height;
        this.radius      = radius;
        this.roughness   = roughness;
        this.noiseStyle  = noiseStyle;
        this.octaves     = octaves;
        this.baseColor   = baseColor;
        this.accentColor = accentColor;
        this.ambientK    = ambientK;
        this.diffuseK    = diffuseK;
        this.specularK   = specularK;
        this.shininess   = shininess;
    }
}
