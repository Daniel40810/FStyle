package com.dan.fheatmapscale;

import java.util.Locale;

/**
 * Formatiert Realwerte fuer Ticks und Werte-Pill der FAnimatedHeatmapScale.
 * Muster analog zu FSliderLabelFormatter.
 */
public interface FScaleLabelFormatter {

    String format(double value);

    /** Standard: eine Nachkommastelle, Locale-unabhaengig. */
    FScaleLabelFormatter DEFAULT = new FScaleLabelFormatter() {
        @Override
        public String format(double value) {
            return String.format(Locale.ROOT, "%.1f", value);
        }
    };

    /** Prozent-Darstellung eines 0..1-Bereichs. */
    FScaleLabelFormatter PERCENT = new FScaleLabelFormatter() {
        @Override
        public String format(double value) {
            return String.format(Locale.ROOT, "%.0f %%", value * 100.0);
        }
    };

    /** Ganzzahlige Darstellung (z. B. Hoehenmeter). */
    FScaleLabelFormatter INTEGER = new FScaleLabelFormatter() {
        @Override
        public String format(double value) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
    };
}
