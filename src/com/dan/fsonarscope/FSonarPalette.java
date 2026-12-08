package com.dan.fsonarscope;

import java.awt.Color;

/**
 * Farbschema des Sonar-Scopes. Jede Palette liefert alle Farben, die {@link FSonarScope}
 * fuer Hintergrund, Bathymetrie-Verlauf, Sweep-Kegel, Gitter, Tiefenlinien und Kontakte
 * braucht. Java 8 kompatibel, keine externen Assets.
 *
 * <p>{@link #TURQUOISE} ist der ReagenzglasBar-Standard (Tuerkis/Weinrot),
 * {@link #PHOSPHOR_GREEN} der klassische Radar-Look, {@link #AMBER} eine warme
 * Bernstein-Variante.</p>
 */
public enum FSonarPalette {

    /** ReagenzglasBar: tiefes Nachtblau, Tuerkis-Relief, weinrote Kontakte. */
    TURQUOISE(
            new Color(0x06, 0x0B, 0x11),   // background
            new Color(0x0C, 0x1A, 0x22),   // vignette / Aussenring
            new Color(0x03, 0x1A, 0x25),   // terrainDeep
            new Color(0x0B, 0x7C, 0x79),   // terrainMid
            new Color(0x8C, 0xE8, 0xDA),   // terrainShallow
            new Color(0x00, 0xE5, 0xD8),   // sweep
            new Color(0x2A, 0x6E, 0x78),   // grid
            new Color(0x9F, 0xF3, 0xE8),   // contour
            new Color(0xFF, 0xC1, 0x66),   // contact
            new Color(0xB3, 0x00, 0x1B),   // contactSelected
            new Color(0xE6, 0xFA, 0xF8),   // text
            new Color(0x6E, 0x93, 0x9B)    // textMuted
    ),

    /** Klassischer Phosphor-Radarschirm. */
    PHOSPHOR_GREEN(
            new Color(0x02, 0x08, 0x04),
            new Color(0x06, 0x16, 0x0B),
            new Color(0x03, 0x1A, 0x0D),
            new Color(0x16, 0x76, 0x3F),
            new Color(0xA6, 0xEE, 0x9C),
            new Color(0x66, 0xFF, 0x66),
            new Color(0x2C, 0x6B, 0x3C),
            new Color(0xB6, 0xFF, 0xB0),
            new Color(0xFF, 0xF1, 0x76),
            new Color(0xFF, 0x6D, 0x3B),
            new Color(0xE4, 0xFF, 0xE0),
            new Color(0x74, 0x9E, 0x7A)
    ),

    /** Warme Bernstein-Variante (alte Monochrom-Monitore). */
    AMBER(
            new Color(0x0B, 0x07, 0x02),
            new Color(0x1A, 0x11, 0x05),
            new Color(0x24, 0x12, 0x02),
            new Color(0x93, 0x55, 0x12),
            new Color(0xF2, 0xCE, 0x96),
            new Color(0xFF, 0xB3, 0x00),
            new Color(0x6E, 0x4A, 0x1C),
            new Color(0xFF, 0xCC, 0x80),
            new Color(0xFF, 0xF3, 0xC4),
            new Color(0xFF, 0x45, 0x22),
            new Color(0xFF, 0xF0, 0xD8),
            new Color(0xA0, 0x7C, 0x4E)
    );

    public final Color background;
    public final Color vignette;
    public final Color terrainDeep;
    public final Color terrainMid;
    public final Color terrainShallow;
    public final Color sweep;
    public final Color grid;
    public final Color contour;
    public final Color contact;
    public final Color contactSelected;
    public final Color text;
    public final Color textMuted;

    FSonarPalette(Color background, Color vignette,
                  Color terrainDeep, Color terrainMid, Color terrainShallow,
                  Color sweep, Color grid, Color contour,
                  Color contact, Color contactSelected,
                  Color text, Color textMuted) {
        this.background = background;
        this.vignette = vignette;
        this.terrainDeep = terrainDeep;
        this.terrainMid = terrainMid;
        this.terrainShallow = terrainShallow;
        this.sweep = sweep;
        this.grid = grid;
        this.contour = contour;
        this.contact = contact;
        this.contactSelected = contactSelected;
        this.text = text;
        this.textMuted = textMuted;
    }

    /**
     * Farbe des Meeresbodens fuer eine normierte Tiefe.
     *
     * @param t 0 = flachster Punkt, 1 = tiefster Punkt
     */
    public Color terrainColor(float t) {
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        if (t < 0.5f) {
            return mix(terrainShallow, terrainMid, t * 2f);
        }
        return mix(terrainMid, terrainDeep, (t - 0.5f) * 2f);
    }

    private static Color mix(Color a, Color b, float t) {
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(clamp(r), clamp(g), clamp(bl));
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
