package com.dan.fspectrometer;

/**
 * Wie der Wert einer {@link FSpectralLine} auf eine Wellenlänge abgebildet wird.
 *
 * <p>{@link #NANOMETERS} ist der physikalische Normalfall: der Wert <i>ist</i>
 * die Wellenlänge. Die beiden anderen Modi machen die Komponente für beliebige
 * Daten brauchbar &mdash; Kategorien, Messreihen, Rangfolgen bekommen dann eine
 * Farbe aus dem sichtbaren Spektrum zugewiesen.</p>
 *
 * @author com.dan
 */
public enum FValueMapping {

    /** Der Wert ist bereits eine Wellenlänge in Nanometern. */
    NANOMETERS("Nanometer") {
        @Override
        public double toNanometers(double value, double min, double max,
                                   double lo, double hi) {
            return value;
        }
    },

    /** Linear von {@code [min,max]} auf den dargestellten Bereich gestreckt. */
    LINEAR("Linear abgebildet") {
        @Override
        public double toNanometers(double value, double min, double max,
                                   double lo, double hi) {
            return lo + norm(value, min, max) * (hi - lo);
        }
    },

    /** Logarithmisch abgebildet &mdash; für Daten über mehrere Größenordnungen. */
    LOGARITHMIC("Logarithmisch abgebildet") {
        @Override
        public double toNanometers(double value, double min, double max,
                                   double lo, double hi) {
            if (min <= 0 || max <= 0) return LINEAR.toNanometers(value, min, max, lo, hi);
            double a = Math.log(Math.min(min, max));
            double b = Math.log(Math.max(min, max));
            if (b - a < 1e-9) return lo + 0.5 * (hi - lo);
            double t = (Math.log(Math.max(1e-9, value)) - a) / (b - a);
            return lo + clamp01(t) * (hi - lo);
        }
    };

    private final String displayName;

    FValueMapping(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Rechnet einen Datenwert in Nanometer um.
     *
     * @param value Wert der Linie
     * @param min   unteres Skalenende des Models
     * @param max   oberes Skalenende des Models
     * @param lo    linkes Ende des dargestellten Spektralbereichs
     * @param hi    rechtes Ende des dargestellten Spektralbereichs
     */
    public abstract double toNanometers(double value, double min, double max,
                                        double lo, double hi);

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }

    static double norm(double value, double min, double max) {
        double a = Math.min(min, max), b = Math.max(min, max);
        if (b - a < 1e-9) return 0.5;
        return clamp01((value - a) / (b - a));
    }

    static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }
}
