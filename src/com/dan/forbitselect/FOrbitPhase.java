package com.dan.forbitselect;

/**
 * Animationsphasen einer {@link FOrbitSelect}-Auswahl.
 *
 * <p>Der Phasenautomat läuft streng vorwärts:
 * {@code COLLAPSED → EXPANDING → ORBITING → CAPTURING → COLLAPSING → COLLAPSED}.
 * Ein Abbruch (ESC, Klick ins Leere) springt von {@link #EXPANDING} oder
 * {@link #ORBITING} direkt nach {@link #COLLAPSING}.</p>
 *
 * @author com.dan
 */
public enum FOrbitPhase {

    /** Geschlossen &mdash; nur das Glasfeld ist sichtbar. */
    COLLAPSED,

    /** Die Schalen expandieren mit Überschwingen nach außen. */
    EXPANDING,

    /** Ruhezustand: Elektronen kreisen, Hover und Tastatur sind aktiv. */
    ORBITING,

    /** Ein Element fällt auf einer Spiralbahn ins Zentrum (Energieblitz). */
    CAPTURING,

    /** Schalen kollabieren zurück, Schleier blendet aus. */
    COLLAPSING
}
