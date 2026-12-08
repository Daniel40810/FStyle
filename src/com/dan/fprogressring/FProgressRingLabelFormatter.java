package com.dan.fprogressring;

/**
 * Formatiert den Zentrums-Text von {@link FProgressRing}. Analog zu
 * {@code FRangeSliderLabelFormatter}, aber mit Min/Max fuer Prozent-Berechnung.
 */
public interface FProgressRingLabelFormatter {

    String format(int value, int min, int max);

    /** Prozentanzeige, z. B. "45%". */
    FProgressRingLabelFormatter PERCENT = (v, min, max) -> {
        int span = Math.max(1, max - min);
        int pct = Math.round((v - min) * 100f / span);
        return pct + "%";
    };

    static FProgressRingLabelFormatter percent() {
        return PERCENT;
    }

    /** Nur der absolute Wert, z. B. "45". */
    static FProgressRingLabelFormatter value() {
        return (v, min, max) -> String.valueOf(v);
    }

    /** Wert von Maximum, z. B. "45 / 100". */
    static FProgressRingLabelFormatter fraction() {
        return (v, min, max) -> v + " / " + max;
    }

    /** Wert mit Suffix, z. B. "45 MB". */
    static FProgressRingLabelFormatter suffix(String unit) {
        return (v, min, max) -> v + unit;
    }
}
