package com.dan.ftidalgauge;

import java.awt.Color;
import java.io.Serializable;

/**
 * Eine Sturmflut-Schwelle: benannter Wasserstand, der als leuchtende Linie
 * im Diagramm und als Marke an der Messlatte gezeichnet wird.
 *
 * <p>Die Skala orientiert sich an der deutschen Sturmflut-Klassifikation
 * (BSH): Sturmflut ab 1,5&nbsp;m &uuml;ber mittlerem Hochwasser, schwere Sturmflut
 * ab 2,5&nbsp;m, sehr schwere Sturmflut ab 3,5&nbsp;m.</p>
 *
 * @author com.dan
 */
public final class FStormThreshold implements Serializable, Comparable<FStormThreshold> {

    private static final long serialVersionUID = 1L;

    /** Gelb &mdash; erh&ouml;hter Wasserstand. */
    public static final Color LEVEL_WATCH  = new Color(0xF2, 0xC0, 0x36);
    /** Orange &mdash; Sturmflut. */
    public static final Color LEVEL_SURGE  = new Color(0xF2, 0x8B, 0x23);
    /** Rot &mdash; schwere Sturmflut. */
    public static final Color LEVEL_SEVERE = new Color(0xE2, 0x4B, 0x4A);
    /** Weinrot &mdash; sehr schwere Sturmflut (F-Stil-Akzent). */
    public static final Color LEVEL_EXTREME = new Color(0x8B, 0x00, 0x24);

    private final String label;
    private final double levelMeters;
    private final Color color;

    /**
     * @param label       Anzeigename, z.&nbsp;B. {@code "Schwere Sturmflut"}
     * @param levelMeters Schwellenwert in Metern &uuml;ber Pegelnull
     * @param color       Leuchtfarbe der Linie
     */
    public FStormThreshold(String label, double levelMeters, Color color) {
        this.label = label == null ? "" : label;
        this.levelMeters = levelMeters;
        this.color = color == null ? LEVEL_SURGE : color;
    }

    public String getLabel()       { return label; }
    public double getLevelMeters() { return levelMeters; }
    public Color getColor()        { return color; }

    /** Standardsatz der deutschen Nordseek&uuml;ste, bezogen auf ein mittleres Hochwasser {@code mhw}. */
    public static FStormThreshold[] germanNorthSeaDefaults(double mhw) {
        return new FStormThreshold[] {
            new FStormThreshold("Erhoehter Wasserstand", mhw + 1.0, LEVEL_WATCH),
            new FStormThreshold("Sturmflut",             mhw + 1.5, LEVEL_SURGE),
            new FStormThreshold("Schwere Sturmflut",     mhw + 2.5, LEVEL_SEVERE),
            new FStormThreshold("Sehr schwere Sturmflut", mhw + 3.5, LEVEL_EXTREME)
        };
    }

    @Override
    public int compareTo(FStormThreshold o) {
        return Double.compare(levelMeters, o.levelMeters);
    }

    @Override
    public String toString() {
        return String.format("%s (%.2f m)", label, levelMeters);
    }
}
