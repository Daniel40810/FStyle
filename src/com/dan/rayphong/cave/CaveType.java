package com.dan.rayphong.cave;

import java.awt.Color;

/**
 * <b>CaveType</b> — H&ouml;hlentyp-Enum f&uuml;r den prozeduralen H&ouml;hlen-Generator.
 *
 * <p>Jeder Typ definiert die Tunnelgeometrie (L&auml;nge, Querschnitt, Kr&uuml;mmung),
 * die Rauheit der W&auml;nde und drei Farben (Wand, Boden, Decke). Zus&auml;tzlich
 * steuern {@link #dampness} und {@link #mineralTint} den {@link CaveShader}:
 * feuchte H&ouml;hlen gl&auml;nzen, Mineralien f&auml;rben bestimmte Zonen.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>LIMESTONE_GROTTO</b> — klassische Tropfsteinh&ouml;hle, warm-beige</li>
 *   <li><b>LAVA_TUBE</b> — dunkler Lavatunnel, runde Form, r&ouml;tlich-schwarz</li>
 *   <li><b>ICE_CAVE</b> — Eish&ouml;hle mit blauen Reflexen</li>
 *   <li><b>SEA_CAVE</b> — Meeresh&ouml;hle, breiter Eingang, Salzverkrustung</li>
 *   <li><b>CRYSTAL_CAVERN</b> — Kristallh&ouml;hle, hoher Specular, violett-blau</li>
 *   <li><b>MINE_SHAFT</b> — rechteckiger Stollen, dunkle Erde, Holzbalken-Farbe</li>
 * </ul>
 *
 * @author com.dan
 */
public enum CaveType {

    /**
     * Tropfsteinh&ouml;hle — organisch rund, warm-beige, feucht.
     */
    LIMESTONE_GROTTO(
            18f, 3.5f, 4.0f, 0.20f,
            CrossSection.ROUND, 3,
            new Color(0x8A, 0x7C, 0x68),   // Wand: warm-beige
            new Color(0x5A, 0x50, 0x42),   // Boden: erdbraun
            new Color(0x7E, 0x72, 0x60),   // Decke: etwas dunkler
            0.55f,                          // Feuchtigkeit
            new Color(0xA0, 0x90, 0x70),   // Mineral: Kalk-Ocker
            0.14f, 0.72f, 0.10f, 14f),

    /**
     * Lavatunnel — rund, dunkel, r&ouml;tlich-schwarz.
     */
    LAVA_TUBE(
            22f, 2.8f, 3.0f, 0.15f,
            CrossSection.ROUND, 2,
            new Color(0x30, 0x28, 0x24),   // Wand: fast schwarz
            new Color(0x28, 0x22, 0x1E),   // Boden: Lavaboden
            new Color(0x38, 0x2E, 0x28),   // Decke: dunkelbraun
            0.15f,                          // trocken
            new Color(0x80, 0x30, 0x18),   // Mineral: Rost-Rot
            0.10f, 0.60f, 0.04f, 6f),

    /**
     * Eish&ouml;hle — blaue Reflexe, glatt, hoher Specular.
     */
    ICE_CAVE(
            16f, 3.0f, 3.8f, 0.08f,
            CrossSection.ARCH, 2,
            new Color(0x70, 0x90, 0xB0),   // Wand: Eisblau
            new Color(0x88, 0xA0, 0xBA),   // Boden: helles Blau
            new Color(0x60, 0x82, 0xA8),   // Decke: tiefes Blau
            0.70f,                          // sehr feucht (Eis)
            new Color(0xC0, 0xD8, 0xF0),   // Mineral: Wei&szlig;-Blau
            0.16f, 0.55f, 0.35f, 64f),

    /**
     * Meeresh&ouml;hle — breiter Eingang, Salzverkrustung, dunkles Gestein.
     */
    SEA_CAVE(
            14f, 4.5f, 3.5f, 0.22f,
            CrossSection.WIDE, 3,
            new Color(0x4A, 0x50, 0x52),   // Wand: dunkelgrau-blau
            new Color(0x38, 0x3E, 0x40),   // Boden: nasses Gestein
            new Color(0x44, 0x4A, 0x4E),   // Decke: schiefergrau
            0.80f,                          // sehr feucht
            new Color(0xC8, 0xC4, 0xB8),   // Mineral: Salzwei&szlig;
            0.12f, 0.68f, 0.12f, 18f),

    /**
     * Kristallh&ouml;hle — funkelnde Kristalle, violett-blau, hoher Glanz.
     */
    CRYSTAL_CAVERN(
            15f, 3.2f, 4.5f, 0.18f,
            CrossSection.ARCH, 4,
            new Color(0x40, 0x38, 0x58),   // Wand: dunkelviolett
            new Color(0x34, 0x2E, 0x48),   // Boden: tiefviolett
            new Color(0x4C, 0x42, 0x64),   // Decke: lila
            0.40f,
            new Color(0xA0, 0x80, 0xD0),   // Mineral: Amethyst
            0.12f, 0.58f, 0.30f, 80f),

    /**
     * Bergwerksstollen — kantiger Querschnitt, Erde und Holz.
     */
    MINE_SHAFT(
            20f, 2.2f, 2.5f, 0.12f,
            CrossSection.SQUARE, 2,
            new Color(0x52, 0x44, 0x34),   // Wand: Erde
            new Color(0x3E, 0x34, 0x28),   // Boden: dunkle Erde
            new Color(0x60, 0x4C, 0x38),   // Decke: Holzbalken-Ton
            0.30f,
            new Color(0x78, 0x68, 0x48),   // Mineral: Lehm-Ocker
            0.18f, 0.74f, 0.03f, 4f);

    // ---------------------------------------------------------------- Felder

    /** Tunnell&auml;nge in Welt-Einheiten. */
    public final float length;

    /** Tunnelbreite (halber Durchmesser). */
    public final float width;

    /** Tunnelh&ouml;he (halber Durchmesser). */
    public final float height;

    /** Rauheit der Wand-Verformung (0 = glatt, 0.3 = stark). */
    public final float roughness;

    /** Querschnittsform. */
    public final CrossSection crossSection;

    /** Rausch-Oktaven. */
    public final int octaves;

    /** Wand-Farbe. */
    public final Color wallColor;

    /** Boden-Farbe. */
    public final Color floorColor;

    /** Decken-Farbe. */
    public final Color ceilingColor;

    /**
     * Feuchtigkeitsgrad (0–1). Steuert Specular-Verst&auml;rkung im Shader:
     * feuchte W&auml;nde gl&auml;nzen st&auml;rker.
     */
    public final float dampness;

    /** Mineralfarbe f&uuml;r Adern/Verkrustung. */
    public final Color mineralTint;

    // ---- Phong-Koeffizienten (Basis, werden vom Shader mit dampness moduliert) ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Querschnittsform des Tunnels.
     * <ul>
     *   <li>{@code ROUND} — kreisrund (Lavatunnel, Tropfsteinhöhle)</li>
     *   <li>{@code ARCH} — Spitzbogen (Eishöhle, Kristallhöhle)</li>
     *   <li>{@code WIDE} — breiter als hoch (Meereshöhle)</li>
     *   <li>{@code SQUARE} — rechteckig mit abgerundeten Ecken (Stollen)</li>
     * </ul>
     */
    public enum CrossSection { ROUND, ARCH, WIDE, SQUARE }

    // ---------------------------------------------------------------- Konstruktor

    CaveType(float length, float width, float height, float roughness,
             CrossSection crossSection, int octaves,
             Color wallColor, Color floorColor, Color ceilingColor,
             float dampness, Color mineralTint,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.length       = length;
        this.width        = width;
        this.height       = height;
        this.roughness    = roughness;
        this.crossSection = crossSection;
        this.octaves      = octaves;
        this.wallColor    = wallColor;
        this.floorColor   = floorColor;
        this.ceilingColor = ceilingColor;
        this.dampness     = dampness;
        this.mineralTint  = mineralTint;
        this.ambientK     = ambientK;
        this.diffuseK     = diffuseK;
        this.specularK    = specularK;
        this.shininess    = shininess;
    }
}
