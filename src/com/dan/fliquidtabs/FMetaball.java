package com.dan.fliquidtabs;

import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Analytische Metaball-Verbindung zwischen zwei Kreisen &mdash; die
 * &bdquo;Quecksilber-Brücke&ldquo; des {@link FLiquidTabBar}.
 *
 * <p>Statt ein Distanzfeld pixelweise auszuwerten (teuer, unscharf), wird die
 * Brücke rein geometrisch konstruiert: Aus den Tangentenwinkeln beider Kreise
 * ergeben sich vier Ansatzpunkte, die durch zwei kubische Bézier-Kurven mit
 * <b>konkaver</b> Wölbung verbunden werden. Das Ergebnis ist scharf, billig und
 * exakt an die Kreisränder angeschmiegt.</p>
 *
 * <p>Die Brücke <b>reißt ab</b>, sobald der Abstand {@code maxDistFactor}
 * &times; (r1 + r2) überschreitet &mdash; genau dieser Moment erzeugt den
 * charakteristischen Tropfen-Effekt beim Tab-Wechsel.</p>
 *
 * <p>Reine Utility-Klasse &mdash; nicht instanziierbar, keine Abhängigkeiten
 * außer {@code java.awt.geom}.</p>
 *
 * @author com.dan
 */
public final class FMetaball {

    private FMetaball() { }

    /** Standard-Krümmung der Brückenflanken (0 = gerade, 1 = stark konkav). */
    public static final double DEFAULT_CURVATURE = 0.5;

    /** Standard-Länge der Bézier-Griffe. */
    public static final double DEFAULT_HANDLE_SIZE = 2.4;

    /** Standard-Abrissfaktor: Brücke reißt bei {@code d > 2.5 * (r1 + r2)}. */
    public static final double DEFAULT_MAX_DIST_FACTOR = 2.5;

    private static final double HALF_PI = Math.PI / 2.0;

    /**
     * Brücke mit Standardparametern.
     *
     * @return die Brückenfläche oder {@code null}, wenn keine besteht
     *         (zu weit auseinander, deckungsgleich, oder ein Kreis steckt
     *         vollständig im anderen)
     */
    public static Path2D.Double bridge(double x1, double y1, double r1,
                                       double x2, double y2, double r2) {
        return bridge(x1, y1, r1, x2, y2, r2,
                DEFAULT_HANDLE_SIZE, DEFAULT_CURVATURE, DEFAULT_MAX_DIST_FACTOR);
    }

    /**
     * Konstruiert die Brückenfläche zwischen zwei Kreisen.
     *
     * @param handleSize     Länge der Bézier-Griffe (typ. 2.0&ndash;3.0)
     * @param curvature      Wölbung der Flanken, 0..1 (typ. 0.5)
     * @param maxDistFactor  Abrissabstand als Vielfaches von {@code r1 + r2}
     * @return Brückenfläche oder {@code null}, wenn keine Verbindung besteht
     */
    public static Path2D.Double bridge(double x1, double y1, double r1,
                                       double x2, double y2, double r2,
                                       double handleSize, double curvature,
                                       double maxDistFactor) {
        if (r1 <= 0.0 || r2 <= 0.0) return null;

        double dx = x2 - x1;
        double dy = y2 - y1;
        double d = Math.sqrt(dx * dx + dy * dy);

        if (d < 1e-6) return null;                       // deckungsgleich
        if (d > (r1 + r2) * maxDistFactor) return null;  // abgerissen
        if (d <= Math.abs(r1 - r2)) return null;         // einer steckt im anderen

        double v = clamp(curvature, 0.0, 1.0);

        // Halbe Öffnungswinkel der Schnittkreise (0, solange sie sich nicht schneiden)
        double u1 = 0.0;
        double u2 = 0.0;
        if (d < r1 + r2) {
            u1 = Math.acos(clamp((r1 * r1 + d * d - r2 * r2) / (2 * r1 * d), -1.0, 1.0));
            u2 = Math.acos(clamp((r2 * r2 + d * d - r1 * r1) / (2 * r2 * d), -1.0, 1.0));
        }

        double angle1 = Math.atan2(dy, dx);                            // Achse c1→c2
        double angle2 = Math.acos(clamp((r1 - r2) / d, -1.0, 1.0));    // äußere Tangente

        // Ansatzwinkel auf beiden Kreisen, zwischen Schnitt- und Tangentenlage
        // interpoliert — v steuert, wie weit die Brücke "umgreift".
        double a1a = angle1 + u1 + (angle2 - u1) * v;
        double a1b = angle1 - u1 - (angle2 - u1) * v;
        double a2a = angle1 + Math.PI - u2 - (Math.PI - u2 - angle2) * v;
        double a2b = angle1 - Math.PI + u2 + (Math.PI - u2 - angle2) * v;

        double p1ax = x1 + Math.cos(a1a) * r1, p1ay = y1 + Math.sin(a1a) * r1;
        double p1bx = x1 + Math.cos(a1b) * r1, p1by = y1 + Math.sin(a1b) * r1;
        double p2ax = x2 + Math.cos(a2a) * r2, p2ay = y2 + Math.sin(a2a) * r2;
        double p2bx = x2 + Math.cos(a2b) * r2, p2by = y2 + Math.sin(a2b) * r2;

        // Griffe verkürzen, je weiter die Kreise auseinanderdriften — dadurch
        // wird die Taille dünner, bis die Brücke reißt.
        double ax = p2ax - p1ax;
        double ay = p2ay - p1ay;
        double totalRadius = r1 + r2;
        double f = Math.min(v * handleSize, Math.sqrt(ax * ax + ay * ay) / totalRadius);
        f *= Math.min(1.0, d * 2.0 / totalRadius);

        double h1 = r1 * f;
        double h2 = r2 * f;

        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        p.moveTo(p1ax, p1ay);
        p.curveTo(p1ax + h1 * Math.cos(a1a - HALF_PI), p1ay + h1 * Math.sin(a1a - HALF_PI),
                  p2ax + h2 * Math.cos(a2a + HALF_PI), p2ay + h2 * Math.sin(a2a + HALF_PI),
                  p2ax, p2ay);
        p.lineTo(p2bx, p2by);
        p.curveTo(p2bx + h2 * Math.cos(a2b - HALF_PI), p2by + h2 * Math.sin(a2b - HALF_PI),
                  p1bx + h1 * Math.cos(a1b + HALF_PI), p1by + h1 * Math.sin(a1b + HALF_PI),
                  p1bx, p1by);
        p.closePath();
        return p;
    }

    /**
     * Bequemer Kurzweg: liefert die Vereinigung beider Kreise mit ihrer Brücke
     * als eine einzige Fläche &mdash; wichtig, damit halbtransparente Füllungen
     * an den Übergängen nicht doppelt aufgetragen werden.
     */
    public static Area blob(double x1, double y1, double r1,
                            double x2, double y2, double r2) {
        Area a = new Area(new Ellipse2D.Double(x1 - r1, y1 - r1, r1 * 2, r1 * 2));
        if (r2 > 0.0) {
            a.add(new Area(new Ellipse2D.Double(x2 - r2, y2 - r2, r2 * 2, r2 * 2)));
            Path2D.Double b = bridge(x1, y1, r1, x2, y2, r2);
            if (b != null) a.add(new Area(b));
        }
        return a;
    }

    /**
     * {@code true}, wenn bei diesem Abstand noch eine Brücke besteht.
     * Nützlich, um den Abriss-Moment für einen Effekt (Ripple, Spritzer)
     * abzugreifen.
     */
    public static boolean isConnected(double x1, double y1, double r1,
                                      double x2, double y2, double r2,
                                      double maxDistFactor) {
        if (r1 <= 0.0 || r2 <= 0.0) return false;
        double dx = x2 - x1, dy = y2 - y1;
        double d = Math.sqrt(dx * dx + dy * dy);
        return d >= 1e-6 && d <= (r1 + r2) * maxDistFactor && d > Math.abs(r1 - r2);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
