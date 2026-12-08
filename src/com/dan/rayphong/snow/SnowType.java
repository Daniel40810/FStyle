package com.dan.rayphong.snow;

import java.awt.Color;

/**
 * <b>SnowType</b> — Schnee-/Eistyp-Enum f&uuml;r den prozeduralen Winter-Generator.
 *
 * <p>Jeder Typ definiert die Geometrie der Schneeformation (H&ouml;he, Radius,
 * Profilform), die Oberfl&auml;chen-Rauheit und drei Farben (Schnee, Eis, Fels).
 * Zus&auml;tzlich steuern {@link #iceFraction} und {@link #sparkleStrength}
 * den {@link SnowShader}: Eis-Anteil und Glitzereffekt.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>POWDER_FIELD</b> — weiche Pulverschnee-Wehen, sehr glatt</li>
 *   <li><b>ICE_SHEET</b> — flache Eisplatte mit Aufbr&uuml;chen</li>
 *   <li><b>SNOWDRIFT</b> — windgeformte Schneewehe, asymmetrisch</li>
 *   <li><b>GLACIER</b> — massiver Gletscher, blau-wei&szlig;, tief</li>
 *   <li><b>SASTRUGI</b> — scharfe Frost-Rippen, vom Wind geschliffen</li>
 *   <li><b>PERMAFROST</b> — gefrorener Boden, rau, Eiskristall-Krusten</li>
 * </ul>
 *
 * @author com.dan
 */
public enum SnowType {

    /**
     * Pulverschnee — weiche, sanfte Wehen, blendend wei&szlig;.
     */
    POWDER_FIELD(
            3.0f, 7.0f, 0.14f, 0.06f,
            SnowShape.DOME, 2,
            new Color(0xF0, 0xF2, 0xF8),   // Schnee: reinwei&szlig;
            new Color(0xC0, 0xD4, 0xE8),   // Eis: hellblau
            new Color(0x88, 0x8C, 0x92),   // Fels: kaltgrau
            0.10f, 0.70f,
            0.18f, 0.78f, 0.12f, 24f),

    /**
     * Eisplatte — flach, glatt, hoher Glanz, transparentes Blau.
     */
    ICE_SHEET(
            1.5f, 9.0f, 0.16f, 0.10f,
            SnowShape.SLAB, 3,
            new Color(0xD8, 0xE4, 0xF0),   // Schnee: eiswei&szlig;
            new Color(0x80, 0xB0, 0xD0),   // Eis: mittelblau
            new Color(0x60, 0x68, 0x72),   // Fels: dunkelgrau
            0.75f, 0.40f,
            0.14f, 0.64f, 0.30f, 80f),

    /**
     * Schneewehe — windgeformt, asymmetrisch, &uuml;berh&auml;ngend.
     */
    SNOWDRIFT(
            4.0f, 5.5f, 0.08f, 0.12f,
            SnowShape.DRIFT, 3,
            new Color(0xE8, 0xEC, 0xF4),   // Schnee: blauwei&szlig;
            new Color(0xA8, 0xC0, 0xD8),   // Eis: gedämpft blau
            new Color(0x7A, 0x80, 0x88),   // Fels: blaugrau
            0.20f, 0.55f,
            0.16f, 0.74f, 0.10f, 18f),

    /**
     * Gletscher — massiv, tief-blau im Inneren, raue Oberfl&auml;che.
     */
    GLACIER(
            6.0f, 8.0f, 0.10f, 0.20f,
            SnowShape.RIDGE, 4,
            new Color(0xD0, 0xDC, 0xE8),   // Schnee: blass-blau
            new Color(0x58, 0x8C, 0xB8),   // Eis: tiefblau
            new Color(0x50, 0x58, 0x64),   // Fels: schiefergrau
            0.60f, 0.50f,
            0.14f, 0.68f, 0.18f, 40f),

    /**
     * Sastrugi — scharfe, windgeschliffene Frost-Rippen.
     */
    SASTRUGI(
            2.5f, 4.0f, 0.06f, 0.26f,
            SnowShape.SHARP, 4,
            new Color(0xE4, 0xE8, 0xF0),   // Schnee: kaltwei&szlig;
            new Color(0x90, 0xAC, 0xC8),   // Eis: stahl-blau
            new Color(0x6A, 0x70, 0x7A),   // Fels: mittelgrau
            0.45f, 0.60f,
            0.16f, 0.70f, 0.14f, 32f),

    /**
     * Permafrost — gefrorener Boden, raue Eiskrusten, wenig reine Schneedecke.
     */
    PERMAFROST(
            2.0f, 6.0f, 0.12f, 0.30f,
            SnowShape.ROUGH, 4,
            new Color(0xC8, 0xCC, 0xD4),   // Schnee: tr&uuml;b-wei&szlig;
            new Color(0x78, 0x90, 0xA8),   // Eis: blaugrau
            new Color(0x54, 0x4E, 0x48),   // Fels: braun-grau (Erde)
            0.55f, 0.35f,
            0.20f, 0.72f, 0.08f, 14f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion. */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung (0 = glatt, 0.3 = stark). */
    public final float roughness;

    /** Profilform. */
    public final SnowShape snowShape;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Schnee-Farbe (Oberfl&auml;che). */
    public final Color snowColor;

    /** Eis-Farbe (komprimierte/freiliegende Schichten). */
    public final Color iceColor;

    /** Fels-Farbe (unter der Schnee-/Eisschicht). */
    public final Color rockColor;

    /**
     * Eis-Anteil (0–1). Steuert, wie viel der Fl&auml;che als Eis
     * statt als Schnee gef&auml;rbt wird. H&ouml;herer Wert = mehr Eis.
     */
    public final float iceFraction;

    /**
     * Glitzer-St&auml;rke (0–1). Simuliert Eiskristall-Funkeln
     * &uuml;ber ein Sine-basiertes Mikromuster im Specular.
     */
    public final float sparkleStrength;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Schnee-/Eisformation.
     * <ul>
     *   <li>{@code DOME} — sanfte Kuppel (Pulverschnee)</li>
     *   <li>{@code SLAB} — flache Platte (Eisplatte)</li>
     *   <li>{@code DRIFT} — asymmetrische Wehe</li>
     *   <li>{@code RIDGE} — langgestreckter Grat (Gletscher)</li>
     *   <li>{@code SHARP} — spitze Rippen (Sastrugi)</li>
     *   <li>{@code ROUGH} — raue, flache Krusten (Permafrost)</li>
     * </ul>
     */
    public enum SnowShape { DOME, SLAB, DRIFT, RIDGE, SHARP, ROUGH }

    // ---------------------------------------------------------------- Konstruktor

    SnowType(float height, float baseRadius, float tipFraction,
             float roughness, SnowShape snowShape, int octaves,
             Color snowColor, Color iceColor, Color rockColor,
             float iceFraction, float sparkleStrength,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.height          = height;
        this.baseRadius      = baseRadius;
        this.tipFraction     = tipFraction;
        this.roughness       = roughness;
        this.snowShape       = snowShape;
        this.octaves         = octaves;
        this.snowColor       = snowColor;
        this.iceColor        = iceColor;
        this.rockColor       = rockColor;
        this.iceFraction     = iceFraction;
        this.sparkleStrength = sparkleStrength;
        this.ambientK        = ambientK;
        this.diffuseK        = diffuseK;
        this.specularK       = specularK;
        this.shininess       = shininess;
    }
}
