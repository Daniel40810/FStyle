package com.dan.frangeslider;

import java.util.Locale;

/**
 * Formatiert Griff- und Tick-Werte der FRangeSlider.
 * Muster analog zu FSliderLabelFormatter.
 */
public interface FRangeSliderLabelFormatter {

    String format(int value);

    FRangeSliderLabelFormatter DEFAULT = new FRangeSliderLabelFormatter() {
        @Override
        public String format(int value) {
            return Integer.toString(value);
        }
    };

    static FRangeSliderLabelFormatter percent() {
        return new FRangeSliderLabelFormatter() {
            @Override
            public String format(int value) {
                return value + " %";
            }
        };
    }

    static FRangeSliderLabelFormatter suffix(final String suffix) {
        return new FRangeSliderLabelFormatter() {
            @Override
            public String format(int value) {
                return value + suffix;
            }
        };
    }

    static FRangeSliderLabelFormatter decimal(final int divisor, final int fractionDigits) {
        return new FRangeSliderLabelFormatter() {
            @Override
            public String format(int value) {
                double v = (divisor == 0) ? value : (double) value / divisor;
                return String.format(Locale.ROOT, "%." + Math.max(0, fractionDigits) + "f", v);
            }
        };
    }
}
