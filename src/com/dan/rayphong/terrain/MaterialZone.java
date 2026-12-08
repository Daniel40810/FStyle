package com.dan.rayphong.terrain;

import java.awt.Color;

/**
 * <b>MaterialZone</b> &mdash; ordnet jedem Punkt auf dem Terrain eine Farbe zu,
 * basierend auf normierter H&ouml;he und Hangneigung.
 *
 * <p>Das Modell vereinfacht die reale Vegetations-Staffelung auf vier H&ouml;henzonen
 * mit weichen &Uuml;berg&auml;ngen (Smoothstep). Steile H&auml;nge &uuml;berblenden
 * unabh&auml;ngig von der H&ouml;he zu einer eigenen Felsfarbe &mdash; damit sind
 * Felsklippen immer nackt, egal ob sie in der Gras- oder Schneezone liegen.</p>
 *
 * <p>Instanzen werden typischerweise aus einem {@link TerrainType} erzeugt
 * (Convenience-Methode {@link #fromType}) und dann von {@link TerrainShader}
 * pro Fragment abgefragt.</p>
 *
 * @author com.dan
 */
public final class MaterialZone {

    // ---- Zonenfarben (als 0-1 Float) -----

    private final float z0r, z0g, z0b;
    private final float z1r, z1g, z1b;
    private final float z2r, z2g, z2b;
    private final float z3r, z3g, z3b;
    private final float sr,  sg,  sb;   // Steilhang-Farbe

    // ---- Zonengrenzen (normierte Hoehe 0..1) -----

    private final float zone0Max;
    private final float zone1Max;
    private final float zone2Max;

    // ---- Steigung -----

    private final float slopeThreshold;

    // ---- Uebergangsbreite -----

    /** Halbe Breite des Smoothstep-Uebergangs zwischen Zonen, in normierter Hoehe. */
    private static final float TRANSITION = 0.06f;

    // ================================================================ Konstruktor

    /**
     * @param zone0Color     Farbe der tiefsten Zone
     * @param zone1Color     Farbe der Hauptzone
     * @param zone2Color     Farbe der H&ouml;henzone
     * @param zone3Color     Farbe der Gipfelzone
     * @param zone0Max       normierte H&ouml;he (0..1) Obergrenze Zone 0
     * @param zone1Max       normierte H&ouml;he Obergrenze Zone 1
     * @param zone2Max       normierte H&ouml;he Obergrenze Zone 2
     * @param slopeThreshold Hangneigung (0..1) ab der {@code slopeColor} greift
     * @param slopeColor     Farbe f&uuml;r steile Fl&auml;chen
     */
    public MaterialZone(Color zone0Color, Color zone1Color,
                        Color zone2Color, Color zone3Color,
                        float zone0Max, float zone1Max, float zone2Max,
                        float slopeThreshold, Color slopeColor) {
        z0r = zone0Color.getRed()   / 255f;
        z0g = zone0Color.getGreen() / 255f;
        z0b = zone0Color.getBlue()  / 255f;

        z1r = zone1Color.getRed()   / 255f;
        z1g = zone1Color.getGreen() / 255f;
        z1b = zone1Color.getBlue()  / 255f;

        z2r = zone2Color.getRed()   / 255f;
        z2g = zone2Color.getGreen() / 255f;
        z2b = zone2Color.getBlue()  / 255f;

        z3r = zone3Color.getRed()   / 255f;
        z3g = zone3Color.getGreen() / 255f;
        z3b = zone3Color.getBlue()  / 255f;

        sr = slopeColor.getRed()   / 255f;
        sg = slopeColor.getGreen() / 255f;
        sb = slopeColor.getBlue()  / 255f;

        this.zone0Max       = zone0Max;
        this.zone1Max       = zone1Max;
        this.zone2Max       = zone2Max;
        this.slopeThreshold = slopeThreshold;
    }

    // ================================================================ Factory

    /**
     * Erzeugt eine {@link MaterialZone} aus einem {@link TerrainType}.
     */
    public static MaterialZone fromType(TerrainType type) {
        return new MaterialZone(
            type.zone0Color, type.zone1Color, type.zone2Color, type.zone3Color,
            type.zone0Max, type.zone1Max, type.zone2Max,
            type.slopeThreshold, type.slopeColor
        );
    }

    // ================================================================ Farbabfrage

    /**
     * Bestimmt die RGB-Farbe (0..1 je Kanal) f&uuml;r einen Terrain-Punkt.
     *
     * @param normalizedHeight normierte H&ouml;he 0..1 (0 = Tiefpunkt, 1 = Gipfel)
     * @param slope            Hangneigung 0..1 (0 = flach, 1 = senkrecht)
     * @return float[3] mit {r, g, b} in [0, 1]
     */
    public float[] colorAt(float normalizedHeight, float slope) {
        // 1. Hoehen-basierte Farbe (weiche Uebergaenge)
        float r, g, b;
        if (normalizedHeight < zone0Max) {
            float t = smoothstep(zone0Max - TRANSITION, zone0Max + TRANSITION, normalizedHeight);
            r = z0r + t * (z1r - z0r);
            g = z0g + t * (z1g - z0g);
            b = z0b + t * (z1b - z0b);
        } else if (normalizedHeight < zone1Max) {
            float t = smoothstep(zone1Max - TRANSITION, zone1Max + TRANSITION, normalizedHeight);
            r = z1r + t * (z2r - z1r);
            g = z1g + t * (z2g - z1g);
            b = z1b + t * (z2b - z1b);
        } else if (normalizedHeight < zone2Max) {
            float t = smoothstep(zone2Max - TRANSITION, zone2Max + TRANSITION, normalizedHeight);
            r = z2r + t * (z3r - z2r);
            g = z2g + t * (z3g - z2g);
            b = z2b + t * (z3b - z2b);
        } else {
            r = z3r;
            g = z3g;
            b = z3b;
        }

        // 2. Hangneigung: ab slopeThreshold ueberblenden zu slopeColor
        if (slope > slopeThreshold) {
            float slopeMix = smoothstep(slopeThreshold, slopeThreshold + 0.12f, slope);
            r = r + slopeMix * (sr - r);
            g = g + slopeMix * (sg - g);
            b = b + slopeMix * (sb - b);
        }

        return new float[]{r, g, b};
    }

    // ================================================================ Smoothstep

    /**
     * Hermite-Smoothstep: 0 bei {@code edge0}, 1 bei {@code edge1}, kubisch dazwischen.
     */
    private static float smoothstep(float edge0, float edge1, float x) {
        float t = (x - edge0) / (edge1 - edge0);
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }
}
