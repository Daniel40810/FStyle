package com.dan.ftidalgauge;

/**
 * Astronomische Grundargumente der harmonischen Gezeitenanalyse (nach Schureman,
 * <i>Manual of Harmonic Analysis and Prediction of Tides</i>, Special Publication 98).
 *
 * <p>Liefert zu einem Zeitpunkt die mittleren L&auml;ngen von Mond, Sonne, Mondperig&auml;um,
 * aufsteigendem Mondknoten und Sonnenperig&auml;um sowie die mittlere Mondzeit
 * {@code tau}. Aus diesen sechs Gr&ouml;&szlig;en (den <i>Doodson-Argumenten</i>) l&auml;sst sich
 * das Gleichgewichtsargument jeder Partialtide als ganzzahlige Linearkombination
 * bilden &mdash; siehe {@link FTidalConstituent}.</p>
 *
 * <p>Alle Winkel in <b>Grad</b>, alle Zeiten als UTC-Millisekunden seit Epoch.
 * Reine Utility-Klasse, nicht instanziierbar, ohne Zustand und damit thread-sicher.</p>
 *
 * @author com.dan
 */
public final class FTideAstronomy {

    /** Julianisches Datum der Schureman-Epoche 1899-12-31 12:00 UT. */
    public static final double EPOCH_JD = 2415020.0;

    /** Millisekunden pro Stunde. */
    public static final double MS_PER_HOUR = 3600000.0;

    /** Millisekunden pro Tag. */
    public static final double MS_PER_DAY = 86400000.0;

    // ---- Grundargumente zum Zeitpunkt t (Grad) ----

    /** Mittlere L&auml;nge des Mondes {@code s}. */
    public final double s;
    /** Mittlere L&auml;nge der Sonne {@code h}. */
    public final double h;
    /** Mittlere L&auml;nge des Mondperig&auml;ums {@code p}. */
    public final double p;
    /** Mittlere L&auml;nge des aufsteigenden Mondknotens {@code N}. */
    public final double n;
    /** Mittlere L&auml;nge des Sonnenperig&auml;ums {@code p1}. */
    public final double p1;
    /** Mittlere Mondzeit {@code tau} (Stundenwinkel des mittleren Mondes). */
    public final double tau;

    private FTideAstronomy(double s, double h, double p, double n, double p1, double tau) {
        this.s = s;
        this.h = h;
        this.p = p;
        this.n = n;
        this.p1 = p1;
        this.tau = tau;
    }

    /**
     * Berechnet die Grundargumente f&uuml;r einen UTC-Zeitpunkt.
     *
     * @param epochMillis Zeitpunkt in Millisekunden seit 1970-01-01T00:00:00Z
     * @return unver&auml;nderlicher Satz der sechs Doodson-Argumente
     */
    public static FTideAstronomy at(long epochMillis) {
        double jd = epochMillis / MS_PER_DAY + 2440587.5;
        double t = (jd - EPOCH_JD) / 36525.0;            // julianische Jahrhunderte
        double t2 = t * t;
        double t3 = t2 * t;

        double s  = 277.0248 + 481267.8906 * t + 0.0020    * t2 + 0.00000206 * t3;
        double h  = 280.1895 +  36000.7689 * t + 0.0003025 * t2;
        double p  = 334.3853 +   4069.0340 * t - 0.010340  * t2 - 0.0000124  * t3;
        double n  = 259.1560 -   1934.1420 * t + 0.002078  * t2 + 0.0000022  * t3;
        double p1 = 281.2208 +      1.7192 * t + 0.000453  * t2 + 0.000003   * t3;

        // Stunden des laufenden UT-Tages
        double dayFraction = (jd + 0.5) - Math.floor(jd + 0.5);
        double hoursUT = dayFraction * 24.0;

        // Mittlere Sonnenzeit als Stundenwinkel ab unterer Kulmination
        double tSolar = 15.0 * hoursUT + 180.0;
        // Mittlere Mondzeit
        double tau = tSolar + norm(h) - norm(s);

        return new FTideAstronomy(norm(s), norm(h), norm(p), norm(n), norm(p1), norm(tau));
    }

    /** Normiert einen Winkel auf [0, 360). */
    public static double norm(double deg) {
        double v = deg % 360.0;
        return v < 0.0 ? v + 360.0 : v;
    }

    /** Normiert einen Winkel auf (-180, 180]. */
    public static double normSigned(double deg) {
        double v = norm(deg);
        return v > 180.0 ? v - 360.0 : v;
    }

    static double sinDeg(double deg) { return Math.sin(Math.toRadians(deg)); }
    static double cosDeg(double deg) { return Math.cos(Math.toRadians(deg)); }

    @Override
    public String toString() {
        return String.format("FTideAstronomy[tau=%.3f s=%.3f h=%.3f p=%.3f N=%.3f p1=%.3f]",
                tau, s, h, p, n, p1);
    }
}
