package com.dan.ftogglebutton;

/**
 * Zustand des {@link FToggleButton}. Palette-tauglich (Enum-Dropdown in
 * NetBeans).
 */
public enum FToggleButtonState {

    /** Ausgeschaltet — Daumen links. */
    OFF("Aus"),

    /** Eingeschaltet — Daumen rechts. */
    ON("Ein"),

    /** Unbestimmt (nur wenn {@code tristate == true}) — Daumen mittig. */
    INDETERMINATE("Unbestimmt");

    public final String label;

    FToggleButtonState(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
