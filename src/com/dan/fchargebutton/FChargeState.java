package com.dan.fchargebutton;

/**
 * Betriebszustand eines {@link FChargeButton}.
 *
 * <p>Anders als bei einer gewöhnlichen Schaltfläche ist der Zustand
 * <b>persistent</b>: {@link #HOLDING} bedeutet, dass der Kondensator geladen
 * ist, obwohl niemand den Button berührt. Genau darin unterscheidet sich diese
 * Komponente von einer reinen Halte-Auslösung &mdash; sie ist ein
 * Anzeigeinstrument mit Gedächtnis.</p>
 *
 * <pre>
 *   EMPTY --(drücken)--> CHARGING --(loslassen)--> HOLDING --(drücken)--> CHARGING
 *                            |                        |
 *                            |                     (Leckstrom)
 *                            v                        v
 *                          ARMED                     EMPTY
 *                            |
 *                       (Zündung)
 *                            v
 *                      DISCHARGING --> EMPTY
 * </pre>
 *
 * @author com.dan
 */
public enum FChargeState {

    /** Vollständig entladen &mdash; der Ruhezustand. */
    EMPTY("Leer"),

    /** Wird gerade geladen (Maus oder Leertaste gedrückt). */
    CHARGING("Lädt"),

    /** Teilgeladen und unberührt &mdash; hält den Pegel, verliert nur durch Leckstrom. */
    HOLDING("Geladen"),

    /** Voll und scharf: wartet auf die Zündung (nur bei {@code autoIgniteOnFull == false}). */
    ARMED("Scharf"),

    /** Entlädt sich sichtbar nach der Zündung. */
    DISCHARGING("Entlädt");

    private final String displayName;

    FChargeState(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** {@code true}, wenn im Gehäuse nennenswert Energie steckt. */
    public boolean isEnergized() {
        return this != EMPTY;
    }
}
