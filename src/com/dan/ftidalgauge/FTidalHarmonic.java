package com.dan.ftidalgauge;

import java.io.Serializable;

/**
 * Ein Term der harmonischen Gezeitenreihe: Partialtide + Amplitude + Phasenverz&ouml;gerung.
 *
 * <p>Amplitude {@code H} und Greenwich-Phasenverz&ouml;gerung {@code G} sind
 * <b>ortsspezifische</b> Konstanten, die aus einer mehrj&auml;hrigen Pegelmessreihe
 * bestimmt werden. Die Partialtide selbst ({@link FTidalConstituent}) liefert nur
 * die Astronomie.</p>
 *
 * <pre>{@code
 * new FTidalHarmonic(FTidalConstituent.M2, 1.45, 12.0);   // H = 1,45 m; G = 12 Grad
 * }</pre>
 *
 * <p>Unver&auml;nderlich und damit gefahrlos teilbar.</p>
 *
 * @author com.dan
 */
public final class FTidalHarmonic implements Serializable {

    private static final long serialVersionUID = 1L;

    private final FTidalConstituent constituent;
    private final double amplitude;
    private final double phaseLagDeg;

    /**
     * @param constituent Partialtide (nicht {@code null})
     * @param amplitude   Amplitude {@code H} in Metern
     * @param phaseLagDeg Greenwich-Phasenverz&ouml;gerung {@code G} in Grad
     */
    public FTidalHarmonic(FTidalConstituent constituent, double amplitude, double phaseLagDeg) {
        if (constituent == null) throw new IllegalArgumentException("constituent == null");
        this.constituent = constituent;
        this.amplitude = amplitude;
        this.phaseLagDeg = FTideAstronomy.norm(phaseLagDeg);
    }

    public FTidalConstituent getConstituent() { return constituent; }

    /** Amplitude {@code H} in Metern. */
    public double getAmplitude() { return amplitude; }

    /** Greenwich-Phasenverz&ouml;gerung {@code G} in Grad. */
    public double getPhaseLagDeg() { return phaseLagDeg; }

    /**
     * Momentanbeitrag dieses Terms zum Wasserstand in Metern:
     * {@code f * H * cos(V + u - G)}.
     *
     * @param a astronomische Grundargumente zum Zeitpunkt
     */
    public double contribution(FTideAstronomy a) {
        double f = constituent.nodeFactor(a.n);
        double u = constituent.nodeAngle(a.n);
        double v = constituent.equilibriumArgument(a);
        return f * amplitude * FTideAstronomy.cosDeg(v + u - phaseLagDeg);
    }

    /** Kopie mit anderer Amplitude. */
    public FTidalHarmonic withAmplitude(double h) {
        return new FTidalHarmonic(constituent, h, phaseLagDeg);
    }

    /** Kopie mit anderer Phasenverz&ouml;gerung. */
    public FTidalHarmonic withPhaseLag(double g) {
        return new FTidalHarmonic(constituent, amplitude, g);
    }

    @Override
    public String toString() {
        return String.format("%s H=%.3fm G=%.1f°", constituent.getSymbol(), amplitude, phaseLagDeg);
    }
}
