package com.dan.forbitmenu;

/**
 * Lebenszyklus-Zustand eines {@link FOrbitMenu}.
 *
 * @author com.dan
 */
public enum FOrbitState {

    /** Nur der Kern ist sichtbar, alle Satelliten sind eingefahren. */
    COLLAPSED("Geschlossen"),

    /** Satelliten fliegen gestaffelt nach außen. */
    EXPANDING("Öffnet"),

    /** Alle Satelliten haben ihre Bahn erreicht und rotieren. */
    OPEN("Offen"),

    /** Satelliten fallen in den Kern zurück. */
    COLLAPSING("Schließt"),

    /** Wechsel auf eine andere Menü-Ebene (Drill-Down bzw. Zurück). */
    DRILLING("Ebenenwechsel");

    private final String label;

    FOrbitState(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    /** {@code true}, wenn Satelliten sichtbar oder in Bewegung sind. */
    public boolean isActive() {
        return this != COLLAPSED;
    }

    @Override
    public String toString() { return label; }
}
