package com.dan.fharborbasin;

/**
 * Lebenszyklus eines Schiffs im Hafenbecken. Der Zustand steuert sowohl die Bewegung
 * (Einfahrt/Ausfahrt entlang der Fahrrinne) als auch die Kran-Animation am Kai.
 */
public enum FShipState {

    /** Wartet vor dem Hafen auf der Reede — nicht sichtbar im Becken. */
    QUEUED("Reede", false, false),
    /** Fährt durch die Fahrrinne zum Liegeplatz ein (Bugwelle aktiv). */
    APPROACHING("Einfahrt", true, false),
    /** Liegt am Kai, kein Umschlag. */
    BERTHED("Am Kai", false, false),
    /** Liegt am Kai, Kräne arbeiten (Umschlag läuft). */
    LOADING("Umschlag", false, true),
    /** Legt ab und verlässt das Becken (Bugwelle aktiv). */
    DEPARTING("Ausfahrt", true, false);

    private final String label;
    private final boolean moving;
    private final boolean handling;

    FShipState(String label, boolean moving, boolean handling) {
        this.label = label;
        this.moving = moving;
        this.handling = handling;
    }

    /** Anzeigename für Tooltip und Statuszeile. */
    public String getLabel() {
        return label;
    }

    /** {@code true}, wenn sich das Schiff bewegt (Bugwelle/Kielwasser zeichnen). */
    public boolean isMoving() {
        return moving;
    }

    /** {@code true}, wenn am Liegeplatz umgeschlagen wird (Kräne animieren). */
    public boolean isHandling() {
        return handling;
    }

    /** {@code true}, wenn das Schiff an einem Liegeplatz festgemacht ist. */
    public boolean isDocked() {
        return this == BERTHED || this == LOADING;
    }

    /** {@code true}, wenn das Schiff im Becken sichtbar gerendert wird. */
    public boolean isVisible() {
        return this != QUEUED;
    }

    @Override
    public String toString() {
        return label;
    }
}
