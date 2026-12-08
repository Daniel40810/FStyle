package com.dan.ffrostpanel;

import java.awt.Color;

/**
 * Farbstimmung der Vereisung.
 *
 * <p>Vier Rollen: der helle {@link #getCore() Kern} eines frischen Astes, die
 * kühlere {@link #getEdge() Kante} der älteren Kristalle, der
 * {@link #getVeil() Schleier} der beschlagenen Scheibe und das
 * {@link #getSparkle() Funkeln} einzelner Facetten.</p>
 *
 * @author com.dan
 */
public enum FFrostPalette {

    /** Gletscher &mdash; weißes Eis mit kühlem Blaustich. */
    GLACIER("Gletscher",
            new Color(0xEA, 0xFB, 0xFF), new Color(0x7F, 0xC8, 0xE8),
            new Color(0xDC, 0xEE, 0xF8), new Color(0xFF, 0xFF, 0xFF)),

    /** Hausfarben &mdash; türkise Kristalle auf dunklem Glas. */
    F_STYLE("F-Style",
            new Color(0xEA, 0xFB, 0xFF), new Color(0x00, 0xB5, 0xAD),
            new Color(0xCF, 0xEF, 0xF0), new Color(0x7F, 0xFF, 0xEF)),

    /** Mondlicht &mdash; blauviolettes Eis, kalte Nacht. */
    MOONLIGHT("Mondlicht",
            new Color(0xE8, 0xEC, 0xFF), new Color(0x6E, 0x7E, 0xD8),
            new Color(0xC9, 0xCF, 0xF0), new Color(0xFF, 0xFF, 0xFF)),

    /** Trockeneis &mdash; fast farbloses Grau, sehr sachlich. */
    MONO("Trockeneis",
            new Color(0xFF, 0xFF, 0xFF), new Color(0x9A, 0xA4, 0xAE),
            new Color(0xD8, 0xDE, 0xE6), new Color(0xFF, 0xFF, 0xFF));

    private final String displayName;
    private final Color  core;
    private final Color  edge;
    private final Color  veil;
    private final Color  sparkle;

    FFrostPalette(String displayName, Color core, Color edge, Color veil, Color sparkle) {
        this.displayName = displayName;
        this.core    = core;
        this.edge    = edge;
        this.veil    = veil;
        this.sparkle = sparkle;
    }

    /** Farbe eines frisch gewachsenen Astes. */
    public Color getCore() { return core; }

    /** Farbe der älteren, dickeren Kristalle. */
    public Color getEdge() { return edge; }

    /** Farbe des Beschlags über dem Inhalt. */
    public Color getVeil() { return veil; }

    /** Farbe der funkelnden Facetten. */
    public Color getSparkle() { return sparkle; }

    /** Mischung zwischen Kern und Kante; {@code age} 0 = frisch, 1 = alt. */
    public Color iceAt(double age) {
        float t = (float) (age < 0 ? 0 : (age > 1 ? 1 : age));
        return new Color(
                Math.round(core.getRed()   + (edge.getRed()   - core.getRed())   * t),
                Math.round(core.getGreen() + (edge.getGreen() - core.getGreen()) * t),
                Math.round(core.getBlue()  + (edge.getBlue()  - core.getBlue())  * t));
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
