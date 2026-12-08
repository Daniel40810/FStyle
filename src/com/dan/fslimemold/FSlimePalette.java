package com.dan.fslimemold;

import java.awt.Color;

/**
 * Farbskala der Pheromonspur.
 *
 * <p>Vier Stützstellen von &bdquo;fast leer&ldquo; bis &bdquo;dicht
 * befahren&ldquo;. Aus ihnen baut die Komponente eine 256-Einträge-Tabelle mit
 * Alpha-Rampe, damit dünne Spuren das Substrat durchscheinen lassen und dichte
 * Adern hell aufleuchten.</p>
 *
 * @author com.dan
 */
public enum FSlimePalette {

    /** Hausfarben: aus dem Dunkel über Weinrot nach Türkis, Spitzen fast weiß. */
    F_STYLE("F-Style",
            new Color(0x0A, 0x0E, 0x16), new Color(0x6E, 0x00, 0x20),
            new Color(0x00, 0xB5, 0xAD), new Color(0xEA, 0xFB, 0xFF),
            new Color(0x00, 0xE0, 0xD4)),

    /** Biolumineszenz &mdash; Tiefsee-Blau nach Türkisgrün. */
    BIOLUMINESCENCE("Biolumineszenz",
            new Color(0x03, 0x0A, 0x12), new Color(0x0B, 0x3B, 0x6E),
            new Color(0x2F, 0xE3, 0xC8), new Color(0xEA, 0xFF, 0xFB),
            new Color(0x2F, 0xE3, 0xC8)),

    /** Nährkultur &mdash; warmes Bernstein auf braunem Agar. */
    AMBER_CULTURE("Nährkultur",
            new Color(0x12, 0x0A, 0x04), new Color(0x6B, 0x3B, 0x00),
            new Color(0xFF, 0xB0, 0x20), new Color(0xFF, 0xF3, 0xD0),
            new Color(0xFF, 0xB0, 0x20)),

    /** Plasma &mdash; Violett nach Magenta, für die große Show. */
    PLASMA("Plasma",
            new Color(0x0A, 0x04, 0x10), new Color(0x5B, 0x0A, 0x8A),
            new Color(0xE0, 0x4A, 0xDF), new Color(0xFF, 0xE6, 0xFF),
            new Color(0xE0, 0x4A, 0xDF)),

    /** Eis &mdash; kühles Blau, sehr klarer Kontrast. */
    ICE("Eis",
            new Color(0x04, 0x0A, 0x12), new Color(0x12, 0x3A, 0x6B),
            new Color(0x6E, 0xC8, 0xFF), new Color(0xFF, 0xFF, 0xFF),
            new Color(0x6E, 0xC8, 0xFF)),

    /** Graustufen &mdash; sachlich, für Screenshots und Druck. */
    MONO("Graustufen",
            new Color(0x08, 0x08, 0x0A), new Color(0x3A, 0x3A, 0x44),
            new Color(0xC8, 0xD8, 0xE6), new Color(0xFF, 0xFF, 0xFF),
            new Color(0xC8, 0xD8, 0xE6));

    private final String displayName;
    private final Color  c0;
    private final Color  c1;
    private final Color  c2;
    private final Color  c3;
    private final Color  accent;

    FSlimePalette(String displayName, Color c0, Color c1, Color c2, Color c3, Color accent) {
        this.displayName = displayName;
        this.c0 = c0;
        this.c1 = c1;
        this.c2 = c2;
        this.c3 = c3;
        this.accent = accent;
    }

    /** Stützstelle 0..3 der Skala. */
    public Color getStop(int i) {
        switch (i) {
            case 0:  return c0;
            case 1:  return c1;
            case 2:  return c2;
            default: return c3;
        }
    }

    /** Leitfarbe für Knoten, Kanten und Auswahl. */
    public Color getAccent() { return accent; }

    /**
     * Farbe für eine normierte Spurdichte 0..1 &mdash; ohne Alpha-Rampe,
     * die legt die Komponente drüber.
     */
    public Color colorAt(double t) {
        double v = t < 0 ? 0 : (t > 1 ? 1 : t);
        double seg = v * 3.0;
        int i = (int) seg;
        if (i > 2) i = 2;
        float f = (float) (seg - i);
        return lerp(getStop(i), getStop(i + 1), f);
    }

    private static Color lerp(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
