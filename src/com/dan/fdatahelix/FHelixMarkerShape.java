package com.dan.fdatahelix;

/**
 * Körperform der Strang-Marker auf der Helix.
 *
 * <p>Die Form ist rein visuell &mdash; Wertkodierung, Farbe und Größe bleiben in
 * jedem Fall gleich (siehe {@link FHelixValueEncoding}).</p>
 *
 * @author com.dan
 */
public enum FHelixMarkerShape {

    /** Kugel (Standard) &mdash; die klassische DNA-Anmutung. */
    SPHERE,

    /** Würfel &mdash; kantiger, gut für diskrete/kategoriale Reihen. */
    CUBE,

    /** Ring &mdash; leicht, betont die Sprossen statt der Knoten. */
    TORUS
}
