package com.dan.rayphong.terrain;

import java.awt.Color;

/**
 * <b>TerrainType</b> &mdash; vorgefertigte Gel&auml;ndeprofile mit Noise-Parametern,
 * H&ouml;henskalierung und Material-Zonen.
 *
 * <p>Jeder Typ definiert:</p>
 * <ul>
 *   <li>Welchen Noise-Generator {@link HeightmapFactory} verwendet</li>
 *   <li>H&ouml;henmultiplikator und Frequenzskalierung</li>
 *   <li>Vier Materialzonen (von unten nach oben) mit Farben und &Uuml;bergangsh&ouml;hen</li>
 * </ul>
 *
 * <p>Die Materialzonen beschreiben eine vereinfachte Vegetationsstaffel:</p>
 * <ol>
 *   <li><b>Zone 0</b> &mdash; tiefste Zone (Sand, Schotter, Sumpf)</li>
 *   <li><b>Zone 1</b> &mdash; Hauptzone (Gras, Buschland)</li>
 *   <li><b>Zone 2</b> &mdash; H&ouml;henzone (Fels, Gestein)</li>
 *   <li><b>Zone 3</b> &mdash; Gipfelzone (Schnee, Eis, Gipfelfels)</li>
 * </ol>
 *
 * <p>Zus&auml;tzlich: ab einer konfigurierbaren Hangneigung ({@link #slopeThreshold})
 * wechselt die Farbe unabh&auml;ngig von der H&ouml;he zu {@link #slopeColor} &mdash; steile
 * Felsw&auml;nde sind immer nackt, egal ob in der Gras- oder Schneezone.</p>
 *
 * @author com.dan
 */
public enum TerrainType {

    // ================================================================ Presets
    //
    //  Typ           heightScale  freqScale  noiseKind     oktaven
    //                zone0Color   zone1Color   zone2Color   zone3Color
    //                zone0Max     zone1Max     zone2Max
    //                slopeThreshold  slopeColor

    /**
     * <b>Sanfte H&uuml;gel</b> &mdash; Wiesen, Weiden, leicht gewellte Landschaft.
     * Kaum Fels, breite Graszone, kein Schnee.
     */
    HILLS(
        4.0f, 0.12f, NoiseKind.FBM, 4,
        new Color(0x8B, 0x7D, 0x5A),  // Sand/Erde
        new Color(0x3A, 0x6B, 0x28),  // Gras
        new Color(0x5A, 0x6E, 0x3A),  // Buschland
        new Color(0x48, 0x58, 0x30),  // Bergwiese (kein Schnee)
        0.15f, 0.55f, 0.85f,
        0.82f, new Color(0x6A, 0x5E, 0x4A)  // Erde an Steilhaengen
    ),

    /**
     * <b>Alpen</b> &mdash; Hochgebirge mit Graten, Schneebedeckung und Felswaenden.
     * Ridged Noise f&uuml;r scharfe Bergketten.
     */
    ALPS(
        14.0f, 0.08f, NoiseKind.RIDGED, 6,
        new Color(0x3A, 0x6B, 0x28),  // Gras (Talgrund)
        new Color(0x4A, 0x7A, 0x32),  // Almwiese
        new Color(0x6E, 0x66, 0x58),  // Fels
        new Color(0xE8, 0xEC, 0xF0),  // Schnee
        0.10f, 0.35f, 0.68f,
        0.65f, new Color(0x78, 0x70, 0x64)  // nackter Fels
    ),

    /**
     * <b>Canyon</b> &mdash; tiefe Schluchten mit steilen W&auml;nden.
     * Terraced Noise f&uuml;r geschichtete Sedimentfelsen.
     */
    CANYON(
        10.0f, 0.10f, NoiseKind.TERRACED, 5,
        new Color(0xA0, 0x6C, 0x44),  // Sandstein (Schluchtgrund)
        new Color(0xB8, 0x7A, 0x4C),  // heller Sandstein
        new Color(0x8A, 0x5A, 0x38),  // dunkler Fels
        new Color(0x7A, 0x6A, 0x58),  // Gipfelfels
        0.18f, 0.48f, 0.78f,
        0.58f, new Color(0x6E, 0x4E, 0x32)  // Felswand
    ),

    /**
     * <b>D&uuml;nen</b> &mdash; Sandw&uuml;ste mit Wellenmustern.
     * Weiches fBm mit hoher Frequenz f&uuml;r Ripple-Effekt.
     */
    DUNES(
        3.5f, 0.18f, NoiseKind.FBM, 3,
        new Color(0xC4, 0xA4, 0x6C),  // Schatten-Sand
        new Color(0xD8, 0xBC, 0x84),  // Sand
        new Color(0xE0, 0xC8, 0x90),  // heller Sand
        new Color(0xE8, 0xD0, 0x98),  // Kamm-Sand
        0.20f, 0.50f, 0.80f,
        0.90f, new Color(0xB0, 0x90, 0x60)  // steile Duene
    ),

    /**
     * <b>Plateau</b> &mdash; Tafelberge mit ebenen Gipfeln und steilen Flanken.
     * Terraced Noise mit wenigen Stufen.
     */
    PLATEAU(
        8.0f, 0.09f, NoiseKind.TERRACED, 4,
        new Color(0x5A, 0x7A, 0x38),  // Gras (Ebene)
        new Color(0x78, 0x6A, 0x52),  // trockenes Gras/Erde
        new Color(0x8A, 0x7A, 0x62),  // Felskante
        new Color(0x4A, 0x6A, 0x2A),  // Plateau-Gras (oben)
        0.12f, 0.42f, 0.72f,
        0.55f, new Color(0x6A, 0x5A, 0x46)  // Felswand
    ),

    /**
     * <b>Vulkan</b> &mdash; Vulkankegel mit Krater und Lavarinnen.
     * Ridged Noise f&uuml;r Risse, dunkle Gesteinsfarben.
     */
    VOLCANIC(
        11.0f, 0.10f, NoiseKind.RIDGED, 5,
        new Color(0x28, 0x24, 0x20),  // Basalt (dunkel)
        new Color(0x3A, 0x34, 0x2C),  // Vulkangestein
        new Color(0x50, 0x44, 0x38),  // Asche/Schlacke
        new Color(0x42, 0x3A, 0x30),  // Gipfel-Basalt
        0.15f, 0.40f, 0.70f,
        0.60f, new Color(0x1E, 0x1A, 0x16)  // Steilwand (Obsidian-dunkel)
    );

    // ================================================================ Noise-Typ

    /** Bestimmt, welchen {@link TerrainNoise}-Generator die Factory verwendet. */
    public enum NoiseKind {
        FBM, RIDGED, TERRACED
    }

    // ================================================================ Felder

    /** H&ouml;henmultiplikator: Noise [-1,1] &times; heightScale = Weltkoordinate Y. */
    public final float heightScale;

    /** Frequenzskalierung: Welt-XZ wird mit diesem Faktor multipliziert, bevor der Noise ausgewertet wird. */
    public final float freqScale;

    /** Art des Rauschgenerators. */
    public final NoiseKind noiseKind;

    /** Anzahl Noise-Oktaven. */
    public final int octaves;

    // ---- Materialzonen (4 Stufen von unten nach oben) ---

    /** Farbe der tiefsten Zone (unter {@link #zone0Max}). */
    public final Color zone0Color;
    /** Farbe der Hauptzone ({@link #zone0Max} bis {@link #zone1Max}). */
    public final Color zone1Color;
    /** Farbe der H&ouml;henzone ({@link #zone1Max} bis {@link #zone2Max}). */
    public final Color zone2Color;
    /** Farbe der Gipfelzone (ab {@link #zone2Max}). */
    public final Color zone3Color;

    /**
     * Normierte H&ouml;he (0..1 des Gesamtbereichs), bis zu der Zone&nbsp;0 reicht.
     * Werte darunter verwenden {@link #zone0Color}.
     */
    public final float zone0Max;
    /** Normierte Grenze Zone&nbsp;1 &rarr; Zone&nbsp;2. */
    public final float zone1Max;
    /** Normierte Grenze Zone&nbsp;2 &rarr; Zone&nbsp;3. */
    public final float zone2Max;

    /**
     * Hang-Schwelle (0..1): Ab diesem Neigungswert (0&nbsp;= flach, 1&nbsp;= senkrecht)
     * &uuml;bernimmt {@link #slopeColor} unabh&auml;ngig von der H&ouml;henstufe.
     */
    public final float slopeThreshold;
    /** Farbe f&uuml;r steile Hangfl&auml;chen (nackter Fels, Schotter). */
    public final Color slopeColor;

    // ================================================================ Konstruktor

    TerrainType(float heightScale, float freqScale, NoiseKind noiseKind, int octaves,
                Color zone0Color, Color zone1Color, Color zone2Color, Color zone3Color,
                float zone0Max, float zone1Max, float zone2Max,
                float slopeThreshold, Color slopeColor) {
        this.heightScale    = heightScale;
        this.freqScale      = freqScale;
        this.noiseKind      = noiseKind;
        this.octaves        = octaves;
        this.zone0Color     = zone0Color;
        this.zone1Color     = zone1Color;
        this.zone2Color     = zone2Color;
        this.zone3Color     = zone3Color;
        this.zone0Max       = zone0Max;
        this.zone1Max       = zone1Max;
        this.zone2Max       = zone2Max;
        this.slopeThreshold = slopeThreshold;
        this.slopeColor     = slopeColor;
    }
}
