package com.dan.fcentrifuge;

/**
 * Phasen eines Zentrifugenlaufs.
 *
 * <p>Der Ablauf ist der einer echten Laborzentrifuge: Deckel schließen,
 * hochlaufen, trennen, ausrollen, Deckel öffnen. Jeder Wechsel meldet sich über
 * {@link FCentrifugeListener#phaseChanged}.</p>
 *
 * @author com.dan
 */
public enum FRotorPhase {

    /** Ruhe &mdash; Deckel offen, Rotor steht. */
    IDLE("Bereit"),

    /** Der Deckel fährt zu und verriegelt. */
    CLOSING("Deckel schließt"),

    /** Der Rotor läuft auf die Zieldrehzahl hoch. */
    ACCELERATING("Hochlauf"),

    /** Zieldrehzahl erreicht &mdash; die Proben trennen sich auf. */
    SPINNING("Lauf"),

    /** Der Rotor rollt aus. */
    DECELERATING("Auslauf"),

    /** Der Deckel entriegelt und öffnet. */
    OPENING("Deckel öffnet"),

    /** Lauf beendet, Proben sind getrennt. */
    DONE("Fertig");

    private final String displayName;

    FRotorPhase(String displayName) {
        this.displayName = displayName;
    }

    /** {@code true}, solange sich etwas bewegt. */
    public boolean isActive() {
        return this != IDLE && this != DONE;
    }

    /** {@code true}, wenn der Rotor Drehzahl hat oder aufbaut. */
    public boolean isSpinning() {
        return this == ACCELERATING || this == SPINNING || this == DECELERATING;
    }

    /** {@code true}, wenn der Deckel verschlossen ist. */
    public boolean isLidClosed() {
        return this == ACCELERATING || this == SPINNING || this == DECELERATING;
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
