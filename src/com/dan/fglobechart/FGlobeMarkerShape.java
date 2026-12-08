package com.dan.fglobechart;

/**
 * Darstellungsform der Datenpunkte auf dem Globus.
 *
 * @author com.dan
 */
public enum FGlobeMarkerShape {

    /** Leuchtender Stab senkrecht zur Oberfläche mit Glühkopf (Standard). */
    PIN,

    /** Flacher Leuchtpunkt direkt auf der Kugeloberfläche, ohne Stab. */
    DOT,

    /** Pulsierender Ring auf der Oberfläche — gut für wenige, wichtige Orte. */
    RING,

    /** Stab wie {@link #PIN}, zusätzlich mit Bodenring am Fußpunkt. */
    BEACON
}
