package com.dan.ftimepicker;

/**
 * Darstellungsmodus des {@link FTimePicker}. Palette-tauglich (Enum-Dropdown
 * in NetBeans). Aktuell wird nur {@link #ANALOG} vom Rendering unterstuetzt;
 * {@link #SPINNER} ist als Erweiterungspunkt fuer eine kommende Phase
 * vorgesehen (rotierbare Zahlenwalzen).
 */
public enum FTimePickerMode {

    /** Analoges Ziffernblatt mit Dreh-Gesten (aktuell einzig gerendert). */
    ANALOG("Analoges Ziffernblatt"),

    /** Rotierbare Zahlenwalzen wie bei mobilen Zeit-Wählern (Roadmap). */
    SPINNER("Drehwalzen");

    public final String label;

    FTimePickerMode(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
