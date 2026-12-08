package com.dan.ftoast;

/** Anzeigedauer-Presets für {@link FToast}. {@code PERMANENT} deaktiviert Auto-Dismiss. */
public enum FToastDuration {

    SHORT(2000),
    NORMAL(3500),
    LONG(5000),
    PERMANENT(0);

    /** Anzeigedauer in Millisekunden, {@code 0} bei PERMANENT (kein Auto-Dismiss). */
    public final int millis;

    FToastDuration(int millis) {
        this.millis = millis;
    }
}
