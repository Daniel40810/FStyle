package com.dan.rayphong.weather;

import java.awt.Color;

/**
 * <b>WeatherType</b> — Enum aller unterstützten Wetterlagen.
 *
 * <p>Jeder Typ trägt seine visuellen Defaults direkt als Felder, sodass
 * {@link WeatherSystem} und {@link WeatherViewport} keine langen
 * switch-Kaskaden brauchen.</p>
 *
 * <h3>Felder</h3>
 * <ul>
 *   <li>{@link #skyTop} / {@link #skyBot}  — Himmel-Gradient (oben / unten)</li>
 *   <li>{@link #fogColor}                   — Nebelfarbe</li>
 *   <li>{@link #fogDensity}                 — Exponentieller Nebel-Koeffizient (m⁻¹);
 *       0 = kein Nebel, 0.03 = dicker Nebel</li>
 *   <li>{@link #sunIntensity}               — Sonne (PointLight intensity)</li>
 *   <li>{@link #ambientIntensity}           — Umgebungslicht-Stärke</li>
 *   <li>{@link #hasClouds}                  — Wolkenpartikel aktivieren</li>
 *   <li>{@link #hasPrecip}                  — Niederschlag (Regen/Schnee)</li>
 *   <li>{@link #isSnow}                     — Niederschlag = Schnee (sonst Regen)</li>
 *   <li>{@link #hasLightning}               — Blitze (nur THUNDERSTORM)</li>
 * </ul>
 *
 * @author com.dan
 */
public enum WeatherType {

    /** Klarer Himmel, intensive Sonne, kein Nebel. */
    CLEAR(
        new Color(0x0D, 0x21, 0x54),   // skyTop:  Mitternachtsblau
        new Color(0x5B, 0x9B, 0xD5),   // skyBot:  Horizont-Blau
        new Color(0xCC, 0xD8, 0xEA),   // fogColor
        0.000f, 5.5f, 0.35f,
        true, false, false, false
    ),

    /** Leicht bewölkt, etwas gedämpfte Sonne. */
    CLOUDY(
        new Color(0x2D, 0x3E, 0x52),
        new Color(0x7A, 0x90, 0xA8),
        new Color(0xB8, 0xC4, 0xD0),
        0.003f, 3.5f, 0.30f,
        true, false, false, false
    ),

    /** Bedeckt, diffuses Licht, leichter Nebel. */
    OVERCAST(
        new Color(0x23, 0x29, 0x33),
        new Color(0x55, 0x5E, 0x6A),
        new Color(0x9A, 0xA0, 0xA8),
        0.006f, 2.0f, 0.24f,
        true, false, false, false
    ),

    /** Regen, dunkle Wolken, mäßiger Nebel. */
    RAIN(
        new Color(0x1A, 0x25, 0x35),
        new Color(0x3D, 0x4A, 0x5A),
        new Color(0x70, 0x78, 0x82),
        0.010f, 1.8f, 0.20f,
        true, true, false, false
    ),

    /** Gewitter, extrem dunkle Wolken, Blitze, starker Regen. */
    THUNDERSTORM(
        new Color(0x0A, 0x0D, 0x18),
        new Color(0x1E, 0x22, 0x32),
        new Color(0x50, 0x55, 0x60),
        0.012f, 0.8f, 0.16f,
        true, true, false, true
    ),

    /** Schneefall, gedämpftes weißes Licht. */
    SNOW(
        new Color(0x6D, 0x80, 0x99),
        new Color(0xC0, 0xCA, 0xD5),
        new Color(0xD0, 0xD5, 0xDC),
        0.006f, 4.0f, 0.38f,
        true, true, true, false
    ),

    /** Schneesturm, starker Schneefall, sehr dichter Nebel. */
    BLIZZARD(
        new Color(0x60, 0x70, 0x80),
        new Color(0xB5, 0xBF, 0xC7),
        new Color(0xD8, 0xDC, 0xE0),
        0.022f, 2.5f, 0.40f,
        false, true, true, false
    ),

    /** Dichter Nebel, kaum Wind, gedämpfte Farben. */
    FOG(
        new Color(0x80, 0x90, 0xA0),
        new Color(0xD0, 0xD5, 0xDC),
        new Color(0xD5, 0xDA, 0xDF),
        0.032f, 2.0f, 0.42f,
        false, false, false, false
    );

    // ---- Visuelle Parameter -----------------------------------------------

    /** Obere Himmelfarbe (Gradient-Start). */
    public final Color skyTop;

    /** Untere Himmelfarbe / Horizont (Gradient-Ende). */
    public final Color skyBot;

    /** Nebelfarbe (wird mit Pixel-Farbe gemischt). */
    public final Color fogColor;

    /**
     * Exponentieller Nebel-Koeffizient (m⁻¹).
     * Nebel-Anteil = 1 − e^(−density × linearDepth).
     * 0 = kein Nebel, 0.03 = Suppe.
     */
    public final float fogDensity;

    /** Sonne-Intensität (PointLight). CLEAR=5.5, THUNDERSTORM=0.8. */
    public final float sunIntensity;

    /** Umgebungslicht-Stärke. 0 = schwarz, 1 = voll beleuchtet. */
    public final float ambientIntensity;

    // ---- Effekt-Flags -----------------------------------------------------

    /** Wolken-Partikel sichtbar machen? */
    public final boolean hasClouds;

    /** Niederschlag-Partikel aktivieren? */
    public final boolean hasPrecip;

    /** Niederschlag-Art: {@code true} = Schnee, {@code false} = Regen. */
    public final boolean isSnow;

    /** Blitze zufällig auslösen? (Nur THUNDERSTORM). */
    public final boolean hasLightning;

    // ---- Konstruktor ------------------------------------------------------

    WeatherType(Color skyTop, Color skyBot, Color fogColor,
                float fogDensity, float sunIntensity, float ambientIntensity,
                boolean hasClouds, boolean hasPrecip, boolean isSnow, boolean hasLightning) {
        this.skyTop           = skyTop;
        this.skyBot           = skyBot;
        this.fogColor         = fogColor;
        this.fogDensity       = fogDensity;
        this.sunIntensity     = sunIntensity;
        this.ambientIntensity = ambientIntensity;
        this.hasClouds        = hasClouds;
        this.hasPrecip        = hasPrecip;
        this.isSnow           = isSnow;
        this.hasLightning     = hasLightning;
    }
}
