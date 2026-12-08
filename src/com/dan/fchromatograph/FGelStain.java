package com.dan.fchromatograph;

import java.awt.Color;

/**
 * Färbung des Gels &mdash; bestimmt Bandenfarbe, Leuchtkraft und Gel-Tönung.
 *
 * <p>Die Bandenfarbe verläuft von {@link #getBandTop() bandTop} (kurze
 * Laufweite, oben) nach {@link #getBandBottom() bandBottom} (weit gelaufen,
 * unten). Fluoreszenzfarbstoffe sind {@link #isUvOnly() uvOnly}: sie sind bei
 * Weißlicht kaum zu sehen und leuchten erst, wenn
 * {@link FChromatograph#setUvLight(boolean)} eingeschaltet wird.</p>
 *
 * @author com.dan
 */
public enum FGelStain {

    /** Hausfarben der Bibliothek: Türkis oben, Weinrot unten. */
    F_STYLE("F-Style",
            new Color(0x00, 0xB5, 0xAD), new Color(0x8B, 0x00, 0x24),
            new Color(0x00, 0xE0, 0xD4), 0.80, new Color(0x0A, 0x12, 0x1A), false),

    /** Coomassie-Brillantblau &mdash; klassische Proteinfärbung, kein Leuchten. */
    COOMASSIE("Coomassie-Blau",
            new Color(0x6E, 0xA8, 0xFF), new Color(0x14, 0x3A, 0x8C),
            new Color(0x3E, 0x7A, 0xFF), 0.14, new Color(0x0C, 0x11, 0x1E), false),

    /** Ethidiumbromid &mdash; unter UV orange-pink, sonst blass. */
    ETHIDIUM("Ethidiumbromid",
            new Color(0xFF, 0xA5, 0x78), new Color(0xC8, 0x2A, 0x5A),
            new Color(0xFF, 0x74, 0x8E), 1.00, new Color(0x16, 0x0B, 0x18), true),

    /** SYBR Green &mdash; grelles Grün unter UV. */
    SYBR_GREEN("SYBR Green",
            new Color(0xB4, 0xFF, 0x96), new Color(0x0E, 0xA5, 0x5C),
            new Color(0x62, 0xFF, 0xA4), 1.00, new Color(0x08, 0x14, 0x10), true),

    /** Silberfärbung &mdash; metallisch grau, sehr kontrastreich, kein Leuchten. */
    SILVER("Silberfärbung",
            new Color(0xEE, 0xF3, 0xFA), new Color(0x5E, 0x6A, 0x7C),
            new Color(0xC8, 0xD8, 0xF0), 0.10, new Color(0x10, 0x13, 0x1A), false),

    /** Fluorescein &mdash; giftgrün-gelbe Fluoreszenz. */
    FLUORESCEIN("Fluorescein",
            new Color(0xF0, 0xFF, 0x8A), new Color(0x8F, 0xC0, 0x00),
            new Color(0xDC, 0xFF, 0x4A), 0.95, new Color(0x11, 0x15, 0x08), true);

    private final String  displayName;
    private final Color   bandTop;
    private final Color   bandBottom;
    private final Color   glowColor;
    private final double  glowFactor;
    private final Color   gelTint;
    private final boolean uvOnly;

    FGelStain(String displayName, Color bandTop, Color bandBottom,
              Color glowColor, double glowFactor, Color gelTint, boolean uvOnly) {
        this.displayName = displayName;
        this.bandTop     = bandTop;
        this.bandBottom  = bandBottom;
        this.glowColor   = glowColor;
        this.glowFactor  = glowFactor;
        this.gelTint     = gelTint;
        this.uvOnly      = uvOnly;
    }

    /** Bandenfarbe bei R<sub>f</sub>&nbsp;=&nbsp;0 (dicht an der Tasche). */
    public Color getBandTop() { return bandTop; }

    /** Bandenfarbe bei R<sub>f</sub>&nbsp;=&nbsp;1 (an der Laufmittelfront). */
    public Color getBandBottom() { return bandBottom; }

    /** Farbe des additiven Leuchtens um die Bande. */
    public Color getGlowColor() { return glowColor; }

    /** Leuchtstärke 0.0&ndash;1.0; Farbstoffe ohne Fluoreszenz liegen nahe 0. */
    public double getGlowFactor() { return glowFactor; }

    /** Tönung, die das Gel unter UV-Licht annimmt. */
    public Color getGelTint() { return gelTint; }

    /** {@code true}, wenn die Banden erst unter UV-Licht sichtbar werden. */
    public boolean isUvOnly() { return uvOnly; }

    /** Farbe der Bande für eine Laufweite. */
    public Color bandColorAt(double rf) {
        float t = (float) (rf < 0 ? 0 : (rf > 1 ? 1 : rf));
        return new Color(
                Math.round(bandTop.getRed()   + (bandBottom.getRed()   - bandTop.getRed())   * t),
                Math.round(bandTop.getGreen() + (bandBottom.getGreen() - bandTop.getGreen()) * t),
                Math.round(bandTop.getBlue()  + (bandBottom.getBlue()  - bandTop.getBlue())  * t));
    }

    /** Anzeigename für Statuszeile und Property-Sheet. */
    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
