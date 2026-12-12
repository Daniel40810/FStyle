package com.dan.fscatterchart;

/**
 * Form der Punkte im {@link FScatterChart}. Als Enum ist sie im
 * NetBeans-Property-Sheet automatisch ein Dropdown.
 *
 * @author com.dan
 */
public enum FScatterMarker {
    /** Gefüllte Glasperle mit Glanzpunkt. */
    DOT,
    /** Offener Ring: bei dichten Wolken bleiben Überlagerungen lesbar. */
    RING,
    /** Auf der Spitze stehendes Quadrat. */
    DIAMOND
}
