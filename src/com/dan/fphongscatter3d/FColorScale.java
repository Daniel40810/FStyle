package com.dan.fphongscatter3d;

import java.awt.Color;

/**
 * Farbverläufe für die fünfte Datendimension des {@link FPhongScatter3D}.
 *
 * <p>Jede Skala ist eine Liste von Stützfarben, zwischen denen linear interpoliert wird.
 * {@link #colorAt(float)} nimmt einen normierten Wert 0&hellip;1 und liefert die zugehörige Farbe.
 * Als Enum ist die Skala im NetBeans-Property-Sheet automatisch ein Dropdown.</p>
 *
 * @author com.dan
 */
public enum FColorScale {

    /** Weinrot &rarr; Türkis — die Hausfarben des F-Stils. */
    WINE_TEAL(new int[]{0x8B0024, 0xB3001B, 0x8E3A63, 0x4C5C86, 0x00857F, 0x00B5AD, 0x7CF5EE}),

    /** Perzeptiv gleichabständig, dunkelviolett &rarr; gelb. Wissenschaftlicher Standard. */
    VIRIDIS(new int[]{0x440154, 0x414487, 0x2A788E, 0x22A884, 0x7AD151, 0xFDE725}),

    /** Perzeptiv gleichabständig, dunkelblau &rarr; magenta &rarr; gelb. */
    PLASMA(new int[]{0x0D0887, 0x6A00A8, 0xB12A90, 0xE16462, 0xFCA636, 0xF0F921}),

    /** Regenbogen mit gleichmäßiger Helligkeit — hoher Kontrast für dichte Punktwolken. */
    TURBO(new int[]{0x30123B, 0x4669DB, 0x28BBEC, 0x1AE4B6, 0xA4FC3B, 0xFABA39, 0xF05B12, 0x7A0403}),

    /** Kühle Laborskala, Nachtblau &rarr; Eis. */
    ICE(new int[]{0x0B1A2A, 0x14456B, 0x1E7AAF, 0x49B6D6, 0x9FE7F0, 0xE8FBFF}),

    /** Warm, Anthrazit &rarr; Bernstein — gute Alternative bei Rot-Grün-Sehschwäche. */
    AMBER(new int[]{0x1A1206, 0x5A3305, 0x99590A, 0xD08A19, 0xF2BE4B, 0xFFE9A8}),

    /** Neutrale Graustufen — wenn die Farbe nicht ablenken soll. */
    MONO(new int[]{0x14181F, 0x3A424E, 0x6C7686, 0xA3ADBB, 0xDCE3EA});

    private final int[] stops;

    FColorScale(int[] stops) {
        this.stops = stops;
    }

    /** Anzahl der Stützfarben. */
    public int getStopCount() {
        return stops.length;
    }

    /** Stützfarbe {@code i} als RGB-Integer. */
    public int getStopRgb(int i) {
        return stops[i];
    }

    /**
     * Farbe für einen normierten Wert.
     *
     * @param t 0&hellip;1 (wird geklemmt)
     */
    public Color colorAt(float t) {
        return new Color(rgbAt(t));
    }

    /** Wie {@link #colorAt(float)}, aber ohne {@link Color}-Allokation (für Hochfrequenz-Pfade). */
    public int rgbAt(float t) {
        if (t <= 0f || Float.isNaN(t)) {
            return stops[0];
        }
        if (t >= 1f) {
            return stops[stops.length - 1];
        }
        float scaled = t * (stops.length - 1);
        int i = (int) scaled;
        if (i >= stops.length - 1) {
            i = stops.length - 2;
        }
        float f = scaled - i;

        int a = stops[i];
        int b = stops[i + 1];
        int r = lerp((a >> 16) & 0xFF, (b >> 16) & 0xFF, f);
        int g = lerp((a >> 8) & 0xFF, (b >> 8) & 0xFF, f);
        int bl = lerp(a & 0xFF, b & 0xFF, f);
        return (r << 16) | (g << 8) | bl;
    }

    private static int lerp(int a, int b, float t) {
        int v = Math.round(a + (b - a) * t);
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
