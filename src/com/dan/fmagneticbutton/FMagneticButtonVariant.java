package com.dan.fmagneticbutton;

import java.awt.Color;

/**
 * Erscheinungsbild-Variante eines {@link FMagneticButton} im
 * ReagenzglasBar-Stil.
 *
 * <p>Neben dem Glas-Farbpaar trägt jede Variante eine eigene
 * {@link #halo}-Farbe: das weiche Feldleuchten, das die deformierte Hülle
 * umgibt und beim Hover aufzieht.</p>
 *
 * @author com.dan
 */
public enum FMagneticButtonVariant {

    /** Türkis&rarr;Weinrot &mdash; Standardaktion. */
    PRIMARY(new Color(0x00, 0xB5, 0xAD), new Color(0x8B, 0x00, 0x24),
            new Color(0x7C, 0xFF, 0xF4), 22f, 96f),

    /** Bernstein&rarr;Magenta &mdash; hervorgehobene Sonderaktion. */
    ACCENT(new Color(0xFF, 0xA6, 0x2B), new Color(0x9B, 0x1B, 0x6E),
           new Color(0xFF, 0xD2, 0x8A), 24f, 104f),

    /** Weinrot&rarr;Dunkelrot &mdash; destruktive Aktion. */
    DANGER(new Color(0xB3, 0x00, 0x1B), new Color(0x4D, 0x00, 0x10),
           new Color(0xFF, 0x76, 0x76), 26f, 110f),

    /** Grün&rarr;Türkis &mdash; Bestätigung, Speichern. */
    SUCCESS(new Color(0x00, 0xCC, 0x66), new Color(0x00, 0xB5, 0xAD),
            new Color(0x9E, 0xFF, 0xC8), 22f, 96f),

    /** Fast transparent &mdash; nur Rand und Feldleuchten (sekundäre Aktion). */
    GHOST(new Color(0x1B, 0x25, 0x30), new Color(0x10, 0x16, 0x1E),
          new Color(0xA8, 0xE6, 0xFF), 8f, 54f);

    /** Verlaufsfarbe oben. */
    public final Color top;
    /** Verlaufsfarbe unten. */
    public final Color bottom;
    /** Farbe des Feldleuchtens um die Hülle. */
    public final Color halo;
    /** Deckkraft der Glasfläche im Ruhezustand (0..255). */
    public final float restAlpha;
    /** Deckkraft der Glasfläche bei vollem Hover (0..255). */
    public final float hoverAlpha;

    FMagneticButtonVariant(Color top, Color bottom, Color halo,
                           float restAlpha, float hoverAlpha) {
        this.top        = top;
        this.bottom     = bottom;
        this.halo       = halo;
        this.restAlpha  = restAlpha;
        this.hoverAlpha = hoverAlpha;
    }
}
