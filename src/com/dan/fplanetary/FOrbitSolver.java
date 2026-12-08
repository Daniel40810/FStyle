package com.dan.fplanetary;

import com.dan.rayphong.Vec3;

/**
 * Physikalisch korrekte Keplerbahnen für {@link FPlanetaryData}.
 *
 * <p>Ablauf pro Frame und Planet: mittlere Anomalie {@code M = M0 + n·t} mit der mittleren
 * Bewegung {@code n = 2π/T} und der Umlaufzeit {@code T = 2π·a^(3/2)} (3. Keplersches Gesetz
 * mit {@code µ = 1}). Aus {@code M} wird per Newton-Iteration die exzentrische Anomalie
 * {@code E} aus {@code M = E − e·sin E} gelöst, daraus die wahre Anomalie {@code ν} und der
 * Radius {@code r = a·(1 − e·cos E)}. Der perifokale Punkt wird über
 * {@code Rz(Ω)·Rx(i)·Rz(ω)} in den Weltraum gedreht und auf das y-up-Weltsystem des
 * Rasterizers abgebildet.</p>
 *
 * <p>Reine Utility-Klasse: statisch, zustandslos, keine Allokationen außer dem Ergebnisvektor.</p>
 */
public final class FOrbitSolver {

    /** Standard-Gravitationsparameter der Szene. 1.0 macht T = 2π·a^1.5. */
    public static final double MU = 1.0d;

    private static final int MAX_NEWTON_STEPS = 12;
    private static final double NEWTON_EPSILON = 1e-10d;

    private FOrbitSolver() {
    }

    /** Umlaufzeit aus der großen Halbachse (3. Keplersches Gesetz). */
    public static double period(double semiMajorAxis) {
        double a = Math.max(1e-6d, semiMajorAxis);
        return 2d * Math.PI * Math.sqrt((a * a * a) / MU);
    }

    /** Mittlere Bewegung {@code n = 2π/T} in rad pro Zeiteinheit. */
    public static double meanMotion(double semiMajorAxis) {
        return 2d * Math.PI / period(semiMajorAxis);
    }

    /** Mittlere Anomalie zur Zeit {@code t}, normiert auf {@code [0, 2π)}. */
    public static double meanAnomaly(double semiMajorAxis, double meanAnomalyEpoch, double t) {
        return wrapTwoPi(meanAnomalyEpoch + meanMotion(semiMajorAxis) * t);
    }

    /**
     * Löst die Keplergleichung {@code M = E − e·sin E} per Newton-Raphson.
     * Startwert nach Danby, damit auch stark exzentrische Bahnen in wenigen Schritten konvergieren.
     */
    public static double eccentricAnomaly(double meanAnomaly, double eccentricity) {
        double e = eccentricity < 0d ? 0d : (eccentricity > 0.99d ? 0.99d : eccentricity);
        double m = wrapTwoPi(meanAnomaly);
        if (e < 1e-9d) {
            return m; // Kreisbahn: E == M
        }

        double eA = m + e * Math.sin(m) * (1d + e * Math.cos(m)); // Danby-Startwert
        for (int i = 0; i < MAX_NEWTON_STEPS; i++) {
            double f = eA - e * Math.sin(eA) - m;
            double fPrime = 1d - e * Math.cos(eA);
            if (Math.abs(fPrime) < 1e-12d) {
                break;
            }
            double delta = f / fPrime;
            eA -= delta;
            if (Math.abs(delta) < NEWTON_EPSILON) {
                break;
            }
        }
        return eA;
    }

    /** Wahre Anomalie aus exzentrischer Anomalie. */
    public static double trueAnomaly(double eccentricAnomaly, double eccentricity) {
        double e = eccentricity < 0d ? 0d : (eccentricity > 0.99d ? 0.99d : eccentricity);
        double halfE = eccentricAnomaly * 0.5d;
        return 2d * Math.atan2(Math.sqrt(1d + e) * Math.sin(halfE),
                               Math.sqrt(1d - e) * Math.cos(halfE));
    }

    /** Abstand zum Brennpunkt bei gegebener exzentrischer Anomalie. */
    public static double radius(double semiMajorAxis, double eccentricity, double eccentricAnomaly) {
        return semiMajorAxis * (1d - eccentricity * Math.cos(eccentricAnomaly));
    }

    /**
     * Weltposition eines Planeten zur Simulationszeit {@code t}.
     * Der Brennpunkt (die "Sonne") liegt im Ursprung.
     */
    public static Vec3 positionAt(FPlanetKPI planet, double semiMajorAxis, double t) {
        double m = meanAnomaly(semiMajorAxis, planet.getMeanAnomalyEpoch(), t);
        double eA = eccentricAnomaly(m, planet.getEccentricity());
        return positionFromEccentricAnomaly(semiMajorAxis, planet.getEccentricity(), eA,
                planet.getInclination(), planet.getAscendingNode(), planet.getPeriapsisArg());
    }

    /**
     * Weltposition aus vollständigen Bahnelementen und exzentrischer Anomalie.
     * Perifokal → {@code Rz(Ω)·Rx(i)·Rz(ω)} → y-up-Weltsystem.
     */
    public static Vec3 positionFromEccentricAnomaly(double a, double e, double eccentricAnomaly,
                                                    double inclination, double ascendingNode,
                                                    double periapsisArg) {
        // Perifokale Ebene: Periapsis liegt auf +x
        double xp = a * (Math.cos(eccentricAnomaly) - e);
        double yp = a * Math.sqrt(Math.max(0d, 1d - e * e)) * Math.sin(eccentricAnomaly);

        double cO = Math.cos(ascendingNode);
        double sO = Math.sin(ascendingNode);
        double ci = Math.cos(inclination);
        double si = Math.sin(inclination);
        double cw = Math.cos(periapsisArg);
        double sw = Math.sin(periapsisArg);

        double x = xp * (cO * cw - sO * sw * ci) - yp * (cO * sw + sO * cw * ci);
        double y = xp * (sO * cw + cO * sw * ci) - yp * (sO * sw - cO * cw * ci);
        double z = xp * (sw * si) + yp * (cw * si);

        // z-up (Astronomie) -> y-up (Rasterizer-Weltsystem)
        return new Vec3((float) x, (float) z, (float) y);
    }

    /**
     * Bahnkurve als geschlossener Polygonzug für das Overlay-Rendering.
     *
     * @param segments Anzahl der Stützpunkte (typ. 96–192)
     */
    public static Vec3[] orbitPolyline(FPlanetKPI planet, double semiMajorAxis, int segments) {
        int n = Math.max(8, segments);
        Vec3[] pts = new Vec3[n];
        double e = planet.getEccentricity();
        for (int i = 0; i < n; i++) {
            double eA = (2d * Math.PI * i) / n;
            pts[i] = positionFromEccentricAnomaly(semiMajorAxis, e, eA,
                    planet.getInclination(), planet.getAscendingNode(), planet.getPeriapsisArg());
        }
        return pts;
    }

    /** Winkel auf {@code [0, 2π)} normieren. */
    public static double wrapTwoPi(double radians) {
        double twoPi = 2d * Math.PI;
        double r = radians % twoPi;
        return r < 0d ? r + twoPi : r;
    }
}
