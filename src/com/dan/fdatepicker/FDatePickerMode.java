package com.dan.fdatepicker;

/**
 * Auswahlmodus des {@link FDatePicker}. Palette-tauglich (Enum-Dropdown in
 * NetBeans). Aktuell wird nur {@link #SINGLE} vom Rendering unterstuetzt;
 * {@link #RANGE} ist als Erweiterungspunkt fuer eine kommende Phase vorgesehen.
 */
public enum FDatePickerMode {

    /** Genau ein Datum waehlbar. */
    SINGLE("Einzelnes Datum"),

    /** Start- und Enddatum waehlbar (Roadmap). */
    RANGE("Datumsbereich");

    public final String label;

    FDatePickerMode(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
