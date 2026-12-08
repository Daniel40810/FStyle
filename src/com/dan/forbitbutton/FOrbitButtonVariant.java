package com.dan.forbitbutton;

import java.awt.Color;

/**
 * Erscheinungsbild-Variante eines {@link FOrbitButton} im ReagenzglasBar-Stil.
 *
 * <p>Anders als {@code FButtonVariant} trägt jede Variante hier <b>vier</b>
 * Farben: das Glas-Farbpaar des Körpers ({@link #top}/{@link #bottom}) und ein
 * eigenes Farbpaar für die Orbit-Partikel ({@link #particleA}/{@link #particleB}).
 * Die Partikel dürfen leuchtender sein als der Körper, weil sie additiv in den
 * {@code FGlowBuffer} gerendert werden.</p>
 *
 * @author com.dan
 */
public enum FOrbitButtonVariant {

    /** Türkis&rarr;Weinrot &mdash; Standardaktion. */
    PRIMARY(new Color(0x00, 0xB5, 0xAD), new Color(0x8B, 0x00, 0x24),
            new Color(0x7C, 0xFF, 0xF4), new Color(0xFF, 0x6E, 0x8E), 18f, 78f),

    /** Bernstein&rarr;Magenta &mdash; hervorgehobene Sonderaktion. */
    ACCENT(new Color(0xFF, 0xA6, 0x2B), new Color(0x9B, 0x1B, 0x6E),
           new Color(0xFF, 0xE0, 0x9A), new Color(0xFF, 0x86, 0xD8), 20f, 84f),

    /** Weinrot&rarr;Dunkelrot &mdash; destruktive Aktion. */
    DANGER(new Color(0xB3, 0x00, 0x1B), new Color(0x4D, 0x00, 0x10),
           new Color(0xFF, 0x8A, 0x7A), new Color(0xFF, 0x2E, 0x4E), 22f, 92f),

    /** Grün&rarr;Türkis &mdash; Bestätigung, Speichern. */
    SUCCESS(new Color(0x00, 0xCC, 0x66), new Color(0x00, 0xB5, 0xAD),
            new Color(0xB6, 0xFF, 0xCE), new Color(0x66, 0xFF, 0xE8), 18f, 78f),

    /** Fast transparent &mdash; nur Rim und Orbit sichtbar (sekundäre Aktion). */
    GHOST(new Color(0x1B, 0x25, 0x30), new Color(0x10, 0x16, 0x1E),
          new Color(0xA8, 0xE6, 0xFF), new Color(0x6E, 0xB6, 0xE8), 6f, 46f);

    /** Verlaufsfarbe oben (Glaskörper). */
    public final Color top;
    /** Verlaufsfarbe unten (Glaskörper). */
    public final Color bottom;
    /** Leuchtfarbe des ersten Orbit-Partikels. */
    public final Color particleA;
    /** Leuchtfarbe des letzten Orbit-Partikels (dazwischen wird interpoliert). */
    public final Color particleB;
    /** Deckkraft der Glasfläche im Ruhezustand (0..255). */
    public final float restAlpha;
    /** Deckkraft der Glasfläche bei vollem Hover (0..255). */
    public final float hoverAlpha;

    FOrbitButtonVariant(Color top, Color bottom,
                        Color particleA, Color particleB,
                        float restAlpha, float hoverAlpha) {
        this.top        = top;
        this.bottom     = bottom;
        this.particleA  = particleA;
        this.particleB  = particleB;
        this.restAlpha  = restAlpha;
        this.hoverAlpha = hoverAlpha;
    }
}
