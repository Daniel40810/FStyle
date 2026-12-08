package com.dan.fshatterpanel;

/**
 * Aktueller Animationszustand eines {@link FShatterPanel}.
 *
 * @author com.dan
 */
public enum FShatterPhase {

    /** Kein Uebergang aktiv, der Inhalt wird normal als Kind gemalt. */
    IDLE,

    /** Scherben fliegen auseinander. */
    SHATTERING,

    /** Scherben fliegen zusammen und rasten mit Sprungfeder ein. */
    HEALING
}
