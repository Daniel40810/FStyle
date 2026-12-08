package com.dan.fspectrometer;

import java.awt.Color;

/**
 * Physikalische Umrechnungen rund um die Wellenlänge &mdash; die Grundlage
 * dafür, dass im {@link FSpectrometer} keine Farbe frei gewählt wird, sondern
 * jede aus ihrer Wellenlänge folgt.
 *
 * <p>Die Farbumrechnung ist die bekannte Näherung nach Dan Bruton: stückweise
 * lineare RGB-Anteile über dem sichtbaren Bereich, danach ein Helligkeitsabfall
 * zu den Rändern hin (das Auge sieht bei 400&nbsp;nm und 700&nbsp;nm kaum noch
 * etwas) und eine Gamma-Korrektur. Sie ist nicht kolorimetrisch exakt, trifft
 * den Eindruck eines echten Spektrums aber sehr gut.</p>
 *
 * @author com.dan
 */
public final class FWavelength {

    /** Kleinste dargestellte Wellenlänge in Nanometern. */
    public static final double VISIBLE_MIN = 380.0;

    /** Größte dargestellte Wellenlänge in Nanometern. */
    public static final double VISIBLE_MAX = 780.0;

    /** Lichtgeschwindigkeit in nm·THz &mdash; f[THz] = C_THZ / &lambda;[nm]. */
    public static final double C_THZ = 299792.458;

    /** Umrechnungskonstante Photonenenergie: E[eV] = HC_EV / &lambda;[nm]. */
    public static final double HC_EV = 1239.84193;

    private static final double GAMMA = 0.80;

    private FWavelength() { }

    /** Farbe einer Wellenlänge bei voller Intensität. */
    public static Color toColor(double nm) {
        return toColor(nm, 1.0);
    }

    /**
     * Farbe einer Wellenlänge, mit einem Intensitätsfaktor multipliziert.
     *
     * @param nm        Wellenlänge in Nanometern
     * @param intensity 0.0&ndash;1.0
     */
    public static Color toColor(double nm, double intensity) {
        double r = 0, g = 0, b = 0;

        if (nm >= 380 && nm < 440) {
            r = -(nm - 440) / (440 - 380); g = 0; b = 1;
        } else if (nm >= 440 && nm < 490) {
            r = 0; g = (nm - 440) / (490 - 440); b = 1;
        } else if (nm >= 490 && nm < 510) {
            r = 0; g = 1; b = -(nm - 510) / (510 - 490);
        } else if (nm >= 510 && nm < 580) {
            r = (nm - 510) / (580 - 510); g = 1; b = 0;
        } else if (nm >= 580 && nm < 645) {
            r = 1; g = -(nm - 645) / (645 - 580); b = 0;
        } else if (nm >= 645 && nm <= 780) {
            r = 1; g = 0; b = 0;
        } else if (nm < 380) {
            // Ultraviolett: dunkles Violett als Andeutung
            r = 0.32; g = 0; b = 0.55;
        } else {
            // Infrarot: tiefes Rot als Andeutung
            r = 0.45; g = 0; b = 0;
        }

        double f;
        if (nm >= 380 && nm < 420)      f = 0.30 + 0.70 * (nm - 380) / (420 - 380);
        else if (nm >= 420 && nm < 701) f = 1.0;
        else if (nm >= 701 && nm <= 780) f = 0.30 + 0.70 * (780 - nm) / (780 - 700);
        else                             f = 0.22;

        double k = clamp(intensity, 0, 1) * f;
        return new Color(channel(r, k), channel(g, k), channel(b, k));
    }

    private static int channel(double v, double k) {
        double x = v * k;
        if (x <= 0) return 0;
        int c = (int) Math.round(255 * Math.pow(x, GAMMA));
        return c > 255 ? 255 : c;
    }

    /** Photonenenergie in Elektronenvolt. */
    public static double toElectronVolts(double nm) {
        return nm <= 0 ? 0 : HC_EV / nm;
    }

    /** Frequenz in Terahertz. */
    public static double toTeraHertz(double nm) {
        return nm <= 0 ? 0 : C_THZ / nm;
    }

    /** Wellenzahl in cm<sup>&minus;1</sup>. */
    public static double toWavenumber(double nm) {
        return nm <= 0 ? 0 : 1.0e7 / nm;
    }

    /**
     * Brechungsindex von Kronglas nach Cauchy: {@code n = A + B/λ²}.
     * Sorgt dafür, dass ein Prisma Blau stärker ablenkt als Rot.
     */
    public static double refractiveIndex(double nm) {
        double l = Math.max(1, nm);
        return 1.5046 + 4200.0 / (l * l);
    }

    /** Umgangssprachlicher Name des Spektralbereichs. */
    public static String bandName(double nm) {
        if (nm < 380) return "Ultraviolett";
        if (nm < 450) return "Violett";
        if (nm < 485) return "Blau";
        if (nm < 500) return "Cyan";
        if (nm < 565) return "Grün";
        if (nm < 590) return "Gelb";
        if (nm < 625) return "Orange";
        if (nm <= 780) return "Rot";
        return "Infrarot";
    }

    static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
