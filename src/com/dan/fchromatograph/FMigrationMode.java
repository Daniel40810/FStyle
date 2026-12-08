package com.dan.fchromatograph;

/**
 * Bildet einen Datenwert auf die Laufweite im Gel ab &mdash; den
 * <b>R<sub>f</sub>-Wert</b> (0.0 = Tasche, 1.0 = Laufmittelfront).
 *
 * <p>Die Modi bilden die üblichen Trennprinzipien ab: In einem echten Gel
 * wandern kleine Moleküle weit, große bleiben oben, und zwar näherungsweise
 * proportional zum <i>Logarithmus</i> der Masse &mdash; das ist
 * {@link #LOGARITHMIC}. Wer stattdessen eine Rangliste zeigen will, nimmt
 * {@link #LINEAR}; wer R<sub>f</sub>-Werte bereits kennt, {@link #DIRECT}.</p>
 *
 * @author com.dan
 */
public enum FMigrationMode {

    /**
     * Logarithmisch invers &mdash; große Werte bleiben oben.
     * Entspricht der realen Elektrophorese (Laufweite &prop; &minus;log M).
     * Fällt bei nicht-positiven Grenzen auf {@link #INVERSE_LINEAR} zurück.
     */
    LOGARITHMIC("Logarithmisch (Masse)") {
        @Override
        public double rf(double value, double min, double max) {
            if (min <= 0 || max <= 0) return INVERSE_LINEAR.rf(value, min, max);
            double lo = Math.log(Math.min(min, max));
            double hi = Math.log(Math.max(min, max));
            if (hi - lo < 1e-9) return 0.5;
            double v = Math.log(Math.max(1e-9, value));
            return clamp(1.0 - (v - lo) / (hi - lo));
        }
    },

    /** Linear invers &mdash; große Werte bleiben oben, kleine laufen weit. */
    INVERSE_LINEAR("Linear invers") {
        @Override
        public double rf(double value, double min, double max) {
            return clamp(1.0 - norm(value, min, max));
        }
    },

    /** Linear &mdash; große Werte laufen weit. Für Ranglisten und Scores. */
    LINEAR("Linear") {
        @Override
        public double rf(double value, double min, double max) {
            return clamp(norm(value, min, max));
        }
    },

    /** Der Wert <i>ist</i> bereits der R<sub>f</sub>-Wert (0.0&ndash;1.0). */
    DIRECT("Direkt (Rf)") {
        @Override
        public double rf(double value, double min, double max) {
            return clamp(value);
        }
    };

    private final String displayName;

    FMigrationMode(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Laufweite als Anteil der Strecke bis zur Laufmittelfront.
     *
     * @param value Datenwert der Bande
     * @param min   unteres Skalenende des Models
     * @param max   oberes Skalenende des Models
     * @return R<sub>f</sub> im Bereich 0.0&ndash;1.0
     */
    public abstract double rf(double value, double min, double max);

    /** Anzeigename für Statuszeile und Property-Sheet. */
    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }

    // ----------------------------------------------------------- Helfer

    static double norm(double value, double min, double max) {
        double lo = Math.min(min, max);
        double hi = Math.max(min, max);
        if (hi - lo < 1e-9) return 0.5;
        return (value - lo) / (hi - lo);
    }

    static double clamp(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }
}
