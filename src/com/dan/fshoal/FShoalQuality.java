package com.dan.fshoal;

import java.awt.Color;

/**
 * Datenqualit&auml;t eines Punktes, abgeleitet aus seiner Abweichung vom Kategorie-Mittel
 * (robuster z-Score &uuml;ber den Median der absoluten Abweichungen).
 *
 * <p>Die Klasse ist die formale Fassung der Schwarm-Metapher: {@link #CONSISTENT}e Punkte
 * schwimmen dicht im Verband, {@link #DRIFTING}e Punkte h&auml;ngen am Rand,
 * {@link #OUTLIER} schert aus und schwimmt allein.</p>
 *
 * @author com.dan
 */
public enum FShoalQuality {

    /** Innerhalb der Norm &mdash; volle Koh&auml;sion. */
    CONSISTENT("konsistent", 1.00f, new Color(0x39, 0xC6, 0x7A)),

    /** Erh&ouml;hte Abweichung &mdash; h&auml;ngt am Rand des Schwarms. */
    DRIFTING("abweichend", 0.45f, new Color(0xF2, 0xA6, 0x23)),

    /** Ausrei&szlig;er &mdash; verl&auml;sst den Verband. */
    OUTLIER("Ausreißer", 0.08f, new Color(0xE2, 0x4B, 0x4A));

    /** Anzeigename f&uuml;r Overlay und Legende. */
    public final String displayName;

    /** Faktor, mit dem die Koh&auml;sions-/Alignment-Kraft skaliert wird (1 = voll). */
    public final float cohesionFactor;

    /** Signalfarbe f&uuml;r Legende, Overlay-Akzent und Ausrei&szlig;er-Halo. */
    public final Color signalColor;

    FShoalQuality(String displayName, float cohesionFactor, Color signalColor) {
        this.displayName = displayName;
        this.cohesionFactor = cohesionFactor;
        this.signalColor = signalColor;
    }

    /**
     * Klassifiziert anhand des robusten z-Scores.
     *
     * @param robustZ |Wert - Median| / (1.4826 * MAD) der eigenen Kategorie
     */
    public static FShoalQuality fromRobustZ(double robustZ) {
        double z = Math.abs(robustZ);
        if (z >= 3.0) {
            return OUTLIER;
        }
        if (z >= 1.6) {
            return DRIFTING;
        }
        return CONSISTENT;
    }
}
