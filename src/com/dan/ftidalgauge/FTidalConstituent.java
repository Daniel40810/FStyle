package com.dan.ftidalgauge;

/**
 * Partialtiden (harmonische Konstituenten) der Gezeiten.
 *
 * <p>Jede Partialtide ist &uuml;ber ihre sechs <b>Doodson-Zahlen</b> definiert. Das
 * Gleichgewichtsargument ergibt sich als ganzzahlige Linearkombination der
 * astronomischen Grundargumente (siehe {@link FTideAstronomy}):</p>
 *
 * <pre>
 *   V = d1*tau + d2*s + d3*h + d4*p + d5*N + d6*p1 + offset
 * </pre>
 *
 * <p>Die Winkelgeschwindigkeit folgt daraus automatisch aus den bekannten
 * &Auml;nderungsraten der Grundargumente &mdash; sie ist <i>nicht</i> separat hartcodiert,
 * sondern wird berechnet und stimmt auf 1e-6 &deg;/h mit den amtlichen Werten
 * (z.&nbsp;B. M2 = 28.9841042 &deg;/h) &uuml;berein.</p>
 *
 * <p>Zus&auml;tzlich liefert jede Konstituente ihre <b>Knotenkorrektur</b>
 * ({@link #nodeFactor(double)} und {@link #nodeAngle(double)}) nach Schureman.
 * Damit wird die 18,61-j&auml;hrige Nutationsperiode des Mondknotens korrekt
 * ber&uuml;cksichtigt &mdash; genau das unterscheidet eine echte Gezeitenvorhersage
 * von einem &uuml;berlagerten Sinus.</p>
 *
 * @author com.dan
 */
public enum FTidalConstituent {

    // ---------------------------------------------------------- halbt&auml;gig
    /** Haupt-Mondtide, halbt&auml;gig. 28.9841042&deg;/h &mdash; die dominante Partialtide. */
    M2("M2", "Haupt-Mondtide", 2, 0, 0, 0, 0, 0, 0.0, NodeSet.M2),
    /** Haupt-Sonnentide, halbt&auml;gig. Exakt 30&deg;/h. */
    S2("S2", "Haupt-Sonnentide", 2, 2, -2, 0, 0, 0, 0.0, NodeSet.NONE),
    /** Gro&szlig;e elliptische Mondtide (Perig&auml;um/Apog&auml;um-Modulation von M2). */
    N2("N2", "Elliptische Mondtide", 2, -1, 0, 1, 0, 0, 0.0, NodeSet.M2),
    /** Deklinationstide Mond+Sonne, halbt&auml;gig. */
    K2("K2", "Deklinationstide", 2, 2, 0, 0, 0, 0, 0.0, NodeSet.K2),

    // ---------------------------------------------------------- eint&auml;gig
    /** Deklinationstide Mond+Sonne, eint&auml;gig. */
    K1("K1", "Deklinationstide (eintaegig)", 1, 1, 0, 0, 0, 0, 90.0, NodeSet.K1),
    /** Haupt-Monddeklinationstide, eint&auml;gig. */
    O1("O1", "Monddeklinationstide", 1, -1, 0, 0, 0, 0, -90.0, NodeSet.O1),
    /** Haupt-Sonnendeklinationstide, eint&auml;gig. */
    P1("P1", "Sonnendeklinationstide", 1, 1, -2, 0, 0, 0, -90.0, NodeSet.NONE),
    /** Gro&szlig;e elliptische Tide, eint&auml;gig. */
    Q1("Q1", "Elliptische Tide (eintaegig)", 1, -2, 0, 1, 0, 0, -90.0, NodeSet.O1),

    // ---------------------------------------------------------- langperiodisch
    /** Halbmonatliche Mondtide (Spring-/Nipp-Modulation). */
    MF("Mf", "Halbmonatliche Mondtide", 0, 2, 0, 0, 0, 0, 0.0, NodeSet.MF),
    /** Monatliche Mondtide. */
    MM("Mm", "Monatliche Mondtide", 0, 1, 0, -1, 0, 0, 0.0, NodeSet.MM),
    /** Halbj&auml;hrliche Sonnentide. */
    SSA("Ssa", "Halbjaehrliche Sonnentide", 0, 0, 2, 0, 0, 0, 0.0, NodeSet.NONE),

    // ---------------------------------------------------------- Flachwasser
    /** Erste Oberschwingung von M2 &mdash; pr&auml;gt Wattenmeer-Asymmetrie. */
    M4("M4", "Oberschwingung von M2", 4, 0, 0, 0, 0, 0, 0.0, NodeSet.M4),
    /** Zusammengesetzte Flachwassertide aus M2 und S2. */
    MS4("MS4", "Flachwassertide M2+S2", 4, 2, -2, 0, 0, 0, 0.0, NodeSet.M2),
    /** Dritteltagstide, Flachwasseranteil. */
    M6("M6", "Zweite Oberschwingung von M2", 6, 0, 0, 0, 0, 0, 0.0, NodeSet.M6);

    // ---- &Auml;nderungsraten der Grundargumente in Grad pro Stunde ----
    private static final double D_TAU = 14.49205211;
    private static final double D_S   =  0.54901653;
    private static final double D_H   =  0.04106864;
    private static final double D_P   =  0.00464183;
    private static final double D_N   = -0.00220641;
    private static final double D_P1  =  0.00000196;

    /** Art der Knotenkorrektur nach Schureman. */
    private enum NodeSet { NONE, M2, K1, O1, K2, M4, M6, MF, MM }

    private final String symbol;
    private final String description;
    private final int d1, d2, d3, d4, d5, d6;
    private final double offsetDeg;
    private final NodeSet nodeSet;
    private final double speedDegPerHour;

    FTidalConstituent(String symbol, String description,
                      int d1, int d2, int d3, int d4, int d5, int d6,
                      double offsetDeg, NodeSet nodeSet) {
        this.symbol = symbol;
        this.description = description;
        this.d1 = d1; this.d2 = d2; this.d3 = d3;
        this.d4 = d4; this.d5 = d5; this.d6 = d6;
        this.offsetDeg = offsetDeg;
        this.nodeSet = nodeSet;
        this.speedDegPerHour =
                d1 * D_TAU + d2 * D_S + d3 * D_H + d4 * D_P + d5 * D_N + d6 * D_P1;
    }

    /** Kurzsymbol, z.&nbsp;B. {@code "M2"}. */
    public String getSymbol() { return symbol; }

    /** Klartextbeschreibung der Partialtide. */
    public String getDescription() { return description; }

    /** Winkelgeschwindigkeit in Grad pro Stunde (aus den Doodson-Zahlen abgeleitet). */
    public double getSpeedDegPerHour() { return speedDegPerHour; }

    /** Periode in Stunden. */
    public double getPeriodHours() {
        return speedDegPerHour == 0.0 ? Double.POSITIVE_INFINITY : 360.0 / speedDegPerHour;
    }

    /** {@code true}, wenn es sich um eine halbt&auml;gige Partialtide handelt. */
    public boolean isSemiDiurnal() { return d1 == 2; }

    /** {@code true}, wenn es sich um eine eint&auml;gige Partialtide handelt. */
    public boolean isDiurnal() { return d1 == 1; }

    /** {@code true} f&uuml;r Flachwasser-/Oberschwingungsanteile. */
    public boolean isShallowWater() { return d1 >= 4; }

    /**
     * Gleichgewichtsargument {@code V} in Grad (ohne Knotenwinkel {@code u}).
     *
     * @param a astronomische Grundargumente zum gew&uuml;nschten Zeitpunkt
     */
    public double equilibriumArgument(FTideAstronomy a) {
        double v = d1 * a.tau + d2 * a.s + d3 * a.h + d4 * a.p + d5 * a.n + d6 * a.p1 + offsetDeg;
        return FTideAstronomy.norm(v);
    }

    /**
     * Knotenfaktor {@code f} (dimensionslos, typ. 0.8&hellip;1.2) nach Schureman.
     *
     * @param nDeg L&auml;nge des aufsteigenden Mondknotens in Grad
     */
    public double nodeFactor(double nDeg) {
        double c1 = FTideAstronomy.cosDeg(nDeg);
        double c2 = FTideAstronomy.cosDeg(2.0 * nDeg);
        double c3 = FTideAstronomy.cosDeg(3.0 * nDeg);
        switch (nodeSet) {
            case M2: return 1.0004 - 0.0373 * c1 + 0.0002 * c2;
            case K1: return 1.0060 + 0.1150 * c1 - 0.0088 * c2 + 0.0006 * c3;
            case O1: return 1.0089 + 0.1871 * c1 - 0.0147 * c2 + 0.0014 * c3;
            case K2: return 1.0241 + 0.2863 * c1 + 0.0083 * c2 - 0.0015 * c3;
            case M4: {
                double f = 1.0004 - 0.0373 * c1 + 0.0002 * c2;
                return f * f;
            }
            case M6: {
                double f = 1.0004 - 0.0373 * c1 + 0.0002 * c2;
                return f * f * f;
            }
            case MF: return 1.0429 + 0.4135 * c1 - 0.0040 * c2;
            case MM: return 1.0000 - 0.1300 * c1 + 0.0013 * c2;
            case NONE:
            default:  return 1.0;
        }
    }

    /**
     * Knotenwinkel {@code u} in Grad nach Schureman.
     *
     * @param nDeg L&auml;nge des aufsteigenden Mondknotens in Grad
     */
    public double nodeAngle(double nDeg) {
        double s1 = FTideAstronomy.sinDeg(nDeg);
        double s2 = FTideAstronomy.sinDeg(2.0 * nDeg);
        double s3 = FTideAstronomy.sinDeg(3.0 * nDeg);
        switch (nodeSet) {
            case M2: return -2.14 * s1;
            case K1: return -8.86 * s1 + 0.68 * s2 - 0.07 * s3;
            case O1: return 10.80 * s1 - 1.34 * s2 + 0.19 * s3;
            case K2: return -17.74 * s1 + 0.68 * s2 - 0.04 * s3;
            case M4: return 2.0 * (-2.14 * s1);
            case M6: return 3.0 * (-2.14 * s1);
            case MF: return -23.74 * s1 + 2.68 * s2 - 0.38 * s3;
            case MM:
            case NONE:
            default:  return 0.0;
        }
    }

    /** Sucht eine Konstituente anhand ihres Symbols ({@code null}, wenn unbekannt). */
    public static FTidalConstituent bySymbol(String symbol) {
        if (symbol == null) return null;
        String s = symbol.trim();
        for (FTidalConstituent c : values()) {
            if (c.symbol.equalsIgnoreCase(s)) return c;
        }
        return null;
    }

    @Override
    public String toString() { return symbol; }
}
