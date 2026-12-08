package com.dan.fchargebutton;

import java.awt.Color;

/**
 * Erscheinungsbild-Variante eines {@link FChargeButton}.
 *
 * <p>Jede Variante beschreibt ein <b>Elektrolyt</b>: die Farbe der gespeicherten
 * Energie im Gehäuse ({@link #fillLow} unten &rarr; {@link #fillHigh} an der
 * Oberfläche), die Farbe der Lichtbögen ({@link #arc}) und die Warnfarbe für
 * den vollen, scharfen Zustand ({@link #armed}).</p>
 *
 * @author com.dan
 */
public enum FChargeButtonVariant {

    /** Türkis&rarr;Weinrot &mdash; das Haus-Elektrolyt. */
    PRIMARY(new Color(0x8B, 0x00, 0x24), new Color(0x00, 0xB5, 0xAD),
            new Color(0x9C, 0xFF, 0xF6), new Color(0xFF, 0xC4, 0x4D), 22f, 84f),

    /** Bernstein&rarr;Magenta &mdash; hervorgehobene Sonderaktion. */
    ACCENT(new Color(0x9B, 0x1B, 0x6E), new Color(0xFF, 0xA6, 0x2B),
           new Color(0xFF, 0xE3, 0xA6), new Color(0xFF, 0x8A, 0xE0), 24f, 90f),

    /** Weinrot&rarr;Glutrot &mdash; destruktive Aktion, sichtbar gefährlich. */
    DANGER(new Color(0x4D, 0x00, 0x10), new Color(0xE0, 0x2A, 0x2A),
           new Color(0xFF, 0xA8, 0x8A), new Color(0xFF, 0x3A, 0x3A), 26f, 96f),

    /** Grün&rarr;Türkis &mdash; Bestätigung, Speichern, Freigabe. */
    SUCCESS(new Color(0x00, 0x6E, 0x4A), new Color(0x2B, 0xFF, 0xA6),
            new Color(0xC6, 0xFF, 0xE4), new Color(0x7C, 0xFF, 0xD0), 22f, 84f),

    /** Kaltes Blau &mdash; neutrale Anzeige (Akku, Kontingent, Puffer). */
    PLASMA(new Color(0x10, 0x2A, 0x5E), new Color(0x4D, 0xB8, 0xFF),
           new Color(0xD6, 0xF0, 0xFF), new Color(0x9A, 0xD8, 0xFF), 20f, 80f);

    /** Farbe der Energie am Boden des Gehäuses. */
    public final Color fillLow;
    /** Farbe der Energie an der Oberfläche (Meniskus). */
    public final Color fillHigh;
    /** Farbe der Lichtbögen zwischen den Elektroden. */
    public final Color arc;
    /** Warnfarbe im vollen, scharfen Zustand. */
    public final Color armed;
    /** Deckkraft der Gehäusefläche im Ruhezustand (0..255). */
    public final float restAlpha;
    /** Deckkraft der Gehäusefläche bei vollem Hover (0..255). */
    public final float hoverAlpha;

    FChargeButtonVariant(Color fillLow, Color fillHigh, Color arc, Color armed,
                         float restAlpha, float hoverAlpha) {
        this.fillLow    = fillLow;
        this.fillHigh   = fillHigh;
        this.arc        = arc;
        this.armed      = armed;
        this.restAlpha  = restAlpha;
        this.hoverAlpha = hoverAlpha;
    }
}
