package com.dan.fchargebutton;

import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Erzeugt Blitzgeometrie &mdash; die Lichtbögen zwischen den Elektroden eines
 * {@link FChargeButton}.
 *
 * <p>Verfahren: <b>rekursive Mittelpunktverschiebung</b>. Man beginnt mit der
 * geraden Strecke zwischen zwei Punkten, verschiebt den Mittelpunkt senkrecht
 * zur Strecke um einen Zufallsbetrag und wiederholt das für beide Hälften mit
 * halbierter Amplitude. Nach {@code detail} Runden entsteht eine gezackte
 * Polylinie, deren Rauheit über alle Längenskalen gleich aussieht &mdash;
 * genau der selbstähnliche Charakter eines echten Funkens. Ein einfacher
 * Zufalls-Polygonzug wirkt dagegen wie eine zittrige Linie, nicht wie eine
 * Entladung.</p>
 *
 * <p>Optional entstehen an den Stützstellen <b>Verzweigungen</b>: kürzere
 * Nebenäste, die vom Hauptkanal abzweigen und ins Leere laufen.</p>
 *
 * <p>Reine Geometrie &mdash; kein Swing, kein Zustand, alles statisch und mit
 * übergebenem {@link Random} reproduzierbar.</p>
 *
 * @author com.dan
 */
public final class FArcGenerator {

    private FArcGenerator() { }

    /** Obergrenze der Rekursionstiefe (2^10 Segmente sind mehr als genug). */
    public static final int MAX_DETAIL = 10;

    /**
     * Baut einen Blitzkanal von {@code (x1,y1)} nach {@code (x2,y2)}.
     *
     * @param detail   Rekursionstiefe 0..{@value #MAX_DETAIL} (0 = gerade Linie)
     * @param jitter   maximale Auslenkung des ersten Mittelpunkts in Pixeln
     * @param rnd      Zufallsquelle (für reproduzierbare Tests fest setzen)
     * @return Pfad mit 2^detail + 1 Stützpunkten
     */
    public static Path2D.Double bolt(double x1, double y1, double x2, double y2,
                                     int detail, double jitter, Random rnd) {
        double[][] pts = polyline(x1, y1, x2, y2, detail, jitter, rnd);
        Path2D.Double p = new Path2D.Double();
        p.moveTo(pts[0][0], pts[0][1]);
        for (int i = 1; i < pts.length; i++) {
            p.lineTo(pts[i][0], pts[i][1]);
        }
        return p;
    }

    /**
     * Wie {@link #bolt}, liefert aber die Stützpunkte selbst &mdash; nötig,
     * wenn man an ihnen Verzweigungen ansetzen oder Leuchtpunkte platzieren will.
     *
     * @return Array der Länge {@code 2^detail + 1}, je {@code {x, y}}
     */
    public static double[][] polyline(double x1, double y1, double x2, double y2,
                                      int detail, double jitter, Random rnd) {
        int d = detail < 0 ? 0 : (detail > MAX_DETAIL ? MAX_DETAIL : detail);
        int n = (1 << d) + 1;

        double[] xs = new double[n];
        double[] ys = new double[n];
        xs[0] = x1; ys[0] = y1;
        xs[n - 1] = x2; ys[n - 1] = y2;

        // Einheits-Normale der Gesamtstrecke: entlang ihr wird verschoben
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        double nx, ny;
        if (len < 1e-9) { nx = 0; ny = 1; } else { nx = -dy / len; ny = dx / len; }

        double amp = jitter;
        for (int step = (n - 1); step > 1; step >>= 1) {
            int half = step >> 1;
            for (int i = 0; i + step < n; i += step) {
                int mid = i + half;
                double mx = (xs[i] + xs[i + step]) * 0.5;
                double my = (ys[i] + ys[i + step]) * 0.5;
                double off = (rnd.nextDouble() * 2.0 - 1.0) * amp;
                xs[mid] = mx + nx * off;
                ys[mid] = my + ny * off;
            }
            amp *= 0.55;   // jede Runde deutlich feiner
        }

        double[][] out = new double[n][2];
        for (int i = 0; i < n; i++) {
            out[i][0] = xs[i];
            out[i][1] = ys[i];
        }
        return out;
    }

    /**
     * Erzeugt Nebenäste zu einem Hauptkanal.
     *
     * @param main        Stützpunkte des Hauptkanals (aus {@link #polyline})
     * @param probability Wahrscheinlichkeit je Stützstelle (0..1)
     * @param lengthFrac  Länge eines Astes relativ zur Gesamtstrecke (typ. 0.15&ndash;0.4)
     * @param detail      Rekursionstiefe der Äste
     * @param jitter      Auslenkung der Äste
     */
    public static List<Path2D.Double> branches(double[][] main, double probability,
                                               double lengthFrac, int detail,
                                               double jitter, Random rnd) {
        List<Path2D.Double> out = new ArrayList<Path2D.Double>();
        if (main == null || main.length < 3 || probability <= 0) return out;

        double totalX = main[main.length - 1][0] - main[0][0];
        double totalY = main[main.length - 1][1] - main[0][1];
        double total  = Math.hypot(totalX, totalY);
        if (total < 1e-6) return out;

        for (int i = 1; i < main.length - 1; i++) {
            if (rnd.nextDouble() > probability) continue;

            // Richtung: Tangente, um einen Zufallswinkel gekippt
            double tx = main[i + 1][0] - main[i - 1][0];
            double ty = main[i + 1][1] - main[i - 1][1];
            double tl = Math.hypot(tx, ty);
            if (tl < 1e-6) continue;
            tx /= tl; ty /= tl;

            double ang = (rnd.nextDouble() * 2.0 - 1.0) * 1.0;   // ±~57°
            double cos = Math.cos(ang), sin = Math.sin(ang);
            double bx = tx * cos - ty * sin;
            double by = tx * sin + ty * cos;

            double blen = total * lengthFrac * (0.5 + rnd.nextDouble());
            out.add(bolt(main[i][0], main[i][1],
                    main[i][0] + bx * blen, main[i][1] + by * blen,
                    detail, jitter * 0.6, rnd));
        }
        return out;
    }

    /**
     * Bequemer Komplettbogen: Hauptkanal plus Verzweigungen in einem Pfad.
     * Für den Fall, dass man alles mit demselben Stroke zeichnet.
     */
    public static Path2D.Double boltWithBranches(double x1, double y1,
                                                 double x2, double y2,
                                                 int detail, double jitter,
                                                 double branchProbability,
                                                 Random rnd) {
        double[][] main = polyline(x1, y1, x2, y2, detail, jitter, rnd);
        Path2D.Double p = new Path2D.Double();
        p.moveTo(main[0][0], main[0][1]);
        for (int i = 1; i < main.length; i++) p.lineTo(main[i][0], main[i][1]);

        for (Path2D.Double b : branches(main, branchProbability, 0.28,
                Math.max(1, detail - 2), jitter, rnd)) {
            p.append(b, false);
        }
        return p;
    }
}
