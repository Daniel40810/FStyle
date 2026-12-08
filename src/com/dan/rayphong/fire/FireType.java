package com.dan.rayphong.fire;

import java.awt.Color;

/**
 * <b>FireType</b> — definiert Skala, Intensität und Lichtfarbe eines Feuertyps.
 *
 * <ul>
 *   <li>{@link #CANDLE}   — winzige Flamme, weicher Goldton</li>
 *   <li>{@link #TORCH}    — Fackelfeuer, schmal und hoch</li>
 *   <li>{@link #CAMPFIRE} — klassisches Lagerfeuer</li>
 *   <li>{@link #BONFIRE}  — großes Freudenfeuer</li>
 *   <li>{@link #INFERNO}  — riesiger Feuersturm</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FireType {

    //                height  spread  flameRate  sparkRate  smokeRate  lightI   lightColor                 heatAmp
    CANDLE  (0.50f,  0.030f,  25f,      3f,       1.0f,   0.35f, new Color(0xFF, 0xCC, 0x66),  1.5f),
    TORCH   (1.10f,  0.065f,  45f,     12f,       4.0f,   0.60f, new Color(0xFF, 0xBB, 0x44),  2.5f),
    CAMPFIRE(1.50f,  0.270f,  80f,     35f,      10.0f,   0.90f, new Color(0xFF, 0xAA, 0x33),  4.5f),
    BONFIRE (2.40f,  0.520f, 140f,     70f,      20.0f,   1.50f, new Color(0xFF, 0x99, 0x22),  8.0f),
    INFERNO (4.00f,  1.050f, 280f,    130f,      40.0f,   2.20f, new Color(0xFF, 0x77, 0x11), 13.0f);

    // ---- Felder ----------------------------------------------------------------

    /** Höhe der Flammenkolonne in Welteinheiten. */
    public final float flameHeight;

    /** Basisradius der Flammen in Welteinheiten. */
    public final float flameSpread;

    /** Flammen-Emissionsrate (Partikel / Sekunde). */
    public final float flameRate;

    /** Funken-Emissionsrate (Partikel / Sekunde). */
    public final float sparkRate;

    /** Rauch-Emissionsrate (Puffs / Sekunde). */
    public final float smokeRate;

    /** Basis-Lichtintensität des flackernden Feuerscheins. */
    public final float baseLightIntensity;

    /** Warme Lichtfarbe für die dynamische Punktlichtquelle. */
    public final Color lightColor;

    /**
     * Amplitude der Hitze-Verzerrung (HeatDistortion) in Pixeln.
     * Größere Feuer verzerren die Szene stärker.
     */
    public final float heatAmplitude;

    // ---- Konstruktor -----------------------------------------------------------

    FireType(float flameHeight, float flameSpread,
             float flameRate, float sparkRate, float smokeRate,
             float baseLightIntensity, Color lightColor, float heatAmplitude) {
        this.flameHeight        = flameHeight;
        this.flameSpread        = flameSpread;
        this.flameRate          = flameRate;
        this.sparkRate          = sparkRate;
        this.smokeRate          = smokeRate;
        this.baseLightIntensity = baseLightIntensity;
        this.lightColor         = lightColor;
        this.heatAmplitude      = heatAmplitude;
    }
}
