package com.dan.fpendulumwave;

import java.awt.Color;

/**
 * Komplette Farbpaletten für {@link FPendulumWave}.
 * <p>
 * Die Kugeln erhalten einen Farbverlauf über die Reihe (erstes bis letztes
 * Pendel), sodass die Welle als wandernder Farbverlauf sichtbar wird. Dazu
 * kommen Faden-, Gestell- und Hintergrund-/Glühfarben. Als Enum direkt
 * NetBeans-Palette-tauglich (Dropdown im Property-Sheet).
 *
 * @author com.dan
 */
public enum FPendulumWavePreset {

    /** Standard: Türkis→Weinrot-Verlauf im Laboratory-Dark-Look. */
    LABORATORY_DARK("Labor Dark",
            new Color(0x00, 0xB5, 0xAD),        // Reihenanfang (Türkis)
            new Color(0x8B, 0x00, 0x24),        // Reihenende (Weinrot)
            new Color(160, 210, 245, 170),      // Faden
            new Color(0x24, 0x2E, 0x3C),        // Gestell hell
            new Color(0x11, 0x16, 0x1E),        // Gestell dunkel
            new Color(0x9F, 0xF6, 0xFF)),       // Glüh-/Puls-Farbe

    /** Regenbogen-Verlauf: klassische Pendelwellen-Optik über den Farbkreis. */
    SPECTRUM("Spektrum",
            new Color(0xFF, 0x3B, 0x3B),        // wird in getBallColor per HSB überschrieben
            new Color(0x9B, 0x30, 0xFF),
            new Color(200, 210, 230, 170),
            new Color(0x20, 0x24, 0x30),
            new Color(0x0E, 0x10, 0x18),
            new Color(0xFF, 0xFF, 0xFF)) {
        @Override
        public Color getBallColor(int index, int total) {
            // Voller Farbkreis über die Reihe (0°..300°), gesättigt & hell
            float h = total > 1 ? (index / (float) (total - 1)) * 0.83f : 0f;
            return Color.getHSBColor(h, 0.78f, 1.0f);
        }
    },

    /** Neon-Cyberpunk: Magenta→Cyan, kräftiges Leuchten. */
    NEON_CYBERPUNK("Neon-Cyberpunk",
            new Color(0xFF, 0x2B, 0xD6),
            new Color(0x16, 0xF2, 0xE6),
            new Color(255, 140, 240, 160),
            new Color(0x2E, 0x10, 0x40),
            new Color(0x14, 0x04, 0x1E),
            new Color(0xFF, 0xE0, 0xFF)),

    /** Sonnenuntergang: warmer Orange→Violett-Verlauf. */
    SUNSET("Sonnenuntergang",
            new Color(0xFF, 0xB0, 0x3A),
            new Color(0x7A, 0x1F, 0xA2),
            new Color(230, 190, 150, 165),
            new Color(0x2A, 0x18, 0x24),
            new Color(0x12, 0x0A, 0x14),
            new Color(0xFF, 0xE8, 0xC0)),

    /** Tiefsee: kühler Türkis→Dunkelblau-Verlauf, ruhige Anmutung. */
    DEEP_OCEAN("Tiefsee",
            new Color(0x3F, 0xC1, 0xD9),
            new Color(0x0A, 0x2A, 0x66),
            new Color(150, 200, 230, 165),
            new Color(0x14, 0x28, 0x38),
            new Color(0x06, 0x10, 0x1C),
            new Color(0xD8, 0xF6, 0xFF));

    private final String displayName;
    private final Color  ballStart;
    private final Color  ballEnd;
    private final Color  stringColor;
    private final Color  rigColorTop;
    private final Color  rigColorBottom;
    private final Color  glowColor;

    FPendulumWavePreset(String displayName, Color ballStart, Color ballEnd,
                        Color stringColor, Color rigColorTop, Color rigColorBottom,
                        Color glowColor) {
        this.displayName    = displayName;
        this.ballStart      = ballStart;
        this.ballEnd        = ballEnd;
        this.stringColor    = stringColor;
        this.rigColorTop    = rigColorTop;
        this.rigColorBottom = rigColorBottom;
        this.glowColor      = glowColor;
    }

    public String getDisplayName()    { return displayName; }
    public Color  getStringColor()    { return stringColor; }
    public Color  getRigColorTop()    { return rigColorTop; }
    public Color  getRigColorBottom() { return rigColorBottom; }
    public Color  getGlowColor()      { return glowColor; }

    /**
     * Kugelfarbe für Pendel {@code index} von {@code total}. Standard ist ein
     * linearer Verlauf von {@code ballStart} nach {@code ballEnd}; einzelne
     * Presets (z. B. {@link #SPECTRUM}) überschreiben dies.
     */
    public Color getBallColor(int index, int total) {
        if (total <= 1) return ballStart;
        float t = index / (float) (total - 1);
        return blend(ballStart, ballEnd, t);
    }

    private static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
            Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
            Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    @Override
    public String toString() { return displayName; }   // Combo-tauglich
}
