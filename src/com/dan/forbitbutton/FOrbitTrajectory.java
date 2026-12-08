package com.dan.forbitbutton;

/**
 * Bahnkurve, auf der die Orbit-Partikel eines {@link FOrbitButton} laufen.
 *
 * <p>Jede Bahn ist rein analytisch parametrisiert &mdash; kein {@code Shape},
 * keine Sampling-Tabelle, damit die Position in jedem Frame (und für jeden
 * Schweif-Stützpunkt) billig neu berechnet werden kann.</p>
 *
 * <p>Der Parameter {@code t} läuft über [0,1); die Bahn ist um {@code (cx,cy)}
 * zentriert und in {@code rx}/{@code ry} skaliert. Die visuelle
 * <b>Tiefe</b> ergibt sich aus der y-Abweichung: unten = vorne (vor dem
 * Button-Körper), oben = hinten (dahinter). Genau daraus entsteht der
 * 3D-Eindruck des umlaufenden Rings.</p>
 *
 * @author com.dan
 */
public enum FOrbitTrajectory {

    /** Klassische Ellipse &mdash; folgt der Proportion des Buttons. */
    ELLIPSE("Ellipse"),
    /** Echter Kreis (Mittelwert aus rx/ry) &mdash; ruhig, gleichmäßig. */
    CIRCLE("Kreis"),
    /** Superellipse (Exponent 4) &mdash; folgt der Kontur eines Rundrechtecks. */
    SQUIRCLE("Squircle"),
    /** Liegende Acht (Gerono-Lemniskate) &mdash; verspielt, kreuzt die Mitte. */
    LEMNISCATE("Liegende Acht"),
    /** Ellipse mit dreifach moduliertem Radius &mdash; pulsierendes Blütenmuster. */
    SPIRAL("Rosette");

    private final String displayName;

    FOrbitTrajectory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Berechnet den Bahnpunkt zum Parameter {@code t}.
     *
     * @param t   Bahnparameter, sinnvoll in [0,1) (andere Werte werden gefaltet)
     * @param cx  Mittelpunkt x
     * @param cy  Mittelpunkt y
     * @param rx  Halbachse x
     * @param ry  Halbachse y
     * @param out Ergebnis-Array der Länge &ge;&nbsp;2: {@code out[0]=x, out[1]=y}
     */
    public void point(double t, double cx, double cy, double rx, double ry, double[] out) {
        double a = t * 2.0 * Math.PI;
        double c = Math.cos(a);
        double s = Math.sin(a);

        switch (this) {
            case CIRCLE: {
                double r = (rx + ry) * 0.5;
                out[0] = cx + r * c;
                out[1] = cy + r * s;
                break;
            }
            case SQUIRCLE: {
                // |x/rx|^4 + |y/ry|^4 = 1  ->  Exponent 2/4 = 0.5
                out[0] = cx + rx * sgnPow(c, 0.5);
                out[1] = cy + ry * sgnPow(s, 0.5);
                break;
            }
            case LEMNISCATE: {
                out[0] = cx + rx * c;
                out[1] = cy + ry * (2.0 * s * c);   // = ry * sin(2a)
                break;
            }
            case SPIRAL: {
                double k = 0.72 + 0.28 * Math.sin(3.0 * a);
                out[0] = cx + rx * k * c;
                out[1] = cy + ry * k * s;
                break;
            }
            case ELLIPSE:
            default: {
                out[0] = cx + rx * c;
                out[1] = cy + ry * s;
                break;
            }
        }
    }

    /**
     * Tiefe des Bahnpunkts: {@code -1} = ganz hinten, {@code +1} = ganz vorne.
     * Abgeleitet aus der normierten y-Auslenkung.
     */
    public double depth(double t, double ry) {
        if (ry <= 0.0001) return 0.0;
        double[] p = new double[2];
        point(t, 0.0, 0.0, ry, ry, p);   // rx irrelevant für die y-Komponente
        double d = p[1] / ry;
        return d < -1.0 ? -1.0 : (d > 1.0 ? 1.0 : d);
    }

    private static double sgnPow(double v, double e) {
        double m = Math.pow(Math.abs(v), e);
        return v < 0 ? -m : m;
    }
}
